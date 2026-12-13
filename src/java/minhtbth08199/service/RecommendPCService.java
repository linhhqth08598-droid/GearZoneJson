package minhtbth08199.service;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import fourSome.util.JsonTableAccess;
import fourSome.model.BudgetTierRules;
import fourSome.model.Parts;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.HashMap;
import java.util.Map;
import linhhqth08598.service.BudgetTierService;
import minhtbth08199.dao.BuildPartsDAO;
import khanhnb08894.service.CompatibilityService;

/** Lập cấu hình mẫu theo ngân sách, ưu tiên linh kiện còn hàng và điểm hiệu năng. */
public class RecommendPCService {
    private final BuildPartsDAO catalog = new BuildPartsDAO();
    private final BudgetTierService budgetTierService = new BudgetTierService();
    // A recommended complete setup includes a monitor; HDD, cooler and peripherals remain optional.
    // Pick RAM before the motherboard so the selected board can match its DDR generation.
    private static final int[] CATEGORIES = {3, 1, 2, 4, 5, 6, 7, 8, 9, 10};
    // Eight required slots for a complete recommended setup, including a monitor that meets the requested refresh rate.
    private static final int[] REQUIRED_CATS = {1, 2, 3, 4, 5, 7, 8, 10};
    private static final String[] REQUIRED_LABELS = {"CPU", "Mainboard", "RAM", "Card đồ họa", "SSD", "Nguồn", "Vỏ máy (Case)", "Màn hình"};

    /** Exact price range for a complete, in-stock eight-category PC; uses list/base prices and shared compatibility rules. */
    public Map<String,Object> availableBudgetRange() {
        Map<String,Object> result=new HashMap<>();
        result.put("available",false);
        Map<Integer,List<Parts>> candidates=new HashMap<>();
        List<String> missing=new ArrayList<>();
        for(int i=0;i<REQUIRED_CATS.length;i++){
            int category=REQUIRED_CATS[i];
            List<Parts> rows=catalog.findAvailable(category,"",5000);
            if(rows==null||rows.isEmpty())missing.add(REQUIRED_LABELS[i]);
            else candidates.put(category,new ArrayList<>(rows));
        }
        if(!missing.isEmpty()){
            result.put("message","Chưa thể tính khoảng ngân sách: kho chưa có Serial IN_STOCK cho "+String.join(", ",missing)+". Cần nhập/đối soát Serial trước.");
            return result;
        }
        for(int category:REQUIRED_CATS){
            candidates.get(category).removeIf(part -> part.getPartId()==null
                    || part.getBasePrice()==null || part.getBasePrice()<=0);
            if(candidates.get(category).isEmpty()){
                result.put("message","Chưa thể tính khoảng ngân sách: nhóm "+REQUIRED_LABELS[indexOfRequired(REQUIRED_CATS,category)]
                        +" chưa có linh kiện còn Serial IN_STOCK và giá gốc hợp lệ.");
                return result;
            }
        }
        BudgetExtreme min=searchBudgetExtreme(candidates,true);
        BudgetExtreme max=searchBudgetExtreme(candidates,false);
        if(min.limitReached||max.limitReached){
            result.put("message","Danh mục quá lớn để xác minh toàn bộ tổ hợp tương thích trong một lượt. Chưa công bố khoảng ngân sách nhằm tránh kết quả ước lượng sai.");
            return result;
        }
        if(!Double.isFinite(min.total)||!Double.isFinite(max.total)){
            result.put("message","Chưa tìm được bộ cấu hình đủ 8 nhóm có Serial IN_STOCK và tương thích theo các quy tắc hiện hành.");
            return result;
        }
        result.put("available",true);
        result.put("min",Math.round(min.total));
        result.put("max",Math.round(max.total));
        result.put("message","Giá gốc niêm yết của hai tổ hợp đủ 8 nhóm có Serial IN_STOCK và tương thích.");
        return result;
    }

    private static final class BudgetExtreme {
        double total;
        boolean limitReached;
        int visited;
        BudgetExtreme(boolean minimum){total=minimum?Double.POSITIVE_INFINITY:Double.NEGATIVE_INFINITY;}
    }

    /** Exact branch-and-bound search; never reports an unverified min/max combination. */
    private BudgetExtreme searchBudgetExtreme(Map<Integer,List<Parts>> source,boolean minimum){
        Map<Integer,List<Parts>> ordered=new HashMap<>();
        for(int category:REQUIRED_CATS){
            List<Parts> rows=new ArrayList<>(source.get(category));
            rows.sort(minimum?java.util.Comparator.comparingDouble(this::listPrice)
                    :java.util.Comparator.comparingDouble(this::listPrice).reversed());
            ordered.put(category,rows);
        }
        double[] remainingBound=new double[REQUIRED_CATS.length+1];
        for(int i=REQUIRED_CATS.length-1;i>=0;i--){
            List<Parts> rows=ordered.get(REQUIRED_CATS[i]);
            double bound=minimum?listPrice(rows.get(0)):listPrice(rows.get(0));
            remainingBound[i]=remainingBound[i+1]+bound;
        }
        BudgetExtreme best=new BudgetExtreme(minimum);
        searchBudgetExtremeAt(0,0d,ordered,remainingBound,new HashMap<>(),new CompatibilityService(),best,minimum);
        return best;
    }

    private void searchBudgetExtremeAt(int index,double total,Map<Integer,List<Parts>> candidates,
            double[] remainingBound,Map<String,Integer> selected,CompatibilityService checker,
            BudgetExtreme best,boolean minimum){
        if(best.limitReached)return;
        if(++best.visited>500000){best.limitReached=true;return;}
        if(index==REQUIRED_CATS.length){
            if(minimum?total<best.total:total>best.total)best.total=total;
            return;
        }
        if(Double.isFinite(best.total)){
            double bound=total+remainingBound[index];
            if(minimum&&bound>=best.total)return;
            if(!minimum&&bound<=best.total)return;
        }
        int category=REQUIRED_CATS[index];
        String key=compatibilityKey(category);
        for(Parts part:candidates.get(category)){
            if(best.limitReached)return;
            double nextTotal=total+listPrice(part);
            if(Double.isFinite(best.total)){
                double bound=nextTotal+remainingBound[index+1];
                if(minimum&&bound>=best.total)continue;
                if(!minimum&&bound<=best.total)continue;
            }
            selected.put(key,part.getPartId());
            if(checker.checkBuildForAvailability(selected).getErrors().isEmpty()){
                searchBudgetExtremeAt(index+1,nextTotal,candidates,remainingBound,selected,checker,best,minimum);
            }
            selected.remove(key);
        }
    }

    private double listPrice(Parts part) {
        return part==null||part.getBasePrice()==null?0d:part.getBasePrice();
    }

    private static String compatibilityKey(int categoryId) {
        return switch(categoryId){
            case 1 -> "cpu"; case 2 -> "main"; case 3 -> "ram"; case 4 -> "vga";
            case 5 -> "ssd"; case 6 -> "hdd"; case 7 -> "psu"; case 8 -> "case"; case 9 -> "cooler"; case 10 -> "monitor";
            default -> null;
        };
    }

    public List<Integer> availableRamSizes() {
        return catalog.findAvailableRamCapacities();
    }

    public List<Integer> availableMonitorRefreshRates() {
        return catalog.findAvailableMonitorRefreshRates();
    }

    public List<Integer> availableSsdCapacities() {
        return catalog.findAvailableSsdCapacities();
    }

    public List<Parts> findReplacementCandidates(int categoryId, int excludePartId, String mode,
                                                 Double maxPrice, Integer minPerfScore, int limit) {
        if (categoryId < 1 || categoryId > 11) {
            return List.of();
        }
        String cleanMode = mode == null ? "BALANCED" : mode.trim().toUpperCase(java.util.Locale.ROOT);
        List<Parts> out = new ArrayList<>();
        double currentPrice = 0d; int currentScore = 0;
        try { for (JsonElement e : JsonTableAccess.rows("parts")) { JsonObject row=e.getAsJsonObject(); if(row.has("part_id")&&!row.get("part_id").isJsonNull()&&row.get("part_id").getAsInt()==excludePartId){ currentPrice=row.has("sale_price")&&!row.get("sale_price").isJsonNull()?row.get("sale_price").getAsDouble():row.get("base_price").getAsDouble(); currentScore=row.has("gaming_performance_score")&&!row.get("gaming_performance_score").isJsonNull()?row.get("gaming_performance_score").getAsInt():0; break; } } } catch(Exception ignored) {}
        try {
            for (Parts p : catalog.findAvailable(categoryId, "", 5000)) {
                if (p.getPartId() == null || p.getPartId() == excludePartId) continue;
                double price = price(p);
                int score = p.getGamingPerformanceScore() == null ? 0 : p.getGamingPerformanceScore();
                if (maxPrice != null && Double.isFinite(maxPrice) && maxPrice > 0 && price > maxPrice) continue;
                if (minPerfScore != null && minPerfScore > 0 && score < minPerfScore) continue;
                if (("EQUAL_PERF_CHEAPER".equals(cleanMode) || "CHEAPER".equals(cleanMode)) && currentPrice > 0 && price >= currentPrice) continue;
                if (("EQUAL_PERF_CHEAPER".equals(cleanMode) || "CHEAPER".equals(cleanMode)) && currentScore > 0 && score < Math.ceil(currentScore * 0.85d)) continue;
                out.add(p);
            }
            if ("LOWER_COST".equals(cleanMode) || "SAVING".equals(cleanMode) || ("EQUAL_PERF_CHEAPER".equals(cleanMode) || "CHEAPER".equals(cleanMode))) {
                out.sort(java.util.Comparator.comparingDouble(this::price)
                        .thenComparing(Parts::getGamingPerformanceScore, java.util.Comparator.nullsLast(java.util.Comparator.reverseOrder())));
            } else {
                out.sort(java.util.Comparator.comparingInt((Parts p) -> p.getGamingPerformanceScore() == null ? 0 : p.getGamingPerformanceScore()).reversed()
                        .thenComparingDouble(this::price));
            }
            return out.subList(0, Math.min(out.size(), Math.max(1, Math.min(limit, 5000))));
        } catch (Exception e) {
            e.printStackTrace();
            return out;
        }
    }

    /** Candidate replacement validated against every other component in the current build. */
    public List<Parts> findReplacementCandidates(int categoryId, int excludePartId, String mode,
            Double maxPrice, Integer minPerfScore, int limit, Map<String,Integer> selectedPartIds) {
        List<Parts> candidates = findReplacementCandidates(categoryId, excludePartId, mode, maxPrice, minPerfScore, 5000);
        Map<String,Integer> base = selectedPartIds == null ? new HashMap<>() : new HashMap<>(selectedPartIds);
        String slot = switch(categoryId) {
            case 1 -> "cpu"; case 2 -> "main"; case 3 -> "ram"; case 4 -> "vga";
            case 5 -> "ssd"; case 6 -> "hdd"; case 7 -> "psu"; case 8 -> "case";
            case 9 -> "cooler"; case 10 -> "monitor"; default -> null;
        };
        if (slot == null) return List.of();
        String existingKey = slot;
        if (categoryId == 5 || categoryId == 6) {
            for (Map.Entry<String,Integer> e : base.entrySet()) if (e.getValue() != null && e.getValue() == excludePartId) { existingKey=e.getKey(); break; }
        }
        base.remove(existingKey);
        List<Parts> valid = new ArrayList<>();
        CompatibilityService checker = new CompatibilityService();
        for (Parts candidate : candidates) {
            if (candidate == null || candidate.getPartId() == null || candidate.getPartId() == excludePartId) continue;
            if (catalog.availableQuantity(candidate.getPartId()) <= 0) continue;
            Map<String,Integer> trial = new HashMap<>(base);
            trial.put(existingKey, candidate.getPartId());
            if (categoryId == 3) trial.put("ramQty", 1);
            if (checker.checkBuildForAvailability(trial).getErrors().isEmpty()) valid.add(candidate);
        }
        return valid.subList(0, Math.min(valid.size(), Math.max(1, Math.min(limit, 5000))));
    }
    public double calculateReplacementSavings(Parts currentPart, Parts replacementPart) {
        if (currentPart == null || replacementPart == null) {
            return 0.0;
        }
        return price(currentPart) - price(replacementPart);
    }

    public double calculateTotalWithAssembly(double buildTotalPrice, String assemblyMode) {
        double base = Math.max(0.0, buildTotalPrice);
        if ("AT_STORE".equalsIgnoreCase(assemblyMode)) {
            return base + dungntth08581.service.AssemblyService.feeOf(dungntth08581.service.AssemblyService.AT_STORE);
        }
        if ("DELIVER_ASSEMBLED".equalsIgnoreCase(assemblyMode)) {
            return base + dungntth08581.service.AssemblyService.feeOf(dungntth08581.service.AssemblyService.DELIVER);
        }
        return base;
    }

    public double calculateTotalAfterPromotions(int userId, String couponCode, double shippingFee) {
        dungntth08581.service.PromotionService promoService = new dungntth08581.service.PromotionService();
        dungntth08581.service.PromotionService.Result res = promoService.preview(userId, couponCode, Math.max(0.0, shippingFee));
        double goodsAfterPromo = res.getSubtotal().subtract(res.getGoodsDiscount()).max(java.math.BigDecimal.ZERO).doubleValue();
        double effectiveShipping = Math.max(0.0, shippingFee) - res.getShippingDiscount().max(java.math.BigDecimal.ZERO).doubleValue();
        return Math.max(0.0, goodsAfterPromo) + Math.max(0.0, effectiveShipping);
    }

    public List<Parts> recommend(double budget, String purpose, String priority, String game, int ramGb, int fps) {
        return recommend(budget, purpose, priority, game, ramGb, fps, List.of(), "1080p", "HIGH", 0, false, "ANY");
    }

    public List<Parts> recommend(double budget, String purpose, String priority, String game, int ramGb, int fps,
                                 List<Integer> gameIds, String resolution, String graphicsPreset, int storageGb,
                                 boolean wantsRgb, String designStyle) {
        if (budget < 3_000_000) throw new IllegalArgumentException("Ngân sách quá thấp để đề xuất cấu hình.");
        double[] weights = resolveWeights(budget, purpose, priority, game);
        if (ramGb < 1 || ramGb > 256) throw new IllegalArgumentException("Dung lượng RAM hỗ trợ tối đa 256 GB.");
        Map<Integer, Integer> ramCapacityByPart = catalog.findAvailableRamCapacitiesByPartId();
        Map<Integer, Integer> refreshRateByPart = catalog.findAvailableMonitorRefreshRatesByPartId();
        Map<Integer, Integer> ssdCapacityByPart = catalog.findAvailableSsdCapacitiesByPartId();
        Map<Integer, Integer> benchmarkByVga = catalog.findAverageFpsByVga(gameIds, resolution, graphicsPreset);
        int[] required = REQUIRED_CATS;
        String[] labels = REQUIRED_LABELS;
        Map<Integer, List<Parts>> candidatesByCat = new HashMap<>();
        Map<Integer, Double> minPriceByCat = new HashMap<>();
        for (int req : required) {
            List<Parts> list = catalog.findAvailable(req, "", 5000);
            if (req == 5 && storageGb > 0) list.removeIf(part -> ssdCapacityByPart.getOrDefault(part.getPartId(), 0) < storageGb);
            if (req == 4) {
                for (Parts part : list) {
                    Integer benchmark = benchmarkByVga.get(part.getPartId());
                    if (benchmark != null && benchmark > 0) part.setGamingPerformanceScore(benchmark);
                }
            }
            for (Parts part : list) {
                int preferenceBoost = wantsRgb && Boolean.TRUE.equals(part.getIsRgb()) ? 1 : 0;
                if (matchesDesignStyle(part.getPartName(), designStyle)) preferenceBoost++;
                if (preferenceBoost > 0) part.setGamingPerformanceScore(
                        (part.getGamingPerformanceScore() == null ? 0 : part.getGamingPerformanceScore()) + preferenceBoost);
            }
            candidatesByCat.put(req, list);
            minPriceByCat.put(req, minimumPrice(list, req, ramGb, fps, ramCapacityByPart, refreshRateByPart));
        }
        double ramReserve = minPriceByCat.get(3);
        if (!Double.isFinite(ramReserve)) throw new IllegalArgumentException("Không còn RAM " + ramGb + " GB trong kho.");
        double totalMinRequired = 0;
        for (int req : required) {
            double mp = minPriceByCat.get(req);
            if (!Double.isFinite(mp)) {
                throw new IllegalArgumentException("Kho hiện tại chưa đủ linh kiện còn hàng cho nhóm bắt buộc: " + labels[indexOfRequired(required, req)] + ".");
            }
            totalMinRequired += mp;
        }
        if (totalMinRequired > budget) {
            throw new IllegalArgumentException("Ngân sách hiện tại chưa đủ để ghép đủ 8/8 nhóm linh kiện bắt buộc, bao gồm màn hình đạt tần số quét đã chọn (tối thiểu cần khoảng " + formatVnd(totalMinRequired) + ").");
        }
        return assembleBuild(budget, weights, priority, ramGb, fps, required, labels,
                candidatesByCat, minPriceByCat, ramCapacityByPart, refreshRateByPart);
    }

    private List<Parts> assembleBuild(double budget, double[] weights, String priority, int ramGb, int fps,
                                      int[] required, String[] labels,
                                      Map<Integer, List<Parts>> candidatesByCat,
                                      Map<Integer, Double> minPriceByCat,
                                      Map<Integer, Integer> ramCapacityByPart,
                                      Map<Integer, Integer> refreshRateByPart) {
        List<Parts> picked = new ArrayList<>();
        Map<Integer, Parts> byCategory = new HashMap<>();
        double used = 0;
        double carryOver = 0;
        for (int index=0; index<CATEGORIES.length; index++) {
            int cat = CATEGORIES[index];
            // Cost mode keeps only the eight required slots, including the requested monitor; optional parts do not inflate the total.
            if ("cost".equals(priority) && !isRequiredCategory(cat)) continue;
            List<Parts> candidates = candidatesByCat.getOrDefault(cat, catalog.findAvailable(cat, "", 5000));
            double baseCap = budget * weights[index];
            double cap = (cat == 3) ? budget : (baseCap + carryOver);
            double reservedForLaterRequired = sumRemainingMinRequired(required, minPriceByCat, byCategory, cat);
            double availableForPart = budget - used - reservedForLaterRequired;
            Parts choice = null;
            for (Parts p : candidates) {
                double price = price(p);
                if (!matchesRequestedSpecs(cat, p, ramGb, fps, ramCapacityByPart, refreshRateByPart)) continue;
                if (!fitsCompatibility(cat, p, byCategory)) continue;
                if (price <= Math.min(cap, availableForPart) && betterChoice(cat, p, choice, budget, priority)) choice=p;
            }
            // Keep the selected RAM capacity and requested display refresh rate even in fallback.
            if (choice == null) for (Parts p : candidates) {
                double price = price(p);
                if (!matchesRequestedSpecs(cat, p, ramGb, fps, ramCapacityByPart, refreshRateByPart)) continue;
                if (!fitsCompatibility(cat, p, byCategory)) continue;
                if (price <= availableForPart && betterChoice(cat, p, choice, budget, priority)) choice=p;
            }
            if (choice != null && price(choice) <= budget-used) {
                double chosenPrice = price(choice);
                picked.add(choice);
                byCategory.put(cat, choice);
                used += chosenPrice;
                if (cat != 3) {
                    carryOver = Math.max(0, cap - chosenPrice);
                }
            } else if (cat != 3) {
                carryOver += baseCap;
            }
        }
        used = ensureAllRequiredPicked(picked, byCategory, required, candidatesByCat, budget, used, priority,
                ramGb, fps, ramCapacityByPart, refreshRateByPart);
        upgradeWithRemainingBudget(picked, byCategory, required, candidatesByCat, budget, used,
                priority, ramGb, fps, ramCapacityByPart, refreshRateByPart);
        // CPU, mainboard và RAM là một nền tảng phụ thuộc socket/DDR; thử nâng cấp theo tổ hợp
        // để tránh việc từng món riêng lẻ bị loại vì đang ghép với linh kiện cũ không tương thích.
        upgradeCompatiblePlatformCombo(picked, byCategory, candidatesByCat, budget, priority,
                ramGb, fps, ramCapacityByPart, refreshRateByPart);
        used = ensureAllRequiredPicked(picked, byCategory, required, candidatesByCat, budget,
                totalPickedPrice(picked), priority, ramGb, fps, ramCapacityByPart, refreshRateByPart);
        fitPsuToSelectedLoad(picked, byCategory, candidatesByCat, budget);
        enforceBudgetLimit(picked, byCategory, required, candidatesByCat, budget,
                ramGb, fps, ramCapacityByPart, refreshRateByPart);
        used = totalPickedPrice(picked);
        logBuildDiagnostic(budget, used, byCategory, required, labels);
        if (picked.isEmpty()) throw new IllegalStateException("Không tìm thấy linh kiện còn hàng phù hợp ngân sách này.");
        List<String> missing = new ArrayList<>();
        for (int i = 0; i < required.length; i++) if (!byCategory.containsKey(required[i])) missing.add(labels[i]);
        if (!missing.isEmpty()) throw new IllegalArgumentException("Ngân sách hoặc tồn kho hiện tại chưa đủ để tạo build đầy đủ. Chưa chọn được: " + String.join(", ", missing) + ". Hãy thử mức ngân sách cao hơn.");
        if (totalPickedPrice(picked) > budget + 0.01) {
            throw new IllegalArgumentException("Tổng cấu hình (" + formatVnd(totalPickedPrice(picked)) + ") vượt quá ngân sách (" + formatVnd(budget) + ").");
        }
        return picked;
    }

    private void enforceBudgetLimit(List<Parts> picked, Map<Integer, Parts> byCategory,
                                    int[] required, Map<Integer, List<Parts>> candidatesByCat,
                                    double budget, int ramGb, int fps,
                                    Map<Integer, Integer> ramCapacityByPart,
                                    Map<Integer, Integer> refreshRateByPart) {
        for (int guard = 0; guard < 32 && totalPickedPrice(picked) > budget + 0.01; guard++) {
            boolean changed = false;
            int[] downgradeOrder = {4, 1, 2, 5, 7, 10, 3, 9, 6};
            for (int cat : downgradeOrder) {
                Parts current = byCategory.get(cat);
                if (current == null) continue;
                double curPrice = price(current);
                double needReduction = totalPickedPrice(picked) - budget;
                List<Parts> candidates = candidatesByCat.getOrDefault(cat, catalog.findAvailable(cat, "", 5000));
                Parts cheaper = null;
                for (Parts p : candidates) {
                    double pPrice = price(p);
                    if (pPrice >= curPrice) continue;
                    if (!matchesRequestedSpecs(cat, p, ramGb, fps, ramCapacityByPart, refreshRateByPart)) continue;
                    Map<Integer, Parts> trial = new HashMap<>(byCategory);
                    trial.put(cat, p);
                    if (!fitsCompatibility(cat, p, trial)) continue;
                    if (cheaper == null || (curPrice - pPrice >= needReduction && pPrice > price(cheaper))
                            || (price(cheaper) - curPrice < needReduction && pPrice < price(cheaper))) {
                        cheaper = p;
                    }
                }
                if (cheaper != null) {
                    byCategory.put(cat, cheaper);
                    for (int i = 0; i < picked.size(); i++) {
                        if (picked.get(i).getPartId() == current.getPartId()) {
                            picked.set(i, cheaper);
                            break;
                        }
                    }
                    changed = true;
                    break;
                }
            }
            if (!changed) {
                for (int i = picked.size() - 1; i >= 0 && totalPickedPrice(picked) > budget + 0.01; i--) {
                    Parts p = picked.get(i);
                    boolean isReq = false;
                    for (int r : required) if (r == p.getCategoryId()) isReq = true;
                    if (!isReq) {
                        byCategory.remove(p.getCategoryId());
                        picked.remove(i);
                        changed = true;
                        break;
                    }
                }
            }
            if (!changed) break;
        }
    }

    private void fitPsuToSelectedLoad(List<Parts> picked, Map<Integer, Parts> byCategory,
                                      Map<Integer, List<Parts>> candidatesByCat, double budget) {
        Parts cpu = byCategory.get(1);
        Parts vga = byCategory.get(4);
        Parts currentPsu = byCategory.get(7);
        if (currentPsu == null || (cpu == null && vga == null)) return;
        if (fitsCompatibility(7, currentPsu, byCategory)) return;

        double otherCost = totalPickedPrice(picked) - price(currentPsu);
        List<Parts> psuList = candidatesByCat.getOrDefault(7, catalog.findAvailable(7, "", 5000));
        for (Parts candidate : psuList) {
            if (otherCost + price(candidate) > budget) continue;
            if (fitsCompatibility(7, candidate, byCategory)) {
                byCategory.put(7, candidate);
                for (int i = 0; i < picked.size(); i++) {
                    if (picked.get(i).getPartId() == currentPsu.getPartId()) {
                        picked.set(i, candidate);
                        return;
                    }
                }
                picked.add(candidate);
                return;
            }
        }
    }

    private void logBuildDiagnostic(double budget, double used, Map<Integer, Parts> byCategory,
                                  int[] required, String[] labels) {
        List<String> missing = new ArrayList<>();
        for (int i = 0; i < required.length; i++) {
            if (!byCategory.containsKey(required[i])) {
                missing.add(labels[i] + "(cat=" + required[i] + ")");
            }
        }
        StringBuilder pickedSummary = new StringBuilder();
        for (Map.Entry<Integer, Parts> entry : byCategory.entrySet()) {
            if (pickedSummary.length() > 0) pickedSummary.append(", ");
            pickedSummary.append("cat").append(entry.getKey())
                         .append("=").append(entry.getValue().getPartName())
                         .append("(").append(formatVnd(price(entry.getValue()))).append(")");
        }
        System.out.println("[RecommendPCService] budget=" + formatVnd(budget)
                + ", totalPicked=" + formatVnd(totalPickedPrice(new ArrayList<>(byCategory.values())))
                + ", used=" + formatVnd(used)
                + ", pickedCount=" + byCategory.size()
                + ", missingRequired=" + (missing.isEmpty() ? "NONE" : String.join("; ", missing))
                + ", parts=[" + pickedSummary + "]");
    }

    private int indexOfRequired(int[] required, int cat) {
        for (int i = 0; i < required.length; i++) if (required[i] == cat) return i;
        return 0;
    }

    private double sumRemainingMinRequired(int[] required, Map<Integer, Double> minPriceByCat,
                                           Map<Integer, Parts> byCategory, int currentCat) {
        double sum = 0;
        for (int req : required) {
            if (req == currentCat || byCategory.containsKey(req)) continue;
            double mp = minPriceByCat.getOrDefault(req, 0.0);
            if (Double.isFinite(mp)) sum += mp;
        }
        return sum;
    }

    private double totalPickedPrice(List<Parts> picked) {
        double sum = 0;
        for (Parts p : picked) sum += price(p);
        return sum;
    }

    private double ensureAllRequiredPicked(List<Parts> picked, Map<Integer, Parts> byCategory,
                                          int[] required, Map<Integer, List<Parts>> candidatesByCat,
                                          double budget, double used, String priority, int ramGb, int fps,
                                          Map<Integer, Integer> ramCapacityByPart,
                                          Map<Integer, Integer> refreshRateByPart) {
        double currentUsed = used;
        for (int req : required) {
            if (byCategory.containsKey(req)) continue;
            double rem = budget - currentUsed;
            List<Parts> candidates = candidatesByCat.getOrDefault(req, catalog.findAvailable(req, "", 5000));
            Parts best = null;
            for (Parts p : candidates) {
                double pPrice = price(p);
                if (pPrice > rem) continue;
                if (!matchesRequestedSpecs(req, p, ramGb, fps, ramCapacityByPart, refreshRateByPart)) continue;
                if (!fitsCompatibility(req, p, byCategory)) continue;
                if (best == null || ("cost".equals(priority) ? pPrice < price(best) : (score(p) > score(best) || (score(p) == score(best) && pPrice < price(best))))) {
                    best = p;
                }
            }
            if (best != null) {
                picked.add(best);
                byCategory.put(req, best);
                currentUsed += price(best);
            }
        }
        return currentUsed;
    }

    private String formatVnd(double v) {
        return java.text.NumberFormat.getInstance(new java.util.Locale("vi", "VN")).format(Math.round(v)) + " ₫";
    }

    private int remainingRequiredCount(int currentIndex, Map<Integer, Parts> byCategory) {
        int[] required = REQUIRED_CATS;
        int count = 0;
        for (int req : required) {
            if (byCategory.containsKey(req)) continue;
            for (int i = currentIndex; i < CATEGORIES.length; i++) {
                if (CATEGORIES[i] == req) { count++; break; }
            }
        }
        return count;
    }

    private double[] resolveWeights(double budget, String purpose, String priority, String game) {
        double[] weights = "office".equals(purpose)
                ? new double[]{.14, .16, .09, .02, .11, .06, .12, .035, .025, .16}
                : new double[]{.12, .20, .09, .28, .07, .035, .11, .035, .025, .035};
        BudgetTierRules tier = budgetTierService.findTier(BigDecimal.valueOf(budget));
        if (tier != null && !"office".equals(purpose)) {
            double cpuW = tier.getCpuPercent() / 100.0;
            double gpuW = tier.getGpuPercent() / 100.0;
            double ramW = tier.getRamPercent() / 100.0;
            double stoW = tier.getStoragePercent() / 100.0;
            double othW = tier.getOtherPercent() / 100.0;
            weights = new double[]{
                ramW,
                cpuW,
                othW * 0.45,
                gpuW,
                stoW * 0.75,
                stoW * 0.25,
                othW * 0.25,
                othW * 0.30,
                othW * 0.15,
                0.06
            };
        }
        if ("cs2".equals(game)) { weights[1] += .06; weights[3] -= .06; }
        if ("valorant".equals(game) || "lol".equals(game)) { weights[1] += .03; weights[3] -= .03; }
        if ("cpu".equals(priority)) { weights[1] += .04; weights[3] -= .04; }
        if ("gpu".equals(priority)) { weights[3] += .05; weights[1] -= .05; }
        if ("cost".equals(priority)) { weights[1] -= .02; weights[3] -= .04; weights[5] += .02; weights[7] += .02; }
        return weights;
    }

    public double price(Parts p) { return p.getSalePrice()!=null ? p.getSalePrice() : p.getBasePrice(); }
    private boolean isRequiredCategory(int category) {
        for (int required : REQUIRED_CATS) {
            if (required == category) return true;
        }
        return false;
    }

    private boolean betterChoice(int category, Parts candidate, Parts current, double budget, String priority) {
        if (current == null) return true;
        if ("cost".equals(priority)) return price(candidate) < price(current);
        // Preserve more budget for core components while honoring exact RAM/Hz requirements.
        if (category == 3 || category == 10) return price(candidate) < price(current);
        int candidateScore = score(candidate);
        int currentScore = score(current);
        // Điểm 0/null nghĩa là chưa có dữ liệu benchmark, KHÔNG có nghĩa linh kiện yếu nhất.
        // Khi một trong hai sản phẩm chưa có điểm, dùng phân khúc giá làm tiêu chí dự phòng
        // trong giới hạn ngân sách; sản phẩm có điểm thật vẫn được ưu tiên hơn sản phẩm chưa có điểm.
        if (candidateScore > 0 && currentScore > 0 && candidateScore != currentScore) {
            return candidateScore > currentScore;
        }
        if (candidateScore > 0 && currentScore <= 0) return true;
        if (candidateScore <= 0 && currentScore > 0) {
            return budget >= 22_000_000 && price(candidate) > price(current);
        }
        if (budget >= 22_000_000) return price(candidate) > price(current);
        return price(candidate) < price(current);
    }

    private void upgradeWithRemainingBudget(List<Parts> picked, Map<Integer, Parts> byCategory,
                                            int[] required, Map<Integer, List<Parts>> candidatesByCat,
                                            double budget, double used, String priority, int ramGb, int fps,
                                            Map<Integer, Integer> ramCapacityByPart,
                                            Map<Integer, Integer> refreshRateByPart) {
        // Cost mode still uses unspent budget when it can buy a meaningful performance upgrade.
        // It starts from the cheapest complete build, then upgrades core parts within the remaining budget.
        double remaining = budget - used;
        if (remaining < 1_000_000) return;

        // Ưu tiên nâng cấp các linh kiện cốt lõi (VGA -> CPU -> Mainboard -> SSD -> Màn hình) bằng ngân sách còn dư
        // nhưng luôn chừa tối thiểu đủ tiền cho các nhóm bắt buộc chưa có
        // Sau CPU/VGA/mainboard/SSD/màn hình, tiếp tục phân bổ ngân sách dư
        // vào RAM, PSU và case nếu có lựa chọn tốt hơn mà vẫn tương thích.
        // Nâng cấp case và PSU trước VGA: GPU cao cấp có thể dài hơn và cần công suất lớn hơn.
        // Nếu nâng VGA trước, bộ case/PSU tầm trung đang chọn sẽ loại GPU cao cấp dù ngân sách đủ.
        int[] upgradeOrder = "cpu".equals(priority)
                ? new int[]{1, 8, 7, 4, 2, 5, 10, 3, 9, 6}
                : new int[]{8, 7, 4, 1, 2, 5, 10, 3, 9, 6};

        for (int cat : upgradeOrder) {
            Parts current = byCategory.get(cat);
            if (current == null) continue;
            double minNeededForOtherMissing = 0;
            for (int req : required) {
                if (req == cat || byCategory.containsKey(req)) continue;
                double mp = minimumPrice(candidatesByCat.getOrDefault(req, catalog.findAvailable(req, "", 5000)),
                        req, ramGb, fps, ramCapacityByPart, refreshRateByPart);
                if (Double.isFinite(mp)) minNeededForOtherMissing += mp;
            }
            double usableRemaining = remaining - minNeededForOtherMissing;
            if (usableRemaining < 500_000) continue;
            double currentPrice = price(current);
            double maxAllowed = currentPrice + usableRemaining;
            List<Parts> candidates = candidatesByCat.getOrDefault(cat, catalog.findAvailable(cat, "", 5000));
            Parts upgraded = current;

            for (Parts p : candidates) {
                double pPrice = price(p);
                if (pPrice <= currentPrice || pPrice > maxAllowed) continue;
                if (!matchesRequestedSpecs(cat, p, ramGb, fps, ramCapacityByPart, refreshRateByPart)) continue;

                Map<Integer, Parts> trial = new HashMap<>(byCategory);
                trial.remove(cat);
                if (!fitsCompatibility(cat, p, trial)) continue;
                trial.put(cat, p);
                // Đảm bảo PSU đã chọn vẫn đủ công suất nếu nâng cấp CPU hoặc VGA
                if ((cat == 1 || cat == 4) && trial.containsKey(7)
                        && !fitsCompatibility(7, trial.get(7), trial)) {
                    continue;
                }

                int curScore = score(upgraded);
                int candScore = score(p);
                boolean better;
                if (candScore > 0 && curScore > 0) {
                    better = candScore > curScore || (candScore == curScore && pPrice > price(upgraded));
                } else if (candScore > 0) {
                    better = true; // Có điểm benchmark thật thì ưu tiên hơn sản phẩm chưa có điểm.
                } else {
                    // Thiếu điểm benchmark: không coi bằng 0 là hiệu năng bằng 0; dùng giá phân khúc
                    // làm tiêu chí dự phòng, vẫn bị giới hạn bởi ngân sách và tương thích.
                    better = pPrice > price(upgraded);
                }
                if (better) upgraded = p;
            }

            if (upgraded != current) {
                double delta = price(upgraded) - currentPrice;
                remaining -= delta;
                byCategory.put(cat, upgraded);
                for (int i = 0; i < picked.size(); i++) {
                    if (picked.get(i).getPartId() == current.getPartId()) {
                        picked.set(i, upgraded);
                        break;
                    }
                }
            }
        }
    }
    /**
     * Nâng cấp đồng bộ CPU + mainboard + RAM. Ba nhóm này phụ thuộc socket và chuẩn DDR,
     * vì vậy không thể luôn nâng từng món riêng lẻ mà vẫn giữ tương thích.
     */
    private void upgradeCompatiblePlatformCombo(List<Parts> picked, Map<Integer, Parts> byCategory,
            Map<Integer, List<Parts>> candidatesByCat, double budget, String priority,
            int ramGb, int fps, Map<Integer, Integer> ramCapacityByPart,
            Map<Integer, Integer> refreshRateByPart) {
        if ("cost".equals(priority)) return;
        Parts oldCpu = byCategory.get(1), oldBoard = byCategory.get(2), oldRam = byCategory.get(3);
        if (oldCpu == null || oldBoard == null || oldRam == null) return;

        double otherCost = totalPickedPrice(picked) - price(oldCpu) - price(oldBoard) - price(oldRam);
        double bestPrice = price(oldCpu) + price(oldBoard) + price(oldRam);
        int bestScore = platformScore(oldCpu, oldBoard, oldRam, priority);
        Parts bestCpu = oldCpu, bestBoard = oldBoard, bestRam = oldRam;

        List<Parts> cpus = candidatesByCat.getOrDefault(1, List.of());
        List<Parts> boards = candidatesByCat.getOrDefault(2, List.of());
        List<Parts> memories = candidatesByCat.getOrDefault(3, List.of());
        for (Parts cpu : cpus) {
            if (!matchesRequestedSpecs(1, cpu, ramGb, fps, ramCapacityByPart, refreshRateByPart)) continue;
            for (Parts board : boards) {
                if (!matchesRequestedSpecs(2, board, ramGb, fps, ramCapacityByPart, refreshRateByPart)) continue;
                for (Parts ram : memories) {
                    if (!matchesRequestedSpecs(3, ram, ramGb, fps, ramCapacityByPart, refreshRateByPart)) continue;
                    double platformPrice = price(cpu) + price(board) + price(ram);
                    if (otherCost + platformPrice > budget) continue;

                    Map<Integer, Parts> trial = new HashMap<>(byCategory);
                    trial.put(1, cpu);
                    trial.put(2, board);
                    trial.put(3, ram);
                    if (!fitsCompatibility(2, board, trial) || !fitsCompatibility(3, ram, trial)) continue;
                    if (trial.containsKey(9) && !fitsCompatibility(9, trial.get(9), trial)) continue;
                    if (trial.containsKey(8) && !fitsCompatibility(8, trial.get(8), trial)) continue;
                    if (trial.containsKey(7) && !fitsCompatibility(7, trial.get(7), trial)) continue;

                    int candidateScore = platformScore(cpu, board, ram, priority);
                    boolean candidateHasUnknown = score(cpu) <= 0 || score(board) <= 0 || score(ram) <= 0;
                    boolean bestHasUnknown = score(bestCpu) <= 0 || score(bestBoard) <= 0 || score(bestRam) <= 0;
                    boolean better;
                    if (!candidateHasUnknown && !bestHasUnknown) {
                        better = candidateScore > bestScore
                                || (candidateScore == bestScore && platformPrice > bestPrice);
                    } else {
                        // Thiếu benchmark ở một món: không coi điểm 0 là hiệu năng bằng 0.
                        // Chọn nền tảng có phân khúc cao hơn nhưng vẫn phải tương thích và trong ngân sách.
                        better = platformPrice > bestPrice;
                    }
                    if (better) {
                        bestCpu = cpu;
                        bestBoard = board;
                        bestRam = ram;
                        bestPrice = platformPrice;
                        bestScore = candidateScore;
                    }
                }
            }
        }
        if (bestCpu != oldCpu || bestBoard != oldBoard || bestRam != oldRam) {
            replacePickedCategory(picked, 1, bestCpu);
            replacePickedCategory(picked, 2, bestBoard);
            replacePickedCategory(picked, 3, bestRam);
            byCategory.put(1, bestCpu);
            byCategory.put(2, bestBoard);
            byCategory.put(3, bestRam);
        }
    }

    private int platformScore(Parts cpu, Parts board, Parts ram, String priority) {
        int cpuWeight = "cpu".equals(priority) ? 3 : 2;
        return score(cpu) * cpuWeight + score(board) + score(ram);
    }

    private void replacePickedCategory(List<Parts> picked, int categoryId, Parts replacement) {
        for (int i = 0; i < picked.size(); i++) {
            if (picked.get(i).getCategoryId() == categoryId) {
                picked.set(i, replacement);
                return;
            }
        }
        picked.add(replacement);
    }

    /**
     * UC 125: cấu hình có khả năng nâng cấp trong tương lai.
     * Dựng cấu hình cân bằng ở khoảng 85% ngân sách, rồi dùng phần dư để đổi sang Mainboard
     * nhiều khe RAM / M.2 hơn và PSU dư công suất (>= 130% mức hiện tại), vẫn kiểm tra tương thích.
     */
    public List<Parts> recommendUpgradable(double budget, String purpose, int ramGb, int fps, List<Integer> gameIds) {
        List<Parts> base;
        try {
            base = recommend(budget * 0.85, purpose, "balanced", "general", ramGb, fps,
                    gameIds, "1080p", "HIGH", 0, false, "ANY");
        } catch (IllegalArgumentException tooTight) {
            base = recommend(budget, purpose, "balanced", "general", ramGb, fps,
                    gameIds, "1080p", "HIGH", 0, false, "ANY");
        }
        List<Parts> result = new ArrayList<>(base);
        Map<Integer, Parts> selected = new HashMap<>();
        for (Parts p : result) selected.put(p.getCategoryId(), p);

        Parts board = selected.get(2);
        if (board != null) {
            int currentRank = boardHeadroomRank(board.getPartId());
            for (Parts cand : headroomCandidates(2)) {
                if (cand.getPartId() == board.getPartId()) continue;
                if (boardHeadroomRank(cand.getPartId()) <= currentRank) continue;
                if (totalPickedPrice(result) - price(board) + price(cand) > budget) continue;
                if (!fitsCompatibility(2, cand, selected)) continue;
                swap(result, selected, board, cand);
                break;
            }
        }
        Parts psu = selected.get(7);
        if (psu != null) {
            int needWatts = (int) Math.ceil(psuWatts(psu.getPartId()) * 1.3);
            for (Parts cand : headroomCandidates(7)) {          // công suất tăng dần
                if (cand.getPartId() == psu.getPartId() || psuWatts(cand.getPartId()) < needWatts) continue;
                if (totalPickedPrice(result) - price(psu) + price(cand) > budget) continue;
                if (!fitsCompatibility(7, cand, selected)) continue;
                swap(result, selected, psu, cand);
                break;
            }
        }
        return result;
    }

    /** Dòng tóm tắt dư địa nâng cấp: khe RAM, khe M.2, công suất PSU. */
    public String upgradeHeadroomSummary(List<Parts> parts) {
        int ramSlots = 0, m2 = 0, watts = 0;
        for (Parts p : parts) {
            if (p.getCategoryId() == 2) {
                int[] s = boardSlots(p.getPartId());
                ramSlots = s[0]; m2 = s[1];
            } else if (p.getCategoryId() == 7) {
                watts = psuWatts(p.getPartId());
            }
        }
        return "Mainboard " + ramSlots + " khe RAM · " + m2 + " khe M.2 · PSU " + watts + "W";
    }

    private void swap(List<Parts> result, Map<Integer, Parts> selected, Parts oldPart, Parts newPart) {
        result.removeIf(p -> p.getPartId() == oldPart.getPartId());
        result.add(newPart);
        selected.put(newPart.getCategoryId(), newPart);
    }

    private int boardHeadroomRank(int partId) {
        int[] s = boardSlots(partId);
        return s[0] * 10 + s[1];
    }

    private int[] boardSlots(int partId) {
        try { JsonObject s=findSpec("spec_mainboard",partId); if(s!=null)return new int[]{intVal(s,"ram_slots"),intVal(s,"m2_slots_count")}; }
        catch(Exception e){e.printStackTrace();}
        return new int[]{0,0};
    }

    private int psuWatts(int partId) {
        try { JsonObject s=findSpec("spec_psu",partId); return intVal(s,"wattage"); }
        catch(Exception e){e.printStackTrace();return 0;}
    }

    /** Mainboard: nhiều khe nhất trước. PSU: công suất tăng dần. Chỉ lấy hàng còn bán và còn kho. */
    private List<Parts> headroomCandidates(int categoryId) {
        List<Parts> out=new ArrayList<>();
        for(Parts p:catalog.findAvailable(categoryId,"",5000)){
            if(!catalog.hasCompatibilitySpecs(categoryId,p.getPartId()))continue;
            out.add(p);
        }
        if(categoryId==2)out.sort(java.util.Comparator.comparingInt((Parts p)->boardSlots(p.getPartId())[0]).reversed()
                .thenComparing(java.util.Comparator.comparingInt((Parts p)->boardSlots(p.getPartId())[1]).reversed()).thenComparingDouble(this::price));
        else out.sort(java.util.Comparator.comparingInt((Parts p)->psuWatts(p.getPartId())).thenComparingDouble(this::price));
        return out;
    }
    private JsonObject findSpec(String table,int partId){
        try{for(JsonElement e:JsonTableAccess.rows(table)){JsonObject o=e.getAsJsonObject();if(intVal(o,"part_id")==partId)return o;}}catch(Exception e){}
        return null;
    }
    private int intVal(JsonObject o,String key){try{return o==null||!o.has(key)||o.get(key).isJsonNull()?0:o.get(key).getAsInt();}catch(Exception e){return 0;}}
    private String strVal(JsonObject o,String key){return o==null||!o.has(key)||o.get(key).isJsonNull()?null:o.get(key).getAsString();}


    public List<String> compatibilityNotes(List<Parts> parts) {
        List<String> notes = new ArrayList<>();
        for (Parts p : parts) if (!catalog.hasCompatibilitySpecs(p.getCategoryId(), p.getPartId()))
            notes.add("Chưa có thông số tương thích của " + p.getPartName() + " trong dữ liệu kho; cần xác nhận thủ công.");
        notes.add("Chuẩn DDR4/DDR5 của RAM hệ thống phải khớp với Mainboard. Bộ nhớ GDDR trên card đồ họa là bộ nhớ riêng, không cần cùng chuẩn DDR với RAM.");
        return notes;
    }
    private boolean fitsCompatibility(int category, Parts candidate, Map<Integer, Parts> selected) {
        if (!fitsCompatibilityHardcoded(category,candidate,selected)) return false;
        Map<String,Integer> ids=new HashMap<>();
        for(Map.Entry<Integer,Parts> entry:selected.entrySet()){
            String key=compatibilityKey(entry.getKey());
            if(key!=null)ids.put(key,entry.getValue().getPartId());
        }
        String candidateKey=compatibilityKey(category);
        if(candidateKey!=null)ids.put(candidateKey,candidate.getPartId());
        return new CompatibilityService().checkBuildForAvailability(ids).getErrors().isEmpty();
    }

    private boolean fitsCompatibilityHardcoded(int category, Parts candidate, Map<Integer, Parts> selected) {
        if (category == 1 && selected.containsKey(3)) {
            Parts ram = selected.get(3);
            if (catalog.hasCompatibilitySpecs(1, candidate.getPartId()) && catalog.hasCompatibilitySpecs(3, ram.getPartId())
                    && !catalog.hasCompatibleMainboardFor(candidate.getPartId(), ram.getPartId())) return false;
        }
        if (category == 2) {
            if (selected.containsKey(1)) {
                Parts cpu = selected.get(1);
                if (catalog.hasCompatibilitySpecs(1, cpu.getPartId()) && catalog.hasCompatibilitySpecs(2, candidate.getPartId())
                        && !catalog.isCpuMainboardCompatible(cpu.getPartId(), candidate.getPartId())) return false;
            }
            if (selected.containsKey(3)) {
                Parts ram = selected.get(3);
                boolean haveRamAndBoardSpecs = catalog.hasCompatibilitySpecs(3, ram.getPartId())
                        && catalog.hasCompatibilitySpecs(2, candidate.getPartId());
                if (haveRamAndBoardSpecs) {
                    if (!catalog.isRamMainboardCompatible(ram.getPartId(), candidate.getPartId())) return false;
                } else {
                    String ramDdr = ddrType(ram.getPartName());
                    String boardDdr = ddrType(candidate.getPartName());
                    if (ramDdr != null && boardDdr != null && !ramDdr.equals(boardDdr)) return false;
                }
            }
            return true;
        }
        if (category == 3 && selected.containsKey(2)) {
            Parts board = selected.get(2);
            if (catalog.hasCompatibilitySpecs(3, candidate.getPartId()) && catalog.hasCompatibilitySpecs(2, board.getPartId())) {
                return catalog.isRamMainboardCompatible(candidate.getPartId(), board.getPartId());
            }
            String ramDdr = ddrType(candidate.getPartName());
            String boardDdr = ddrType(board.getPartName());
            return ramDdr == null || boardDdr == null || ramDdr.equals(boardDdr);
        }
        if (category == 7 && selected.containsKey(1) && selected.containsKey(4)
                && catalog.hasCompatibilitySpecs(7, candidate.getPartId())) {
            return catalog.isPsuEnough(candidate.getPartId(), selected.get(1).getPartId(), selected.get(4).getPartId());
        }
        if (category == 9 && selected.containsKey(1)) {
            if (!matchesCoolerSocketAndTdp(candidate.getPartId(), selected.get(1).getPartId())) return false;
        }
        if (category == 8) {
            if (!matchesCaseDimensions(candidate.getPartId(), selected)) return false;
        }
        if (category == 2 && selected.containsKey(8)) {
            if (!matchesCaseDimensions(selected.get(8).getPartId(), Map.of(2, candidate))) return false;
        }
        if (category == 4 && selected.containsKey(8)) {
            if (!matchesCaseDimensions(selected.get(8).getPartId(), Map.of(4, candidate))) return false;
        }
        if (category == 9 && selected.containsKey(8)) {
            if (!matchesCaseDimensions(selected.get(8).getPartId(), Map.of(9, candidate))) return false;
        }
        return true;
    }

    private boolean matchesCaseDimensions(int caseId, Map<Integer, Parts> selected) {
        JsonObject c=findSpec("spec_case",caseId);
        if(c==null)return true;
        String supportedMb=strVal(c,"supported_motherboards");
        int maxVgaMm=intVal(c,"max_vga_length_mm"),maxCoolerMm=intVal(c,"max_cpu_cooler_height_mm");
        Parts mainPart=selected.get(2);
        if(mainPart!=null&&supportedMb!=null&&!supportedMb.isBlank()){
            String ff=strVal(findSpec("spec_mainboard",mainPart.getPartId()),"form_factor");
            if(ff!=null&&!ff.isBlank()){
                boolean matched=false;
                for(String token:supportedMb.toUpperCase(java.util.Locale.ROOT).split("[,;/\\\\s]+"))if(!token.isBlank()&&token.equals(ff.trim().toUpperCase(java.util.Locale.ROOT)))matched=true;
                if(!matched)return false;
            }
        }
        Parts vga=selected.get(4);if(vga!=null&&maxVgaMm>0){int length=intVal(findSpec("spec_vga",vga.getPartId()),"length_mm");if(length>0&&length>maxVgaMm)return false;}
        Parts cooler=selected.get(9);if(cooler!=null&&maxCoolerMm>0){int height=intVal(findSpec("spec_cooler",cooler.getPartId()),"height_mm");if(height>0&&height>maxCoolerMm)return false;}
        return true;
    }


    private boolean matchesCoolerSocketAndTdp(int coolerId, int cpuId) {
        JsonObject cooler=findSpec("spec_cooler",coolerId),cpu=findSpec("spec_cpu",cpuId);
        if(cooler==null||cpu==null)return true;
        String supported=strVal(cooler,"supported_sockets");
        int socketId=intVal(cpu,"socket_id"),cpuTdp=intVal(cpu,"tdp_watts"),maxTdp=intVal(cooler,"max_tdp_cooling_watts");
        String socketName=null;
        try{for(JsonElement e:JsonTableAccess.rows("socket_types")){JsonObject s=e.getAsJsonObject();if(intVal(s,"socket_id")==socketId){socketName=strVal(s,"socket_name");break;}}}catch(Exception ignored){}
        if(supported!=null&&!supported.isBlank()&&socketName!=null&&!socketName.isBlank()
                &&!supported.toLowerCase(java.util.Locale.ROOT).contains(socketName.trim().toLowerCase(java.util.Locale.ROOT)))return false;
        return maxTdp<=0||cpuTdp<=maxTdp;
    }

    private String ddrType(String name) {
        if (name == null) return null;
        String normalized = name.toUpperCase(java.util.Locale.ROOT).replaceAll("\\s+", "");
        if (normalized.contains("DDR5")) return "DDR5";
        if (normalized.contains("DDR4")) return "DDR4";
        return null;
    }
    private int score(Parts p) { return p.getGamingPerformanceScore()==null ? 0 : p.getGamingPerformanceScore(); }
    private boolean matchesDesignStyle(String partName, String style) {
        if (partName == null || style == null || "ANY".equals(style)) return false;
        String name = partName.toLowerCase(java.util.Locale.ROOT);
        return switch (style) {
            case "MINIMAL" -> name.contains("minimal") || name.contains("compact") || name.contains("mini");
            case "BLACK" -> name.contains("black") || name.contains("đen");
            case "WHITE" -> name.contains("white") || name.contains("trắng");
            case "RGB" -> name.contains("rgb") || name.contains("argb");
            default -> false;
        };
    }
    private boolean matchesRequestedSpecs(int category, Parts part, int ramGb, int fps,
                                          Map<Integer, Integer> ramCapacityByPart,
                                          Map<Integer, Integer> refreshRateByPart) {
        if (category == 3) return ramCapacityByPart.getOrDefault(part.getPartId(), -1) == ramGb;
        if (category == 10) return refreshRateByPart.getOrDefault(part.getPartId(), -1) >= fps;
        return true;
    }

    private double minimumPrice(List<Parts> parts, int category, int ramGb, int fps,
                                Map<Integer, Integer> ramCapacityByPart,
                                Map<Integer, Integer> refreshRateByPart) {
        double minimum = Double.POSITIVE_INFINITY;
        for (Parts p : parts) {
            if (!matchesRequestedSpecs(category, p, ramGb, fps, ramCapacityByPart, refreshRateByPart)) continue;
            minimum = Math.min(minimum, price(p));
        }
        return minimum;
    }
}
