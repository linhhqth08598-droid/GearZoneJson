package fourSome.url;

import com.google.gson.JsonArray;
import fourSome.util.GitHubConfig;
import fourSome.util.GitHubJsonStore;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Read-only GitHub connection diagnostic.
 * Uses one GraphQL request to verify private-repository access and read parts.json.
 */
public final class JSONConnect {
    private static final DateTimeFormatter TIME =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss XXX");

    private JSONConnect() {}

    public static void main(String[] args) {
        System.exit(runCheck());
    }

    /** Returns 0 when connected and 2 when the check fails. */
    public static int runCheck() {
        long started = System.nanoTime();
        StringBuilder report = new StringBuilder();
        report.append("[").append(OffsetDateTime.now().format(TIME))
                .append("] GitHub connection check").append(System.lineSeparator());

        try {
            if (GitHubConfig.isLocalQaEnabled()) {
                report.append("STATUS=SKIPPED_LOCAL_QA").append(System.lineSeparator());
                report.append("GITHUB_API_CALLS=0").append(System.lineSeparator());
                report.append("TOTAL_MS=").append(elapsedMs(started)).append(System.lineSeparator());
                writeReport(report.toString());
                return 0;
            }
            GitHubConfig config = GitHubConfig.load();
            GitHubJsonStore store = new GitHubJsonStore(config);
            long requestStarted = System.nanoTime();
            JsonArray parts = store.checkPrivateRepositoryAndReadArray("parts.json");
            long requestMs = elapsedMs(requestStarted);
            long cacheStarted = System.nanoTime();
            JsonArray cachedParts = store.readArray("parts.json");
            long cacheReadMs = elapsedMs(cacheStarted);
            report.append("STATUS=CONNECTED").append(System.lineSeparator());
            report.append("REPOSITORY=").append(config.getOwner()).append("/")
                    .append(config.getRepo()).append(System.lineSeparator());
            report.append("ACCESS=PRIVATE_REPOSITORY_READ_OK").append(System.lineSeparator());
            report.append("DATA_READ=parts.json").append(System.lineSeparator());
            report.append("PARTS_RECORDS=").append(parts.size()).append(System.lineSeparator());
            report.append("API_ROUND_TRIPS=1").append(System.lineSeparator());
            report.append("API_REQUEST_MS=").append(requestMs).append(System.lineSeparator());
            report.append("CACHE_READ_MS=").append(cacheReadMs).append(System.lineSeparator());
            report.append("CACHE_RECORDS=").append(cachedParts.size()).append(System.lineSeparator());
            report.append("TOTAL_MS=").append(elapsedMs(started)).append(System.lineSeparator());
            report.append("TOKEN=REDACTED").append(System.lineSeparator());
            writeReport(report.toString());
            return 0;
        } catch (Exception ex) {
            report.append("STATUS=NOT_CONNECTED").append(System.lineSeparator());
            report.append("REASON=").append(safeMessage(ex)).append(System.lineSeparator());
            report.append("TOTAL_MS=").append(elapsedMs(started)).append(System.lineSeparator());
            report.append("TOKEN=REDACTED").append(System.lineSeparator());
            writeReport(report.toString());
            return 2;
        }
    }

    private static long elapsedMs(long startedNanos) {
        return (System.nanoTime() - startedNanos) / 1_000_000L;
    }

    private static String safeMessage(Exception ex) {
        String message = ex.getMessage();
        if (message == null || message.isBlank()) return ex.getClass().getSimpleName();
        return message.replaceAll("(?i)(token|authorization)[^,; ]*", "$1=[REDACTED]")
                .replace('\r', ' ').replace('\n', ' ');
    }

    private static void writeReport(String message) {
        System.out.print(message);
        Path log = Path.of(System.getProperty("gearzone.log.file",
                "build/logs/github-connection.log"));
        try {

            Path parent = log.toAbsolutePath().getParent();
            if (parent != null) Files.createDirectories(parent);
            Files.writeString(log, message + System.lineSeparator(),
                    StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
            System.out.println("LOG_FILE=" + log.toAbsolutePath());
        } catch (IOException ex) {
            System.out.println("LOG_FILE_WRITE=FAILED (" + ex.getClass().getSimpleName() + ")");
        }
    }
}
