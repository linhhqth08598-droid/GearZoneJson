package minhtbth08199.dao;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import fourSome.util.JsonTableAccess;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

public class PresetBuildDAO {
    private static final SecureRandom RANDOM = new SecureRandom();

    public static class Row {
        public int buildId;
        public String name;
        public String type;
        public Integer profileId;
        public double totalPrice;
        public double budget;
        public int performanceScore;

        public int getBuildId() { return buildId; }
        public String getName() { return name; }
        public String getType() { return type; }
        public Integer getProfileId() { return profileId; }
        public double getTotalPrice() { return totalPrice; }
        public double getBudget() { return budget; }
        public int getPerformanceScore() { return performanceScore; }
    }

    private static boolean isPresetRow(JsonObject row) {
        return row != null && row.has("is_preset_recommendation")
                && !row.get("is_preset_recommendation").isJsonNull()
                && row.get("is_preset_recommendation").getAsBoolean();
    }

    private static boolean isDeleted(JsonObject row) {
        return row != null && row.has("status") && !row.get("status").isJsonNull()
                && "DELETED".equalsIgnoreCase(row.get("status").getAsString());
    }

    private static String stringValue(JsonObject row, String key) {
        return row == null || !row.has(key) || row.get(key).isJsonNull()
                ? null : row.get(key).getAsString();
    }

    public int insert(String name, String type, Integer profileId, double budget, int score) throws Exception {
        byte[] bytes = new byte[24];
        RANDOM.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        JsonArray rows = JsonTableAccess.rows("pc_builds");
        JsonObject row = new JsonObject();
        int id = JsonTableAccess.nextId(rows, "build_id");
        row.addProperty("build_id", id);
        row.add("user_id", JsonNull.INSTANCE);
        row.addProperty("build_name", name);
        row.addProperty("share_token", token);
        nullable(row, "profile_id", profileId);
        row.addProperty("estimated_budget", budget);
        row.addProperty("total_price", 0);
        row.addProperty("is_compatible", true);
        row.addProperty("is_preset_recommendation", true);
        row.addProperty("recommendation_type", type);
        row.addProperty("status", "SAVED");
        row.addProperty("performance_score", score);
        row.addProperty("created_at", java.time.LocalDateTime.now().toString());
        rows.add(row);
        JsonTableAccess.save("pc_builds", rows, "Create preset build");
        return id;
    }

    public Integer findIdByName(String name) {
        try {
            for (JsonElement element : JsonTableAccess.rows("pc_builds")) {
                if (element == null || !element.isJsonObject()) continue;
                JsonObject row = element.getAsJsonObject();
                if (isPresetRow(row) && !isDeleted(row)
                        && Objects.equals(name, stringValue(row, "build_name"))) {
                    return row.get("build_id").getAsInt();
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return null;
    }

    public boolean isPreset(int id) {
        try {
            JsonObject row = find(id);
            return isPresetRow(row) && !isDeleted(row);
        } catch (Exception e) {
            return false;
        }
    }

    public boolean softDelete(int id) {
        return edit(id, row -> {
            if (!isPresetRow(row)) return false;
            row.addProperty("status", "DELETED");
            return true;
        });
    }

    public void setCopiedFrom(int id, int source) {
        edit(id, row -> {
            row.addProperty("copied_from_build_id", source);
            return true;
        });
    }

    public void updateScore(int id, int score) {
        edit(id, row -> {
            row.addProperty("performance_score", score);
            return true;
        });
    }

    public List<Row> list(String type, Integer profile, Double min, Double max) {
        List<Row> out = new ArrayList<>();
        try {
            for (JsonElement element : JsonTableAccess.rows("pc_builds")) {
                if (element == null || !element.isJsonObject()) continue;
                JsonObject row = element.getAsJsonObject();

                // pc_builds also contains ordinary user builds created before preset flags existed.
                // Missing/null is_preset_recommendation must skip that row, not abort the whole listing.
                if (!isPresetRow(row) || isDeleted(row)) continue;

                String rowType = stringValue(row, "recommendation_type");
                if (type != null && !type.equals(rowType)) continue;

                if (profile != null) {
                    if (!row.has("profile_id") || row.get("profile_id").isJsonNull()
                            || row.get("profile_id").getAsInt() != profile) continue;
                }

                double budget = row.has("estimated_budget") && !row.get("estimated_budget").isJsonNull()
                        ? row.get("estimated_budget").getAsDouble() : 0;
                if (min != null && budget < min) continue;
                if (max != null && budget > max) continue;

                Row item = new Row();
                item.buildId = row.get("build_id").getAsInt();
                item.name = stringValue(row, "build_name");
                item.type = rowType;
                item.profileId = row.has("profile_id") && !row.get("profile_id").isJsonNull()
                        ? row.get("profile_id").getAsInt() : null;
                item.totalPrice = row.has("total_price") && !row.get("total_price").isJsonNull()
                        ? row.get("total_price").getAsDouble() : 0;
                item.budget = budget;
                item.performanceScore = row.has("performance_score") && !row.get("performance_score").isJsonNull()
                        ? row.get("performance_score").getAsInt() : 0;
                out.add(item);
            }
        } catch (Exception e) {
            // One malformed legacy row should not hide all otherwise valid preset records.
            e.printStackTrace();
        }
        out.sort(Comparator.comparingDouble(item -> item.budget));
        return out;
    }

    private JsonObject find(int id) throws Exception {
        for (JsonElement element : JsonTableAccess.rows("pc_builds")) {
            if (element != null && element.isJsonObject()
                    && element.getAsJsonObject().has("build_id")
                    && element.getAsJsonObject().get("build_id").getAsInt() == id) {
                return element.getAsJsonObject();
            }
        }
        return null;
    }

    private interface Change {
        boolean apply(JsonObject row);
    }

    private boolean edit(int id, Change change) {
        try {
            JsonArray rows = JsonTableAccess.rows("pc_builds");
            JsonObject target = null;
            for (JsonElement element : rows) {
                if (element != null && element.isJsonObject()
                        && element.getAsJsonObject().has("build_id")
                        && element.getAsJsonObject().get("build_id").getAsInt() == id) {
                    target = element.getAsJsonObject();
                    break;
                }
            }
            if (target == null || !change.apply(target)) return false;
            JsonTableAccess.save("pc_builds", rows, "Update preset build");
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    private static void nullable(JsonObject row, String key, Integer value) {
        if (value == null) row.add(key, JsonNull.INSTANCE);
        else row.addProperty(key, value);
    }
}
