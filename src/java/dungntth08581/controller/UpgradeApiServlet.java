package dungntth08581.controller;

import dungntth08581.service.UpgradePCService;
import fourSome.model.UserCurrentPcs;
import fourSome.model.Users;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.io.PrintWriter;

@WebServlet(name = "UpgradeApiServlet", urlPatterns = {"/api/upgrade/*"})
public class UpgradeApiServlet extends HttpServlet {

    private final UpgradePCService upgradeService = new UpgradePCService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        response.setContentType("application/json;charset=UTF-8");
        HttpSession session = request.getSession(false);
        Users user = session != null ? (Users) session.getAttribute("loggedUser") : null;
        if (user == null) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            try (PrintWriter out = response.getWriter()) {
                out.print("{\"status\":\"error\",\"message\":\"Vui lòng đăng nhập để phân tích nâng cấp PC.\"}");
            }
            return;
        }

        UserCurrentPcs pc = upgradeService.getActiveCurrentPc(user.getUserId());
        if (pc == null) {
            try (PrintWriter out = response.getWriter()) {
                out.print("{\"status\":\"ok\",\"hasCurrentPc\":false,\"plans\":[]}");
            }
            return;
        }

        UpgradePCService.UpgradeAnalysis analysis = upgradeService.analyzePc(pc);
        StringBuilder sb = new StringBuilder();
        sb.append("{\"status\":\"ok\",\"hasCurrentPc\":true");
        sb.append(",\"bottleneckCategory\":\"").append(escapeJson(analysis.getBottleneckCategory())).append("\"");
        sb.append(",\"bottleneckSummary\":\"").append(escapeJson(analysis.getBottleneckSummary())).append("\"");
        sb.append(",\"currentTotalScore\":").append(analysis.getCurrentTotalScore());
        sb.append(",\"currentPcValue\":").append(analysis.getCurrentPcValue());
        sb.append(",\"plans\":[");
        if (analysis.getPlans() != null) {
            for (int i = 0; i < analysis.getPlans().size(); i++) {
                UpgradePCService.UpgradePlanOption opt = analysis.getPlans().get(i);
                if (i > 0) sb.append(",");
                sb.append("{");
                sb.append("\"planType\":\"").append(escapeJson(opt.getPlanType())).append("\",");
                sb.append("\"planLabel\":\"").append(escapeJson(opt.getPlanLabel())).append("\",");
                sb.append("\"estimatedCost\":").append(opt.getEstimatedCost()).append(",");
                sb.append("\"estimatedGainPercent\":").append(opt.getEstimatedGainPercent()).append(",");
                sb.append("\"currentScore\":").append(opt.getCurrentScore()).append(",");
                sb.append("\"projectedScore\":").append(opt.getProjectedScore()).append(",");
                sb.append("\"selected\":").append(opt.isSelected());
                sb.append("}");
            }
        }
        sb.append("]}");
        try (PrintWriter out = response.getWriter()) {
            out.print(sb.toString());
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        response.setContentType("application/json;charset=UTF-8");
        HttpSession session = request.getSession(false);
        Users user = session != null ? (Users) session.getAttribute("loggedUser") : null;
        if (user == null) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            try (PrintWriter out = response.getWriter()) {
                out.print("{\"status\":\"error\",\"message\":\"Vui lòng đăng nhập.\"}");
            }
            return;
        }
        String planType = request.getParameter("planType");
        if (planType == null || planType.isBlank()) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            try (PrintWriter out = response.getWriter()) {
                out.print("{\"status\":\"error\",\"message\":\"Thiếu planType.\"}");
            }
            return;
        }
        try {
            boolean addToCart = "true".equalsIgnoreCase(request.getParameter("addToCart"));
            var created = upgradeService.applyPlanAndCreateBuild(user.getUserId(), planType.trim(), addToCart);
            try (PrintWriter out = response.getWriter()) {
                out.print("{\"status\":\"ok\",\"buildId\":" + created.getBuildId() + ",\"totalPrice\":" + created.getTotalPrice() + "}");
            }
        } catch (Exception ex) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            try (PrintWriter out = response.getWriter()) {
                out.print("{\"status\":\"error\",\"message\":\"" + escapeJson(ex.getMessage()) + "\"}");
            }
        }
    }

    private static String escapeJson(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r");
    }
}
