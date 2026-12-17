package dungntth08581.controller;

import dungntth08581.service.OrderService;
import fourSome.model.Users;
import fourSome.util.Constants;
import fourSome.util.PaginationUtil;
import linhhqth08598.service.AuditLogService;

import java.io.IOException;
import java.util.List;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

/** Quản lý đơn hàng (admin): danh sách, lọc trạng thái, xác nhận -> giao -> hoàn tất, hủy. Quyền do AdminAuthFilter (khu ORDER). */
@WebServlet(name = "AdminOrderServlet", urlPatterns = {"/admin/orders", "/admin/order", "/admin/invoices"})
public class AdminOrderServlet extends HttpServlet {

    private final OrderService service = new OrderService();
    private final AuditLogService audit = new AuditLogService();

    private static java.time.LocalDate parseDate(String s) {
        if (s == null || s.isEmpty()) return null;
        try {
            return java.time.LocalDate.parse(s);
        } catch (Exception e) {
            return null;
        }
    }

    private static boolean contains(String value, String lowerKeyword) {
        return value != null && value.toLowerCase().contains(lowerKeyword);
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        String idParam = request.getParameter("id");
        if (idParam != null && !idParam.isEmpty()) {   // xem chi tiết 1 đơn
            try {
                OrderService.OrderRow order = service.getAnyOrder(Integer.parseInt(idParam));
                if (order == null) {
                    request.getSession().setAttribute("error", "Không tìm thấy đơn hàng!");
                    response.sendRedirect(request.getContextPath() + "/admin/orders");
                    return;
                }
                request.setAttribute("order", order);
                request.setAttribute("paymentNotice", request.getParameter("paymentNotice"));
                request.setAttribute("paymentNoticeError", "true".equals(request.getParameter("paymentNoticeError")));
                request.setAttribute("lines", service.getLines(order.getOrderId()));
                request.setAttribute("orderTimeline", service.getOrderTimeline(order.getOrderId()));
                request.setAttribute("returnRequests", new linhhqth08598.dao.ProductReturnsDAO().getByOrderId(order.getOrderId()));
                String[] pay = new dungntth08581.service.PaymentService().paymentInfo(order.getOrderId());
                request.setAttribute("payMethod", pay == null ? "COD" : pay[0]);
                request.setAttribute("payStatus", pay == null ? "" : pay[1]);
                if ("invoice".equals(request.getParameter("action"))) {   // admin in hóa đơn cho mọi đơn (trừ đơn đã hủy)
                    if ("STORE".equalsIgnoreCase(order.getSalesChannel()) && !"PAID".equalsIgnoreCase(order.getPaymentStatus())) {
                        request.getSession().setAttribute("error", "Đơn bán tại cửa hàng chỉ được xuất hóa đơn sau khi PayOS xác nhận thanh toán thành công.");
                        response.sendRedirect(request.getContextPath() + "/admin/order?id=" + order.getOrderId());
                        return;
                    }
                    fourSome.util.InvoiceViewSupport.populate(request, order);
                    if ("CANCELLED".equals(order.getStatus())) {
                        response.sendRedirect(request.getContextPath() + "/admin/order?id=" + order.getOrderId());
                        return;
                    }
                    request.getRequestDispatcher("/views/dungntth08581/user/invoice.jsp").forward(request, response);
                    return;
                }
                request.getRequestDispatcher("/views/dungntth08581/admin/order_detail.jsp").forward(request, response);
            } catch (NumberFormatException e) {
                response.sendRedirect(request.getContextPath() + "/admin/orders");
            }
            return;
        }
        boolean invoiceMode = "/admin/invoices".equals(request.getServletPath());
        String status = request.getParameter("status");
        List<OrderService.OrderRow> all = new java.util.ArrayList<>(service.listForAdmin(status));
        if (invoiceMode) {
            all.removeIf(o -> "CANCELLED".equals(o.getStatus()));
        }

        // Tìm kiếm (mã đơn, khách, người nhận, SĐT) + lọc theo khoảng ngày đặt
        String keyword = request.getParameter("keyword") == null ? "" : request.getParameter("keyword").trim();
        String from = request.getParameter("from") == null ? "" : request.getParameter("from").trim();
        String to = request.getParameter("to") == null ? "" : request.getParameter("to").trim();
        java.time.LocalDate dFrom = parseDate(from);
        java.time.LocalDate dTo = parseDate(to);
        if (dFrom != null && dTo != null && dFrom.isAfter(dTo)) {
            request.setAttribute("filterError", "Ngày bắt đầu phải trước hoặc bằng ngày kết thúc.");
            dFrom = null;
            dTo = null;
        }
        String kw = keyword.toLowerCase();
        List<OrderService.OrderRow> filtered = new java.util.ArrayList<>();
        for (OrderService.OrderRow o : all) {
            if (!kw.isEmpty() && !(contains(o.getOrderCode(), kw) || contains(o.getCustomerName(), kw)
                    || contains(o.getRecipient(), kw) || contains(o.getPhone(), kw))) {
                continue;
            }
            if ((dFrom != null || dTo != null) && o.getCreatedAt() != null) {
                java.time.LocalDate d = o.getCreatedAt().toLocalDateTime().toLocalDate();
                if (dFrom != null && d.isBefore(dFrom)) continue;
                if (dTo != null && d.isAfter(dTo)) continue;
            } else if ((dFrom != null || dTo != null) && o.getCreatedAt() == null) {
                continue;
            }
            filtered.add(o);
        }
        all = filtered;

        // URL phân trang giữ nguyên bộ lọc
        String listPath = invoiceMode ? "/admin/invoices" : "/admin/orders";
        StringBuilder pageUrl = new StringBuilder(listPath + "?_=1");
        if (status != null && !status.isEmpty()) pageUrl.append("&status=").append(java.net.URLEncoder.encode(status, java.nio.charset.StandardCharsets.UTF_8));
        if (!keyword.isEmpty()) pageUrl.append("&keyword=").append(java.net.URLEncoder.encode(keyword, java.nio.charset.StandardCharsets.UTF_8));
        if (dFrom != null) pageUrl.append("&from=").append(dFrom);
        if (dTo != null) pageUrl.append("&to=").append(dTo);
        request.setAttribute("paginationUrl", pageUrl.toString());
        request.setAttribute("keyword", keyword);
        request.setAttribute("from", dFrom == null ? "" : dFrom.toString());
        request.setAttribute("to", dTo == null ? "" : dTo.toString());

        PaginationUtil page = new PaginationUtil(request.getParameter("page"), Constants.ADMIN_PAGE_SIZE, all.size());
        request.setAttribute("orders", page.slice(all));
        request.setAttribute("pagination", page);
        request.setAttribute("status", status == null ? "" : status);
        request.setAttribute("invoiceMode", invoiceMode);
        request.getRequestDispatcher("/views/dungntth08581/admin/orders.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        HttpSession session = request.getSession();
        Users admin = (Users) session.getAttribute("loggedUser");
        String err;
        int id = 0;
        String action = request.getParameter("action");
        if ("approveCancelRequest".equals(action) || "rejectCancelRequest".equals(action) || "confirmCancelRefund".equals(action)) {
            try {
                id = Integer.parseInt(request.getParameter("id"));
                String error;
                if ("approveCancelRequest".equals(action)) error = service.processPaidCancellation(id, true, null, admin == null ? 0 : admin.getUserId());
                else if ("rejectCancelRequest".equals(action)) error = service.processPaidCancellation(id, false, request.getParameter("reason"), admin == null ? 0 : admin.getUserId());
                else error = service.confirmPaidCancellationRefund(id, Double.parseDouble(request.getParameter("amount")), request.getParameter("transaction"), admin == null ? 0 : admin.getUserId());
                if (error == null) {
                    session.setAttribute("message", "Đã xử lý yêu cầu hủy/hoàn tiền đơn hàng #" + id + ".");
                    if (admin != null) audit.logAction(admin.getUserId(), "ORDER_" + action, "orders", id, "Admin xử lý yêu cầu hủy/hoàn tiền đơn #" + id);
                } else session.setAttribute("error", error);
            } catch (Exception ex) { session.setAttribute("error", "Dữ liệu xử lý hủy/hoàn tiền không hợp lệ!"); }
            response.sendRedirect(request.getContextPath() + "/admin/order?id=" + id);
            return;
        }
        if ("pay".equals(request.getParameter("action"))) {
            try {
                id = Integer.parseInt(request.getParameter("id"));
                OrderService.OrderRow order = service.getAnyOrder(id);
                if (order == null) {
                    session.setAttribute("error", "Không tìm thấy đơn hàng!");
                } else if (!"PAYOS".equals(order.getPaymentMethod()) || "PAID".equals(order.getPaymentStatus())
                        || !("PENDING_PAYMENT".equals(order.getStatus()) || "PENDING".equals(order.getStatus()))) {
                    session.setAttribute("error", "Đơn hàng không đủ điều kiện thanh toán PayOS tại quầy.");
                } else {
                    dungntth08581.service.PaymentService.LinkResult link =
                            new dungntth08581.service.PaymentService().createAdminLink(
                                    order.getUserId(), id, PaymentCallbackServlet.baseUrl(request), PaymentCallbackServlet.browserOriginBaseUrl(request));
                    if (link.url != null) {
                        // Admin dùng đúng trang QR nội bộ như khách hàng, không mở checkout URL ngoài PayOS.
                        response.sendRedirect(request.getContextPath() + "/admin/payos-payment?id=" + id + "&admin=1");
                        return;
                    }
                    session.setAttribute("error", link.error);
                }
            } catch (NumberFormatException ex) {
                session.setAttribute("error", "Mã đơn hàng không hợp lệ!");
            }
            response.sendRedirect(request.getContextPath() + "/admin/order?id=" + id);
            return;
        }
        if ("editSerial".equals(request.getParameter("action"))) {   // admin sửa serial thủ công trên 1 dòng đơn
            try {
                id = Integer.parseInt(request.getParameter("id"));
                int itemId = Integer.parseInt(request.getParameter("orderItemId"));
                err = admin == null ? "Bạn chưa đăng nhập!" : service.editSerials(id, itemId, request.getParameter("serials"), admin.getUserId());
            } catch (NumberFormatException e) {
                err = "Dữ liệu không hợp lệ!";
            }
            if (err == null) session.setAttribute("message", "Đã cập nhật serial của đơn #" + id + ".");
            else session.setAttribute("error", err);
            response.sendRedirect(request.getContextPath() + "/admin/order?id=" + id);
            return;
        }
        try {
            id = Integer.parseInt(request.getParameter("id"));
            String next = request.getParameter("next");
            err = service.adminUpdateStatus(id, next, request.getParameter("extra"),
                    admin == null ? "Nhân viên cửa hàng" : "Admin: " + admin.getFullName());
            if (err == null && admin != null) audit.logAction(admin.getUserId(), "ORDER_" + next, "orders", id, "Đổi trạng thái đơn sang " + next);
        } catch (NumberFormatException e) {
            err = "Dữ liệu không hợp lệ!";
        }
        if (err == null) session.setAttribute("message", "Đã cập nhật đơn hàng #" + id + "."); else session.setAttribute("error", err);
        response.sendRedirect(request.getContextPath() + "/admin/order?id=" + id);
    }
}

