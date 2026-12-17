package dungntth08581.controller;

import dungntth08581.service.ShippingService;
import fourSome.model.Users;
import linhhqth08598.service.AuditLogService;

import java.io.IOException;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

/** Quản lý phương thức & phí vận chuyển (admin): /admin/shipping. Quyền theo AdminAuthFilter (khu PROMOTION). */
@WebServlet(name = "AdminShippingServlet", urlPatterns = {"/admin/shipping"})
public class AdminShippingServlet extends HttpServlet {

    private final ShippingService service = new ShippingService();
    private final AuditLogService audit = new AuditLogService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        Object rolesValue = session == null ? null : session.getAttribute("userRoles");
        Object permissionsValue = session == null ? null : session.getAttribute("userPermissions");
        boolean fullAccess = rolesValue instanceof java.util.Collection
                && (((java.util.Collection<?>) rolesValue).contains("ADMIN") || ((java.util.Collection<?>) rolesValue).contains("OWNER"));
        boolean canManage = fullAccess || (permissionsValue instanceof java.util.Collection
                && ((java.util.Collection<?>) permissionsValue).contains("PROMOTION_MANAGE"));
        request.setAttribute("canManageShipping", canManage);
        request.setAttribute("methods", service.listAll());
        request.getRequestDispatcher("/views/dungntth08581/admin/shipping.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        HttpSession session = request.getSession();
        Users admin = (Users) session.getAttribute("loggedUser");
        String err = null, ok = null; int id = 0;
        String action = request.getParameter("action");
        try {
            if ("toggle".equals(action)) {
                String rawId = request.getParameter("id");
                id = rawId == null || rawId.trim().isEmpty() ? 0 : Integer.parseInt(rawId.trim());
                if (id <= 0) err = "Phương thức vận chuyển không hợp lệ hoặc không còn tồn tại.";
                else if (service.toggle(id)) ok = "Đã đổi trạng thái phương thức vận chuyển.";
                else err = "Không tìm thấy phương thức vận chuyển cần đổi trạng thái.";
            } else if (action == null || action.isBlank() || "save".equals(action)) {
                String idS = request.getParameter("id");
                id = idS == null || idS.trim().isEmpty() ? 0 : Integer.parseInt(idS.trim());
                if (id < 0) err = "Mã phương thức vận chuyển không hợp lệ.";
                else {
                    // ShippingService chuẩn hóa VND dạng 30.000 / 30,000 thành 30000 trước khi lưu JSON.
                    err = service.save(id, request.getParameter("code"), request.getParameter("name"),
                            request.getParameter("carrier"), request.getParameter("fee"), request.getParameter("days"));
                    if (err == null) ok = id == 0 ? "Đã thêm phương thức vận chuyển." : "Đã cập nhật phương thức vận chuyển.";
                }
            } else {
                err = "Thao tác vận chuyển không hợp lệ.";
            }
        } catch (NumberFormatException e) { err = "Mã hoặc dữ liệu số không hợp lệ!"; }
        if (ok != null) {
            session.setAttribute("message", ok);
            if (admin != null) audit.logAction(admin.getUserId(), "SHIPPING_SAVE", "shipping_methods", id == 0 ? null : id, ok);
        }
        if (err != null) session.setAttribute("error", err);
        response.sendRedirect(request.getContextPath() + "/admin/shipping");
    }
}
