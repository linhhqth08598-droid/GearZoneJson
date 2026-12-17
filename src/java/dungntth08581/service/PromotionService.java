package dungntth08581.service;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import fourSome.util.JsonTableAccess;
import fourSome.util.JsonUnitOfWork;
import linhhqth08598.service.NotificationService;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Date;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Mã giảm giá + khuyến mãi (Module C, UC 236-250) và tính giảm giá cho giỏ hàng (UC 224, 245-247) - JSON-only.
 *
 * Minh (UC 170) gọi: new PromotionService().preview(userId, couponCode, shippingFee)
 * Checkout gọi: calculate(uow, items, fee, userId, code) trong cùng JsonUnitOfWork đặt hàng.
 * Đọc dữ liệu qua JSON cache (coupons, promotions, combo_promotions, parts, categories, brands, cart_items, orders).
 */
public class PromotionService {

    public static final String PERCENT = "PERCENT";
    public static final String FIXED = "FIXED";
    public static final String FREE_SHIP = "FREE_SHIP";
    public static final String ACTIVE = "ACTIVE";
    public static final String INACTIVE = "INACTIVE";
    public static final String PROMO_DISCOUNT = "DISCOUNT";
    public static final String COMBO_FULL_PC = "FULL_BUILD", COMBO_PARTS = "PART_COMBO";

    // ---------- DTO ----------
    public static class Item {            // 1 dòng trong giỏ để tính giảm giá
        public int partId, qty; public Integer categoryId, brandId, seriesId; public BigDecimal unitPrice; public String slot;   // slot: cpu/main/ram/vga/psu hoặc null
        public BigDecimal total() { return unitPrice.multiply(BigDecimal.valueOf(qty)); }
    }

    /** Kết quả tính giảm giá. error != null => mã không dùng được (khuyến mãi tự động vẫn hợp lệ). */
    public static class Result {
        public java.util.List<String[]> lines = new ArrayList<>();   // chi tiết giảm giá: {loại, tên, số tiền}
        public java.util.List<String[]> getLines() { return lines; }
        public BigDecimal comboDiscount = BigDecimal.ZERO; public Integer comboId; public String comboName;
        public BigDecimal getComboDiscount() { return comboDiscount; } public Integer getComboId() { return comboId; } public String getComboName() { return comboName; }
        public BigDecimal subtotal = BigDecimal.ZERO, promoDiscount = BigDecimal.ZERO, couponDiscount = BigDecimal.ZERO, shippingDiscount = BigDecimal.ZERO, comboShippingDiscount = BigDecimal.ZERO;
        public Integer couponId, promotionId, voucherId; public String couponCode, error;
        public BigDecimal getSubtotal() { return subtotal; }
        public BigDecimal getPromoDiscount() { return promoDiscount; }
        public BigDecimal getCouponDiscount() { return couponDiscount; }
        public BigDecimal getShippingDiscount() { return shippingDiscount; }
        /** Giảm trên tiền hàng (ghi vào orders.discount_amount). */
        public BigDecimal getGoodsDiscount() { return promoDiscount.add(comboDiscount).add(couponDiscount); }
        public String getError() { return error; }
    }

    /** Shared, capped discount stacking for store-order preview and persistence. */
    public static final class StackedDiscount {
        public final BigDecimal promotion, combo, member, coupon, total;
        private StackedDiscount(BigDecimal promotion, BigDecimal combo, BigDecimal member, BigDecimal coupon) {
            this.promotion=promotion; this.combo=combo; this.member=member; this.coupon=coupon;
            this.total=promotion.add(combo).add(member).add(coupon);
        }
    }
    public static StackedDiscount calculateStackedGoodsDiscount(BigDecimal subtotal, BigDecimal promotion,
            BigDecimal combo, BigDecimal member, BigDecimal coupon) {
        BigDecimal remaining = subtotal == null ? BigDecimal.ZERO : subtotal.max(BigDecimal.ZERO);
        BigDecimal promoApplied = safeDiscount(promotion).min(remaining); remaining=remaining.subtract(promoApplied);
        BigDecimal comboApplied = safeDiscount(combo).min(remaining); remaining=remaining.subtract(comboApplied);
        BigDecimal memberApplied = safeDiscount(member).min(remaining); remaining=remaining.subtract(memberApplied);
        BigDecimal couponApplied = safeDiscount(coupon).min(remaining);
        return new StackedDiscount(promoApplied, comboApplied, memberApplied, couponApplied);
    }
    private static BigDecimal safeDiscount(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value.max(BigDecimal.ZERO);
    }

    public static class CouponRow {
        public int id, usageLimit, perUserLimit, usedCount, claimLimit, claimedCount, perUserClaimLimit; public Integer categoryId, brandId, seriesId;
        public String discountScope; public boolean claimEnabled, rewardOnly, enabled, deletable;
        public String code, name, type, status, categoryName, brandName, seriesName;
        public double value, minOrder, maxOrder, maxDiscount; public Date startDate, endDate;
        public int getId() { return id; } public String getCode() { return code; } public String getName() { return name; }
        public String getType() { return type; } public String getStatus() { return status; } public double getValue() { return value; }
        public double getMinOrder() { return minOrder; } public double getMaxOrder() { return maxOrder; } public double getMaxDiscount() { return maxDiscount; }
        public Date getStartDate() { return startDate; } public Date getEndDate() { return endDate; }
        public int getUsageLimit() { return usageLimit; } public int getPerUserLimit() { return perUserLimit; } public int getUsedCount() { return usedCount; }
        public Integer getCategoryId() { return categoryId; } public Integer getBrandId() { return brandId; }
        public Integer getSeriesId() { return seriesId; }
        public String getDiscountScope() { return discountScope; } public boolean isClaimEnabled() { return claimEnabled; } public boolean isRewardOnly() { return rewardOnly; } public boolean isEnabled(){return enabled;}
        public int getClaimLimit() { return claimLimit; } public int getClaimedCount() { return claimedCount; } public int getPerUserClaimLimit() { return perUserClaimLimit; } public boolean isDeletable(){return deletable;}
        public String getSeriesName() { return seriesName; }
        public String getCategoryName() { return categoryName; } public String getBrandName() { return brandName; }
    }

    public static class PromoRow {
        public int id; public boolean enabled; public String name, type, discountType, status, targetName, discountScope, targetKind; public Integer targetId; public double value, minOrder, maxOrder; public Date startDate, endDate;
        public int getId() { return id; } public String getName() { return name; } public String getType() { return type; }
        public String getDiscountType() { return discountType; } public String getStatus() { return status; } public boolean isEnabled(){return enabled;} public String getTargetName() { return targetName; } public String getDiscountScope() { return discountScope; } public String getTargetKind(){return targetKind;} public Integer getTargetId(){return targetId;}
        public double getValue() { return value; } public double getMinOrder() { return minOrder; } public double getMaxOrder() { return maxOrder; }
        public Date getStartDate() { return startDate; } public Date getEndDate() { return endDate; }
    }

    public static class ComboRow {
        public int id, minParts; public boolean enabled; public String name, type, status, discountScope, requiredCategoryIds; public double percent; public Date startDate, endDate;
        public int getId() { return id; } public String getName() { return name; } public String getType() { return type; }
        public String getStatus() { return status; } public boolean isEnabled(){return enabled;} public double getPercent() { return percent; } public int getMinParts() { return minParts; }
        public Date getStartDate() { return startDate; } public Date getEndDate() { return endDate; } public String getDiscountScope() { return discountScope; } public String getRequiredCategoryIds(){return requiredCategoryIds;}
    }

    public static class UsageRow {
        public String orderCode, customerName, orderStatus; public double discount; public Timestamp usedAt;
        public String getOrderCode() { return orderCode; } public String getCustomerName() { return customerName; }
        public double getDiscount() { return discount; } public Timestamp getUsedAt() { return usedAt; } public String getOrderStatus() { return orderStatus; }
    }

    /** Dòng hiển thị linh kiện đang khuyến mãi (UC 249). */
    public static class DiscountedPart {
        public int partId;
        public String partName, promotionName, discountKind, discountCode;
        public double price, salePrice, discountPercent;
        public int getPartId() { return partId; }
        public String getPartName() { return partName; }
        public String getPromotionName() { return promotionName; }
        public String getDiscountKind() { return discountKind; }
        public String getDiscountCode() { return discountCode; }
        public double getPrice() { return price; }
        public double getSalePrice() { return salePrice; }
        public double getDiscountPercent() { return discountPercent; }
    }

    /** Voucher khả dụng cho đơn hàng hiện tại cùng mức giảm ước tính và cờ gợi ý tốt nhất. */
    public static class BroadcastRow {
        public String id, title, content, sentAt;
        public int recipientCount;
        public String getId() { return id; }
        public String getTitle() { return title; }
        public String getContent() { return content; }
        public String getSentAt() { return sentAt; }
        public int getRecipientCount() { return recipientCount; }
    }
    public static class BroadcastRecipient {
        public int userId;
        public String fullName, email, sentAt;
        public int getUserId() { return userId; }
        public String getFullName() { return fullName; }
        public String getEmail() { return email; }
        public String getSentAt() { return sentAt; }
    }
    public static class AvailableCoupon {
        public int id;
        public String code, name, type, conditionNote, reason;
        public double value, minOrder, maxDiscount, estimatedDiscount;
        public boolean eligible, recommended;
        public Date endDate;

        public int getId() { return id; }
        public String getCode() { return code; }
        public String getName() { return name; }
        public String getType() { return type; }
        public String getConditionNote() { return conditionNote; }
        public String getReason() { return reason; }
        public double getValue() { return value; }
        public double getMinOrder() { return minOrder; }
        public double getMaxDiscount() { return maxDiscount; }
        public double getEstimatedDiscount() { return estimatedDiscount; }
        public boolean isEligible() { return eligible; }
        public boolean isRecommended() { return recommended; }
        public Date getEndDate() { return endDate; }
    }

    // ---------- helpers JSON ----------
    /** Nguồn bảng: cache chỉ-đọc hoặc bản sao làm việc của JsonUnitOfWork. */
    private interface Tables { JsonArray get(String table) throws Exception; }
    private static final Tables CACHE = JsonTableAccess::rows;

    private static Integer intOrNull(JsonObject o, String k) {
        JsonElement e = o.get(k);
        return e == null || e.isJsonNull() ? null : e.getAsInt();
    }
    private static int intOr0(JsonObject o, String k) { Integer v = intOrNull(o, k); return v == null ? 0 : v; }
    private static BigDecimal dec(JsonObject o, String k) {
        JsonElement e = o.get(k);
        return e == null || e.isJsonNull() ? null : e.getAsBigDecimal();
    }
    private static BigDecimal decOr0(JsonObject o, String k) { BigDecimal v = dec(o, k); return v == null ? BigDecimal.ZERO : v; }
    private static String str(JsonObject o, String k) {
        JsonElement e = o.get(k);
        return e == null || e.isJsonNull() ? null : e.getAsString();
    }
    private static LocalDateTime time(String s) {
        if (s == null || s.isBlank()) return null;
        try { return LocalDateTime.parse(s); } catch (Exception ignored) { }
        try { return OffsetDateTime.parse(s).toLocalDateTime(); } catch (Exception ignored) { }
        try { return LocalDate.parse(s.length() > 10 ? s.substring(0, 10) : s).atStartOfDay(); } catch (Exception ignored) { }
        return null;
    }
    private static LocalDate day(JsonObject o, String k) {
        LocalDateTime t = time(str(o, k));
        return t == null ? null : t.toLocalDate();
    }
    private static Date sqlDate(JsonObject o, String k) {
        LocalDate d = day(o, k);
        return d == null ? null : Date.valueOf(d);
    }
    private static Timestamp sqlTs(JsonObject o, String k) {
        LocalDateTime t = time(str(o, k));
        return t == null ? null : Timestamp.valueOf(t);
    }
    private static String dateStr(Date d) {
        return d.toLocalDate().atStartOfDay().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME);
    }
    private static void putInt(JsonObject o, String k, Integer v) {
        if (v == null) o.add(k, JsonNull.INSTANCE); else o.addProperty(k, v);
    }
    private static boolean running(JsonObject p) {
        LocalDate today = LocalDate.now(), s = day(p, "start_date"), e = day(p, "end_date");
        return (s == null || !s.isAfter(today)) && (e == null || !e.isBefore(today));
    }
    private static Map<Integer, JsonObject> byId(JsonArray rows, String idCol) {
        Map<Integer, JsonObject> m = new HashMap<>();
        for (JsonElement e : rows) { JsonObject o = e.getAsJsonObject(); Integer id = intOrNull(o, idCol); if (id != null) m.putIfAbsent(id, o); }
        return m;
    }
    private static BigDecimal money(BigDecimal v) { return v.setScale(0, RoundingMode.HALF_UP); }
    private static boolean blank(String s) { return s == null || s.trim().isEmpty(); }

    // =====================================================================
    // TÍNH GIẢM GIÁ (UC 224, 241-242, 245-247)
    // =====================================================================

    /** Nhận diện loại linh kiện từ mã/tên danh mục (giống BuildPCService.slotKey). */
    static String slotKey(String code, String name) {
        String t = ((code == null ? "" : code) + " " + (name == null ? "" : name)).toUpperCase();
        if (t.contains("COOL") || t.contains("TẢN")) return null;
        if (t.contains("PSU") || t.contains("NGUỒN") || t.contains("POWER")) return "psu";
        if (t.contains("VGA") || t.contains("GPU") || t.contains("ĐỒ HỌA")) return "vga";
        if (t.contains("MAIN") || t.contains("MẠCH CHỦ")) return "main";
        if (t.contains("RAM")) return "ram";
        if (t.contains("CPU") || t.contains("VI XỬ LÝ")) return "cpu";
        return null;
    }

    private List<Item> loadCartItemsFrom(Tables src, int userId) throws Exception {
        List<Item> list = new ArrayList<>();
        Map<Integer, JsonObject> parts = byId(src.get("parts"), "part_id");
        Map<Integer, JsonObject> cats = byId(src.get("categories"), "category_id");
        for (JsonElement e : src.get("cart_items")) {
            JsonObject c = e.getAsJsonObject();
            if (intOr0(c, "user_id") != userId || !ACTIVE.equals(str(c, "status"))) continue;
            JsonObject p = parts.get(intOr0(c, "part_id"));
            if (p == null || !ACTIVE.equals(str(p, "status"))) continue;
            Item it = new Item();
            it.partId = intOr0(c, "part_id");
            it.qty = intOr0(c, "quantity");
            it.categoryId = intOrNull(p, "category_id");
            it.brandId = intOrNull(p, "brand_id");
            it.seriesId = intOrNull(p, "series_id");
            BigDecimal sale = dec(p, "sale_price");
            it.unitPrice = sale != null ? sale : decOr0(p, "base_price");
            JsonObject ca = it.categoryId == null ? null : cats.get(it.categoryId);
            it.slot = slotKey(ca == null ? null : str(ca, "category_code"), ca == null ? null : str(ca, "category_name"));
            list.add(it);
        }
        return list;
    }

    /** Lấy giỏ hàng ACTIVE của user (kèm danh mục/thương hiệu) để tính giảm giá. */
    public List<Item> loadCartItems(JsonUnitOfWork uow, int userId) throws Exception {
        return loadCartItemsFrom(uow::table, userId);
    }

    /** Xem trước giảm giá cho giỏ hiện tại (mặc định bật ưu đãi tự động và combo). */
    public Result preview(int userId, String code, double shippingFee) {
        return preview(userId, code, shippingFee, true, true);
    }

    public Result preview(int userId, String code, double shippingFee,
            boolean applyPromotions, boolean applyCombos) {
        try {
            return calc(CACHE, loadCartItemsFrom(CACHE, userId), BigDecimal.valueOf(shippingFee),
                    userId, code, applyPromotions, applyCombos);
        } catch (Exception e) {
            e.printStackTrace();
            Result r = new Result(); r.error = "Không tính được giảm giá, vui lòng thử lại!"; return r;
        }
    }

    /** Xem trước giảm giá cho danh sách món tùy chỉnh (ví dụ luồng Mua ngay riêng lẻ). */
    public Result previewItems(List<Item> items, String code, double shippingFee, int userId) {
        try {
            return calc(CACHE, items == null ? new ArrayList<>() : items, BigDecimal.valueOf(shippingFee), userId, code, true, true);
        } catch (Exception e) {
            e.printStackTrace();
            Result r = new Result(); r.error = "Không tính được giảm giá, vui lòng thử lại!"; return r;
        }
    }

    /** Xem trước với lựa chọn bật/tắt riêng khuyến mãi tự động và combo. */
    public Result previewItems(List<Item> items, String code, double shippingFee, int userId,
            boolean applyPromotions, boolean applyCombos) {
        try {
            return calc(CACHE, items == null ? new ArrayList<>() : items,
                    BigDecimal.valueOf(shippingFee), userId, code, applyPromotions, applyCombos);
        } catch (Exception e) {
            e.printStackTrace();
            Result r = new Result(); r.error = "Không tính được giảm giá, vui lòng thử lại!"; return r;
        }
    }

    /** Tính trong đơn vị công việc đặt hàng (đọc bản sao làm việc, không ghi gì). */
    public Result calculate(JsonUnitOfWork uow, List<Item> items, BigDecimal shippingFee, int userId, String couponCode) throws Exception {
        return calculate(uow, items, shippingFee, userId, couponCode, true, true);
    }

    public Result calculate(JsonUnitOfWork uow, List<Item> items, BigDecimal shippingFee, int userId,
            String couponCode, boolean applyPromotions, boolean applyCombos) throws Exception {
        return calc(uow::table, items, shippingFee, userId, couponCode, applyPromotions, applyCombos);
    }

    /**
     * Tính: khuyến mãi tự động (theo linh kiện/danh mục/thương hiệu, lấy mức giảm tốt nhất cho từng dòng), rồi mã giảm giá.
     * Giá lấy từ JSON, không tin client. Không ghi gì.
     */
    private Result calc(Tables src, List<Item> items, BigDecimal shippingFee, int userId, String couponCode,
            boolean applyPromotions, boolean applyCombos) throws Exception {
        Result r = new Result();
        for (Item it : items) r.subtotal = r.subtotal.add(it.total());

        // 1. Khuyến mãi tự động đang chạy
        List<Object[]> promos = new ArrayList<>();
        BigDecimal bestPromoShipping = BigDecimal.ZERO;
        for (JsonElement e : src.get("promotions")) {
            JsonObject p = e.getAsJsonObject();
            if (!ACTIVE.equals(str(p, "status")) || !running(p)) continue;
            promos.add(new Object[]{intOr0(p, "promotion_id"), intOrNull(p, "target_part_id"), intOrNull(p, "target_category_id"),
                    intOrNull(p, "target_brand_id"), str(p, "discount_type"), decOr0(p, "discount_value"), decOr0(p, "min_order_value"), str(p, "promotion_name"), str(p, "discount_scope"), str(p, "target_kind"), decOr0(p, "max_order_value")});
        }
        BigDecimal biggest = BigDecimal.ZERO;
        java.util.Map<String, BigDecimal> promoByName = new java.util.LinkedHashMap<>();
        java.util.Map<Integer, BigDecimal> promoFixedUsed = new java.util.HashMap<>();
        if (applyPromotions) for (Item it : items) {
            BigDecimal best = BigDecimal.ZERO; Integer bestId = null; String bestName = null;
            for (Object[] p : promos) {
                Integer tp = (Integer) p[1], tc = (Integer) p[2], tb = (Integer) p[3];
                boolean match = "ALL".equals((String)p[9]) || (tp != null && tp == it.partId) || (tc != null && tc.equals(it.categoryId)) || (tb != null && tb.equals(it.brandId));
                if (!match || r.subtotal.compareTo((BigDecimal) p[6]) < 0 || ((BigDecimal) p[10]).signum() > 0 && r.subtotal.compareTo((BigDecimal) p[10]) > 0) continue;
                String scope = blank((String) p[8]) ? "GOODS" : (String) p[8];
                if (!"SHIPPING".equals(scope)) { BigDecimal promoValue=(BigDecimal)p[5]; if (FIXED.equals((String)p[4])) promoValue=promoValue.subtract(promoFixedUsed.getOrDefault((Integer)p[0],BigDecimal.ZERO)).max(BigDecimal.ZERO); BigDecimal d = discountOf((String) p[4], promoValue, it.total(), null); if (d.compareTo(best) > 0) { best = d; bestId = (Integer) p[0]; bestName = (String) p[7]; } }
                if (!"GOODS".equals(scope) && shippingFee != null && shippingFee.signum() > 0) { BigDecimal ship = money(discountOf((String) p[4], (BigDecimal) p[5], shippingFee, null)); if (ship.compareTo(bestPromoShipping) > 0) bestPromoShipping = ship; }
            }
            r.promoDiscount = r.promoDiscount.add(best);
            if (bestName != null) { promoByName.merge(bestName, best, BigDecimal::add); for (Object[] p : promos) if (bestId != null && bestId.equals(p[0]) && FIXED.equals((String)p[4])) promoFixedUsed.merge(bestId,best,BigDecimal::add); }
            if (best.compareTo(biggest) > 0) { biggest = best; r.promotionId = bestId; }   // orders.promotion_id chỉ lưu 1 khuyến mãi: lấy cái giảm nhiều nhất
        }
        r.promoDiscount = money(r.promoDiscount);
        r.shippingDiscount = money(bestPromoShipping);
        if (r.shippingDiscount.signum() > 0) r.lines.add(new String[]{"Khuyến mãi vận chuyển", "Ưu đãi phí vận chuyển", r.shippingDiscount.toPlainString()});
        for (java.util.Map.Entry<String, BigDecimal> e : promoByName.entrySet()) r.lines.add(new String[]{"Khuyến mãi", e.getKey(), money(e.getValue()).toPlainString()});

        // 1b. Combo / trọn bộ PC (UC 243-244): lấy combo giảm nhiều nhất mà giỏ đủ điều kiện
        Set<String> slots = new HashSet<>(); Set<Integer> cartCategoryIds = new HashSet<>();
        for (Item it : items) { if (it.slot != null) slots.add(it.slot); if (it.categoryId != null) cartCategoryIds.add(it.categoryId); }
        boolean fullBuild = slots.containsAll(java.util.Arrays.asList("cpu", "main", "ram", "psu"));
        BigDecimal comboBase = r.subtotal.subtract(r.promoDiscount).max(BigDecimal.ZERO);
        if (applyCombos) for (JsonElement e : src.get("combo_promotions")) {
            JsonObject c = e.getAsJsonObject();
            if (!ACTIVE.equals(str(c, "status")) || !running(c)) continue;
            String ctype = str(c, "combo_type");
            if (items.size() < intOr0(c, "min_parts_count")) continue;
            if (COMBO_FULL_PC.equals(ctype) && !fullBuild) continue;
            String requiredCats = str(c, "required_category_ids");
            if (!blank(requiredCats)) { boolean categoriesMatch=true; for(String partId:requiredCats.split(",")){try{if(!cartCategoryIds.contains(Integer.parseInt(partId.trim()))){categoriesMatch=false;break;}}catch(NumberFormatException ex){categoriesMatch=false;break;}} if(!categoriesMatch)continue; }     // trọn bộ PC: cần đủ CPU, Mainboard, RAM, nguồn
            String scope = blank(str(c, "discount_scope")) ? "GOODS" : str(c, "discount_scope");
            BigDecimal d = "SHIPPING".equals(scope) ? BigDecimal.ZERO : money(comboBase.multiply(decOr0(c, "discount_percentage")).divide(BigDecimal.valueOf(100), 0, RoundingMode.HALF_UP));
            BigDecimal comboShipBase = shippingFee == null ? BigDecimal.ZERO : shippingFee.subtract(r.shippingDiscount).max(BigDecimal.ZERO);
            BigDecimal shipD = !"GOODS".equals(scope) && comboShipBase.signum() > 0 ? money(comboShipBase.multiply(decOr0(c, "discount_percentage")).divide(BigDecimal.valueOf(100), 0, RoundingMode.HALF_UP)).min(comboShipBase) : BigDecimal.ZERO;
            if (d.add(shipD).compareTo(r.comboDiscount.add(r.comboShippingDiscount)) > 0) { r.comboDiscount = d; r.comboShippingDiscount = shipD; r.comboId = intOr0(c, "combo_id"); r.comboName = str(c, "combo_name"); }
        }
        if (r.comboId != null) { if (r.comboDiscount.signum() > 0) r.lines.add(new String[]{"Combo", r.comboName, r.comboDiscount.toPlainString()}); if (r.comboShippingDiscount.signum() > 0) r.lines.add(new String[]{"Combo vận chuyển", r.comboName, r.comboShippingDiscount.toPlainString()}); r.shippingDiscount = r.shippingDiscount.add(r.comboShippingDiscount); }

        // 2. Mã giảm giá
        if (!blank(couponCode)) {
            BigDecimal shippingBeforeCoupon = r.shippingDiscount;
            String err = applyCoupon(src, r, items, shippingFee, userId, couponCode.trim());
            if (err != null) {
                r.error = err; r.couponId = null; r.couponCode = null;
                r.couponDiscount = BigDecimal.ZERO;
            } else {
                BigDecimal amt = r.couponDiscount.add(r.shippingDiscount.subtract(shippingBeforeCoupon).max(BigDecimal.ZERO));
                r.lines.add(new String[]{"Mã giảm giá", r.couponCode, amt.toPlainString()});
            }
        }
        return r;
    }

    private BigDecimal discountOf(String type, BigDecimal value, BigDecimal base, BigDecimal cap) {
        BigDecimal d = PERCENT.equals(type) ? base.multiply(value).divide(BigDecimal.valueOf(100), 0, RoundingMode.HALF_UP) : value;
        if (cap != null && cap.signum() > 0 && d.compareTo(cap) > 0) d = cap;
        if (d.compareTo(base) > 0) d = base;
        return d.signum() < 0 ? BigDecimal.ZERO : d;
    }

    private static JsonObject couponByCode(JsonArray coupons, String code) {
        for (JsonElement e : coupons) {
            JsonObject c = e.getAsJsonObject();
            String cc = str(c, "code");
            if (cc != null && cc.equalsIgnoreCase(code)) return c;
        }
        return null;
    }

    /** Kiểm tra điều kiện + thời hạn mã (UC 246-247) rồi tính giảm. Trả về thông báo lỗi hoặc null. */
    private String applyCoupon(Tables src, Result r, List<Item> items, BigDecimal fee, int userId, String code) throws Exception {
        JsonObject c = couponByCode(src.get("coupons"), code);
        JsonObject ownedVoucher = null;
        if (c == null) {
            for (JsonElement ve : src.get("user_vouchers")) { JsonObject v=ve.getAsJsonObject(); if(code.equalsIgnoreCase(str(v,"voucher_code"))) { ownedVoucher=v; c=JsonTableAccess.find(src.get("coupons"),"coupon_id",intOr0(v,"coupon_id")); break; } }
        }
        if (c == null) {
            // người dùng hay nhầm tên khuyến mãi/combo (tự động áp dụng) với mã giảm giá -> báo rõ
            for (String[] l : r.lines) {
                if (("Khuyến mãi".equals(l[0]) || "Combo".equals(l[0])) && l[1] != null && l[1].equalsIgnoreCase(code))
                    return "\"" + l[1] + "\" là " + (l[0].equals("Combo") ? "combo" : "khuyến mãi") + " tự động, đã được áp dụng sẵn vào đơn, không cần nhập mã. Ô này chỉ dành cho mã tạo ở mục \"Mã giảm giá\"!";
            }
            if (nameExists(src, code))
                return "\"" + code + "\" là tên khuyến mãi/combo (tự áp dụng khi đủ điều kiện), không phải mã giảm giá. Hãy tạo mã ở Admin → Mã giảm giá!";
            return "Mã giảm giá không tồn tại!";
        }
        int id = intOr0(c, "coupon_id"); String type = str(c, "discount_type");
        boolean claimEnabled = c.has("claim_enabled") && !c.get("claim_enabled").isJsonNull() && c.get("claim_enabled").getAsBoolean();
        if (claimEnabled && (ownedVoucher == null || intOr0(ownedVoucher,"user_id") != userId || !"AVAILABLE".equals(str(ownedVoucher,"status")))) return "Voucher n\u00e0y c\u1ea7n \u0111\u01b0\u1ee3c nh\u1eadn v\u00e0o t\u00e0i kho\u1ea3n tr\u01b0\u1edbc khi s\u1eed d\u1ee5ng.";
        if (ownedVoucher != null && (intOr0(ownedVoucher,"user_id") != userId || !"AVAILABLE".equals(str(ownedVoucher,"status")))) return "Voucher kh\u00f4ng thu\u1ed9c t\u00e0i kho\u1ea3n ho\u1eb7c \u0111\u00e3 \u0111\u01b0\u1ee3c s\u1eed d\u1ee5ng.";
        if (ownedVoucher != null) r.voucherId = intOr0(ownedVoucher,"user_voucher_id");
        String scope = FREE_SHIP.equals(type) ? "SHIPPING" : (blank(str(c,"discount_scope")) ? "GOODS" : str(c,"discount_scope"));
        BigDecimal value = decOr0(c, "discount_value"), min = decOr0(c, "min_order_value"), maxOrder = decOr0(c, "max_order_value"), cap = decOr0(c, "max_discount_amount");
        Date start = sqlDate(c, "start_date"), end = sqlDate(c, "end_date");
        int limit = intOr0(c, "usage_limit"), perUser = intOr0(c, "per_user_limit"), used = intOr0(c, "used_count");
        Integer catId = intOrNull(c, "applicable_category_id"), brandId = intOrNull(c, "applicable_brand_id"),
                seriesId = intOrNull(c, "applicable_series_id");
        if (!ACTIVE.equals(str(c, "status"))) return "Mã giảm giá đã ngừng áp dụng!";
        if ("SHIPPING".equals(scope) && (fee == null || fee.signum() <= 0)) return "Ưu đãi phí vận chuyển không áp dụng cho đơn nhận tại cửa hàng.";
        long now = System.currentTimeMillis();
        if (start != null && start.getTime() > now) return "Mã giảm giá chưa đến thời gian áp dụng!";
        if (end != null && end.getTime() + 86400000L <= now) return "Mã giảm giá đã hết hạn!";
        if (limit > 0 && used >= limit) return "Mã giảm giá đã hết lượt sử dụng!";
        if (perUser > 0 && countUserUses(src, userId, id) >= perUser) return "Bạn đã dùng hết số lần cho phép của mã này!";
        if (r.subtotal.compareTo(min) < 0) return "Đơn hàng tối thiểu " + money(min).toPlainString() + " ₫ mới dùng được mã này!";
        if (maxOrder.signum() > 0 && r.subtotal.compareTo(maxOrder) > 0) return "Mã chỉ áp dụng cho đơn hàng không vượt quá " + money(maxOrder).toPlainString() + " ₫!";

        // phần tiền hàng đủ điều kiện (giới hạn theo danh mục/thương hiệu) - UC 241-242
        BigDecimal eligible = BigDecimal.ZERO;
        for (Item it : items) {
            boolean ok = (catId == null || catId.equals(it.categoryId))
                    && (brandId == null || brandId.equals(it.brandId))
                    && (seriesId == null || seriesId.equals(it.seriesId));
            if (ok) eligible = eligible.add(it.total());
        }
        if (eligible.signum() == 0 && (catId != null || brandId != null || seriesId != null)) return "Mã này chỉ áp dụng cho một số danh mục/thương hiệu/dòng sản phẩm mà giỏ hàng của bạn chưa có.";

        BigDecimal remainingCap = cap;
        if (!"SHIPPING".equals(scope)) { BigDecimal base = eligible.subtract(r.promoDiscount).subtract(r.comboDiscount).max(BigDecimal.ZERO); r.couponDiscount = money(discountOf(type, value, base, remainingCap)); if (remainingCap.signum() > 0) remainingCap = remainingCap.subtract(r.couponDiscount).max(BigDecimal.ZERO); }
        if (!"GOODS".equals(scope) && !(cap.signum() > 0 && !"SHIPPING".equals(scope) && remainingCap.signum() <= 0)) { BigDecimal shipBase = fee == null ? BigDecimal.ZERO : fee.subtract(r.shippingDiscount).max(BigDecimal.ZERO); BigDecimal shipValue = FREE_SHIP.equals(type) ? shipBase : value; BigDecimal shipCap = cap.signum() > 0 ? remainingCap : BigDecimal.ZERO; r.shippingDiscount = r.shippingDiscount.add(money(discountOf(FREE_SHIP.equals(type) ? FIXED : type, shipValue, shipBase, shipCap))); }
        r.couponId = id; r.couponCode = code.toUpperCase();
        return null;
    }

    /** Có khuyến mãi/combo nào mang tên này không (để gợi ý khi nhập nhầm vào ô mã giảm giá). */
    private boolean nameExists(Tables src, String name) throws Exception {
        for (JsonElement e : src.get("promotions")) { String n = str(e.getAsJsonObject(), "promotion_name"); if (n != null && n.equalsIgnoreCase(name)) return true; }
        for (JsonElement e : src.get("combo_promotions")) { String n = str(e.getAsJsonObject(), "combo_name"); if (n != null && n.equalsIgnoreCase(name)) return true; }
        return false;
    }

    private int countUserUses(Tables src, int userId, int couponId) throws Exception {
        int n = 0;
        for (JsonElement e : src.get("orders")) {
            JsonObject o = e.getAsJsonObject();
            Integer cid = intOrNull(o, "coupon_id");
            if (intOr0(o, "user_id") == userId && cid != null && cid == couponId && !"CANCELLED".equals(str(o, "order_status"))) n++;
        }
        return n;
    }

    /** Giữ 1 lượt dùng mã trong đơn vị công việc đặt hàng (chống 2 người cùng dùng lượt cuối). false = hết lượt. */
    public boolean reserveCouponUse(JsonUnitOfWork uow, int couponId) throws Exception {
        JsonObject c = uow.find("coupons", "coupon_id", couponId);
        if (c == null) return false;
        int used = intOr0(c, "used_count"), limit = intOr0(c, "usage_limit");
        if (limit > 0 && used >= limit) return false;
        c.addProperty("used_count", used + 1);
        return true;
    }

    /** Hoàn lượt dùng mã khi hủy đơn (gọi trước khi đổi trạng thái đơn). */
    public void releaseCouponUse(JsonUnitOfWork uow, int orderId) throws Exception {
        JsonObject o = uow.find("orders", "order_id", orderId);
        Integer cid = o == null ? null : intOrNull(o, "coupon_id");
        if (cid == null) return;
        JsonObject c = uow.find("coupons", "coupon_id", cid);
        if (c == null) return;
        int used = intOr0(c, "used_count");
        c.addProperty("used_count", used > 0 ? used - 1 : 0);
        for (JsonElement ve : uow.table("user_vouchers")) { JsonObject v=ve.getAsJsonObject(); if (intOr0(v,"order_id")==orderId && "USED".equals(str(v,"status"))) { v.addProperty("status","AVAILABLE"); v.remove("order_id"); v.remove("used_at"); } }
    }

    /**
     * Liệt kê voucher đang hoạt động kèm tính mức giảm ước tính trên giỏ hàng hiện tại
     * và đánh dấu voucher mang lại lợi ích cao nhất (recommended).
     */
    public List<AvailableCoupon> listAvailableCoupons(List<Item> items, BigDecimal shippingFee, int userId) {
        return listAvailableCoupons(items, shippingFee, userId, true, true);
    }

    public List<AvailableCoupon> listAvailableCoupons(List<Item> items, BigDecimal shippingFee, int userId,
            boolean applyPromotions, boolean applyCombos) {
        List<AvailableCoupon> result = new ArrayList<>();
        List<Item> safeItems = items == null ? new ArrayList<>() : items;
        BigDecimal safeFee = shippingFee == null ? BigDecimal.ZERO : shippingFee.max(BigDecimal.ZERO);

        BigDecimal subtotal = BigDecimal.ZERO;
        for (Item it : safeItems) subtotal = subtotal.add(it.total());

        try {
            Result baseCalc = calc(CACHE, safeItems, safeFee, userId, null, applyPromotions, applyCombos);
            BigDecimal baseGoodsDiscount = baseCalc.promoDiscount.add(baseCalc.comboDiscount);
            Map<Integer, JsonObject> cats = byId(CACHE.get("categories"), "category_id");
            Map<Integer, JsonObject> brands = byId(CACHE.get("brands"), "brand_id");

            List<JsonObject> coupons = new ArrayList<>();
            for (JsonElement e : CACHE.get("coupons")) {
                JsonObject c = e.getAsJsonObject();
                if (ACTIVE.equals(str(c, "status")) && !(c.has("claim_enabled") && !c.get("claim_enabled").isJsonNull() && c.get("claim_enabled").getAsBoolean())) coupons.add(c);
            }
            coupons.sort((a, b) -> Integer.compare(intOr0(b, "coupon_id"), intOr0(a, "coupon_id")));

            long now = System.currentTimeMillis();
            int bestIndex = -1;
            BigDecimal bestBenefit = BigDecimal.ZERO;

            for (JsonObject c : coupons) {
                AvailableCoupon ac = new AvailableCoupon();
                ac.id = intOr0(c, "coupon_id");
                ac.code = str(c, "code");
                ac.name = str(c, "coupon_name");
                ac.type = str(c, "discount_type");
                String scope = FREE_SHIP.equals(ac.type) ? "SHIPPING" : (blank(str(c,"discount_scope")) ? "GOODS" : str(c,"discount_scope"));
                BigDecimal couponValue = decOr0(c, "discount_value");
                ac.value = couponValue.doubleValue();
                BigDecimal minOrder = decOr0(c, "min_order_value");
                BigDecimal maxOrder = decOr0(c, "max_order_value");
                BigDecimal cap = decOr0(c, "max_discount_amount");
                ac.minOrder = minOrder.doubleValue();
                ac.maxDiscount = cap.doubleValue();
                ac.endDate = sqlDate(c, "end_date");

                Date start = sqlDate(c, "start_date");
                Date end = sqlDate(c, "end_date");
                // Giữ voucher vừa hết hạn tối đa 7 ngày để người mua còn thấy lý do không áp dụng;
                // voucher cũ hơn không còn xuất hiện trong checkout.
                if (end != null && end.getTime() + 8L * 86400000L <= now) continue;
                int limit = intOr0(c, "usage_limit");
                int perUser = intOr0(c, "per_user_limit");
                int used = intOr0(c, "used_count");
                Integer catId = intOrNull(c, "applicable_category_id");
                Integer brandId = intOrNull(c, "applicable_brand_id");
                Integer seriesId = intOrNull(c, "applicable_series_id");
                JsonObject catRow = catId == null ? null : cats.get(catId);
                JsonObject brandRow = brandId == null ? null : brands.get(brandId);
                String catName = catRow == null ? null : str(catRow, "category_name");
                String brandName = brandRow == null ? null : str(brandRow, "brand_name");

                List<String> conds = new ArrayList<>();
                if (minOrder.signum() > 0) conds.add("Đơn từ " + money(minOrder).toPlainString() + " ₫");
                if (maxOrder.signum() > 0) conds.add("Đơn tối đa " + money(maxOrder).toPlainString() + " ₫");
                if (catName != null && !catName.trim().isEmpty()) conds.add("DM: " + catName.trim());
                if (brandName != null && !brandName.trim().isEmpty()) conds.add("Hãng: " + brandName.trim());
                if (cap.signum() > 0) conds.add("Giảm tối đa " + money(cap).toPlainString() + " ₫");
                ac.conditionNote = conds.isEmpty() ? "Áp dụng mọi đơn" : String.join(" • ", conds);

                String err = null;
                if (start != null && start.getTime() > now) {
                    err = "Chưa đến thời gian áp dụng";
                } else if (end != null && end.getTime() + 86400000L <= now) {
                    err = "Đã hết hạn";
                } else if (limit > 0 && used >= limit) {
                    err = "Đã hết lượt sử dụng";
                } else if (perUser > 0 && userId > 0 && countUserUses(CACHE, userId, ac.id) >= perUser) {
                    err = "Bạn đã dùng hết lượt cho mã này";
                } else if ("SHIPPING".equals(scope) && safeFee.signum() <= 0) {
                    err = "Chỉ áp dụng khi chọn giao hàng, không áp dụng nhận tại cửa hàng";
                } else if (subtotal.compareTo(minOrder) < 0) {
                    err = "Cần đơn tối thiểu " + money(minOrder).toPlainString() + " ₫";
                } else if (maxOrder.signum() > 0 && subtotal.compareTo(maxOrder) > 0) {
                    err = "Chỉ áp dụng cho đơn không vượt quá " + money(maxOrder).toPlainString() + " ₫";
                }

                BigDecimal eligibleAmt = BigDecimal.ZERO;
                if (err == null) {
                    for (Item it : safeItems) {
                        boolean ok = (catId == null || catId.equals(it.categoryId)) && (brandId == null || brandId.equals(it.brandId)) && (seriesId == null || seriesId.equals(it.seriesId));
                        if (ok) eligibleAmt = eligibleAmt.add(it.total());
                    }
                    if (eligibleAmt.signum() == 0) err = "Không có sản phẩm phù hợp danh mục/hãng";
                }

                if (err == null) {
                    BigDecimal benefit = BigDecimal.ZERO;
                    BigDecimal remainingCap = cap;
                    if (!"SHIPPING".equals(scope)) { BigDecimal base = eligibleAmt.subtract(baseGoodsDiscount).max(BigDecimal.ZERO); BigDecimal goodsD = money(discountOf(ac.type, couponValue, base, remainingCap)); benefit = benefit.add(goodsD); if (remainingCap.signum() > 0) remainingCap = remainingCap.subtract(goodsD).max(BigDecimal.ZERO); }
                    if (!"GOODS".equals(scope) && !(cap.signum() > 0 && !"SHIPPING".equals(scope) && remainingCap.signum() <= 0)) { BigDecimal shipBase = safeFee; BigDecimal shipValue = FREE_SHIP.equals(ac.type) ? shipBase : couponValue; BigDecimal shipCap = cap.signum() > 0 ? remainingCap : BigDecimal.ZERO; benefit = benefit.add(money(discountOf(FREE_SHIP.equals(ac.type) ? FIXED : ac.type, shipValue, shipBase, shipCap))); }
                    ac.eligible = benefit.signum() > 0;
                    ac.estimatedDiscount = benefit.doubleValue();
                    if (!ac.eligible) {
                        ac.reason = "Mức giảm hiện tại là 0 ₫";
                    } else {
                        ac.reason = "Giảm ước tính " + money(benefit).toPlainString() + " ₫";
                        if (benefit.compareTo(bestBenefit) > 0) { bestBenefit = benefit; bestIndex = result.size(); }
                    }
                } else {
                    ac.eligible = false;
                    ac.estimatedDiscount = 0;
                    ac.reason = err;
                }
                result.add(ac);
            }
            if (bestIndex >= 0 && bestBenefit.signum() > 0) result.get(bestIndex).recommended = true;
        } catch (Exception e) {
            e.printStackTrace();
        }
        return result;
    }

    // =====================================================================
    // QUẢN LÝ MÃ GIẢM GIÁ (UC 236-240, 248)
    // =====================================================================

    public List<CouponRow> listCoupons() {
        List<CouponRow> list = new ArrayList<>();
        try {
            Map<Integer, JsonObject> cats = byId(CACHE.get("categories"), "category_id");
            Map<Integer, JsonObject> brands = byId(CACHE.get("brands"), "brand_id");
            Map<Integer, JsonObject> series = byId(CACHE.get("product_series"), "series_id");
            for (JsonElement e : CACHE.get("coupons")) {
                JsonObject o = e.getAsJsonObject();
                CouponRow c = new CouponRow();
                c.id = intOr0(o, "coupon_id"); c.code = str(o, "code"); c.name = str(o, "coupon_name"); c.type = str(o, "discount_type");
                c.value = decOr0(o, "discount_value").doubleValue(); c.minOrder = decOr0(o, "min_order_value").doubleValue(); c.maxOrder = decOr0(o, "max_order_value").doubleValue();
                c.startDate = sqlDate(o, "start_date"); c.endDate = sqlDate(o, "end_date");
                c.usageLimit = intOr0(o, "usage_limit"); c.perUserLimit = intOr0(o, "per_user_limit"); c.usedCount = intOr0(o, "used_count");
                c.maxDiscount = decOr0(o, "max_discount_amount").doubleValue();
                c.categoryId = intOrNull(o, "applicable_category_id"); c.brandId = intOrNull(o, "applicable_brand_id");
                c.seriesId = intOrNull(o, "applicable_series_id");
                c.discountScope = blank(str(o, "discount_scope")) ? (FREE_SHIP.equals(c.type) ? "SHIPPING" : "GOODS") : str(o, "discount_scope");
                c.claimEnabled = o.has("claim_enabled") && !o.get("claim_enabled").isJsonNull() && o.get("claim_enabled").getAsBoolean(); c.rewardOnly = o.has("reward_only") && !o.get("reward_only").isJsonNull() && o.get("reward_only").getAsBoolean();
                c.claimLimit = intOr0(o, "claim_limit"); c.claimedCount = intOr0(o, "claimed_count"); c.perUserClaimLimit = intOr0(o, "per_user_claim_limit");
                c.deletable = c.usedCount == 0 && c.claimedCount == 0 && !c.rewardOnly;
                for (JsonElement x : CACHE.get("user_vouchers")) if (intOr0(x.getAsJsonObject(), "coupon_id") == c.id) c.deletable = false;
                for (JsonElement x : CACHE.get("voucher_reward_rules")) if (intOr0(x.getAsJsonObject(), "coupon_id") == c.id) c.deletable = false;
                for (JsonElement x : CACHE.get("orders")) if (intOr0(x.getAsJsonObject(), "coupon_id") == c.id) c.deletable = false;
                c.enabled = ACTIVE.equals(str(o, "status")); c.status = str(o, "status");
                if (c.enabled) { Date today = Date.valueOf(java.time.LocalDate.now()); if (c.endDate != null && c.endDate.before(today)) c.status = "EXPIRED"; else if (c.startDate != null && c.startDate.after(today)) c.status = "UPCOMING"; }
                JsonObject ca = c.categoryId == null ? null : cats.get(c.categoryId);
                JsonObject br = c.brandId == null ? null : brands.get(c.brandId);
                c.categoryName = ca == null ? null : str(ca, "category_name");
                c.brandName = br == null ? null : str(br, "brand_name");
                JsonObject sr = c.seriesId == null ? null : series.get(c.seriesId);
                c.seriesName = sr == null ? null : str(sr, "series_name");
                list.add(c);
            }
            list.sort((a, b) -> Integer.compare(b.id, a.id));
        } catch (Exception e) { e.printStackTrace(); }
        return list;
    }

    public CouponRow findCoupon(int id) {
        for (CouponRow c : listCoupons()) if (c.id == id) return c;
        return null;
    }

    /** Tạo/cập nhật mã. id = 0 -> tạo mới. Trả về null nếu OK, ngược lại là lỗi. */
    public String saveCoupon(int id, String code, String name, String type, String valueS, String minS, String startS, String endS, String limitS, String perUserS, String maxS, String catS, String brandS, String seriesS) { return saveCoupon(id,code,name,type,valueS,minS,startS,endS,limitS,perUserS,maxS,catS,brandS,seriesS,FREE_SHIP.equals(type)?"SHIPPING":"GOODS",false,"0","0"); }

    public String saveCoupon(int id, String code, String name, String type, String valueS, String minS, String startS, String endS, String limitS, String perUserS, String maxS, String catS, String brandS, String seriesS, String scopeS, boolean claimEnabled, String claimLimitS, String perUserClaimS) { return saveCoupon(id,code,name,type,valueS,minS,"0",startS,endS,limitS,perUserS,maxS,catS,brandS,seriesS,scopeS,claimEnabled,claimLimitS,perUserClaimS); }

    public String saveCoupon(int id, String code, String name, String type, String valueS, String minS, String maxOrderS, String startS, String endS, String limitS, String perUserS, String maxS, String catS, String brandS, String seriesS, String scopeS, boolean claimEnabled, String claimLimitS, String perUserClaimS) {
        try {
            name = name == null ? "" : name.trim();
            if (name.isEmpty() || name.length() > 150) return "Tên mã không được để trống (tối đa 150 ký tự)!";
            if (!PERCENT.equals(type) && !FIXED.equals(type) && !FREE_SHIP.equals(type)) return "Loại giảm giá không hợp lệ!";
            String scope = FREE_SHIP.equals(type) ? "SHIPPING" : (blank(scopeS) ? "GOODS" : scopeS.trim().toUpperCase()); if (!java.util.Arrays.asList("GOODS","SHIPPING","BOTH").contains(scope)) return "Phạm vi ưu đãi không hợp lệ!";
            BigDecimal value = FREE_SHIP.equals(type) && blank(valueS) ? BigDecimal.ZERO : new BigDecimal(valueS.trim());
            if (!FREE_SHIP.equals(type) && value.signum() <= 0) return "Giá trị giảm phải lớn hơn 0!";
            if (PERCENT.equals(type) && value.compareTo(BigDecimal.valueOf(100)) > 0) return "Giảm theo % không được vượt quá 100!";
            BigDecimal min = blank(minS) ? BigDecimal.ZERO : new BigDecimal(minS.trim());
            BigDecimal maxOrder = blank(maxOrderS) ? BigDecimal.ZERO : new BigDecimal(maxOrderS.trim());
            if(min.signum()<0)return "Đơn tối thiểu không được là số âm!";
            if(maxOrder.signum()<0)return "Đơn tối đa không được là số âm!";
            BigDecimal max = blank(maxS) ? BigDecimal.ZERO : new BigDecimal(maxS.trim());
            int limit = blank(limitS) ? 0 : Integer.parseInt(limitS.trim()), perUser = blank(perUserS) ? 0 : Integer.parseInt(perUserS.trim()); int claimLimit = blank(claimLimitS) ? 0 : Integer.parseInt(claimLimitS.trim()), perUserClaim = blank(perUserClaimS) ? 0 : Integer.parseInt(perUserClaimS.trim());
            if (min.signum() < 0 || max.signum() < 0 || limit < 0 || perUser < 0 || claimLimit < 0 || perUserClaim < 0) return "Các giá trị không được âm!";
            if (limit <= 0 || perUser <= 0) return "Tổng lượt và lượt/khách phải lớn hơn 0; không dùng 0 để tạo mã không giới hạn.";
            if (PERCENT.equals(type) && max.signum() <= 0) return "Mã giảm theo phần trăm bắt buộc phải có mức giảm tối đa lớn hơn 0.";
            if (claimEnabled && (claimLimit <= 0 || perUserClaim <= 0)) return "Voucher phát hành phải có giới hạn lượt nhận và lượt nhận mỗi khách lớn hơn 0.";
            if (blank(startS) || blank(endS)) return "Vui lòng nhập ngày bắt đầu và ngày kết thúc.";
            Date start = Date.valueOf(startS.trim()), end = Date.valueOf(endS.trim());
            Date today = Date.valueOf(java.time.LocalDate.now());
            if (start.before(today)) return "Ngày bắt đầu không được ở trong quá khứ.";
            if (end.before(start)) return "Ngày kết thúc phải sau hoặc bằng ngày bắt đầu!";
            Integer cat = blank(catS) ? null : Integer.valueOf(catS.trim()), brand = blank(brandS) ? null : Integer.valueOf(brandS.trim()),
                    series = blank(seriesS) ? null : Integer.valueOf(seriesS.trim());

            try (JsonUnitOfWork uow = JsonUnitOfWork.begin()) {
                final String fkMsg = "Không lưu được mã giảm giá (kiểm tra danh mục/thương hiệu có tồn tại)!";
                if (cat != null && uow.find("categories", "category_id", cat) == null) return fkMsg;
                if (brand != null && uow.find("brands", "brand_id", brand) == null) return fkMsg;
                if (series != null) {
                    JsonObject seriesRow = uow.find("product_series", "series_id", series);
                    if (seriesRow == null || (brand != null && intOr0(seriesRow, "brand_id") != brand))
                        return "Dòng sản phẩm không thuộc thương hiệu đã chọn.";
                }
                JsonObject row;
                if (id == 0) {
                    code = code == null ? "" : code.trim().toUpperCase();
                    if (!code.matches("[A-Z0-9_-]{3,30}")) return "Mã chỉ gồm chữ/số/gạch (3-30 ký tự)!";
                    if (couponByCode(uow.table("coupons"), code) != null) return "Mã \"" + code + "\" đã tồn tại!";
                    row = new JsonObject();
                    row.addProperty("code", code);
                } else {
                    row = uow.find("coupons", "coupon_id", id);
                    if (row == null) return "Không tìm thấy mã giảm giá!";
                }
                row.addProperty("coupon_name", name);
                row.addProperty("discount_type", type);
                row.addProperty("discount_value", value);
                row.addProperty("min_order_value", min);
                row.addProperty("max_order_value", maxOrder);
                row.addProperty("start_date", dateStr(start));
                row.addProperty("end_date", dateStr(end));
                row.addProperty("usage_limit", limit);
                row.addProperty("per_user_limit", perUser);
                if (id == 0) row.addProperty("used_count", 0);
                row.addProperty("max_discount_amount", max);
                row.addProperty("discount_scope", scope); row.addProperty("claim_enabled", claimEnabled); row.addProperty("claim_limit", claimLimit); row.addProperty("per_user_claim_limit", perUserClaim); if (id == 0) row.addProperty("claimed_count", 0);
                putInt(row, "applicable_category_id", cat);
                putInt(row, "applicable_brand_id", brand);
                putInt(row, "applicable_series_id", series);
                if (id == 0) {
                    row.addProperty("status", ACTIVE);
                    uow.insert("coupons", "coupon_id", row);
                }
                uow.commit("Coupon " + (id == 0 ? "create" : "update " + id));
            }
            return null;
        } catch (java.time.DateTimeException | NullPointerException | IllegalArgumentException e) {
            return "Dữ liệu nhập không hợp lệ (số hoặc ngày sai định dạng)!";
        } catch (Exception e) { e.printStackTrace(); return "Không lưu được mã giảm giá (kiểm tra danh mục/thương hiệu có tồn tại)!"; }
    }

    /** Bật/tắt mã (không xóa cứng để giữ lịch sử đơn). */
    public String deleteCoupon(int id) {
        try (JsonUnitOfWork uow = JsonUnitOfWork.begin()) {
            JsonObject coupon=uow.find("coupons","coupon_id",id);if(coupon==null)return "Không tìm thấy mã giảm giá.";
            if(intOr0(coupon,"used_count")>0||intOr0(coupon,"claimed_count")>0)return "Mã đã được sử dụng/nhận; hãy Tắt thay vì xóa để giữ lịch sử.";
            for(JsonElement e:uow.table("user_vouchers"))if(intOr0(e.getAsJsonObject(),"coupon_id")==id)return "Mã đã phát hành voucher cho khách hàng; không thể xóa.";
            for(JsonElement e:uow.table("voucher_reward_rules"))if(intOr0(e.getAsJsonObject(),"coupon_id")==id)return "Mã đang được quy tắc thưởng tham chiếu; hãy tắt/xóa quy tắc trước.";
            for(JsonElement e:uow.table("orders"))if(intOr0(e.getAsJsonObject(),"coupon_id")==id)return "Mã đã gắn với đơn hàng; không thể xóa để bảo toàn khóa ngoại.";
            int removed=uow.removeIf("coupons",o->intOr0(o,"coupon_id")==id);
            if(removed==0)return "Không tìm thấy mã giảm giá.";
            uow.commit("Delete unused coupon "+id);return null;
        } catch(Exception e){e.printStackTrace();return "Không thể xóa mã giảm giá."; }
    }

    public boolean toggleCoupon(int id) { return toggle("coupons", "coupon_id", id); }

    /** UC 248: lịch sử các đơn đã dùng mã. */
    public List<UsageRow> couponUsage(int couponId) {
        List<UsageRow> list = new ArrayList<>();
        try {
            Map<Integer, JsonObject> users = byId(CACHE.get("users"), "user_id");
            List<JsonObject> orders = new ArrayList<>();
            for (JsonElement e : CACHE.get("orders")) {
                JsonObject o = e.getAsJsonObject();
                Integer cid = intOrNull(o, "coupon_id");
                if (cid != null && cid == couponId) orders.add(o);
            }
            orders.sort((a, b) -> String.valueOf(str(b, "created_at")).compareTo(String.valueOf(str(a, "created_at"))));
            for (JsonObject o : orders) {
                UsageRow u = new UsageRow();
                u.orderCode = str(o, "order_code");
                JsonObject usr = users.get(intOr0(o, "user_id"));
                u.customerName = usr == null ? null : str(usr, "full_name");
                u.discount = decOr0(o, "discount_amount").doubleValue();
                u.usedAt = sqlTs(o, "created_at");
                u.orderStatus = str(o, "order_status");
                list.add(u);
            }
        } catch (Exception e) { e.printStackTrace(); }
        return list;
    }

    private boolean toggle(String table, String idCol, int id) {
        try (JsonUnitOfWork uow = JsonUnitOfWork.begin()) {
            JsonObject row = uow.find(table, idCol, id);
            if (row == null) return false;
            row.addProperty("status", ACTIVE.equals(str(row, "status")) ? INACTIVE : ACTIVE);
            uow.commit("Toggle " + table + " " + id);
            return true;
        } catch (Exception e) { e.printStackTrace(); return false; }
    }

    // =====================================================================
    // KHUYẾN MÃI THEO LINH KIỆN / DANH MỤC / THƯƠNG HIỆU (UC 241-242, 249)
    // =====================================================================

    public List<PromoRow> listPromotions(boolean onlyRunning) {
        List<PromoRow> list = new ArrayList<>();
        try {
            Map<Integer, JsonObject> parts = byId(CACHE.get("parts"), "part_id");
            Map<Integer, JsonObject> cats = byId(CACHE.get("categories"), "category_id");
            Map<Integer, JsonObject> brands = byId(CACHE.get("brands"), "brand_id");
            for (JsonElement e : CACHE.get("promotions")) {
                JsonObject o = e.getAsJsonObject();
                if (onlyRunning && !(ACTIVE.equals(str(o, "status")) && running(o))) continue;
                PromoRow p = new PromoRow();
                Integer tp = intOrNull(o, "target_part_id"), tc = intOrNull(o, "target_category_id"), tb = intOrNull(o, "target_brand_id");
                JsonObject pr = tp == null ? null : parts.get(tp), cr = tc == null ? null : cats.get(tc), br = tb == null ? null : brands.get(tb);
                String partName = pr == null ? null : str(pr, "part_name");
                String catName = cr == null ? null : str(cr, "category_name");
                String brandName = br == null ? null : str(br, "brand_name");
                p.id = intOr0(o, "promotion_id"); p.name = str(o, "promotion_name");
                String targetKind = blank(str(o,"target_kind")) ? (partName != null ? "PART" : catName != null ? "CATEGORY" : "BRAND") : str(o,"target_kind"); p.targetKind=targetKind; p.targetId=tp!=null?tp:tc!=null?tc:tb; p.type = "ALL".equals(targetKind) ? "To\u00e0n \u0111\u01a1n" : partName != null ? "Linh ki\u1ec7n" : catName != null ? "Danh m\u1ee5c" : "Th\u01b0\u01a1ng hi\u1ec7u";
                p.discountType = str(o, "discount_type");
                p.value = decOr0(o, "discount_value").doubleValue(); p.minOrder = decOr0(o, "min_order_value").doubleValue(); p.maxOrder = decOr0(o, "max_order_value").doubleValue();
                p.startDate = sqlDate(o, "start_date"); p.endDate = sqlDate(o, "end_date");
                p.enabled = ACTIVE.equals(str(o, "status")); p.status = str(o, "status"); if (p.enabled) { Date today = Date.valueOf(java.time.LocalDate.now()); if (p.endDate != null && p.endDate.before(today)) p.status = "EXPIRED"; else if (p.startDate != null && p.startDate.after(today)) p.status = "UPCOMING"; } p.discountScope = blank(str(o,"discount_scope")) ? "GOODS" : str(o,"discount_scope");
                p.targetName = "ALL".equals(targetKind) ? "M\u1ecdi s\u1ea3n ph\u1ea9m / to\u00e0n \u0111\u01a1n h\u00e0ng" : partName != null ? partName : catName != null ? catName : brandName;
                list.add(p);
            }
            list.sort((a, b) -> Integer.compare(b.id, a.id));
        } catch (Exception e) { e.printStackTrace(); }
        return list;
    }

    /** Card price preview: choose the lowest eligible automatic promotion or coupon price per product. */
    public List<DiscountedPart> discountedParts(int limit) { return discountedParts(limit, 0); }

    /** Preview only public coupons for guests and only owned/available voucher instances for signed-in customers. */
    public List<DiscountedPart> discountedParts(int limit, int userId) {
        List<DiscountedPart> list = new ArrayList<>();
        try {
            long now = System.currentTimeMillis();
            List<JsonObject> runningPromotions = new ArrayList<>();
            for (JsonElement e : CACHE.get("promotions")) {
                if (!e.isJsonObject()) continue;
                JsonObject p = e.getAsJsonObject();
                if (ACTIVE.equals(str(p, "status")) && running(p)) runningPromotions.add(p);
            }
            Map<Integer,String> ownedVoucherCodes = new HashMap<>();
            if (userId > 0) for (JsonElement ve : JsonTableAccess.rows("user_vouchers")) {
                if (!ve.isJsonObject()) continue; JsonObject v=ve.getAsJsonObject();
                if (intOr0(v,"user_id")!=userId || !"AVAILABLE".equals(str(v,"status"))) continue;
                Date expiry=sqlDate(v,"expires_at"); if(expiry!=null&&expiry.before(Date.valueOf(LocalDate.now()))) continue;
                ownedVoucherCodes.putIfAbsent(intOr0(v,"coupon_id"),str(v,"voucher_code"));
            }
            List<JsonObject> availableCoupons = new ArrayList<>();
            for (JsonElement e : CACHE.get("coupons")) {
                if (!e.isJsonObject()) continue;
                JsonObject c = e.getAsJsonObject();
                if (!ACTIVE.equals(str(c, "status"))) continue;
                boolean claimEnabled=c.has("claim_enabled")&&!c.get("claim_enabled").isJsonNull()&&c.get("claim_enabled").getAsBoolean();
                boolean rewardOnly=c.has("reward_only")&&!c.get("reward_only").isJsonNull()&&c.get("reward_only").getAsBoolean();
                if ((claimEnabled || rewardOnly) && !ownedVoucherCodes.containsKey(intOr0(c,"coupon_id"))) continue;
                Date start = sqlDate(c, "start_date"), end = sqlDate(c, "end_date");
                if (start != null && start.getTime() > now) continue;
                if (end != null && end.getTime() + 86400000L <= now) continue;
                int usageLimit = intOr0(c, "usage_limit"), usedCount = intOr0(c, "used_count");
                if (usageLimit > 0 && usedCount >= usageLimit) continue;
                if (FREE_SHIP.equals(str(c, "discount_type"))) continue;
                availableCoupons.add(c);
            }

            List<JsonObject> activeParts = new ArrayList<>();
            for (JsonElement e : CACHE.get("parts")) {
                if (e.isJsonObject() && ACTIVE.equals(str(e.getAsJsonObject(), "status"))) activeParts.add(e.getAsJsonObject());
            }
            for (JsonObject pt : activeParts) {
                Integer pid = intOrNull(pt, "part_id");
                if (pid == null) continue;
                BigDecimal basePrice = decOr0(pt, "base_price");
                BigDecimal listedSale = dec(pt, "sale_price");
                BigDecimal price = listedSale != null && listedSale.signum() > 0 && listedSale.compareTo(basePrice) < 0
                        ? listedSale : basePrice;
                if (price.signum() <= 0) continue;
                Integer categoryId = intOrNull(pt, "category_id");
                Integer brandId = intOrNull(pt, "brand_id");
                Integer seriesId = intOrNull(pt, "series_id");
                DiscountedPart best = null;

                for (JsonObject p : runningPromotions) {
                    Integer targetPart = intOrNull(p, "target_part_id");
                    Integer targetCategory = intOrNull(p, "target_category_id");
                    Integer targetBrand = intOrNull(p, "target_brand_id");
                    boolean matches = "ALL".equals(str(p,"target_kind")) || (targetPart != null && targetPart.equals(pid))
                            || (targetCategory != null && targetCategory.equals(categoryId))
                            || (targetBrand != null && targetBrand.equals(brandId));
                    String promoScope = blank(str(p,"discount_scope")) ? "GOODS" : str(p,"discount_scope"); if (!matches || "SHIPPING".equals(promoScope) || decOr0(p,"min_order_value").signum() > 0) continue;
                    BigDecimal discount = discountOf(str(p, "discount_type"), decOr0(p, "discount_value"), price, null);
                    best = lowerCardPrice(best, pid, str(pt, "part_name"), price, discount,
                            str(p, "promotion_name"), "PROMOTION", null);
                }

                BigDecimal automaticPrice = best == null ? price : BigDecimal.valueOf(best.salePrice);
                for (JsonObject c : availableCoupons) {
                    Integer targetCategory = intOrNull(c, "applicable_category_id");
                    Integer targetBrand = intOrNull(c, "applicable_brand_id");
                    Integer targetSeries = intOrNull(c, "applicable_series_id");
                    if ((targetCategory != null && !targetCategory.equals(categoryId))
                            || (targetBrand != null && !targetBrand.equals(brandId))
                            || (targetSeries != null && !targetSeries.equals(seriesId))) continue;
                    // Checkout checks minimum order against the listed cart subtotal, then applies coupon after automatic promotions.
                    if (price.compareTo(decOr0(c, "min_order_value")) < 0) continue;
                    BigDecimal discount = discountOf(str(c, "discount_type"), decOr0(c, "discount_value"),
                            automaticPrice, decOr0(c, "max_discount_amount"));
                    String eligibleCode=ownedVoucherCodes.getOrDefault(intOr0(c,"coupon_id"),str(c,"code"));
                    best = lowerCardPrice(best, pid, str(pt, "part_name"), automaticPrice, discount,
                            str(c, "coupon_name"), "COUPON", eligibleCode);
                }

                if (best != null && best.salePrice < best.price) {
                    list.add(best);
                    if (list.size() >= limit) return list;
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return list;
    }

    private DiscountedPart lowerCardPrice(DiscountedPart current, int partId, String partName,
            BigDecimal listedPrice, BigDecimal discount, String label, String kind, String code) {
        BigDecimal candidatePrice = listedPrice.subtract(discount).max(BigDecimal.ZERO);
        if (discount.signum() <= 0 || candidatePrice.compareTo(listedPrice) >= 0) return current;
        if (current != null && BigDecimal.valueOf(current.salePrice).compareTo(candidatePrice) <= 0) return current;
        DiscountedPart result = new DiscountedPart();
        result.partId = partId;
        result.partName = partName;
        result.promotionName = label;
        result.discountKind = kind;
        result.discountCode = code;
        result.price = listedPrice.doubleValue();
        result.salePrice = candidatePrice.doubleValue();
        result.discountPercent = listedPrice.signum() > 0
                ? discount.multiply(BigDecimal.valueOf(100)).divide(listedPrice, 2, RoundingMode.HALF_UP).doubleValue() : 0d;
        return result;
    }

    public String savePromotion(String name, String targetKind, String targetIdS, String type, String valueS, String minS, String startS, String endS, int adminId) { return savePromotion(name,targetKind,targetIdS,type,valueS,minS,startS,endS,adminId,"GOODS"); }

    public String savePromotion(String name, String targetKind, String targetIdS, String type, String valueS, String minS, String startS, String endS, int adminId, String scopeS) { return savePromotion(0,name,targetKind,targetIdS,type,valueS,minS,"0",startS,endS,adminId,scopeS); }

    public String savePromotion(int promotionId,String name, String targetKind, String targetIdS, String type, String valueS, String minS, String startS, String endS, int adminId, String scopeS) { return savePromotion(promotionId,name,targetKind,targetIdS,type,valueS,minS,"0",startS,endS,adminId,scopeS); }

    public String savePromotion(int promotionId,String name, String targetKind, String targetIdS, String type, String valueS, String minS, String maxOrderS, String startS, String endS, int adminId, String scopeS) {
        try {
            name = name == null ? "" : name.trim();
            if (name.isEmpty() || name.length() > 150) return "Tên khuyến mãi không được để trống (tối đa 150 ký tự)!";
            if (!PERCENT.equals(type) && !FIXED.equals(type)) return "Loại giảm giá không hợp lệ!";
            String scope = blank(scopeS) ? "GOODS" : scopeS.trim().toUpperCase(); if (!java.util.Arrays.asList("GOODS","SHIPPING","BOTH").contains(scope)) return "Phạm vi ưu đãi không hợp lệ!";

            BigDecimal value = new BigDecimal(valueS.trim());
            if (value.signum() <= 0) return "Giá trị giảm phải lớn hơn 0!";
            if (PERCENT.equals(type) && value.compareTo(BigDecimal.valueOf(100)) > 0) return "Giảm theo % không được vượt quá 100!";
            BigDecimal min = blank(minS) ? BigDecimal.ZERO : new BigDecimal(minS.trim());
            BigDecimal maxOrder = blank(maxOrderS) ? BigDecimal.ZERO : new BigDecimal(maxOrderS.trim());
            if(min.signum()<0)return "Đơn tối thiểu không được là số âm!";
            if(maxOrder.signum()<0)return "Đơn tối đa không được là số âm!";
            String kind = targetKind == null ? "" : targetKind.trim().toUpperCase(Locale.ROOT);
            if(!"ALL".equals(kind)&&blank(targetIdS))return "Vui lòng chọn danh mục, thương hiệu hoặc linh kiện áp dụng!";
            Integer target = "ALL".equals(kind) ? null : Integer.valueOf(targetIdS.trim());
            if(target!=null&&target<=0)return "Đối tượng khuyến mãi không hợp lệ!";
            String col = null, table = null, idCol = null;
            switch (kind) {
                case "ALL": break;
                case "PART": col = "target_part_id"; table = "parts"; idCol = "part_id"; break;
                case "CATEGORY": col = "target_category_id"; table = "categories"; idCol = "category_id"; break;
                case "BRAND": col = "target_brand_id"; table = "brands"; idCol = "brand_id"; break;
                default: return "\u0110\u1ed1i t\u01b0\u1ee3ng khuy\u1ebfn m\u00e3i kh\u00f4ng h\u1ee3p l\u1ec7!";
            }
            if (blank(startS) || blank(endS)) return "Vui lòng nhập ngày bắt đầu và ngày kết thúc.";
            Date start = Date.valueOf(startS.trim()), end = Date.valueOf(endS.trim());
            if (start.before(Date.valueOf(java.time.LocalDate.now()))) return "Ngày bắt đầu không được ở trong quá khứ.";
            if (end.before(start)) return "Ngày kết thúc phải sau hoặc bằng ngày bắt đầu!";
            try (JsonUnitOfWork uow = JsonUnitOfWork.begin()) {
                if (target != null && uow.find(table, idCol, target) == null) {
                    return "Không lưu được khuyến mãi (kiểm tra mã linh kiện/danh mục/thương hiệu có tồn tại)!";
                }
                JsonObject row;
                if(promotionId>0){row=uow.find("promotions","promotion_id",promotionId);if(row==null)return "Không tìm thấy khuyến mãi cần sửa.";}
                else {row=new JsonObject();row.addProperty("created_by",adminId);row.addProperty("created_at",LocalDateTime.now().toString());row.addProperty("status",ACTIVE);}
                row.addProperty("promotion_name", name);
                row.addProperty("promotion_type", PROMO_DISCOUNT); row.addProperty("target_kind", kind);
                row.addProperty("discount_type", type);
                row.addProperty("discount_value", value);
                row.addProperty("discount_value", value);
                row.addProperty("discount_scope", scope);
                row.addProperty("min_order_value", min);
                row.addProperty("max_order_value", maxOrder);
                putInt(row, "target_part_id", "target_part_id".equals(col) ? target : null);
                putInt(row, "target_category_id", "target_category_id".equals(col) ? target : null);
                putInt(row, "target_brand_id", "target_brand_id".equals(col) ? target : null);
                row.addProperty("start_date", dateStr(start));
                row.addProperty("end_date", dateStr(end));
                if(promotionId==0)uow.insert("promotions", "promotion_id", row);
                uow.commit(promotionId>0?"Promotion update":"Promotion create");
            }
            return null;
        } catch (java.time.DateTimeException | NullPointerException | IllegalArgumentException e) {
            return "Dữ liệu nhập không hợp lệ!";
        } catch (Exception e) { e.printStackTrace(); return "Không lưu được khuyến mãi (kiểm tra mã linh kiện/danh mục/thương hiệu có tồn tại)!"; }
    }

    public String deletePromotion(int id){try(JsonUnitOfWork uow=JsonUnitOfWork.begin()){if(uow.find("promotions","promotion_id",id)==null)return "Không tìm thấy khuyến mãi.";for(JsonElement e:uow.table("orders"))if(intOr0(e.getAsJsonObject(),"promotion_id")==id)return "Khuyến mãi đã gắn với đơn hàng; không thể xóa để bảo toàn lịch sử.";int n=uow.removeIf("promotions",o->intOr0(o,"promotion_id")==id);if(n==0)return "Không tìm thấy khuyến mãi.";uow.commit("Delete unused promotion "+id);return null;}catch(Exception e){e.printStackTrace();return "Không thể xóa khuyến mãi.";}}
    public boolean togglePromotion(int id) { return toggle("promotions", "promotion_id", id); }

    // =====================================================================
    // COMBO / ƯU ĐÃI TRỌN BỘ PC (UC 243-244)
    // =====================================================================

    public List<ComboRow> listCombos() {
        List<ComboRow> list = new ArrayList<>();
        try {
            for (JsonElement e : CACHE.get("combo_promotions")) {
                JsonObject o = e.getAsJsonObject();
                ComboRow c = new ComboRow();
                c.id = intOr0(o, "combo_id"); c.name = str(o, "combo_name"); c.percent = decOr0(o, "discount_percentage").doubleValue();
                c.minParts = intOr0(o, "min_parts_count"); c.type = str(o, "combo_type"); c.requiredCategoryIds=str(o,"required_category_ids"); c.enabled = ACTIVE.equals(str(o, "status")); c.status = str(o, "status"); c.discountScope = blank(str(o,"discount_scope")) ? "GOODS" : str(o,"discount_scope");
                c.startDate = sqlDate(o, "start_date"); c.endDate = sqlDate(o, "end_date");
                if (c.enabled) { Date today = Date.valueOf(java.time.LocalDate.now()); if (c.endDate != null && c.endDate.before(today)) c.status = "EXPIRED"; else if (c.startDate != null && c.startDate.after(today)) c.status = "UPCOMING"; }
                list.add(c);
            }
            list.sort((a, b) -> Integer.compare(b.id, a.id));
        } catch (Exception e) { e.printStackTrace(); }
        return list;
    }

    public String saveCombo(String name, String type, String percentS, String minPartsS, String startS, String endS) { return saveCombo(name,type,percentS,minPartsS,startS,endS,"GOODS",""); }

    public String saveCombo(String name, String type, String percentS, String minPartsS, String startS, String endS, String scopeS) { return saveCombo(name,type,percentS,minPartsS,startS,endS,scopeS,""); }

    public String saveCombo(String name, String type, String percentS, String minPartsS, String startS, String endS, String scopeS, String requiredCategoryIdsS) { return saveCombo(0,name,type,percentS,minPartsS,startS,endS,scopeS,requiredCategoryIdsS); }

    public String saveCombo(int comboId,String name, String type, String percentS, String minPartsS, String startS, String endS, String scopeS, String requiredCategoryIdsS) {
        try {
            name = name == null ? "" : name.trim();
            if (name.isEmpty() || name.length() > 150) return "Tên combo không được để trống (tối đa 150 ký tự)!";
            if (!COMBO_FULL_PC.equals(type) && !COMBO_PARTS.equals(type)) return "Loại combo không hợp lệ!";
            String scope = blank(scopeS) ? "GOODS" : scopeS.trim().toUpperCase(Locale.ROOT); if (!java.util.Arrays.asList("GOODS","SHIPPING","BOTH").contains(scope)) return "Phạm vi ưu đãi không hợp lệ!";
            BigDecimal pct = new BigDecimal(percentS.trim());
            if (pct.signum() <= 0 || pct.compareTo(BigDecimal.valueOf(100)) > 0) return "Phần trăm giảm phải từ 0 đến 100!";
            int minParts = Integer.parseInt(minPartsS.trim());
            if (minParts < 2) return "Combo cần tối thiểu 2 linh kiện!";
            if (blank(startS) || blank(endS)) return "Vui lòng nhập ngày bắt đầu và ngày kết thúc.";
            Date start = Date.valueOf(startS.trim()), end = Date.valueOf(endS.trim());
            if (start.before(Date.valueOf(java.time.LocalDate.now()))) return "Ngày bắt đầu không được ở trong quá khứ.";
            if (end.before(start)) return "Ngày kết thúc phải sau hoặc bằng ngày bắt đầu!";
            Set<Integer> requiredCategories = new java.util.LinkedHashSet<>();
            if (!blank(requiredCategoryIdsS)) {
                for (String rawId : requiredCategoryIdsS.split(",")) {
                    int categoryId = Integer.parseInt(rawId.trim());
                    if (categoryId <= 0) return "Danh mục bắt buộc của combo không hợp lệ!";
                    requiredCategories.add(categoryId);
                }
            }
            if (COMBO_FULL_PC.equals(type) && requiredCategories.isEmpty()) requiredCategories.addAll(java.util.Arrays.asList(1,2,3,4,5,7,8));
            int minimumRequired = Math.max(2, requiredCategories.size());
            if (minParts < minimumRequired) return "Số linh kiện tối thiểu không được nhỏ hơn số danh mục bắt buộc đã chọn (" + minimumRequired + ")!";
            try (JsonUnitOfWork uow = JsonUnitOfWork.begin()) {
                for(Integer categoryId:requiredCategories) if(uow.find("categories","category_id",categoryId)==null)return "Danh m\u1ee5c b\u1eaft bu\u1ed9c c\u1ee7a combo kh\u00f4ng t\u1ed3n t\u1ea1i!";
                JsonObject row;
                if(comboId>0){row=uow.find("combo_promotions","combo_id",comboId);if(row==null)return "Không tìm thấy combo cần sửa.";}
                else {row=new JsonObject();row.addProperty("status",ACTIVE);}
                row.addProperty("combo_name", name);
                row.addProperty("discount_percentage", pct); row.addProperty("discount_scope", scope);
                row.addProperty("min_parts_count", minParts);
                row.addProperty("combo_type", type);
                row.addProperty("required_category_ids", requiredCategories.stream().map(String::valueOf).collect(java.util.stream.Collectors.joining(",")));
                row.addProperty("start_date", dateStr(start));
                row.addProperty("end_date", dateStr(end));
                if(comboId==0)uow.insert("combo_promotions", "combo_id", row);
                uow.commit(comboId>0?"Combo update":"Combo create");
            }
            return null;
        } catch (java.time.DateTimeException | NullPointerException | IllegalArgumentException e) {
            return "Dữ liệu nhập không hợp lệ!";
        } catch (Exception e) { e.printStackTrace(); return "Không lưu được combo!"; }
    }

    public String deleteCombo(int id){try(JsonUnitOfWork uow=JsonUnitOfWork.begin()){if(uow.find("combo_promotions","combo_id",id)==null)return "Không tìm thấy combo.";for(JsonElement e:uow.table("orders"))if(intOr0(e.getAsJsonObject(),"combo_id")==id)return "Combo đã gắn với đơn hàng; không thể xóa để bảo toàn lịch sử.";int n=uow.removeIf("combo_promotions",o->intOr0(o,"combo_id")==id);if(n==0)return "Không tìm thấy combo.";uow.commit("Delete unused combo "+id);return null;}catch(Exception e){e.printStackTrace();return "Không thể xóa combo.";}}
    public boolean toggleCombo(int id) { return toggle("combo_promotions", "combo_id", id); }

    // =====================================================================
    // THÔNG BÁO KHUYẾN MÃI HÀNG LOẠT (UC 250)
    // =====================================================================

    /** Chỉ trả về các tài khoản QA customer đã được đánh dấu rõ trong email; không đưa nhân viên vào danh sách. */
    public List<Map<String,Object>> listQaRecipients() {
        List<Map<String,Object>> result = new ArrayList<>();
        try {
            for (JsonElement e : CACHE.get("users")) {
                JsonObject u = e.getAsJsonObject();
                String email = str(u, "email");
                String normalized = email == null ? "" : email.toLowerCase(java.util.Locale.ROOT);
                boolean qaCustomer = normalized.contains("qa.customer") || normalized.contains("gearzoneqa");
                if (!ACTIVE.equals(str(u, "status")) || !qaCustomer) continue;
                Map<String,Object> item = new HashMap<>();
                item.put("userId", intOr0(u, "user_id"));
                item.put("fullName", str(u, "full_name"));
                item.put("email", email);
                result.add(item);
            }
            result.sort((a,b) -> Integer.compare((Integer)a.get("userId"), (Integer)b.get("userId")));
        } catch (Exception e) { e.printStackTrace(); }
        return result;
    }

    /** Gửi riêng thông báo IN-APP tới đúng một tài khoản QA customer; tuyệt đối không gửi email/broadcast. */
    public int broadcastToQaUser(String title, String content, int userId) {
        if (blank(title) || blank(content)) return -1;
        if (title.length() > 150) title = title.substring(0,150);
        try {
            JsonObject target = null;
            for (JsonElement e : CACHE.get("users")) {
                JsonObject u = e.getAsJsonObject();
                if (intOr0(u,"user_id") == userId) { target = u; break; }
            }
            if (target == null || !ACTIVE.equals(str(target,"status"))) return -2;
            String email = str(target,"email");
            String normalized = email == null ? "" : email.toLowerCase(java.util.Locale.ROOT);
            if (!(normalized.contains("qa.customer") || normalized.contains("gearzoneqa"))) return -2;
            return new NotificationService().notifyPromotion(userId,title.trim(),content.trim(),UUID.randomUUID().toString()) ? 1 : 0;
        } catch (Exception e) { e.printStackTrace(); return 0; }
    }

    /** Gửi thông báo trong ứng dụng + email (nếu có SMTP) cho mọi khách hàng ACTIVE (bỏ qua nhân viên). Trả về số người đã gửi, -1 nếu thiếu nội dung. */
    public int broadcast(String title, String content) {
        if (blank(title) || blank(content)) return -1;
        if (title.length() > 150) title = title.substring(0, 150);
        NotificationService ns = new NotificationService();
        List<String[]> targets = new ArrayList<>();
        try {
            Map<Integer, JsonObject> roles = byId(CACHE.get("roles"), "role_id");
            Set<Integer> staff = new HashSet<>();
            for (JsonElement e : CACHE.get("user_roles")) {
                JsonObject ur = e.getAsJsonObject();
                JsonObject role = roles.get(intOr0(ur, "role_id"));
                String rc = role == null ? null : str(role, "role_code");
                if (rc != null && (rc.equals("ADMIN") || rc.equals("OWNER") || rc.equals("STAFF"))) staff.add(intOr0(ur, "user_id"));
            }
            for (JsonElement e : CACHE.get("users")) {
                JsonObject u = e.getAsJsonObject();
                if (!ACTIVE.equals(str(u, "status")) || staff.contains(intOr0(u, "user_id"))) continue;
                targets.add(new String[]{String.valueOf(intOr0(u, "user_id")), str(u, "email"), str(u, "full_name")});
            }
        } catch (Exception e) { e.printStackTrace(); return 0; }
        int sent = 0;
        String cleanTitle = title.trim();
        String cleanContent = content.trim();
        String broadcastId = UUID.randomUUID().toString();
        for (String[] t : targets) {
            int uid = Integer.parseInt(t[0]);
            if (ns.notifyPromotion(uid, cleanTitle, cleanContent, broadcastId)) {
                sent++;
                sendPromoEmailAsync(t[1], t[2], cleanTitle, cleanContent);
            }
        }
        return sent;
    }

    public List<BroadcastRow> broadcastHistory() {
        Map<String, BroadcastRow> grouped = new HashMap<>();
        try {
            for (JsonElement e : CACHE.get("notifications")) {
                if (!e.isJsonObject()) continue;
                JsonObject n = e.getAsJsonObject();
                if (!"PROMOTION".equals(str(n, "notification_type"))) continue;
                String id = str(n, "broadcast_id");
                if (blank(id)) continue;
                BroadcastRow row = grouped.get(id);
                if (row == null) {
                    row = new BroadcastRow();
                    row.id = id;
                    row.title = str(n, "title");
                    row.content = str(n, "content");
                    row.sentAt = str(n, "sent_at");
                    grouped.put(id, row);
                }
                row.recipientCount++;
                String sent = str(n, "sent_at");
                if (sent != null && (row.sentAt == null || sent.compareTo(row.sentAt) < 0)) row.sentAt = sent;
            }
        } catch (Exception e) { e.printStackTrace(); }
        List<BroadcastRow> result = new ArrayList<>(grouped.values());
        result.sort((a, b) -> String.valueOf(b.sentAt).compareTo(String.valueOf(a.sentAt)));
        return result;
    }

    public List<BroadcastRecipient> broadcastRecipients(String broadcastId) {
        List<BroadcastRecipient> result = new ArrayList<>();
        if (blank(broadcastId)) return result;
        try {
            Map<Integer, JsonObject> users = byId(CACHE.get("users"), "user_id");
            for (JsonElement e : CACHE.get("notifications")) {
                if (!e.isJsonObject()) continue;
                JsonObject n = e.getAsJsonObject();
                if (!"PROMOTION".equals(str(n, "notification_type"))
                        || !broadcastId.equals(str(n, "broadcast_id"))) continue;
                int userId = intOr0(n, "user_id");
                JsonObject user = users.get(userId);
                BroadcastRecipient recipient = new BroadcastRecipient();
                recipient.userId = userId;
                recipient.fullName = user == null ? null : str(user, "full_name");
                recipient.email = user == null ? null : str(user, "email");
                recipient.sentAt = str(n, "sent_at");
                result.add(recipient);
            }
        } catch (Exception e) { e.printStackTrace(); }
        result.sort((a, b) -> Integer.compare(a.userId, b.userId));
        return result;
    }
    private void sendPromoEmailAsync(String toEmail, String fullName, String title, String content) {
        if (toEmail == null || toEmail.trim().isEmpty()) return;
        String safeName = (fullName == null || fullName.trim().isEmpty()) ? "Khách hàng" : fullName.trim();
        String html = "<div style='font-family:Segoe UI,Arial,sans-serif;line-height:1.5'>"
                + "<p>Xin chào <b>" + escapeHtmlPromo(safeName) + "</b>,</p>"
                + "<h3>" + escapeHtmlPromo(title) + "</h3>"
                + "<p>" + escapeHtmlPromo(content) + "</p>"
                + "<p>Trân trọng,<br/>GearZone</p>"
                + "</div>";
        fourSome.util.EmailUtil.sendAsync(toEmail.trim(), "GearZone - " + title, html, true, null);
    }

    private static String escapeHtmlPromo(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;");
    }
}
