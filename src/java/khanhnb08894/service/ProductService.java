package khanhnb08894.service;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import fourSome.model.Parts;
import fourSome.util.GitHubConfig;
import fourSome.util.GitHubJsonStore;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import khanhnb08894.dao.PartsDAO;

/** JSON/RAM-cache based product search and filtering service. */
public class ProductService {
    private final PartsDAO partsDAO = new PartsDAO();
    private final SpecService specService = new SpecService();
    private final GitHubJsonStore store = new GitHubJsonStore(GitHubConfig.load());

    public Parts findById(int partId) {
        return partId <= 0 ? null : partsDAO.findById(partId);
    }

    public Parts findByProductCode(String productCode) {
        return productCode == null || productCode.trim().isEmpty()
                ? null : partsDAO.getPartByProductCode(productCode.trim());
    }

    public List<Parts> getAllWithImages() { return partsDAO.getAllWithImages(); }

    public List<Parts> search(Integer categoryId, Integer brandId, Double minPrice,
            Double maxPrice, String keyword) {
        double min = minPrice != null && minPrice >= 0 ? minPrice : 0;
        double max = maxPrice != null && maxPrice > min ? maxPrice : 0;
        return partsDAO.filterParts(categoryId, brandId, min, max, keyword);
    }

    public List<Parts> filterAndSortParts(Integer categoryId, Integer brandId,
            Double minPrice, Double maxPrice, String keyword, boolean inStockOnly,
            boolean saleOnly, Double minRating, String socket, String chipset,
            String ramDdr, Integer ramCapacityGb, Integer minVramGb, Integer minCores,
            Integer minThreads, Double minBaseClockGhz, Double minBoostClockGhz,
            Integer minRamBusMhz, Integer minGamingScore, Integer maxVgaTgpWatts,
            Integer minStorageGb, String storageInterface, Integer minPsuWattage,
            String caseSize, String coolerType, String sortBy) {
        try {
            List<Parts> candidates = partsDAO.getAllWithImages();
            Map<Integer, JsonObject> brands = index("brands", "brand_id");
            Map<Integer, JsonObject> categories = index("categories", "category_id");
            Map<Integer, JsonObject> reviews = aggregateReviews();
            Map<Integer, Integer> stock = aggregateStock();
            Map<String, Map<Integer, JsonObject>> specs = new HashMap<>();
            for (String table : new String[]{"spec_cpu", "spec_mainboard", "spec_ram",
                    "spec_vga", "spec_storage", "spec_psu", "spec_case", "spec_cooler"}) {
                specs.put(table, index(table, "part_id"));
            }
            Map<Integer, JsonObject> sockets = index("socket_types", "socket_id");

            String term = lower(keyword);
            List<Parts> result = new ArrayList<>();
            for (Parts p : candidates) {
                if (p == null || !"ACTIVE".equalsIgnoreCase(p.getStatus())) continue;
                int id = value(p.getPartId());
                JsonObject brand = brands.get(value(p.getBrandId()));
                String brandName = text(brand, "brand_name");
                double price = p.getSalePrice() != null ? p.getSalePrice()
                        : number(p.getBasePrice());
                if (categoryId != null && categoryId > 0 && !categoryId.equals(p.getCategoryId())) continue;
                if (brandId != null && brandId > 0 && !brandId.equals(p.getBrandId())) continue;
                if (minPrice != null && minPrice > 0 && price < minPrice) continue;
                if (maxPrice != null && maxPrice > 0 && price > maxPrice) continue;
                if (!term.isEmpty() && !contains(p.getPartName(), term)
                        && !contains(p.getProductCode(), term) && !contains(brandName, term)
                        && !contains(p.getDescription(), term)) continue;
                if (inStockOnly && stock.getOrDefault(id, 0) <= 0) continue;
                if (saleOnly && (p.getSalePrice() == null || p.getSalePrice() <= 0
                        || p.getBasePrice() == null || p.getSalePrice() >= p.getBasePrice())) continue;
                if (minRating != null && minRating > 0
                        && number(reviews.get(id), "avg_rating") < minRating) continue;

                JsonObject cpu = row(specs, "spec_cpu", id);
                JsonObject main = row(specs, "spec_mainboard", id);
                JsonObject ram = row(specs, "spec_ram", id);
                JsonObject vga = row(specs, "spec_vga", id);
                JsonObject storage = row(specs, "spec_storage", id);
                JsonObject psu = row(specs, "spec_psu", id);
                JsonObject pcCase = row(specs, "spec_case", id);
                JsonObject category = categories.get(p.getCategoryId());
                String categoryCode = category == null ? "" : text(category, "category_code");
                JsonObject cooler = "COOLER".equalsIgnoreCase(categoryCode) ? row(specs, "spec_cooler", id) : null;

                String cpuSocket = socketName(cpu, sockets);
                String mainSocket = socketName(main, sockets);
                if (has(socket) && !contains(cpuSocket, lower(socket)) && !contains(mainSocket, lower(socket))) continue;
                if (has(chipset) && !contains(text(main, "chipset"), lower(chipset))
                        && !contains(text(vga, "gpu_chipset"), lower(chipset))) continue;
                if (has(ramDdr) && !equalsIgnoreCase(text(ram, "ddr_type"), ramDdr)
                        && !equalsIgnoreCase(text(main, "ram_standard"), ramDdr)
                        && !contains(text(cpu, "supported_ram_type"), lower(ramDdr))) continue;
                if (ramCapacityGb != null && ramCapacityGb > 0 && number(ram, "capacity_gb") != ramCapacityGb) continue;
                if (minVramGb != null && minVramGb > 0 && number(vga, "vram_capacity_gb") < minVramGb) continue;
                if (minCores != null && minCores > 0 && number(cpu, "cores") < minCores) continue;
                if (minThreads != null && minThreads > 0 && number(cpu, "threads") < minThreads) continue;
                if (minBaseClockGhz != null && minBaseClockGhz > 0 && number(cpu, "base_clock_ghz") < minBaseClockGhz) continue;
                if (minBoostClockGhz != null && minBoostClockGhz > 0 && number(cpu, "boost_clock_ghz") < minBoostClockGhz) continue;
                if (minRamBusMhz != null && minRamBusMhz > 0 && number(ram, "bus_speed_mhz") < minRamBusMhz) continue;
                if (minGamingScore != null && minGamingScore > 0 && number(p.getGamingPerformanceScore()) < minGamingScore) continue;
                if (maxVgaTgpWatts != null && maxVgaTgpWatts > 0
                        && (vga == null || number(vga, "tgp_watts") <= 0 || number(vga, "tgp_watts") > maxVgaTgpWatts)) continue;
                if (minStorageGb != null && minStorageGb > 0
                        && (storage == null || number(storage, "capacity_gb") < minStorageGb)) continue;
                if (has(storageInterface) && (storage == null || !contains(text(storage, "interface"), lower(storageInterface)))) continue;
                if (minPsuWattage != null && minPsuWattage > 0 && number(psu, "wattage") < minPsuWattage) continue;
                if (has(caseSize) && !csvContains(text(pcCase, "supported_motherboards"), caseSize)) continue;
                if (has(coolerType) && !equalsIgnoreCase(text(cooler, "cooler_type"), coolerType)) continue;
                result.add(p);
            }

            final String sort = sortBy == null ? "newest" : sortBy.trim().toLowerCase(Locale.ROOT);
            Comparator<Parts> comparator;
            switch (sort) {
                case "price_asc":
                    comparator = Comparator.comparingDouble(p -> price(p)); break;
                case "price_desc":
                    comparator = Comparator.comparingDouble((Parts p) -> price(p)).reversed(); break;
                case "perf_desc":
                    comparator = Comparator.comparingInt((Parts p) -> value(p.getGamingPerformanceScore())).reversed(); break;
                case "popular":
                    comparator = Comparator.comparingInt((Parts p) -> value(p.getSoldCount())).reversed()
                            .thenComparing(Comparator.comparingInt((Parts p) -> value(p.getViewCount())).reversed()); break;
                default:
                    comparator = Comparator.comparing((Parts p) -> p.getPartId(),
                            Comparator.nullsLast(Comparator.reverseOrder()));
            }
            result.sort(comparator.thenComparing(p -> p.getPartId(),
                    Comparator.nullsLast(Comparator.reverseOrder())));
            return result;
        } catch (Exception ex) {
            System.err.println("[ProductService.filterAndSortParts] JSON read failed: "
                    + ex.getClass().getSimpleName() + ": " + ex.getMessage());
            return new ArrayList<>();
        }
    }

    private Map<Integer, JsonObject> index(String table, String idKey) throws Exception {
        Map<Integer, JsonObject> result = new HashMap<>();
        JsonArray rows = store.readArray(table + ".json");
        for (JsonElement e : rows) if (e.isJsonObject()) {
            JsonObject row = e.getAsJsonObject();
            int id = integer(row, idKey);
            if (id > 0) result.put(id, row);
        }
        return result;
    }

    private Map<Integer, JsonObject> aggregateReviews() throws Exception {
        Map<Integer, double[]> sums = new HashMap<>();
        for (JsonElement e : store.readArray("part_reviews.json")) {
            if (!e.isJsonObject()) continue;
            JsonObject r = e.getAsJsonObject();
            if (!"VISIBLE".equalsIgnoreCase(text(r, "status"))) continue;
            int id = integer(r, "part_id");
            double rating = number(r, "quality_rating");
            if (id > 0) { double[] v=sums.computeIfAbsent(id,k->new double[2]); v[0]+=rating; v[1]++; }
        }
        Map<Integer, JsonObject> out = new HashMap<>();
        sums.forEach((id,v)->{ JsonObject o=new JsonObject(); o.addProperty("avg_rating",v[0]/v[1]); out.put(id,o); });
        return out;
    }

    private Map<Integer, Integer> aggregateStock() throws Exception {
        Map<Integer, Integer> out = new HashMap<>();
        for (JsonElement e : store.readArray("inventory.json")) {
            if (!e.isJsonObject()) continue;
            JsonObject r=e.getAsJsonObject();
            if (!"ACTIVE".equalsIgnoreCase(text(r,"status"))) continue;
            int id=integer(r,"part_id");
            int available=Math.max(0,integer(r,"stock_quantity")-integer(r,"reserved_quantity")-integer(r,"damaged_quantity"));
            if(id>0) out.merge(id,available,Integer::sum);
        }
        return out;
    }

    private static JsonObject row(Map<String,Map<Integer,JsonObject>> m,String table,int id){return m.getOrDefault(table,java.util.Collections.emptyMap()).get(id);}
    private static String socketName(JsonObject spec,Map<Integer,JsonObject> sockets){return spec==null?null:text(sockets.get(integer(spec,"socket_id")),"socket_name");}
    private static boolean csvContains(String csv,String wanted){if(csv==null)return false;String w=wanted.toLowerCase(Locale.ROOT).replace(" ","");for(String s:csv.toLowerCase(Locale.ROOT).split("[,/;|]"))if(s.trim().replace(" ","").equals(w))return true;return false;}
    private static boolean contains(String value,String term){return value!=null&&term!=null&&value.toLowerCase(Locale.ROOT).contains(term);}
    private static String lower(String s){return s==null?"":s.trim().toLowerCase(Locale.ROOT);}
    private static boolean has(String s){return s!=null&&!s.trim().isEmpty();}
    private static boolean equalsIgnoreCase(String a,String b){return a!=null&&b!=null&&a.equalsIgnoreCase(b.trim());}
    private static int integer(JsonObject o,String k){if(o==null||!o.has(k)||o.get(k).isJsonNull())return 0;try{return o.get(k).getAsInt();}catch(Exception e){return 0;}}
    private static String text(JsonObject o,String k){return o==null||!o.has(k)||o.get(k).isJsonNull()?null:o.get(k).getAsString();}
    private static double number(JsonObject o,String k){if(o==null||!o.has(k)||o.get(k).isJsonNull())return 0;try{return o.get(k).getAsDouble();}catch(Exception e){return 0;}}
    private static double number(Number n){return n==null?0:n.doubleValue();}
    private static int value(Number n){return n==null?0:n.intValue();}
    private static double price(Parts p){return p.getSalePrice()!=null?p.getSalePrice():number(p.getBasePrice());}

    public List<Parts> filterAdminParts(Integer categoryId,Integer brandId,String keyword){return partsDAO.filterAdminParts(categoryId,brandId,keyword);}
    public List<String[]> getGeneralSpec(int partId){return partId<=0?java.util.Collections.emptyList():specService.getGeneralInfo(partId);}
    public List<String[]> getTechSpecs(int partId){return partId<=0?java.util.Collections.emptyList():specService.getTechSpecs(partId);}
    public Map<Integer,String> getSpecSummaries(){return specService.getSummaries();}
    public boolean addPart(Parts part){return part!=null&&part.getPartName()!=null&&!part.getPartName().trim().isEmpty()&&partsDAO.insertAndReturnId(part)>0;}
    public boolean updatePart(Parts part){return part!=null&&part.getPartId()!=null&&part.getPartId()>0&&partsDAO.update(part);}
    public boolean setStatus(int partId,String status){return partId>0&&status!=null&&!status.trim().isEmpty()&&partsDAO.setStatus(partId,status.trim());}
}
