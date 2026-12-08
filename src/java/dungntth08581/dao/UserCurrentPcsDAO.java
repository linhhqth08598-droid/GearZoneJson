package dungntth08581.dao;

import fourSome.model.UserCurrentPcs;
import fourSome.util.JsonTableAccess;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonElement;
import java.util.ArrayList;
import java.util.List;

public class UserCurrentPcsDAO {
    public List<UserCurrentPcs> getAll() {
        try { return JsonTableAccess.list("user_current_pcs", UserCurrentPcs.class); }
        catch (Exception ex) { System.err.println("[UserCurrentPcsDAO.getAll] " + ex.getMessage()); return new ArrayList<>(); }
    }

    public UserCurrentPcs findById(int currentPcId) {
        for (UserCurrentPcs pc : getAll()) if (pc.getCurrentPcId() == currentPcId) return pc;
        return null;
    }

    public UserCurrentPcs findActiveByUserId(int userId) {
        UserCurrentPcs found = null;
        for (UserCurrentPcs pc : getAll()) {
            if (pc.getUserId() == userId && "ACTIVE".equalsIgnoreCase(pc.getStatus())
                    && (found == null || pc.getCurrentPcId() > found.getCurrentPcId())) found = pc;
        }
        return found;
    }

    public int saveCurrentPc(UserCurrentPcs pc) {
        try {
            JsonArray rows = JsonTableAccess.rows("user_current_pcs");
            for (JsonElement element : rows) {
                if (!element.isJsonObject()) continue;
                JsonObject row = element.getAsJsonObject();
                if (row.has("user_id") && row.get("user_id").getAsInt() == pc.getUserId()
                        && "ACTIVE".equalsIgnoreCase(value(row, "status"))) {
                    row.addProperty("status", "INACTIVE");
                }
            }
            int id = JsonTableAccess.nextId(rows, "current_pc_id");
            JsonObject row = new JsonObject();
            row.addProperty("current_pc_id", id);
            row.addProperty("user_id", pc.getUserId());
            nullableInt(row, "current_cpu_id", pc.getCurrentCpuId());
            nullableInt(row, "current_mainboard_id", pc.getCurrentMainboardId());
            nullableInt(row, "current_ram_id", pc.getCurrentRamId());
            nullableInt(row, "current_vga_id", pc.getCurrentVgaId());
            nullableInt(row, "current_psu_id", pc.getCurrentPsuId());
            nullableInt(row, "current_case_id", pc.getCurrentCaseId());
            nullableInt(row, "current_storage_id", pc.getCurrentStorageId());
            nullableInt(row, "current_cooler_id", pc.getCurrentCoolerId());
            row.addProperty("current_ram_quantity", pc.getCurrentRamQuantity() != null && pc.getCurrentRamQuantity() > 0 ? pc.getCurrentRamQuantity() : 1);
            row.addProperty("upgrade_budget", pc.getUpgradeBudget() != null && pc.getUpgradeBudget() >= 0 ? pc.getUpgradeBudget() : 0.0);
            row.addProperty("created_at", pc.getCreatedAt() == null ? java.time.Instant.now().toString() : pc.getCreatedAt().toInstant().toString());
            row.addProperty("status", "ACTIVE");
            rows.add(row);
            JsonTableAccess.save("user_current_pcs", rows, "Save current PC configuration");
            return id;
        } catch (Exception ex) {
            ex.printStackTrace();
            return 0;
        }
    }

    private static String value(JsonObject row, String key) {
        JsonElement e = row.get(key);
        return e == null || e.isJsonNull() ? "" : e.getAsString();
    }

    private static void nullableInt(JsonObject row, String key, Integer value) {
        if (value == null || value <= 0) row.add(key, null);
        else row.addProperty(key, value);
    }
}