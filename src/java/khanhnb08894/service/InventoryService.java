package khanhnb08894.service;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import fourSome.model.Inventory;
import fourSome.model.InventoryTransactions;
import fourSome.util.JsonTableAccess;
import fourSome.util.JsonUnitOfWork;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import khanhnb08894.dao.InventoryDAO;
import khanhnb08894.dao.InventoryTransactionsDAO;

/**
 * Nghiệp vụ quản lý kho linh kiện (Module D: UC 197-208, 210-215, 345) - JSON-only.
 * Mọi thay đổi tồn kho đi qua service này và ghi lịch sử vào inventory_transactions.
 * Các phương thức nhận JsonUnitOfWork dùng chung đơn vị công việc của nghiệp vụ gọi (đặt đơn, nhập kho...):
 * chỉ ghi lên GitHub khi nơi gọi uow.commit().
 */
public class InventoryService {

    private final InventoryDAO inventoryDAO = new InventoryDAO();
    private final InventoryTransactionsDAO transactionsDAO = new InventoryTransactionsDAO();

    public List<Inventory> getAllInventory() {
        return inventoryDAO.getAll();
    }

    public List<InventoryTransactions> getAllTransactions() {
        return transactionsDAO.getAll();
    }

    // ---------- helpers ----------
    private static int num(JsonObject o, String k) {
        JsonElement e = o.get(k);
        return e == null || e.isJsonNull() ? 0 : e.getAsInt();
    }

    private static String str(JsonObject o, String k) {
        JsonElement e = o.get(k);
        return e == null || e.isJsonNull() ? null : e.getAsString();
    }

    private static String now() {
        return LocalDateTime.now().toString();
    }

    static LocalDateTime parseTime(String s) {
        if (s == null || s.isBlank()) return null;
        try { return LocalDateTime.parse(s); } catch (Exception ignored) { }
        try { return OffsetDateTime.parse(s).toLocalDateTime(); } catch (Exception ignored) { }
        try { return LocalDate.parse(s).atStartOfDay(); } catch (Exception ignored) { }
        return null;
    }

    private static Timestamp ts(String s) {
        LocalDateTime t = parseTime(s);
        return t == null ? null : Timestamp.valueOf(t);
    }

    private static JsonObject inventoryRow(JsonArray rows, int partId) {
        return JsonTableAccess.find(rows, "part_id", partId);
    }

    // ---------- trạng thái ----------
    /** UC 205: bật lại trạng thái kinh doanh khi linh kiện còn tồn kho. */
    public boolean updateAvailabilityStatus(int partId) throws SQLException {
        if (partId <= 0) return false;
        try (JsonUnitOfWork uow = JsonUnitOfWork.begin()) {
            JsonObject row = inventoryRow(uow.table("inventory"), partId);
            if (row == null || num(row, "stock_quantity") <= 0) return false;
            row.addProperty("status", "ACTIVE");
            row.addProperty("updated_at", now());
            uow.commit("Inventory: set ACTIVE part " + partId);
            return true;
        } catch (Exception e) {
            throw new SQLException("Không cập nhật được trạng thái tồn kho: " + e.getMessage(), e);
        }
    }

    /** Tồn khả dụng = tồn kho - đang giữ (0 nếu chưa có dòng tồn kho). */
    public int getAvailable(JsonUnitOfWork uow, int partId) throws Exception {
        JsonObject row = inventoryRow(uow.table("inventory"), partId);
        return row == null ? 0 : Math.max(num(row, "stock_quantity") - num(row, "reserved_quantity"), 0);
    }

    public int getAvailable(int partId) {
        try {
            JsonObject row = inventoryRow(JsonTableAccess.rows("inventory"), partId);
            return row == null ? 0 : Math.max(num(row, "stock_quantity") - num(row, "reserved_quantity"), 0);
        } catch (Exception e) {
            e.printStackTrace();
            return 0;
        }
    }

    // ---------- giữ / hoàn / xuất / nhập ----------
    /** Giữ hàng cho đơn. Trả false nếu không đủ hàng (không thay đổi gì). */
    public boolean reserve(JsonUnitOfWork uow, int partId, int qty, int orderId) throws Exception {
        if (qty <= 0) return false;
        JsonObject row = inventoryRow(uow.table("inventory"), partId);
        if (row == null || num(row, "stock_quantity") - num(row, "reserved_quantity") < qty) return false;
        row.addProperty("reserved_quantity", num(row, "reserved_quantity") + qty);
        row.addProperty("updated_at", now());
        log(uow, partId, "RESERVE", qty, orderId, "ORDER", "Giữ hàng cho đơn #" + orderId);
        return true;
    }

    public void release(JsonUnitOfWork uow, int partId, int qty, int orderId) throws Exception {
        if (qty <= 0) return;
        JsonObject row = inventoryRow(uow.table("inventory"), partId);
        if (row != null) {
            int reserved = num(row, "reserved_quantity");
            row.addProperty("reserved_quantity", reserved >= qty ? reserved - qty : 0);
            row.addProperty("updated_at", now());
        }
        log(uow, partId, "RELEASE", -qty, orderId, "ORDER", "Hoàn hàng giữ do hủy đơn #" + orderId);
    }

    public void exportStock(JsonUnitOfWork uow, int partId, int qty, int orderId) throws Exception {
        if (qty <= 0) return;
        JsonObject row = inventoryRow(uow.table("inventory"), partId);
        if (row != null) {
            int stock = num(row, "stock_quantity");
            int reserved = num(row, "reserved_quantity");
            row.addProperty("stock_quantity", stock >= qty ? stock - qty : 0);
            row.addProperty("reserved_quantity", reserved >= qty ? reserved - qty : 0);
            row.addProperty("updated_at", now());
        }
        log(uow, partId, "EXPORT", -qty, orderId, "ORDER", "Xuất kho giao đơn #" + orderId);
    }

    /** Nhập kho: cộng bảng inventory (tạo dòng nếu chưa có) và ghi inventory_transactions (IMPORT). */
    public void importStock(JsonUnitOfWork uow, int partId, int qty, int poId) throws Exception {
        if (qty <= 0) return;
        JsonObject row = inventoryRow(uow.table("inventory"), partId);
        int before = 0;
        if (row != null) {
            before = num(row, "stock_quantity");
            row.addProperty("stock_quantity", before + qty);
            row.addProperty("updated_at", now());
        } else {
            JsonObject n = new JsonObject();
            n.addProperty("part_id", partId);
            n.addProperty("stock_quantity", qty);
            n.addProperty("reserved_quantity", 0);
            n.addProperty("damaged_quantity", 0);
            n.addProperty("low_stock_threshold", 5);
            n.addProperty("updated_at", now());
            n.addProperty("status", "ACTIVE");
            uow.insert("inventory", "inventory_id", n);
        }
        JsonObject tx = new JsonObject();
        tx.addProperty("part_id", partId);
        tx.addProperty("transaction_type", "IMPORT");
        tx.addProperty("quantity_change", qty);
        tx.addProperty("quantity_before", before);
        tx.addProperty("quantity_after", before + qty);
        tx.addProperty("reference_type", "PO");
        tx.addProperty("reference_id", poId);
        tx.addProperty("reason", "Nhập kho từ phiếu nhập #" + poId);
        tx.add("created_by", null);
        tx.addProperty("created_at", now());
        tx.addProperty("status", "ACTIVE");
        uow.insert("inventory_transactions", "transaction_id", tx);
    }

    /** Điều chỉnh tồn kho sau kiểm kê hoặc ghi nhận lỗi/hỏng/thất thoát (UC 200-203). */
    public boolean adjustStock(int partId, String txType, int deltaQty, String reason, Integer staffId) throws SQLException {
        if (partId <= 0 || txType == null) return false;
        String normalized = txType.trim().toUpperCase();
        if (!normalized.matches("ADJUSTMENT|DAMAGED|LOST")) {
            throw new IllegalArgumentException("Loại điều chỉnh tồn kho không hợp lệ.");
        }
        if ("DAMAGED".equals(normalized) || "LOST".equals(normalized)) {
            if (deltaQty <= 0) throw new IllegalArgumentException("Số lượng lỗi/hỏng hoặc thất thoát phải lớn hơn 0.");
        } else if (deltaQty == 0) {
            throw new IllegalArgumentException("Số lượng điều chỉnh kiểm kê không được bằng 0.");
        }

        try (JsonUnitOfWork uow = JsonUnitOfWork.begin()) {
            JsonObject row = inventoryRow(uow.table("inventory"), partId);
            int before = row == null ? 0 : num(row, "stock_quantity");
            int damagedBefore = row == null ? 0 : num(row, "damaged_quantity");
            int change;
            int after;
            int damagedAfter = damagedBefore;
            if ("ADJUSTMENT".equals(normalized)) {
                change = deltaQty;
                after = Math.max(0, before + change);
            } else {
                change = -Math.min(deltaQty, Math.max(0, before));
                after = Math.max(0, before + change);
                if ("DAMAGED".equals(normalized)) damagedAfter = damagedBefore + Math.abs(change);
            }
            if (row != null) {
                row.addProperty("stock_quantity", after);
                row.addProperty("damaged_quantity", damagedAfter);
                row.addProperty("updated_at", now());
            } else {
                JsonObject n = new JsonObject();
                n.addProperty("part_id", partId);
                n.addProperty("stock_quantity", Math.max(0, after));
                n.addProperty("reserved_quantity", 0);
                n.addProperty("damaged_quantity", Math.max(0, damagedAfter));
                n.addProperty("low_stock_threshold", 5);
                n.addProperty("updated_at", now());
                n.addProperty("status", "ACTIVE");
                uow.insert("inventory", "inventory_id", n);
            }
            JsonObject tx = new JsonObject();
            tx.addProperty("part_id", partId);
            tx.addProperty("transaction_type", normalized);
            tx.addProperty("quantity_change", change);
            tx.addProperty("quantity_before", before);
            tx.addProperty("quantity_after", after);
            tx.addProperty("reference_type", "STOCKTAKE");
            tx.add("reference_id", null);
            tx.addProperty("reason", reason == null || reason.trim().isEmpty()
                    ? ("Điều chỉnh kho (" + normalized + ")") : reason.trim());
            if (staffId != null && staffId > 0) tx.addProperty("created_by", staffId); else tx.add("created_by", null);
            tx.addProperty("created_at", now());
            tx.addProperty("status", "ACTIVE");
            uow.insert("inventory_transactions", "transaction_id", tx);
            uow.commit("Inventory adjust " + normalized + " part " + partId);
            return true;
        } catch (IllegalArgumentException e) {
            throw e;
        } catch (Exception e) {
            throw new SQLException("Lỗi điều chỉnh tồn kho: " + e.getMessage(), e);
        }
    }

    // ---------- báo cáo ----------
    /** Cảnh báo mặt hàng sắp hết hoặc hết hàng (UC 207-208). */
    public List<Map<String, Object>> getLowOrOutOfStockItems() {
        List<Map<String, Object>> rows = new ArrayList<>();
        try {
            Map<Integer, JsonObject> parts = new HashMap<>();
            for (JsonElement e : JsonTableAccess.rows("parts")) {
                JsonObject p = e.getAsJsonObject();
                parts.put(num(p, "part_id"), p);
            }
            List<Map<String, Object>> tmp = new ArrayList<>();
            for (JsonElement e : JsonTableAccess.rows("inventory")) {
                JsonObject i = e.getAsJsonObject();
                if (!"ACTIVE".equals(str(i, "status"))) continue;
                JsonObject p = parts.get(num(i, "part_id"));
                if (p == null || "DISCONTINUED".equals(str(p, "status"))) continue;
                int stock = num(i, "stock_quantity");
                int reserved = num(i, "reserved_quantity");
                int avail = Math.max(0, stock - reserved);
                if (stock - reserved > num(i, "low_stock_threshold")) continue;
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("inventoryId", num(i, "inventory_id"));
                m.put("partId", num(i, "part_id"));
                m.put("productCode", str(p, "product_code"));
                m.put("partName", str(p, "part_name"));
                m.put("stockQuantity", stock);
                m.put("reservedQuantity", reserved);
                m.put("availableStock", avail);
                m.put("lowStockThreshold", num(i, "low_stock_threshold"));
                m.put("alertType", avail == 0 ? "OUT_OF_STOCK" : "LOW_STOCK");
                m.put("updatedAt", ts(str(i, "updated_at")));
                m.put("_raw", stock - reserved);
                tmp.add(m);
            }
            tmp.sort(Comparator.<Map<String, Object>>comparingInt(m -> (Integer) m.get("_raw"))
                    .thenComparingInt(m -> (Integer) m.get("partId")));
            for (Map<String, Object> m : tmp) { m.remove("_raw"); rows.add(m); }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return rows;
    }

    /** Tra cứu tồn kho lâu ngày chưa có giao dịch nhập/xuất gần đây (UC 215). */
    public List<Map<String, Object>> getAgingStockItems(int minDaysIdle) {
        int days = Math.max(1, minDaysIdle);
        List<Map<String, Object>> rows = new ArrayList<>();
        try {
            Map<Integer, JsonObject> parts = new HashMap<>();
            for (JsonElement e : JsonTableAccess.rows("parts")) {
                JsonObject p = e.getAsJsonObject();
                parts.put(num(p, "part_id"), p);
            }
            Map<Integer, LocalDateTime> lastTx = new HashMap<>();
            for (JsonElement e : JsonTableAccess.rows("inventory_transactions")) {
                JsonObject t = e.getAsJsonObject();
                LocalDateTime at = parseTime(str(t, "created_at"));
                if (at == null) continue;
                lastTx.merge(num(t, "part_id"), at, (a, b) -> a.isAfter(b) ? a : b);
            }
            LocalDate today = LocalDate.now();
            List<Map<String, Object>> tmp = new ArrayList<>();
            Set<Integer> seen = new HashSet<>();
            for (JsonElement e : JsonTableAccess.rows("inventory")) {
                JsonObject i = e.getAsJsonObject();
                int partId = num(i, "part_id");
                JsonObject p = parts.get(partId);
                if (p == null || !"ACTIVE".equals(str(i, "status")) || num(i, "stock_quantity") <= 0) continue;
                if (!seen.add(partId)) continue;
                LocalDateTime last = lastTx.get(partId);
                LocalDateTime basis = last != null ? last : parseTime(str(i, "updated_at"));
                if (basis == null) continue;
                int idle = (int) ChronoUnit.DAYS.between(basis.toLocalDate(), today);
                if (idle < days) continue;
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("partId", partId);
                m.put("productCode", str(p, "product_code"));
                m.put("partName", str(p, "part_name"));
                m.put("stockQuantity", num(i, "stock_quantity"));
                m.put("reservedQuantity", num(i, "reserved_quantity"));
                m.put("lastTxAt", last == null ? null : Timestamp.valueOf(last));
                m.put("idleDays", idle);
                tmp.add(m);
            }
            tmp.sort((a, b) -> Integer.compare((Integer) b.get("idleDays"), (Integer) a.get("idleDays")));
            rows.addAll(tmp);
        } catch (Exception e) {
            e.printStackTrace();
        }
        return rows;
    }

    /** Thống kê tồn kho theo danh mục (UC 345). */
    public List<Map<String, Object>> getCategoryStockSummary() {
        List<Map<String, Object>> rows = new ArrayList<>();
        try {
            Map<Integer, JsonObject> inv = new HashMap<>();
            for (JsonElement e : JsonTableAccess.rows("inventory")) {
                JsonObject i = e.getAsJsonObject();
                inv.putIfAbsent(num(i, "part_id"), i);
            }
            Map<Integer, List<JsonObject>> partsByCat = new HashMap<>();
            for (JsonElement e : JsonTableAccess.rows("parts")) {
                JsonObject p = e.getAsJsonObject();
                if ("DISCONTINUED".equals(str(p, "status"))) continue;
                partsByCat.computeIfAbsent(num(p, "category_id"), k -> new ArrayList<>()).add(p);
            }
            List<JsonObject> cats = new ArrayList<>();
            for (JsonElement e : JsonTableAccess.rows("categories")) cats.add(e.getAsJsonObject());
            cats.sort(Comparator.comparingInt(c -> num(c, "category_id")));
            for (JsonObject c : cats) {
                int stock = 0, reserved = 0, damaged = 0;
                List<JsonObject> ps = partsByCat.getOrDefault(num(c, "category_id"), new ArrayList<>());
                for (JsonObject p : ps) {
                    JsonObject i = inv.get(num(p, "part_id"));
                    if (i == null) continue;
                    stock += num(i, "stock_quantity");
                    reserved += num(i, "reserved_quantity");
                    damaged += num(i, "damaged_quantity");
                }
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("categoryId", num(c, "category_id"));
                m.put("categoryName", str(c, "category_name"));
                m.put("partCount", ps.size());
                m.put("totalStock", stock);
                m.put("totalReserved", reserved);
                m.put("availableStock", Math.max(0, stock - reserved));
                m.put("totalDamaged", damaged);
                rows.add(m);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return rows;
    }

    private void log(JsonUnitOfWork uow, int partId, String type, int change, int refId, String refType, String reason) throws Exception {
        JsonObject row = inventoryRow(uow.table("inventory"), partId);
        int stock = row == null ? 0 : num(row, "stock_quantity");
        int before = "EXPORT".equals(type) ? stock - change : stock;
        JsonObject tx = new JsonObject();
        tx.addProperty("part_id", partId);
        tx.addProperty("transaction_type", type);
        tx.addProperty("quantity_change", change);
        tx.addProperty("quantity_before", before);
        tx.addProperty("quantity_after", stock);
        tx.addProperty("reference_type", refType);
        tx.addProperty("reference_id", refId);
        tx.addProperty("reason", reason);
        tx.add("created_by", null);
        tx.addProperty("created_at", now());
        tx.addProperty("status", "ACTIVE");
        uow.insert("inventory_transactions", "transaction_id", tx);
    }
}
