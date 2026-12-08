package linhhqth08598.controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import linhhqth08598.service.ReportService;

@WebServlet(name = "AdminRecentOrdersServlet", urlPatterns = {"/admin/recent-orders"})
public class AdminRecentOrdersServlet extends HttpServlet {
    private final ReportService reports = new ReportService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        LocalDate from = parseDate(request.getParameter("from"));
        LocalDate to = parseDate(request.getParameter("to"));
        if (from != null && to != null && from.isAfter(to)) {
            request.setAttribute("error", "Ngày bắt đầu phải trước hoặc bằng ngày kết thúc.");
            from = null; to = null;
        }
        Integer categoryId = positiveInt(request.getParameter("categoryId"));
        Integer brandId = positiveInt(request.getParameter("brandId"));
        Integer partId = positiveInt(request.getParameter("partId"));
        Integer promotionId = positiveInt(request.getParameter("promotionId"));
        Integer couponId = positiveInt(request.getParameter("couponId"));
        Integer comboId = positiveInt(request.getParameter("comboId"));
        List<Map<String, Object>> orders = reports.getRecentOrders(1000, from, to,
                categoryId, brandId, partId, promotionId, couponId, comboId);
        request.setAttribute("recentOrders", orders);
        request.setAttribute("categories", new khanhnb08894.dao.CategoriesDAO().getAll());
        request.setAttribute("brands", new khanhnb08894.dao.BrandsDAO().getAll());
        request.setAttribute("parts", new khanhnb08894.dao.PartsDAO().getAllWithImages());
        dungntth08581.service.PromotionService promotionService = new dungntth08581.service.PromotionService();
        request.setAttribute("promotions", promotionService.listPromotions(false));
        request.setAttribute("coupons", promotionService.listCoupons());
        request.setAttribute("combos", promotionService.listCombos());
        request.setAttribute("from", from == null ? "" : from.toString());
        request.setAttribute("to", to == null ? "" : to.toString());
        request.setAttribute("categoryIdFilter", categoryId == null ? 0 : categoryId);
        request.setAttribute("brandIdFilter", brandId == null ? 0 : brandId);
        request.setAttribute("partIdFilter", partId == null ? 0 : partId);
        request.setAttribute("promotionIdFilter", promotionId == null ? 0 : promotionId);
        request.setAttribute("couponIdFilter", couponId == null ? 0 : couponId);
        request.setAttribute("comboIdFilter", comboId == null ? 0 : comboId);
        request.getRequestDispatcher("/views/linhhqth08598/admin/recent_orders.jsp").forward(request, response);
    }

    private static Integer positiveInt(String raw) {
        try { int value = Integer.parseInt(raw); return value > 0 ? value : null; }
        catch (Exception ignored) { return null; }
    }
    private static LocalDate parseDate(String raw) {
        if (raw == null || raw.isBlank()) return null;
        try { return LocalDate.parse(raw.trim()); }
        catch (Exception ignored) { return null; }
    }
}
