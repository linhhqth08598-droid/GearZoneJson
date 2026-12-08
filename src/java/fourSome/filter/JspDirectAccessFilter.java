package fourSome.filter;

import jakarta.servlet.DispatcherType;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * Chặn truy cập trực tiếp các JSP trong /views.
 * Các servlet vẫn có thể forward tới JSP; tài nguyên tĩnh như CSS/ảnh vẫn được phục vụ bình thường.
 */
@WebFilter(urlPatterns = {"/views/*"}, dispatcherTypes = {DispatcherType.REQUEST})
public class JspDirectAccessFilter implements Filter {

    @Override
    public void doFilter(jakarta.servlet.ServletRequest request,
            jakarta.servlet.ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest httpRequest = (HttpServletRequest) request;
        HttpServletResponse httpResponse = (HttpServletResponse) response;

        String requestUri = httpRequest.getRequestURI();
        if (requestUri != null && requestUri.toLowerCase(java.util.Locale.ROOT).endsWith(".jsp")) {
            httpResponse.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }

        chain.doFilter(request, response);
    }
}
