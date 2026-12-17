package fourSome.filter;

import fourSome.model.Users;
import linhhqth08598.dao.RolePermissionsDAO;
import linhhqth08598.dao.UserRolesDAO;
import linhhqth08598.dao.UsersDAO;

import jakarta.servlet.*;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Bảo vệ toàn bộ /admin/*:
 *  - Chưa đăng nhập            -> về trang đăng nhập
 *  - Tài khoản bị khóa         -> đăng xuất khỏi phiên
 *  - ADMIN / OWNER             -> toàn quyền
 *  - STAFF                     -> chỉ vào được khu vực mà ma trận phân quyền cho phép
 *                                 (GET cần *_VIEW hoặc *_MANAGE, POST cần *_MANAGE)
 *  - CUSTOMER / không có role  -> 403
 */
@WebFilter(urlPatterns = {"/admin/*"})
public class AdminAuthFilter implements Filter {

    private final UserRolesDAO userRolesDAO = new UserRolesDAO();
    private final RolePermissionsDAO rolePermissionsDAO = new RolePermissionsDAO();
    private final UsersDAO usersDAO = new UsersDAO();

    private void deny(HttpServletRequest req, HttpServletResponse res, String message)
            throws IOException, ServletException {
        if (res.isCommitted()) return;
        res.setStatus(HttpServletResponse.SC_FORBIDDEN);
        res.setCharacterEncoding("UTF-8");
        res.setHeader("Cache-Control", "no-store");
        req.setAttribute("gearZone403Message", message);
        req.getRequestDispatcher("/views/errors/403.jsp").forward(req, res);
    }

    /** Đường dẫn -> khu vực quyền. Khu vực X có 2 mã quyền: X_VIEW và X_MANAGE. */
    private static final Map<String, String> AREA = new LinkedHashMap<>();
    static {
        AREA.put("/admin/order", "ORDER");
        AREA.put("/admin/orders", "ORDER");
        AREA.put("/admin/store-order", "ORDER");
        AREA.put("/admin/invoices", "ORDER");
        AREA.put("/admin/payos-payment", "ORDER");
        AREA.put("/admin/recent-orders", "ORDER");
        AREA.put("/admin/returns", "RETURN");
        AREA.put("/admin/reviews", "REVIEW");
        AREA.put("/admin/products", "PRODUCT");
        AREA.put("/admin/product-form", "PRODUCT");
        AREA.put("/admin/game", "PRODUCT");
        AREA.put("/admin/games", "PRODUCT");
        AREA.put("/admin/promotion", "PROMOTION");
        AREA.put("/admin/shipping", "PROMOTION");
        AREA.put("/admin/inventory", "INVENTORY");
        AREA.put("/admin/inventory-transactions", "INVENTORY");
        AREA.put("/admin/purchase", "INVENTORY");
        AREA.put("/admin/purchases", "INVENTORY");
        AREA.put("/admin/purchase-detail", "INVENTORY");
        AREA.put("/admin/purchase-details", "INVENTORY");
        AREA.put("/admin/purchase-returns", "INVENTORY");
        AREA.put("/admin/part-serials", "INVENTORY");
        AREA.put("/admin/supplier", "INVENTORY");
        AREA.put("/admin/suppliers", "INVENTORY");
        AREA.put("/admin/supplier-return", "INVENTORY");
        AREA.put("/admin/supplier-returns", "INVENTORY");
        AREA.put("/admin/assembly", "TECH");
        AREA.put("/admin/warranty", "TECH");
        AREA.put("/admin/compatibility", "COMPAT");
        AREA.put("/admin/pc-presets", "PRODUCT");
        AREA.put("/admin/support", "SUPPORT");
        AREA.put("/admin/consultation", "SUPPORT");
        AREA.put("/admin/catalog", "CATALOG");
        AREA.put("/admin/socket", "CATALOG");
        AREA.put("/admin/system-catalog", "CATALOG");
        AREA.put("/admin/system", "CATALOG");
        AREA.put("/admin/report", "REPORT");
        AREA.put("/admin/export", "REPORT");
        AREA.put("/admin/export-report", "REPORT");
        AREA.put("/admin/top-selling", "REPORT");
    }

    /** Các vai trò nhân viên được phép vào khu vực quản trị; quyền thực tế vẫn do permission quyết định. */
    private static final Set<String> STAFF_ROLE_CODES = Set.of(
            "STAFF", "SALES", "WAREHOUSE", "TECHNICIAN", "CONSULTANT", "CSKH"
    );

    /** Chỉ ADMIN / OWNER được vào. */
    private static final String[] FULL_ACCESS_ONLY = {"/admin/users", "/admin/roles", "/admin/audit-logs"};

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {

        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse res = (HttpServletResponse) response;
        HttpSession session = req.getSession();

        // 1. Lấy user đang đăng nhập
        Users loggedUser = (Users) session.getAttribute("loggedUser");
        if (loggedUser == null) {
            res.sendRedirect(req.getContextPath() + "/auth?action=login");
            return;
        }

        // 2. Tài khoản bị khóa sau khi đã đăng nhập -> đá ra ngay
        Users fresh = usersDAO.findById(loggedUser.getUserId());
        if (fresh == null || !"ACTIVE".equals(fresh.getStatus())) {
            session.invalidate();
            res.sendRedirect(req.getContextPath() + "/auth?action=login");
            return;
        }

        // 3. Vai trò + quyền mới nhất từ DB
        int userId = loggedUser.getUserId();
        List<String> roles = userRolesDAO.getRoleCodesByUserId(userId);
        Set<String> permissions = rolePermissionsDAO.getPermissionCodesByUserId(userId);
        session.setAttribute("userRoles", roles);
        session.setAttribute("userPermissions", permissions);

        boolean fullAccess = roles.contains("ADMIN") || roles.contains("OWNER");
        req.setAttribute("canManageOrder", fullAccess || permissions.contains("ORDER_MANAGE"));
        req.setAttribute("canCreateStoreOrder", fullAccess || roles.contains("STAFF") || roles.contains("SALES"));
        req.setAttribute("canManageReturn", fullAccess || permissions.contains("RETURN_MANAGE"));
        req.setAttribute("canManageReview", fullAccess || permissions.contains("REVIEW_MANAGE"));
        req.setAttribute("canManageProduct", fullAccess || permissions.contains("PRODUCT_MANAGE"));
        req.setAttribute("canManageInventory", fullAccess || permissions.contains("INVENTORY_MANAGE"));
        req.setAttribute("canManageTech", fullAccess || permissions.contains("TECH_MANAGE"));
        req.setAttribute("canManageCompatibility", fullAccess || permissions.contains("COMPAT_MANAGE"));
        req.setAttribute("canManageSupport", fullAccess || permissions.contains("SUPPORT_MANAGE"));
        req.setAttribute("canReplyConsultation", fullAccess || (roles.contains("CONSULTANT") && (permissions.contains("SUPPORT_VIEW") || permissions.contains("SUPPORT_MANAGE"))));
        req.setAttribute("canManageCatalog", fullAccess || permissions.contains("CATALOG_MANAGE"));
        req.setAttribute("canManagePromotion", fullAccess || permissions.contains("PROMOTION_MANAGE"));
        // Hỗ trợ 5 nhóm nhân viên riêng theo UC328-332; không tự cộng quyền STAFF chung.
        boolean isStaff = roles.stream().filter(java.util.Objects::nonNull).anyMatch(STAFF_ROLE_CODES::contains);

        if (!fullAccess && !isStaff) {
            deny(req, res, "Tài khoản của bạn chưa được cấp quyền truy cập khu vực quản trị.");
            return;
        }

        // 4. ADMIN / OWNER đi thẳng
        if (fullAccess) {
            chain.doFilter(request, response);
            return;
        }

        // 5. STAFF: kiểm tra theo ma trận quyền
        String path = req.getRequestURI().substring(req.getContextPath().length());
        int semi = path.indexOf(';');
        if (semi >= 0) path = path.substring(0, semi);
        if (path.length() > 1 && path.endsWith("/")) path = path.substring(0, path.length() - 1);

        if (matches(path, "/admin/dashboard") || path.equals("/admin")) {
            chain.doFilter(request, response);
            return;
        }
        for (String p : FULL_ACCESS_ONLY) {
            if (matches(path, p)) {
                deny(req, res, "Chức năng này chỉ dành cho Quản trị viên hoặc Chủ cửa hàng.");
                return;
            }
        }

        String area = null;
        for (Map.Entry<String, String> e : AREA.entrySet()) {
            if (matches(path, e.getKey())) { area = e.getValue(); break; }
        }
        if (area == null) { // đường dẫn lạ -> mặc định chặn STAFF
            deny(req, res, "Bạn không có quyền truy cập chức năng này.");
            return;
        }

        // Ghi nhận bán tại quầy là quyền nghiệp vụ riêng, giới hạn đúng 4 role ADMIN/OWNER/STAFF/SALES.
        if (roles.contains("STAFF") || roles.contains("SALES")) {
            boolean storeOrderAccess = "/admin/store-order".equals(path)
                    && ("GET".equalsIgnoreCase(req.getMethod()) || "POST".equalsIgnoreCase(req.getMethod()));
            boolean storePayOSView = "/admin/payos-payment".equals(path)
                    && "GET".equalsIgnoreCase(req.getMethod());
            boolean storePayOSAutoExpiry = false;
            if ("/admin/payos-payment".equals(path) && "POST".equalsIgnoreCase(req.getMethod())
                    && "true".equalsIgnoreCase(req.getParameter("autoExpiry"))) {
                try {
                    int orderId = Integer.parseInt(req.getParameter("id"));
                    dungntth08581.service.OrderService.OrderRow expiryOrder =
                            new dungntth08581.service.OrderService().getAnyOrder(orderId);
                    storePayOSAutoExpiry = expiryOrder != null
                            && "STORE".equalsIgnoreCase(expiryOrder.getSalesChannel())
                            && expiryOrder.getCreatedBy() == userId;
                } catch (Exception ignored) { storePayOSAutoExpiry = false; }
            }
            boolean ownStoreOrderView = false;
            if ("/admin/order".equals(path) && "GET".equalsIgnoreCase(req.getMethod())) {
                try {
                    int orderId = Integer.parseInt(req.getParameter("id"));
                    dungntth08581.service.OrderService.OrderRow ownOrder =
                            new dungntth08581.service.OrderService().getAnyOrder(orderId);
                    ownStoreOrderView = ownOrder != null
                            && "STORE".equalsIgnoreCase(ownOrder.getSalesChannel())
                            && ownOrder.getCreatedBy() == userId
                            && (!"invoice".equals(req.getParameter("action"))
                                || "PAID".equalsIgnoreCase(ownOrder.getPaymentStatus()));
                } catch (Exception ignored) { ownStoreOrderView = false; }
            }
            if (storeOrderAccess || storePayOSView || storePayOSAutoExpiry || ownStoreOrderView) {
                chain.doFilter(request, response);
                return;
            }
        }

        // CONSULTANT được xem/trả lời khi có SUPPORT_VIEW hoặc SUPPORT_MANAGE.
        // Nhận và rời phụ trách là thao tác thay đổi phân công nên bắt buộc SUPPORT_MANAGE.
        if ("/admin/consultation".equals(path) && roles.contains("CONSULTANT")
                && (permissions.contains("SUPPORT_VIEW") || permissions.contains("SUPPORT_MANAGE"))) {
            if ("GET".equalsIgnoreCase(req.getMethod()) || "HEAD".equalsIgnoreCase(req.getMethod())) {
                chain.doFilter(request, response);
                return;
            }
            String action = req.getParameter("action");
            boolean canReply = "replyMessage".equals(action);
            boolean canManageAssignment = permissions.contains("SUPPORT_MANAGE")
                    && ("claimTicket".equals(action) || "releaseAssignment".equals(action)
                    || action == null || action.isBlank());
            if ("POST".equalsIgnoreCase(req.getMethod()) && (canReply || canManageAssignment)) {
                chain.doFilter(request, response);
                return;
            }
        }

        // SALES / STAFF được tạo quy tắc tặng voucher khi đã có quyền xem PROMOTION.
        // Ngoại lệ chỉ áp dụng các thao tác quản lý quy tắc thưởng; mã giảm giá, khuyến mãi, combo và vận chuyển vẫn cần PROMOTION_MANAGE.
        if ("PROMOTION".equals(area) && "POST".equalsIgnoreCase(req.getMethod())
                && req.getParameter("action") != null && !req.getParameter("action").isBlank()
                && java.util.Set.of("saveRewardRule", "toggleRewardRule", "deleteRewardRule").contains(req.getParameter("action"))
                && (roles.contains("STAFF") || roles.contains("SALES"))
                && (permissions.contains("PROMOTION_VIEW") || permissions.contains("PROMOTION_MANAGE"))) {
            chain.doFilter(request, response);
            return;
        }

        boolean readOnly = "GET".equalsIgnoreCase(req.getMethod()) || "HEAD".equalsIgnoreCase(req.getMethod());
        boolean allowed;
        if ("REPORT".equals(area)) {
            allowed = permissions.contains("REPORT_VIEW");
        } else if (readOnly) {
            allowed = permissions.contains(area + "_VIEW") || permissions.contains(area + "_MANAGE");
        } else {
            allowed = permissions.contains(area + "_MANAGE");
        }

        if (!allowed) {
            deny(req, res, "Vai trò của bạn chưa được cấp quyền cho chức năng này.");
            return;
        }
        chain.doFilter(request, response);
    }

    /** path trùng khít prefix hoặc nằm dưới prefix (tránh /admin/order khớp nhầm /admin/orders-x). */
    private static boolean matches(String path, String prefix) {
        return path.equals(prefix) || path.startsWith(prefix + "/");
    }
}
