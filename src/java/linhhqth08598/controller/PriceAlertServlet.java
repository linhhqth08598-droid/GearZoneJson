package linhhqth08598.controller;

import fourSome.model.Users;
import fourSome.model.PriceDropNotifications;
import fourSome.util.GuestData;
import linhhqth08598.dao.GuestDataDAO;
import linhhqth08598.service.PriceAlertService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.util.List;
import java.util.Map;

/** Theo dõi giá. Khách chưa đăng nhập lưu tạm trong cookie GZ_GUEST_ALERT (partId~giá), đăng nhập thì tự gộp vào tài khoản. */
@WebServlet(name = "PriceAlertServlet", urlPatterns = {"/user/price-alert"})
public class PriceAlertServlet extends HttpServlet {

    private PriceAlertService service = new PriceAlertService();
    private GuestDataDAO guestDao = new GuestDataDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        HttpSession session = request.getSession();
        Users user = (Users) session.getAttribute("loggedUser");

        List<PriceDropNotifications> alerts = (user == null)
                ? guestDao.alerts(GuestData.alerts(request))
                : service.getAlerts(user.getUserId());
        request.setAttribute("alerts", alerts);
        request.setAttribute("guestMode", user == null);
        request.getRequestDispatcher("/views/linhhqth08598/user/price_alert.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        response.setContentType("application/json; charset=UTF-8");

        HttpSession session = request.getSession();
        Users user = (Users) session.getAttribute("loggedUser");

        String action = request.getParameter("action");
        try {
            if ("register".equals(action)) {
                int partId = Integer.parseInt(request.getParameter("partId"));
                String error;
                if (user == null) {
                    double currentPrice = guestDao.currentPrice(partId);
                    if (currentPrice <= 0) {
                        error = "Sản phẩm không tồn tại hoặc giá không hợp lệ!";
                    } else {
                        Map<Integer, Double> m = GuestData.alerts(request);
                        m.remove(partId);
                        m.put(partId, currentPrice);
                        GuestData.saveAlerts(request, response, m);
                        error = null;
                    }
                } else {
                    error = service.registerPriceAlert(user.getUserId(), partId);
                }

                if (error == null) {
                    response.getWriter().write("{\"success\": true, \"message\": \"Đăng ký thành công\", \"isAlerted\": true}");
                } else {
                    response.getWriter().write("{\"success\": false, \"message\": \"" + error + "\"}");
                }
            } else if ("delete".equals(action)) {
                // Form ở trang "Theo dõi giá" gửi POST thường (không AJAX):
                // lưu thông báo vào session rồi chuyển hướng về danh sách.
                int notificationId = Integer.parseInt(request.getParameter("notificationId"));
                String error;
                if (user == null) {                  // với khách, notificationId chính là partId
                    Map<Integer, Double> m = GuestData.alerts(request);
                    m.remove(notificationId);
                    GuestData.saveAlerts(request, response, m);
                    error = null;
                } else {
                    error = service.deleteAlert(notificationId, user.getUserId());
                }

                if (error == null) {
                    session.setAttribute("message", "Đã hủy theo dõi sản phẩm.");
                } else {
                    session.setAttribute("error", error);
                }
                response.sendRedirect(request.getContextPath() + "/user/price-alert");
                return;
            } else if ("cancel".equals(action)) {
                // Hủy theo dõi dành riêng cho AJAX
                int partId = Integer.parseInt(request.getParameter("partId"));
                String error;
                if (user == null) {
                    Map<Integer, Double> m = GuestData.alerts(request);
                    m.remove(partId);
                    GuestData.saveAlerts(request, response, m);
                    error = null;
                } else {
                    error = service.cancelAlertByPartId(user.getUserId(), partId);
                }

                if (error == null) {
                    response.getWriter().write("{\"success\": true, \"isAlerted\": false}");
                } else {
                    response.getWriter().write("{\"success\": false, \"message\": \"" + error + "\"}");
                }
            }
        } catch (NumberFormatException e) {
            response.getWriter().write("{\"success\": false, \"message\": \"Dữ liệu không hợp lệ\"}");
        }
    }
}
