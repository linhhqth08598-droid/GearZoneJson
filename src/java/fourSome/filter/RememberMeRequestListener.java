package fourSome.filter;

import fourSome.model.Users;
import fourSome.util.RememberMeToken;
import jakarta.servlet.ServletRequestEvent;
import jakarta.servlet.ServletRequestListener;
import jakarta.servlet.annotation.WebListener;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import java.util.List;
import java.util.Set;
import linhhqth08598.dao.RolePermissionsDAO;
import linhhqth08598.dao.UserRolesDAO;
import linhhqth08598.dao.UsersDAO;

/**
 * Restores the authenticated user before servlet filters run when Tomcat has
 * discarded an in-memory session during idle timeout or application redeploy.
 */
@WebListener
public class RememberMeRequestListener implements ServletRequestListener {
    private final UsersDAO usersDAO = new UsersDAO();
    private final UserRolesDAO userRolesDAO = new UserRolesDAO();
    private final RolePermissionsDAO rolePermissionsDAO = new RolePermissionsDAO();

    @Override
    public void requestInitialized(ServletRequestEvent event) {
        if (!(event.getServletRequest() instanceof HttpServletRequest request)) return;
        if (isStaticResource(request.getRequestURI())) return;

        HttpSession current = request.getSession(false);
        if (current != null && current.getAttribute("loggedUser") != null) return;

        String token = RememberMeToken.readCookie(request);
        Integer userId = RememberMeToken.userIdFrom(token);
        if (userId == null) return;

        Users user = usersDAO.findById(userId);
        if (user == null || !"ACTIVE".equalsIgnoreCase(user.getStatus())
                || !Boolean.TRUE.equals(user.getIsEmailVerified())
                || !RememberMeToken.verify(token, user)) return;

        HttpSession session = request.getSession(true);
        session.setMaxInactiveInterval(30 * 24 * 60 * 60);
        session.setAttribute("loggedUser", user);
        List<String> roles = userRolesDAO.getRoleCodesByUserId(userId);
        Set<String> permissions = rolePermissionsDAO.getPermissionCodesByUserId(userId);
        session.setAttribute("userRoles", roles);
        session.setAttribute("userPermissions", permissions);
    }

    private boolean isStaticResource(String uri) {
        if (uri == null) return false;
        String path = uri.toLowerCase(java.util.Locale.ROOT);
        return path.endsWith(".css") || path.endsWith(".js") || path.endsWith(".png")
                || path.endsWith(".jpg") || path.endsWith(".jpeg") || path.endsWith(".gif")
                || path.endsWith(".svg") || path.endsWith(".ico") || path.endsWith(".webp")
                || path.endsWith(".woff") || path.endsWith(".woff2") || path.endsWith(".ttf")
                || path.endsWith(".map");
    }
}
