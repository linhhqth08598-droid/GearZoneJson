package khanhnb08894.controller;

import fourSome.model.CompatibilityResult;
import fourSome.model.Users;
import khanhnb08894.service.CompatibilityService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.HashMap;
import java.util.Map;

@WebServlet(name = "CompatibilityApiServlet", urlPatterns = {"/api/compatibility"})
public class CompatibilityApiServlet extends HttpServlet {

    private final CompatibilityService compatibilityService = new CompatibilityService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        Map<String, Integer> parts = new HashMap<>();
        String[] partTypes = {"cpu", "main", "ram", "ramQty", "vga", "ssd", "ssdQty",
            "hdd", "hddQty", "m2Count", "sataCount", "psu", "case", "cooler", "monitor"};

        for (String type : partTypes) {
            String raw = request.getParameter(type);
            if (raw == null || raw.trim().isEmpty()) {
                continue;
            }

            final int value;
            try {
                value = Integer.parseInt(raw.trim());
            } catch (NumberFormatException ex) {
                writeInputError(response, "Tham số " + type + " phải là số nguyên.");
                return;
            }

            boolean quantity = type.endsWith("Qty") || "m2Count".equals(type) || "sataCount".equals(type);
            if ((quantity && value < 0) || (!quantity && value <= 0)) {
                writeInputError(response, quantity
                        ? "Tham số " + type + " không được âm."
                        : "Mã linh kiện " + type + " phải là số nguyên dương.");
                return;
            }
            parts.put(type, value);
        }

        Integer userId = null;
        HttpSession session = request.getSession(false);
        if (session != null && session.getAttribute("loggedUser") instanceof Users u) {
            userId = u.getUserId();
        }

        Integer buildId = null;
        String rawBuildId = request.getParameter("buildId");
        if (rawBuildId != null && !rawBuildId.trim().isEmpty()) {
            try {
                buildId = Integer.parseInt(rawBuildId.trim());
            } catch (NumberFormatException ex) {
                writeInputError(response, "Tham số buildId phải là số nguyên.");
                return;
            }
            if (buildId <= 0) {
                writeInputError(response, "Tham số buildId phải là số nguyên dương.");
                return;
            }
        }

        CompatibilityResult result = compatibilityService.checkBuild(parts, userId, buildId);
        StringBuilder json = new StringBuilder();
        json.append("{");
        json.append("\"compatible\": ").append(result.isCompatible()).append(",");
        json.append("\"estimatedSystemWattage\": ").append(result.getEstimatedSystemWattage()).append(",");
        json.append("\"recommendedPsuWattage\": ").append(result.getRecommendedPsuWattage()).append(",");
        json.append("\"errors\": [");
        for (int i = 0; i < result.getErrors().size(); i++) {
            json.append("\"").append(escapeJson(result.getErrors().get(i))).append("\"");
            if (i < result.getErrors().size() - 1) json.append(",");
        }
        json.append("],");
        json.append("\"warnings\": [");
        for (int i = 0; i < result.getWarnings().size(); i++) {
            json.append("\"").append(escapeJson(result.getWarnings().get(i))).append("\"");
            if (i < result.getWarnings().size() - 1) json.append(",");
        }
        json.append("]}");

        try (PrintWriter out = response.getWriter()) {
            out.print(json.toString());
            out.flush();
        }
    }

    private void writeInputError(HttpServletResponse response, String message) throws IOException {
        response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
        try (PrintWriter out = response.getWriter()) {
            out.print("{\"compatible\":false,\"errors\":[\"" + escapeJson(message)
                    + "\"],\"warnings\":[]}");
        }
    }

    private String escapeJson(String value) {
        if (value == null) return "";
        return value.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", " ")
                .replace("\r", " ");
    }
}
