package fourSome.filter;

import fourSome.model.Users;
import fourSome.util.RememberMeToken;
import dungntth08581.service.CartService;
import jakarta.servlet.*;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import linhhqth08598.service.NotificationService;

/**
 * Refreshes account badges and the persistent-login cookie for authenticated visitors.
 */
@WebFilter(urlPatterns = {"/*"})
public class UnreadCountFilter implements Filter {

    private final NotificationService service = new NotificationService();
    private final CartService cartService = new CartService();

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse res = (HttpServletResponse) response;

        if ("GET".equalsIgnoreCase(req.getMethod()) && !isStatic(req.getRequestURI())) {
            HttpSession session = req.getSession(false);
            Users user = session == null ? null : (Users) session.getAttribute("loggedUser");
            if (user != null) {
                try {
                    session.setAttribute("unreadCount", service.getUnreadCount(user.getUserId()));
                } catch (Exception e) { /* Không để lỗi đếm thông báo làm hỏng trang. */ }
                try {
                    session.setAttribute("cartCount", cartService.countLines(user.getUserId()));
                } catch (Exception e) { /* Không để lỗi đếm giỏ hàng làm hỏng trang. */ }
            }
        }

        // Gia hạn trước khi response có thể được commit bởi JSP/servlet.
        // Khi người dùng bấm logout, AuthServlet sẽ ghi cookie xóa sau bước này.
        if (!res.isCommitted()) {
            HttpSession activeSession = req.getSession(false);
            Users activeUser = activeSession == null
                    ? null : (Users) activeSession.getAttribute("loggedUser");
            // Cấp cookie cho cả phiên đăng nhập cũ chưa có GZ_REMEMBER, không chỉ cookie đã tồn tại.
            if (activeUser != null) {
                RememberMeToken.writeCookie(req, res, activeUser);
            }
        }

        chain.doFilter(request, response);
    }

    private boolean isStatic(String uri) {
        String u = uri.toLowerCase(java.util.Locale.ROOT);
        return u.endsWith(".css") || u.endsWith(".js") || u.endsWith(".png")
                || u.endsWith(".jpg") || u.endsWith(".jpeg") || u.endsWith(".gif")
                || u.endsWith(".svg") || u.endsWith(".ico") || u.endsWith(".woff")
                || u.endsWith(".woff2") || u.endsWith(".webp") || u.endsWith(".ttf")
                || u.contains("/api/");
    }
}
