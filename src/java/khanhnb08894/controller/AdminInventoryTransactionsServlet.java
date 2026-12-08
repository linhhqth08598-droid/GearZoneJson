package khanhnb08894.controller;

import fourSome.model.InventoryTransactions;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.PrintWriter;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import khanhnb08894.dao.InventoryTransactionsDAO;
import khanhnb08894.dao.PartsDAO;

@WebServlet(name = "AdminInventoryTransactionsServlet", urlPatterns = {"/admin/inventory-transactions"})
public class AdminInventoryTransactionsServlet extends HttpServlet {

    private InventoryTransactionsDAO transactionDAO;

    @Override
    public void init() throws ServletException {
        transactionDAO = new InventoryTransactionsDAO();
    }

    private static String esc(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }

    private static String badgeForType(String type) {
        if ("IMPORT".equals(type)) {
            return "<span class='badge bg-success'>NHẬP (IMPORT)</span>";
        }
        if ("EXPORT".equals(type)) {
            return "<span class='badge bg-danger'>XUẤT (EXPORT)</span>";
        }
        if ("SUPPLIER_RETURN".equals(type)) {
            return "<span class='badge bg-warning text-dark'>TRẢ NCC (SUPPLIER_RETURN)</span>";
        }
        if ("RELEASE".equals(type)) {
            return "<span class='badge bg-info text-dark'>HOÀN GIỮ (RELEASE)</span>";
        }
        if ("RESERVE".equals(type)) {
            return "<span class='badge bg-primary'>GIỮ HÀNG (RESERVE)</span>";
        }
        if ("ADJUSTMENT".equals(type)) {
            return "<span class='badge bg-dark'>KIỂM KÊ (ADJUSTMENT)</span>";
        }
        if ("DAMAGED".equals(type)) {
            return "<span class='badge bg-danger bg-opacity-75'>HÀNG HỎNG (DAMAGED)</span>";
        }
        if ("LOST".equals(type)) {
            return "<span class='badge bg-secondary'>THẤT THOÁT (LOST)</span>";
        }
        return "<span class='badge bg-secondary'>" + esc(type) + "</span>";
    }

    private static LocalDate toLocalDate(java.util.Date d) {
        if (d == null) return null;
        if (d instanceof java.sql.Date) {
            return ((java.sql.Date) d).toLocalDate();
        }
        return d.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
    }

    private static LocalDate parseLocalDateOrNull(String raw) {
        if (raw == null || raw.trim().isEmpty()) return null;
        try {
            return LocalDate.parse(raw.trim());
        } catch (Exception ignored) {
            return null;
        }
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        request.setCharacterEncoding("UTF-8");
        response.setContentType("text/html;charset=UTF-8");

        String partIdParam = request.getParameter("partId");
        String typeParam = request.getParameter("type");
        String refTypeParam = request.getParameter("refType");
        String refIdParam = request.getParameter("refId");
        String fromDateParam = request.getParameter("fromDate");
        String toDateParam = request.getParameter("toDate");

        int selectedPartId = 0;
        if (partIdParam != null && !partIdParam.trim().isEmpty()) {
            try {
                selectedPartId = Integer.parseInt(partIdParam.trim());
            } catch (NumberFormatException ignored) {
            }
        }
        String selectedType = typeParam == null ? "" : typeParam.trim().toUpperCase();
        String selectedRefType = refTypeParam == null ? "" : refTypeParam.trim().toUpperCase();
        Integer selectedRefId = null;
        if (refIdParam != null && !refIdParam.trim().isEmpty()) {
            try {
                selectedRefId = Integer.parseInt(refIdParam.trim());
            } catch (NumberFormatException ignored) {
            }
        }
        LocalDate fromDate = parseLocalDateOrNull(fromDateParam);
        LocalDate toDate = parseLocalDateOrNull(toDateParam);

        List<InventoryTransactions> allList = transactionDAO.getAll();
        allList.sort(java.util.Comparator
                .comparing(InventoryTransactions::getTransactionId, java.util.Comparator.nullsLast(java.util.Comparator.reverseOrder()))
                .thenComparing(InventoryTransactions::getCreatedAt, java.util.Comparator.nullsLast(java.util.Comparator.reverseOrder())));
        Map<Integer, String> partLabels = new LinkedHashMap<>();
        try {
            for (fourSome.model.Parts p : new PartsDAO().getAll()) {
                partLabels.put(p.getPartId(), p.getProductCode() + " - " + p.getPartName());
            }
        } catch (Exception ignored) {
        }

        List<InventoryTransactions> list = new ArrayList<>();
        for (InventoryTransactions item : allList) {
            if (selectedPartId > 0 && item.getPartId() != selectedPartId) {
                continue;
            }
            String itemType = item.getTransactionType() == null ? "" : item.getTransactionType().trim().toUpperCase();
            if (!selectedType.isEmpty() && !selectedType.equals(itemType)) {
                continue;
            }
            String itemRefType = item.getReferenceType() == null ? "" : item.getReferenceType().trim().toUpperCase();
            if (!selectedRefType.isEmpty() && !selectedRefType.equals(itemRefType)) {
                continue;
            }
            if (selectedRefId != null && (item.getReferenceId() == null || !item.getReferenceId().equals(selectedRefId))) {
                continue;
            }
            LocalDate itemDate = toLocalDate(item.getCreatedAt());
            if (fromDate != null && (itemDate == null || itemDate.isBefore(fromDate))) {
                continue;
            }
            if (toDate != null && (itemDate == null || itemDate.isAfter(toDate))) {
                continue;
            }
            list.add(item);
        }

        Map<String, String> typeOptions = new LinkedHashMap<>();
        typeOptions.put("IMPORT", "Nhập kho (IMPORT)");
        typeOptions.put("EXPORT", "Xuất kho (EXPORT)");
        typeOptions.put("SUPPLIER_RETURN", "Trả NCC (SUPPLIER_RETURN)");
        typeOptions.put("RESERVE", "Giữ hàng (RESERVE)");
        typeOptions.put("RELEASE", "Hoàn giữ (RELEASE)");
        typeOptions.put("ADJUSTMENT", "Điều chỉnh kiểm kê (ADJUSTMENT)");
        typeOptions.put("DAMAGED", "Hàng hỏng (DAMAGED)");
        typeOptions.put("LOST", "Thất thoát (LOST)");

        Map<String, String> refTypeOptions = new LinkedHashMap<>();
        refTypeOptions.put("PO", "Đơn nhập (PO)");
        refTypeOptions.put("SUPPLIER_RETURN", "Trả hàng NCC (SUPPLIER_RETURN)");
        refTypeOptions.put("ORDER", "Đơn hàng (ORDER)");

        SimpleDateFormat fmt = new SimpleDateFormat("dd/MM/yyyy HH:mm");

        try (PrintWriter out = response.getWriter()) {
            request.getRequestDispatcher("/views/components/admin_header.jsp").include(request, response);
            request.getRequestDispatcher("/views/components/admin_sidebar.jsp").include(request, response);
            out.flush();

            out.println("<div class='d-flex justify-content-between align-items-center flex-wrap gap-2 mb-4'>");
            out.println("<h1 class='h2 mb-0'><i class='fas fa-history me-2 text-primary'></i>Lịch Sử Biến Động Kho</h1>");
            out.println("<div class='d-flex gap-2'>");
            out.println("<a href='" + request.getContextPath() + "/admin/inventory' class='btn btn-outline-secondary'><i class='fas fa-warehouse me-1'></i> Xem Tồn Kho</a>");
            out.println("<a href='" + request.getContextPath() + "/admin/purchases' class='btn btn-outline-primary'><i class='fas fa-dolly me-1'></i> Quản lý Đơn Nhập</a>");
            out.println("</div>");
            out.println("</div>");

            out.println("<div class='card shadow-sm border-0 rounded-4 mb-3'>");
            out.println("<div class='card-body py-3 px-4'>");
            out.println("<form method='GET' action='" + request.getContextPath() + "/admin/inventory-transactions' class='row g-3 align-items-end'>");
            out.println("<div class='col-md-4'><label class='form-label fw-semibold mb-1'>Linh kiện</label>");
            out.println("<select name='partId' class='form-select'><option value=''>-- Tất cả linh kiện --</option>");
            for (Map.Entry<Integer, String> entry : partLabels.entrySet()) {
                String sel = entry.getKey() == selectedPartId ? " selected" : "";
                out.println("<option value='" + entry.getKey() + "'" + sel + ">" + esc(entry.getValue()) + " (#" + entry.getKey() + ")</option>");
            }
            out.println("</select></div>");

            out.println("<div class='col-md-4'><label class='form-label fw-semibold mb-1'>Loại giao dịch</label>");
            out.println("<select name='type' class='form-select'><option value=''>-- Tất cả loại giao dịch --</option>");
            for (Map.Entry<String, String> entry : typeOptions.entrySet()) {
                String sel = entry.getKey().equals(selectedType) ? " selected" : "";
                out.println("<option value='" + entry.getKey() + "'" + sel + ">" + esc(entry.getValue()) + "</option>");
            }
            out.println("</select></div>");

            out.println("<div class='col-md-2'><label class='form-label fw-semibold mb-1'>Tham chiếu</label>");
            out.println("<select name='refType' class='form-select'><option value=''>-- Tất cả --</option>");
            for (Map.Entry<String, String> entry : refTypeOptions.entrySet()) {
                String sel = entry.getKey().equals(selectedRefType) ? " selected" : "";
                out.println("<option value='" + entry.getKey() + "'" + sel + ">" + esc(entry.getValue()) + "</option>");
            }
            out.println("</select></div>");

            out.println("<div class='col-md-2'><label class='form-label fw-semibold mb-1'>Mã tham chiếu</label>");
            out.println("<input type='number' name='refId' class='form-control' min='1' placeholder='VD: 12' value='" + (selectedRefId != null ? selectedRefId : "") + "'></div>");

            out.println("<div class='col-md-3'><label class='form-label fw-semibold mb-1'>Từ ngày</label>");
            out.println("<input type='date' name='fromDate' class='form-control' value='" + (fromDate != null ? fromDate.toString() : "") + "'></div>");

            out.println("<div class='col-md-3'><label class='form-label fw-semibold mb-1'>Đến ngày</label>");
            out.println("<input type='date' name='toDate' class='form-control' value='" + (toDate != null ? toDate.toString() : "") + "'></div>");

            out.println("<div class='col-md-6 d-flex gap-2'>");
            out.println("<button type='submit' class='btn btn-primary'><i class='fas fa-filter me-1'></i> Lọc</button>");
            out.println("<a href='" + request.getContextPath() + "/admin/inventory-transactions' class='btn btn-outline-secondary'>Đặt lại</a>");
            out.println("</div>");
            out.println("</form></div></div>");

            out.println("<div class='card shadow-sm border-0 rounded-4'>");
            out.println("<div class='card-body p-4'>");
            out.println("<div class='table-responsive'>");
            out.println("<table class='table table-hover align-middle mb-0'>");
            out.println("<thead class='table-light'><tr><th>ID</th><th>Linh kiện</th><th>Loại GD</th><th>Thay đổi</th><th>Trước &rarr; Sau</th><th>Tham chiếu</th><th>Lý do</th><th>Thời gian</th></tr></thead>");
            out.println("<tbody>");

            if (list.isEmpty()) {
                out.println("<tr><td colspan='8' class='text-center text-muted py-4'>Chưa có lịch sử giao dịch nào khớp bộ lọc.</td></tr>");
            } else {
                for (InventoryTransactions item : list) {
                    String type = item.getTransactionType() == null ? "" : item.getTransactionType().trim().toUpperCase();
                    String typeBadge = badgeForType(type);

                    int chg = item.getQuantityChange();
                    String chgText = chg > 0 ? ("+" + chg) : String.valueOf(chg);
                    String chgClass = chg > 0 ? "text-success" : (chg < 0 ? "text-danger" : "text-muted");

                    String label = partLabels.get(item.getPartId());
                    String partDisplay = label != null
                            ? (esc(label) + " <small class='text-muted'>(#" + item.getPartId() + ")</small>")
                            : ("Part #" + item.getPartId());

                    String refText = (item.getReferenceType() != null ? esc(item.getReferenceType()) : "-")
                            + (item.getReferenceId() != null && item.getReferenceId() > 0 ? (" #" + item.getReferenceId()) : "");

                    out.println("<tr>");
                    out.println("<td>#" + item.getTransactionId() + "</td>");
                    out.println("<td class='fw-semibold'>" + partDisplay + "</td>");
                    out.println("<td>" + typeBadge + "</td>");
                    out.println("<td class='fw-bold " + chgClass + "'>" + chgText + "</td>");
                    out.println("<td><span class='text-muted'>" + item.getQuantityBefore() + "</span> &rarr; <strong class='text-dark'>" + item.getQuantityAfter() + "</strong></td>");
                    out.println("<td><small class='text-muted'>" + refText + "</small></td>");
                    out.println("<td>" + (item.getReason() != null ? esc(item.getReason()) : "-") + "</td>");
                    out.println("<td><small>" + (item.getCreatedAt() != null ? fmt.format(item.getCreatedAt()) : "-") + "</small></td>");
                    out.println("</tr>");
                }
            }

            out.println("</tbody></table></div></div></div>");
            out.flush();
            request.getRequestDispatcher("/views/components/footer.jsp").include(request, response);
        }
    }
}
