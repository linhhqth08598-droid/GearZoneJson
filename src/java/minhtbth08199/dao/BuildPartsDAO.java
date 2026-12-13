package minhtbth08199.dao;

import com.google.gson.*;
import fourSome.model.Parts;
import fourSome.util.JsonTableAccess;
import minhtbth08199.model.BuildPartItem;
import java.util.*;

/**
 * JSON catalog reader. Builds indexed snapshots so recommendation does not
 * repeatedly reload and rescan parts/categories/inventory for every row.
 */
public class BuildPartsDAO {
    private static final long SNAPSHOT_TTL_NANOS = 1_000_000_000L;
    private volatile Snapshot cachedSnapshot;

    private static final class Snapshot {
        final long createdAt = System.nanoTime();
        final Map<Integer, JsonObject> parts = new HashMap<>();
        final Map<Integer, JsonObject> categories = new HashMap<>();
        final Map<Integer, JsonObject> inventory = new HashMap<>();
        final Map<Integer, Integer> serialAvailable = new HashMap<>();
        final Map<String, Map<Integer, JsonObject>> specs = new HashMap<>();
        final JsonArray buildDetails;
        final JsonArray benchmarks;
        final List<Parts> partModels;

        Snapshot() throws Exception {
            partModels = JsonTableAccess.list("parts", Parts.class);
            index(JsonTableAccess.rows("parts"), "part_id", parts);
            index(JsonTableAccess.rows("categories"), "category_id", categories);
            index(JsonTableAccess.rows("inventory"), "part_id", inventory);
            for (JsonElement serialElement : JsonTableAccess.rows("part_serials")) {
                if (!serialElement.isJsonObject()) continue;
                JsonObject serial = serialElement.getAsJsonObject();
                if ("IN_STOCK".equalsIgnoreCase(str(serial, "status"))) {
                    int partId = val(serial, "part_id");
                    if (partId > 0) serialAvailable.merge(partId, 1, Integer::sum);
                }
            }
            for (String table : new String[]{"spec_cpu","spec_mainboard","spec_ram","spec_vga",
                    "spec_storage","spec_psu","spec_case","spec_cooler","spec_monitor"}) {
                Map<Integer, JsonObject> rows = new HashMap<>();
                index(JsonTableAccess.rows(table), "part_id", rows);
                specs.put(table, rows);
            }
            buildDetails = JsonTableAccess.rows("pc_build_details");
            benchmarks = JsonTableAccess.rows("game_fps_benchmarks");
        }

        private static void index(JsonArray rows, String key, Map<Integer, JsonObject> out) {
            for (JsonElement e : rows) {
                if (e != null && e.isJsonObject()) {
                    JsonObject o = e.getAsJsonObject();
                    int id = val(o, key);
                    if (id > 0) out.put(id, o);
                }
            }
        }

        boolean catalogVisible(int id) {
            JsonObject p = parts.get(id);
            JsonObject c = p == null ? null : categories.get(val(p, "category_id"));
            JsonObject inv = inventory.get(id);
            int cat = p == null ? 0 : val(p, "category_id");
            String table = switch (cat) { case 1 -> "spec_cpu"; case 2 -> "spec_mainboard"; case 3 -> "spec_ram"; case 4 -> "spec_vga"; case 5,6 -> "spec_storage"; case 7 -> "spec_psu"; case 8 -> "spec_case"; case 9 -> "spec_cooler"; case 10 -> "spec_monitor"; default -> null; };
            return p != null && c != null && inv != null && table != null
                    && "ACTIVE".equalsIgnoreCase(str(p, "status"))
                    && "ACTIVE".equalsIgnoreCase(str(c, "status"))
                    && "ACTIVE".equalsIgnoreCase(str(inv, "status"))
                    && spec(table,id) != null;
        }

        int availableQuantity(int id) {
            JsonObject inv = inventory.get(id);
            if (inv == null || !"ACTIVE".equalsIgnoreCase(str(inv,"status"))) return 0;
            int stock = Math.max(0, val(inv,"stock_quantity")-val(inv,"reserved_quantity")-val(inv,"damaged_quantity"));
            return Math.min(stock, serialAvailable.getOrDefault(id,0));
        }

        boolean available(int id) { return catalogVisible(id) && availableQuantity(id) > 0; }

        JsonObject spec(String table, int id) {
            JsonObject row = specs.getOrDefault(table, Collections.emptyMap()).get(id);
            return row != null && "ACTIVE".equalsIgnoreCase(str(row, "status")) ? row : null;
        }
    }

    private Snapshot snapshot() {
        Snapshot current = cachedSnapshot;
        if (current != null && System.nanoTime() - current.createdAt < SNAPSHOT_TTL_NANOS) return current;
        synchronized (this) {
            current = cachedSnapshot;
            if (current != null && System.nanoTime() - current.createdAt < SNAPSHOT_TTL_NANOS) return current;
            try {
                current = new Snapshot();
                cachedSnapshot = current;
                return current;
            } catch (Exception e) {
                throw new IllegalStateException("Không tải được dữ liệu JSON cho bộ gợi ý PC.", e);
            }
        }
    }

    private static int val(JsonObject o, String k) {
        try { return o != null && o.has(k) && !o.get(k).isJsonNull() ? o.get(k).getAsInt() : 0; }
        catch (Exception e) { return 0; }
    }

    private static String str(JsonObject o, String k) {
        return o == null || !o.has(k) || o.get(k).isJsonNull() ? null : o.get(k).getAsString();
    }

    private static int categoryOf(Parts p) { return p.getCategoryId() == null ? 0 : p.getCategoryId(); }

    private Map<Integer,Integer> specMap(String table, String col, int category) {
        Snapshot s = snapshot();
        Map<Integer,Integer> out = new LinkedHashMap<>();
        for (Map.Entry<Integer,JsonObject> e : s.specs.getOrDefault(table, Collections.emptyMap()).entrySet()) {
            int partId = e.getKey();
            JsonObject spec = e.getValue();
            int value = val(spec, col);
            JsonObject p = s.parts.get(partId);
            if (p != null && val(p, "category_id") == category
                    && "ACTIVE".equalsIgnoreCase(str(spec, "status"))
                    && value > 0 && s.available(partId)) out.put(partId, value);
        }
        return out;
    }

    private List<Integer> distinct(Map<Integer,Integer> values) {
        return new ArrayList<>(new TreeSet<>(values.values()));
    }

    public List<Integer> findAvailableRamCapacities() { return distinct(specMap("spec_ram","capacity_gb",3)); }
    public List<Integer> findAvailableMonitorRefreshRates() { return distinct(specMap("spec_monitor","refresh_rate_hz",10)); }
    public List<Integer> findAvailableSsdCapacities() { return distinct(specMap("spec_storage","capacity_gb",5)); }
    public Map<Integer,Integer> findAvailableRamCapacitiesByPartId() { return specMap("spec_ram","capacity_gb",3); }
    public Map<Integer,Integer> findAvailableMonitorRefreshRatesByPartId() { return specMap("spec_monitor","refresh_rate_hz",10); }
    public Map<Integer,Integer> findAvailableSsdCapacitiesByPartId() { return specMap("spec_storage","capacity_gb",5); }

    /**
     * Recommendation catalog must not use seed/test placeholders or sale prices that
     * look like malformed demo data. This filter is local to the PC Builder candidate
     * list; it does not alter product records or storefront prices.
     */
    private boolean isValidRecommendationProduct(Parts part) {
        String name = part.getPartName() == null ? "" : part.getPartName().trim();
        boolean qaFixture = part.getProductCode() != null && part.getProductCode().startsWith("TEST_QA_FIXTURE_");
        if (name.isEmpty() || (!qaFixture && name.matches("(?i)^(test|demo|sample|dummy|placeholder)[-_ \\\\w]*$"))) {
            return false;
        }
        Double base = part.getBasePrice();
        Double sale = part.getSalePrice();
        if (base != null && sale != null && base > 0 && sale > 0
                && sale < base * 0.50) {
            return false;
        }
        return true;
    }

    public List<Parts> findPickerParts(int cat, String keyword, int limit) {
        if (cat < 1 || cat > 11) throw new IllegalArgumentException("Loại linh kiện không hợp lệ");
        Snapshot s = snapshot();
        String q = keyword == null ? "" : keyword.trim().toLowerCase(Locale.ROOT);
        List<Parts> out = new ArrayList<>();
        for (Parts p : s.partModels) {
            if (p.getPartId() == null || categoryOf(p) != cat || !s.catalogVisible(p.getPartId())) continue;
            if (!isValidRecommendationProduct(p)) continue;
            if (!q.isEmpty() && (p.getPartName() == null || !p.getPartName().toLowerCase(Locale.ROOT).contains(q))) continue;
            out.add(p);
        }
        out.sort(Comparator.<Parts>comparingInt(p -> s.availableQuantity(p.getPartId())).reversed()
                .thenComparingDouble(p -> p.getSalePrice() != null && p.getSalePrice() > 0 ? p.getSalePrice() : p.getBasePrice() == null ? 0 : p.getBasePrice())
                .thenComparing(Parts::getPartName, Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER)));
        return out.subList(0, Math.min(out.size(), Math.max(1, Math.min(limit, 5000))));
    }

    public int availableQuantity(int partId) { return snapshot().availableQuantity(partId); }

    public List<Parts> findAvailable(int cat, String keyword, int limit) {
        if (cat < 1 || cat > 11) throw new IllegalArgumentException("Loại linh kiện không hợp lệ");
        Snapshot s = snapshot();
        String q = keyword == null ? "" : keyword.trim().toLowerCase(Locale.ROOT);
        List<Parts> out = new ArrayList<>();
        for (Parts p : s.partModels) {
            if (p.getPartId() == null || categoryOf(p) != cat || !s.available(p.getPartId())) continue;
            if (!isValidRecommendationProduct(p)) continue;
            if (!q.isEmpty() && (p.getPartName() == null
                    || !p.getPartName().toLowerCase(Locale.ROOT).contains(q))) continue;
            out.add(p);
        }
        out.sort(Comparator.<Parts>comparingDouble(p ->
                p.getSalePrice() != null && p.getSalePrice() > 0 ? p.getSalePrice()
                        : p.getBasePrice() == null ? 0 : p.getBasePrice())
                .thenComparing(Parts::getPartName, Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER)));
        return out.subList(0, Math.min(out.size(), Math.max(1, Math.min(limit, 5000))));
    }

    public Parts findAvailableById(int id) {
        Snapshot s = snapshot();
        if (!s.available(id)) return null;
        for (Parts p : s.partModels)
            if (p.getPartId() != null && p.getPartId() == id) return p;
        return null;
    }

    public boolean isCpuMainboardCompatible(int cpu, int board) {
        JsonObject c=snapshot().spec("spec_cpu",cpu), m=snapshot().spec("spec_mainboard",board);
        return c!=null && m!=null && (val(c,"socket_id")==0 || val(m,"socket_id")==0
                || val(c,"socket_id")==val(m,"socket_id"));
    }

    public boolean isRamMainboardCompatible(int ram, int board) {
        JsonObject r=snapshot().spec("spec_ram",ram), m=snapshot().spec("spec_mainboard",board);
        return r!=null && m!=null && (str(r,"ddr_type")==null || str(m,"ram_standard")==null
                || str(r,"ddr_type").trim().equalsIgnoreCase(str(m,"ram_standard").trim()));
    }

    public boolean hasCompatibleMainboardFor(int cpu, int ram) {
        Snapshot s=snapshot();
        JsonObject c=s.spec("spec_cpu",cpu), r=s.spec("spec_ram",ram);
        if(c==null || r==null) return false;
        for(Parts p:findAvailable(2,"",5000)) {
            JsonObject m=s.spec("spec_mainboard",p.getPartId());
            if(m!=null && (val(c,"socket_id")==0 || val(m,"socket_id")==0 || val(c,"socket_id")==val(m,"socket_id"))
                    && (str(r,"ddr_type")==null || str(m,"ram_standard")==null
                    || str(r,"ddr_type").equalsIgnoreCase(str(m,"ram_standard")))) return true;
        }
        return false;
    }

    public boolean isPsuEnough(int psu, int cpu, int vga) {
        Snapshot s=snapshot();
        JsonObject p=s.spec("spec_psu",psu), c=s.spec("spec_cpu",cpu), v=s.spec("spec_vga",vga);
        return p==null || val(p,"wattage") >= Math.ceil((val(c,"tdp_watts")+val(v,"tgp_watts"))*1.2);
    }

    public boolean hasCompatibilitySpecs(int cat,int id) {
        String table=switch(cat) {
            case 1 -> "spec_cpu"; case 2 -> "spec_mainboard"; case 3 -> "spec_ram";
            case 4 -> "spec_vga"; case 5,6 -> "spec_storage"; case 7 -> "spec_psu";
            case 8 -> "spec_case"; case 9 -> "spec_cooler"; case 10 -> "spec_monitor";
            default -> null;
        };
        return table==null || snapshot().spec(table,id)!=null;
    }

    public List<BuildPartItem> findSelectedByBuildId(int id) {
        Snapshot s=snapshot();
        List<BuildPartItem> out=new ArrayList<>();
        for(JsonElement e:s.buildDetails) {
            if(!e.isJsonObject()) continue;
            JsonObject o=e.getAsJsonObject();
            int partId=val(o,"part_id");
            if(val(o,"build_id")!=id || !"ACTIVE".equalsIgnoreCase(str(o,"status"))) continue;
            JsonObject p=s.parts.get(partId), inv=s.inventory.get(partId);
            if(p==null) continue;
            BuildPartItem x=new BuildPartItem();
            x.setPartId(partId); x.setCategoryId(val(p,"category_id")); x.setPartName(str(p,"part_name"));
            x.setQuantity(val(o,"quantity"));
            x.setUnitPrice(o.has("unit_price")&&!o.get("unit_price").isJsonNull()?o.get("unit_price").getAsDouble():0);
            x.setAvailableQuantity(Math.max(0,val(inv,"stock_quantity")-val(inv,"reserved_quantity")-val(inv,"damaged_quantity")));
            out.add(x);
        }
        out.sort(Comparator.comparingInt(BuildPartItem::getCategoryId)
                .thenComparing(BuildPartItem::getPartName,Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER)));
        return out;
    }

    public Map<Integer,Integer> findAverageFpsByVga(List<Integer> games,String resolution,String preset) {
        Snapshot s=snapshot();
        Map<Integer,List<Integer>> values=new HashMap<>();
        if(games==null) return new HashMap<>();
        for(JsonElement e:s.benchmarks) {
            if(!e.isJsonObject()) continue;
            JsonObject o=e.getAsJsonObject();
            if(!"ACTIVE".equalsIgnoreCase(str(o,"status"))
                    || !Objects.equals(resolution,str(o,"resolution"))
                    || !Objects.equals(preset,str(o,"graphics_preset"))
                    || !games.contains(val(o,"game_id"))) continue;
            values.computeIfAbsent(val(o,"vga_part_id"),k->new ArrayList<>()).add(val(o,"avg_fps"));
        }
        Map<Integer,Integer> out=new HashMap<>();
        for(var e:values.entrySet()) out.put(e.getKey(),
                (int)Math.round(e.getValue().stream().mapToInt(x->x).average().orElse(0)));
        return out;
    }
}
