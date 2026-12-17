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
        return row == null ? 0 : Math.max(num(row, "stock_quantity") - num(row, "reserved_quantity") - num(row, "damaged_quantity"), 0);
    }

    public int getAvailable(int partId) {
        try {
            JsonObject row = inventoryRow(JsonTableAccess.rows("inventory"), partId);
            return row == null ? 0 : Math.max(num(row, "stock_quantity") - num(row, "reserved_quantity") - num(row, "damaged_quantity"), 0);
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
        if (row == null || num(row, "stock_quantity") - num(row, "reserved_quantity") - num(row, "damaged_quantity") < qty) return false;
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

    /** Bán trực tiếp tại quầy: trừ tồn vật lý nhưng tuyệt đối không chạm reserved_quantity của đơn online khác. */
    public void sellDirect(JsonUnitOfWork uow, int partId, int qty, int orderId) throws Exception {
        if (qty <= 0) throw new IllegalArgumentException("Số lượng bán không hợp lệ.");
        JsonObject row = inventoryRow(uow.table("inventory"), partId);
        if (row == null) throw new IllegalStateException("Không tìm thấy tồn kho của linh kiện #" + partId);
        int stock = num(row, "stock_quantity");
        int available = Math.max(0, stock - num(row, "reserved_quantity") - num(row, "damaged_quantity"));
        if (available < qty) throw new IllegalStateException("Tồn khả dụng vừa thay đổi, không đủ số lượng bán.");
        row.addProperty("stock_quantity", stock - qty);
        row.addProperty("updated_at", now());
        log(uow, partId, "EXPORT", -qty, orderId, "ORDER", "Xuất kho bán trực tiếp tại cửa hàng cho đơn #" + orderId);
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

    /** Đối soát tồn vật lý = IN_STOCK + RESERVED + DAMAGED; khả dụng = stock - reserved - damaged. */
    /** Serial của đơn chưa giao xong: kho vẫn tính là đang giữ (chỉ trừ tồn khi DELIVERED). */
    private static Set<String> heldSerials(JsonArray orders, JsonArray items) {
        Set<Integer> open = new HashSet<>();
        for (JsonElement e : orders) {
            JsonObject o = e.getAsJsonObject();
            String s = str(o, "order_status");
            if (s != null && java.util.Set.of("PENDING", "PENDING_OTP", "PENDING_PAYMENT", "CONFIRMED", "ASSEMBLING", "SHIPPING")
                    .contains(s.toUpperCase(java.util.Locale.ROOT))) open.add(num(o, "order_id"));
        }
        Set<String> held = new HashSet<>();
        for (JsonElement e : items) {
            JsonObject item = e.getAsJsonObject();
            String csv = str(item, "serial_number");
            if (csv == null || !open.contains(num(item, "order_id"))) continue;
            for (String sn : csv.split(",")) held.add(sn.trim().toUpperCase(java.util.Locale.ROOT));
        }
        return held;
    }

    private static String effectiveState(JsonObject serial, Set<String> held) {
        String state = str(serial, "status");
        String number = str(serial, "serial_number");
        return "SOLD".equalsIgnoreCase(state) && number != null
                && held.contains(number.trim().toUpperCase(java.util.Locale.ROOT)) ? "RESERVED" : state;
    }

    public List<Map<String,Object>> getSerialMismatchReport() {
        List<Map<String,Object>> report = new ArrayList<>();
        try {
            Map<Integer,int[]> serialCounts = new HashMap<>(); Set<String> held = heldSerials(JsonTableAccess.rows("orders"), JsonTableAccess.rows("order_items"));
            for (JsonElement element : JsonTableAccess.rows("part_serials")) {
                if (!element.isJsonObject()) continue;
                JsonObject serial = element.getAsJsonObject();
                int partId = num(serial, "part_id");
                int[] counts = serialCounts.computeIfAbsent(partId, k -> new int[3]);
                String state = effectiveState(serial, held);
                if ("IN_STOCK".equalsIgnoreCase(state)) counts[0]++;
                else if ("RESERVED".equalsIgnoreCase(state)) counts[1]++;
                else if ("DAMAGED".equalsIgnoreCase(state) || "DEFECTIVE".equalsIgnoreCase(state)) counts[2]++;
            }
            for (JsonElement element : JsonTableAccess.rows("inventory")) {
                if (!element.isJsonObject()) continue;
                JsonObject inventory = element.getAsJsonObject();
                int partId = num(inventory, "part_id");
                int stock = num(inventory, "stock_quantity");
                int reserved = num(inventory, "reserved_quantity");
                int damaged = num(inventory, "damaged_quantity");
                int[] counts = serialCounts.getOrDefault(partId, new int[3]);
                int serialTotal = counts[0] + counts[1] + counts[2];
                if (stock != serialTotal || reserved != counts[1] || damaged != counts[2]) {
                    Map<String,Object> row = new HashMap<>();
                    row.put("partId", partId);
                    row.put("stockQuantity", stock);
                    row.put("reservedQuantity", reserved);
                    row.put("damagedQuantity", damaged);
                    row.put("availableQuantity", Math.max(0, stock - reserved - damaged));
                    row.put("serialInStock", counts[0]);
                    row.put("serialReserved", counts[1]);
                    row.put("serialDamaged", counts[2]);
                    row.put("difference", stock - serialTotal);
                    report.add(row);
                }
            }
        } catch (Exception ex) {
            System.err.println("[InventoryService] Không tạo được báo cáo Serial mismatch: " + ex.getMessage());
        }
        return report;
    }

    /** Danh sách Serial đang IN_STOCK để quản trị viên chọn khi giảm tồn, ghi nhận hỏng hoặc thất thoát. */
    public List<String> getAvailableSerials(int partId) {
        List<String> result = new ArrayList<>();
        if (partId <= 0) return result;
        try {
            for (JsonElement element : JsonTableAccess.rows("part_serials")) {
                if (!element.isJsonObject()) continue;
                JsonObject serial = element.getAsJsonObject();
                String number = str(serial, "serial_number");
                if (num(serial, "part_id") == partId
                        && "IN_STOCK".equalsIgnoreCase(str(serial, "status"))
                        && number != null && !number.isBlank()) result.add(number);
            }
            result.sort(String.CASE_INSENSITIVE_ORDER);
        } catch (Exception ex) {
            System.err.println("[InventoryService] Không tải được Serial khả dụng: " + ex.getMessage());
        }
        return result;
    }

    /** Đồng bộ số tồn vật lý, số đang giữ và số hỏng theo trạng thái Serial hiện có. */
    public int syncInventoryToSerials() throws SQLException {
        try (JsonUnitOfWork uow = JsonUnitOfWork.begin()) {
            JsonArray inventoryRows = uow.table("inventory");
            JsonArray serialRows = uow.table("part_serials");
            Map<Integer,int[]> counts = new HashMap<>(); Set<String> held = heldSerials(uow.table("orders"), uow.table("order_items"));
            for (JsonElement element : serialRows) {
                if (!element.isJsonObject()) continue;
                JsonObject serial = element.getAsJsonObject();
                String state = effectiveState(serial, held);
                if ("DEFECTIVE".equalsIgnoreCase(state)) {
                    serial.addProperty("status", "DAMAGED");
                    state = "DAMAGED";
                }
                int[] c = counts.computeIfAbsent(num(serial, "part_id"), k -> new int[3]);
                if ("IN_STOCK".equalsIgnoreCase(state)) c[0]++;
                else if ("RESERVED".equalsIgnoreCase(state)) c[1]++;
                else if ("DAMAGED".equalsIgnoreCase(state)) c[2]++;
            }
            int changed = 0;
            for (JsonElement element : inventoryRows) {
                if (!element.isJsonObject()) continue;
                JsonObject row = element.getAsJsonObject();
                int[] c = counts.getOrDefault(num(row, "part_id"), new int[3]);
                int stock = c[0] + c[1] + c[2];
                if (num(row, "stock_quantity") != stock
                        || num(row, "reserved_quantity") != c[1]
                        || num(row, "damaged_quantity") != c[2]) changed++;
                row.addProperty("stock_quantity", stock);
                row.addProperty("reserved_quantity", c[1]);
                row.addProperty("damaged_quantity", c[2]);
                row.addProperty("updated_at", now());
            }
            uow.commit("Reconcile inventory with part serial states");
            return changed;
        } catch (Exception ex) {
            throw new SQLException("Không đồng bộ được tồn kho theo Serial: " + ex.getMessage(), ex);
        }
    }

    /** Bổ sung Serial IN_STOCK cho phần tồn khả dụng chưa có mã; không tăng số tồn kho. */
    public int fillMissingSerials(int partId) throws SQLException {
        if (partId <= 0) throw new IllegalArgumentException("Linh kiện không hợp lệ.");
        try (JsonUnitOfWork uow = JsonUnitOfWork.begin()) {
            JsonObject inventory = inventoryRow(uow.table("inventory"), partId);
            if (inventory == null) throw new IllegalArgumentException("Linh kiện chưa có dòng tồn kho.");
            JsonArray serialRows = uow.table("part_serials");
            JsonArray parts = uow.table("parts");
            JsonObject part = null;
            for (JsonElement element : parts) {
                if (element.isJsonObject() && num(element.getAsJsonObject(), "part_id") == partId) {
                    part = element.getAsJsonObject();
                    break;
                }
            }
            if (part == null) throw new IllegalArgumentException("Không tìm thấy thông tin linh kiện.");
            int target = Math.max(0, num(inventory, "stock_quantity")
                    - num(inventory, "reserved_quantity") - num(inventory, "damaged_quantity"));
            int inStock = 0, reserved = 0, damaged = 0, nextId = JsonTableAccess.nextId(serialRows, "serial_id");
            Set<String> existing = new HashSet<>(); Set<String> held = heldSerials(uow.table("orders"), uow.table("order_items"));
            for (JsonElement element : serialRows) {
                if (!element.isJsonObject()) continue;
                JsonObject serial = element.getAsJsonObject();
                String number = str(serial, "serial_number");
                if (number != null) existing.add(number.toUpperCase(java.util.Locale.ROOT));
                if (num(serial, "part_id") != partId) continue;
                String state = effectiveState(serial, held);
                if ("IN_STOCK".equalsIgnoreCase(state)) inStock++;
                else if ("RESERVED".equalsIgnoreCase(state)) reserved++;
                else if ("DAMAGED".equalsIgnoreCase(state) || "DEFECTIVE".equalsIgnoreCase(state)) damaged++;
            }
            if (reserved != num(inventory, "reserved_quantity") || damaged != num(inventory, "damaged_quantity"))
                throw new IllegalStateException("Số Serial đang giữ hoặc hỏng chưa khớp. Hãy đồng bộ tồn kho trước.");
            int missing = target - inStock;
            if (missing <= 0) return 0;
            String code = str(part, "product_code");
            code = code == null ? "P" + partId : code.toUpperCase(java.util.Locale.ROOT).replaceAll("[^A-Z0-9]+", "-");
            for (int i = 0; i < missing; i++) {
                String serialNo = "SN-GZ-" + code + "-AUTO-" + nextId;
                while (!existing.add(serialNo.toUpperCase(java.util.Locale.ROOT))) serialNo = "SN-GZ-" + code + "-AUTO-" + (++nextId);
                JsonObject added = new JsonObject();
                added.addProperty("serial_id", nextId++);
                added.addProperty("part_id", partId);
                added.addProperty("serial_number", serialNo);
                added.addProperty("status", "IN_STOCK");
                added.addProperty("imported_at", now());
                serialRows.add(added);
            }
            uow.commit("Fill missing in-stock serials for part " + partId);
            return missing;
        } catch (IllegalArgumentException | IllegalStateException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new SQLException("Không bổ sung được Serial: " + ex.getMessage(), ex);
        }
    }

    /** Điều chỉnh kho đồng thời cập nhật đúng từng Serial; không cho phép số lượng tồn lệch Serial. */
    public boolean adjustStock(int partId, String txType, int deltaQty, String reason, Integer staffId) throws SQLException {
        return adjustStock(partId, txType, deltaQty, reason, List.of(), staffId);
    }

    public boolean adjustStock(int partId, String txType, int deltaQty, String reason,
            List<String> serialNumbers, Integer staffId) throws SQLException {
        if (partId <= 0 || txType == null) return false;
        String normalized = txType.trim().toUpperCase(java.util.Locale.ROOT);
        if (!normalized.matches("ADJUSTMENT|DAMAGED|LOST"))
            throw new IllegalArgumentException("Loại điều chỉnh tồn kho không hợp lệ.");
        if (("DAMAGED".equals(normalized) || "LOST".equals(normalized)) && deltaQty <= 0)
            throw new IllegalArgumentException("Số lượng lỗi/hỏng hoặc thất thoát phải lớn hơn 0.");
        if ("ADJUSTMENT".equals(normalized) && deltaQty == 0)
            throw new IllegalArgumentException("Số lượng điều chỉnh kiểm kê không được bằng 0.");

        List<String> serials = serialNumbers == null ? List.of() : serialNumbers.stream()
                .filter(java.util.Objects::nonNull).map(String::trim).filter(x -> !x.isEmpty()).toList();
        int expectedSerials = "ADJUSTMENT".equals(normalized) ? Math.abs(deltaQty) : deltaQty;
        if (serials.size() != expectedSerials)
            throw new IllegalArgumentException("Phải nhập đúng " + expectedSerials + " Serial tương ứng với số lượng điều chỉnh.");
        Set<String> unique = new HashSet<>();
        for (String serial : serials) {
            if (serial.length() < 4 || serial.length() > 100 || serial.chars().anyMatch(Character::isWhitespace))
                throw new IllegalArgumentException("Serial phải dài 4-100 ký tự và không chứa khoảng trắng: " + serial);
            if (!unique.add(serial.toUpperCase(java.util.Locale.ROOT)))
                throw new IllegalArgumentException("Danh sách có Serial bị lặp: " + serial);
        }

        try (JsonUnitOfWork uow = JsonUnitOfWork.begin()) {
            JsonObject row = inventoryRow(uow.table("inventory"), partId);
            if (row == null) throw new IllegalArgumentException("Linh kiện chưa có dòng tồn kho. Hãy nhập kho kèm Serial trước.");
            int before = num(row, "stock_quantity");
            int reserved = num(row, "reserved_quantity");
            int damagedBefore = num(row, "damaged_quantity");
            JsonArray serialRows = uow.table("part_serials");
            int inStockCount = 0, reservedCount = 0, damagedCount = 0;
            Map<String, JsonObject> selected = new HashMap<>();
            Set<String> allSerialNumbers = new HashSet<>(); Set<String> held = heldSerials(uow.table("orders"), uow.table("order_items"));
            for (JsonElement element : serialRows) {
                if (!element.isJsonObject()) continue;
                JsonObject serial = element.getAsJsonObject();
                String serialNo = str(serial, "serial_number");
                if (serialNo != null) allSerialNumbers.add(serialNo.toUpperCase(java.util.Locale.ROOT));
                if (num(serial, "part_id") != partId) continue;
                String state = effectiveState(serial, held);
                if ("IN_STOCK".equalsIgnoreCase(state)) inStockCount++;
                if ("RESERVED".equalsIgnoreCase(state)) reservedCount++;
                if ("DAMAGED".equalsIgnoreCase(state) || "DEFECTIVE".equalsIgnoreCase(state)) damagedCount++;
                if (serialNo != null) selected.put(serialNo.toUpperCase(java.util.Locale.ROOT), serial);
            }
            if (inStockCount + reservedCount + damagedCount != before || reservedCount != reserved || damagedCount != damagedBefore)
                throw new IllegalStateException("Tồn kho và Serial hiện tại đang lệch nhau (Tồn=" + before
                        + ", IN_STOCK=" + inStockCount + ", RESERVED=" + reservedCount
                        + ", DAMAGED=" + damagedCount + "). Cần đối soát dữ liệu trước khi điều chỉnh.");

            int change;
            int after;
            int damagedAfter = damagedBefore;
            if ("ADJUSTMENT".equals(normalized) && deltaQty > 0) {
                for (String serial : serials) {
                    if (allSerialNumbers.contains(serial.toUpperCase(java.util.Locale.ROOT)))
                        throw new IllegalArgumentException("Serial đã tồn tại trong hệ thống: " + serial);
                    JsonObject added = new JsonObject();
                    added.addProperty("serial_id", JsonTableAccess.nextId(serialRows, "serial_id"));
                    added.addProperty("part_id", partId);
                    added.addProperty("serial_number", serial);
                    added.addProperty("status", "IN_STOCK");
                    added.addProperty("imported_at", now());
                    added.addProperty("created_at", now());
                    added.addProperty("updated_at", now());
                    serialRows.add(added);
                }
                change = deltaQty;
                after = before + deltaQty;
            } else {
                String targetStatus = "DAMAGED".equals(normalized) ? "DAMAGED" : "LOST";
                for (String serialNo : serials) {
                    JsonObject serial = selected.get(serialNo.toUpperCase(java.util.Locale.ROOT));
                    if (serial == null || !"IN_STOCK".equalsIgnoreCase(str(serial, "status")))
                        throw new IllegalArgumentException("Serial không tồn tại, đã được giữ cho đơn hàng hoặc không còn IN_STOCK: " + serialNo);
                }
                for (String serialNo : serials) {
                    JsonObject serial = selected.get(serialNo.toUpperCase(java.util.Locale.ROOT));
                    serial.addProperty("status", targetStatus);
                    serial.addProperty("updated_at", now());
                    serial.addProperty("condition_note", reason == null ? "" : reason.trim());
                }
                change = -expectedSerials;
                after = "DAMAGED".equals(normalized) ? before : before + change;
                if ("DAMAGED".equals(normalized)) damagedAfter += expectedSerials;
            }
            row.addProperty("stock_quantity", after);
            row.addProperty("damaged_quantity", damagedAfter);
            row.addProperty("updated_at", now());

            JsonObject tx = new JsonObject();
            tx.addProperty("part_id", partId);
            tx.addProperty("transaction_type", normalized);
            tx.addProperty("quantity_change", change);
            tx.addProperty("quantity_before", before);
            tx.addProperty("quantity_after", after);
            tx.addProperty("reference_type", "STOCKTAKE");
            tx.add("reference_id", null);
            tx.addProperty("reason", (reason == null || reason.trim().isEmpty()
                    ? "Điều chỉnh kho (" + normalized + ")" : reason.trim())
                    + " | Serial: " + String.join(", ", serials));
            if (staffId != null && staffId > 0) tx.addProperty("created_by", staffId); else tx.add("created_by", null);
            tx.addProperty("created_at", now());
            tx.addProperty("status", "ACTIVE");
            uow.insert("inventory_transactions", "transaction_id", tx);
            uow.commit("Inventory and Serial adjust " + normalized + " part " + partId);
            return true;
        } catch (IllegalArgumentException | IllegalStateException e) {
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
                int damaged = num(i, "damaged_quantity");
                int avail = Math.max(0, stock - reserved - damaged);
                int threshold = i.has("low_stock_threshold") && !i.get("low_stock_threshold").isJsonNull()
                        ? num(i, "low_stock_threshold") : 5;
                if (threshold <= 0) threshold = 5;
                if (avail >= threshold) continue;
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("inventoryId", num(i, "inventory_id"));
                m.put("partId", num(i, "part_id"));
                m.put("productCode", str(p, "product_code"));
                m.put("partName", str(p, "part_name"));
                m.put("stockQuantity", stock);
                m.put("reservedQuantity", reserved);
                m.put("damagedQuantity", damaged);
                m.put("availableStock", avail);
                m.put("lowStockThreshold", threshold);
                m.put("alertType", avail == 0 ? "OUT_OF_STOCK" : "LOW_STOCK");
                m.put("updatedAt", ts(str(i, "updated_at")));
                m.put("_raw", stock - reserved - damaged);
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
                if (p == null || !"ACTIVE".equals(str(i, "status"))
                        || num(i, "stock_quantity") - num(i, "reserved_quantity") - num(i, "damaged_quantity") <= 0) continue;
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
                m.put("availableStock", Math.max(0, stock - reserved - damaged));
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
