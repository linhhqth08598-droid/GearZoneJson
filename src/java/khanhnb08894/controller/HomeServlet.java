package khanhnb08894.controller;

import fourSome.model.Categories;
import fourSome.model.Parts;
import fourSome.util.JsonTableAccess;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@WebServlet(name = "HomeServlet", urlPatterns = {"/home"})
public class HomeServlet extends HttpServlet {

    public static class HomeCategoryRow {
        private final int categoryId;
        private final String categoryName;
        private final List<Parts> parts;
        public HomeCategoryRow(int categoryId, String categoryName, List<Parts> parts) {
            this.categoryId = categoryId;
            this.categoryName = categoryName;
            this.parts = parts;
        }
        public int getCategoryId() { return categoryId; }
        public String getCategoryName() { return categoryName; }
        public List<Parts> getParts() { return parts; }
    }

    private static double effectivePrice(Parts p) {
        if (p.getSalePrice() != null && p.getSalePrice() > 0
                && p.getBasePrice() != null && p.getSalePrice() < p.getBasePrice()) {
            return p.getSalePrice();
        }
        return p.getBasePrice() == null ? 0d : p.getBasePrice();
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        List<Parts> activeParts = new ArrayList<>();
        for (Parts p : new khanhnb08894.dao.PartsDAO().getAllWithImages()) {
            if (p != null && "ACTIVE".equalsIgnoreCase(p.getStatus())) activeParts.add(p);
        }
        Map<Integer, dungntth08581.service.PromotionService.DiscountedPart> promotionPriceByPart = new HashMap<>();
        try {
            fourSome.model.Users homeUser = (fourSome.model.Users) request.getSession().getAttribute("loggedUser");
            int homeUserId = homeUser == null ? 0 : homeUser.getUserId();
            for (dungntth08581.service.PromotionService.DiscountedPart discount
                    : new dungntth08581.service.PromotionService().discountedParts(Integer.MAX_VALUE, homeUserId)) {
                dungntth08581.service.PromotionService.DiscountedPart current = promotionPriceByPart.get(discount.getPartId());
                if (current == null || discount.getSalePrice() < current.getSalePrice()) promotionPriceByPart.put(discount.getPartId(), discount);
            }
        } catch (Exception ex) { getServletContext().log("[HomeServlet] Promotion preview unavailable", ex); }
        activeParts.sort((a, b) -> Double.compare(
                promotionPriceByPart.containsKey(b.getPartId()) ? promotionPriceByPart.get(b.getPartId()).getSalePrice() : effectivePrice(b),
                promotionPriceByPart.containsKey(a.getPartId()) ? promotionPriceByPart.get(a.getPartId()).getSalePrice() : effectivePrice(a)));
        Map<Integer, Double> promoSalePriceByPart = new HashMap<>();
        Map<Integer, String> promoNameByPart = new HashMap<>();
        Map<Integer, String> promoTypeByPart = new HashMap<>();
        Map<Integer, String> promoCodeByPart = new HashMap<>();
        for (Map.Entry<Integer, dungntth08581.service.PromotionService.DiscountedPart> entry : promotionPriceByPart.entrySet()) {
            promoSalePriceByPart.put(entry.getKey(), entry.getValue().getSalePrice());
            promoNameByPart.put(entry.getKey(), entry.getValue().getPromotionName());
            promoTypeByPart.put(entry.getKey(), entry.getValue().getDiscountKind());
            promoCodeByPart.put(entry.getKey(), entry.getValue().getDiscountCode());
        }
        request.setAttribute("promoSalePriceByPart", promoSalePriceByPart);
        request.setAttribute("promoNameByPart", promoNameByPart);
        request.setAttribute("promoTypeByPart", promoTypeByPart);
        request.setAttribute("promoCodeByPart", promoCodeByPart);
        Map<Integer, String> cardDisplayPriceTextByPart = new HashMap<>();
        Map<Integer, String> cardBasePriceTextByPart = new HashMap<>();
        Map<Integer, String> cardDiscountPercentByPart = new HashMap<>();
        for (Parts part : activeParts) {
            double base = part.getBasePrice() == null ? 0d : part.getBasePrice();
            double effective = base;
            if (part.getSalePrice() != null && part.getSalePrice() > 0 && part.getSalePrice() < effective) effective = part.getSalePrice();
            Double preview = promoSalePriceByPart.get(part.getPartId());
            if (preview != null && preview > 0 && preview < effective) effective = preview;
            cardDisplayPriceTextByPart.put(part.getPartId(), String.format(java.util.Locale.US, "%,.0f", effective).replace(",", "."));
            cardBasePriceTextByPart.put(part.getPartId(), String.format(java.util.Locale.US, "%,.0f", base).replace(",", "."));
            if (base > effective && base > 0) cardDiscountPercentByPart.put(part.getPartId(),
                    String.format(java.util.Locale.US, "%.0f", (base - effective) * 100d / base));
        }
        request.setAttribute("cardDisplayPriceTextByPart", cardDisplayPriceTextByPart);
        request.setAttribute("cardBasePriceTextByPart", cardBasePriceTextByPart);
        request.setAttribute("cardDiscountPercentByPart", cardDiscountPercentByPart);

        Map<Integer, Integer> stockByPart = new HashMap<>();
        try {
            for (JsonElement element : JsonTableAccess.rows("inventory")) {
                if (element == null || !element.isJsonObject()) continue;
                JsonObject row = element.getAsJsonObject();
                if (!row.has("part_id") || row.get("part_id").isJsonNull()) continue;
                int partId = row.get("part_id").getAsInt();
                int stock = row.has("stock_quantity") && !row.get("stock_quantity").isJsonNull()
                        ? row.get("stock_quantity").getAsInt() : 0;
                int reserved = row.has("reserved_quantity") && !row.get("reserved_quantity").isJsonNull()
                        ? row.get("reserved_quantity").getAsInt() : 0;
                int damaged = row.has("damaged_quantity") && !row.get("damaged_quantity").isJsonNull()
                        ? row.get("damaged_quantity").getAsInt() : 0;
                stockByPart.put(partId, Math.max(0, stock - reserved - damaged));
            }
        } catch (Exception ex) {
            getServletContext().log("[HomeServlet] Cannot read inventory JSON", ex);
        }

        List<HomeCategoryRow> categoryRows = new ArrayList<>();
        List<Categories> categories = new khanhnb08894.dao.CategoriesDAO().getAll();
        if (categories != null) {
            for (Categories category : categories) {
                if (category == null || category.getCategoryId() == null
                        || !"ACTIVE".equalsIgnoreCase(category.getStatus())) continue;
                List<Parts> categoryParts = new ArrayList<>();
                for (Parts part : activeParts) {
                    if (category.getCategoryId().equals(part.getCategoryId())) {
                        categoryParts.add(part);
                        if (categoryParts.size() == 5) break;
                    }
                }
                if (!categoryParts.isEmpty()) {
                    categoryRows.add(new HomeCategoryRow(category.getCategoryId(),
                            category.getCategoryName(), categoryParts));
                    if (categoryRows.size() == 8) break;
                }
            }
        }

        request.setAttribute("homeCategoryRows", categoryRows);
        request.setAttribute("homeStockByPart", stockByPart);
        request.setAttribute("specSummaries", new khanhnb08894.service.SpecService().getSummaries());

        dungntth08581.service.PromotionService promoSv = new dungntth08581.service.PromotionService();
        List<dungntth08581.service.PromotionService.PromoRow> promos = promoSv.listPromotions(true);
        request.setAttribute("homePromos", promos.size() > 6 ? promos.subList(0, 6) : promos);
        List<dungntth08581.service.PromotionService.CouponRow> coupons = new ArrayList<>();
        java.sql.Date today = new java.sql.Date(System.currentTimeMillis());
        for (dungntth08581.service.PromotionService.CouponRow c : promoSv.listCoupons()) {
            if (!"ACTIVE".equals(c.getStatus()) || c.isClaimEnabled() || c.isRewardOnly() || c.isSecretCode()) continue;
            if (c.getStartDate() != null && c.getStartDate().after(today)) continue;
            if (c.getEndDate() != null && c.getEndDate().before(today)) continue;
            if (c.getUsageLimit() > 0 && c.getUsedCount() >= c.getUsageLimit()) continue;
            coupons.add(c);
        }
        List<dungntth08581.service.PromotionService.CouponRow> homeBanners=new ArrayList<>();
        for(dungntth08581.service.PromotionService.CouponRow c:promoSv.listCoupons()){
            if(!"ACTIVE".equals(c.getStatus())||!c.isClaimEnabled()||!c.isShowHomeBanner()||c.isRewardOnly()||c.isSecretCode()||c.getBannerImageUrl()==null||c.getBannerImageUrl().isBlank()||c.getClaimToken()==null)continue;
            if(c.getStartDate()!=null&&c.getStartDate().after(today))continue;
            if(c.getEndDate()!=null&&c.getEndDate().before(today))continue;
            if(c.getClaimLimit()>0&&c.getClaimedCount()>=c.getClaimLimit())continue;
            homeBanners.add(c);
        }
        request.setAttribute("homeBanners",homeBanners);
        request.setAttribute("homeCouponCards", coupons);
        request.setAttribute("homeCoupons", coupons.size() > 6 ? coupons.subList(0, 6) : coupons);

        jakarta.servlet.RequestDispatcher dispatcher =
                request.getRequestDispatcher("/views/khanhnb08894/home.jsp");
        if (dispatcher == null) {
            response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                    "Không tìm thấy giao diện trang chủ");
            return;
        }
        dispatcher.forward(request, response);
    }
}
