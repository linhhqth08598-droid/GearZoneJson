package khanhnb08894.dao;

import fourSome.model.SpecMainboard;
import fourSome.util.JsonTableAccess;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class SpecMainboardDAO {
    public List<SpecMainboard> getAll() {
        try { return JsonTableAccess.list("spec_mainboard", SpecMainboard.class); }
        catch (Exception ex) { System.err.println("[SpecMainboardDAO.getAll] " + ex.getMessage()); return new ArrayList<>(); }
    }
    public boolean insert(int partId, int socketId, String chipset, String ramStandard, int ramSlots) {
        return insert(partId, socketId, chipset, "ATX", ramStandard, ramSlots);
    }
    public boolean insert(int partId, int socketId, String chipset, String formFactor, String ramStandard, int ramSlots) {
        return insertFull(partId, socketId, chipset, formFactor, ramStandard, ramSlots, 3200, 64, 2, true, "PCIe 4.0", 4, null, null);
    }
    public boolean update(int partId, int socketId, String chipset, String formFactor, String ramStandard, int ramSlots) {
        return updateFull(partId, socketId, chipset, formFactor, ramStandard, ramSlots, 3200, 64, 2, true, "PCIe 4.0", 4, null, null);
    }
    public boolean insertFull(int partId, int socketId, String chipset, String formFactor, String ramStandard,
            int ramSlots, int maxRamSpeedMhz, int maxRamCapacityGb, int m2SlotsCount, boolean supportsNvme,
            String pcieGeneration, int sataPortsCount, String cpuPowerConnectors, String supportedCpuGenerations) {
        try {
            JsonObject r = new JsonObject();
            r.addProperty("part_id", partId); r.addProperty("socket_id", socketId);
            r.addProperty("chipset", chipset); r.addProperty("form_factor", clean(formFactor, "ATX"));
            r.addProperty("ram_standard", standard(ramStandard)); r.addProperty("ram_slots", ramSlots > 0 ? ramSlots : 4);
            r.addProperty("max_ram_speed_mhz", maxRamSpeedMhz > 0 ? maxRamSpeedMhz : 3200);
            r.addProperty("max_ram_capacity_gb", maxRamCapacityGb > 0 ? maxRamCapacityGb : 64);
            r.addProperty("m2_slots_count", Math.max(0, m2SlotsCount)); r.addProperty("supports_nvme", supportsNvme); r.addProperty("nvme_supported", supportsNvme);
            r.addProperty("pcie_generation", clean(pcieGeneration, "PCIe 4.0")); r.addProperty("sata_ports_count", Math.max(0, sataPortsCount));
            put(r, "cpu_power_connectors", cpuPowerConnectors); put(r, "supported_cpu_generations", supportedCpuGenerations);
            r.addProperty("status", "ACTIVE");
            return JsonTableAccess.insert("spec_mainboard", "part_id", r, "Add mainboard specification");
        } catch (Exception ex) { ex.printStackTrace(); return false; }
    }
    public boolean updateFull(int partId, int socketId, String chipset, String formFactor, String ramStandard,
            int ramSlots, int maxRamSpeedMhz, int maxRamCapacityGb, int m2SlotsCount, boolean supportsNvme,
            String pcieGeneration, int sataPortsCount, String cpuPowerConnectors, String supportedCpuGenerations) {
        try {
            return JsonTableAccess.set("spec_mainboard", "part_id", partId, Map.ofEntries(
                Map.entry("socket_id", socketId), Map.entry("chipset", safe(chipset)),
                Map.entry("form_factor", clean(formFactor, "ATX")), Map.entry("ram_standard", standard(ramStandard)),
                Map.entry("ram_slots", ramSlots > 0 ? ramSlots : 4), Map.entry("max_ram_speed_mhz", maxRamSpeedMhz > 0 ? maxRamSpeedMhz : 3200),
                Map.entry("max_ram_capacity_gb", maxRamCapacityGb > 0 ? maxRamCapacityGb : 64), Map.entry("m2_slots_count", Math.max(0,m2SlotsCount)),
                Map.entry("supports_nvme", supportsNvme), Map.entry("nvme_supported", supportsNvme), Map.entry("pcie_generation", clean(pcieGeneration,"PCIe 4.0")),
                Map.entry("sata_ports_count", Math.max(0,sataPortsCount)), Map.entry("cpu_power_connectors", safe(cpuPowerConnectors)),
                Map.entry("supported_cpu_generations", safe(supportedCpuGenerations))), "Update mainboard specification");
        } catch (Exception ex) { ex.printStackTrace(); return false; }
    }
    private static String standard(String s) { return "DDR5".equalsIgnoreCase(s) ? "DDR5" : "DDR4"; }
    private static String clean(String s,String fallback) { return s == null || s.trim().isEmpty() ? fallback : s.trim(); }
    private static String safe(String s) { return s == null ? "" : s.trim(); }
    private static void put(JsonObject o,String k,String v) { if(v == null || v.trim().isEmpty()) o.add(k, null); else o.addProperty(k,v.trim()); }
}