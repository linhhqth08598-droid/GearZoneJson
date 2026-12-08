package minhtbth08199.model;

import fourSome.model.Parts;
import java.util.List;

/** Một phương án gợi ý tạm, chỉ tạo build sau khi khách chọn. */
public class RecommendationOption {
    private final String priority;
    private final String label;
    private final List<Parts> parts;
    private final double budget;
    private final String purpose;
    private final String game;
    private final int ramGb;
    private final int refreshRateHz;
    private final List<Integer> gameIds;
    private final String resolution;
    private final String graphicsPreset;
    private final int storageGb;
    private final boolean wantsRgb;
    private final String designStyle;
    private final double totalPrice;
    private final String tierLabel;
    private final String dominantCategory;
    private final boolean overBudget;

    public RecommendationOption(String priority, String label, List<Parts> parts, double budget, String purpose,
                                String game, int ramGb, int refreshRateHz, List<Integer> gameIds,
                                String resolution, String graphicsPreset, int storageGb,
                                boolean wantsRgb, String designStyle, double totalPrice) {
        this.priority = priority;
        this.label = label;
        this.parts = List.copyOf(parts);
        this.budget = budget;
        this.purpose = purpose;
        this.game = game;
        this.ramGb = ramGb;
        this.refreshRateHz = refreshRateHz;
        this.gameIds = List.copyOf(gameIds);
        this.resolution = resolution;
        this.graphicsPreset = graphicsPreset;
        this.storageGb = storageGb;
        this.wantsRgb = wantsRgb;
        this.designStyle = designStyle;
        this.totalPrice = totalPrice;
        this.tierLabel = computeTierLabel(budget);
        this.dominantCategory = computeDominantCategory(parts);
        this.overBudget = totalPrice > budget + 0.01;
    }

    private static String computeTierLabel(double budget) {
        if (budget < 15_000_000) return "Phổ thông (< 15 triệu)";
        if (budget < 25_000_000) return "Tầm trung (15–25 triệu)";
        if (budget < 40_000_000) return "Cao cấp (25–40 triệu)";
        return "Hi-end (từ 40 triệu)";
    }

    private static String computeDominantCategory(List<Parts> parts) {
        if (parts == null || parts.isEmpty()) return "Chưa có";
        java.util.Map<String, Double> totals = new java.util.LinkedHashMap<>();
        for (Parts p : parts) {
            if (p == null) continue;
            double price = p.getSalePrice() != null ? p.getSalePrice() : p.getBasePrice();
            String catName = switch (p.getCategoryId() != null ? p.getCategoryId() : 0) {
                case 1 -> "CPU";
                case 2 -> "Mainboard";
                case 3 -> "RAM";
                case 4 -> "Card đồ họa (VGA)";
                case 5 -> "SSD";
                case 6 -> "HDD";
                case 7 -> "Nguồn (PSU)";
                case 8 -> "Case";
                case 9 -> "Tản nhiệt";
                case 10 -> "Màn hình";
                default -> "Linh kiện khác";
            };
            totals.merge(catName, price, Double::sum);
        }
        String topName = "Chưa có";
        double maxVal = -1;
        for (java.util.Map.Entry<String, Double> entry : totals.entrySet()) {
            if (entry.getValue() > maxVal) {
                maxVal = entry.getValue();
                topName = entry.getKey() + " (" + Math.round(entry.getValue()) + " ₫)";
            }
        }
        return topName;
    }

    public String getPriority() { return priority; }
    public String getLabel() { return label; }
    public List<Parts> getParts() { return parts; }
    public double getBudget() { return budget; }
    public String getPurpose() { return purpose; }
    public String getGame() { return game; }
    public int getRamGb() { return ramGb; }
    public int getRefreshRateHz() { return refreshRateHz; }
    public List<Integer> getGameIds() { return gameIds; }
    public String getResolution() { return resolution; }
    public String getGraphicsPreset() { return graphicsPreset; }
    public int getStorageGb() { return storageGb; }
    public boolean isWantsRgb() { return wantsRgb; }
    public String getDesignStyle() { return designStyle; }
    public double getTotalPrice() { return totalPrice; }
    public String getTierLabel() { return tierLabel; }
    public String getDominantCategory() { return dominantCategory; }
    public boolean isOverBudget() { return overBudget; }
    public double getBudgetRemaining() { return budget - totalPrice; }
    public String getBudgetSummaryLine() {
        long roundedTotal = Math.round(totalPrice);
        long roundedBudget = Math.round(budget);
        long diff = Math.abs(roundedTotal - roundedBudget);
        if (overBudget) {
            return "Vượt ngân sách " + diff + " ₫ (" + roundedTotal + " ₫ / " + roundedBudget + " ₫)";
        }
        return "Còn dư " + diff + " ₫ so với ngân sách (" + roundedTotal + " ₫ / " + roundedBudget + " ₫)";
    }
    public int getPartCount() { return parts.size(); }
    public String getSpecsSummary() {
        String gameLabel = (game == null || game.isBlank() || "general".equalsIgnoreCase(game)) ? "Tổng quát" : game;
        return gameLabel + " · " + (resolution == null ? "1080p" : resolution)
                + " · " + refreshRateHz + "Hz · RAM " + ramGb + "GB";
    }
    public String getBudgetUtilizationText() {
        if (budget <= 0) return "0%";
        long pct = Math.round((totalPrice * 100.0) / budget);
        return "Sử dụng " + pct + "% ngân sách";
    }
    public String getUpgradeAdvice() {
        if (overBudget) {
            return "Nên hạ bớt 1–2 nhóm linh kiện (VGA/CPU/PSU) để khớp ngân sách mục tiêu.";
        }
        long spare = Math.round(budget - totalPrice);
        if (spare >= 2_000_000) {
            return "Còn dư " + spare + " ₫: có thể nâng cấp thêm dung lượng RAM/SSD hoặc màn hình.";
        }
        if (spare > 0) {
            return "Phân bổ sát ngân sách (" + spare + " ₫ dự phòng), ưu tiên cân bằng hiệu năng hiện tại.";
        }
        return "Khớp sát mức ngân sách đã đặt.";
    }
    public String getStyleSummary() {
        String styleName = switch (designStyle == null ? "ANY" : designStyle) {
            case "MINIMAL" -> "Tối giản";
            case "BLACK" -> "Tông đen";
            case "WHITE" -> "Tông trắng";
            case "RGB" -> "RGB";
            default -> "Tùy chọn bất kỳ";
        };
        String presetName = graphicsPreset == null || graphicsPreset.isBlank() ? "HIGH" : graphicsPreset;
        return "Đồ họa " + presetName + " · Phong cách " + styleName + (wantsRgb ? " · Ưu tiên RGB" : "");
    }
    public String getPurposeSummary() {
        String p = switch (purpose == null ? "gaming" : purpose.toLowerCase(java.util.Locale.ROOT)) {
            case "design" -> "Đồ họa / thiết kế";
            case "office" -> "Văn phòng";
            case "streaming" -> "Livestream";
            case "video" -> "Dựng phim / video";
            default -> "Gaming";
        };
        String sto = storageGb > 0 ? " · SSD từ " + storageGb + "GB" : "";
        return "Mục đích: " + p + sto;
    }
    public String getPerformanceSummary() {
        Integer cpuScore = null;
        Integer vgaScore = null;
        if (parts != null) {
            for (Parts part : parts) {
                if (part == null || part.getCategoryId() == null) continue;
                Integer score = part.getGamingPerformanceScore();
                if (score == null || score <= 0) continue;
                if (part.getCategoryId() == 1) cpuScore = score;
                if (part.getCategoryId() == 4) vgaScore = score;
            }
        }
        String cpuText = cpuScore == null ? "CPU: chưa có điểm Gaming"
                : "CPU: " + cpuScore + "/100";
        String vgaText = vgaScore == null ? "VGA: chưa có điểm benchmark"
                : (gameIds != null && !gameIds.isEmpty()
                    ? "VGA: " + vgaScore + " FPS benchmark trung bình"
                    : "VGA: " + vgaScore + "/100");
        return "Chỉ số hiệu năng tham chiếu: " + cpuText + " · " + vgaText;
    }
    public String getBenchmarkSummary() {
        if (gameIds == null || gameIds.isEmpty()) {
            return "Không chọn game benchmark cụ thể";
        }
        return "Áp dụng benchmark cho " + gameIds.size() + " game đã chọn";
    }
    public double getAveragePartPrice() {
        if (parts == null || parts.isEmpty()) return 0.0;
        return totalPrice / parts.size();
    }
    public String getAveragePartPriceText() {
        if (parts == null || parts.isEmpty()) return "Giá TB/món: 0 ₫";
        return "Giá TB/món: " + Math.round(getAveragePartPrice()) + " ₫";
    }
    public String getHighestPricePartSummary() {
        if (parts == null || parts.isEmpty()) return "Linh kiện đắt nhất: Chưa có";
        Parts top = null;
        double maxPrice = -1;
        for (Parts p : parts) {
            if (p == null) continue;
            double pr = p.getSalePrice() != null ? p.getSalePrice() : p.getBasePrice();
            if (pr > maxPrice) {
                maxPrice = pr;
                top = p;
            }
        }
        if (top == null) return "Linh kiện đắt nhất: Chưa có";
        return "Linh kiện đắt nhất: " + top.getPartName() + " (" + Math.round(maxPrice) + " ₫)";
    }
    public String getCheapestPartSummary() {
        if (parts == null || parts.isEmpty()) return "Linh kiện rẻ nhất: Chưa có";
        Parts lowest = null;
        double minPrice = Double.POSITIVE_INFINITY;
        for (Parts p : parts) {
            if (p == null) continue;
            double pr = p.getSalePrice() != null ? p.getSalePrice() : p.getBasePrice();
            if (pr < minPrice) {
                minPrice = pr;
                lowest = p;
            }
        }
        if (lowest == null) return "Linh kiện rẻ nhất: Chưa có";
        return "Linh kiện rẻ nhất: " + lowest.getPartName() + " (" + Math.round(minPrice) + " ₫)";
    }
    public String getPriceSpreadSummary() {
        if (parts == null || parts.isEmpty()) return "Chênh lệch giá: 0 ₫";
        double maxPrice = -1;
        double minPrice = Double.POSITIVE_INFINITY;
        for (Parts p : parts) {
            if (p == null) continue;
            double pr = p.getSalePrice() != null ? p.getSalePrice() : p.getBasePrice();
            if (pr > maxPrice) maxPrice = pr;
            if (pr < minPrice) minPrice = pr;
        }
        if (maxPrice < 0 || !Double.isFinite(minPrice)) return "Chênh lệch giá: 0 ₫";
        return "Chênh lệch giá: " + Math.round(maxPrice - minPrice) + " ₫";
    }
    public String getRgbCountSummary() {
        if (parts == null || parts.isEmpty()) return "Linh kiện RGB: 0 món";
        int rgbCount = 0;
        for (Parts p : parts) {
            if (p != null && Boolean.TRUE.equals(p.getIsRgb())) rgbCount++;
        }
        return "Linh kiện RGB: " + rgbCount + "/" + parts.size() + " món";
    }
    public String getDiscountedCountSummary() {
        if (parts == null || parts.isEmpty()) return "Đang giảm giá: 0 món";
        int saleCount = 0;
        for (Parts p : parts) {
            if (p != null && p.getSalePrice() != null && p.getSalePrice() < p.getBasePrice()) {
                saleCount++;
            }
        }
        return "Đang giảm giá: " + saleCount + "/" + parts.size() + " món";
    }
    public String getTotalSavingsSummary() {
        if (parts == null || parts.isEmpty()) return "Tiết kiệm giá niêm yết: 0 ₫";
        long saved = 0;
        for (Parts p : parts) {
            if (p != null && p.getSalePrice() != null && p.getSalePrice() < p.getBasePrice()) {
                saved += Math.round(p.getBasePrice() - p.getSalePrice());
            }
        }
        return "Tiết kiệm giá niêm yết: " + saved + " ₫";
    }
    public String getSavingsPercentSummary() {
        if (parts == null || parts.isEmpty()) return "Giảm 0% so với giá gốc";
        double baseSum = 0;
        double saleSum = 0;
        for (Parts p : parts) {
            if (p == null) continue;
            double b = p.getBasePrice();
            double s = p.getSalePrice() != null ? p.getSalePrice() : b;
            baseSum += b;
            saleSum += s;
        }
        if (baseSum <= 0 || saleSum >= baseSum) return "Giảm 0% so với giá gốc";
        long pct = Math.round(((baseSum - saleSum) * 100.0) / baseSum);
        return "Giảm " + pct + "% so với giá gốc";
    }
    public String getOriginalTotalSummary() {
        if (parts == null || parts.isEmpty()) return "Giá niêm yết: 0 ₫";
        long baseTotal = 0;
        for (Parts p : parts) {
            if (p != null) baseTotal += Math.round(p.getBasePrice());
        }
        return "Giá niêm yết: " + baseTotal + " ₫";
    }
    public String getCategoryCountSummary() {
        if (parts == null || parts.isEmpty()) return "Nhóm linh kiện: 0";
        java.util.Set<Integer> cats = new java.util.HashSet<>();
        for (Parts p : parts) {
            if (p != null && p.getCategoryId() != null) cats.add(p.getCategoryId());
        }
        return "Nhóm linh kiện: " + cats.size();
    }
    public String getStockStatusSummary() {
        if (parts == null || parts.isEmpty()) return "Tồn kho: 0 món";
        int inStock = 0;
        for (Parts p : parts) {
            if (p != null && "ACTIVE".equalsIgnoreCase(p.getStatus())) inStock++;
        }
        return "Khả dụng: " + inStock + "/" + parts.size() + " món";
    }
    public String getResolutionSummary() {
        String res = (resolution == null || resolution.isBlank()) ? "1080p" : resolution;
        return "Độ phân giải: " + res + " · Tần số: " + refreshRateHz + "Hz";
    }
    public String getRamTargetSummary() {
        return "RAM mục tiêu: " + ramGb + " GB";
    }
    public String getPriorityBadgeText() {
        return "Ưu tiên: " + (label == null || label.isBlank() ? "Cân bằng" : label);
    }
    public String getBudgetMatchStatusText() {
        if (budget <= 0) return "Không giới hạn ngân sách";
        if (overBudget) return "Vượt ngân sách";
        long spare = Math.round(budget - totalPrice);
        if (spare == 0) return "Khớp đúng ngân sách";
        return "Trong ngân sách (dư " + spare + " ₫)";
    }
    public String getGraphicsPresetText() {
        String preset = (graphicsPreset == null || graphicsPreset.isBlank()) ? "HIGH" : graphicsPreset.toUpperCase(java.util.Locale.ROOT);
        return "Mức đồ họa: " + preset;
    }
    public String getBudgetUtilizationRatioSummary() {
        if (budget <= 0) return "Tỷ lệ chi tiêu: 0.0%";
        double pct = (totalPrice * 100.0) / budget;
        return String.format(java.util.Locale.ROOT, "Tỷ lệ chi tiêu: %.1f%%", pct);
    }
    public String getBudgetRemainingRatioSummary() {
        if (budget <= 0) return "Tỷ lệ còn lại: 0.0%";
        double remPct = ((budget - totalPrice) * 100.0) / budget;
        return String.format(java.util.Locale.ROOT, "Tỷ lệ còn lại: %.1f%%", remPct);
    }
    public String getPartsSummaryText() {
        if (parts == null || parts.isEmpty()) return "Chưa có linh kiện";
        return "Tổng " + parts.size() + " linh kiện trong cấu hình";
    }
    public String getBudgetCapSummaryText() {
        if (budget <= 0) return "Ngân sách: Không giới hạn";
        return "Ngân sách: " + Math.round(budget) + " ₫";
    }
    public String getUpgradePlanNote() {
        if (overBudget) {
            return "Ưu tiên giảm giá trị VGA/CPU hoặc tản nhiệt để đưa tổng giá về trong ngân sách.";
        }
        return "Cấu hình đủ nền tảng để nâng cấp linh kiện lẻ về sau.";
    }
    public String getRgbPreferenceSummary() {
        return wantsRgb ? "Ưu tiên hiệu ứng RGB: Có" : "Ưu tiên hiệu ứng RGB: Không";
    }
    public String getTotalPriceSummaryText() {
        return "Tổng giá cấu hình: " + Math.round(totalPrice) + " ₫";
    }
    public String getBuildActionLabel() {
        return "Chọn cấu hình này (" + (parts == null ? 0 : parts.size()) + " món)";
    }
    public String getStylePreferenceSummary() {
        String st = (designStyle == null || designStyle.isBlank()) ? "ANY" : designStyle.toUpperCase(java.util.Locale.ROOT);
        return "Phong cách ưu tiên: " + st;
    }
    public String getResolutionPresetSummary() {
        String res = (resolution == null || resolution.isBlank()) ? "1080p" : resolution.trim();
        return "Độ phân giải mục tiêu: " + res;
    }
    public String getStorageTargetSummary() {
        if (storageGb <= 0) return "SSD tối thiểu: Không ưu tiên";
        return "SSD tối thiểu: " + storageGb + " GB";
    }
    /** Tỷ trọng giá theo nhóm linh kiện, dùng cho biểu đồ phân bổ ngân sách UC 162. */
    public java.util.Map<String, Integer> getBudgetAllocationPercentages() {
        java.util.Map<String, Double> totals = new java.util.LinkedHashMap<>();
        if (parts != null) {
            for (Parts p : parts) {
                if (p == null) continue;
                String category = switch (p.getCategoryId() != null ? p.getCategoryId() : 0) {
                    case 1 -> "CPU";
                    case 2 -> "Mainboard";
                    case 3 -> "RAM";
                    case 4 -> "VGA";
                    case 5 -> "SSD";
                    case 6 -> "HDD";
                    case 7 -> "PSU";
                    case 8 -> "Case";
                    case 9 -> "Tản nhiệt";
                    case 10 -> "Màn hình";
                    case 11 -> "Phụ kiện";
                    default -> "Khác";
                };
                double price = p.getSalePrice() != null ? p.getSalePrice() : p.getBasePrice();
                totals.merge(category, Math.max(0.0, price), Double::sum);
            }
        }
        double sum = totals.values().stream().mapToDouble(Double::doubleValue).sum();
        java.util.Map<String, Integer> percentages = new java.util.LinkedHashMap<>();
        if (sum <= 0.0) return percentages;
        java.util.Map<String, Double> remainders = new java.util.LinkedHashMap<>();
        int allocated = 0;
        for (java.util.Map.Entry<String, Double> entry : totals.entrySet()) {
            double exact = entry.getValue() * 100.0 / sum;
            int whole = (int) Math.floor(exact);
            percentages.put(entry.getKey(), whole);
            remainders.put(entry.getKey(), exact - whole);
            allocated += whole;
        }
        // Largest-remainder allocation keeps displayed category percentages at exactly 100%.
        java.util.List<String> remainderOrder = new java.util.ArrayList<>(remainders.keySet());
        remainderOrder.sort((a, b) -> Double.compare(remainders.get(b), remainders.get(a)));
        int remaining = 100 - allocated;
        for (int i = 0; i < remaining && i < remainderOrder.size(); i++) {
            String category = remainderOrder.get(i);
            percentages.put(category, percentages.get(category) + 1);
        }
        return percentages;
    }

    public String getPurposeSummaryText() {
        String p = (purpose == null || purpose.isBlank()) ? "gaming" : purpose.trim();
        return "Mục đích sử dụng: " + p;
    }
}
