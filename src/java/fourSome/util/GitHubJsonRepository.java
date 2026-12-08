package fourSome.util;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.reflect.TypeToken;
import java.io.IOException;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;

/**
 * Typed CRUD helper for one JSON array stored in the private GitHub data repository.
 * Domain-specific filtering and relationships remain in each DAO/service.
 */
public final class GitHubJsonRepository<T> {
    private static final Gson GSON = new GsonBuilder().disableHtmlEscaping().create();

    private final GitHubJsonStore store;
    private final String filePath;
    private final Type listType;
    private final Function<T, String> idExtractor;

    public GitHubJsonRepository(GitHubJsonStore store, String filePath,
            Class<T> modelType, Function<T, String> idExtractor) {
        this.store = Objects.requireNonNull(store, "store");
        this.filePath = Objects.requireNonNull(filePath, "filePath");
        Objects.requireNonNull(modelType, "modelType");
        this.idExtractor = Objects.requireNonNull(idExtractor, "idExtractor");
        this.listType = TypeToken.getParameterized(List.class, modelType).getType();
    }

    public synchronized List<T> findAll() throws IOException, InterruptedException {
        JsonArray json = store.readArray(filePath);
        List<T> values = GSON.fromJson(json, listType);
        return values == null ? new ArrayList<>() : new ArrayList<>(values);
    }

    public synchronized Optional<T> findById(String id) throws IOException, InterruptedException {
        if (id == null) return Optional.empty();
        return findAll().stream()
                .filter(item -> id.equals(idExtractor.apply(item)))
                .findFirst();
    }

    public synchronized void insert(T item) throws IOException, InterruptedException {
        Objects.requireNonNull(item, "item");
        String id = requiredId(item);
        List<T> values = findAll();
        if (values.stream().anyMatch(existing -> id.equals(idExtractor.apply(existing)))) {
            throw new IllegalStateException("Duplicate JSON record ID in " + filePath + ": " + id);
        }
        values.add(item);
        save(values, "Insert record " + id + " into " + filePath);
    }

    public synchronized boolean update(String id, T replacement)
            throws IOException, InterruptedException {
        Objects.requireNonNull(replacement, "replacement");
        if (id == null || !id.equals(requiredId(replacement))) {
            throw new IllegalArgumentException("Replacement record ID must match target ID.");
        }
        List<T> values = findAll();
        for (int i = 0; i < values.size(); i++) {
            if (id.equals(idExtractor.apply(values.get(i)))) {
                values.set(i, replacement);
                save(values, "Update record " + id + " in " + filePath);
                return true;
            }
        }
        return false;
    }

    public synchronized boolean delete(String id) throws IOException, InterruptedException {
        if (id == null) return false;
        List<T> values = findAll();
        boolean removed = values.removeIf(item -> id.equals(idExtractor.apply(item)));
        if (removed) save(values, "Delete record " + id + " from " + filePath);
        return removed;
    }

    public synchronized void replaceAll(List<T> values) throws IOException, InterruptedException {
        save(new ArrayList<>(Objects.requireNonNull(values, "values")),
                "Replace data in " + filePath);
    }

    private void save(List<T> values, String message) throws IOException, InterruptedException {
        JsonArray json = GSON.toJsonTree(values).getAsJsonArray();
        store.writeArray(filePath, json, message);
    }

    private String requiredId(T item) {
        String id = idExtractor.apply(item);
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("JSON record ID is required for " + filePath);
        }
        return id;
    }
}