package dungntth08581.controller;

import dungntth08581.service.OrderService;
import dungntth08581.service.PaymentService;
import fourSome.model.Users;

import java.io.IOException;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

/** Chi tiết đơn hàng của khách (/order?id=) + hủy đơn (UC 231, 232). */
@WebServlet(name = "OrderServlet", urlPatterns = {"/order"})
public class OrderServlet extends HttpServlet {

    private final OrderService service = new OrderService();
    private final PaymentService paymentService = new PaymentService();

    private Users requireLogin(HttpServletRequest req, HttpServletResponse res) throws IOException {
        HttpSession session = req.getSession();
        Users user = (Users) session.getAttribute("loggedUser");
        if (user == null) {
            session.setAttribute("redirectAfterLogin", req.getRequestURI() + (req.getQueryString() != null ? "?" + req.getQueryString() : ""));
            res.sendRedirect(req.getContextPath() + "/auth?action=login");
        }
        return user;
    }

    /** Đơn có nằm trong danh sách đơn khách vừa đặt ở phiên này không (CheckoutServlet ghi vào session "guestOrderIds"). */
    private boolean isGuestOrder(HttpServletRequest req, int orderId) {
        HttpSession session = req.getSession(false);
        Object v = (session == null) ? null : session.getAttribute("guestOrderIds");
        if (v instanceof java.util.Set && ((java.util.Set<?>) v).contains(orderId)) return true;
        // Cookie ký số cho đơn checkout kể cả tài khoản đăng nhập.
        if (fourSome.util.GuestData.signedIds(req, fourSome.util.GuestData.ORDERS).contains(orderId)) return true;
        // PayOS có thể quay về hostname public khác hostname ban đầu; token ngắn hạn cho phép
        // xem đúng một đơn mà không cần dựa vào JSESSIONID của hostname cũ.
        String token=req.getParameter("orderToken");
        if(token==null)return false;
        OrderService.OrderRow order=service.getAnyOrder(orderId);
        return order!=null&&fourSome.util.GuestData.verifyOrderAccessToken(orderId,order.getUserId(),token);
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        service.releaseExpiredOrders();
        Users user = (Users) request.getSession().getAttribute("loggedUser");
        boolean guestView = (user == null);
        OrderService.OrderRow order = null;
        try {
            int oid = Integer.parseInt(request.getParameter("id"));
            if (user != null) {
                order = service.getUserOrder(user.getUserId(), oid);
            } else if (isGuestOrder(request, oid)) {
                order = service.getAnyOrder(oid);   // khách chỉ xem được đơn do chính phiên này vừa đặt
            }
        } catch (Exception ignored) { }
        if (order == null) {
            request.getSession().setAttribute("error", "Không tìm thấy đơn hàng!");
            response.sendRedirect(request.getContextPath() + (guestView ? "/home" : "/user/order-history"));
            return;
        }
        request.setAttribute("guestView", guestView);
        request.setAttribute("paymentNotice", request.getParameter("paymentNotice"));
        request.setAttribute("paymentNoticeError", "true".equals(request.getParameter("paymentNoticeError")));
        request.setAttribute("orderAccessToken", request.getParameter("orderToken"));
        request.setAttribute("order", order);
        request.setAttribute("orderTimeline", service.getOrderTimeline(order.getOrderId()));
        request.setAttribute("lines", service.getLines(order.getOrderId()));
        if (!guestView) {
            request.setAttribute("returnRequests", new linhhqth08598.dao.ProductReturnsDAO().getByOrderId(order.getOrderId()));
        }
        String[] pay = paymentService.paymentInfo(order.getOrderId());
        request.setAttribute("payMethod", pay == null ? "COD" : pay[0]);
        request.setAttribute("payStatus", pay == null ? "" : pay[1]);
        if ("invoice".equals(request.getParameter("action"))) {   // UC 235: hóa đơn in được (chỉ chủ đơn, không cho hóa đơn của đơn đã hủy)
            if ("CANCELLED".equals(order.getStatus())) {
                request.getSession().setAttribute("error", "Đơn đã hủy không có hóa đơn!");
                response.sendRedirect(request.getContextPath() + "/order?id=" + order.getOrderId());
                return;
            }
            if ("PAYOS".equals(request.getAttribute("payMethod")) && !"PAID".equals(request.getAttribute("payStatus"))) {   // đơn PayOS chưa trả thì chưa có hóa đơn
                request.getSession().setAttribute("error", "Đơn chưa thanh toán nên chưa có hóa đơn!");
                response.sendRedirect(request.getContextPath() + "/order?id=" + order.getOrderId());
                return;
            }
            fourSome.util.InvoiceViewSupport.populate(request, order);
            request.getRequestDispatcher("/views/dungntth08581/user/invoice.jsp").forward(request, response);
            return;
        }
        request.getRequestDispatcher("/views/dungntth08581/user/order_detail.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        HttpSession session = request.getSession();
        Users user = (Users) session.getAttribute("loggedUser");
        int id = 0;
        try { id = Integer.parseInt(request.getParameter("id")); } catch (Exception ignored) { }
        if (user == null) {
            if (!isGuestOrder(request, id)) {
                requireLogin(request, response);
                return;
            }
            String action = request.getParameter("action");
            if ("verifyOtp".equals(action)) {
                String err = service.verifyCodOtp(id, null, request.getParameter("otp"));
                if (err == null) session.setAttribute("message", "Xác thực OTP thành công! Đơn hàng đã được xác nhận.");
                else session.setAttribute("error", err);
            } else if ("cancel".equals(action)) {
                OrderService.OrderRow gOrder = service.getAnyOrder(id);
                if (gOrder != null) {
                    String err = service.cancelByUser(gOrder.getUserId(), id, request.getParameter("reason"));
                    if (err == null) session.setAttribute("message", "Đã hủy đơn hàng và hoàn lại giữ chỗ.");
                    else session.setAttribute("error", err);
                }
            } else if ("pay".equals(action)) {
                OrderService.OrderRow gOrder = service.getAnyOrder(id);
                if (gOrder != null) {
                    PaymentService.LinkResult lr = paymentService.createLink(gOrder.getUserId(), id, PaymentCallbackServlet.baseUrl(request), PaymentCallbackServlet.browserOriginBaseUrl(request));
                    if (lr.url != null) { response.sendRedirect(request.getContextPath() + "/payos-payment?id=" + id); return; }
                    session.setAttribute("error", lr.error);
                }
            }
            response.sendRedirect(request.getContextPath() + "/order?id=" + id);
            return;
        }
        if ("verifyOtp".equals(request.getParameter("action"))) {
            String err = service.verifyCodOtp(id, user.getUserId(), request.getParameter("otp"));
            if (err == null) session.setAttribute("message", "Xác thực OTP thành công! Đơn hàng đã được xác nhận.");
            else session.setAttribute("error", err);
        }
        if ("cancel".equals(request.getParameter("action"))) {
            String err = service.cancelByUser(user.getUserId(), id, request.getParameter("reason"));
            if (err == null) {
                OrderService.OrderRow updated = service.getAnyOrder(id);
                boolean paidRequest = updated != null && "PENDING".equals(updated.getCancelRequestStatus());
                session.setAttribute("message", paidRequest
                        ? "Đã gửi yêu cầu hủy đơn đã thanh toán. Vui lòng chờ cửa hàng duyệt; tiền chưa được hoàn."
                        : "Đã hủy đơn hàng và giải phóng tồn kho/ưu đãi.");
            } else session.setAttribute("error", err);
        }
        if ("pay".equals(request.getParameter("action"))) {   // thanh toán lại đơn PayOS (UC 228)
            PaymentService.LinkResult lr = paymentService.createLink(user.getUserId(), id, PaymentCallbackServlet.baseUrl(request), PaymentCallbackServlet.browserOriginBaseUrl(request));
            if (lr.url != null) { response.sendRedirect(request.getContextPath() + "/payos-payment?id=" + id); return; }
            session.setAttribute("error", lr.error);
        }
        if ("received".equals(request.getParameter("action"))) {
            String err = service.confirmReceived(user.getUserId(), id);
            if (err == null) session.setAttribute("message", "Cảm ơn bạn! Đơn hàng đã được xác nhận là đã nhận.");
            else session.setAttribute("error", err);
            if ("history".equals(request.getParameter("back"))) {
                response.sendRedirect(request.getContextPath() + "/user/order-history");
                return;
            }
        }
        if ("history".equals(request.getParameter("back"))) {
            response.sendRedirect(request.getContextPath() + "/user/order-history");
            return;
        }
        response.sendRedirect(request.getContextPath() + "/order?id=" + id);
    }
}