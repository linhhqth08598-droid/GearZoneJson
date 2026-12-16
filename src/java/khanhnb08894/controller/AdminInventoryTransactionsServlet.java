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
import fourSome.util.JsonTableAccess;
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
            return "<span class='badge bg-success'>Nhập kho</span>";
        }
        if ("EXPORT".equals(type)) {
            return "<span class='badge bg-danger'>Xuất kho</span>";
        }
        if ("SUPPLIER_RETURN".equals(type)) {
            return "<span class='badge bg-warning text-dark'>Trả nhà cung cấp</span>";
        }
        if ("RELEASE".equals(type)) {
            return "<span class='badge bg-info text-dark'>Hoàn giữ hàng</span>";
        }
        if ("RESERVE".equals(type)) {
            return "<span class='badge bg-primary'>Giữ hàng</span>";
        }
        if ("ADJUSTMENT".equals(type)) {
            return "<span class='badge bg-dark'>Kiểm kê</span>";
        }
        if ("DAMAGED".equals(type)) {
            return "<span class='badge bg-danger bg-opacity-75'>Hàng hỏng</span>";
        }
        if ("LOST".equals(type)) {
            return "<span class='badge bg-secondary'>Thất thoát</span>";
        }
        if ("SERIAL_MARK_DAMAGED".equals(type)) {
            return "<span class='badge bg-danger bg-opacity-75'>Đánh dấu Serial hỏng</span>";
        }
        if ("SERIAL_RESTORE".equals(type)) {
            return "<span class='badge bg-success bg-opacity-75'>Khôi phục Serial</span>";
        }
        return "<span class='badge bg-secondary'>Khác</span>";
    }

    private static LocalDate toLocalDate(java.util.Date d) {
        if (d == null) return null;
        if (d instanceof java.sql.Date) {
            return ((java.sql.Date) d).toLocalDate();
        }
        return d.toInstant().atZone(ZoneId.of("Asia/Ho_Chi_Minh")).toLocalDate();
    }

    private static LocalDate parseLocalDateOrNull(String raw) {
        if (raw == null || raw.trim().isEmpty()) return null;
        try {
            return LocalDate.parse(raw.trim());
        } catch (Exception ignored) {
            return null;
        }
    }

    /**
     * Khôi phục giá trị trước/sau cho các bản ghi lịch sử cũ chưa lưu snapshot.
     * Bắt đầu từ tồn kho hiện tại rồi đi ngược các giao dịch làm thay đổi tồn vật lý.
     */
    private static Map<Integer, int[]> resolveMissingStockSnapshots(List<InventoryTransactions> transactions) {
        Map<Integer, Integer> runningStock = new HashMap<>();
        Map<Integer, int[]> snapshots = new HashMap<>();
        try {
            for (com.google.gson.JsonElement element : JsonTableAccess.rows("inventory")) {
                if (!element.isJsonObject()) continue;
                com.google.gson.JsonObject row = element.getAsJsonObject();
                if (!row.has("part_id") || row.get("part_id").isJsonNull()
                        || !row.has("stock_quantity") || row.get("stock_quantity").isJsonNull()) continue;
                runningStock.put(row.get("part_id").getAsInt(), row.get("stock_quantity").getAsInt());
            }
        } catch (Exception ex) {
            System.err.println("[AdminInventoryTransactionsServlet] Cannot load current stock for legacy snapshots: " + ex.getMessage());
            return snapshots;
        }

        for (InventoryTransactions item : transactions) {
            if (item == null || item.getPartId() == null) continue;
            String type = item.getTransactionType() == null ? "" : item.getTransactionType().trim().toUpperCase(java.util.Locale.ROOT);
            if (!java.util.Set.of("IMPORT", "EXPORT", "SUPPLIER_RETURN", "ADJUSTMENT", "DAMAGED", "LOST", "RETURN").contains(type)) continue;

            Integer before = item.getQuantityBefore();
            Integer after = item.getQuantityAfter();
            Integer change = item.getQuantityChange();
            Integer cursor = runningStock.get(item.getPartId());

            if (after == null && cursor != null) after = cursor;
            if (before == null && after != null && change != null) before = after - change;

            if (before != null && after != null && item.getTransactionId() != null) {
                snapshots.put(item.getTransactionId(), new int[]{before, after});
            }
            if (before != null) runningStock.put(item.getPartId(), before);
        }
        return snapshots;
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
        Map<Integer, int[]> legacySnapshots = resolveMissingStockSnapshots(allList);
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

        int totalItems = list.size();
        int pageSize = 20;
        int totalPages = Math.max(1, (int) Math.ceil(totalItems / (double) pageSize));
        int currentPage = 1;
        try { currentPage = Integer.parseInt(request.getParameter("page")); } catch (Exception ignored) { }
        currentPage = Math.max(1, Math.min(currentPage, totalPages));
        int pageStart = (currentPage - 1) * pageSize;
        List<InventoryTransactions> pageList = new ArrayList<>(list.subList(pageStart, Math.min(pageStart + pageSize, totalItems)));
        StringBuilder pageQuery = new StringBuilder(request.getContextPath() + "/admin/inventory-transactions?");
        if (selectedPartId > 0) pageQuery.append("partId=").append(selectedPartId).append("&");
        if (!selectedType.isEmpty()) pageQuery.append("type=").append(java.net.URLEncoder.encode(selectedType, java.nio.charset.StandardCharsets.UTF_8)).append("&");
        if (!selectedRefType.isEmpty()) pageQuery.append("refType=").append(java.net.URLEncoder.encode(selectedRefType, java.nio.charset.StandardCharsets.UTF_8)).append("&");
        if (selectedRefId != null) pageQuery.append("refId=").append(selectedRefId).append("&");
        if (fromDate != null) pageQuery.append("fromDate=").append(fromDate).append("&");
        if (toDate != null) pageQuery.append("toDate=").append(toDate).append("&");

        Map<String, String> typeOptions = new LinkedHashMap<>();
        typeOptions.put("IMPORT", "Nhập kho");
        typeOptions.put("EXPORT", "Xuất kho");
        typeOptions.put("SUPPLIER_RETURN", "Trả nhà cung cấp");
        typeOptions.put("RESERVE", "Giữ hàng");
        typeOptions.put("RELEASE", "Hoàn giữ hàng");
        typeOptions.put("ADJUSTMENT", "Kiểm kê");
        typeOptions.put("DAMAGED", "Hàng hỏng");
        typeOptions.put("LOST", "Thất thoát");
        typeOptions.put("SERIAL_MARK_DAMAGED", "Đánh dấu Serial hỏng");
        typeOptions.put("SERIAL_RESTORE", "Khôi phục Serial");

        Map<String, String> refTypeOptions = new LinkedHashMap<>();
        refTypeOptions.put("PO", "Đơn nhập hàng");
        refTypeOptions.put("SUPPLIER_RETURN", "Phiếu trả nhà cung cấp");
        refTypeOptions.put("ORDER", "Đơn hàng");
        refTypeOptions.put("WARRANTY", "Phiếu bảo hành");
        refTypeOptions.put("WARRANTY_CLAIM", "Yêu cầu bảo hành");

        SimpleDateFormat fmt = new SimpleDateFormat("dd/MM/yyyy HH:mm");
        fmt.setTimeZone(java.util.TimeZone.getTimeZone("Asia/Ho_Chi_Minh"));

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
            out.println("<form method='GET' action='" + request.getContextPath() + "/admin/inventory-transactions' class='gz-flatsearch gz-filterbar row g-2 align-items-end gz-admin-filterbar'>");
            out.println("<div class='col-md-4'><label class='form-label fw-semibold mb-1'>Linh kiện</label>");
            out.println("<select name='partId' class='form-select form-select-sm'><option value=''>-- Tất cả linh kiện --</option>");
            for (Map.Entry<Integer, String> entry : partLabels.entrySet()) {
                String sel = entry.getKey() == selectedPartId ? " selected" : "";
                out.println("<option value='" + entry.getKey() + "'" + sel + ">" + esc(entry.getValue()) + " (#" + entry.getKey() + ")</option>");
            }
            out.println("</select></div>");

            out.println("<div class='col-md-4'><label class='form-label fw-semibold mb-1'>Loại giao dịch</label>");
            out.println("<select name='type' class='form-select form-select-sm'><option value=''>-- Tất cả loại giao dịch --</option>");
            for (Map.Entry<String, String> entry : typeOptions.entrySet()) {
                String sel = entry.getKey().equals(selectedType) ? " selected" : "";
                out.println("<option value='" + entry.getKey() + "'" + sel + ">" + esc(entry.getValue()) + "</option>");
            }
            out.println("</select></div>");

            out.println("<div class='col-md-2'><label class='form-label fw-semibold mb-1'>Tham chiếu</label>");
            out.println("<select name='refType' class='form-select form-select-sm'><option value=''>-- Tất cả --</option>");
            for (Map.Entry<String, String> entry : refTypeOptions.entrySet()) {
                String sel = entry.getKey().equals(selectedRefType) ? " selected" : "";
                out.println("<option value='" + entry.getKey() + "'" + sel + ">" + esc(entry.getValue()) + "</option>");
            }
            out.println("</select></div>");

            out.println("<div class='col-md-2'><label class='form-label fw-semibold mb-1'>Mã tham chiếu</label>");
            out.println("<input type='number' name='refId' class='form-control form-control-sm' min='1' placeholder='VD: 12' value='" + (selectedRefId != null ? selectedRefId : "") + "'></div>");

            out.println("<div class='col-md-3'><label class='form-label fw-semibold mb-1'>Từ ngày</label>");
            out.println("<input type='date' name='fromDate' class='form-control form-control-sm' value='" + (fromDate != null ? fromDate.toString() : "") + "'></div>");

            out.println("<div class='col-md-3'><label class='form-label fw-semibold mb-1'>Đến ngày</label>");
            out.println("<input type='date' name='toDate' class='form-control form-control-sm' value='" + (toDate != null ? toDate.toString() : "") + "'></div>");

            out.println("<div class='col-md-6 d-flex gap-2'>");
            out.println("<button type='submit' class='btn btn-primary'><i class='fas fa-filter me-1'></i> Lọc</button>");
            out.println("<a href='" + request.getContextPath() + "/admin/inventory-transactions' class='btn btn-outline-secondary'>Đặt lại</a>");
            out.println("</div>");
            out.println("</form></div></div>");

            out.println("<div class='card shadow-sm border-0 rounded-4'>");
            out.println("<div class='card-body p-4'>");
            out.println("<div class='table-responsive'>");
            out.println("<style>.gz-inventory-transactions-table{width:100%;table-layout:fixed;font-size:.82rem}.gz-inventory-transactions-table th,.gz-inventory-transactions-table td{padding:.42rem .35rem;vertical-align:middle}.gz-inventory-transactions-table th:nth-child(1){width:5%}.gz-inventory-transactions-table th:nth-child(2){width:21%}.gz-inventory-transactions-table th:nth-child(3){width:11%}.gz-inventory-transactions-table th:nth-child(4){width:8%}.gz-inventory-transactions-table th:nth-child(5),.gz-inventory-transactions-table td:nth-child(5){white-space:nowrap;width:12%;min-width:115px}.gz-inventory-transactions-table td:nth-child(5) .text-muted{display:inline !important;}.gz-inventory-transactions-table th:nth-child(6){width:12%}.gz-inventory-transactions-table th:nth-child(7){width:17%;overflow-wrap:anywhere}.gz-inventory-transactions-table th:nth-child(8){width:14%;white-space:nowrap}</style>");
            out.println("<table class='table table-hover align-middle mb-0 gz-inventory-transactions-table'>");
            out.println("<thead class='table-light'><tr><th>ID</th><th>Linh kiện</th><th>Loại GD</th><th>Thay đổi</th><th>Trước &rarr; Sau</th><th>Tham chiếu</th><th>Lý do</th><th>Thời gian</th></tr></thead>");
            out.println("<tbody>");

            if (list.isEmpty()) {
                out.println("<tr><td colspan='8' class='text-center text-muted py-4'>Chưa có lịch sử giao dịch nào khớp bộ lọc.</td></tr>");
            } else {
                for (InventoryTransactions item : pageList) {
                    String type = item.getTransactionType() == null ? "" : item.getTransactionType().trim().toUpperCase();
                    String typeBadge = badgeForType(type);

                    int chg = item.getQuantityChange() == null ? 0 : item.getQuantityChange();
                    String chgText = chg > 0 ? ("+" + chg) : String.valueOf(chg);
                    String chgClass = chg > 0 ? "text-success" : (chg < 0 ? "text-danger" : "text-muted");

                    String label = partLabels.get(item.getPartId());
                    String partDisplay = label != null
                            ? (esc(label) + " <small class='text-muted'>(#" + item.getPartId() + ")</small>")
                            : ("Part #" + item.getPartId());

                    String rawReferenceType = item.getReferenceType() == null ? "" : item.getReferenceType().trim().toUpperCase(java.util.Locale.ROOT);
                    String referenceLabel = rawReferenceType.isEmpty() ? "-" : refTypeOptions.getOrDefault(rawReferenceType, "Khác");
                    String refText = esc(referenceLabel)
                            + (item.getReferenceId() != null && item.getReferenceId() > 0 ? (" #" + item.getReferenceId()) : "");

                    out.println("<tr>");
                    out.println("<td>#" + item.getTransactionId() + "</td>");
                    out.println("<td class='fw-semibold'>" + partDisplay + "</td>");
                    out.println("<td>" + typeBadge + "</td>");
                    out.println("<td class='fw-bold " + chgClass + "'>" + chgText + "</td>");
                    Integer quantityBefore = item.getQuantityBefore();
                    Integer quantityAfter = item.getQuantityAfter();
                    int[] recovered = item.getTransactionId() == null ? null : legacySnapshots.get(item.getTransactionId());
                    if (recovered != null) {
                        if (quantityBefore == null) quantityBefore = recovered[0];
                        if (quantityAfter == null) quantityAfter = recovered[1];
                    }
                    String beforeText = quantityBefore == null ? "-" : String.valueOf(quantityBefore);
                    String afterText = quantityAfter == null ? "-" : String.valueOf(quantityAfter);
                    out.println("<td class='text-nowrap'><span class='text-muted'>" + beforeText + "</span> &rarr; <strong class='text-dark'>" + afterText + "</strong></td>");
                    out.println("<td><small class='text-muted'>" + refText + "</small></td>");
                    out.println("<td>" + (item.getReason() != null ? esc(item.getReason()) : "-") + "</td>");
                    out.println("<td><small>" + (item.getCreatedAt() != null ? fmt.format(item.getCreatedAt()) : "-") + "</small></td>");
                    out.println("</tr>");
                }
            }

            out.println("</tbody></table></div>");
            if (totalPages > 1) {
                out.println("<nav class='mt-3'><ul class='pagination justify-content-center mb-1'>");
                String base = pageQuery.toString();
                out.println("<li class='page-item " + (currentPage <= 1 ? "disabled" : "") + "'><a class='page-link' href='" + base + "page=" + Math.max(1, currentPage - 1) + "'>&laquo; Trước</a></li>");
                int first = Math.max(1, currentPage - 3), last = Math.min(totalPages, currentPage + 3);
                if (first > 1) out.println("<li class='page-item'><a class='page-link' href='" + base + "page=1'>1</a></li><li class='page-item disabled'><span class='page-link'>…</span></li>");
                for (int pg = first; pg <= last; pg++) out.println("<li class='page-item " + (pg == currentPage ? "active" : "") + "'><a class='page-link' href='" + base + "page=" + pg + "'>" + pg + "</a></li>");
                if (last < totalPages) out.println("<li class='page-item disabled'><span class='page-link'>…</span></li><li class='page-item'><a class='page-link' href='" + base + "page=" + totalPages + "'>" + totalPages + "</a></li>");
                out.println("<li class='page-item " + (currentPage >= totalPages ? "disabled" : "") + "'><a class='page-link' href='" + base + "page=" + Math.min(totalPages, currentPage + 1) + "'>Sau &raquo;</a></li>");
                out.println("</ul><div class='text-center text-muted small'>Hiển thị " + pageList.size() + " / " + totalItems + " bản ghi - Trang " + currentPage + "/" + totalPages + "</div></nav>");
            } else {
                out.println("<div class='text-center text-muted small mt-3'>Hiển thị " + pageList.size() + " / " + totalItems + " bản ghi - Trang 1/1</div>");
            }
            out.println("</div></div>");
            out.flush();
            request.getRequestDispatcher("/views/components/footer.jsp").include(request, response);
        }
    }
}
