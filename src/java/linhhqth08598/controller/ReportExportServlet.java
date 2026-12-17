package linhhqth08598.controller;

import fourSome.util.ExcelExportUtil;
import linhhqth08598.service.ReportService;
import linhhqth08598.service.ReportService.ReportResult;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@WebServlet(name = "ReportExportServlet", urlPatterns = {"/admin/export-report"})
public class ReportExportServlet extends HttpServlet {
    private final ReportService reportService = new ReportService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String type = request.getParameter("type");
        if (!"top_selling".equals(type) && !"inventory".equals(type) && !"revenue".equals(type)) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST,
                    "Loại báo cáo không hợp lệ. Vui lòng chọn báo cáo cần xuất.");
            return;
        }
        try {
            LocalDate from = parseDate(request.getParameter("from"));
            LocalDate to = parseDate(request.getParameter("to"));
            if (from != null && to != null && from.isAfter(to)) {
                throw new IllegalArgumentException("Ngày bắt đầu phải trước hoặc bằng ngày kết thúc.");
            }

            if ("top_selling".equals(type)) {
                Integer categoryId = positiveInt(request.getParameter("categoryId"));
                Integer brandId = positiveInt(request.getParameter("brandId"));
                List<Map<String, Object>> data = reportService.getTopSellingPartsFiltered(
                        from, to, categoryId, brandId, positiveInt(request.getParameter("partId")),
                        positiveInt(request.getParameter("promotionId")), positiveInt(request.getParameter("couponId")),
                        positiveInt(request.getParameter("comboId")), request.getParameter("q"));
                List<Object[]> rows = new ArrayList<>();
                for (Map<String, Object> item : data) rows.add(new Object[]{
                    item.get("productCode"), item.get("partName"), item.get("categoryName"),
                    item.get("brandName"), item.get("totalSold"), item.get("revenue")});
                ExcelExportUtil.send(response, "san_pham_ban_chay", "Chi tiết sản phẩm bán chạy",
                        new String[]{"SKU", "Linh kiện", "Danh mục", "Thương hiệu", "Đã bán", "Doanh thu"}, rows);
                return;
            }
            if ("inventory".equals(type)) {
                List<Object[]> rows = reportService.getInventoryRowsFiltered(request.getParameter("keyword"));
                ExcelExportUtil.send(response, "bao_cao_ton_kho", "Báo cáo tồn kho",
                        new String[]{"Linh kiện", "Tồn kho", "Đã giữ", "Hỏng", "Khả dụng"}, rows);
                return;
            }
            ReportResult result = reportService.run("revenue_orders", from, to,
                    positiveInt(request.getParameter("categoryId")),
                    positiveInt(request.getParameter("brandId")),
                    positiveInt(request.getParameter("partId")),
                    positiveInt(request.getParameter("promotionId")),
                    positiveInt(request.getParameter("couponId")),
                    positiveInt(request.getParameter("comboId")));
            ExcelExportUtil.send(response, "bao_cao_doanh_thu", "Báo cáo doanh thu",
                    result.getHeaders(), result.getRows());
        } catch (IllegalArgumentException e) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST,
                    e.getMessage() == null ? "Tham số xuất báo cáo không hợp lệ." : e.getMessage());
        } catch (Exception e) {
            getServletContext().log("Không thể xuất báo cáo Excel.", e);
            ExcelExportUtil.sendError(response, e);
        }
    }

    private static Integer positiveInt(String raw) {
        try { int value = Integer.parseInt(raw); return value > 0 ? value : null; }
        catch (Exception ignored) { return null; }
    }

    private static LocalDate parseDate(String raw) {
        if (raw == null || raw.isBlank()) return null;
        try {
            return LocalDate.parse(raw.trim());
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Ngày lọc báo cáo không đúng định dạng yyyy-MM-dd.");
        }
    }
}
