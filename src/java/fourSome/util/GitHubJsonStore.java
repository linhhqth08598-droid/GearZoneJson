package fourSome.util;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.UUID;
import java.time.Duration;
import java.util.Base64;
import java.util.Objects;
import java.util.Map;
import java.util.LinkedHashMap;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Direct JSON storage backed by a private GitHub repository.
 *
 * Single-file writes use GitHub Contents API; multi-file transactions use one
 * atomic GitHub GraphQL createCommitOnBranch mutation. This class does not use JDBC.
 * Paths are relative to the root of the configured data repository.
 */
public final class GitHubJsonStore {
    private static final String API_VERSION = "2022-11-28";
    private static final Gson GSON = new GsonBuilder().disableHtmlEscaping().create();
    // Reuse one HTTP client so TCP/TLS connections stay pooled across DAO instances.
    private static final HttpClient SHARED_CLIENT = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .version(HttpClient.Version.HTTP_2)
            .build();
    // Stale-while-revalidate: HTTP requests never wait for GitHub after the first warm-up.
    private static final long CACHE_TTL_MILLIS = 10_000L;
    private static final String DATA_BRANCH = "main";
    private static final ConcurrentMap<String, CacheEntry> READ_CACHE = new ConcurrentHashMap<>();
    private static final ConcurrentMap<String, RepoSyncState> REPO_SYNC = new ConcurrentHashMap<>();
    private static final ExecutorService REFRESH_EXECUTOR = Executors.newSingleThreadExecutor(runnable -> {
        Thread thread = new Thread(runnable, "gearzone-github-cache-refresh");
        thread.setDaemon(true);
        return thread;
    });
    private static final ExecutorService BLOB_DOWNLOAD_EXECUTOR = Executors.newFixedThreadPool(8, runnable -> {
        Thread thread = new Thread(runnable, "gearzone-github-blob-download");
        thread.setDaemon(true);
        return thread;
    });

    private static final class RepoSyncState {
        final AtomicBoolean refreshing = new AtomicBoolean(false);
        volatile String branchName = DATA_BRANCH;
        volatile String commitSha;
        volatile String treeSha;
        volatile String commitEtag;
        volatile Map<String, String> blobShas = new ConcurrentHashMap<>();
    }

    private static final class CacheEntry {
        final JsonArray value;
        volatile long expiresAtMillis;
        CacheEntry(JsonArray value, String ignoredEtag) {
            this.value = value.deepCopy();
            this.expiresAtMillis = System.currentTimeMillis() + CACHE_TTL_MILLIS;
        }
        boolean isFresh() { return System.currentTimeMillis() < expiresAtMillis; }
        void renew() { expiresAtMillis = System.currentTimeMillis() + CACHE_TTL_MILLIS; }
    }

    private static final class MetadataResponse {
        final JsonObject metadata;
        final String etag;
        final boolean notModified;
        MetadataResponse(JsonObject metadata, String etag, boolean notModified) {
            this.metadata = metadata; this.etag = etag; this.notModified = notModified;
        }
    }

    private final GitHubConfig config;
    private final Path localQaRoot;
    private final HttpClient client = SHARED_CLIENT;

    public GitHubJsonStore(GitHubConfig config) {
        this.config = Objects.requireNonNull(config, "config");
        this.localQaRoot = GitHubConfig.isLocalQaEnabled() ? GitHubConfig.localQaDataDirectory() : null;
    }

    /** Drop process-local snapshots and synchronization metadata. */
    public static void clearReadCache() {
        READ_CACHE.clear();
        REPO_SYNC.clear();
    }

    /** Force a background synchronization; current RAM snapshots remain readable until replaced. */
    public static void forceRefreshAsync() {
        if (GitHubConfig.isLocalQaEnabled()) return;
        try {
            GitHubJsonStore store = new GitHubJsonStore(GitHubConfig.load());
            store.scheduleRepositoryRefresh(true);
        } catch (RuntimeException ex) {
            System.err.println("[GearZone JSON cache] Force refresh could not start: "
                    + ex.getClass().getSimpleName());
        }
    }

    // ---- Che do batch theo luong: gom nhieu lan writeArray thanh MOT commit nguyen tu ----
    private static final ThreadLocal<Map<String, JsonArray>> BATCH = new ThreadLocal<>();

    @FunctionalInterface
    public interface BatchWork { void run() throws Exception; }

    /**
     * Chay {@code work} o che do batch: moi writeArray() trong luong hien tai chi ghi vao ban nhap RAM,
     * moi readArray() doc lai ban nhap do (nen cac DAO nhin thay thay doi cua nhau). Neu work nem
     * ngoai le thi bo toan bo ban nhap (khong file nao bi ghi); neu thanh cong thi ghi tat ca file
     * thay doi trong MOT GitHub commit. Giu khoa toan cuc cua JsonUnitOfWork nen khong bi ghi de.
     * Goi long nhau se dung chung batch ngoai cung.
     */
    public static void runBatch(String commitMessage, BatchWork work) throws Exception {
        if (BATCH.get() != null) { work.run(); return; }
        try (JsonUnitOfWork guard = JsonUnitOfWork.begin()) {
            Map<String, JsonArray> pending = new LinkedHashMap<>();
            BATCH.set(pending);
            try {
                work.run();
            } finally {
                BATCH.remove();
            }
            if (!pending.isEmpty()) {
                new GitHubJsonStore(GitHubConfig.load()).writeArrays(pending, commitMessage);
            }
        }
    }

    /**
     * RAM-only read path. Expired or missing snapshots schedule one repository-wide
     * refresh; servlet threads never wait for GitHub network I/O.
     */
    public JsonArray readArray(String relativePath) throws IOException, InterruptedException {
        String path = normalizePath(relativePath);
        Map<String, JsonArray> batch = BATCH.get();
        if (batch != null && batch.containsKey(path)) return batch.get(path).deepCopy();
        String key = cacheKey(path);
        CacheEntry cached = READ_CACHE.get(key);
        if (localQaRoot != null) {
            if (cached != null && cached.isFresh()) return cached.value.deepCopy();
            return readLocalArray(path, key);
        }
        if (cached == null || !cached.isFresh()) scheduleRepositoryRefresh(false);
        return cached == null ? new JsonArray() : cached.value.deepCopy();
    }
    /**
     * Replace one JSON array in GitHub. Existing files are updated with their SHA;
     * missing files are created. GitHub rejects stale SHA values instead of silently
     * overwriting another writer's change.
     */
    public void writeArray(String relativePath, JsonArray data, String commitMessage)
            throws IOException, InterruptedException {
        String path = normalizePath(relativePath);
        Objects.requireNonNull(data, "data");
        Map<String, JsonArray> batch = BATCH.get();
        if (batch != null) { batch.put(path, data.deepCopy()); return; }
        if (localQaRoot != null) {
            Map<String, JsonArray> local = new LinkedHashMap<>();
            local.put(path, data);
            writeLocalArrays(local);
            return;
        }
        Map<String, JsonArray> oneFile = new LinkedHashMap<>();
        oneFile.put(path, data);
        GitHubJsonWriteBehind.enqueue(this, oneFile, safeCommitMessage(commitMessage, path));
    }

    /**
     * Atomically persist multiple JSON arrays in ONE GitHub commit.
     * Uses one GraphQL query for the branch head and one createCommitOnBranch mutation.
     * expectedHeadOid prevents silently committing against a stale branch head.
     */
    public void writeArrays(Map<String, JsonArray> arrays, String commitMessage)
            throws IOException, InterruptedException {
        if (arrays == null || arrays.isEmpty()) return;
        Map<String, JsonArray> normalized = new LinkedHashMap<>();
        for (Map.Entry<String, JsonArray> entry : arrays.entrySet()) {
            normalized.put(normalizePath(entry.getKey()), entry.getValue());
        }
        if (localQaRoot != null) {
            writeLocalArrays(normalized);
            return;
        }
        GitHubJsonWriteBehind.enqueue(this, normalized, safeCommitMessage(commitMessage, "multiple JSON files"));
    }

    /** Worker-only synchronous persistence path; callers must enqueue via writeArrays(). */
    void persistArraysNow(Map<String, JsonArray> arrays, String commitMessage)
            throws IOException, InterruptedException {
        if (arrays == null || arrays.isEmpty()) return;

        Map<String, JsonArray> normalized = new LinkedHashMap<>();
        JsonArray additions = new JsonArray();
        for (Map.Entry<String, JsonArray> entry : arrays.entrySet()) {
            String path = normalizePath(entry.getKey());
            JsonArray data = Objects.requireNonNull(entry.getValue(), "JSON array for " + path);
            String json = GSON.toJson(data);
            enforceLimit(path, json.getBytes(StandardCharsets.UTF_8).length);

            JsonObject addition = new JsonObject();
            addition.addProperty("path", path);
            // GraphQL GitObjectAddition.contents requires Base64-encoded UTF-8 bytes.
            addition.addProperty("contents", Base64.getEncoder().encodeToString(
                    json.getBytes(StandardCharsets.UTF_8)));
            additions.add(addition);
            normalized.put(path, data.deepCopy());
        }

        String branchQuery = "query($owner:String!, $name:String!) { "
                + "repository(owner:$owner, name:$name) { "
                + "defaultBranchRef { name target { oid } } } }";
        JsonObject queryVariables = new JsonObject();
        queryVariables.addProperty("owner", config.getOwner());
        queryVariables.addProperty("name", config.getRepo());
        JsonObject branchRoot = graphqlRequest(branchQuery, queryVariables, "read default branch");
        JsonObject repository = nestedObject(branchRoot, "data", "repository");
        JsonObject branch = repository == null ? null : objectOrNull(repository, "defaultBranchRef");
        JsonObject target = branch == null ? null : objectOrNull(branch, "target");
        if (branch == null || target == null || !branch.has("name")
                || !target.has("oid") || target.get("oid").isJsonNull()) {
            throw new IOException("GitHub repository has no readable default branch HEAD.");
        }
        String branchName = branch.get("name").getAsString();
        String headOid = target.get("oid").getAsString();

        JsonObject input = new JsonObject();
        JsonObject branchInput = new JsonObject();
        branchInput.addProperty("repositoryNameWithOwner", config.getOwner() + "/" + config.getRepo());
        branchInput.addProperty("branchName", branchName);
        input.add("branch", branchInput);

        JsonObject message = new JsonObject();
        message.addProperty("headline", safeCommitMessage(commitMessage, "multiple JSON files"));
        input.add("message", message);

        JsonObject fileChanges = new JsonObject();
        fileChanges.add("additions", additions);
        fileChanges.add("deletions", new JsonArray());
        input.add("fileChanges", fileChanges);
        input.addProperty("expectedHeadOid", headOid);

        JsonObject mutationVariables = new JsonObject();
        mutationVariables.add("input", input);
        String mutation = "mutation($input:CreateCommitOnBranchInput!) { "
                + "createCommitOnBranch(input:$input) { commit { oid } } }";
        JsonObject mutationRoot = graphqlRequest(mutation, mutationVariables, "commit JSON batch");
        JsonObject result = nestedObject(mutationRoot, "data", "createCommitOnBranch");
        JsonObject commit = result == null ? null : objectOrNull(result, "commit");
        if (commit == null || !commit.has("oid") || commit.get("oid").isJsonNull()) {
            throw new IOException("GitHub GraphQL did not confirm the JSON batch commit.");
        }

        // Cache publication happens at durable enqueue time. Do not republish this
        // older batch here: newer transactions may already be queued during the network call.
        System.out.println("[GearZone JSON batch] committed " + normalized.size()
                + " file(s) in one GitHub commit.");
    }

    private JsonObject graphqlRequest(String query, JsonObject variables, String action)
            throws IOException, InterruptedException {
        JsonObject payload = new JsonObject();
        payload.addProperty("query", query);
        payload.add("variables", variables);
        if (localQaRoot != null) throw new IOException("GitHub API diagnostics are disabled in LOCAL_QA.");
        HttpRequest request = authorizedRequest(URI.create("https://api.github.com/graphql"))
                .header("Accept", "application/vnd.github+json")
                .header("X-GitHub-Api-Version", API_VERSION)
                .header("Content-Type", "application/json; charset=utf-8")
                .POST(HttpRequest.BodyPublishers.ofString(GSON.toJson(payload), StandardCharsets.UTF_8))
                .build();
        HttpResponse<String> response = client.send(request,
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        requireSuccess(response.statusCode(), response.body(), action, "");
        JsonObject root = JsonParser.parseString(response.body()).getAsJsonObject();
        if (root.has("errors") && root.get("errors").isJsonArray()
                && root.getAsJsonArray("errors").size() > 0) {
            JsonObject first = root.getAsJsonArray("errors").get(0).getAsJsonObject();
            String detail = first.has("message") ? first.get("message").getAsString()
                    : "unknown GraphQL error";
            if (detail.length() > 300) detail = detail.substring(0, 300);
            throw new IOException("GitHub GraphQL " + action + " failed: " + detail);
        }
        return root;
    }

    private static JsonObject nestedObject(JsonObject root, String first, String second) {
        JsonObject outer = objectOrNull(root, first);
        return outer == null ? null : objectOrNull(outer, second);
    }

    private static JsonObject objectOrNull(JsonObject parent, String key) {
        return parent != null && parent.has(key) && parent.get(key).isJsonObject()
                ? parent.getAsJsonObject(key) : null;
    }

    private void scheduleRepositoryRefresh(boolean force) {
        if (localQaRoot != null) return;
        String repoKey = config.getRepositoryApiUrl();
        RepoSyncState state = REPO_SYNC.computeIfAbsent(repoKey, ignored -> new RepoSyncState());
        if (!state.refreshing.compareAndSet(false, true)) return;
        REFRESH_EXECUTOR.execute(() -> {
            try {
                refreshRepository(state, force);
            } catch (Exception ex) {
                System.err.println("[GearZone JSON cache] Background refresh failed: "
                        + ex.getClass().getSimpleName());
            } finally {
                state.refreshing.set(false);
            }
        });
    }

    /** One commit check per TTL, then only changed JSON blobs are downloaded. */
    private void refreshRepository(RepoSyncState state, boolean force)
            throws IOException, InterruptedException {
        URI commitUri = URI.create(config.getRepositoryApiUrl() + "/commits/" + state.branchName);
        HttpRequest.Builder commitBuilder = authorizedRequest(commitUri)
                .header("Accept", "application/vnd.github+json")
                .header("X-GitHub-Api-Version", API_VERSION);
        if (!force && state.commitEtag != null && !state.commitEtag.isBlank()) {
            commitBuilder.header("If-None-Match", state.commitEtag);
        }
        HttpResponse<String> commitResponse = client.send(commitBuilder.GET().build(),
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        if (commitResponse.statusCode() == 304) {
            renewRepositoryCache();
            return;
        }
        requireSuccess(commitResponse.statusCode(), commitResponse.body(), "check branch commit", DATA_BRANCH);
        JsonObject commit = JsonParser.parseString(commitResponse.body()).getAsJsonObject();
        String latestCommit = commit.has("sha") ? commit.get("sha").getAsString() : null;
        JsonObject commitObject = objectOrNull(commit, "commit");
        JsonObject treeObject = objectOrNull(commitObject, "tree");
        if (latestCommit == null || treeObject == null || !treeObject.has("sha")) {
            throw new IOException("GitHub latest commit response has no tree SHA.");
        }
        String responseEtag = commitResponse.headers().firstValue("ETag").orElse(state.commitEtag);
        String latestTree = treeObject.get("sha").getAsString();
        if (latestCommit.equals(state.commitSha) && latestTree.equals(state.treeSha)) {
            state.commitEtag = responseEtag;
            renewRepositoryCache();
            return;
        }

        URI treeUri = URI.create(config.getRepositoryApiUrl() + "/git/trees/" + latestTree + "?recursive=1");
        HttpRequest treeRequest = authorizedRequest(treeUri)
                .header("Accept", "application/vnd.github+json")
                .header("X-GitHub-Api-Version", API_VERSION).GET().build();
        HttpResponse<String> treeResponse = client.send(treeRequest,
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        requireSuccess(treeResponse.statusCode(), treeResponse.body(), "read branch tree", DATA_BRANCH);
        JsonObject treeRoot = JsonParser.parseString(treeResponse.body()).getAsJsonObject();
        if (treeRoot.has("truncated") && treeRoot.get("truncated").getAsBoolean()) {
            throw new IOException("GitHub repository tree is truncated; refusing an incomplete cache refresh.");
        }

        Map<String, String> latestBlobs = new LinkedHashMap<>();
        JsonArray treeEntries = treeRoot.getAsJsonArray("tree");
        if (treeEntries != null) for (JsonElement element : treeEntries) {
            if (!element.isJsonObject()) continue;
            JsonObject item = element.getAsJsonObject();
            if (!item.has("path") || !item.has("type") || !"blob".equals(item.get("type").getAsString())) continue;
            String path = item.get("path").getAsString();
            if (!path.toLowerCase().endsWith(".json") || !item.has("sha")) continue;
            latestBlobs.put(path, item.get("sha").getAsString());
        }

        Map<String, JsonArray> staged = new LinkedHashMap<>();
        Map<String, String> previous = state.blobShas;
        Map<String, CompletableFuture<JsonArray>> downloads = new LinkedHashMap<>();
        for (Map.Entry<String, String> entry : latestBlobs.entrySet()) {
            String oldSha = previous.get(entry.getKey());
            if (entry.getValue().equals(oldSha)) continue;
            downloads.put(entry.getKey(), CompletableFuture.supplyAsync(
                    () -> downloadJsonBlob(entry.getKey(), entry.getValue()), BLOB_DOWNLOAD_EXECUTOR));
        }
        for (Map.Entry<String, CompletableFuture<JsonArray>> entry : downloads.entrySet()) {
            try {
                staged.put(entry.getKey(), entry.getValue().join());
            } catch (CompletionException ex) {
                Throwable cause = ex.getCause();
                if (cause instanceof RuntimeException) throw (RuntimeException) cause;
                throw new IOException("Unable to download changed JSON file: " + entry.getKey(), cause);
            }
        }

        // Publish only after every changed blob was downloaded and validated.
        for (Map.Entry<String, JsonArray> entry : staged.entrySet()) {
            READ_CACHE.put(config.getRepositoryApiUrl() + "/" + entry.getKey(), new CacheEntry(entry.getValue(), null));
        }
        for (String oldPath : previous.keySet()) {
            if (!latestBlobs.containsKey(oldPath)) READ_CACHE.remove(config.getRepositoryApiUrl() + "/" + oldPath);
        }
        state.blobShas = new ConcurrentHashMap<>(latestBlobs);
        state.treeSha = latestTree;
        state.commitSha = latestCommit;
        state.commitEtag = responseEtag;
        renewRepositoryCache();
        System.out.println("[GearZone JSON cache] refreshed " + staged.size()
                + " changed JSON file(s) from commit " + latestCommit.substring(0, 7) + ".");
    }

    private JsonArray downloadJsonBlob(String path, String sha) {
        try {
            URI blobUri = URI.create(config.getRepositoryApiUrl() + "/git/blobs/" + sha);
            HttpRequest request = authorizedRequest(blobUri)
                    .header("Accept", "application/vnd.github+json")
                    .header("X-GitHub-Api-Version", API_VERSION).GET().build();
            HttpResponse<String> response = client.send(request,
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            requireSuccess(response.statusCode(), response.body(), "download changed JSON", path);
            JsonObject blob = JsonParser.parseString(response.body()).getAsJsonObject();
            if (!blob.has("content") || blob.get("content").isJsonNull()) {
                throw new IOException("GitHub blob response has no content: " + path);
            }
            byte[] bytes = Base64.getMimeDecoder().decode(blob.get("content").getAsString());
            enforceLimit(path, bytes.length);
            JsonElement parsed = JsonParser.parseString(new String(bytes, StandardCharsets.UTF_8));
            if (!parsed.isJsonArray()) throw new IOException("Expected a JSON array in repository file: " + path);
            return parsed.getAsJsonArray();
        } catch (IOException | InterruptedException ex) {
            if (ex instanceof InterruptedException) Thread.currentThread().interrupt();
            throw new CompletionException(ex);
        }
    }

    private void renewRepositoryCache() {
        String prefix = config.getRepositoryApiUrl() + "/";
        for (Map.Entry<String, CacheEntry> entry : READ_CACHE.entrySet()) {
            if (entry.getKey().startsWith(prefix)) entry.getValue().renew();
        }
    }
    private JsonArray readLocalArray(String relativePath, String cacheKey) throws IOException {
        Path file = resolveLocalPath(relativePath);
        JsonArray result;
        if (!Files.isRegularFile(file)) {
            result = new JsonArray();
        } else {
            byte[] bytes = Files.readAllBytes(file);
            enforceLimit(relativePath, bytes.length);
            JsonElement parsed = JsonParser.parseString(new String(bytes, StandardCharsets.UTF_8));
            if (!parsed.isJsonArray()) throw new IOException("Expected a JSON array in LOCAL_QA file: " + relativePath);
            result = parsed.getAsJsonArray();
        }
        READ_CACHE.put(cacheKey, new CacheEntry(result, null));
        return result.deepCopy();
    }

    private Path resolveLocalPath(String relativePath) throws IOException {
        Path target = localQaRoot.resolve(relativePath).normalize();
        if (!target.startsWith(localQaRoot)) throw new IOException("Invalid LOCAL_QA path.");
        return target;
    }

    /** Stage all JSON tables before replacing files; roll back if a replacement fails. */
    private void writeLocalArrays(Map<String, JsonArray> arrays) throws IOException {
        Map<Path, Path> staged = new LinkedHashMap<>();
        Map<Path, byte[]> originals = new LinkedHashMap<>();
        try {
            for (Map.Entry<String, JsonArray> entry : arrays.entrySet()) {
                Path target = resolveLocalPath(entry.getKey());
                Path parent = target.getParent();
                if (parent != null) Files.createDirectories(parent);
                originals.put(target, Files.exists(target) ? Files.readAllBytes(target) : null);
                byte[] bytes = GSON.toJson(entry.getValue()).getBytes(StandardCharsets.UTF_8);
                enforceLimit(entry.getKey(), bytes.length);
                Path temp = target.resolveSibling(target.getFileName() + ".qa-tmp-" + UUID.randomUUID());
                Files.write(temp, bytes, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE);
                staged.put(target, temp);
            }
            for (Map.Entry<Path, Path> entry : staged.entrySet()) {
                try {
                    Files.move(entry.getValue(), entry.getKey(),
                            StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
                } catch (java.nio.file.AtomicMoveNotSupportedException ex) {
                    Files.move(entry.getValue(), entry.getKey(), StandardCopyOption.REPLACE_EXISTING);
                }
            }
            Map<String, JsonArray> published = new LinkedHashMap<>();
            for (Map.Entry<String, JsonArray> entry : arrays.entrySet()) published.put(entry.getKey(), entry.getValue().deepCopy());
            publishCachedArrays(published);
        } catch (Exception failure) {
            for (Map.Entry<Path, byte[]> entry : originals.entrySet()) {
                try {
                    if (entry.getValue() == null) Files.deleteIfExists(entry.getKey());
                    else {
                        Path restore = entry.getKey().resolveSibling(entry.getKey().getFileName() + ".qa-restore-" + UUID.randomUUID());
                        Files.write(restore, entry.getValue(), StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE);
                        Files.move(restore, entry.getKey(), StandardCopyOption.REPLACE_EXISTING);
                    }
                } catch (Exception rollback) { failure.addSuppressed(rollback); }
            }
            if (failure instanceof IOException) throw (IOException) failure;
            throw new IOException("LOCAL_QA JSON transaction failed.", failure);
        } finally {
            for (Path temp : staged.values()) try { Files.deleteIfExists(temp); } catch (IOException ignored) {}
        }
    }

    private String cacheKey(String path) {
        if (localQaRoot != null) return "LOCAL_QA:" + localQaRoot + "/" + path;
        return config.getRepositoryApiUrl() + "/" + path;
    }

    /** Publish durable outbox snapshots into the process cache before serving reads. */
    void publishCachedArrays(Map<String, JsonArray> arrays) {
        if (arrays == null) return;
        for (Map.Entry<String, JsonArray> entry : arrays.entrySet()) {
            String path = normalizePath(entry.getKey());
            String key = cacheKey(path);
            READ_CACHE.put(key, new CacheEntry(entry.getValue(), null));
        }
    }

    /**
     * Start the single background repository refresh during web-app startup and wait
     * for its first snapshot before Tomcat begins serving requests. This keeps cold
     * startup pages populated while every subsequent HTTP read remains RAM-only.
     */
    public static void preloadAsync(String... relativePaths) {
        if (relativePaths == null || relativePaths.length == 0 || GitHubConfig.isLocalQaEnabled()) return;
        try {
            GitHubJsonStore store = new GitHubJsonStore(GitHubConfig.load());
            store.scheduleRepositoryRefresh(false);
            RepoSyncState state = REPO_SYNC.get(store.config.getRepositoryApiUrl());
            long deadline = System.currentTimeMillis() + 60_000L;
            while (state != null && state.refreshing.get() && System.currentTimeMillis() < deadline) {
                Thread.sleep(50L);
            }
            if (state == null || state.commitSha == null) {
                System.err.println("[GearZone JSON cache] Startup snapshot was not completed; "
                        + "the next read will retry in background.");
            }
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            System.err.println("[GearZone JSON cache] Startup warm-up wait was interrupted.");
        } catch (RuntimeException ex) {
            System.err.println("[GearZone JSON cache] Startup warm-up could not start: "
                    + ex.getClass().getSimpleName());
        }
    }
    /**
     * One-round-trip diagnostic: verify private-repository access and read a JSON file
     * through GitHub GraphQL. This avoids the former REST metadata + Contents two-call flow.
     */
    public JsonArray checkPrivateRepositoryAndReadArray(String relativePath)
            throws IOException, InterruptedException {
        String path = normalizePath(relativePath);
        String expression = "HEAD:" + path;
        String query = "query { repository(owner: \"" + config.getOwner()
                + "\", name: \"" + config.getRepo()
                + "\") { isPrivate object(expression: \"" + expression
                + "\") { ... on Blob { text } } } }";
        JsonObject payload = new JsonObject();
        payload.addProperty("query", query);
        if (localQaRoot != null) throw new IOException("GitHub API diagnostics are disabled in LOCAL_QA.");
        HttpRequest request = authorizedRequest(URI.create("https://api.github.com/graphql"))
                .header("Accept", "application/vnd.github+json")
                .header("X-GitHub-Api-Version", API_VERSION)
                .header("Content-Type", "application/json; charset=utf-8")
                .POST(HttpRequest.BodyPublishers.ofString(GSON.toJson(payload), StandardCharsets.UTF_8))
                .build();
        HttpResponse<String> response = client.send(request,
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        requireSuccess(response.statusCode(), response.body(), "check private repository and read", path);
        JsonObject root = JsonParser.parseString(response.body()).getAsJsonObject();
        if (root.has("errors") && root.getAsJsonArray("errors").size() > 0) {
            throw new IOException("GitHub GraphQL rejected the diagnostic query.");
        }
        JsonObject data = root.has("data") && root.get("data").isJsonObject()
                ? root.getAsJsonObject("data") : null;
        JsonObject repository = data != null && data.has("repository")
                && data.get("repository").isJsonObject() ? data.getAsJsonObject("repository") : null;
        if (repository == null || !repository.has("isPrivate")
                || !repository.get("isPrivate").getAsBoolean()) {
            throw new IOException("Repository is unavailable or is not private.");
        }
        JsonObject blob = repository.has("object") && repository.get("object").isJsonObject()
                ? repository.getAsJsonObject("object") : null;
        if (blob == null || !blob.has("text") || blob.get("text").isJsonNull()) {
            throw new IOException("Repository file is missing or is not a readable text blob: " + path);
        }
        JsonElement parsed = JsonParser.parseString(blob.get("text").getAsString());
        if (!parsed.isJsonArray()) throw new IOException("Expected a JSON array in repository file: " + path);
        JsonArray result = parsed.getAsJsonArray();
        READ_CACHE.put(cacheKey(path), new CacheEntry(result, null));
        return result.deepCopy();
    }

    /** Check that the repository is reachable and that the configured token can read it. */
    public boolean checkRepositoryAccess() throws IOException, InterruptedException {
        if (localQaRoot != null) throw new IOException("GitHub API access is disabled in LOCAL_QA.");
        HttpRequest request = authorizedRequest(URI.create(config.getRepositoryApiUrl()))
                .header("Accept", "application/vnd.github+json")
                .header("X-GitHub-Api-Version", API_VERSION)
                .GET().build();
        HttpResponse<String> response = client.send(request,
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        requireSuccess(response.statusCode(), response.body(), "check repository access", "");
        JsonObject repository = JsonParser.parseString(response.body()).getAsJsonObject();
        RepoSyncState sync = REPO_SYNC.computeIfAbsent(config.getRepositoryApiUrl(), ignored -> new RepoSyncState());
        if (repository.has("default_branch") && !repository.get("default_branch").isJsonNull()) {
            sync.branchName = repository.get("default_branch").getAsString();
        }
        return repository.has("private") && repository.get("private").getAsBoolean();
    }

    /** Upload a real binary asset to the private repository using GitHub Contents API. */
    public void uploadBinary(String relativePath, byte[] bytes, String commitMessage)
            throws IOException, InterruptedException {
        String path = normalizeAssetPath(relativePath);
        Objects.requireNonNull(bytes, "bytes");
        if (localQaRoot != null) {
            Path target = resolveLocalPath(path);
            Path parent = target.getParent();
            if (parent != null) Files.createDirectories(parent);
            Files.write(target, bytes, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE);
            return;
        }
        JsonObject existing = requestMetadata(path, null).metadata;
        JsonObject payload = new JsonObject();
        payload.addProperty("message", safeCommitMessage(commitMessage, path));
        payload.addProperty("content", Base64.getEncoder().encodeToString(bytes));
        if (existing != null && existing.has("sha") && !existing.get("sha").isJsonNull()) payload.addProperty("sha", existing.get("sha").getAsString());
        HttpRequest request = authorizedRequest(contentsUri(path)).header("Accept", "application/vnd.github+json").header("X-GitHub-Api-Version", API_VERSION).header("Content-Type", "application/json; charset=utf-8").PUT(HttpRequest.BodyPublishers.ofString(GSON.toJson(payload), StandardCharsets.UTF_8)).build();
        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        requireSuccess(response.statusCode(), response.body(), "upload binary asset", path);
    }

    public byte[] readBinary(String relativePath) throws IOException, InterruptedException {
        String path = normalizeAssetPath(relativePath);
        if (localQaRoot != null) {
            Path target = resolveLocalPath(path);
            if (!Files.isRegularFile(target)) throw new IOException("LOCAL_QA binary asset not found: " + path);
            return Files.readAllBytes(target);
        }
        return requestRaw(path);
    }

    private static String normalizeAssetPath(String input) {
        if (input == null) throw new IllegalArgumentException("Asset path is required.");
        String path = input.replace((char)92, '/'); while (path.startsWith("/")) path = path.substring(1);
        if (!path.startsWith("upload/") || path.contains("..") || path.length() > 240 || path.endsWith("/")) throw new IllegalArgumentException("Invalid image asset path.");
        return path;
    }
    private MetadataResponse requestMetadata(String path, String cachedEtag) throws IOException, InterruptedException {
        HttpRequest.Builder builder = authorizedRequest(contentsUri(path))
                .header("Accept", "application/vnd.github+json")
                .header("X-GitHub-Api-Version", API_VERSION);
        if (cachedEtag != null && !cachedEtag.isBlank()) builder.header("If-None-Match", cachedEtag);
        HttpResponse<String> response = client.send(builder.GET().build(),
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        String etag = response.headers().firstValue("ETag").orElse(cachedEtag);
        if (response.statusCode() == 304) return new MetadataResponse(null, etag, true);
        if (response.statusCode() == 404) return new MetadataResponse(null, etag, false);
        requireSuccess(response.statusCode(), response.body(), "read metadata", path);
        JsonElement parsed = JsonParser.parseString(response.body());
        if (!parsed.isJsonObject()) throw new IOException("GitHub returned a non-file response for: " + path);
        return new MetadataResponse(parsed.getAsJsonObject(), etag, false);
    }

    private byte[] requestRaw(String path) throws IOException, InterruptedException {
        HttpRequest request = authorizedRequest(contentsUri(path))
                .header("Accept", "application/vnd.github.raw+json")
                .header("X-GitHub-Api-Version", API_VERSION)
                .GET().build();
        HttpResponse<byte[]> response = client.send(request, HttpResponse.BodyHandlers.ofByteArray());
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            String detail = new String(response.body(), StandardCharsets.UTF_8);
            requireSuccess(response.statusCode(), detail, "read raw file", path);
        }
        return response.body();
    }

    private HttpRequest.Builder authorizedRequest(URI uri) {
        return HttpRequest.newBuilder(uri)
                .timeout(Duration.ofSeconds(60))
                .header("Authorization", "Bearer " + config.getToken())
                .header("User-Agent", "GearZoneJson/1.0");
    }

    private URI contentsUri(String path) {
        String[] segments = path.split("/");
        StringBuilder encoded = new StringBuilder();
        for (String segment : segments) {
            if (encoded.length() > 0) encoded.append('/');
            encoded.append(URLEncoder.encode(segment, StandardCharsets.UTF_8).replace("+", "%20"));
        }
        return URI.create(config.getRepositoryApiUrl() + "/contents/" + encoded);
    }

    private static String normalizePath(String input) {
        if (input == null || input.isBlank()) {
            throw new IllegalArgumentException("JSON repository path is required.");
        }
        String path = input.replace('\\', '/');
        while (path.startsWith("/")) path = path.substring(1);
        if (path.isBlank() || path.contains("../") || path.equals("..")
                || path.startsWith("../") || path.contains("/..")) {
            throw new IllegalArgumentException("Invalid JSON repository path.");
        }
        if (!path.toLowerCase().endsWith(".json")) {
            throw new IllegalArgumentException("Only .json files are allowed: " + path);
        }
        return path;
    }

    private void enforceLimit(String path, long bytes) throws IOException {
        if (bytes > config.getJsonLimitBytes()) {
            throw new IOException("JSON file exceeds JSON_LIMIT (" + config.getJsonLimitMiB()
                    + " MiB): " + path + " (" + bytes + " bytes).");
        }
    }

    private static String safeCommitMessage(String message, String path) {
        if (message == null || message.isBlank()) {
            return "Update JSON data: " + path;
        }
        String clean = message.replace('\r', ' ').replace('\n', ' ').trim();
        return clean.length() > 180 ? clean.substring(0, 180) : clean;
    }

    private static void requireSuccess(int status, String body, String action, String path)
            throws IOException {
        if (status >= 200 && status < 300) return;
        String detail = body == null ? "" : body.replaceAll("\\s+", " ").trim();
        if (detail.length() > 350) detail = detail.substring(0, 350);
        throw new IOException("GitHub API " + action + " failed (HTTP " + status + ")"
                + (path == null || path.isBlank() ? "" : " for " + path)
                + (detail.isBlank() ? "." : ": " + detail));
    }
}
