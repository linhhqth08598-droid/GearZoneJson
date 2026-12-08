package minhtbth08199.controller;

import fourSome.model.PcBuilds;
import fourSome.model.Users;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import khanhnb08894.service.GameService;
import minhtbth08199.dao.UserRequirementsDAO;
import minhtbth08199.service.PresetBuildService;

/** UC 120–122, 125, 126: xem cấu hình mẫu theo nhu cầu, ngân sách, game, khả năng nâng cấp và dùng làm cấu hình của mình. */
@WebServlet(name = "PresetBuildServlet", urlPatterns = {"/build-presets"})
public class PresetBuildServlet extends HttpServlet {

    private static final Map<String, String> PURPOSES = new LinkedHashMap<>();
    private static final Map<String, String> TYPES = new LinkedHashMap<>();
    static {
        PURPOSES.put("gaming", "Gaming");
        PURPOSES.put("design", "Đồ họa / Thiết kế");
        PURPOSES.put("office", "Văn phòng");
        PURPOSES.put("streaming", "Livestream");
        PURPOSES.put("video", "Dựng phim / Video");
        TYPES.put("", "Tất cả");
        TYPES.put(PresetBuildService.BY_NEED, "Theo nhu cầu");
        TYPES.put(PresetBuildService.BY_BUDGET, "Tối ưu chi phí");
        TYPES.put(PresetBuildService.BY_GAME, "Theo game");
        TYPES.put(PresetBuildService.UPGRADABLE, "Dễ nâng cấp");
    }

    private final PresetBuildService service = new PresetBuildService();
    private final UserRequirementsDAO requirements = new UserRequirementsDAO();
    private final GameService gameService = new GameService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        service.refreshAsyncIfStale();

        String type = request.getParameter("type");
        if (type == null || !TYPES.containsKey(type)) type = "";
        String purpose = request.getParameter("purpose");
        Integer profileId = (purpose != null && PURPOSES.containsKey(purpose)) ? requirements.findActiveProfileId(purpose) : null;
        if (purpose != null && !PURPOSES.containsKey(purpose)) purpose = "";

        Double min = null, max = null;
        String budgetRaw = request.getParameter("budget");
        if (budgetRaw != null && !budgetRaw.isBlank()) {
            try {
                String digits = budgetRaw.trim().replaceAll("[^0-9]", "");
                if (!digits.isEmpty()) {
                    double b = Double.parseDouble(digits);
                    // Hỗ trợ URL cũ dạng 10/15/20/25/30 (đơn vị triệu).
                    if (b > 0 && b <= 500) b *= 1_000_000d;
                    if (b >= 3_000_000 && b <= 500_000_000) { min = b; max = b; }
                }
            } catch (NumberFormatException ignored) { }
        }
        Integer gameId = null;
        String gameRaw = request.getParameter("game");
        if (gameRaw != null && !gameRaw.isBlank()) {
            try { gameId = Integer.parseInt(gameRaw.trim()); } catch (NumberFormatException ignored) { }
        }

        request.setAttribute("presets", service.list(type.isEmpty() ? null : type, profileId, min, max, gameId));
        request.setAttribute("purposes", PURPOSES);
        request.setAttribute("types", TYPES);
        request.setAttribute("games", gameService.getActiveGames());
        request.setAttribute("fType", type);
        request.setAttribute("fPurpose", purpose == null ? "" : purpose);
        request.setAttribute("fBudget", budgetRaw == null ? "" : budgetRaw);
        request.setAttribute("fGame", gameId == null ? "" : gameId);
        request.setAttribute("refreshing", PresetBuildService.isRefreshing());
        request.getRequestDispatcher("/views/minhtbth08199/buildpc/preset_builds.jsp").forward(request, response);
    }

    @Override
    @SuppressWarnings("unchecked")
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        HttpSession session = request.getSession();
        String ctx = request.getContextPath();
        Users user = (Users) session.getAttribute("loggedUser");
        int presetId;
        try { presetId = Integer.parseInt(request.getParameter("presetId")); }
        catch (RuntimeException e) { response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Cấu hình mẫu không hợp lệ"); return; }
        try {
            PcBuilds copy = service.useAsOwnBuild(presetId, user == null ? null : user.getUserId());
            if (user == null) {
                Set<Integer> guestIds = (Set<Integer>) session.getAttribute("guestBuildIds");
                if (guestIds == null) { guestIds = new LinkedHashSet<>(); session.setAttribute("guestBuildIds", guestIds); }
                guestIds.add(copy.getBuildId());
            }
            response.sendRedirect(ctx + "/build-pc?buildId=" + copy.getBuildId());
        } catch (IllegalArgumentException e) {
            session.setAttribute("recommendError", e.getMessage());
            response.sendRedirect(ctx + "/build-presets");
        } catch (RuntimeException e) {
            session.setAttribute("recommendError", "Không thể tạo cấu hình từ mẫu. Vui lòng thử lại.");
            response.sendRedirect(ctx + "/build-presets");
        }
    }
}
