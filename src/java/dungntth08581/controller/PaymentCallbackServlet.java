package dungntth08581.controller;

import dungntth08581.service.PaymentService;
import dungntth08581.service.OrderService;
import fourSome.util.PayOSUtil;

import java.io.BufferedReader;
import java.io.IOException;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

/**
 * /payment-callback (công khai, không qua UserAuthFilter):
 *  - POST  = webhook PayOS gọi về (kiểm tra chữ ký, ghi nhận thanh toán) - UC 230.
 *  - GET ?orderCode=..  = trình duyệt khách quay về từ PayOS (returnUrl/cancelUrl): hỏi lại PayOS rồi chuyển về trang đơn.
 *  - GET không tham số  = trả "OK" để kiểm tra đường dẫn (ngrok) từ trình duyệt.
 */
@WebServlet(name = "PaymentCallbackServlet", urlPatterns = {"/payment-callback"})
public class PaymentCallbackServlet extends HttpServlet {

    private final PaymentService service = new PaymentService();

    /** Endpoint public mà PayOS gọi về; ưu tiên hostname đã cấu hình. */
    public static String baseUrl(HttpServletRequest req) {
        String cfg = PayOSUtil.appBaseUrl();
        if (cfg != null) return cfg;
        return browserOriginBaseUrl(req) + req.getContextPath();
    }

    /** Origin trình duyệt ban đầu để callback quay lại đúng hostname/session đã đăng nhập. */
    public static String browserOriginBaseUrl(HttpServletRequest req) {
        String proto = req.getHeader("X-Forwarded-Proto");
        if (proto == null || proto.isBlank()) proto = req.getScheme();
        else proto = proto.split(",")[0].trim();
        String host = req.getHeader("X-Forwarded-Host");
        if (host == null || host.isBlank()) {
            int port = req.getServerPort();
            host = req.getServerName() + (port == 80 || port == 443 ? "" : ":" + port);
        } else {
            host = host.split(",")[0].trim();
        }
        return proto + "://" + host;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        String oc = request.getParameter("orderCode");
        if (oc == null || oc.isEmpty()) {
            response.setContentType("text/plain;charset=UTF-8");
            response.getWriter().write("GearZone PayOS callback OK");
            return;
        }
        PaymentService.SyncResult s;
        try { s = service.syncByOrderCode(Long.parseLong(oc.trim())); }
        catch (NumberFormatException e) { s = new PaymentService.SyncResult(); s.error = true; s.message = "Mã giao dịch không hợp lệ!"; }
        String destination;
        if ("admin".equals(request.getParameter("source")) && s.orderId != null) {
            OrderService.OrderRow adminOrder = new OrderService().getAnyOrder(s.orderId);
            destination = "/admin/order?id=" + s.orderId
                    + (adminOrder != null && "STORE".equalsIgnoreCase(adminOrder.getSalesChannel())
                        && "PAID".equalsIgnoreCase(adminOrder.getPaymentStatus()) ? "&action=invoice" : "");
        } else if (s.orderId != null) {
            destination = "/order?id=" + s.orderId;
            String accessToken = request.getParameter("orderToken");
            if (accessToken != null && !accessToken.isBlank()) {
                destination += "&orderToken=" + java.net.URLEncoder.encode(accessToken, java.nio.charset.StandardCharsets.UTF_8);
            }
        } else {
            destination = "/user/order-history";
        }
        // Quay lại đúng origin đã dùng để đăng nhập/checkout; nếu khác hostname với callback
        // (ví dụ localhost và public tunnel), trình duyệt sẽ gửi lại đúng JSESSIONID của origin đó.
        String returnOrigin = fourSome.util.GuestData.verifyPayOsReturnToken(request.getParameter("returnToken"));
        destination += (destination.contains("?") ? "&" : "?") + "paymentNotice="
                + java.net.URLEncoder.encode(s.message == null ? "" : s.message, java.nio.charset.StandardCharsets.UTF_8)
                + "&paymentNoticeError=" + s.error;
        response.sendRedirect((returnOrigin == null ? "" : returnOrigin) + request.getContextPath() + destination);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        StringBuilder sb = new StringBuilder();
        try (BufferedReader br = request.getReader()) { String line; while ((line = br.readLine()) != null) sb.append(line); }
        int status = service.handleWebhook(sb.toString());
        response.setStatus(status);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write(status == 200 ? "{\"success\":true}" : "{\"success\":false}");
    }
}