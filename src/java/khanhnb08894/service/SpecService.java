package khanhnb08894.service;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import fourSome.util.JsonTableAccess;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Đọc thông số kỹ thuật của linh kiện từ các bảng spec_* (spec_cpu, spec_vga, ...)
 * để hiển thị ra giao diện người dùng.
 *
 * - getGeneralInfo(partId): thông tin chung (danh mục, thương hiệu, dòng sản phẩm, RGB)
 * - getTechSpecs(partId):   bảng thông số kỹ thuật chi tiết (nhãn tiếng Việt + giá trị)
 * - getSummaries():         tóm tắt 1 dòng cho mọi sản phẩm (hiện dưới tên ở thẻ sản phẩm)
 *
 * Mỗi hàm trả về cặp {nhãn, giá trị}. Không có dữ liệu thì trả về danh sách rỗng.
 */
public class SpecService {

    /** Mô tả 1 bảng spec: tên bảng + danh sách cột {tên cột, nhãn hiển thị, đơn vị}. */
    private static class Def {
        final String table;
        final String[][] cols;
        Def(String table, String[][] cols) {
            this.table = table;
            this.cols = cols;
        }
    }

    private static final Def[] DEFS = {
        new Def("spec_cpu", new String[][]{
            {"socket_id", "Socket", ""},
            {"cores", "Số nhân", ""},
            {"threads", "Số luồng", ""},
            {"base_clock_ghz", "Xung nhịp cơ bản", " GHz"},
            {"boost_clock_ghz", "Xung nhịp tối đa", " GHz"},
            {"tdp_watts", "TDP", " W"},
            {"has_integrated_gpu", "Đồ họa tích hợp", ""},
            {"supported_ram_type", "Loại RAM hỗ trợ", ""},
            {"generation", "Thế hệ", ""}}),
        new Def("spec_mainboard", new String[][]{
            {"socket_id", "Socket", ""},
            {"chipset", "Chipset", ""},
            {"form_factor", "Kích thước", ""},
            {"ram_standard", "Chuẩn RAM", ""},
            {"ram_slots", "Số khe RAM", ""},
            {"max_ram_speed_mhz", "Tốc độ RAM tối đa", " MHz"},
            {"max_ram_capacity_gb", "Dung lượng RAM tối đa", " GB"},
            {"m2_slots_count", "Số khe M.2", ""},
            {"supports_nvme", "Hỗ trợ NVMe", ""},
            {"pcie_generation", "Chuẩn PCIe", ""},
            {"sata_ports_count", "Số cổng SATA", ""},
            {"cpu_power_connectors", "Nguồn CPU", ""},
            {"supported_cpu_generations", "Thế hệ CPU hỗ trợ", ""}}),
        new Def("spec_ram", new String[][]{
            {"ddr_type", "Chuẩn RAM", ""},
            {"capacity_gb", "Dung lượng", " GB"},
            {"bus_speed_mhz", "Tốc độ bus", " MHz"},
            {"module_count", "Số thanh", ""},
            {"cas_latency", "Độ trễ CAS", ""}}),
        new Def("spec_vga", new String[][]{
            {"gpu_chipset", "Chip đồ họa", ""},
            {"vram_capacity_gb", "Dung lượng VRAM", " GB"},
            {"vram_type", "Loại VRAM", ""},
            {"tgp_watts", "Công suất (TGP)", " W"},
            {"recommended_psu_watts", "Nguồn đề xuất", " W"},
            {"power_connectors", "Đầu cấp nguồn", ""},
            {"length_mm", "Chiều dài card", " mm"},
            {"pcie_interface", "Giao tiếp PCIe", ""},
            {"hdmi_ports", "Cổng HDMI", ""},
            {"displayport_ports", "Cổng DisplayPort", ""}}),
        new Def("spec_storage", new String[][]{
            {"storage_type", "Loại ổ", ""},
            {"form_factor", "Kích thước", ""},
            {"interface", "Chuẩn giao tiếp", ""},
            {"capacity_gb", "Dung lượng", " GB"},
            {"read_speed_mbps", "Tốc độ đọc", " MB/s"},
            {"write_speed_mbps", "Tốc độ ghi", " MB/s"}}),
        new Def("spec_psu", new String[][]{
            {"wattage", "Công suất", " W"},
            {"efficiency_rating", "Chứng nhận hiệu suất", ""},
            {"modularity", "Kiểu dây", ""},
            {"pcie_connectors_count", "Số đầu PCIe", ""},
            {"has_12vhpwr", "Đầu 12VHPWR", ""},
            {"eps_connectors_count", "Số đầu EPS", ""},
            {"form_factor", "Kích thước", ""}}),
        new Def("spec_case", new String[][]{
            {"supported_motherboards", "Mainboard hỗ trợ", ""},
            {"max_vga_length_mm", "Card đồ họa tối đa", " mm"},
            {"max_cpu_cooler_height_mm", "Tản nhiệt CPU tối đa", " mm"},
            {"fan_support_info", "Hỗ trợ quạt", ""}}),
        new Def("spec_cooler", new String[][]{
            {"cooler_type", "Loại tản nhiệt", ""},
            {"height_mm", "Chiều cao", " mm"},
            {"radiator_size_mm", "Kích thước radiator", " mm"},
            {"supported_sockets", "Socket hỗ trợ", ""},
            {"max_tdp_cooling_watts", "Công suất tản tối đa", " W"}}),
        new Def("spec_monitor", new String[][]{
            {"screen_size_inch", "Kích thước màn hình", " inch"},
            {"resolution", "Độ phân giải", ""},
            {"refresh_rate_hz", "Tần số quét", " Hz"},
            {"panel_type", "Tấm nền", ""},
            {"response_time_ms", "Thời gian phản hồi", " ms"},
            {"adaptive_sync", "Đồng bộ hình ảnh", ""},
            {"hdmi_ports", "Cổng HDMI", ""},
            {"displayport_ports", "Cổng DisplayPort", ""},
            {"hdmi_version", "Phiên bản HDMI", ""},
            {"displayport_version", "Phiên bản DisplayPort", ""}}),
        new Def("spec_peripheral", new String[][]{
            {"peripheral_type", "Loại thiết bị", ""},
            {"connection_type", "Kết nối", ""},
            {"switch_type", "Loại switch", ""},
            {"layout", "Layout", ""},
            {"dpi_max", "DPI tối đa", ""},
            {"polling_rate_hz", "Tần số phản hồi", " Hz"},
            {"weight_g", "Trọng lượng", " g"}})
    };

    // ------------------------------------------------------------------
    // 1. Thông tin chung (danh mục, thương hiệu, dòng sản phẩm, RGB)
    // ------------------------------------------------------------------
    public List<String[]> getGeneralInfo(int partId) {
        List<String[]> out = new ArrayList<>();
        try {
            JsonObject part = findById("parts", "part_id", partId);
            if (part == null) return out;
            add(out, "Danh mục", lookupName("categories", "category_id", "category_name", integer(part, "category_id")));
            add(out, "Thương hiệu", lookupName("brands", "brand_id", "brand_name", integer(part, "brand_id")));
            add(out, "Dòng sản phẩm", lookupName("product_series", "series_id", "series_name", integer(part, "series_id")));
            JsonElement rgb = part.get("is_rgb");
            if (rgb != null && !rgb.isJsonNull()) add(out, "Đèn RGB", rgb.getAsBoolean() ? "Có" : "Không");
        } catch (Exception ex) { System.err.println("[SpecService.getGeneralInfo] " + ex.getMessage()); }
        return out;
    }

    public List<String[]> getTechSpecs(int partId) {
        List<String[]> out = new ArrayList<>();
        if (partId <= 0) return out;
        try {
            Map<Integer,String> sockets = loadSockets();
            for (Def def : DEFS) {
                Map<String,Object> row = loadRows(def.table, partId).get(partId);
                if (row == null) continue;
                for (String[] col : def.cols) add(out, col[1], format(col[0], row.get(col[0]), col[2], sockets));
                break;
            }
        } catch (Exception ex) { System.err.println("[SpecService.getTechSpecs] " + ex.getMessage()); }
        return out;
    }

    public Map<Integer,String> getSummaries() {
        Map<Integer,String> result = new HashMap<>();
        try {
            Map<Integer,String> sockets = loadSockets();
            for (Def def : DEFS) {
                for (Map.Entry<Integer,Map<String,Object>> entry : loadRows(def.table, null).entrySet()) {
                    String summary = summarize(def.table, entry.getValue(), sockets);
                    if (summary != null && !summary.isEmpty()) result.put(entry.getKey(), summary);
                }
            }
        } catch (Exception ex) { System.err.println("[SpecService.getSummaries] " + ex.getMessage()); }
        return result;
    }
    private String summarize(String table, Map<String, Object> r, Map<Integer, String> sockets) {
        List<String> parts = new ArrayList<>();
        switch (table) {
            case "spec_cpu":
                parts.add(num(r.get("cores")) + " nhân " + num(r.get("threads")) + " luồng");
                parts.add(num(r.get("boost_clock_ghz")) + " GHz");
                parts.add(socketName(r.get("socket_id"), sockets));
                break;
            case "spec_mainboard":
                parts.add(socketName(r.get("socket_id"), sockets));
                parts.add(str(r.get("chipset")));
                parts.add(str(r.get("form_factor")));
                break;
            case "spec_ram":
                parts.add(str(r.get("ddr_type")));
                parts.add(num(r.get("capacity_gb")) + " GB");
                parts.add(num(r.get("bus_speed_mhz")) + " MHz");
                break;
            case "spec_vga":
                parts.add(num(r.get("vram_capacity_gb")) + " GB " + str(r.get("vram_type")));
                parts.add(str(r.get("gpu_chipset")));
                break;
            case "spec_storage":
                parts.add(str(r.get("storage_type")));
                parts.add(num(r.get("capacity_gb")) + " GB");
                parts.add(str(r.get("interface")));
                break;
            case "spec_psu":
                parts.add(num(r.get("wattage")) + " W");
                parts.add(str(r.get("efficiency_rating")));
                break;
            case "spec_case":
                parts.add(str(r.get("supported_motherboards")));
                break;
            case "spec_cooler":
                parts.add(str(r.get("cooler_type")));
                parts.add(num(r.get("max_tdp_cooling_watts")) + " W");
                break;
            case "spec_monitor":
                parts.add(num(r.get("screen_size_inch")) + " inch");
                parts.add(str(r.get("resolution")));
                parts.add(num(r.get("refresh_rate_hz")) + " Hz");
                break;
            case "spec_peripheral":
                parts.add(str(r.get("peripheral_type")));
                parts.add(str(r.get("connection_type")));
                break;
            default:
                break;
        }
        StringBuilder sb = new StringBuilder();
        for (String p : parts) {
            if (p == null || p.trim().isEmpty() || p.trim().startsWith("null") || p.trim().equals("0 GB")) {
                continue;
            }
            if (sb.length() > 0) {
                sb.append(" · ");
            }
            sb.append(p.trim());
        }
        return sb.toString();
    }

    private Map<Integer, Map<String, Object>> loadRows(String table, Integer partId) {
        Map<Integer, Map<String, Object>> data = new LinkedHashMap<>();
        try {
            for (JsonElement element : JsonTableAccess.rows(table)) {
                if (!element.isJsonObject()) continue;
                JsonObject json = element.getAsJsonObject();
                int id = integer(json, "part_id");
                if (id <= 0 || (partId != null && id != partId)) continue;
                Map<String,Object> row = new HashMap<>();
                for (Map.Entry<String,JsonElement> entry : json.entrySet()) {
                    JsonElement value = entry.getValue();
                    Object raw = value == null || value.isJsonNull() ? null
                            : value.isJsonPrimitive() && value.getAsJsonPrimitive().isBoolean() ? value.getAsBoolean()
                            : value.isJsonPrimitive() && value.getAsJsonPrimitive().isNumber() ? value.getAsBigDecimal()
                            : value.isJsonPrimitive() ? value.getAsString() : value.toString();
                    row.put(entry.getKey().toLowerCase(java.util.Locale.ROOT), raw);
                }
                data.put(id,row);
            }
        } catch (Exception ex) { System.err.println("[SpecService.loadRows:" + table + "] " + ex.getMessage()); }
        return data;
    }

    private Map<Integer,String> loadSockets() {
        Map<Integer,String> map = new HashMap<>();
        try {
            for (JsonElement element : JsonTableAccess.rows("socket_types")) {
                if (!element.isJsonObject()) continue;
                JsonObject row = element.getAsJsonObject();
                int id = integer(row,"socket_id");
                if (id > 0 && row.has("socket_name") && !row.get("socket_name").isJsonNull())
                    map.put(id,row.get("socket_name").getAsString());
            }
        } catch (Exception ex) { System.err.println("[SpecService.loadSockets] " + ex.getMessage()); }
        return map;
    }

    private JsonObject findById(String table,String key,int id) throws Exception {
        for (JsonElement e : JsonTableAccess.rows(table)) if(e.isJsonObject() && integer(e.getAsJsonObject(),key)==id) return e.getAsJsonObject();
        return null;
    }
    private String lookupName(String table,String idKey,String nameKey,int id) throws Exception {
        if(id<=0)return null;
        JsonObject row=findById(table,idKey,id);
        return row==null||!row.has(nameKey)||row.get(nameKey).isJsonNull()?null:row.get(nameKey).getAsString();
    }
    private int integer(JsonObject row,String key) {
        try { return row==null||!row.has(key)||row.get(key).isJsonNull()?0:row.get(key).getAsInt(); }
        catch(Exception ex){ return 0; }
    }
    private String format(String col, Object v, String unit, Map<Integer, String> sockets) {
        if (v == null) {
            return null;
        }
        if (col.equals("socket_id")) {
            return socketName(v, sockets);
        }
        if (v instanceof Boolean) {
            return ((Boolean) v) ? "Có" : "Không";
        }
        String s = (v instanceof Number) ? num(v) : v.toString().trim();
        if (s.isEmpty()) {
            return null;
        }
        return s + unit;
    }

    private String socketName(Object id, Map<Integer, String> sockets) {
        if (id == null) {
            return null;
        }
        return sockets.get(((Number) id).intValue());
    }

    private String num(Object v) {
        if (v == null) {
            return "null";
        }
        if (v instanceof BigDecimal) {
            return ((BigDecimal) v).stripTrailingZeros().toPlainString();
        }
        return v.toString();
    }

    private String str(Object v) {
        return v == null ? null : v.toString();
    }

    private void add(List<String[]> rows, String label, String value) {
        if (value != null && !value.trim().isEmpty()) {
            rows.add(new String[]{label, value.trim()});
        }
    }
}
