package fourSome.util;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.lang.reflect.Method;
import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/** Reflection mapper for simple JSON-backed lookup DAOs. */
public final class JsonTableAccess {
    private static final GitHubJsonStore STORE = new GitHubJsonStore(GitHubConfig.load());
    private static final ConcurrentMap<Class<?>, ConcurrentMap<String, Method>> SETTER_CACHE =
            new ConcurrentHashMap<>();

    private JsonTableAccess() {}

    public static <T> List<T> list(String table, Class<T> type) throws Exception {
        JsonArray rows = STORE.readArray(table + ".json");
        List<T> result = new ArrayList<>();
        for (JsonElement element : rows) {
            if (!element.isJsonObject()) continue;
            T model = type.getDeclaredConstructor().newInstance();
            JsonObject row = element.getAsJsonObject();
            for (var entry : row.entrySet()) {
                String setterName = "set" + Character.toUpperCase(toCamel(entry.getKey()).charAt(0))
                        + toCamel(entry.getKey()).substring(1);
                Method setter = findSetter(type, setterName);
                if (setter == null) continue;
                Object value = convert(entry.getValue(), setter.getParameterTypes()[0]);
                if (value != null || !setter.getParameterTypes()[0].isPrimitive()) {
                    setter.invoke(model, value);
                }
            }
            result.add(model);
        }
        return result;
    }

    public static <T> List<T> listActive(String table, Class<T> type) throws Exception {
        List<T> all = list(table, type);
        List<T> result = new ArrayList<>();
        for (T item : all) {
            try {
                Object status = type.getMethod("getStatus").invoke(item);
                if ("ACTIVE".equalsIgnoreCase(String.valueOf(status))) result.add(item);
            } catch (NoSuchMethodException ignored) {
                result.add(item);
            }
        }
        return result;
    }

    private static Method findSetter(Class<?> type, String name) {
        return SETTER_CACHE.computeIfAbsent(type, key -> new ConcurrentHashMap<>())
                .computeIfAbsent(name, setterName -> {
                    for (Method method : type.getMethods()) {
                        if (method.getName().equals(setterName) && method.getParameterCount() == 1) return method;
                    }
                    return null;
                });
    }

    private static String toCamel(String key) {
        StringBuilder out = new StringBuilder();
        boolean upper = false;
        for (char c : key.toCharArray()) {
            if (c == '_') upper = true;
            else { out.append(upper ? Character.toUpperCase(c) : c); upper = false; }
        }
        return out.toString();
    }

    private static Object convert(JsonElement e, Class<?> target) {
        if (e == null || e.isJsonNull()) return null;
        try {
            if (target == String.class) return e.getAsString();
            if (target == int.class || target == Integer.class) return e.getAsInt();
            if (target == long.class || target == Long.class) return e.getAsLong();
            if (target == double.class || target == Double.class) return e.getAsDouble();
            if (target == float.class || target == Float.class) return e.getAsFloat();
            if (target == short.class || target == Short.class) return e.getAsShort();
            if (target == boolean.class || target == Boolean.class) return e.getAsBoolean();
            if (target == BigDecimal.class) return e.getAsBigDecimal();
            if (target == Date.class || target == java.sql.Date.class || target == Timestamp.class) {
                String raw = e.getAsString();
                Instant instant;
                try { instant = Instant.parse(raw); }
                catch (Exception ignored) {
                    try { instant = OffsetDateTime.parse(raw).toInstant(); }
                    catch (Exception ignored2) {
                        try { instant = LocalDateTime.parse(raw).atZone(ZoneId.of("Asia/Ho_Chi_Minh")).toInstant(); }
                        catch (Exception ignored3) { instant = LocalDate.parse(raw).atStartOfDay(ZoneId.of("Asia/Ho_Chi_Minh")).toInstant(); }
                    }
                }
                if (target == java.sql.Date.class) return new java.sql.Date(instant.toEpochMilli());
                if (target == Timestamp.class) return Timestamp.from(instant);
                return Date.from(instant);
            }
            if (target.isEnum()) return Enum.valueOf((Class) target, e.getAsString().toUpperCase(Locale.ROOT));
        } catch (Exception ignored) { return null; }
        return null;
    }

    public static JsonArray rows(String table) throws Exception {
        return STORE.readArray(table + ".json");
    }

    public static void save(String table, JsonArray rows, String message) throws Exception {
        STORE.writeArray(table + ".json", rows, message);
    }

    public static int nextId(JsonArray rows, String idColumn) {
        int max = 0;
        for (JsonElement e : rows) {
            if (e.isJsonObject() && e.getAsJsonObject().has(idColumn)
                    && !e.getAsJsonObject().get(idColumn).isJsonNull()) {
                max = Math.max(max, e.getAsJsonObject().get(idColumn).getAsInt());
            }
        }
        return max + 1;
    }

    public static JsonObject find(JsonArray rows, String key, Object value) {
        for (JsonElement e : rows) {
            if (!e.isJsonObject()) continue;
            JsonElement actual = e.getAsJsonObject().get(key);
            if (actual == null || actual.isJsonNull()) continue;
            if (String.valueOf(value).equals(actual.getAsString())) return e.getAsJsonObject();
        }
        return null;
    }

    public static boolean set(String table, String idColumn, Object id,
            java.util.Map<String, ?> values, String message) throws Exception {
        JsonArray rows = rows(table);
        JsonObject row = find(rows, idColumn, id);
        if (row == null) return false;
        for (var entry : values.entrySet()) {
            Object value = entry.getValue();
            if (value == null) row.add(entry.getKey(), null);
            else if (value instanceof Boolean b) row.addProperty(entry.getKey(), b);
            else if (value instanceof Number n) row.addProperty(entry.getKey(), n);
            else row.addProperty(entry.getKey(), String.valueOf(value));
        }
        save(table, rows, message);
        return true;
    }

    public static boolean insert(String table, String idColumn, JsonObject row, String message)
            throws Exception {
        JsonArray rows = rows(table);
        if (!row.has(idColumn) || row.get(idColumn).isJsonNull()) {
            row.addProperty(idColumn, nextId(rows, idColumn));
        }
        rows.add(row);
        save(table, rows, message);
        return true;
    }

    public static boolean exists(String table, String column, Object value, String excludeColumn,
            Object excludeValue) throws Exception {
        for (JsonElement e : rows(table)) {
            if (!e.isJsonObject()) continue;
            JsonObject row = e.getAsJsonObject();
            JsonElement v = row.get(column);
            if (v == null || v.isJsonNull() || !String.valueOf(value).equalsIgnoreCase(v.getAsString())) continue;
            if (excludeColumn != null) {
                JsonElement ex = row.get(excludeColumn);
                if (ex != null && !ex.isJsonNull() && String.valueOf(excludeValue).equals(ex.getAsString())) continue;
            }
            return true;
        }
        return false;
    }
    public static <T> List<T> listOrdered(String table, Class<T> type, String column, boolean descending) throws Exception {
        List<T> result = list(table, type);
        String camel = toCamel(column);
        String getter = "get" + Character.toUpperCase(camel.charAt(0)) + camel.substring(1);
        java.util.Comparator<T> comparator = (a,b) -> { try { Object av=type.getMethod(getter).invoke(a); Object bv=type.getMethod(getter).invoke(b); if(av==null)return bv==null?0:1; if(bv==null)return -1; int c=av instanceof Comparable?((Comparable)av).compareTo(bv):String.valueOf(av).compareTo(String.valueOf(bv)); return descending?-c:c; } catch(Exception ex){return 0;} };
        result.sort(comparator); return result;
    }}