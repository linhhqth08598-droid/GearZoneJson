package fourSome.util;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Durable write-behind queue. Each accepted transaction is fsync'd to a local
 * outbox before RAM cache is published. A single worker batches snapshots to
 * GitHub; outbox files are removed only after GitHub confirms the commit.
 */
public final class GitHubJsonWriteBehind {
    private static final Gson GSON = new GsonBuilder().disableHtmlEscaping().create();
    private static final Object LOCK = new Object();
    private static final long QUIET_WINDOW_MS = 400L;
    private static final long MAX_BATCH_WAIT_MS = 1800L;
    private static Path outbox;
    private static GitHubJsonStore store;
    private static ScheduledExecutorService worker;
    private static long firstPendingAt;
    private static long lastEnqueueAt;
    private static boolean flushing;
    private static long sequence;
    private static long retryAfterAt;
    private static int consecutiveFailures;

    private GitHubJsonWriteBehind() {}

    public static void start(GitHubJsonStore githubStore) throws IOException {
        if (GitHubConfig.isLocalQaEnabled()) return;
        synchronized (LOCK) {
            if (worker != null) return;
            store = githubStore;
            outbox = resolveOutboxDirectory();
            Files.createDirectories(outbox);
            restorePendingSnapshots();
            worker = Executors.newSingleThreadScheduledExecutor(r -> {
                Thread t = new Thread(r, "gearzone-github-json-writer");
                t.setDaemon(true);
                return t;
            });
            worker.scheduleWithFixedDelay(GitHubJsonWriteBehind::flushIfReady,
                    250, 250, TimeUnit.MILLISECONDS);
            System.out.println("[GearZone JSON outbox] started; pending="
                    + listPendingFiles().size());
        }
    }

    static void enqueue(GitHubJsonStore githubStore, Map<String, JsonArray> arrays,
            String commitMessage) throws IOException {
        if (GitHubConfig.isLocalQaEnabled()) throw new IOException("GitHub write-behind is disabled in LOCAL_QA.");
        if (arrays == null || arrays.isEmpty()) return;
        synchronized (LOCK) {
            if (store == null) {
                store = githubStore;
                outbox = resolveOutboxDirectory();
                Files.createDirectories(outbox);
                restorePendingSnapshots();
                worker = Executors.newSingleThreadScheduledExecutor(r -> {
                    Thread t = new Thread(r, "gearzone-github-json-writer");
                    t.setDaemon(true);
                    return t;
                });
                worker.scheduleWithFixedDelay(GitHubJsonWriteBehind::flushIfReady,
                        250, 250, TimeUnit.MILLISECONDS);
            }

            JsonObject snapshot = new JsonObject();
            snapshot.addProperty("message", commitMessage == null ? "Update GearZone JSON data" : commitMessage);
            JsonObject tables = new JsonObject();
            Map<String, JsonArray> safeCopy = new LinkedHashMap<>();
            for (Map.Entry<String, JsonArray> entry : arrays.entrySet()) {
                JsonArray copy = entry.getValue().deepCopy();
                tables.add(entry.getKey(), copy);
                safeCopy.put(entry.getKey(), copy);
            }
            snapshot.add("arrays", tables);

            String id = String.format("%013d-%08d-", System.currentTimeMillis(), ++sequence)
                    + UUID.randomUUID().toString() + ".json";
            Path target = outbox.resolve(id);
            Path temp = outbox.resolve(id + ".tmp");
            byte[] bytes = GSON.toJson(snapshot).getBytes(StandardCharsets.UTF_8);
            try (FileChannel channel = FileChannel.open(temp,
                    StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE)) {
                ByteBuffer buffer = ByteBuffer.wrap(bytes);
                while (buffer.hasRemaining()) channel.write(buffer);
                channel.force(true);
            }
            try {
                Files.move(temp, target, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException ex) {
                Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
            }
            // Cache is updated only after the durable outbox record exists.
            githubStore.publishCachedArrays(safeCopy);
            long now = System.currentTimeMillis();
            if (firstPendingAt == 0L) firstPendingAt = now;
            lastEnqueueAt = now;
            System.out.println("[GearZone JSON outbox] queued " + safeCopy.size()
                    + " file(s); pending transactions=" + listPendingFiles().size());
        }
    }

    private static Path resolveOutboxDirectory() throws IOException {
        String owner = GitHubConfig.load().getOwner();
        String repo = GitHubConfig.load().getRepo();
        String identity = owner + "/" + repo;
        String hash;
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(identity.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder();
            for (int i = 0; i < 8; i++) hex.append(String.format("%02x", digest[i]));
            hash = hex.toString();
        } catch (Exception ex) {
            hash = Integer.toHexString(identity.hashCode());
        }
        return Path.of(System.getProperty("user.home"), ".gearzone-json-outbox", hash);
    }

    private static void restorePendingSnapshots() throws IOException {
        Map<String, JsonArray> latest = new LinkedHashMap<>();
        for (Path file : listPendingFiles()) {
            try {
                JsonObject record = JsonParser.parseString(
                        Files.readString(file, StandardCharsets.UTF_8)).getAsJsonObject();
                JsonObject arrays = record.getAsJsonObject("arrays");
                if (arrays == null) continue;
                for (Map.Entry<String, com.google.gson.JsonElement> entry : arrays.entrySet()) {
                    if (entry.getValue().isJsonArray()) {
                        latest.put(entry.getKey(), entry.getValue().getAsJsonArray().deepCopy());
                    }
                }
            } catch (Exception ex) {
                System.err.println("[GearZone JSON outbox] invalid record "
                        + file.getFileName() + ": " + ex.getClass().getSimpleName());
                throw new IOException("Cannot safely recover pending GearZone JSON outbox record: "
                        + file.getFileName(), ex);
            }
        }
        if (store != null && !latest.isEmpty()) store.publishCachedArrays(latest);
    }

    private static List<Path> listPendingFiles() throws IOException {
        List<Path> files = new ArrayList<>();
        if (outbox == null || !Files.isDirectory(outbox)) return files;
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(outbox, "*.json")) {
            for (Path path : stream) files.add(path);
        }
        files.sort(Comparator.comparing(path -> path.getFileName().toString()));
        return files;
    }

    private static void flushIfReady() {
        final List<Path> batchFiles;
        final GitHubJsonStore activeStore;
        synchronized (LOCK) {
            if (flushing || store == null) return;
            try {
                List<Path> pending = listPendingFiles();
                if (pending.isEmpty()) {
                    firstPendingAt = 0L;
                    lastEnqueueAt = 0L;
                    return;
                }
                long now = System.currentTimeMillis();
                if (now < retryAfterAt) return;
                boolean quiet = now - lastEnqueueAt >= QUIET_WINDOW_MS;
                boolean maxWait = firstPendingAt > 0L && now - firstPendingAt >= MAX_BATCH_WAIT_MS;
                if (!quiet && !maxWait) return;
                flushing = true;
                batchFiles = new ArrayList<>(pending);
                activeStore = store;
            } catch (IOException ex) {
                System.err.println("[GearZone JSON outbox] cannot list pending records: "
                        + ex.getClass().getSimpleName());
                return;
            }
        }

        // Never hold the enqueue lock while making a network request to GitHub.
        boolean success = false;
        try {
            Map<String, JsonArray> merged = new LinkedHashMap<>();
            String message = "GearZone JSON background batch (" + batchFiles.size() + " transaction(s))";
            for (Path file : batchFiles) {
                JsonObject record = JsonParser.parseString(
                        Files.readString(file, StandardCharsets.UTF_8)).getAsJsonObject();
                JsonObject arrays = record.getAsJsonObject("arrays");
                for (Map.Entry<String, com.google.gson.JsonElement> entry : arrays.entrySet()) {
                    merged.put(entry.getKey(), entry.getValue().getAsJsonArray().deepCopy());
                }
            }
            if (!merged.isEmpty()) activeStore.persistArraysNow(merged, message);
            for (Path file : batchFiles) Files.deleteIfExists(file);
            success = true;
            System.out.println("[GearZone JSON outbox] GitHub synced "
                    + batchFiles.size() + " transaction(s), " + merged.size() + " file(s).");
        } catch (Exception ex) {
            System.err.println("[GearZone JSON outbox] sync pending; retrying: "
                    + ex.getClass().getSimpleName() + ": " + ex.getMessage());
        } finally {
            synchronized (LOCK) {
                flushing = false;
                if (success) {
                    consecutiveFailures = 0;
                    retryAfterAt = 0L;
                } else {
                    consecutiveFailures = Math.min(consecutiveFailures + 1, 6);
                    long backoff = Math.min(60000L, 1000L << consecutiveFailures);
                    retryAfterAt = System.currentTimeMillis() + backoff;
                }
                try {
                    List<Path> remaining = listPendingFiles();
                    if (remaining.isEmpty()) {
                        firstPendingAt = 0L;
                        lastEnqueueAt = 0L;
                    } else if (success) {
                        firstPendingAt = System.currentTimeMillis();
                        lastEnqueueAt = firstPendingAt;
                    } else {
                        // Retry is delayed, but new requests can still append to the outbox.
                        firstPendingAt = System.currentTimeMillis();
                        lastEnqueueAt = firstPendingAt;
                    }
                } catch (IOException ignored) {
                    firstPendingAt = System.currentTimeMillis();
                    lastEnqueueAt = firstPendingAt;
                }
            }
        }
    }

    /** Wait until every durable JSON outbox record has been acknowledged by GitHub. */
    public static boolean awaitFlush(long timeoutMillis) throws InterruptedException, IOException {
        long deadline = System.currentTimeMillis() + Math.max(1L, timeoutMillis);
        while (System.currentTimeMillis() < deadline) {
            synchronized (LOCK) { if (listPendingFiles().isEmpty() && !flushing) return true; }
            Thread.sleep(150L);
        }
        synchronized (LOCK) { return listPendingFiles().isEmpty() && !flushing; }
    }
    /** Stop the worker; uncommitted outbox records remain durable for next startup. */
    public static void shutdown() {
        ScheduledExecutorService current;
        synchronized (LOCK) {
            current = worker;
            if (current == null) return;
            current.shutdown();
        }
        try {
            current.awaitTermination(8, TimeUnit.SECONDS);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        }
        synchronized (LOCK) {
            worker = null;
            // Remaining records are intentionally retained for the next startup.
        }
    }
}
