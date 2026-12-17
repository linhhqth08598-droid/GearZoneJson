package khanhnb08894.controller;

import fourSome.model.Parts;
import fourSome.model.Users;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import fourSome.util.JsonTableAccess;
import fourSome.util.Constants;
import fourSome.util.PaginationUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import khanhnb08894.dao.BrandsDAO;
import khanhnb08894.dao.CategoriesDAO;
import khanhnb08894.dao.PartMediaDAO;
import khanhnb08894.dao.PartsDAO;
import khanhnb08894.service.ProductService;
import khanhnb08894.service.SpecService;
import linhhqth08598.service.ReviewService;

@WebServlet(name = "ProductServlet", urlPatterns = {"/product", "/products"})
public class ProductServlet extends HttpServlet {

    private final PartsDAO partsDAO = new PartsDAO();
    private final ProductService productService = new ProductService();
    private final CategoriesDAO categoriesDAO = new CategoriesDAO();
    private final BrandsDAO brandsDAO = new BrandsDAO();
    private final SpecService specService = new SpecService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        response.setContentType("text/html;charset=UTF-8");
        String action = request.getParameter("action");
        String codeLookup = trimOrNull(request.getParameter("code"));
        if (codeLookup == null) {
            codeLookup = trimOrNull(request.getParameter("sku"));
        }

        if ("detail".equals(action) || codeLookup != null) {
            try {
                Parts part = null;
                if (codeLookup != null) {
                    part = productService.findByProductCode(codeLookup);
                } else {
                    int partId = Integer.parseInt(request.getParameter("id"));
                    part = productService.findById(partId);
                }

                if (part != null) {
                    int partId = part.getPartId();
                    PartMediaDAO mediaDAO = new PartMediaDAO();
                    request.setAttribute("part", part);
                    request.setAttribute("primaryImage", mediaDAO.getPrimaryUrl(partId));
                    request.setAttribute("productVideos", mediaDAO.getVideosByPartId(partId));
                    request.setAttribute("generalSpecs", productService.getGeneralSpec(partId));
                    request.setAttribute("techSpecs", productService.getTechSpecs(partId));
                    request.setAttribute("availableStock", new khanhnb08894.service.InventoryService().getAvailable(partId));
                    try {
                        dungntth08581.service.PromotionService.DiscountedPart bestDiscount = null;
                        Users promoUser = (Users) request.getSession().getAttribute("loggedUser");
                        int promoUserId = promoUser == null ? 0 : promoUser.getUserId();
                        for (dungntth08581.service.PromotionService.DiscountedPart candidate
                                : new dungntth08581.service.PromotionService().discountedParts(Integer.MAX_VALUE, promoUserId)) {
                            if (candidate.getPartId() == partId && candidate.getSalePrice() > 0 && candidate.getSalePrice() < candidate.getPrice()
                                    && (bestDiscount == null || candidate.getSalePrice() < bestDiscount.getSalePrice())) bestDiscount = candidate;
                        }
                        if (bestDiscount != null) { request.setAttribute("automaticPromoPrice", bestDiscount.getSalePrice()); request.setAttribute("automaticPromoName", bestDiscount.getPromotionName()); }
                    } catch (Exception promoError) { getServletContext().log("[ProductServlet] detail promotion lookup unavailable", promoError); }

                    String ogDesc = part.getDescription();
                    if (ogDesc == null || ogDesc.trim().isEmpty()) {
                        ogDesc = "Mua " + part.getPartName() + " chính hãng tại GearZone, bảo hành " + part.getWarrantyMonths() + " tháng.";
                    } else if (ogDesc.length() > 180) {
                        ogDesc = ogDesc.substring(0, 177) + "...";
                    }
                    request.setAttribute("ogTitle", part.getPartName() + " - GearZone");
                    request.setAttribute("ogDescription", ogDesc);
                    String ogImg = (String) request.getAttribute("primaryImage");
                    if (ogImg != null && !ogImg.isEmpty()) {
                        request.setAttribute("ogImage", ogImg);
                    }

                    ReviewService reviewService = new ReviewService();
                    request.setAttribute("reviews", reviewService.getReviewsByPart(partId));

                    Users loggedUser = (Users) request.getSession().getAttribute("loggedUser");
                    request.setAttribute("canReview", loggedUser != null && reviewService.canReview(loggedUser.getUserId(), partId));
                    boolean isWishlisted = false;
                    boolean isPriceAlerted = false;

                    if (loggedUser != null) {
                        try {
                            int currentUserId = loggedUser.getUserId();
                            for (JsonElement e : JsonTableAccess.rows("user_wishlists")) {
                                if (!e.isJsonObject()) continue;
                                JsonObject row = e.getAsJsonObject();
                                if (row.has("user_id") && !row.get("user_id").isJsonNull()
                                        && row.get("user_id").getAsInt() == currentUserId
                                        && row.has("part_id") && !row.get("part_id").isJsonNull()
                                        && row.get("part_id").getAsInt() == partId
                                        && row.has("status") && "ACTIVE".equalsIgnoreCase(row.get("status").getAsString())) {
                                    isWishlisted = true;
                                    break;
                                }
                            }
                            for (JsonElement e : JsonTableAccess.rows("price_drop_notifications")) {
                                if (!e.isJsonObject()) continue;
                                JsonObject row = e.getAsJsonObject();
                                if (row.has("user_id") && !row.get("user_id").isJsonNull()
                                        && row.get("user_id").getAsInt() == currentUserId
                                        && row.has("part_id") && !row.get("part_id").isJsonNull()
                                        && row.get("part_id").getAsInt() == partId
                                        && row.has("status") && "ACTIVE".equalsIgnoreCase(row.get("status").getAsString())) {
                                    isPriceAlerted = true;
                                    break;
                                }
                            }
                        } catch (Exception e) { e.printStackTrace(); }
                    }

                    if (loggedUser == null) {   // khách: trạng thái tim / chuông lấy từ cookie
                        isWishlisted = fourSome.util.GuestData.ids(request, fourSome.util.GuestData.WISH).contains(partId);
                        isPriceAlerted = fourSome.util.GuestData.alerts(request).containsKey(partId);
                    }
                    request.setAttribute("isWishlisted", isWishlisted);
                    request.setAttribute("isPriceAlerted", isPriceAlerted);
                    request.getRequestDispatcher("/views/khanhnb08894/product/detail.jsp").forward(request, response);
                } else {
                    response.sendRedirect(request.getContextPath() + "/home");
                }
            } catch (Exception e) {
                e.printStackTrace();
                response.sendRedirect(request.getContextPath() + "/home");
            }
        } else {
            String filterValidationError = validateNumericFilters(request);
            request.setAttribute("filterError", filterValidationError);
            Integer categoryId = parsePosInt(request.getParameter("categoryId"));
            Integer brandId = parsePosInt(request.getParameter("brandId"));
            Integer seriesId = parsePosInt(request.getParameter("seriesId"));
            Double minPrice = parsePriceFilter(request.getParameter("minPrice"));
            Double maxPrice = parsePriceFilter(request.getParameter("maxPrice"));
            String kw = request.getParameter("q");
            if (kw == null || kw.trim().isEmpty()) {
                kw = request.getParameter("keyword");
            }
            boolean inStockOnly = "1".equals(request.getParameter("inStock")) || "true".equalsIgnoreCase(request.getParameter("inStock"));
            boolean saleOnly = "1".equals(request.getParameter("saleOnly")) || "true".equalsIgnoreCase(request.getParameter("saleOnly"));
            Double minRating = parsePosDouble(request.getParameter("minRating"));
            String socket = trimOrNull(request.getParameter("socket"));
            String chipset = trimOrNull(request.getParameter("chipset"));
            String ramDdr = trimOrNull(request.getParameter("ramDdr"));
            Integer ramCapacityGb = parsePosInt(request.getParameter("ramGb"));
            Integer minVramGb = parsePosInt(request.getParameter("vramGb"));
            Integer minCores = parsePosInt(request.getParameter("minCores"));
            Integer minThreads = parsePosInt(request.getParameter("minThreads"));
            Double minBaseClockGhz = parsePosDouble(request.getParameter("minBaseClockGhz"));
            Double minBoostClockGhz = parsePosDouble(request.getParameter("minBoostClockGhz"));
            Integer minRamBusMhz = parsePosInt(request.getParameter("minRamBusMhz"));
            Integer minGamingScore = parsePosInt(request.getParameter("minGamingScore"));
            Integer maxVgaTgpWatts = parsePosInt(request.getParameter("maxVgaTgpWatts"));
            Integer minStorageGb = parsePosInt(request.getParameter("minStorageGb"));
            String storageInterface = trimOrNull(request.getParameter("storageInterface"));
            Integer minPsuWattage = parsePosInt(request.getParameter("minPsuWattage"));
            String caseSize = allowedFilter(request.getParameter("caseSize"), "ATX", "M-ATX", "ITX", "E-ATX");
            String coolerType = allowedFilter(request.getParameter("coolerType"), "AIR", "AIO_LIQUID");
            String sortBy = trimOrNull(request.getParameter("sort"));

            List<Parts> filtered = productService.filterAndSortParts(
                    categoryId, brandId, minPrice, maxPrice, kw,
                    inStockOnly, saleOnly, minRating, socket, chipset,
                    ramDdr, ramCapacityGb, minVramGb, minCores, minThreads,
                    minBaseClockGhz, minBoostClockGhz, minRamBusMhz, minGamingScore,
                    maxVgaTgpWatts, minStorageGb, storageInterface, minPsuWattage,
                    caseSize, coolerType, sortBy);
            if (seriesId != null) {
                final int selectedSeriesId = seriesId;
                filtered.removeIf(part -> part.getSeriesId() == null || part.getSeriesId().intValue() != selectedSeriesId);
            }
            if (filterValidationError != null) filtered = new java.util.ArrayList<>();

            Integer pageSizeParam = parsePosInt(request.getParameter("pageSize"));
            int pageSize = pageSizeParam != null ? Math.min(pageSizeParam, 100) : 40;
            PaginationUtil pagination = new PaginationUtil(request.getParameter("page"), pageSize, filtered.size());
            List<Parts> pageParts = pagination.slice(filtered);

            List<fourSome.model.Categories> categories = categoriesDAO.getAll();
            categories.removeIf(category -> !"ACTIVE".equalsIgnoreCase(category.getStatus()));
            Map<Integer, String> categoryNames = new HashMap<>();
            for (fourSome.model.Categories category : categories) {
                if (category.getCategoryId() != null) categoryNames.put(category.getCategoryId(), category.getCategoryName());
            }
            List<fourSome.model.ProductSeries> allSeries = new khanhnb08894.dao.ProductSeriesDAO().getAll();
            List<fourSome.model.ProductSeries> seriesList = new java.util.ArrayList<>();
            for (fourSome.model.ProductSeries series : allSeries) {
                if ("ACTIVE".equalsIgnoreCase(series.getStatus())) seriesList.add(series);
            }
            Map<Integer, Integer> availableStockByPart = new HashMap<>();
            try {
                for (com.google.gson.JsonElement element : JsonTableAccess.rows("inventory")) {
                    if (element == null || !element.isJsonObject()) continue;
                    com.google.gson.JsonObject row = element.getAsJsonObject();
                    if (!row.has("part_id") || row.get("part_id").isJsonNull()) continue;
                    int id = row.get("part_id").getAsInt();
                    int stock = row.has("stock_quantity") && !row.get("stock_quantity").isJsonNull() ? row.get("stock_quantity").getAsInt() : 0;
                    int reserved = row.has("reserved_quantity") && !row.get("reserved_quantity").isJsonNull() ? row.get("reserved_quantity").getAsInt() : 0;
                    int damaged = row.has("damaged_quantity") && !row.get("damaged_quantity").isJsonNull() ? row.get("damaged_quantity").getAsInt() : 0;
                    availableStockByPart.put(id, Math.max(0, stock - reserved - damaged));
                }
            } catch (Exception ex) { getServletContext().log("[ProductServlet] inventory JSON unavailable", ex); }
            Map<Integer, Double> promoSalePriceByPart = new HashMap<>();
            Map<Integer, String> promoNameByPart = new HashMap<>();
            Map<Integer, String> promoTypeByPart = new HashMap<>();
            Map<Integer, String> promoCodeByPart = new HashMap<>();
            try {
                Map<Integer, dungntth08581.service.PromotionService.DiscountedPart> promoBest = new HashMap<>();
                Users promoUser = (Users) request.getSession().getAttribute("loggedUser");
                int promoUserId = promoUser == null ? 0 : promoUser.getUserId();
                for (dungntth08581.service.PromotionService.DiscountedPart discount
                        : new dungntth08581.service.PromotionService().discountedParts(Integer.MAX_VALUE, promoUserId)) {
                    dungntth08581.service.PromotionService.DiscountedPart current = promoBest.get(discount.getPartId());
                    if (current == null || discount.getSalePrice() < current.getSalePrice()) promoBest.put(discount.getPartId(), discount);
                }
                for (Map.Entry<Integer, dungntth08581.service.PromotionService.DiscountedPart> entry : promoBest.entrySet()) {
                    promoSalePriceByPart.put(entry.getKey(), entry.getValue().getSalePrice());
                    promoNameByPart.put(entry.getKey(), entry.getValue().getPromotionName());
                    promoTypeByPart.put(entry.getKey(), entry.getValue().getDiscountKind());
                    promoCodeByPart.put(entry.getKey(), entry.getValue().getDiscountCode());
                }
            } catch (Exception ex) { getServletContext().log("[ProductServlet] promotion/coupon price preview unavailable", ex); }
            request.setAttribute("promoSalePriceByPart", promoSalePriceByPart);
            request.setAttribute("promoNameByPart", promoNameByPart);
            request.setAttribute("promoTypeByPart", promoTypeByPart);
            request.setAttribute("promoCodeByPart", promoCodeByPart);
            Map<Integer, String> cardDisplayPriceTextByPart = new HashMap<>();
            Map<Integer, String> cardBasePriceTextByPart = new HashMap<>();
            Map<Integer, String> cardDiscountPercentByPart = new HashMap<>();
            for (Parts part : pageParts) {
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
            dungntth08581.service.PromotionService couponService = new dungntth08581.service.PromotionService();
            java.sql.Date couponToday = new java.sql.Date(System.currentTimeMillis());
            List<dungntth08581.service.PromotionService.CouponRow> activeCardCoupons = new java.util.ArrayList<>();
            for (dungntth08581.service.PromotionService.CouponRow coupon : couponService.listCoupons()) {
                if (!"ACTIVE".equalsIgnoreCase(coupon.status) || coupon.claimEnabled || coupon.rewardOnly) continue;
                if (coupon.startDate != null && coupon.startDate.after(couponToday)) continue;
                if (coupon.endDate != null && coupon.endDate.before(couponToday)) continue;
                if (coupon.usageLimit > 0 && coupon.usedCount >= coupon.usageLimit) continue;
                activeCardCoupons.add(coupon);
            }
            request.setAttribute("homeCouponCards", activeCardCoupons);
            request.setAttribute("homeCoupons", activeCardCoupons.size() > 6 ? activeCardCoupons.subList(0, 6) : activeCardCoupons);
            request.setAttribute("categories", categories);
            request.setAttribute("categoryNames", categoryNames);
            request.setAttribute("brands", brandsDAO.getAll());
            request.setAttribute("seriesList", seriesList);
            request.setAttribute("availableStockByPart", availableStockByPart);
            request.setAttribute("parts", pageParts);
            request.setAttribute("totalFiltered", filtered.size());
            request.setAttribute("currentPage", pagination.getCurrentPage());
            request.setAttribute("totalPages", pagination.getTotalPages());
            request.setAttribute("paginationBaseUrl", buildPaginationBaseUrl(
                    request.getContextPath() + "/product",
                    categoryId, brandId, seriesId, minPrice, maxPrice, kw,
                    inStockOnly, saleOnly, minRating, socket, chipset,
                    ramDdr, ramCapacityGb, minVramGb, minCores, minThreads,
                    minBaseClockGhz, minBoostClockGhz, minRamBusMhz, minGamingScore,
                    maxVgaTgpWatts, minStorageGb, storageInterface, minPsuWattage,
                    caseSize, coolerType, sortBy, pageSize));
            request.setAttribute("specSummaries", specService.getSummaries());
            request.getRequestDispatcher("/views/khanhnb08894/product/list.jsp").forward(request, response);
        }
    }

    private String buildPaginationBaseUrl(
            String base, Integer categoryId, Integer brandId, Integer seriesId, Double minPrice, Double maxPrice,
            String kw, boolean inStockOnly, boolean saleOnly, Double minRating,
            String socket, String chipset, String ramDdr, Integer ramCapacityGb, Integer minVramGb,
            Integer minCores, Integer minThreads, Double minBaseClockGhz, Double minBoostClockGhz,
            Integer minRamBusMhz, Integer minGamingScore, Integer maxVgaTgpWatts, Integer minStorageGb,
            String storageInterface, Integer minPsuWattage, String caseSize, String coolerType, String sortBy, int pageSize) {
        StringBuilder sb = new StringBuilder(base).append("?");
        appendParam(sb, "categoryId", categoryId);
        appendParam(sb, "brandId", brandId);
        appendParam(sb, "seriesId", seriesId);
        appendParam(sb, "minPrice", minPrice);
        appendParam(sb, "maxPrice", maxPrice);
        appendParam(sb, "q", trimOrNull(kw));
        if (inStockOnly) {
            appendParam(sb, "inStock", "1");
        }
        if (saleOnly) {
            appendParam(sb, "saleOnly", "1");
        }
        appendParam(sb, "minRating", minRating);
        appendParam(sb, "socket", socket);
        appendParam(sb, "chipset", chipset);
        appendParam(sb, "ramDdr", ramDdr);
        appendParam(sb, "ramGb", ramCapacityGb);
        appendParam(sb, "vramGb", minVramGb);
        appendParam(sb, "minCores", minCores);
        appendParam(sb, "minThreads", minThreads);
        appendParam(sb, "minBaseClockGhz", minBaseClockGhz);
        appendParam(sb, "minBoostClockGhz", minBoostClockGhz);
        appendParam(sb, "minRamBusMhz", minRamBusMhz);
        appendParam(sb, "minGamingScore", minGamingScore);
        appendParam(sb, "maxVgaTgpWatts", maxVgaTgpWatts);
        appendParam(sb, "minStorageGb", minStorageGb);
        appendParam(sb, "storageInterface", storageInterface);
        appendParam(sb, "minPsuWattage", minPsuWattage);
        appendParam(sb, "caseSize", caseSize);
        appendParam(sb, "coolerType", coolerType);
        appendParam(sb, "sort", sortBy);
        appendParam(sb, "pageSize", pageSize);
        if (sb.charAt(sb.length() - 1) == '?') {
            sb.append("page=");
        } else {
            sb.append("&page=");
        }
        return sb.toString();
    }

    private void appendParam(StringBuilder sb, String key, Object val) {
        if (val == null) {
            return;
        }
        String s = String.valueOf(val).trim();
        if (s.isEmpty()) {
            return;
        }
        if (sb.charAt(sb.length() - 1) != '?') {
            sb.append("&");
        }
        sb.append(key).append("=").append(URLEncoder.encode(s, StandardCharsets.UTF_8));
    }

    private String validateNumericFilters(HttpServletRequest request) {
        String[] names = {"minPrice","maxPrice","minRating","ramGb","vramGb","minCores","minThreads",
            "minBaseClockGhz","minBoostClockGhz","minRamBusMhz","minGamingScore","maxVgaTgpWatts",
            "minStorageGb","minPsuWattage"};
        for (String name : names) {
            String raw = request.getParameter(name);
            if (raw == null || raw.trim().isEmpty()) continue;
            String value = raw.trim();
            if (value.startsWith("-")) return "Bộ lọc " + name + " không được nhận giá trị âm.";
            try {
                if ("minPrice".equals(name) || "maxPrice".equals(name)) {
                    if (parsePriceFilter(value) == null) return "Giá trị bộ lọc " + name + " không hợp lệ.";
                } else {
                    double number = Double.parseDouble(value.replace(",", ""));
                    if (!Double.isFinite(number) || number < 0)
                        return "Bộ lọc " + name + " không được nhận giá trị âm.";
                }
            } catch (NumberFormatException ex) {
                return "Giá trị bộ lọc " + name + " không hợp lệ.";
            }
        }
        Double min = parsePriceFilter(request.getParameter("minPrice"));
        Double max = parsePriceFilter(request.getParameter("maxPrice"));
        if (min != null && max != null && min > max)
            return "Giá tối thiểu phải nhỏ hơn hoặc bằng giá tối đa.";
        return null;
    }

    private Double parsePriceFilter(String raw) {
        if (raw == null || raw.trim().isEmpty()) return null;
        String value = raw.trim();
        if (!value.matches("[0-9.,\\s]+")) return null;
        String digits = value.replaceAll("[^0-9]", "");
        if (digits.isEmpty()) return null;
        try { return Double.parseDouble(digits); }
        catch (NumberFormatException ex) { return null; }
    }

    private Integer parsePosInt(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            return null;
        }
        try {
            int v = Integer.parseInt(raw.trim());
            return v > 0 ? v : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private Double parsePosDouble(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            return null;
        }
        try {
            double v = Double.parseDouble(raw.trim().replace(",", ""));
            return v > 0 ? v : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private String allowedFilter(String raw, String... allowed) {
        String value = trimOrNull(raw);
        if (value == null) return null;
        for (String candidate : allowed) {
            if (candidate.equalsIgnoreCase(value)) return candidate;
        }
        return null;
    }

    private String trimOrNull(String raw) {
        if (raw == null) {
            return null;
        }
        String t = raw.trim();
        return t.isEmpty() ? null : t;
    }
}
