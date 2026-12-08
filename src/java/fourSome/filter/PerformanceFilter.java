package fourSome.filter;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.FilterConfig;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Locale;

@WebFilter("/*")
public class PerformanceFilter implements Filter {

    @Override
    public void init(FilterConfig filterConfig) throws ServletException {
        // No initialization required.
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        String uri = req.getRequestURI();

        // Bỏ qua tài nguyên tĩnh và endpoint đồng bộ nền để log tập trung vào request web.
        if (isStaticResource(uri) || uri.contains("/api/sync-state")) {
            chain.doFilter(request, response);
            return;
        }

        long startTime = System.nanoTime();
        try {
            chain.doFilter(request, response);
        } finally {
            double elapsedMs = (System.nanoTime() - startTime) / 1_000_000.0;
            String query = req.getQueryString() != null ? "?" + req.getQueryString() : "";
            int status = response instanceof HttpServletResponse
                    ? ((HttpServletResponse) response).getStatus() : 0;

            System.out.printf(Locale.ROOT,
                    "[PERF] %s %s%s -> Tổng thời gian xử lý request: %.2f ms | HTTP %d%n",
                    req.getMethod(), uri, query, elapsedMs, status);
        }
    }

    private boolean isStaticResource(String uri) {
        String path = uri.toLowerCase(Locale.ROOT);
        return path.endsWith(".css")
                || path.endsWith(".js")
                || path.endsWith(".png")
                || path.endsWith(".jpg")
                || path.endsWith(".jpeg")
                || path.endsWith(".gif")
                || path.endsWith(".webp")
                || path.endsWith(".svg")
                || path.endsWith(".ico")
                || path.endsWith(".woff")
                || path.endsWith(".woff2")
                || path.endsWith(".ttf")
                || path.endsWith(".map");
    }

    @Override
    public void destroy() {
        // No resources to release.
    }
}
