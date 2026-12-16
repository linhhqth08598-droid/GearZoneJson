package khanhnb08894.dao;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import fourSome.model.Parts;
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
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Parts DAO backed directly by parts.json and part_media.json in GitHub.
 * No SQL/JDBC/database is used here.
 */
public class PartsDAO {
    private static final GitHubJsonStore STORE =
            new GitHubJsonStore(GitHubConfig.load());
    private static final String PARTS_FILE = "parts.json";
    private static final String MEDIA_FILE = "part_media.json";
    private static final String[] RELATED_TABLES = {
        "part_media", "spec_cpu", "spec_mainboard", "spec_ram", "spec_vga",
        "spec_storage", "spec_psu", "spec_case", "spec_cooler", "spec_monitor",
        "spec_gear", "spec_peripheral"
    };

    private volatile String lastError = "";

    public String getLastError() {
        return lastError;
    }

    private JsonArray readTable(String table) throws IOException, InterruptedException {
        return STORE.readArray(table + ".json");
    }

    private void writeTable(String table, JsonArray rows, String action)
            throws IOException, InterruptedException {
        STORE.writeArray(table + ".json", rows, action);
    }

    private static String string(JsonObject row, String key) {
        JsonElement value = row.get(key);
        return value == null || value.isJsonNull() ? null : value.getAsString();
    }

    private static Integer integer(JsonObject row, String key) {
        JsonElement value = row.get(key);
        return value == null || value.isJsonNull() ? null : value.getAsInt();
    }

    private static Double decimal(JsonObject row, String key) {
        JsonElement value = row.get(key);
        return value == null || value.isJsonNull() ? null : value.getAsDouble();
    }

    private static Boolean bool(JsonObject row, String key) {
        JsonElement value = row.get(key);
        return value == null || value.isJsonNull() ? null : value.getAsBoolean();
    }

    private static Date parseDate(String value) {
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

    private static Parts toModel(JsonObject row) {
        Parts part = new Parts();
        part.setPartId(integer(row, "part_id"));
        part.setCategoryId(integer(row, "category_id"));
        part.setBrandId(integer(row, "brand_id"));
        part.setSeriesId(integer(row, "series_id"));
        part.setProductCode(string(row, "product_code"));
        part.setPartName(string(row, "part_name"));
        part.setBasePrice(decimal(row, "base_price"));
        part.setSalePrice(decimal(row, "sale_price"));
        part.setIsRgb(bool(row, "is_rgb"));
        part.setGamingPerformanceScore(integer(row, "gaming_performance_score"));
        part.setDescription(string(row, "description"));
        part.setWarrantyMonths(integer(row, "warranty_months"));
        part.setViewCount(integer(row, "view_count"));
        part.setSoldCount(integer(row, "sold_count"));
        part.setAvgCostPrice(decimal(row, "avg_cost_price"));
        part.setStatus(string(row, "status"));
        part.setCreatedAt(parseDate(string(row, "created_at")));
        return part;
    }

    private static JsonObject toJson(Parts part, JsonObject original) {
        JsonObject row = original == null ? new JsonObject() : original.deepCopy();
        put(row, "part_id", part.getPartId());
        put(row, "category_id", part.getCategoryId());
        put(row, "brand_id", part.getBrandId());
        put(row, "series_id", part.getSeriesId());
        put(row, "product_code", part.getProductCode());
        put(row, "part_name", part.getPartName());
        put(row, "base_price", part.getBasePrice());
        put(row, "sale_price", part.getSalePrice());
        put(row, "is_rgb", part.getIsRgb());
        put(row, "gaming_performance_score", part.getGamingPerformanceScore());
        put(row, "description", part.getDescription());
        put(row, "warranty_months", part.getWarrantyMonths());
        put(row, "view_count", part.getViewCount());
        put(row, "sold_count", part.getSoldCount());
        put(row, "avg_cost_price", part.getAvgCostPrice());
        put(row, "status", part.getStatus());
        if (!row.has("created_at") && part.getCreatedAt() != null) {
            row.addProperty("created_at", LocalDateTime.ofInstant(
                    part.getCreatedAt().toInstant(), ZoneOffset.UTC).toString());
        }
        return row;
    }

    private static void put(JsonObject row, String key, Number value) {
        if (value == null) row.add(key, null); else row.addProperty(key, value);
    }

    private static void put(JsonObject row, String key, Boolean value) {
        if (value == null) row.add(key, null); else row.addProperty(key, value);
    }

    private static void put(JsonObject row, String key, String value) {
        if (value == null) row.add(key, null); else row.addProperty(key, value);
    }

    private static int idOf(JsonObject row) {
        return integer(row, "part_id") == null ? 0 : integer(row, "part_id");
    }

    private static List<Parts> models(JsonArray rows) {
        List<Parts> result = new ArrayList<>();
        for (JsonElement element : rows) {
            if (element != null && element.isJsonObject()) {
                result.add(toModel(element.getAsJsonObject()));
            }
        }
        return result;
    }

    private List<Parts> attachImages(List<Parts> parts) {
        if (parts == null || parts.isEmpty()) return parts;
        try {
            JsonArray mediaRows = readTable("part_media");
            List<JsonObject> media = new ArrayList<>();
            for (JsonElement element : mediaRows) {
                if (!element.isJsonObject()) continue;
                JsonObject row = element.getAsJsonObject();
                if ("ACTIVE".equalsIgnoreCase(string(row, "status"))
                        && "IMAGE".equalsIgnoreCase(string(row, "media_type"))) {
                    media.add(row);
                }
            }
            media.sort(Comparator
                    .comparing((JsonObject row) -> Boolean.TRUE.equals(bool(row, "is_primary")))
                    .reversed()
                    .thenComparing(Comparator.comparingInt(
                            (JsonObject row) -> integer(row, "media_id") == null
                                    ? 0 : integer(row, "media_id")).reversed()));
            Map<Integer, String> imageByPart = new HashMap<>();
            for (JsonObject row : media) {
                Integer partId = integer(row, "part_id");
                if (partId != null) imageByPart.putIfAbsent(partId, string(row, "media_url"));
            }
            for (Parts part : parts) {
                part.setImageUrl(imageByPart.get(part.getPartId()));
            }
        } catch (Exception ex) {
            lastError = safeMessage(ex);
            System.err.println("[PartsDAO.attachImages] " + lastError);
        }
        return parts;
    }

    public List<Parts> getAll() {
        try {
            JsonArray rows = readTable("parts");
            List<Parts> result = models(rows);
            result.sort(Comparator.comparing(Parts::getPartId,
                    Comparator.nullsLast(Comparator.reverseOrder())));
            return attachImages(result);
        } catch (Exception ex) {
            lastError = safeMessage(ex);
            System.err.println("[PartsDAO.getAll] " + lastError);
            return new ArrayList<>();
        }
    }

    public List<Parts> getAllWithImages() {
        return getAll();
    }

    public boolean insert(Parts part) {
        return insertAndReturnId(part) > 0;
    }

    public int insertAndReturnId(Parts part) {
        if (part == null) return 0;
        try {
            JsonArray rows = readTable("parts");
            int nextId = 1;
            for (JsonElement element : rows) {
                if (element.isJsonObject()) nextId = Math.max(nextId, idOf(element.getAsJsonObject()) + 1);
            }
            part.setPartId(nextId);
            if (part.getStatus() == null) part.setStatus("ACTIVE");
            if (part.getIsRgb() == null) part.setIsRgb(false);
            if (part.getGamingPerformanceScore() == null) part.setGamingPerformanceScore(0);
            if (part.getViewCount() == null) part.setViewCount(0);
            if (part.getSoldCount() == null) part.setSoldCount(0);
            if (part.getCreatedAt() == null) part.setCreatedAt(new Date());

            JsonObject row = toJson(part, null);
            // Preserve the additional physical/shipping columns present in parts.json.
            if (!row.has("max_order_qty")) row.addProperty("max_order_qty", 10);
            if (!row.has("weight_gram")) row.add("weight_gram", null);
            if (!row.has("length_cm")) row.add("length_cm", null);
            if (!row.has("width_cm")) row.add("width_cm", null);
            if (!row.has("height_cm")) row.add("height_cm", null);
            if (!row.has("is_bulky_fragile")) row.addProperty("is_bulky_fragile", false);
            rows.add(row);
            writeTable("parts", rows, "Insert part " + nextId);
            return nextId;
        } catch (Exception ex) {
            lastError = safeMessage(ex);
            System.err.println("[PartsDAO.insertAndReturnId] " + lastError);
            return 0;
        }
    }

    public boolean softDelete(int partId) {
        return setStatus(partId, "HIDDEN");
    }

    /** Xóa hẳn dòng parts vừa tạo; chỉ dùng để hoàn tác khi lưu thông số kỹ thuật thất bại. */
    public boolean deleteById(int partId) {
        try {
            JsonArray rows = readTable("parts");
            for (int i = 0; i < rows.size(); i++) {
                JsonElement element = rows.get(i);
                if (element.isJsonObject() && idOf(element.getAsJsonObject()) == partId) {
                    rows.remove(i);
                    writeTable("parts", rows, "Rollback part " + partId);
                    return true;
                }
            }
            return false;
        } catch (Exception ex) {
            lastError = safeMessage(ex);
            System.err.println("[PartsDAO.deleteById] " + lastError);
            return false;
        }
    }

    public boolean setStatus(int partId, String status) {
        try {
            JsonArray rows = readTable("parts");
            for (JsonElement element : rows) {
                if (element.isJsonObject() && idOf(element.getAsJsonObject()) == partId) {
                    element.getAsJsonObject().addProperty("status", status);
                    writeTable("parts", rows, "Change part status " + partId);
                    return true;
                }
            }
            return false;
        } catch (Exception ex) {
            lastError = safeMessage(ex);
            System.err.println("[PartsDAO.setStatus] " + lastError);
            return false;
        }
    }

    public boolean update(Parts part) {
        lastError = "";
        if (part == null || part.getPartId() == null) {
            lastError = "Thông tin linh kiện không hợp lệ.";
            return false;
        }
        try {
            JsonArray rows = readTable("parts");
            for (int rowIndex = 0; rowIndex < rows.size(); rowIndex++) {
                JsonElement element = rows.get(rowIndex);
                if (element.isJsonObject() && idOf(element.getAsJsonObject()) == part.getPartId()) {
                    JsonObject old = element.getAsJsonObject();
                    JsonObject updated = old.deepCopy();
                    put(updated, "category_id", part.getCategoryId());
                    put(updated, "brand_id", part.getBrandId());
                    put(updated, "series_id", part.getSeriesId());
                    put(updated, "product_code", part.getProductCode());
                    put(updated, "part_name", part.getPartName());
                    put(updated, "base_price", part.getBasePrice());
                    put(updated, "sale_price", part.getSalePrice());
                    put(updated, "description", part.getDescription());
                    put(updated, "warranty_months", part.getWarrantyMonths());
                    if (part.getGamingPerformanceScore() != null) put(updated, "gaming_performance_score", part.getGamingPerformanceScore());
                    rows.set(rowIndex, updated);
                    writeTable("parts", rows, "Update part " + part.getPartId());
                    return true;
                }
            }
            lastError = "Không tìm thấy part_id=" + part.getPartId();
            return false;
        } catch (Exception ex) {
            lastError = safeMessage(ex);
            System.err.println("[PartsDAO.update] " + lastError);
            return false;
        }
    }

    public Parts findById(int partId) {
        try {
            JsonArray rows = readTable("parts");
            for (JsonElement element : rows) {
                if (element.isJsonObject() && idOf(element.getAsJsonObject()) == partId) {
                    List<Parts> one = new ArrayList<>();
                    one.add(toModel(element.getAsJsonObject()));
                    attachImages(one);
                    return one.get(0);
                }
            }
        } catch (Exception ex) {
            lastError = safeMessage(ex);
            System.err.println("[PartsDAO.findById] " + lastError);
        }
        return null;
    }

    public List<Parts> filterParts(Integer categoryId, Integer brandId,
            double minPrice, double maxPrice, String keyword) {
        String term = keyword == null ? "" : keyword.trim().toLowerCase();
        List<Parts> result = new ArrayList<>();
        try {
            for (Parts part : models(readTable("parts"))) {
                if (!"ACTIVE".equalsIgnoreCase(part.getStatus())) continue;
                if (categoryId != null && !categoryId.equals(part.getCategoryId())) continue;
                if (brandId != null && !brandId.equals(part.getBrandId())) continue;
                double price = part.getSalePrice() != null
                        ? part.getSalePrice() : valueOrZero(part.getBasePrice());
                if (minPrice >= 0 && maxPrice > minPrice
                        && (price < minPrice || price > maxPrice)) continue;
                if (!term.isEmpty() && !contains(part.getPartName(), term)
                        && !contains(part.getProductCode(), term)) continue;
                result.add(part);
            }
            result.sort(Comparator.comparing(Parts::getPartId,
                    Comparator.nullsLast(Comparator.reverseOrder())));
            return attachImages(result);
        } catch (Exception ex) {
            lastError = safeMessage(ex);
            System.err.println("[PartsDAO.filterParts] " + lastError);
            return result;
        }
    }

    public Parts getPartByProductCode(String productCode) {
        if (productCode == null) return null;
        try {
            for (Parts part : models(readTable("parts"))) {
                if (productCode.equalsIgnoreCase(part.getProductCode())) {
                    List<Parts> one = new ArrayList<>();
                    one.add(part);
                    attachImages(one);
                    return part;
                }
            }
        } catch (Exception ex) {
            lastError = safeMessage(ex);
            System.err.println("[PartsDAO.getPartByProductCode] " + lastError);
        }
        return null;
    }

    public boolean codeExists(String productCode, int excludePartId) {
        if (productCode == null) return false;
        try {
            for (JsonElement element : readTable("parts")) {
                if (!element.isJsonObject()) continue;
                JsonObject row = element.getAsJsonObject();
                if (idOf(row) != excludePartId
                        && productCode.equalsIgnoreCase(string(row, "product_code"))) {
                    return true;
                }
            }
        } catch (Exception ex) {
            lastError = safeMessage(ex);
        }
        return false;
    }

    public String suggestProductCode(String prefix) {
        if (prefix == null) prefix = "";
        int next = 1;
        try {
            for (JsonElement element : readTable("parts")) {
                if (!element.isJsonObject()) continue;
                String code = string(element.getAsJsonObject(), "product_code");
                if (code == null || !code.regionMatches(true, 0, prefix + "-", 0, prefix.length() + 1)) continue;
                try {
                    int number = Integer.parseInt(code.substring(prefix.length() + 1).trim());
                    next = Math.max(next, number + 1);
                } catch (NumberFormatException ignored) { }
            }
        } catch (Exception ex) {
            lastError = safeMessage(ex);
        }
        return prefix + "-" + String.format("%04d", next);
    }

    public boolean delete(int partId) {
        try {
            // Delete dependent rows first, then delete the parent row last.
            for (String table : RELATED_TABLES) {
                JsonArray related = readTable(table);
                boolean changed = false;
                for (int i = related.size() - 1; i >= 0; i--) {
                    JsonElement element = related.get(i);
                    if (element.isJsonObject()
                            && integer(element.getAsJsonObject(), "part_id") != null
                            && integer(element.getAsJsonObject(), "part_id") == partId) {
                        related.remove(i);
                        changed = true;
                    }
                }
                if (changed) writeTable(table, related, "Delete part references for " + partId);
            }

            JsonArray parts = readTable("parts");
            for (int i = 0; i < parts.size(); i++) {
                JsonElement element = parts.get(i);
                if (element.isJsonObject() && idOf(element.getAsJsonObject()) == partId) {
                    parts.remove(i);
                    writeTable("parts", parts, "Delete part " + partId);
                    return true;
                }
            }
            return false;
        } catch (Exception ex) {
            lastError = safeMessage(ex);
            System.err.println("[PartsDAO.delete] " + lastError);
            return false;
        }
    }

    public List<Parts> filterAdminParts(Integer categoryId, Integer brandId, String keyword) {
        return filterAdminParts(categoryId, brandId, null, keyword);
    }

    public List<Parts> filterAdminParts(Integer categoryId, Integer brandId, Integer seriesId, String keyword) {
        String term = keyword == null ? "" : keyword.trim().toLowerCase();
        List<Parts> result = new ArrayList<>();
        try {
            for (Parts part : models(readTable("parts"))) {
                if (categoryId != null && categoryId > 0 && !categoryId.equals(part.getCategoryId())) continue;
                if (brandId != null && brandId > 0 && !brandId.equals(part.getBrandId())) continue;
                if (seriesId != null && seriesId > 0 && !seriesId.equals(part.getSeriesId())) continue;
                if (!term.isEmpty() && !contains(part.getPartName(), term)
                        && !contains(part.getProductCode(), term)) continue;
                result.add(part);
            }
            result.sort(Comparator.comparing(Parts::getPartId,
                    Comparator.nullsLast(Comparator.reverseOrder())));
            return attachImages(result);
        } catch (Exception ex) {
            lastError = safeMessage(ex);
            System.err.println("[PartsDAO.filterAdminParts] " + lastError);
            return result;
        }
    }

    private static boolean contains(String value, String term) {
        return value != null && value.toLowerCase().contains(term);
    }

    private static double valueOrZero(Double value) {
        return value == null ? 0d : value;
    }

    private static String safeMessage(Exception ex) {
        String message = ex.getMessage();
        if (message == null || message.isBlank()) return ex.getClass().getSimpleName();
        return message.length() > 240 ? message.substring(0, 240) : message;
    }
}