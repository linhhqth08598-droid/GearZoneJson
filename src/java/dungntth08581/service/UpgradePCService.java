package dungntth08581.service;

import fourSome.util.JsonUnitOfWork;
import fourSome.util.JsonTableAccess;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonElement;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import fourSome.util.JsonTableAccess;
import fourSome.model.Parts;
import fourSome.model.PcBuilds;
import fourSome.model.UpgradeRecommendations;
import fourSome.model.UserCurrentPcs;
import dungntth08581.dao.UpgradeRecommendationsDAO;
import dungntth08581.dao.UserCurrentPcsDAO;
import khanhnb08894.service.CompatibilityService;
import fourSome.model.CompatibilityResult;
import minhtbth08199.dao.BuildPartsDAO;

import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Module F (UC 171-196, tru 179): Khai bao PC hien tai, kiem tra tuong thich/nguon/luu tru,
 * phan tich nghen co chai, de xuat 3 goi (SAVING, BALANCED, HIGH_PERFORMANCE),
 * tao cau hinh sau nang cap (after_build_id) va day vao gio hang.
 */
public class UpgradePCService {
    private static int jInt(JsonObject o,String k){try{return o==null||!o.has(k)||o.get(k).isJsonNull()?0:o.get(k).getAsInt();}catch(Exception e){return 0;}}
    private static double jDouble(JsonObject o,String k){try{return o==null||!o.has(k)||o.get(k).isJsonNull()?0:o.get(k).getAsDouble();}catch(Exception e){return 0;}}
    private static String jStr(JsonObject o,String k){return o==null||!o.has(k)||o.get(k).isJsonNull()?null:o.get(k).getAsString();}
    private static boolean jBool(JsonObject o,String k){try{return o!=null&&o.has(k)&&!o.get(k).isJsonNull()&&o.get(k).getAsBoolean();}catch(Exception e){return false;}}

    private static int n(JsonObject o,String k){try{return o==null||!o.has(k)||o.get(k).isJsonNull()?0:o.get(k).getAsInt();}catch(Exception e){return 0;}}
    private static String s(JsonObject o,String k){return o==null||!o.has(k)||o.get(k).isJsonNull()?null:o.get(k).getAsString();}


    public static class UpgradePlanOption {
        private String planType;
        private String planLabel;
        private String bottleneckComponent;
        private String bottleneckAnalysis;
        private Parts replacePart;
        private Parts suggestedPart;
        private double estimatedCost;
        private double estimatedGainPercent;
        private int currentScore;
        private int projectedScore;
        private int additionalRamQuantity;
        private boolean selected;
        private Integer afterBuildId;
        private List<String> purchaseList = new ArrayList<>();
        private List<Parts> purchaseParts = new ArrayList<>();
        private List<Parts> additionalSuggestedParts = new ArrayList<>();
        private List<String> reusableComponents = new ArrayList<>();

        public List<String> getReusableComponents() { return reusableComponents; }
        public void setReusableComponents(List<String> values) { reusableComponents = values == null ? new ArrayList<>() : values; }
        public List<Parts> getAdditionalSuggestedParts() { return additionalSuggestedParts; }
        public void setAdditionalSuggestedParts(List<Parts> parts) { additionalSuggestedParts = parts == null ? new ArrayList<>() : parts; }
        public List<Parts> getPurchaseParts() { return purchaseParts; }
        public void setPurchaseParts(List<Parts> purchaseParts) { this.purchaseParts = purchaseParts; }
        public List<String> getPurchaseList() { return purchaseList; }
        public void setPurchaseList(List<String> purchaseList) { this.purchaseList = purchaseList; }
        public String getPlanType() { return planType; }
        public void setPlanType(String planType) { this.planType = planType; }
        public String getPlanLabel() { return planLabel; }
        public void setPlanLabel(String planLabel) { this.planLabel = planLabel; }
        public String getBottleneckComponent() { return bottleneckComponent; }
        public void setBottleneckComponent(String bottleneckComponent) { this.bottleneckComponent = bottleneckComponent; }
        public String getBottleneckAnalysis() { return bottleneckAnalysis; }
        public void setBottleneckAnalysis(String bottleneckAnalysis) { this.bottleneckAnalysis = bottleneckAnalysis; }
        public Parts getReplacePart() { return replacePart; }
        public void setReplacePart(Parts replacePart) { this.replacePart = replacePart; }
        public Parts getSuggestedPart() { return suggestedPart; }
        public void setSuggestedPart(Parts suggestedPart) { this.suggestedPart = suggestedPart; }
        public double getEstimatedCost() { return estimatedCost; }
        public void setEstimatedCost(double estimatedCost) { this.estimatedCost = estimatedCost; }
        public double getEstimatedGainPercent() { return estimatedGainPercent; }
        public void setEstimatedGainPercent(double estimatedGainPercent) { this.estimatedGainPercent = estimatedGainPercent; }
        public int getCurrentScore() { return currentScore; }
        public void setCurrentScore(int currentScore) { this.currentScore = currentScore; }
        public int getProjectedScore() { return projectedScore; }
        public void setProjectedScore(int projectedScore) { this.projectedScore = projectedScore; }
        public int getAdditionalRamQuantity() { return additionalRamQuantity; }
        public void setAdditionalRamQuantity(int value) { additionalRamQuantity = Math.max(0, value); }
        public boolean isSelected() { return selected; }
        public void setSelected(boolean selected) { this.selected = selected; }
        public Integer getAfterBuildId() { return afterBuildId; }
        public void setAfterBuildId(Integer afterBuildId) { this.afterBuildId = afterBuildId; }
    }

    public static class UpgradeAnalysis {
        private UserCurrentPcs currentPc;
        private Map<Integer, Parts> currentPartsByCat = new LinkedHashMap<>();
        private List<String> reusableComponents = new ArrayList<>();
        private List<String> compatibilityNotes = new ArrayList<>();
        private List<String> capacityUpgradeNotes = new ArrayList<>();
        private String bottleneckCategory;
        private String bottleneckSummary;
        private int currentTotalScore;
        private double currentPcValue;
        private List<UpgradePlanOption> plans = new ArrayList<>();

        public UserCurrentPcs getCurrentPc() { return currentPc; }
        public void setCurrentPc(UserCurrentPcs currentPc) { this.currentPc = currentPc; }
        public Map<Integer, Parts> getCurrentPartsByCat() { return currentPartsByCat; }
        public void setCurrentPartsByCat(Map<Integer, Parts> currentPartsByCat) { this.currentPartsByCat = currentPartsByCat; }
        public List<String> getReusableComponents() { return reusableComponents; }
        public void setReusableComponents(List<String> reusableComponents) { this.reusableComponents = reusableComponents; }
        public List<String> getCompatibilityNotes() { return compatibilityNotes; }
        public void setCompatibilityNotes(List<String> compatibilityNotes) { this.compatibilityNotes = compatibilityNotes; }
        public List<String> getCapacityUpgradeNotes() { return capacityUpgradeNotes; }
        public void setCapacityUpgradeNotes(List<String> capacityUpgradeNotes) { this.capacityUpgradeNotes = capacityUpgradeNotes; }
        public String getBottleneckCategory() { return bottleneckCategory; }
        public void setBottleneckCategory(String bottleneckCategory) { this.bottleneckCategory = bottleneckCategory; }
        public String getBottleneckSummary() { return bottleneckSummary; }
        public void setBottleneckSummary(String bottleneckSummary) { this.bottleneckSummary = bottleneckSummary; }
        public int getCurrentTotalScore() { return currentTotalScore; }
        public void setCurrentTotalScore(int currentTotalScore) { this.currentTotalScore = currentTotalScore; }
        public double getCurrentPcValue() { return currentPcValue; }
        public void setCurrentPcValue(double currentPcValue) { this.currentPcValue = currentPcValue; }
        public List<UpgradePlanOption> getPlans() { return plans; }
        public void setPlans(List<UpgradePlanOption> plans) { this.plans = plans; }
    }

    private final UserCurrentPcsDAO currentPcDAO = new UserCurrentPcsDAO();
    private final UpgradeRecommendationsDAO recDAO = new UpgradeRecommendationsDAO();
    private final BuildPartsDAO buildPartsDAO = new BuildPartsDAO();
    private final CompatibilityService compatibilityService = new CompatibilityService();
    private final CartService cartService = new CartService();

    public List<Parts> getPartsByCategory(int categoryId) {
        List<Parts> result = buildPartsDAO.findAvailable(categoryId, "", 5000);
        for (Parts part : result) {
            if (part != null && (part.getGamingPerformanceScore() == null || part.getGamingPerformanceScore() <= 0)
                    && part.getPartName() != null && part.getPartName().toUpperCase(java.util.Locale.ROOT).contains("RTX 5090")) {
                part.setGamingPerformanceScore(100);
            }
        }
        return result;
    }

    public List<fourSome.model.PcBuildHistoryItem> getUserBuildHistory(int userId) {
        return new linhhqth08598.dao.UserWishlistsDAO().getPcBuildHistory(userId);
    }

    public int applyBuildFromHistory(int userId, int buildId, double upgradeBudget) {
        if (buildId <= 0) {
            throw new IllegalArgumentException("Cấu hình lịch sử không hợp lệ.");
        }
        try {
            JsonObject build=JsonTableAccess.find(JsonTableAccess.rows("pc_builds"),"build_id",buildId);
            if(build==null||n(build,"user_id")!=userId||!("DRAFT".equals(s(build,"status"))||"SAVED".equals(s(build,"status"))))
                throw new IllegalArgumentException("Không tìm thấy cấu hình #"+buildId+" trong lịch sử của bạn.");
            UserCurrentPcs pc=new UserCurrentPcs();pc.setUserId(userId);pc.setCurrentRamQuantity(1);pc.setUpgradeBudget(upgradeBudget>=0?upgradeBudget:0.0);
            Map<Integer,JsonObject> partRows=new HashMap<>(),categoryRows=new HashMap<>();
            for(JsonElement e:JsonTableAccess.rows("parts"))partRows.put(n(e.getAsJsonObject(),"part_id"),e.getAsJsonObject());
            for(JsonElement e:JsonTableAccess.rows("categories"))categoryRows.put(n(e.getAsJsonObject(),"category_id"),e.getAsJsonObject());
            List<JsonObject> details=new ArrayList<>();for(JsonElement e:JsonTableAccess.rows("pc_build_details")){JsonObject row=e.getAsJsonObject();if(n(row,"build_id")==buildId&&"ACTIVE".equalsIgnoreCase(s(row,"status")))details.add(row);}
            details.sort(Comparator.comparingInt(x->n(x,"build_detail_id")));
            for(JsonObject row:details){int partId=n(row,"part_id"),qty=Math.max(1,n(row,"quantity"));JsonObject p=partRows.get(partId);if(p==null)continue;JsonObject cat=categoryRows.get(n(p,"category_id"));
                String slot=detectUpgradeSlot(n(p,"category_id"),s(cat,"category_code"),s(cat,"category_name"));if(slot==null)continue;
                switch(slot){case "cpu":if(pc.getCurrentCpuId()==null)pc.setCurrentCpuId(partId);break;case "main":if(pc.getCurrentMainboardId()==null)pc.setCurrentMainboardId(partId);break;
                    case "ram":if(pc.getCurrentRamId()==null){pc.setCurrentRamId(partId);pc.setCurrentRamQuantity(Math.min(qty,32));}break;
                    case "vga":if(pc.getCurrentVgaId()==null)pc.setCurrentVgaId(partId);break;case "ssd":if(pc.getCurrentStorageId()==null)pc.setCurrentStorageId(partId);break;
                    case "psu":if(pc.getCurrentPsuId()==null)pc.setCurrentPsuId(partId);break;case "case":if(pc.getCurrentCaseId()==null)pc.setCurrentCaseId(partId);break;
                    case "cooler":if(pc.getCurrentCoolerId()==null)pc.setCurrentCoolerId(partId);break;default:break;}
            }
            return saveCurrentPc(pc);
        }catch(IllegalArgumentException e){throw e;}catch(Exception e){e.printStackTrace();throw new IllegalStateException("Không thể nạp cấu hình từ lịch sử build.");}
    }

    private String detectUpgradeSlot(int catId, String code, String name) {
        if (catId == 1) return "cpu";
        if (catId == 2) return "main";
        if (catId == 3) return "ram";
        if (catId == 4) return "vga";
        if (catId == 5) return "ssd";
        if (catId == 7) return "psu";
        if (catId == 8) return "case";
        if (catId == 9) return "cooler";
        String t = ((code == null ? "" : code) + " " + (name == null ? "" : name)).toUpperCase();
        if (t.contains("CPU") || t.contains("VI XỬ LÝ")) return "cpu";
        if (t.contains("MAIN") || t.contains("MẠCH CHỦ")) return "main";
        if (t.contains("RAM")) return "ram";
        if (t.contains("VGA") || t.contains("GPU") || t.contains("ĐỒ HỌA")) return "vga";
        if (t.contains("SSD") || t.contains("HDD") || t.contains("Ổ CỨNG") || t.contains("STORAGE")) return "ssd";
        if (t.contains("PSU") || t.contains("NGUỒN") || t.contains("POWER")) return "psu";
        if (t.contains("CASE") || t.contains("VỎ")) return "case";
        if (t.contains("COOL") || t.contains("TẢN")) return "cooler";
        return null;
    }

    public UserCurrentPcs getActiveCurrentPc(int userId) {
        return currentPcDAO.findActiveByUserId(userId);
    }

    public int saveCurrentPc(UserCurrentPcs pc) {
        int newId = currentPcDAO.saveCurrentPc(pc);
        if (newId > 0) {
            pc.setCurrentPcId(newId);
            generateAndSavePlans(pc);
        }
        return newId;
    }

    public UpgradeAnalysis analyze(int userId) {
        UserCurrentPcs pc = currentPcDAO.findActiveByUserId(userId);
        if (pc == null) return null;
        return analyzePc(pc);
    }

    public UpgradeAnalysis analyzePc(UserCurrentPcs pc) {
        UpgradeAnalysis analysis = new UpgradeAnalysis();
        analysis.setCurrentPc(pc);

        Map<Integer, Parts> map = new LinkedHashMap<>();
        loadPartIntoMap(map, 1, pc.getCurrentCpuId());
        loadPartIntoMap(map, 2, pc.getCurrentMainboardId());
        loadPartIntoMap(map, 3, pc.getCurrentRamId());
        loadPartIntoMap(map, 4, pc.getCurrentVgaId());
        loadPartIntoMap(map, 5, pc.getCurrentStorageId());
        loadPartIntoMap(map, 7, pc.getCurrentPsuId());
        loadPartIntoMap(map, 8, pc.getCurrentCaseId());
        loadPartIntoMap(map, 9, pc.getCurrentCoolerId());
        analysis.setCurrentPartsByCat(map);

        double totalVal = 0;
        int totalScore = 0;
        for (Map.Entry<Integer, Parts> e : map.entrySet()) {
            Parts p = e.getValue();
            totalVal += effectivePrice(p) * (e.getKey() == 3 ? Math.max(1, pc.getCurrentRamQuantity() != null ? pc.getCurrentRamQuantity() : 1) : 1);
            if (e.getKey() == 3) {
                int ramQty = pc.getCurrentRamQuantity() == null ? 1 : Math.max(1, pc.getCurrentRamQuantity());
                totalScore += ramPerformanceScore(p, ramQty);
            } else {
                totalScore += scoreOf(p);
            }

        }
        analysis.setCurrentPcValue(totalVal);
        analysis.setCurrentTotalScore(totalScore);
        appendCapacityUpgradeNotes(analysis, map, pc);

        Map<String, Integer> slotMap = new HashMap<>();
        if (pc.getCurrentCpuId() != null) slotMap.put("cpu", pc.getCurrentCpuId());
        if (pc.getCurrentMainboardId() != null) slotMap.put("main", pc.getCurrentMainboardId());
        if (pc.getCurrentRamId() != null) {
            slotMap.put("ram", pc.getCurrentRamId());
            slotMap.put("ramQty", pc.getCurrentRamQuantity() != null ? pc.getCurrentRamQuantity() : 1);
        }
        if (pc.getCurrentVgaId() != null) slotMap.put("vga", pc.getCurrentVgaId());
        if (pc.getCurrentStorageId() != null) slotMap.put("ssd", pc.getCurrentStorageId());
        if (pc.getCurrentPsuId() != null) slotMap.put("psu", pc.getCurrentPsuId());
        if (pc.getCurrentCaseId() != null) slotMap.put("case", pc.getCurrentCaseId());
        if (pc.getCurrentCoolerId() != null) slotMap.put("cooler", pc.getCurrentCoolerId());

        if (!slotMap.isEmpty()) {
            CompatibilityResult compat = compatibilityService.checkBuild(slotMap, pc.getUserId(), null);
            analysis.getCompatibilityNotes().addAll(compat.getErrors());
            analysis.getCompatibilityNotes().addAll(compat.getWarnings());
        }

        Parts cpu = map.get(1);
        Parts vga = map.get(4);
        int cpuScore = scoreOf(cpu);
        int vgaScore = scoreOf(vga);
        int bottleneckCat;
        if (cpu == null && vga != null) {
            bottleneckCat = 1;
            analysis.setBottleneckSummary("Chưa khai báo CPU hiện tại nên ưu tiên bổ sung/nâng cấp CPU.");
        } else if (vga == null && cpu != null) {
            bottleneckCat = 4;
            analysis.setBottleneckSummary("Chưa khai báo Card đồ họa (VGA) nên ưu tiên bổ sung/nâng cấp VGA.");
        } else if (vgaScore + 15 < cpuScore) {
            bottleneckCat = 4;
            analysis.setBottleneckSummary("Ngưỡng nghẽn cổ chai tại VGA: điểm GPU (" + vgaScore + ") thấp hơn đáng kể so với điểm CPU (" + cpuScore + ").");
        } else if (cpuScore + 15 < vgaScore) {
            bottleneckCat = 1;
            analysis.setBottleneckSummary("Ngưỡng nghẽn cổ chai tại CPU: điểm CPU (" + cpuScore + ") thấp hơn đáng kể so với điểm GPU (" + vgaScore + ").");
        } else {
            bottleneckCat = cpuScore <= vgaScore ? 1 : 4;
            analysis.setBottleneckSummary("CPU (" + cpuScore + ") và VGA (" + vgaScore + ") tương đối cân bằng; ưu tiên nâng cấp " + categoryLabel(bottleneckCat) + " theo ngân sách.");
        }
        analysis.setBottleneckCategory(categoryLabel(bottleneckCat));
        // Danh sách tái sử dụng được tính riêng cho từng phương án sau khi áp dụng toàn bộ linh kiện thay thế.
        double budget = pc.getUpgradeBudget() != null ? pc.getUpgradeBudget() : 0.0;
        List<UpgradeRecommendations> savedRecs = recDAO.findByCurrentPcId(pc.getCurrentPcId());
        List<UpgradePlanOption> plans = buildPlanOptions(pc, map, bottleneckCat, budget, totalScore);
        for (UpgradePlanOption opt : plans) {
            populatePurchaseList(opt, map);
        }
        if (budget > 0) plans.removeIf(opt -> opt.getEstimatedCost() > budget + 0.01);
        for (UpgradePlanOption opt : plans) {
            for (UpgradeRecommendations r : savedRecs) {
                if (opt.getPlanType().equalsIgnoreCase(r.getPlanType())) {
                    opt.setSelected(Boolean.TRUE.equals(r.getIsSelected()));
                    opt.setAfterBuildId(r.getAfterBuildId());
                    break;
                }
            }
        }
        boolean hasRealPerformanceUpgrade = plans.stream().anyMatch(opt -> opt.getSuggestedPart() != null && opt.getAdditionalRamQuantity() == 0 && opt.getProjectedScore() > opt.getCurrentScore());
        if (!hasRealPerformanceUpgrade) analysis.setBottleneckSummary("CPU/VGA hiện tại đã đạt mức cao nhất trong kho tương thích hoặc không có linh kiện mạnh hơn phù hợp. GearZone không đề xuất thay bằng linh kiện yếu hơn; hãy ưu tiên bổ sung RAM Dual Channel hoặc dung lượng lưu trữ nếu còn khả năng.");
        if (plans.stream().anyMatch(p -> p.getBottleneckComponent() != null
                && (p.getBottleneckComponent().toUpperCase(java.util.Locale.ROOT).contains("RAM")
                || p.getBottleneckComponent().toUpperCase(java.util.Locale.ROOT).contains("Ổ CỨNG")))) {
            analysis.setBottleneckCategory("RAM / Ổ cứng lưu trữ");
            analysis.setBottleneckSummary("CPU/VGA hiện tại không có lựa chọn mạnh hơn phù hợp trong kho; GearZone chuyển sang phương án tăng dung lượng RAM, kích hoạt Dual Channel hoặc mở rộng lưu trữ nếu có linh kiện tương thích.");
        }
        analysis.setPlans(plans);
        return analysis;
    }

    /**
     * UC182/UC185: evaluate upgrade headroom from component specifications.
     * RAM/storage capacities are not compared with CPU/GPU gaming scores.
     */
    private void appendCapacityUpgradeNotes(UpgradeAnalysis analysis, Map<Integer, Parts> map, UserCurrentPcs pc) {
        try {
            JsonArray boards=JsonTableAccess.rows("spec_mainboard"),rams=JsonTableAccess.rows("spec_ram"),storages=JsonTableAccess.rows("spec_storage");
            Parts board=map.get(2); if(board==null){analysis.getCapacityUpgradeNotes().add("UC182/UC185: Chưa có Mainboard để kiểm tra giới hạn.");return;}
            JsonObject b=JsonTableAccess.find(boards,"part_id",board.getPartId()); if(b==null){analysis.getCapacityUpgradeNotes().add("UC182/UC185: Thiếu thông số Mainboard.");return;}
            int slots=jInt(b,"ram_slots"),max=jInt(b,"max_ram_capacity_gb"),m2=jInt(b,"m2_slots_count"),sata=jInt(b,"sata_ports_count");boolean nvme=jBool(b,"supports_nvme");
            Parts ram=map.get(3);if(ram==null)analysis.getCapacityUpgradeNotes().add("UC182: Chưa có RAM hiện tại.");
            else{JsonObject r=JsonTableAccess.find(rams,"part_id",ram.getPartId());if(r==null)analysis.getCapacityUpgradeNotes().add("UC182: Thiếu thông số RAM.");
                else{int q=pc.getCurrentRamQuantity()==null?1:Math.max(1,pc.getCurrentRamQuantity()),installed=jInt(r,"capacity_gb")*q,used=jInt(r,"module_count")*q;String ddr=jStr(b,"ram_standard"),rd=jStr(r,"ddr_type");
                    analysis.getCapacityUpgradeNotes().add(ddr==null||!ddr.equalsIgnoreCase(rd==null?"":rd)?"UC182: Chuẩn RAM không tương thích Mainboard.":"UC182: RAM đang dùng "+installed+"/"+max+" GB và "+used+"/"+slots+" khe.");}}
            Parts disk=map.get(5);int installedM2=0;String diskLabel="Chưa có ổ lưu trữ M.2 đang gắn";
            if(disk!=null){JsonObject x=JsonTableAccess.find(storages,"part_id",disk.getPartId());if(x==null)analysis.getCapacityUpgradeNotes().add("UC185: Thiếu thông số ổ lưu trữ.");
                else{String form=jStr(x,"form_factor"),iface=jStr(x,"interface");boolean isM2=(form!=null&&form.toUpperCase(java.util.Locale.ROOT).contains("M.2"))||(iface!=null&&iface.toUpperCase(java.util.Locale.ROOT).contains("NVME")&&form!=null&&form.toUpperCase(java.util.Locale.ROOT).contains("M2"));if(isM2){installedM2=1;diskLabel="Đang gắn 1 ổ M.2 ("+disk.getPartName()+")";}}}
            if(m2>0){int freeM2=Math.max(0,m2-installedM2);analysis.getCapacityUpgradeNotes().add("UC185: Số khe M.2 trống = "+m2+" (tổng) - "+installedM2+" (đang dùng) = "+freeM2+" khe. "+diskLabel+".");}
            else analysis.getCapacityUpgradeNotes().add("UC185: Mainboard chưa khai báo số khe M.2 (m2_slots_count), không thể xác định khe còn trống.");
        }catch(Exception e){analysis.getCapacityUpgradeNotes().add("UC182/UC185: Không đọc được thông số JSON: "+e.getMessage());}
    }
    /** UC196: build a purchase list for this plan only; never merge mutually exclusive plans. */
    private void populatePurchaseList(UpgradePlanOption option, Map<Integer, Parts> currentMap) {
        List<String> items = new ArrayList<>();
        List<Parts> purchaseParts = new ArrayList<>();
        Map<Integer, Parts> workingMap = new LinkedHashMap<>(currentMap);

        if (option.getSuggestedPart() != null) {
            Parts suggested = option.getSuggestedPart();
            workingMap.put(suggested.getCategoryId(), suggested);
            purchaseParts.add(suggested);
            String oldName = option.getReplacePart() == null ? "" : " (thay thế " + option.getReplacePart().getPartName() + ")";
            if (option.getAdditionalRamQuantity() > 0) items.add("Mua thêm " + option.getAdditionalRamQuantity() + " thanh " + suggested.getPartName() + " giống RAM hiện tại để chạy Dual Channel");
            else items.add("Mua " + suggested.getPartName() + oldName);
        }

        for (Parts extra : option.getAdditionalSuggestedParts()) {
            if (extra == null) continue;
            workingMap.put(extra.getCategoryId(), extra);
            purchaseParts.add(extra);
            items.add("Nâng cấp bổ sung " + categoryLabel(extra.getCategoryId()) + ": " + extra.getPartName());
        }

        double purchaseCost = 0.0;
        int projected = option.getProjectedScore();
        for (Parts part : purchaseParts) {
            purchaseCost += effectivePrice(part) * (part.getCategoryId() == 3 && option.getAdditionalRamQuantity() > 0 ? option.getAdditionalRamQuantity() : 1);
            if (option.getSuggestedPart() == null || !part.getPartId().equals(option.getSuggestedPart().getPartId())) {
                if (!currentMap.containsKey(part.getCategoryId())) projected += scoreOf(part);
            }
        }
        // Reuse is calculated per option from the final post-upgrade map, not from the original PC.
        List<String> reusable = new ArrayList<>();
        for (Map.Entry<Integer, Parts> entry : currentMap.entrySet()) {
            Parts retained = workingMap.get(entry.getKey());
            if (retained != null && retained.getPartId() != null
                    && retained.getPartId().equals(entry.getValue().getPartId())) {
                reusable.add(categoryLabel(entry.getKey()) + ": " + entry.getValue().getPartName());
            }
        }
        option.setReusableComponents(reusable);
        option.setPurchaseParts(purchaseParts);
        option.setPurchaseList(items);
        option.setEstimatedCost(purchaseCost);
        option.setProjectedScore(projected);
        int delta = Math.max(0, projected - option.getCurrentScore());
        double gain = option.getCurrentScore() > 0 ? delta * 100.0 / option.getCurrentScore() : 0.0;
        option.setEstimatedGainPercent(Math.round(gain * 100.0) / 100.0);
    }

    public List<UpgradeRecommendations> generateAndSavePlans(UserCurrentPcs pc) {
        UpgradeAnalysis analysis = analyzePc(pc);
        List<UpgradeRecommendations> rows = new ArrayList<>();
        for (UpgradePlanOption opt : analysis.getPlans()) {
            if (opt.getSuggestedPart() == null) continue;
            UpgradeRecommendations row = new UpgradeRecommendations();
            row.setCurrentPcId(pc.getCurrentPcId());
            row.setBottleneckComponent(opt.getBottleneckComponent());
            row.setReplacePartId(opt.getReplacePart() != null ? opt.getReplacePart().getPartId() : null);
            row.setSuggestedPartId(opt.getSuggestedPart().getPartId());
            row.setPlanType(opt.getPlanType());
            row.setEstimatedPerformanceGainPercent(opt.getEstimatedGainPercent());
            row.setEstimatedCost(opt.getEstimatedCost());
            row.setIsSelected(opt.isSelected());
            row.setAfterBuildId(opt.getAfterBuildId());
            rows.add(row);
        }
        recDAO.replaceRecommendations(pc.getCurrentPcId(), rows);
        return recDAO.findByCurrentPcId(pc.getCurrentPcId());
    }

    public PcBuilds applyPlanAndCreateBuild(int userId, String planType, boolean addToCart) {
        UserCurrentPcs pc = currentPcDAO.findActiveByUserId(userId);
        if (pc == null) throw new IllegalArgumentException("Chưa có cấu hình PC hiện tại để nâng cấp.");
        UpgradeAnalysis analysis = analyzePc(pc);
        UpgradePlanOption chosen = null;
        for (UpgradePlanOption opt : analysis.getPlans()) {
            if (opt.getPlanType().equalsIgnoreCase(planType)) {
                chosen = opt;
                break;
            }
        }
        if (chosen != null && pc.getUpgradeBudget() != null && pc.getUpgradeBudget() > 0
                && chosen.getEstimatedCost() > pc.getUpgradeBudget() + 0.01)
            throw new IllegalArgumentException("Phương án vượt ngân sách nâng cấp đã nhập.");
        if (chosen == null || chosen.getSuggestedPart() == null) {
            throw new IllegalArgumentException("Không tìm thấy phương án nâng cấp phù hợp.");
        }

        Map<Integer, Parts> nextMap = new LinkedHashMap<>(analysis.getCurrentPartsByCat());
        for (Parts purchasePart : chosen.getPurchaseParts()) {
            nextMap.put(purchasePart.getCategoryId(), purchasePart);
        }

        String buildName = "Nâng cấp " + chosen.getPlanLabel() + " - " + chosen.getSuggestedPart().getPartName();
        int finalRamQuantity = Math.max(1, pc.getCurrentRamQuantity() == null ? 1 : pc.getCurrentRamQuantity()) + chosen.getAdditionalRamQuantity();
        int newBuildId = createBuildRecord(userId, pc, buildName, nextMap, analysis.getCurrentTotalScore() + (chosen.getProjectedScore() - chosen.getCurrentScore()), finalRamQuantity);

        List<UpgradeRecommendations> recs = recDAO.findByCurrentPcId(pc.getCurrentPcId());
        for (UpgradeRecommendations r : recs) {
            boolean isTarget = chosen.getPlanType().equalsIgnoreCase(r.getPlanType());
            recDAO.markSelected(r.getRecommendationId(), pc.getCurrentPcId(), isTarget, isTarget ? newBuildId : null);
        }

        if (addToCart) {
            List<Integer> purchasePartIds = new ArrayList<>();
            for (Parts purchasePart : chosen.getPurchaseParts()) {
                purchasePartIds.add(purchasePart.getPartId());
            }
            String cartError = cartService.addParts(userId, purchasePartIds);
            if (cartError != null) {
                throw new IllegalStateException("Đã tạo cấu hình nâng cấp nhưng chưa thêm được giỏ hàng: " + cartError);
            }
        }

        PcBuilds created = new PcBuilds();
        created.setBuildId(newBuildId);
        created.setUserId(userId);
        created.setBuildName(buildName);
        created.setTotalPrice(calculateTotal(nextMap, finalRamQuantity));
        created.setStatus("SAVED");
        return created;
    }

    private boolean isUpgradeCandidateCompatible(Map<Integer, Parts> currentMap, int replacedCategory, Parts candidate) {
        if (candidate == null) return false;
        List<Integer> partIds = new ArrayList<>();
        for (Map.Entry<Integer, Parts> entry : currentMap.entrySet()) {
            if (entry.getKey() == replacedCategory || entry.getValue() == null) continue;
            partIds.add(entry.getValue().getPartId());
        }
        partIds.add(candidate.getPartId());
        CompatibilityResult result = compatibilityService.checkBuild(partIds);
        return result != null && result.isCompatible();
    }
    private boolean canAddMatchingRam(Map<Integer, Parts> currentMap, UserCurrentPcs pc) {
        Parts board = currentMap.get(2), ram = currentMap.get(3);
        int quantity = pc.getCurrentRamQuantity() == null ? 1 : pc.getCurrentRamQuantity();
        if (board == null || ram == null || quantity != 1 || effectivePrice(ram) <= 0) return false;
        try {
            JsonObject boardSpec = JsonTableAccess.find(JsonTableAccess.rows("spec_mainboard"), "part_id", board.getPartId());
            JsonObject ramSpec = JsonTableAccess.find(JsonTableAccess.rows("spec_ram"), "part_id", ram.getPartId());
            if (boardSpec == null || ramSpec == null || jInt(boardSpec, "ram_slots") < 2
                    || jInt(ramSpec, "module_count") != 1) return false;
            String boardDdr = jStr(boardSpec, "ram_standard"), ramDdr = jStr(ramSpec, "ddr_type");
            if (boardDdr == null || ramDdr == null || !boardDdr.equalsIgnoreCase(ramDdr)) return false;
            for (Parts available : buildPartsDAO.findAvailable(3, "", 5000)) {
                if (available != null && available.getPartId().equals(ram.getPartId())) return true;
            }
        } catch (Exception ex) {
            System.err.println("[UpgradePCService.canAddMatchingRam] " + ex.getMessage());
        }
        return false;
    }

    private List<UpgradePlanOption> buildPlanOptions(UserCurrentPcs pc, Map<Integer, Parts> currentMap,
                                                   int bottleneckCat, double budget, int currentTotalScore) {
        List<UpgradePlanOption> result = new ArrayList<>();
        Parts currentTarget = currentMap.get(bottleneckCat);
        int baseTargetScore = scoreOf(currentTarget);
        double baseTargetPrice = effectivePrice(currentTarget);
        List<Parts> candidates = buildPartsDAO.findAvailable(bottleneckCat, "", 5000);

        List<Parts> higherOptions = new ArrayList<>();
        for (Parts p : candidates) {
            if (currentTarget != null && p.getPartId().equals(currentTarget.getPartId())) continue;
            // Chi de xuat dung nghia nang cap: diem hieu nang phai cao hon linh kien hien tai.
            // Dong thoi kiem tra ca cau hinh sau thay the de khong de xuat CPU/RAM khong tuong thich.
            if (scoreOf(p) <= baseTargetScore || effectivePrice(p) <= 0) continue;
            if (!isUpgradeCandidateCompatible(currentMap, bottleneckCat, p)) continue;
            higherOptions.add(p);
        }
        higherOptions.sort(Comparator.comparingInt(this::scoreOf).thenComparingDouble(this::effectivePrice));

        Parts savingPick = null;
        Parts balancedPick = null;
        Parts highPick = null;

        List<Parts> affordableOptions = new ArrayList<>();
        for (Parts p : higherOptions) {
            if (budget <= 0 || effectivePrice(p) <= budget + 0.01) affordableOptions.add(p);
        }
        if (affordableOptions.size() == 1) {
            balancedPick = affordableOptions.get(0);
        } else if (affordableOptions.size() == 2) {
            savingPick = affordableOptions.get(0);
            highPick = affordableOptions.get(1);
        } else if (affordableOptions.size() >= 3) {
            savingPick = affordableOptions.get(0);
            balancedPick = affordableOptions.get(affordableOptions.size() / 2);
            highPick = affordableOptions.get(affordableOptions.size() - 1);
        }

        // Khi CPU/VGA đã đạt trần kho, tìm RAM có dung lượng cao hơn và tương thích.
        if (balancedPick == null && (bottleneckCat == 1 || bottleneckCat == 4)
                && currentMap.get(2) != null && currentMap.get(3) != null) {
            Parts currentRam = currentMap.get(3);
            int ramQty = pc.getCurrentRamQuantity() == null ? 1 : Math.max(1, pc.getCurrentRamQuantity());
            int currentRamScore = ramPerformanceScore(currentRam, ramQty);
            List<Parts> ramOptions = new ArrayList<>();
            for (Parts candidate : buildPartsDAO.findAvailable(3, "", 5000)) {
                if (candidate == null || candidate.getPartId().equals(currentRam.getPartId())
                        || effectivePrice(candidate) <= 0
                        || ramPerformanceScore(candidate, ramQty) <= currentRamScore
                        || !isUpgradeCandidateCompatible(currentMap, 3, candidate)) continue;
                ramOptions.add(candidate);
            }
            ramOptions.sort(Comparator.comparingInt((Parts p) -> ramPerformanceScore(p, ramQty))
                    .thenComparingDouble(this::effectivePrice));
            if (!ramOptions.isEmpty()) {
                bottleneckCat = 3;
                currentTarget = currentRam;
                savingPick = ramOptions.get(0);
                balancedPick = ramOptions.get(0);
                highPick = ramOptions.get(ramOptions.size() - 1);
            } else if (currentMap.get(5) != null) {
                try {
                    Parts currentDisk = currentMap.get(5);
                    JsonArray storageSpecs = JsonTableAccess.rows("spec_storage");
                    JsonObject diskSpec = JsonTableAccess.find(storageSpecs, "part_id", currentDisk.getPartId());
                    int diskCapacity = jInt(diskSpec, "capacity_gb");
                    List<Parts> diskOptions = new ArrayList<>();
                    Map<Integer, Integer> diskCapacities = new HashMap<>();
                    for (Parts candidate : buildPartsDAO.findAvailable(5, "", 5000)) {
                        if (candidate == null) continue;
                        JsonObject candidateSpec = JsonTableAccess.find(storageSpecs, "part_id", candidate.getPartId());
                        int capacity = jInt(candidateSpec, "capacity_gb");
                        if (capacity > diskCapacity && effectivePrice(candidate) > 0
                                && isUpgradeCandidateCompatible(currentMap, 5, candidate)) {
                            diskOptions.add(candidate);
                            diskCapacities.put(candidate.getPartId(), capacity);
                        }
                    }
                    diskOptions.sort(Comparator.comparingInt(p -> diskCapacities.getOrDefault(p.getPartId(), 0)));
                    if (!diskOptions.isEmpty()) {
                        bottleneckCat = 5;
                        currentTarget = currentDisk;
                        savingPick = diskOptions.get(0);
                        balancedPick = diskOptions.get(0);
                        highPick = diskOptions.get(diskOptions.size() - 1);
                    }
                } catch (Exception ex) {
                    System.err.println("[UpgradePCService] Không đọc được lựa chọn SSD tương thích: " + ex.getMessage());
                }
            }
        }
        if (savingPick != null) result.add(toOption("SAVING", "Tiết kiệm", bottleneckCat, currentTarget, savingPick, currentTotalScore, analysisBottleneck(bottleneckCat)));
        if (balancedPick != null && (savingPick == null || !balancedPick.getPartId().equals(savingPick.getPartId())))
            result.add(toOption("BALANCED", "Cân bằng hiệu năng", bottleneckCat, currentTarget, balancedPick, currentTotalScore, analysisBottleneck(bottleneckCat)));
        if (highPick != null && (savingPick == null || !highPick.getPartId().equals(savingPick.getPartId()))
                && (balancedPick == null || !highPick.getPartId().equals(balancedPick.getPartId())))
            result.add(toOption("HIGH_PERFORMANCE", "Hiệu năng tối đa", bottleneckCat, currentTarget, highPick, currentTotalScore, analysisBottleneck(bottleneckCat)));
        UpgradePlanOption highPlan = null;
        for (UpgradePlanOption candidate : result) if ("HIGH_PERFORMANCE".equals(candidate.getPlanType())) highPlan = candidate;
        if (bottleneckCat == 3 && highPlan != null && highPick != null && currentMap.get(5) != null) {
            try {
                Parts currentDisk = currentMap.get(5);
                JsonObject currentDiskSpec = JsonTableAccess.find(JsonTableAccess.rows("spec_storage"), "part_id", currentDisk.getPartId());
                int currentCapacity = jInt(currentDiskSpec, "capacity_gb");
                Map<Integer, Parts> highWorkingMap = new LinkedHashMap<>(currentMap);
                highWorkingMap.put(3, highPick);
                Parts largerDisk = null;
                int bestCapacity = currentCapacity;
                for (Parts candidate : buildPartsDAO.findAvailable(5, "", 5000)) {
                    JsonObject spec = JsonTableAccess.find(JsonTableAccess.rows("spec_storage"), "part_id", candidate.getPartId());
                    int capacity = jInt(spec, "capacity_gb");
                    if (capacity > bestCapacity && effectivePrice(candidate) > 0
                            && isUpgradeCandidateCompatible(highWorkingMap, 5, candidate)) {
                        largerDisk = candidate;
                        bestCapacity = capacity;
                    }
                }
                if (largerDisk != null) highPlan.setAdditionalSuggestedParts(java.util.List.of(largerDisk));
            } catch (Exception ex) {
                System.err.println("[UpgradePCService] Không tìm được SSD bổ sung cho gói hiệu năng cao: " + ex.getMessage());
            }
        }
        if (bottleneckCat == 3) {
            int ramQty = pc.getCurrentRamQuantity() == null ? 1 : Math.max(1, pc.getCurrentRamQuantity());
            for (UpgradePlanOption option : result) {
                if (option.getSuggestedPart() == null) continue;
                int delta = ramPerformanceScore(option.getSuggestedPart(), ramQty)
                        - ramPerformanceScore(currentTarget, ramQty);
                int projected = currentTotalScore + Math.max(0, delta);
                option.setProjectedScore(projected);
                option.setEstimatedGainPercent(currentTotalScore > 0
                        ? Math.round((projected - currentTotalScore) * 10000.0 / currentTotalScore) / 100.0 : 0.0);
            }
        }
        if (canAddMatchingRam(currentMap, pc)) {
            Parts currentRam = currentMap.get(3);
            UpgradePlanOption ramPlan = toOption("SAVING", "Tiết kiệm", 3, currentRam, currentRam,
                    currentTotalScore, "Bổ sung đúng một thanh RAM giống hệt thanh đang dùng để kích hoạt Dual Channel; không thay CPU/VGA.");
            ramPlan.setReplacePart(null);
            ramPlan.setBottleneckComponent("RAM (Dual Channel)");
            ramPlan.setAdditionalRamQuantity(1);
            ramPlan.setEstimatedCost(effectivePrice(currentRam));
            int ramQty = pc.getCurrentRamQuantity() == null ? 1 : Math.max(1, pc.getCurrentRamQuantity());
            int dualScore = currentTotalScore + Math.max(0, ramPerformanceScore(currentRam, ramQty + 1) - ramPerformanceScore(currentRam, ramQty));
            ramPlan.setProjectedScore(dualScore);
            ramPlan.setEstimatedGainPercent(currentTotalScore > 0
                    ? Math.round((dualScore - currentTotalScore) * 10000.0 / currentTotalScore) / 100.0 : 0.0);
            if (result.isEmpty()) result.add(ramPlan); else result.set(0, ramPlan);
        }
        return result;
    }

    private UpgradePlanOption toOption(String type, String label, int bottleneckCat, Parts currentTarget,
                                       Parts suggested, int currentTotalScore, String note) {
        UpgradePlanOption opt = new UpgradePlanOption();
        opt.setPlanType(type);
        opt.setPlanLabel(label);
        opt.setBottleneckComponent(categoryLabel(bottleneckCat));
        opt.setBottleneckAnalysis(note);
        opt.setReplacePart(currentTarget);
        opt.setSuggestedPart(suggested);
        opt.setCurrentScore(currentTotalScore);
        if (suggested != null) {
            int oldS = scoreOf(currentTarget);
            int newS = Math.max(oldS, scoreOf(suggested));
            int deltaScore = Math.max(0, newS - oldS);
            opt.setProjectedScore(currentTotalScore + deltaScore);
            opt.setEstimatedCost(effectivePrice(suggested));
            double gain = currentTotalScore > 0 ? (deltaScore * 100.0 / currentTotalScore) : 0.0;
            opt.setEstimatedGainPercent(Math.round(gain * 100.0) / 100.0);
        } else {
            opt.setProjectedScore(currentTotalScore);
            opt.setEstimatedCost(0.0);
            opt.setEstimatedGainPercent(0.0);
        }
        return opt;
    }

    private int createBuildRecord(int userId, UserCurrentPcs pc, String buildName, Map<Integer, Parts> partsByCat, int perfScore, int ramQuantity) {
        try (JsonUnitOfWork uow = JsonUnitOfWork.begin()) {
            JsonArray builds=uow.table("pc_builds"), details=uow.table("pc_build_details");
            int id=JsonTableAccess.nextId(builds,"build_id"); JsonObject b=new JsonObject();
            b.addProperty("build_id",id); b.addProperty("user_id",userId); b.addProperty("build_name",buildName);
            b.addProperty("share_token",UUID.randomUUID().toString().replace("-","")+UUID.randomUUID().toString().replace("-",""));
            if(pc.getUpgradeBudget()!=null&&pc.getUpgradeBudget()>0)b.addProperty("estimated_budget",pc.getUpgradeBudget());else b.add("estimated_budget",com.google.gson.JsonNull.INSTANCE);
            b.addProperty("total_price",calculateTotal(partsByCat, ramQuantity)); b.addProperty("calculated_watts",0); b.addProperty("is_compatible",true);
            b.addProperty("is_preset_recommendation",false); b.addProperty("recommendation_type","UPGRADABLE"); b.addProperty("status","SAVED");
            b.addProperty("performance_score",perfScore); b.addProperty("created_at",java.time.LocalDateTime.now().toString()); builds.add(b);
            for(Map.Entry<Integer,Parts> e:partsByCat.entrySet()){JsonObject x=new JsonObject();x.addProperty("build_detail_id",JsonTableAccess.nextId(details,"build_detail_id"));x.addProperty("build_id",id);x.addProperty("part_id",e.getValue().getPartId());x.addProperty("quantity",e.getKey()==3?Math.max(1,ramQuantity):1);x.addProperty("unit_price",effectivePrice(e.getValue()));x.addProperty("status","ACTIVE");details.add(x);}
            uow.commit("Create upgrade build "+id); return id;
        } catch(Exception ex){ex.printStackTrace();return 0;}
    }
    private void loadPartIntoMap(Map<Integer, Parts> map, int catId, Integer partId) {
        if(partId==null||partId<=0)return;
        try { JsonObject r=JsonTableAccess.find(JsonTableAccess.rows("parts"),"part_id",partId); if(r==null)return;
            Parts p=new Parts();p.setPartId(jInt(r,"part_id"));p.setCategoryId(jInt(r,"category_id"));p.setPartName(jStr(r,"part_name"));
            p.setBasePrice(jDouble(r,"base_price"));p.setSalePrice(r.has("sale_price")&&!r.get("sale_price").isJsonNull()?jDouble(r,"sale_price"):null);
            p.setGamingPerformanceScore(jInt(r,"gaming_performance_score"));if((p.getGamingPerformanceScore()==null||p.getGamingPerformanceScore()<=0)&&p.getPartName()!=null&&p.getPartName().toUpperCase(java.util.Locale.ROOT).contains("RTX 5090"))p.setGamingPerformanceScore(100);p.setStatus(jStr(r,"status"));
            map.put(catId, p);
        } catch(Exception ex){ex.printStackTrace();}
    }
    private double calculateTotal(Map<Integer, Parts> map) {
        double sum = 0;
        for (Map.Entry<Integer, Parts> entry : map.entrySet()) sum += effectivePrice(entry.getValue()) * (entry.getKey() == 3 ? 1 : 1);
        return sum;
    }

    private double calculateTotal(Map<Integer, Parts> map, int ramQuantity) {
        double sum = 0;
        for (Map.Entry<Integer, Parts> entry : map.entrySet()) {
            sum += effectivePrice(entry.getValue()) * (entry.getKey() == 3 ? Math.max(1, ramQuantity) : 1);
        }
        return sum;
    }

    private double effectivePrice(Parts p) {
        if (p == null) return 0.0;
        return p.getSalePrice() != null ? p.getSalePrice() : (p.getBasePrice() != null ? p.getBasePrice() : 0.0);
    }

    /** RAM contribution is a transparent heuristic: capacity points (1 per GB, capped at 64)
     * plus 16 points when at least two physical modules are installed (Dual Channel potential).
     * It is not a synthetic benchmark score. */
    private int ramPerformanceScore(Parts ram, int quantity) {
        if (ram == null) return 0;
        try {
            JsonObject spec = JsonTableAccess.find(JsonTableAccess.rows("spec_ram"), "part_id", ram.getPartId());
            if (spec == null) return 0;
            int capacity = Math.max(0, jInt(spec, "capacity_gb"));
            int modules = Math.max(1, jInt(spec, "module_count"));
            int totalModules = modules * Math.max(1, quantity);
            int totalCapacity = capacity * totalModules;
            return Math.min(64, totalCapacity) + (totalModules >= 2 ? 16 : 0);
        } catch (Exception ex) {
            System.err.println("[UpgradePCService.ramPerformanceScore] " + ex.getMessage());
            return 0;
        }
    }

    private int scoreOf(Parts p) {
        if (p == null) return 0;
        Integer stored = p.getGamingPerformanceScore();
        if (stored != null && stored > 0) return stored;
        String name = p.getPartName() == null ? "" : p.getPartName().toUpperCase(java.util.Locale.ROOT);
        if (name.contains("RTX 5090")) return 100;
        return 0;
    }

    private String categoryLabel(int catId) {
        return switch (catId) {
            case 1 -> "CPU";
            case 2 -> "Mainboard";
            case 3 -> "RAM";
            case 4 -> "Card đồ họa (VGA)";
            case 5 -> "Ổ cứng (SSD/NVMe)";
            case 7 -> "Nguồn (PSU)";
            case 8 -> "Vỏ máy (Case)";
            case 9 -> "Tản nhiệt";
            default -> "Linh kiện";
        };
    }

    private String analysisBottleneck(int catId) {
        if (catId == 5) return "Mở rộng dung lượng lưu trữ bằng SSD tương thích; thay ổ dung lượng lớn hơn không làm tăng FPS trực tiếp.";
        if (catId == 3) return "Tăng dung lượng RAM và số kênh bộ nhớ; điểm RAM là ước tính theo dung lượng và Dual Channel, không phải benchmark FPS.";
        return "Ưu tiên nâng cấp " + categoryLabel(catId) + " để cải thiện điểm hiệu năng tổng thể.";
    }
}
