package linhhqth08598.controller;

import linhhqth08598.service.ReportService;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Map;

@WebServlet(name = "AdminDashboardServlet", urlPatterns = {"/admin/dashboard"})
public class AdminDashboardServlet extends HttpServlet {

    private ReportService reportService = new ReportService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        String rawFrom = request.getParameter("from");
        String rawTo = request.getParameter("to");
        LocalDate from = parseDate(rawFrom);
        LocalDate to = parseDate(rawTo);

        if ((rawFrom != null && !rawFrom.trim().isEmpty() && from == null)
                || (rawTo != null && !rawTo.trim().isEmpty() && to == null)) {
            request.setAttribute("error", "Định dạng ngày không hợp lệ (dùng yyyy-MM-dd).");
            from = null;
            to = null;
        } else if (from != null && to != null && from.isAfter(to)) {
            request.setAttribute("error", "Ngày bắt đầu phải trước hoặc bằng ngày kết thúc.");
            from = null;
            to = null;
        }

        Integer categoryId = positiveInt(request.getParameter("categoryId"));
        Integer brandId = positiveInt(request.getParameter("brandId"));
        Integer partId = positiveInt(request.getParameter("partId"));
        Integer promotionId = positiveInt(request.getParameter("promotionId"));
        Integer couponId = positiveInt(request.getParameter("couponId"));
        Integer comboId = positiveInt(request.getParameter("comboId"));
        request.setAttribute("filterCategories", new khanhnb08894.dao.CategoriesDAO().getAll());
        request.setAttribute("filterBrands", new khanhnb08894.dao.BrandsDAO().getAll());
        request.setAttribute("filterParts", new khanhnb08894.dao.PartsDAO().getAllWithImages());
        dungntth08581.service.PromotionService promotionService = new dungntth08581.service.PromotionService();
        request.setAttribute("filterPromotions", promotionService.listPromotions(false));
        request.setAttribute("filterCoupons", promotionService.listCoupons());
        request.setAttribute("filterCombos", promotionService.listCombos());
        request.setAttribute("filterCouponId", couponId);
        request.setAttribute("filterComboId", comboId);
        request.setAttribute("filterCategoryId", categoryId);
        request.setAttribute("filterBrandId", brandId);
        request.setAttribute("filterPartId", partId);
        request.setAttribute("filterPromotionId", promotionId);

        // KPI, biểu đồ và bảng bán chạy dùng cùng một bộ lọc; không chỉ lọc riêng bảng đơn hàng.
        request.setAttribute("totalRevenue", reportService.getTotalRevenue(from, to, categoryId, brandId, partId, promotionId, couponId, comboId));
        request.setAttribute("totalOrders", reportService.getTotalOrders(from, to, categoryId, brandId, partId, promotionId, couponId, comboId));
        request.setAttribute("totalPartsSold", reportService.getTotalPartsSold(from, to, categoryId, brandId, partId, promotionId, couponId, comboId));

        // Biểu đồ chỉ tổng hợp những dòng linh kiện khớp danh mục/thương hiệu/linh kiện/khuyến mãi.
        Map<String, Double> revenueByCategory = reportService.getRevenueByCategory(from, to, categoryId, brandId, partId, promotionId, couponId, comboId);
        java.util.List<Map<String, Object>> filteredTopParts = reportService.getTopSellingPartsFiltered(
                from, to, categoryId, brandId, partId, promotionId, couponId, comboId, null);
        Map<String, Integer> topParts = new java.util.LinkedHashMap<>();
        for (Map<String, Object> item : filteredTopParts.stream().limit(5).toList())
            topParts.put(String.valueOf(item.get("partName")), ((Number) item.get("totalSold")).intValue());
        
        // Chuyển Map thành dạng String JSON thủ công để đẩy sang JSP cho dễ dùng
        StringBuilder categories = new StringBuilder("[");
        StringBuilder revenues = new StringBuilder("[");
        for (Map.Entry<String, Double> entry : revenueByCategory.entrySet()) {
            categories.append("'").append(js(entry.getKey())).append("',");
            revenues.append(entry.getValue()).append(",");
        }
        if (categories.length() > 1) { categories.setLength(categories.length() - 1); revenues.setLength(revenues.length() - 1); }
        categories.append("]"); revenues.append("]");
        
        StringBuilder partNames = new StringBuilder("[");
        StringBuilder partQtys = new StringBuilder("[");
        for (Map.Entry<String, Integer> entry : topParts.entrySet()) {
            partNames.append("'").append(js(entry.getKey())).append("',");
            partQtys.append(entry.getValue()).append(",");
        }
        if (partNames.length() > 1) { partNames.setLength(partNames.length() - 1); partQtys.setLength(partQtys.length() - 1); }
        partNames.append("]"); partQtys.append("]");

        request.setAttribute("recentOrders", reportService.getRecentOrders(5, from, to,
                categoryId, brandId, partId, promotionId, couponId, comboId));
        request.setAttribute("topSellingPartsDetail", filteredTopParts.stream().limit(10).toList());
        request.setAttribute("categoryLabels", categories.toString());
        request.setAttribute("categoryData", revenues.toString());
        request.setAttribute("partLabels", partNames.toString());
        request.setAttribute("partData", partQtys.toString());
        request.setAttribute("from", from == null ? "" : from.toString());
        request.setAttribute("to", to == null ? "" : to.toString());

        request.getRequestDispatcher("/views/linhhqth08598/admin/dashboard.jsp").forward(request, response);
    }

    private static Integer positiveInt(String raw) {
        try { int value = Integer.parseInt(raw); return value > 0 ? value : null; }
        catch (Exception ignored) { return null; }
    }

    private static LocalDate parseDate(String s) {
        if (s == null || s.trim().isEmpty()) return null;
        try {
            return LocalDate.parse(s.trim());
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    /** Escape chuỗi để nhúng an toàn vào JavaScript trong dấu nháy đơn. */
    private static String js(String v) {
        if (v == null) return "";
        return v.replace("\\", "\\\\").replace("'", "\\'").replace("<", "\\u003c").replace("\n", " ").replace("\r", " ");
    }
}
