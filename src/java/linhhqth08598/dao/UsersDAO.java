package linhhqth08598.dao;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import fourSome.model.Users;
import fourSome.util.GitHubConfig;
import fourSome.util.GitHubJsonStore;
import java.io.IOException;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Users DAO backed directly by users.json, user_roles.json and roles.json.
 * Password hashes are preserved as supplied; this DAO never logs credentials.
 */
public class UsersDAO {
    private static final GitHubJsonStore STORE =
            new GitHubJsonStore(GitHubConfig.load());

    private JsonArray read(String table) throws IOException, InterruptedException {
        return STORE.readArray(table + ".json");
    }

    private void write(String table, JsonArray rows, String message)
            throws IOException, InterruptedException {
        STORE.writeArray(table + ".json", rows, message);
    }

    private static String str(JsonObject row, String key) {
        JsonElement value = row.get(key);
        return value == null || value.isJsonNull() ? null : value.getAsString();
    }

    private static Integer integer(JsonObject row, String key) {
        JsonElement value = row.get(key);
        return value == null || value.isJsonNull() ? null : value.getAsInt();
    }

    private static Boolean bool(JsonObject row, String key) {
        JsonElement value = row.get(key);
        return value == null || value.isJsonNull() ? null : value.getAsBoolean();
    }

    private static Date date(String value) {
        if (value == null || value.isBlank()) return null;
        try {
            return Date.from(Instant.parse(value));
        } catch (Exception ignored) {
            try {
                return Date.from(LocalDateTime.parse(value, DateTimeFormatter.ISO_DATE_TIME)
                        .toInstant(ZoneOffset.UTC));
            } catch (Exception ignoredAgain) {
                return null;
            }
        }
    }

    private static String now() {
        return LocalDateTime.now(ZoneOffset.UTC).toString();
    }

    private static Users map(JsonObject row) {
        Users user = new Users();
        user.setUserId(integer(row, "user_id"));
        user.setEmail(str(row, "email"));
        user.setPhoneNumber(str(row, "phone_number"));
        user.setPasswordHash(str(row, "password_hash"));
        user.setFullName(str(row, "full_name"));
        user.setAvatarUrl(str(row, "avatar_url"));
        user.setIsEmailVerified(bool(row, "is_email_verified"));
        user.setIsPhoneVerified(bool(row, "is_phone_verified"));
        user.setLastLoginAt(date(str(row, "last_login_at")));
        user.setStatus(str(row, "status"));
        user.setCreatedAt(date(str(row, "created_at")));
        user.setUpdatedAt(date(str(row, "updated_at")));
        return user;
    }

    private static int id(JsonObject row) {
        Integer value = integer(row, "user_id");
        return value == null ? 0 : value;
    }

    private static JsonObject findRow(JsonArray rows, int userId) {
        for (JsonElement element : rows) {
            if (element.isJsonObject() && id(element.getAsJsonObject()) == userId) {
                return element.getAsJsonObject();
            }
        }
        return null;
    }

    private static int nextId(JsonArray rows) {
        int max = 0;
        for (JsonElement element : rows) {
            if (element.isJsonObject()) max = Math.max(max, id(element.getAsJsonObject()));
        }
        return max + 1;
    }

    private static void set(JsonObject row, String key, String value) {
        if (value == null) row.add(key, null); else row.addProperty(key, value);
    }

    private static void set(JsonObject row, String key, Boolean value) {
        if (value == null) row.add(key, null); else row.addProperty(key, value);
    }

    private static void set(JsonObject row, String key, Number value) {
        if (value == null) row.add(key, null); else row.addProperty(key, value);
    }

    private static JsonObject newRow(Users user, int userId) {
        JsonObject row = new JsonObject();
        row.addProperty("user_id", userId);
        set(row, "email", user.getEmail());
        set(row, "phone_number", user.getPhoneNumber());
        set(row, "password_hash", user.getPasswordHash());
        set(row, "full_name", user.getFullName());
        set(row, "avatar_url", user.getAvatarUrl());
        row.addProperty("is_email_verified",
                Boolean.TRUE.equals(user.getIsEmailVerified()));
        row.addProperty("is_phone_verified",
                Boolean.TRUE.equals(user.getIsPhoneVerified()));
        row.add("last_login_at", null);
        row.addProperty("status", user.getStatus() == null ? "ACTIVE" : user.getStatus());
        String timestamp = now();
        row.addProperty("created_at", timestamp);
        row.addProperty("updated_at", timestamp);
        return row;
    }

    private static List<Users> mapAll(JsonArray rows) {
        List<Users> users = new ArrayList<>();
        for (JsonElement element : rows) {
            if (element.isJsonObject()) users.add(map(element.getAsJsonObject()));
        }
        return users;
    }

    public Users findByEmail(String email) {
        if (email == null) return null;
        try {
            for (JsonElement element : read("users")) {
                if (element.isJsonObject()
                        && email.equalsIgnoreCase(str(element.getAsJsonObject(), "email"))) {
                    return map(element.getAsJsonObject());
                }
            }
        } catch (Exception ex) {
            logFailure("findByEmail", ex);
        }
        return null;
    }

    public Users findByPhone(String phone) {
        if (phone == null) return null;
        try {
            for (JsonElement element : read("users")) {
                if (element.isJsonObject()
                        && phone.equals(str(element.getAsJsonObject(), "phone_number"))) {
                    return map(element.getAsJsonObject());
                }
            }
        } catch (Exception ex) {
            logFailure("findByPhone", ex);
        }
        return null;
    }

    public Users findById(int userId) {
        try {
            JsonObject row = findRow(read("users"), userId);
            return row == null ? null : map(row);
        } catch (Exception ex) {
            logFailure("findById", ex);
            return null;
        }
    }

    public List<Users> getAll() {
        try {
            List<Users> result = mapAll(read("users"));
            result.sort(userOrder());
            return result;
        } catch (Exception ex) {
            logFailure("getAll", ex);
            return new ArrayList<>();
        }
    }

    public boolean insert(Users user) {
        return insertReturnId(user) > 0;
    }

    public int insertReturnId(Users user) {
        if (user == null) return 0;
        try {
            JsonArray rows = read("users");
            int userId = nextId(rows);
            rows.add(newRow(user, userId));
            write("users", rows, "Insert user " + userId);
            return userId;
        } catch (Exception ex) {
            logFailure("insertReturnId", ex);
            return 0;
        }
    }

    public boolean updateProfile(Users user) {
        if (user == null || user.getUserId() == null) return false;
        try {
            JsonArray rows = read("users");
            JsonObject row = findRow(rows, user.getUserId());
            if (row == null) return false;
            String oldPhone = str(row, "phone_number");
            String newPhone = user.getPhoneNumber();
            if (!java.util.Objects.equals(oldPhone, newPhone)) {
                row.addProperty("is_phone_verified", false);
            }
            set(row, "full_name", user.getFullName());
            set(row, "phone_number", newPhone);
            row.addProperty("updated_at", now());
            write("users", rows, "Update profile for user " + user.getUserId());
            return true;
        } catch (Exception ex) {
            logFailure("updateProfile", ex);
            return false;
        }
    }

    public boolean markPhoneVerified(int userId) {
        return updateFlag(userId, "is_phone_verified", true, "Verify phone");
    }

    public boolean markEmailVerified(int userId) {
        return updateFlag(userId, "is_email_verified", true, "Verify email");
    }

    private boolean updateFlag(int userId, String field, boolean value, String action) {
        try {
            JsonArray rows = read("users");
            JsonObject row = findRow(rows, userId);
            if (row == null) return false;
            row.addProperty(field, value);
            row.addProperty("updated_at", now());
            write("users", rows, action + " for user " + userId);
            return true;
        } catch (Exception ex) {
            logFailure(action, ex);
            return false;
        }
    }

    public boolean updatePassword(int userId, String newPasswordHash) {
        try {
            JsonArray rows = read("users");
            JsonObject row = findRow(rows, userId);
            if (row == null) return false;
            row.addProperty("password_hash", newPasswordHash);
            row.addProperty("updated_at", now());
            write("users", rows, "Update password hash for user " + userId);
            return true;
        } catch (Exception ex) {
            logFailure("updatePassword", ex);
            return false;
        }
    }

    public boolean updateLastLogin(int userId) {
        try {
            JsonArray rows = read("users");
            JsonObject row = findRow(rows, userId);
            if (row == null) return false;
            row.addProperty("last_login_at", now());
            write("users", rows, "Update last login for user " + userId);
            return true;
        } catch (Exception ex) {
            logFailure("updateLastLogin", ex);
            return false;
        }
    }

    public boolean updateAvatar(int userId, String avatarUrl) {
        try {
            JsonArray rows = read("users");
            JsonObject row = findRow(rows, userId);
            if (row == null) return false;
            set(row, "avatar_url", avatarUrl);
            row.addProperty("updated_at", now());
            write("users", rows, "Update avatar for user " + userId);
            return true;
        } catch (Exception ex) {
            logFailure("updateAvatar", ex);
            return false;
        }
    }

    public boolean updateStatus(int userId, String status) {
        try {
            JsonArray rows = read("users");
            JsonObject row = findRow(rows, userId);
            if (row == null) return false;
            row.addProperty("status", status);
            row.addProperty("updated_at", now());
            write("users", rows, "Update status for user " + userId);
            return true;
        } catch (Exception ex) {
            logFailure("updateStatus", ex);
            return false;
        }
    }

    public boolean adminUpdate(int userId, String fullName, String phone) {
        try {
            JsonArray rows = read("users");
            JsonObject row = findRow(rows, userId);
            if (row == null) return false;
            set(row, "full_name", fullName);
            String normalizedPhone = phone == null || phone.trim().isEmpty()
                    ? null : phone.trim();
            set(row, "phone_number", normalizedPhone);
            row.addProperty("updated_at", now());
            write("users", rows, "Admin update user " + userId);
            return true;
        } catch (Exception ex) {
            logFailure("adminUpdate", ex);
            return false;
        }
    }

    public List<Users> search(String keyword, String status, String roleCode,
            int offset, int limit) {
        List<Users> result = new ArrayList<>();
        try {
            String term = keyword == null ? "" : keyword.trim().toLowerCase(Locale.ROOT);
            JsonArray users = read("users");
            Set<Integer> matchingUserIds = roleCode == null || roleCode.isBlank()
                    ? null : usersWithRole(roleCode);
            for (JsonElement element : users) {
                if (!element.isJsonObject()) continue;
                JsonObject row = element.getAsJsonObject();
                if (status != null && !status.isBlank()
                        && !status.equals(str(row, "status"))) continue;
                if (matchingUserIds != null && !matchingUserIds.contains(id(row))) continue;
                if (!term.isEmpty()
                        && !contains(str(row, "full_name"), term)
                        && !contains(str(row, "email"), term)
                        && !contains(str(row, "phone_number"), term)) continue;
                result.add(map(row));
            }
            result.sort(userOrder());
            int from = Math.max(0, Math.min(offset, result.size()));
            int to = limit <= 0 ? from : Math.min(result.size(), from + limit);
            return new ArrayList<>(result.subList(from, to));
        } catch (Exception ex) {
            logFailure("search", ex);
            return result;
        }
    }

    public int count(String keyword, String status, String roleCode) {
        try {
            String term = keyword == null ? "" : keyword.trim().toLowerCase(Locale.ROOT);
            Set<Integer> matchingUserIds = roleCode == null || roleCode.isBlank()
                    ? null : usersWithRole(roleCode);
            int count = 0;
            for (JsonElement element : read("users")) {
                if (!element.isJsonObject()) continue;
                JsonObject row = element.getAsJsonObject();
                if (status != null && !status.isBlank()
                        && !status.equals(str(row, "status"))) continue;
                if (matchingUserIds != null && !matchingUserIds.contains(id(row))) continue;
                if (!term.isEmpty()
                        && !contains(str(row, "full_name"), term)
                        && !contains(str(row, "email"), term)
                        && !contains(str(row, "phone_number"), term)) continue;
                count++;
            }
            return count;
        } catch (Exception ex) {
            logFailure("count", ex);
            return 0;
        }
    }

    private Set<Integer> usersWithRole(String roleCode)
            throws IOException, InterruptedException {
        Set<Integer> roleIds = new HashSet<>();
        for (JsonElement element : read("roles")) {
            if (!element.isJsonObject()) continue;
            JsonObject role = element.getAsJsonObject();
            if (roleCode.equalsIgnoreCase(str(role, "role_code"))) {
                Integer roleId = integer(role, "role_id");
                if (roleId != null) roleIds.add(roleId);
            }
        }
        Set<Integer> userIds = new HashSet<>();
        for (JsonElement element : read("user_roles")) {
            if (!element.isJsonObject()) continue;
            JsonObject assignment = element.getAsJsonObject();
            if (!"ACTIVE".equalsIgnoreCase(str(assignment, "status"))) continue;
            Integer roleId = integer(assignment, "role_id");
            Integer userId = integer(assignment, "user_id");
            if (roleId != null && userId != null && roleIds.contains(roleId)) {
                userIds.add(userId);
            }
        }
        return userIds;
    }

    private static Comparator<Users> userOrder() {
        return Comparator.comparing(Users::getCreatedAt,
                Comparator.nullsLast(Comparator.reverseOrder()))
                .thenComparing(Users::getUserId,
                        Comparator.nullsLast(Comparator.reverseOrder()));
    }

    private static boolean contains(String value, String term) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(term);
    }

    private static void logFailure(String action, Exception ex) {
        String message = ex.getMessage();
        if (message == null) message = ex.getClass().getSimpleName();
        if (message.length() > 220) message = message.substring(0, 220);
        System.err.println("[UsersDAO." + action + "] " + message);
    }
}