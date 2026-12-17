package fourSome.filter;

import fourSome.util.GitHubJsonStore;
import jakarta.servlet.DispatcherType;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.FilterConfig;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.util.Collection;

/**
 * Admin-only manual trigger for a repository-wide RAM cache refresh.
 * The request continues immediately; GitHub I/O runs on the shared background worker.
 */
@WebFilter(urlPatterns = "/*", dispatcherTypes = DispatcherType.REQUEST)
public final class GitHubJsonRefreshFilter implements Filter {

    @Override
    public void init(FilterConfig filterConfig) {
        // No per-filter worker: GitHubJsonStore owns one shared refresh thread.
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        if (request instanceof HttpServletRequest) {
            HttpServletRequest http = (HttpServletRequest) request;
            if ("GET".equalsIgnoreCase(http.getMethod())
                    && "1".equals(http.getParameter("refresh"))
                    && isAdmin(http.getSession(false))) {
                GitHubJsonStore.forceRefreshAsync();
            }
        }
        chain.doFilter(request, response);
    }

    private boolean isAdmin(HttpSession session) {
        if (session == null) return false;
        Object value = session.getAttribute("userRoles");
        if (!(value instanceof Collection<?>)) return false;
        Collection<?> roles = (Collection<?>) value;
        return roles.contains("ADMIN") || roles.contains("OWNER")
                || roles.contains("STAFF") || roles.contains("SALES")
                || roles.contains("WAREHOUSE") || roles.contains("TECHNICIAN")
                || roles.contains("CONSULTANT") || roles.contains("CSKH");
    }
}
