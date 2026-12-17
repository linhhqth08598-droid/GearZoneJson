package fourSome.util;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/**
 * Safe configuration for the private GitHub JSON repository.
 *
 * Environment variables take precedence over local github.properties.
 * Secrets are never logged or included in toString().
 */
public final class GitHubConfig {
    private static final String DEFAULT_OWNER = "linhhqth08598-droid";
    private static final String DEFAULT_REPO = "GearZoneDataJson";
    private static final long DEFAULT_JSON_LIMIT_MIB = 50L;
    private static final String PROPERTIES_RESOURCE = "/github.properties";

    private final String owner;
    private final String repo;
    private final String token;
    private final long jsonLimitMiB;

    private GitHubConfig(String owner, String repo, String token, long jsonLimitMiB) {
        this.owner = owner;
        this.repo = repo;
        this.token = token;
        this.jsonLimitMiB = jsonLimitMiB;
    }

    /** LOCAL_QA is opt-in and deliberately avoids even loading GitHub credentials. */
    public static boolean isLocalQaEnabled() {
        String property = System.getProperty("gearzone.localQa");
        String environment = System.getenv("GEARZONE_LOCAL_QA");
        return Boolean.parseBoolean(property != null ? property : environment);
    }

    public static java.nio.file.Path localQaDataDirectory() {
        String configured = System.getProperty("gearzone.localQa.dataDir");
        if (configured == null || configured.isBlank()) configured = System.getenv("GEARZONE_LOCAL_QA_DATA_DIR");
        if (configured == null || configured.isBlank()) {
            configured = java.nio.file.Path.of(System.getProperty("user.dir"), "GearZoneDataJson").toString();
        }
        return java.nio.file.Path.of(configured).toAbsolutePath().normalize();
    }

    public static GitHubConfig load() {
        if (isLocalQaEnabled()) {
            return new GitHubConfig(DEFAULT_OWNER, DEFAULT_REPO, null, DEFAULT_JSON_LIMIT_MIB);
        }
        Properties properties = loadProperties();

        String owner = firstNonBlank(
                System.getenv("GITHUB_OWNER"),
                properties.getProperty("github.owner"),
                DEFAULT_OWNER);
        String repo = firstNonBlank(
                System.getenv("GITHUB_REPO"),
                properties.getProperty("github.repo"),
                DEFAULT_REPO);
        // Railway/OS environment variables have priority; local properties are fallback.
        String token = firstNonBlank(
                System.getenv("GITHUB_TOKEN"),
                properties.getProperty("github.token"),
                null);
        String limitText = firstNonBlank(
                System.getenv("JSON_LIMIT"),
                properties.getProperty("json.limit"),
                Long.toString(DEFAULT_JSON_LIMIT_MIB));

        if (owner == null || owner.isBlank()) {
            throw new IllegalStateException("Missing GitHub owner configuration.");
        }
        if (repo == null || repo.isBlank()) {
            throw new IllegalStateException("Missing GitHub repository configuration.");
        }
        if (token == null || token.isBlank()) {
            throw new IllegalStateException(
                    "GitHub token is missing. Set GITHUB_TOKEN or github.token in local github.properties.");
        }

        final long limit;
        try {
            limit = Long.parseLong(limitText.trim());
        } catch (NumberFormatException ex) {
            throw new IllegalStateException("JSON_LIMIT must be a positive integer in MiB.", ex);
        }
        if (limit < 1 || limit > 90) {
            throw new IllegalStateException("JSON_LIMIT must be between 1 and 90 MiB.");
        }
        return new GitHubConfig(owner.trim(), repo.trim(), token.trim(), limit);
    }

    private static Properties loadProperties() {
        Properties properties = new Properties();
        try (InputStream input = GitHubConfig.class.getResourceAsStream(PROPERTIES_RESOURCE)) {
            if (input != null) {
                properties.load(input);
            }
        } catch (IOException ex) {
            throw new IllegalStateException("Unable to load classpath github.properties.", ex);
        }

        // Keep local Tomcat credentials outside the exploded build directory. This
        // remains available while Ant cleans/recreates build/web during local builds.
        String catalinaBase = System.getProperty("catalina.base");
        if (catalinaBase != null && !catalinaBase.isBlank()) {
            java.nio.file.Path externalConfig = java.nio.file.Paths.get(catalinaBase)
                    .resolve("conf").resolve("gearzone").resolve("github.properties");
            String classpathToken = properties.getProperty("github.token");
            if ((classpathToken == null || classpathToken.isBlank())
                    && java.nio.file.Files.isRegularFile(externalConfig)) {
                try (InputStream input = java.nio.file.Files.newInputStream(externalConfig)) {
                    // Use the stable local config only when the packaged resource is absent.
                    properties.load(input);
                } catch (IOException ex) {
                    throw new IllegalStateException("Unable to load Tomcat conf/gearzone/github.properties.", ex);
                }
            }
        }
        return properties;
    }

    private static String firstNonBlank(String preferred, String fallback, String defaultValue) {
        if (preferred != null && !preferred.isBlank()) return preferred.trim();
        if (fallback != null && !fallback.isBlank()) return fallback.trim();
        return defaultValue;
    }

    public String getOwner() { return owner; }
    public String getRepo() { return repo; }

    /** Secret: never log or expose this value. */
    public String getToken() { return token; }

    public long getJsonLimitMiB() { return jsonLimitMiB; }
    public long getJsonLimitBytes() { return jsonLimitMiB * 1024L * 1024L; }

    public String getRepositoryApiUrl() {
        return "https://api.github.com/repos/" + owner + "/" + repo;
    }

    @Override
    public String toString() {
        return "GitHubConfig{owner='" + owner + "', repo='" + repo
                + "', token=[REDACTED], jsonLimitMiB=" + jsonLimitMiB + "}";
    }
}
