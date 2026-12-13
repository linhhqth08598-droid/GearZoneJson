package minhtbth08199.service;

import fourSome.model.Parts;
import fourSome.model.PcBuildDetails;
import fourSome.model.PcBuilds;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import fourSome.util.JsonTableAccess;
import java.security.SecureRandom;
import java.util.List;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import minhtbth08199.dao.BuildPartsDAO;
import minhtbth08199.dao.PcBuildDetailsDAO;
import minhtbth08199.dao.PcBuildsDAO;
import minhtbth08199.model.BuildPartItem;
import khanhnb08894.service.CompatibilityService;
import fourSome.model.CompatibilityResult;

public class BuildPCService {
    private final PcBuildsDAO builds = new PcBuildsDAO();
    private final PcBuildDetailsDAO details = new PcBuildDetailsDAO();
    private final BuildPartsDAO parts = new BuildPartsDAO();
    private final CompatibilityService compatibility = new CompatibilityService();

    public PcBuilds create(Integer userId, String name) {
        return create(userId, name, null);
    }

    public PcBuilds create(Integer userId, String name, Double estimatedBudget) {
        if (estimatedBudget != null && (!Double.isFinite(estimatedBudget) || estimatedBudget < 0 || estimatedBudget > 500_000_000))
            throw new IllegalArgumentException("Ngân sách cấu hình không hợp lệ");
        String safeName = name == null || name.trim().isEmpty() ? "Cấu hình mới" : name.trim();
        try { int id = builds.create(userId, safeName, token(), estimatedBudget); builds.updateTotal(id); return builds.findById(id); }
        catch (Exception e) { throw new IllegalStateException("Không thể tạo cấu hình", e); }
    }
    //=============================================================================================================================================
    /** Giá luôn đọc lại từ DB, không nhận giá từ trình duyệt. */
    public PcBuilds setPart(int buildId, int partId, int quantity) {
        if (quantity < 1 || quantity > 32) throw new IllegalArgumentException("Số lượng linh kiện không hợp lệ");
        if (builds.findById(buildId) == null) throw new IllegalArgumentException("Cấu hình không tồn tại");
        Parts part = parts.findAvailableById(partId);
        if (part == null) throw new IllegalArgumentException("Linh kiện không tồn tại, đã ngừng bán hoặc hết hàng");
        // sale_price = 0/null means no active sale; keep the same price rule as PC recommendation.
        double price = part.getSalePrice() != null && part.getSalePrice() > 0
                ? part.getSalePrice() : (part.getBasePrice() == null ? 0d : part.getBasePrice());
        try { if (part.getCategoryId() != 5 && part.getCategoryId() != 6) details.removeOtherPartsInCategory(buildId, part.getCategoryId(), partId); details.upsert(buildId, partId, quantity, price); builds.updateTotal(buildId); refreshCompatibility(buildId); return builds.findById(buildId); }
        catch (Exception e) { throw new IllegalStateException("Không thể cập nhật cấu hình", e); }
    }
    public PcBuilds removePart(int buildId, int partId) {
        try { details.remove(buildId, partId); builds.updateTotal(buildId); refreshCompatibility(buildId); return builds.findById(buildId); }
        catch (Exception e) { throw new IllegalStateException("Không thể xóa linh kiện", e); }
    }

    public PcBuilds replacePart(int buildId, int oldPartId, int newPartId, int quantity) {
        if (quantity < 1 || quantity > 32) {
            throw new IllegalArgumentException("Số lượng linh kiện không hợp lệ");
        }
        if (builds.findById(buildId) == null) {
            throw new IllegalArgumentException("Cấu hình không tồn tại");
        }
        Parts replacement = parts.findAvailableById(newPartId);
        if (replacement == null) {
            throw new IllegalArgumentException("Linh kiện thay thế không tồn tại, đã ngừng bán hoặc hết hàng");
        }
        List<BuildPartItem> currentItems = parts.findSelectedByBuildId(buildId);
        if (oldPartId > 0) {
            BuildPartItem oldItem = currentItems.stream().filter(x -> x.getPartId() == oldPartId).findFirst().orElse(null);
            if (oldItem == null || oldItem.getCategoryId() != replacement.getCategoryId())
                throw new IllegalArgumentException("Chỉ được thay bằng linh kiện cùng danh mục với linh kiện hiện tại.");
        }
        Map<String,Integer> trial = compatibilityIds(currentItems);
        String slot = compatibilityKey(replacement.getCategoryId());
        if (replacement.getCategoryId() == 5 || replacement.getCategoryId() == 6) {
            String prefix = replacement.getCategoryId() == 5 ? "ssd" : "hdd";
            for (Map.Entry<String,Integer> entry : trial.entrySet()) {
                if (entry.getValue() != null && entry.getValue() == oldPartId
                        && (entry.getKey().equals(prefix) || entry.getKey().matches(prefix + "\\\\d+"))) { slot = entry.getKey(); break; }
            }
            if (slot == null) slot = prefix;
        }
        if (oldPartId > 0) {
            final int oldId = oldPartId;
            trial.entrySet().removeIf(e -> e.getValue() != null && e.getValue() == oldId);
        }
        if (slot != null) trial.put(slot, newPartId);
        if (replacement.getCategoryId() == 3) trial.put("ramQty", quantity);
        if (replacement.getCategoryId() == 5 || replacement.getCategoryId() == 6) trial.put(slot + "Qty", quantity);
        List<String> replacementErrors = compatibility.checkBuildForAvailability(trial).getErrors();
        if (!replacementErrors.isEmpty())
            throw new IllegalArgumentException("Linh kiện thay thế không tương thích với cấu hình hiện tại: " + String.join(" ", replacementErrors));
        double price = replacement.getSalePrice() != null && replacement.getSalePrice() > 0
                ? replacement.getSalePrice() : (replacement.getBasePrice() == null ? 0d : replacement.getBasePrice());
        try {
            if (oldPartId > 0) details.remove(buildId, oldPartId);
            if (replacement.getCategoryId() != 5 && replacement.getCategoryId() != 6) details.removeOtherPartsInCategory(buildId, replacement.getCategoryId(), newPartId);
            details.upsert(buildId, newPartId, quantity, price);
            builds.updateTotal(buildId);
            refreshCompatibility(buildId);
            return builds.findById(buildId);
        } catch (Exception e) { throw new IllegalStateException("Không thể thay thế linh kiện trong cấu hình", e); }
    }
    //=============================================================================================================================================
    public PcBuilds get(int buildId) { return builds.findById(buildId); }
    public PcBuilds getShared(String token) { return token == null ? null : builds.findByShareToken(token); }
    public boolean isAvailablePart(int partId) { return parts.findAvailableById(partId) != null; }
    public List<PcBuildDetails> getDetails(int buildId) { return details.findByBuildId(buildId); }
    public List<minhtbth08199.model.BuildPartItem> getSelectedParts(int buildId) { return parts.findSelectedByBuildId(buildId); }
    public boolean delete(int buildId, Integer userId) { return builds.softDelete(buildId, userId); }
    public boolean saveCompleted(int buildId, Integer userId, String buildName) {
        try {
            builds.updateTotal(buildId);
            boolean ok = builds.markSaved(buildId, userId, buildName);
            if (!ok) return false;
            refreshCompatibility(buildId);
            return true;
        } catch (Exception e) { throw new IllegalStateException("Không thể lưu cấu hình hoàn thiện", e); }
    }
    // ===================== UC 93, 129, 130, 165, 166, 167, 169: gợi ý linh kiện thay thế =====================
    public static final String SUGGEST_CHEAPER = "CHEAPER", SUGGEST_STRONGER = "STRONGER", SUGGEST_FIX = "FIX";
    /** Sai số điểm hiệu năng được coi là "tương đương" (UC 165). */
    private static final int EQUIVALENT_SCORE_TOLERANCE = 5;

    public static class Suggestion {
        public int partId, score, scoreDelta, errorsAfter;
        public String name;
        public double price, saving;   // saving > 0: rẻ hơn linh kiện hiện tại (UC 167); < 0: tốn thêm
    }

    public static class SuggestionResult {
        public int currentPartId, currentScore, quantity, errorsBefore;
        public String message;
        public String currentName;
        public double currentPrice, remainingBudget = -1;   // -1: cấu hình chưa đặt ngân sách
        public List<Suggestion> items = new java.util.ArrayList<>();
    }

    /**
     * @param mode CHEAPER: rẻ hơn, hiệu năng tương đương (UC 129, 165, 167);
     *             STRONGER: hiệu năng tốt hơn, trong ngân sách còn dư (UC 130, 166, 169);
     *             FIX: linh kiện làm giảm lỗi tương thích của cấu hình (UC 93).
     */
    public SuggestionResult suggest(int buildId, int categoryId, String mode, Integer currentPartId) {
        PcBuilds build = builds.findById(buildId);
        if (build == null) throw new IllegalArgumentException("Cấu hình không tồn tại");
        String m = mode == null ? SUGGEST_CHEAPER : mode.trim().toUpperCase(java.util.Locale.ROOT);
        if (!SUGGEST_CHEAPER.equals(m) && !SUGGEST_STRONGER.equals(m) && !SUGGEST_FIX.equals(m))
            throw new IllegalArgumentException("Chế độ gợi ý không hợp lệ");

        List<BuildPartItem> selected = parts.findSelectedByBuildId(buildId);
        BuildPartItem cur = null;
        for (BuildPartItem i : selected) {
            if (i.getCategoryId() == categoryId && (currentPartId == null || currentPartId <= 0 || i.getPartId() == currentPartId)) {
                cur = i; break;
            }
        }
        if (cur == null) throw new IllegalArgumentException("Bạn chưa chọn linh kiện ở nhóm này");

        SuggestionResult res = new SuggestionResult();
        res.currentPartId = cur.getPartId();
        res.currentName = cur.getPartName();
        res.currentPrice = cur.getUnitPrice();
        res.quantity = cur.getQuantity();
        res.currentScore = scoreOf(cur.getPartId());
        double total = build.getTotalPrice() == null ? 0 : build.getTotalPrice();
        Double budget = build.getEstimatedBudget();
        if (budget != null && budget > 0) res.remainingBudget = Math.max(0, budget - total);

        Map<String, Integer> ids = compatibilityIds(selected);
        String key = compatibilityKey(categoryId);
        if (categoryId == 5 || categoryId == 6) {
            String prefix = categoryId == 5 ? "ssd" : "hdd";
            for (Map.Entry<String, Integer> entry : ids.entrySet()) {
                if (entry.getKey().startsWith(prefix) && !entry.getKey().endsWith("Qty")
                        && entry.getValue() != null && java.util.Objects.equals(entry.getValue(), cur.getPartId())) {
                    key = entry.getKey();
                    break;
                }
            }
        }
        java.util.Set<String> errorsBeforeSet = new java.util.HashSet<>(compatibility.checkBuild(ids).getErrors());
        res.errorsBefore = errorsBeforeSet.size();
        if (categoryId == 5 || categoryId == 6) {
            String prefix = categoryId == 5 ? "ssd" : "hdd";
            for (Map.Entry<String, Integer> entry : ids.entrySet()) {
                if (entry.getValue() != null && java.util.Objects.equals(entry.getValue(), cur.getPartId())
                        && (entry.getKey().equals(prefix) || entry.getKey().matches(prefix + "\\d+"))) {
                    key = entry.getKey();
                    break;
                }
            }
        }

        Double maxPrice = null;
        Integer minPerf = null;
        String recMode = "BALANCED";
        if (SUGGEST_CHEAPER.equals(m)) {
            recMode = "LOWER_COST";
            maxPrice = Math.max(1, res.currentPrice - 1);
            minPerf = res.currentScore > 0 ? (int)Math.ceil(res.currentScore * 0.85d) : 0;
        } else if (SUGGEST_STRONGER.equals(m)) {
            recMode = "HIGHER_PERF";
            minPerf = res.currentScore + 1;
            if (res.remainingBudget >= 0) maxPrice = res.currentPrice + res.remainingBudget / Math.max(1, res.quantity);
        }

        List<Parts> candidates = new RecommendPCService().findReplacementCandidates(
                categoryId, cur.getPartId(), recMode, maxPrice, minPerf, 20);
        for (Parts p : candidates) {
            double price = p.getSalePrice() != null && p.getSalePrice() > 0 ? p.getSalePrice() : (p.getBasePrice() == null ? 0d : p.getBasePrice());
            int score = p.getGamingPerformanceScore() == null ? 0 : p.getGamingPerformanceScore();
            if (SUGGEST_CHEAPER.equals(m) && (price >= res.currentPrice || (res.currentScore > 0 && score < Math.ceil(res.currentScore * 0.85d)))) continue;
            if (SUGGEST_STRONGER.equals(m) && score <= res.currentScore) continue;

            int errAfter = res.errorsBefore;
            if (key != null) {
                Map<String, Integer> test = new HashMap<>(ids);
                test.put(key, p.getPartId());
                java.util.List<String> errorsAfter = compatibility.checkBuildForAvailability(test).getErrors();
                errAfter = errorsAfter.size();
                boolean introducesNewError = errorsAfter.stream().anyMatch(error -> !errorsBeforeSet.contains(error));
                if (!errorsAfter.isEmpty()) continue;
            }
            if (SUGGEST_FIX.equals(m) ? errAfter >= res.errorsBefore : errAfter > res.errorsBefore) continue;

            Suggestion s = new Suggestion();
            s.partId = p.getPartId();
            s.name = p.getPartName();
            s.price = price;
            s.score = score;
            s.scoreDelta = score - res.currentScore;
            s.saving = (res.currentPrice - price) * res.quantity;
            s.errorsAfter = errAfter;
            res.items.add(s);
            if (res.items.size() >= 6) break;
        }
        return res;
    }

    private int scoreOf(int partId) {
        try { for (JsonElement e : JsonTableAccess.rows("parts")) { JsonObject p=e.getAsJsonObject(); if(p.has("part_id")&&p.get("part_id").getAsInt()==partId&&p.has("gaming_performance_score")&&!p.get("gaming_performance_score").isJsonNull()) return p.get("gaming_performance_score").getAsInt(); } }
        catch(Exception e){e.printStackTrace();}
        return 0;
    }

    private static String compatibilityKey(int categoryId) {
        return switch (categoryId) {
            case 1 -> "cpu"; case 2 -> "main"; case 3 -> "ram"; case 4 -> "vga";
            case 5 -> "ssd"; case 6 -> "hdd"; case 7 -> "psu"; case 8 -> "case";
            case 9 -> "cooler"; case 10 -> "monitor"; default -> null;
        };
    }

    private Map<String, Integer> compatibilityIds(List<BuildPartItem> selected) {
        Map<String, Integer> ids = new HashMap<>();
        int ssdIndex = 0, hddIndex = 0;
        for (BuildPartItem item : selected) {
            int category = item.getCategoryId();
            if (category == 5) { String key = ssdIndex == 0 ? "ssd" : "ssd" + ssdIndex; ssdIndex++; ids.put(key, item.getPartId()); ids.put(key + "Qty", item.getQuantity()); continue; }
            if (category == 6) { String key = hddIndex == 0 ? "hdd" : "hdd" + hddIndex; hddIndex++; ids.put(key, item.getPartId()); ids.put(key + "Qty", item.getQuantity()); continue; }
            String key = compatibilityKey(category);
            if (key != null) ids.put(key, item.getPartId());
        }
        return ids;
    }

    // ===================== UC 100 + UC 170: tổng chi phí cấu hình =====================
    /** Kết quả tính chi phí: linh kiện -> khuyến mãi/combo -> phí lắp ráp -> tổng cộng. Giá luôn đọc từ DB. */
    public static class CostSummary {
        public double subtotal, promoDiscount, comboDiscount, afterDiscount, assemblyFee, totalWithAssembly;
        public String comboName, assemblyType;
        public boolean fullBuild;
        public java.util.List<String[]> lines = new java.util.ArrayList<>();
    }

    /**
     * @param assemblyType null / "NONE" = không lắp; AssemblyService.AT_STORE hoặc AssemblyService.DELIVER.
     */
    public CostSummary cost(int buildId, String assemblyType) {
        PcBuilds build = builds.findById(buildId);
        if (build == null) throw new IllegalArgumentException("Cấu hình không tồn tại");

        double fee = 0;
        String type = assemblyType == null || assemblyType.isBlank() ? "NONE" : assemblyType.trim();
        if (!"NONE".equals(type)) {
            if (dungntth08581.service.AssemblyService.isServiceType(type) || dungntth08581.service.AssemblyService.feeOf(type) < 0)
                throw new IllegalArgumentException("Hình thức lắp ráp không hợp lệ");
            fee = dungntth08581.service.AssemblyService.feeOf(type);
        }

        List<BuildPartItem> selected = parts.findSelectedByBuildId(buildId);
        Map<Integer, Integer> brandOf = loadBrands(selected);
        java.util.List<dungntth08581.service.PromotionService.Item> items = new java.util.ArrayList<>();
        java.util.Set<String> slots = new java.util.HashSet<>();
        for (BuildPartItem p : selected) {
            dungntth08581.service.PromotionService.Item it = new dungntth08581.service.PromotionService.Item();
            it.partId = p.getPartId();
            it.qty = p.getQuantity();
            it.categoryId = p.getCategoryId();
            it.brandId = brandOf.get(p.getPartId());
            it.unitPrice = java.math.BigDecimal.valueOf(p.getUnitPrice());
            it.slot = switch (p.getCategoryId()) {
                case 1 -> "cpu"; case 2 -> "main"; case 3 -> "ram"; case 4 -> "vga"; case 7 -> "psu"; default -> null;
            };
            if (it.slot != null) slots.add(it.slot);
            items.add(it);
        }

        Integer owner = build.getUserId();
        dungntth08581.service.PromotionService.Result r =
                new dungntth08581.service.PromotionService().previewItems(items, null, 0, owner == null ? 0 : owner);

        CostSummary s = new CostSummary();
        s.subtotal = r.subtotal.doubleValue();
        s.promoDiscount = r.promoDiscount.doubleValue();
        s.comboDiscount = r.comboDiscount.doubleValue();
        s.comboName = r.comboName;
        s.fullBuild = slots.containsAll(java.util.Arrays.asList("cpu", "main", "ram", "psu"));
        s.afterDiscount = Math.max(0, s.subtotal - s.promoDiscount - s.comboDiscount);
        s.assemblyType = type;
        s.assemblyFee = fee;
        s.totalWithAssembly = s.afterDiscount + fee;
        s.lines = r.lines;
        return s;
    }

    private Map<Integer, Integer> loadBrands(List<BuildPartItem> selected) {
        Map<Integer, Integer> map = new HashMap<>();
        if (selected.isEmpty()) return map;
        try {
            java.util.Set<Integer> wanted = new java.util.HashSet<>();
            for (BuildPartItem item : selected) wanted.add(item.getPartId());
            for (JsonElement e : JsonTableAccess.rows("parts")) {
                JsonObject p=e.getAsJsonObject();
                if(p.has("part_id")&&!p.get("part_id").isJsonNull()&&wanted.contains(p.get("part_id").getAsInt())
                        &&p.has("brand_id")&&!p.get("brand_id").isJsonNull()) map.put(p.get("part_id").getAsInt(),p.get("brand_id").getAsInt());
            }
        } catch(Exception e){e.printStackTrace();}
        return map;
    }

    private void refreshCompatibility(int buildId) {
        Map<String, Integer> ids = compatibilityIds(parts.findSelectedByBuildId(buildId));
        CompatibilityResult result = compatibility.checkBuild(ids);
        builds.updateCompatibility(buildId, result.isCompatible());
    }
    private String token() { byte[] bytes = new byte[24]; new SecureRandom().nextBytes(bytes); return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes); }

}
