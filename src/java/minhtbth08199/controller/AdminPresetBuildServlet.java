package minhtbth08199.controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import minhtbth08199.service.PresetBuildService;

/** Quản trị danh sách cấu hình mẫu được sinh tự động cho trang khách. */
@WebServlet(name = "AdminPresetBuildServlet", urlPatterns = {"/admin/pc-presets"})
public class AdminPresetBuildServlet extends HttpServlet {
    private final PresetBuildService service = new PresetBuildService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        service.refreshAsyncIfStale();
        req.setAttribute("presets", service.list(null, null, null, null, null));
        req.setAttribute("refreshing", PresetBuildService.isRefreshing());
        HttpSession session = req.getSession(false);
        Object roleValue = session == null ? null : session.getAttribute("userRoles");
        Object permissionValue = session == null ? null : session.getAttribute("userPermissions");
        boolean fullAccess = roleValue instanceof java.util.Collection
                && (((java.util.Collection<?>) roleValue).contains("ADMIN")
                || ((java.util.Collection<?>) roleValue).contains("OWNER"));
        boolean canManage = fullAccess || (permissionValue instanceof java.util.Collection
                && ((java.util.Collection<?>) permissionValue).contains("PRODUCT_MANAGE"));
        req.setAttribute("canManage", canManage);
        req.getRequestDispatcher("/views/minhtbth08199/admin/pc_presets.jsp").forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        req.setCharacterEncoding("UTF-8");
        HttpSession session = req.getSession();
        try {
            int id = Integer.parseInt(req.getParameter("presetId"));
            if (service.deletePreset(id)) {
                session.setAttribute("message", "Đã ẩn cấu hình mẫu #" + id + " khỏi trang khách.");
            } else {
                session.setAttribute("error", "Không tìm thấy cấu hình mẫu hợp lệ để ẩn.");
            }
        } catch (NumberFormatException ex) {
            session.setAttribute("error", "Mã cấu hình mẫu không hợp lệ.");
        }
        resp.sendRedirect(req.getContextPath() + "/admin/pc-presets");
    }
}
