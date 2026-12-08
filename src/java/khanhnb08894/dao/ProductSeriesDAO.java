package khanhnb08894.dao;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import fourSome.model.ProductSeries;
import fourSome.util.JsonTableAccess;
import fourSome.util.JsonUnitOfWork;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** JSON-only DAO for product_series.json. */
public class ProductSeriesDAO {
    private static String value(JsonObject row, String key) {
        return row.has(key) && !row.get(key).isJsonNull() ? row.get(key).getAsString() : "";
    }
    public List<ProductSeries> getAll() {
        try {
            return JsonTableAccess.list("product_series", ProductSeries.class);
        } catch (Exception ex) {
            System.err.println("[ProductSeriesDAO.getAll] " + ex.getMessage());
            return new ArrayList<>();
        }
    }

    public boolean exists(int brandId, String seriesName) {
        if (seriesName == null) return false;
        String expected = seriesName.trim().toLowerCase(Locale.ROOT);
        try {
            for (JsonElement element : JsonTableAccess.rows("product_series")) {
                if (!element.isJsonObject()) continue;
                JsonObject row = element.getAsJsonObject();
                if (!row.has("brand_id") || row.get("brand_id").isJsonNull()
                        || row.get("brand_id").getAsInt() != brandId) continue;
                if (row.has("series_name") && !row.get("series_name").isJsonNull()
                        && expected.equals(row.get("series_name").getAsString().trim().toLowerCase(Locale.ROOT))
                        && !"INACTIVE".equalsIgnoreCase(row.has("status") ? row.get("status").getAsString() : "ACTIVE")) {
                    return true;
                }
            }
        } catch (Exception ex) {
            System.err.println("[ProductSeriesDAO.exists] " + ex.getMessage());
            return true; // Fail closed: do not create duplicates when JSON cannot be read.
        }
        return false;
    }

    /** Update a series without changing its stable ID. */
    public boolean update(int seriesId, int brandId, String seriesName) {
        if (seriesId <= 0 || brandId <= 0 || seriesName == null || seriesName.isBlank()) return false;
        String normalized = seriesName.trim();
        try (JsonUnitOfWork uow = JsonUnitOfWork.begin()) {
            JsonObject current = uow.find("product_series", "series_id", seriesId);
            if (current == null) return false;
            for (JsonElement element : uow.table("product_series")) {
                JsonObject other = element.getAsJsonObject();
                if (other.get("series_id").getAsInt() == seriesId) continue;
                if (other.get("brand_id").getAsInt() == brandId
                        && normalized.equalsIgnoreCase(value(other, "series_name"))
                        && !"INACTIVE".equalsIgnoreCase(value(other, "status"))) return false;
            }
            current.addProperty("brand_id", brandId);
            current.addProperty("series_name", normalized);
            uow.commit("Update product series #" + seriesId);
            return true;
        } catch (Exception ex) {
            System.err.println("[ProductSeriesDAO.update] " + ex.getMessage());
            return false;
        }
    }

    public boolean insert(int brandId, String seriesName) {
        if (brandId <= 0 || seriesName == null || seriesName.isBlank() || exists(brandId, seriesName)) {
            return false;
        }
        try {
            JsonArray rows = JsonTableAccess.rows("product_series");
            JsonObject row = new JsonObject();
            row.addProperty("series_id", JsonTableAccess.nextId(rows, "series_id"));
            row.addProperty("brand_id", brandId);
            row.addProperty("series_name", seriesName.trim());
            row.addProperty("status", "ACTIVE");
            return JsonTableAccess.insert("product_series", "series_id", row, "Insert product series");
        } catch (Exception ex) {
            System.err.println("[ProductSeriesDAO.insert] " + ex.getMessage());
            return false;
        }
    }
}
