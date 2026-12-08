package linhhqth08598.dao;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import fourSome.model.SystemCatalog;
import fourSome.util.JsonTableAccess;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** JSON-backed system catalog. The allow-list includes the three tables used by this screen. */
public class SystemCatalogDAO {
    private static final Map<String, String> ALLOWED = Map.ofEntries(
            Map.entry("brands", "brand_id"), Map.entry("categories", "category_id"),
            Map.entry("socket_types", "socket_id"), Map.entry("permissions", "permission_id"),
            Map.entry("roles", "role_id"), Map.entry("usage_profiles", "profile_id"),
            Map.entry("games", "game_id"), Map.entry("chipset_types", "chipset_id"),
            Map.entry("ram_standards", "standard_id"), Map.entry("storage_interfaces", "interface_id"));

    public List<SystemCatalog> getAll(String tableName, String idCol, String nameCol) {
        List<SystemCatalog> out = new ArrayList<>();
        validate(tableName, idCol, nameCol);
        try {
            for (JsonElement e : JsonTableAccess.rows(tableName)) {
                if (e == null || !e.isJsonObject()) continue;
                JsonObject o = e.getAsJsonObject();
                if (!o.has(idCol) || o.get(idCol).isJsonNull() || !o.has(nameCol) || o.get(nameCol).isJsonNull()) continue;
                String status = o.has("status") && !o.get("status").isJsonNull() ? o.get("status").getAsString() : "ACTIVE";
                out.add(new SystemCatalog(o.get(idCol).getAsInt(), o.get(nameCol).getAsString(), status));
            }
            out.sort((a, b) -> Integer.compare(b.getId(), a.getId()));
            return out;
        } catch (Exception e) {
            throw new IllegalStateException("Không đọc được danh mục " + tableName + " từ kho JSON: " + e.getMessage(), e);
        }
    }

    private static void validate(String table, String idCol, String nameCol) {
        if (!Objects.equals(ALLOWED.get(table), idCol) || nameCol == null || !nameCol.matches("[a-z_]+"))
            throw new IllegalArgumentException("Danh mục hệ thống không hợp lệ.");
    }

    public boolean insert(String tableName, String nameCol, String name) {
        try {
            String id = ALLOWED.get(tableName);
            if (id == null || nameCol == null || !nameCol.matches("[a-z_]+")) return false;
            JsonObject o = new JsonObject(); o.addProperty(nameCol, name); o.addProperty("status", "ACTIVE");
            return JsonTableAccess.insert(tableName, id, o, "Insert catalog item");
        } catch (Exception e) { return false; }
    }

    public boolean update(String tableName, String idCol, String nameCol, int id, String name, String status) {
        try {
            validate(tableName, idCol, nameCol);
            Map<String, Object> values = new HashMap<>(); values.put(nameCol, name); values.put("status", status);
            return JsonTableAccess.set(tableName, idCol, id, values, "Update catalog item");
        } catch (Exception e) { return false; }
    }

    public boolean softDelete(String tableName, String idCol, int id) {
        try {
            if (!Objects.equals(ALLOWED.get(tableName), idCol)) return false;
            return JsonTableAccess.set(tableName, idCol, id, Map.of("status", "INACTIVE"), "Deactivate catalog item");
        } catch (Exception e) { return false; }
    }
}