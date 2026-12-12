package khanhnb08894.dao;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import fourSome.model.PartSerials;
import fourSome.util.JsonTableAccess;
import fourSome.util.JsonUnitOfWork;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Serial linh kiện - JSON-only (part_serials.json).
 * Các phương thức nhận JsonUnitOfWork chỉ sửa bản sao làm việc; nơi gọi chịu trách nhiệm uow.commit().
 */
public class PartSerialsDAO {

    private static String str(JsonObject o, String k) {
        JsonElement e = o.get(k);
        return e == null || e.isJsonNull() ? null : e.getAsString();
    }

    /** So sánh mã Serial theo từng cụm số tự nhiên: ...0005 đứng trước ...0006. */
    public static int compareSerialNumbers(String left, String right) {
        if (left == null) return right == null ? 0 : 1;
        if (right == null) return -1;
        int i = 0, j = 0;
        while (i < left.length() && j < right.length()) {
            char a = left.charAt(i), b = right.charAt(j);
            if (Character.isDigit(a) && Character.isDigit(b)) {
                int ai = i, bj = j;
                while (i < left.length() && Character.isDigit(left.charAt(i))) i++;
                while (j < right.length() && Character.isDigit(right.charAt(j))) j++;
                String an = left.substring(ai, i), bn = right.substring(bj, j);
                String av = an.replaceFirst("^0+(?!$)", ""), bv = bn.replaceFirst("^0+(?!$)", "");
                int cmp = Integer.compare(av.length(), bv.length());
                if (cmp == 0) cmp = av.compareTo(bv);
                if (cmp != 0) return cmp;
                cmp = Integer.compare(an.length(), bn.length());
                if (cmp != 0) return cmp;
            } else {
                int cmp = Character.compare(Character.toLowerCase(a), Character.toLowerCase(b));
                if (cmp != 0) return cmp;
                i++; j++;
            }
        }
        return Integer.compare(left.length() - i, right.length() - j);
    }

    private static int compareImportedAt(JsonObject a, JsonObject b) {
        String left = str(a, "imported_at"), right = str(b, "imported_at");
        if (left == null) return right == null ? 0 : 1;
        if (right == null) return -1;
        return left.compareTo(right);
    }

    private static JsonObject findBySerial(JsonArray rows, String sn) {
        if (sn == null) return null;
        for (JsonElement e : rows) {
            JsonObject o = e.getAsJsonObject();
            if (sn.equalsIgnoreCase(str(o, "serial_number"))) return o;
        }
        return null;
    }

    public List<PartSerials> getAll() {
        try {
            return JsonTableAccess.list("part_serials", PartSerials.class);
        } catch (Exception e) {
            return new ArrayList<>();
        }
    }

    /** Kiểm tra tồn tại (đọc cache). Lỗi đọc -> coi như đã tồn tại để không cho nhập trùng. */
    public boolean exists(String sn) {
        try {
            return findBySerial(JsonTableAccess.rows("part_serials"), sn) != null;
        } catch (Exception e) {
            return true;
        }
    }

    public boolean exists(JsonUnitOfWork uow, String sn) {
        try {
            return findBySerial(uow.table("part_serials"), sn) != null;
        } catch (Exception e) {
            return true;
        }
    }

    public void insertBatch(JsonUnitOfWork uow, int partId, List<String> serials) throws Exception {
        insertBatch(uow, partId, serials, null, null);
    }

    public void insertBatch(JsonUnitOfWork uow, int partId, List<String> serials, Integer poId, Integer poDetailId) throws Exception {
        JsonArray rows = uow.table("part_serials");
        Set<String> seen = new HashSet<>();
        for (JsonElement e : rows) {
            String s = str(e.getAsJsonObject(), "serial_number");
            if (s != null) seen.add(s.toLowerCase(Locale.ROOT));
        }
        for (String s : serials) {
            if (s == null || s.isBlank() || !seen.add(s.trim().toLowerCase(Locale.ROOT))) {
                throw new IllegalStateException("Serial trống hoặc đã tồn tại: " + s);
            }
        }
        for (String s : serials) {
            JsonObject o = new JsonObject();
            o.addProperty("part_id", partId);
            o.addProperty("serial_number", s.trim());
            o.addProperty("status", "IN_STOCK");
            o.addProperty("imported_at", java.time.LocalDateTime.now().toString());
            if (poId != null && poId > 0) o.addProperty("po_id", poId);
            if (poDetailId != null && poDetailId > 0) o.addProperty("po_detail_id", poDetailId);
            uow.insert("part_serials", "serial_id", o);
        }
    }

    public List<PartSerials> getByPart(int id, String status) {
        List<PartSerials> out = new ArrayList<>();
        for (PartSerials s : getAll()) {
            if (s.getPartId() != null && s.getPartId() == id
                    && (status == null || status.isBlank() || status.equalsIgnoreCase(s.getStatus()))) {
                out.add(s);
            }
        }
        out.sort(Comparator.comparing(PartSerials::getImportedAt, Comparator.nullsLast(Comparator.naturalOrder()))
                .thenComparing(PartSerials::getSerialId, Comparator.nullsLast(Comparator.naturalOrder())));
        return out;
    }

    /** Đổi trạng thái serial nếu khớp (part/from tùy chọn). Trả true nếu có dòng được đổi. */
    private boolean change(JsonUnitOfWork uow, String sn, Integer part, String from, String to) throws Exception {
        for (JsonElement e : uow.table("part_serials")) {
            JsonObject o = e.getAsJsonObject();
            if (sn.equalsIgnoreCase(str(o, "serial_number"))
                    && (part == null || o.get("part_id").getAsInt() == part)
                    && (from == null || from.equals(str(o, "status")))) {
                o.addProperty("status", to);
                return true;
            }
        }
        return false;
    }

    public boolean updateStatus(JsonUnitOfWork uow, String sn, String status) throws Exception {
        return change(uow, sn, null, null, status);
    }

    public boolean moveStatus(JsonUnitOfWork uow, String sn, int partId, String from, String to) throws Exception {
        return change(uow, sn, partId, from, to);
    }

    /** Lấy serial IN_STOCK và giữ riêng cho đơn mới (RESERVED), chưa xuất bán. */
    public List<String> pickForReservation(JsonUnitOfWork uow, int partId, int qty) throws Exception {
        List<JsonObject> candidates = new ArrayList<>();
        for (JsonElement e : uow.table("part_serials")) {
            JsonObject o = e.getAsJsonObject();
            if (o.get("part_id").getAsInt() == partId && "IN_STOCK".equalsIgnoreCase(str(o, "status"))) candidates.add(o);
        }
        candidates.sort((a, b) -> {
            int cmp = compareSerialNumbers(str(a, "serial_number"), str(b, "serial_number"));
            if (cmp != 0) return cmp;
            cmp = compareImportedAt(a, b);
            if (cmp != 0) return cmp;
            return Integer.compare(a.get("serial_id").getAsInt(), b.get("serial_id").getAsInt());
        });
        List<String> out = new ArrayList<>();
        for (int i = 0; i < Math.min(Math.max(qty, 0), candidates.size()); i++) {
            JsonObject o = candidates.get(i);
            o.addProperty("status", "RESERVED");
            out.add(str(o, "serial_number"));
        }
        return out;
    }

    /** Khi đơn được xác nhận, chuyển các serial đã giữ sang SOLD. */
    public boolean confirmReservedSerials(JsonUnitOfWork uow, String csv) throws Exception {
        boolean changed = false;
        Set<String> sns = new HashSet<>();
        for (String value : splitSerials(csv)) sns.add(value.toUpperCase(Locale.ROOT));
        for (JsonElement e : uow.table("part_serials")) {
            JsonObject o = e.getAsJsonObject();
            String serial = str(o, "serial_number");
            if (serial != null && sns.contains(serial.toUpperCase(Locale.ROOT)) && "RESERVED".equalsIgnoreCase(str(o, "status"))) {
                o.addProperty("status", "SOLD");
                changed = true;
            }
        }
        return changed;
    }

    /** Lấy tối đa qty serial IN_STOCK (cũ nhất trước) và chuyển sang SOLD. */
    public List<String> pickForSale(JsonUnitOfWork uow, int partId, int qty) throws Exception {
        List<JsonObject> candidates = new ArrayList<>();
        for (JsonElement e : uow.table("part_serials")) {
            JsonObject o = e.getAsJsonObject();
            if (o.get("part_id").getAsInt() == partId && "IN_STOCK".equalsIgnoreCase(str(o, "status"))) candidates.add(o);
        }
        candidates.sort((a, b) -> {
            int cmp = compareSerialNumbers(str(a, "serial_number"), str(b, "serial_number"));
            if (cmp != 0) return cmp;
            cmp = compareImportedAt(a, b);
            if (cmp != 0) return cmp;
            return Integer.compare(a.get("serial_id").getAsInt(), b.get("serial_id").getAsInt());
        });
        List<String> out = new ArrayList<>();
        for (int i = 0; i < Math.min(Math.max(qty, 0), candidates.size()); i++) {
            JsonObject o = candidates.get(i);
            o.addProperty("status", "SOLD");
            out.add(str(o, "serial_number"));
        }
        return out;
    }

    public void releaseSerials(JsonUnitOfWork uow, String csv) throws Exception {
        Set<String> sns = new HashSet<>();
        for (String value : splitSerials(csv)) sns.add(value.toUpperCase(Locale.ROOT));
        for (JsonElement e : uow.table("part_serials")) {
            JsonObject o = e.getAsJsonObject();
            String status = str(o, "status");
            String serial = str(o, "serial_number");
            if (serial != null && sns.contains(serial.toUpperCase(Locale.ROOT))
                    && ("SOLD".equalsIgnoreCase(status) || "RESERVED".equalsIgnoreCase(status))) {
                o.addProperty("status", "IN_STOCK");
            }
        }
    }

    /** {tên linh kiện, trạng thái serial, mã sản phẩm}; null nếu không có. */
    public String[] findInfo(String sn) {
        try {
            JsonObject s = null;
            for (JsonElement e : JsonTableAccess.rows("part_serials")) {
                JsonObject o = e.getAsJsonObject();
                if (sn.equalsIgnoreCase(str(o, "serial_number"))) { s = o; break; }
            }
            if (s == null) return null;
            int id = s.get("part_id").getAsInt();
            for (JsonElement p : JsonTableAccess.rows("parts")) {
                JsonObject po = p.getAsJsonObject();
                if (po.get("part_id").getAsInt() == id) {
                    return new String[]{str(po, "part_name"), str(s, "status"), str(po, "product_code")};
                }
            }
        } catch (Exception e) {
            // bỏ qua: coi như không tìm thấy
        }
        return null;
    }

    public static List<String> parseInput(String raw) {
        List<String> r = new ArrayList<>();
        if (raw != null) for (String s : raw.split("[,;\\r\\n]+")) if (!s.trim().isEmpty()) r.add(s.trim());
        return r;
    }

    public static List<String> splitSerials(String csv) {
        List<String> r = new ArrayList<>();
        if (csv != null) for (String s : csv.split(",")) if (!s.trim().isEmpty()) r.add(s.trim());
        return r;
    }
}
