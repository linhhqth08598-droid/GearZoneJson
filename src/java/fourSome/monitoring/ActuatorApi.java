package fourSome.monitoring;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.FilterConfig;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.annotation.WebListener;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpServletResponseWrapper;
import java.io.IOException;
import java.lang.management.ManagementFactory;
import java.lang.management.MemoryMXBean;
import java.lang.management.ThreadMXBean;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;

/** Lightweight health and metrics endpoints for external uptime checks. */
@WebListener
public class ActuatorApi implements ServletContextListener {
    private static final Gson GSON = new GsonBuilder().disableHtmlEscaping().create();
    private static final AtomicLong REQUEST_COUNT = new AtomicLong();
    private static final AtomicLong ERROR_COUNT = new AtomicLong();
    private static final AtomicLong TOTAL_TIME_NANOS = new AtomicLong();
    private static volatile long START_TIME;

    @Override
    public void contextInitialized(ServletContextEvent event) {
        START_TIME = System.currentTimeMillis();
        event.getServletContext().log("GearZone Actuator initialized");
    }

    @Override
    public void contextDestroyed(ServletContextEvent event) {
        event.getServletContext().log("GearZone Actuator stopped");
    }

    @WebFilter("/*")
    public static class MetricsFilter implements Filter {
        @Override public void init(FilterConfig config) { }

        @Override
        public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
                throws IOException, ServletException {
            REQUEST_COUNT.incrementAndGet();
            long started = System.nanoTime();
            StatusResponseWrapper wrapped = new StatusResponseWrapper((HttpServletResponse) response);
            try {
                chain.doFilter(request, wrapped);
            } finally {
                TOTAL_TIME_NANOS.addAndGet(System.nanoTime() - started);
                if (wrapped.getStatus() >= 400) ERROR_COUNT.incrementAndGet();
            }
        }

        @Override public void destroy() { }
    }

    private static class StatusResponseWrapper extends HttpServletResponseWrapper {
        private int status = SC_OK;
        StatusResponseWrapper(HttpServletResponse response) { super(response); }

        @Override public void setStatus(int value) {
            status = value;
            super.setStatus(value);
        }

        @Override public void sendError(int value) throws IOException {
            status = value;
            super.sendError(value);
        }

        @Override public void sendError(int value, String message) throws IOException {
            status = value;
            super.sendError(value, message);
        }

        @Override public void sendRedirect(String location) throws IOException {
            status = SC_FOUND;
            super.sendRedirect(location);
        }

        @Override public int getStatus() { return status; }
    }

    @WebServlet(urlPatterns = {"/actuator", "/actuator/*"})
    public static class ActuatorServlet extends HttpServlet {
        @Override
        protected void doGet(HttpServletRequest request, HttpServletResponse response)
                throws IOException {
            String path = request.getPathInfo();
            if (path == null || "/".equals(path)) {
                Map<String, String> endpoints = new LinkedHashMap<>();
                for (String endpoint : new String[]{"health", "info", "metrics", "prometheus", "threads", "env"}) {
                    endpoints.put(endpoint, request.getContextPath() + "/actuator/" + endpoint);
                }
                writeJson(response, endpoints);
                return;
            }

            switch (path) {
                case "/health": handleHealth(response); break;
                case "/info": handleInfo(response); break;
                case "/metrics": writeJson(response, getMetrics()); break;
                case "/prometheus": handlePrometheus(response); break;
                case "/threads": handleThreads(response); break;
                case "/env": handleEnvironment(response); break;
                default:
                    if (path.startsWith("/metrics/")) {
                        String name = path.substring("/metrics/".length());
                        Object value = getMetrics().get(name);
                        if (value == null) {
                            response.sendError(HttpServletResponse.SC_NOT_FOUND);
                            return;
                        }
                        Map<String, Object> detail = new LinkedHashMap<>();
                        detail.put("name", name);
                        detail.put("value", value);
                        writeJson(response, detail);
                    } else {
                        response.sendError(HttpServletResponse.SC_NOT_FOUND);
                    }
            }
        }

        private void handleHealth(HttpServletResponse response) throws IOException {
            Runtime runtime = Runtime.getRuntime();
            long used = runtime.totalMemory() - runtime.freeMemory();
            long max = runtime.maxMemory();
            double usage = max > 0 ? (double) used / max : 0.0;
            boolean healthy = usage < 0.90;

            Map<String, Object> memory = new LinkedHashMap<>();
            memory.put("status", healthy ? "UP" : "DOWN");
            memory.put("used", used);
            memory.put("max", max);
            memory.put("usagePercent", Math.round(usage * 10000.0) / 100.0);

            Map<String, Object> jvm = new LinkedHashMap<>();
            jvm.put("status", "UP");
            Map<String, Object> components = new LinkedHashMap<>();
            components.put("jvm", jvm);
            components.put("memory", memory);

            Map<String, Object> result = new LinkedHashMap<>();
            result.put("status", healthy ? "UP" : "DOWN");
            result.put("components", components);
            response.setStatus(healthy ? HttpServletResponse.SC_OK : 503);
            writeJson(response, result);
        }

        private void handleInfo(HttpServletResponse response) throws IOException {
            Map<String, Object> app = new LinkedHashMap<>();
            app.put("name", "GearZone");
            app.put("version", "1.0.0");
            app.put("framework", "Java Servlet/JSP");
            app.put("storage", "GitHub JSON");

            Map<String, Object> java = new LinkedHashMap<>();
            java.put("version", System.getProperty("java.version"));
            java.put("vendor", System.getProperty("java.vendor"));

            Map<String, Object> result = new LinkedHashMap<>();
            result.put("app", app);
            result.put("java", java);
            writeJson(response, result);
        }

        private Map<String, Object> getMetrics() {
            Runtime runtime = Runtime.getRuntime();
            MemoryMXBean memory = ManagementFactory.getMemoryMXBean();
            ThreadMXBean threads = ManagementFactory.getThreadMXBean();
            Map<String, Object> metrics = new LinkedHashMap<>();
            metrics.put("http.server.requests", REQUEST_COUNT.get());
            metrics.put("http.server.errors", ERROR_COUNT.get());
            metrics.put("http.server.duration.total", TOTAL_TIME_NANOS.get() / 1_000_000.0);
            metrics.put("jvm.memory.used", memory.getHeapMemoryUsage().getUsed());
            metrics.put("jvm.memory.max", memory.getHeapMemoryUsage().getMax());
            metrics.put("jvm.threads.live", threads.getThreadCount());
            metrics.put("jvm.threads.daemon", threads.getDaemonThreadCount());
            metrics.put("system.cpu.count", runtime.availableProcessors());
            metrics.put("jvm.uptime", ManagementFactory.getRuntimeMXBean().getUptime());
            metrics.put("app.uptime", Math.max(0L, System.currentTimeMillis() - START_TIME));
            return metrics;
        }

        private void handlePrometheus(HttpServletResponse response) throws IOException {
            response.setContentType("text/plain; version=0.0.4; charset=UTF-8");
            for (Map.Entry<String, Object> entry : getMetrics().entrySet()) {
                String name = entry.getKey().replace('.', '_').replace('-', '_');
                response.getWriter().println("# TYPE " + name + " gauge");
                response.getWriter().println(name + " " + entry.getValue());
            }
        }

        private void handleThreads(HttpServletResponse response) throws IOException {
            ThreadMXBean bean = ManagementFactory.getThreadMXBean();
            Map<String, Object> result = new LinkedHashMap<>();
            result.put("threadCount", bean.getThreadCount());
            result.put("daemonCount", bean.getDaemonThreadCount());
            result.put("peakThreadCount", bean.getPeakThreadCount());
            // Do not expose thread names or stack traces on a public endpoint.
            writeJson(response, result);
        }

        private void handleEnvironment(HttpServletResponse response) throws IOException {
            Map<String, Object> result = new LinkedHashMap<>();
            result.put("java.version", System.getProperty("java.version"));
            result.put("java.vendor", System.getProperty("java.vendor"));
            result.put("os.name", System.getProperty("os.name"));
            result.put("os.arch", System.getProperty("os.arch"));
            result.put("available.processors", Runtime.getRuntime().availableProcessors());
            // Never expose environment variables, credentials, or server filesystem paths.
            writeJson(response, result);
        }

        private void writeJson(HttpServletResponse response, Object data) throws IOException {
            response.setContentType("application/json");
            response.setCharacterEncoding("UTF-8");
            response.getWriter().write(GSON.toJson(data));
        }
    }
}
