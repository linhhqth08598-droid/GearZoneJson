package khanhnb08894.controller;

import fourSome.model.Users;
import fourSome.util.FormInput;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import khanhnb08894.service.SupplierService;

/**
 * Quản lý phiếu trả hàng cho nhà cung cấp (Module E - UC 323).
 */
@WebServlet(name = "AdminPurchaseReturnsServlet", urlPatterns = {"/admin/purchase-returns", "/admin/supplier-returns", "/admin/supplier-return"})
public class AdminPurchaseReturnsServlet extends HttpServlet {

    private final SupplierService supplierService = new SupplierService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        response.setContentType("text/html;charset=UTF-8");

        String keyword = request.getParameter("keyword");
        String supplierRaw = request.getParameter("supplierId");
        Integer supplierId = null;
        try {
            if (supplierRaw != null && !supplierRaw.isBlank()) {
                supplierId = Integer.valueOf(supplierRaw.trim());
                if (supplierId <= 0) supplierId = null;
            }
        } catch (NumberFormatException ignored) { supplierId = null; }
        String status = request.getParameter("status");
        if (status == null || !status.matches("PENDING|SENT|COMPLETED|REJECTED")) status = "";
        String defectType = request.getParameter("defectType");
        if (defectType == null || !defectType.matches("DEFECTIVE|DAMAGED|WRONG_ITEM|MISSING|OTHER")) defectType = "";
        String dateFrom = request.getParameter("dateFrom");
        String dateTo = request.getParameter("dateTo");
        String dateError = null;
        java.time.LocalDate fromDate = null;
        java.time.LocalDate toDate = null;
        try {
            if (dateFrom != null && !dateFrom.isBlank()) fromDate = java.time.LocalDate.parse(dateFrom.trim());
        } catch (java.time.format.DateTimeParseException ex) {
            dateError = "Ngày bắt đầu không đúng định dạng (yyyy-MM-dd).";
            dateFrom = "";
        }
        try {
            if (dateTo != null && !dateTo.isBlank()) toDate = java.time.LocalDate.parse(dateTo.trim());
        } catch (java.time.format.DateTimeParseException ex) {
            dateError = "Ngày kết thúc không đúng định dạng (yyyy-MM-dd).";
            dateTo = "";
        }
        if (dateError == null && fromDate != null && toDate != null && fromDate.isAfter(toDate)) {
            dateError = "Ngày bắt đầu không được sau ngày kết thúc.";
            dateFrom = "";
            dateTo = "";
        }
        if (dateError != null) {
            request.setAttribute("error", dateError);
        }

        java.util.List<fourSome.model.SupplierReturns> filteredReturns = supplierService.searchSupplierReturns(
                keyword, supplierId, status, defectType, dateFrom, dateTo);
        request.setAttribute("returnList", filteredReturns);
        request.setAttribute("returnCount", filteredReturns.size());
        request.setAttribute("suppliers", supplierService.getAllSuppliers());
        request.setAttribute("filterKeyword", keyword == null ? "" : keyword);
        request.setAttribute("filterSupplierId", supplierId);
        request.setAttribute("filterStatus", status);
        request.setAttribute("filterDefectType", defectType);
        request.setAttribute("filterDateFrom", dateFrom == null ? "" : dateFrom);
        request.setAttribute("filterDateTo", dateTo == null ? "" : dateTo);
        request.getRequestDispatcher("/views/khanhnb08894/admin/supplier_returns.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        HttpSession session = request.getSession();
        String action = request.getParameter("action");

        try {
            if ("createReturn".equals(action)) {
                int poId = FormInput.parseInt(request.getParameter("poId"), "mã đơn nhập", 1, Integer.MAX_VALUE);
                int partId = FormInput.parseInt(request.getParameter("partId"), "linh kiện", 1, Integer.MAX_VALUE);
                int qty = FormInput.parseInt(request.getParameter("returnQty"), "số lượng trả", 1, 1_000_000);
                String defect = request.getParameter("defectType");
                String reason = request.getParameter("reason");

                Users loggedUser = (Users) session.getAttribute("loggedUser");
                Integer userId = loggedUser != null ? loggedUser.getUserId() : null;

                String code = supplierService.createSupplierReturn(poId, partId, qty, defect, reason, userId);
                session.setAttribute("message", "Lập phiếu trả hàng thành công! Mã phiếu: " + code);
                response.sendRedirect(request.getContextPath() + "/admin/purchase-detail?poId=" + poId);
                return;
            } else if ("updateStatus".equals(action)) {
                int returnId = FormInput.parseInt(request.getParameter("returnId"), "mã phiếu trả hàng", 1, Integer.MAX_VALUE);
                String nextStatus = request.getParameter("status");
                if (supplierService.updateSupplierReturnStatus(returnId, nextStatus)) {
                    session.setAttribute("message", "Đã cập nhật trạng thái phiếu trả hàng.");
                } else {
                    session.setAttribute("error", "Không cập nhật được trạng thái phiếu trả hàng.");
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
            session.setAttribute("error", FormInput.friendlyError(e));
        }

        response.sendRedirect(request.getContextPath() + "/admin/supplier-returns");
    }
}
