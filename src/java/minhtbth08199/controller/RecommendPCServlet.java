package minhtbth08199.controller;

import fourSome.model.Users;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import minhtbth08199.dao.UserRequirementsDAO;
import minhtbth08199.service.RecommendPCService;
import minhtbth08199.service.BuildPCService;
import fourSome.model.PcBuilds;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.ArrayList;
import java.util.HashSet;
import fourSome.model.Games;
import khanhnb08894.service.GameService;
import minhtbth08199.dao.UserRequirementGamesDAO;
import minhtbth08199.model.RecommendationOption;

@WebServlet("/recommend-pc")
public class RecommendPCServlet extends HttpServlet {
    private final UserRequirementsDAO dao = new UserRequirementsDAO();
    private final RecommendPCService recommend = new RecommendPCService();
    private final BuildPCService buildService = new BuildPCService();
    private final GameService gameService = new GameService();
    private final UserRequirementGamesDAO requirementGames = new UserRequirementGamesDAO();

    @Override protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        setOptions(request);
        Object flashError = request.getSession().getAttribute("recommendError");
        if (flashError != null) { request.setAttribute("error", flashError); request.getSession().removeAttribute("recommendError"); }
        request.getRequestDispatcher("/views/minhtbth08199/buildpc/recommend.jsp").forward(request, response);
    }

    @Override protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        setOptions(request);
        if ("optimizeBudgetOption".equals(request.getParameter("action"))) {
            optimizeRecommendationBudget(request, response);
            return;
        }
        if ("chooseOption".equals(request.getParameter("action"))) {
            chooseRecommendation(request, response);
            return;
        }
        boolean preset = "true".equals(request.getParameter("preset"));
        try {
            double budget = parseBudget(request.getParameter("budget"));
            if (!Double.isFinite(budget) || budget < 3_000_000 || budget > 500_000_000) throw new IllegalArgumentException("Ngân sách phải từ 3 triệu đến 500 triệu đồng.");
            String gameValue = request.getParameter("gameProfile");
            List<Integer> selectedGameIds = selectedGameIds(request, preset, gameValue);
            String game = preset ? normalizeGameChoice(gameValue) : firstSelectedGameProfile(request);
            if (preset && (game == null || game.isBlank())) {
                throw new IllegalArgumentException("Vui lòng chọn game hợp lệ từ danh sách.");
            }
            String resolution = allowed(request.getParameter("resolution") == null && preset ? "1080p" : request.getParameter("resolution"), "1080p", "1440p", "2K", "4K");
            List<Integer> refreshRates = recommend.availableMonitorRefreshRates();
            List<Integer> ramSizes = recommend.availableRamSizes();
            String fpsValue = request.getParameter("fps");
            if (preset) fpsValue = availableOrPreferred(refreshRates, fpsValue, 144, "màn hình");
            String fps = allowedNumber(fpsValue, refreshRates);
            String purpose = allowed(request.getParameter("purpose"), "gaming", "design", "office", "streaming", "video");
            String ramValue = request.getParameter("ram");
            if (preset) ramValue = availableOrPreferred(ramSizes, ramValue, 16, "RAM");
            int ram = Integer.parseInt(allowedNumber(ramValue, ramSizes));
            String priority = allowed(request.getParameter("priority"), "balanced", "gpu", "cpu", "cost");
            String graphicsPreset = allowedOrDefault(request.getParameter("graphicsPreset"), "HIGH", "LOW", "MEDIUM", "HIGH", "ULTRA");
            String designStyle = allowedOrDefault(request.getParameter("designStyle"), "ANY", "ANY", "MINIMAL", "BLACK", "WHITE", "RGB");
            List<Integer> storageOptions = new ArrayList<>(recommend.availableSsdCapacities());
            storageOptions.add(0, 0);
            String storageValue = request.getParameter("storageGb");
            if (preset && (storageValue == null || storageValue.isBlank())) storageValue = "0";
            int storageGb = Integer.parseInt(allowedNumber(storageValue, storageOptions));

            Users user = (Users) request.getSession().getAttribute("loggedUser");
            boolean wantsRgb = "true".equals(request.getParameter("rgb"));
            if (!preset) {
                List<RecommendationOption> options = new ArrayList<>();
                Set<String> seen = new HashSet<>();
                List<String> variantOrder = new ArrayList<>();
                variantOrder.add(priority);
                for (String candidate : List.of("balanced", "cpu", "gpu", "cost")) {
                    if (!variantOrder.contains(candidate)) variantOrder.add(candidate);
                }
                for (String variant : variantOrder) {
                    try {
                        var parts = recommend.recommend(budget, purpose, variant, game, ram, Integer.parseInt(fps),
                                selectedGameIds, resolution, graphicsPreset, storageGb, wantsRgb, designStyle);
                        String signature = parts.stream().map(p -> Integer.toString(p.getPartId())).sorted().reduce((a, b) -> a + "," + b).orElse("");
                        if (seen.add(signature)) {
                            double total = parts.stream().mapToDouble(recommend::price).sum();
                            options.add(new RecommendationOption(variant, priorityLabel(variant), parts, budget, purpose,
                                    game, ram, Integer.parseInt(fps), selectedGameIds, resolution, graphicsPreset,
                                    storageGb, wantsRgb, designStyle, total));
                        }
                    } catch (IllegalArgumentException unavailableVariant) {
                        System.err.println("[RECOMMEND-PC] Bỏ phương án " + variant + ": " + unavailableVariant.getMessage());
                        // A variant may not fit the stock/budget; keep the other complete options.
                    }
                    if (options.size() == 3) break;
                }
                if (options.isEmpty()) throw new IllegalArgumentException("Kho và ngân sách hiện tại chưa ghép được phương án phù hợp.");
                request.getSession().setAttribute("pendingRecommendationOptions", options);
                request.setAttribute("recommendationOptions", options);
                request.getRequestDispatcher("/views/minhtbth08199/buildpc/recommend.jsp").forward(request, response);
                return;
            }
            // Quick game preset intentionally keeps its one-click flow.
            var suggestedParts = recommend.recommend(budget, purpose, priority, game, ram, Integer.parseInt(fps),
                    selectedGameIds, resolution, graphicsPreset, storageGb, wantsRgb, designStyle);
            RecommendationOption option = new RecommendationOption(priority, priorityLabel(priority), suggestedParts,
                    budget, purpose, game, ram, Integer.parseInt(fps), selectedGameIds, resolution,
                    graphicsPreset, storageGb, wantsRgb, designStyle,
                    suggestedParts.stream().mapToDouble(recommend::price).sum());
            PcBuilds build = createChosenBuild(request, option);

            String quickBuildSelection = preset
                    ? "&gameBudget=" + java.net.URLEncoder.encode(Long.toString((long) budget), java.nio.charset.StandardCharsets.UTF_8)
                        + "&gameProfile=" + java.net.URLEncoder.encode(gameValue, java.nio.charset.StandardCharsets.UTF_8) + "#game-builder"
                    : "";
            response.sendRedirect(request.getContextPath() + "/build-pc?buildId=" + build.getBuildId() + quickBuildSelection);
            return;
        } catch (IllegalArgumentException ex) {
            showError(request, response, preset, ex.getMessage());
        } catch (RuntimeException ex) {
            System.err.println("[RECOMMEND-PC] Không tạo được cấu hình preset=" + preset + ": " + ex.getClass().getName() + ": " + ex.getMessage());
            ex.printStackTrace(System.err);
            showError(request, response, preset, "Chưa tạo được cấu hình. Vui lòng kiểm tra kho linh kiện và thử lại. Mã lỗi: " + ex.getClass().getSimpleName());
        }
    }

    @SuppressWarnings("unchecked")
    private void optimizeRecommendationBudget(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        HttpSession session = request.getSession();
        Object pending = session.getAttribute("pendingRecommendationOptions");
        try {
            int index = Integer.parseInt(request.getParameter("optionIndex"));
            if (!(pending instanceof List<?> list) || index < 0 || index >= list.size()
                    || !(list.get(index) instanceof RecommendationOption option)) {
                throw new IllegalArgumentException("Phương án gợi ý đã hết hạn. Hãy gửi lại nhu cầu.");
            }
            double targetBudget = parseBudget(request.getParameter("targetBudget"));
            if (!Double.isFinite(targetBudget) || targetBudget < 3_000_000 || targetBudget > 500_000_000)
                throw new IllegalArgumentException("Ngân sách tối ưu phải từ 3 triệu đến 500 triệu đồng.");
            List<fourSome.model.Parts> optimizedParts = recommend.recommend(targetBudget, option.getPurpose(), "cost",
                    option.getGame(), option.getRamGb(), option.getRefreshRateHz(), option.getGameIds(),
                    option.getResolution(), option.getGraphicsPreset(), option.getStorageGb(), option.isWantsRgb(), option.getDesignStyle());
            double total = optimizedParts.stream().mapToDouble(recommend::price).sum();
            if (optimizedParts.isEmpty() || total > targetBudget + 0.01)
                throw new IllegalArgumentException("Kho hiện tại chưa có phương án đầy đủ trong ngân sách vừa nhập.");
            RecommendationOption optimized = new RecommendationOption("cost", "Tối ưu theo ngân sách", optimizedParts,
                    targetBudget, option.getPurpose(), option.getGame(), option.getRamGb(), option.getRefreshRateHz(),
                    option.getGameIds(), option.getResolution(), option.getGraphicsPreset(), option.getStorageGb(),
                    option.isWantsRgb(), option.getDesignStyle(), total);
            List<RecommendationOption> updated = new ArrayList<>();
            for (Object item : list) updated.add((RecommendationOption) item);
            updated.set(index, optimized);
            session.setAttribute("pendingRecommendationOptions", updated);
            request.setAttribute("recommendationOptions", updated);
            request.setAttribute("optimizedMessage", "Đã điều chỉnh phương án theo ngân sách " + Math.round(targetBudget) + " ₫.");
            request.getRequestDispatcher("/views/minhtbth08199/buildpc/recommend.jsp").forward(request, response);
        } catch (IllegalArgumentException ex) {
            request.setAttribute("error", ex.getMessage());
            if (pending instanceof List<?>) request.setAttribute("recommendationOptions", pending);
            request.getRequestDispatcher("/views/minhtbth08199/buildpc/recommend.jsp").forward(request, response);
        } catch (RuntimeException ex) {
            request.setAttribute("error", "Không thể tối ưu theo ngân sách vừa nhập. Vui lòng thử mức ngân sách khác.");
            if (pending instanceof List<?>) request.setAttribute("recommendationOptions", pending);
            request.getRequestDispatcher("/views/minhtbth08199/buildpc/recommend.jsp").forward(request, response);
        }
    }

    @SuppressWarnings("unchecked")
    private void chooseRecommendation(HttpServletRequest request, HttpServletResponse response) throws IOException {
        HttpSession session = request.getSession();
        Object pending = session.getAttribute("pendingRecommendationOptions");
        int index;
        try { index = Integer.parseInt(request.getParameter("optionIndex")); }
        catch (RuntimeException e) { response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Phương án không hợp lệ"); return; }
        if (!(pending instanceof List<?> list) || index < 0 || index >= list.size()
                || !(list.get(index) instanceof RecommendationOption option)) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Phương án gợi ý đã hết hạn. Hãy gửi lại nhu cầu.");
            return;
        }
        try {
            PcBuilds build = createChosenBuild(request, option);
            session.removeAttribute("pendingRecommendationOptions");
            response.sendRedirect(request.getContextPath() + "/build-pc?buildId=" + build.getBuildId());
        } catch (IllegalArgumentException e) {
            session.setAttribute("recommendError", e.getMessage());
            response.sendRedirect(request.getContextPath() + "/recommend-pc");
        } catch (RuntimeException e) {
            session.setAttribute("recommendError", "Kho đã thay đổi hoặc không thể tạo build. Hãy tạo lại gợi ý.");
            response.sendRedirect(request.getContextPath() + "/recommend-pc");
        }
    }

    /**
     * Persist a recommendation in batches. The previous implementation made a
     * separate GitHub commit for every requirement field and every selected part.
     * This version prepares four JSON tables in memory and commits each changed
     * table once, instead of performing ~20-30 serial Contents API writes.
     */
    private PcBuilds createChosenBuild(HttpServletRequest request, RecommendationOption option) {
        Users user = (Users) request.getSession().getAttribute("loggedUser");
        for (var part : option.getParts()) {
            if (!buildService.isAvailablePart(part.getPartId()))
                throw new IllegalArgumentException("Linh kiện " + part.getPartName() + " vừa hết hàng. Vui lòng tạo lại gợi ý.");
        }

        String label = "general".equals(option.getGame()) ? purposeLabel(option.getPurpose()) : gameDisplayLabel(option.getGame());
        String buildName = "Build " + label + " - " + (int) (option.getBudget() / 1_000_000)
                + " triệu · " + option.getLabel();
        Integer userId = user == null ? null : user.getUserId();
        Integer profileId = dao.findActiveProfileId(option.getPurpose());
        String note = ("general".equals(option.getGame()) ? "Nhu cầu: " + option.getPurpose() : "Game: " + option.getGame())
                + "; " + option.getResolution() + " ở " + option.getRefreshRateHz() + " Hz; đồ họa "
                + option.getGraphicsPreset() + "; ưu tiên " + option.getPriority() + ".";

        java.util.Map<String, Integer> compatibilityIds = new java.util.HashMap<>();
        double total = 0;
        for (var part : option.getParts()) {
            int category = part.getCategoryId() == null ? 0 : part.getCategoryId();
            String key = switch (category) {
                case 1 -> "cpu"; case 2 -> "main"; case 3 -> "ram"; case 4 -> "vga";
                case 5 -> "ssd"; case 6 -> "hdd"; case 7 -> "psu"; case 8 -> "case"; case 9 -> "cooler"; case 10 -> "monitor"; default -> null;
            };
            if (key != null) compatibilityIds.put(key, part.getPartId());
            total += recommend.price(part);
        }
        boolean compatible = new khanhnb08894.service.CompatibilityService()
                .checkBuild(compatibilityIds).isCompatible();

        byte[] tokenBytes = new byte[24];
        new java.security.SecureRandom().nextBytes(tokenBytes);
        String shareToken = java.util.Base64.getUrlEncoder().withoutPadding().encodeToString(tokenBytes);
        int buildId;
        try (fourSome.util.JsonUnitOfWork uow = fourSome.util.JsonUnitOfWork.begin()) {
            com.google.gson.JsonArray requirements = uow.table("user_requirements");
            com.google.gson.JsonArray requirementGamesRows = uow.table("user_requirement_games");
            com.google.gson.JsonArray builds = uow.table("pc_builds");
            com.google.gson.JsonArray details = uow.table("pc_build_details");

            int requirementId = fourSome.util.JsonTableAccess.nextId(requirements, "requirement_id");
            com.google.gson.JsonObject requirement = new com.google.gson.JsonObject();
            requirement.addProperty("requirement_id", requirementId);
            if (userId == null) requirement.add("user_id", com.google.gson.JsonNull.INSTANCE);
            else requirement.addProperty("user_id", userId);
            if (profileId == null) requirement.add("profile_id", com.google.gson.JsonNull.INSTANCE);
            else requirement.addProperty("profile_id", profileId);
            requirement.addProperty("budget", option.getBudget());
            requirement.addProperty("target_resolution", option.getResolution());
            requirement.addProperty("target_fps", Integer.toString(option.getRefreshRateHz()));
            requirement.addProperty("desired_ram_gb", option.getRamGb());
            requirement.addProperty("desired_storage_gb", option.getStorageGb());
            requirement.addProperty("graphics_preset", option.getGraphicsPreset());
            requirement.addProperty("design_style", option.getDesignStyle());
            requirement.addProperty("wants_rgb", option.isWantsRgb());
            requirement.addProperty("optimize_cost", "cost".equals(option.getPriority()));
            requirement.addProperty("cpu_priority", "cpu".equals(option.getPriority()) ? 5 : "gpu".equals(option.getPriority()) ? 2 : 3);
            requirement.addProperty("gpu_priority", "gpu".equals(option.getPriority()) ? 5 : "cpu".equals(option.getPriority()) ? 2 : 3);
            requirement.addProperty("analysis_note", note);
            requirement.addProperty("status", "COMPLETED");
            requirement.addProperty("created_at", java.time.LocalDateTime.now().toString());
            requirements.add(requirement);

            if (option.getGameIds() != null) {
                for (Integer gameId : new java.util.LinkedHashSet<>(option.getGameIds())) {
                    if (gameId == null) continue;
                    com.google.gson.JsonObject gameRow = new com.google.gson.JsonObject();
                    gameRow.addProperty("requirement_game_id",
                            fourSome.util.JsonTableAccess.nextId(requirementGamesRows, "requirement_game_id"));
                    gameRow.addProperty("requirement_id", requirementId);
                    gameRow.addProperty("game_id", gameId);
                    gameRow.addProperty("status", "ACTIVE");
                    requirementGamesRows.add(gameRow);
                }
            }

            buildId = fourSome.util.JsonTableAccess.nextId(builds, "build_id");
            com.google.gson.JsonObject buildRow = new com.google.gson.JsonObject();
            buildRow.addProperty("build_id", buildId);
            if (userId == null) buildRow.add("user_id", com.google.gson.JsonNull.INSTANCE);
            else buildRow.addProperty("user_id", userId);
            buildRow.addProperty("build_name", buildName);
            buildRow.addProperty("share_token", shareToken);
            buildRow.addProperty("estimated_budget", option.getBudget());
            buildRow.addProperty("total_price", total);
            buildRow.addProperty("is_compatible", compatible);
            buildRow.addProperty("status", "DRAFT");
            buildRow.addProperty("created_at", java.time.LocalDateTime.now().toString());
            builds.add(buildRow);

            for (var part : option.getParts()) {
                com.google.gson.JsonObject detail = new com.google.gson.JsonObject();
                detail.addProperty("build_detail_id", fourSome.util.JsonTableAccess.nextId(details, "build_detail_id"));
                detail.addProperty("build_id", buildId);
                detail.addProperty("part_id", part.getPartId());
                detail.addProperty("quantity", 1);
                detail.addProperty("unit_price", recommend.price(part));
                detail.addProperty("status", "ACTIVE");
                details.add(detail);
            }

            try {
                uow.commit("Create recommended GearZone PC build " + buildId);
            } catch (fourSome.util.JsonUnitOfWork.CommitException e) {
                throw new IllegalStateException("Không thể lưu cấu hình gợi ý đầy đủ lên kho JSON.", e);
            }
        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            throw new IllegalStateException("Không thể tạo cấu hình gợi ý.", e);
        }

        PcBuilds build = buildService.get(buildId);
        if (build == null) throw new IllegalStateException("Đã lưu cấu hình nhưng không đọc lại được build " + buildId + ".");
        if (user == null) {
            @SuppressWarnings("unchecked") Set<Integer> guestIds = (Set<Integer>) request.getSession().getAttribute("guestBuildIds");
            if (guestIds == null) { guestIds = new LinkedHashSet<>(); request.getSession().setAttribute("guestBuildIds", guestIds); }
            guestIds.add(buildId);
        }
        return build;
    }

    private String priorityLabel(String priority) {
        return switch (priority) { case "cpu" -> "Ưu tiên CPU"; case "gpu" -> "Ưu tiên đồ họa"; case "cost" -> "Tối ưu chi phí"; default -> "Cân bằng"; };
    }

    private void showError(HttpServletRequest request, HttpServletResponse response, boolean preset, String message) throws ServletException, IOException {
        if (preset) {
            request.getSession().setAttribute("gameBuildError", message);
            String budget = request.getParameter("budget");
            String game = request.getParameter("gameProfile");
            String selection = (budget == null ? "" : "?gameBudget=" + java.net.URLEncoder.encode(budget, java.nio.charset.StandardCharsets.UTF_8))
                    + (game == null ? "" : (budget == null ? "?" : "&") + "gameProfile=" + java.net.URLEncoder.encode(game, java.nio.charset.StandardCharsets.UTF_8));
            response.sendRedirect(request.getContextPath() + "/build-pc" + selection + "#game-builder");
        } else {
            request.setAttribute("error", message);
            jakarta.servlet.RequestDispatcher dispatcher = request.getRequestDispatcher("/views/minhtbth08199/buildpc/recommend.jsp");
            if (dispatcher == null) {
                response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Application is reloading. Please refresh the page and try again.");
                return;
            }
            dispatcher.forward(request, response);
        }
    }

    private double parseBudget(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            throw new IllegalArgumentException("Vui lòng nhập ngân sách hợp lệ.");
        }
        String cleaned = raw.trim().replaceAll("[\\s.,_₫đĐ]", "");
        try {
            double value = Double.parseDouble(cleaned);
            if (!Double.isFinite(value)) {
                throw new IllegalArgumentException("Ngân sách phải là số hợp lệ.");
            }
            return value;
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Ngân sách phải là số hợp lệ, từ 3 triệu đến 500 triệu đồng.");
        }
    }

    private String normalizeGameChoice(String raw) {
        if (raw == null) {
            throw new IllegalArgumentException("Một lựa chọn không hợp lệ. Vui lòng kiểm tra lại biểu mẫu.");
        }
        String trimmed = raw.trim();
        if (trimmed.isEmpty()) {
            throw new IllegalArgumentException("Một lựa chọn không hợp lệ. Vui lòng kiểm tra lại biểu mẫu.");
        }
        String lower = trimmed.toLowerCase(java.util.Locale.ROOT);
        if ("valorant".equals(lower)) {
            return "valorant";
        }
        if ("lol".equals(lower) || "liên minh huyền thoại".equals(lower)
                || "lien minh huyen thoai".equals(lower) || "league of legends".equals(lower)) {
            return "lol";
        }
        if ("cs2".equals(lower) || "counter-strike 2".equals(lower) || "counter strike 2".equals(lower)) {
            return "cs2";
        }
        if ("minecraft".equals(lower)) return "minecraft";
        if ("pubg".equals(lower) || "pubg: battlegrounds".equals(lower) || "pubg battlegrounds".equals(lower)) return "pubg";
        return trimmed;
    }

    private String gameDisplayLabel(String game) {
        if (game == null || game.isBlank()) {
            return "Gaming";
        }
        return switch (game.toLowerCase(java.util.Locale.ROOT)) {
            case "valorant" -> "Valorant";
            case "lol" -> "Liên Minh Huyền Thoại";
            case "cs2" -> "Counter-Strike 2";
            case "minecraft" -> "Minecraft";
            case "pubg" -> "PUBG: Battlegrounds";
            default -> game;
        };
    }

    private String purposeLabel(String purpose) {
        return switch (purpose) { case "gaming" -> "Gaming"; case "design" -> "Đồ họa"; case "office" -> "Văn phòng"; case "streaming" -> "Livestream"; default -> "Dựng video"; };
    }

    private String allowed(String value, String... choices) {
        if (value != null) for (String choice : choices) if (choice.equals(value)) return value;
        throw new IllegalArgumentException("Một lựa chọn không hợp lệ. Vui lòng kiểm tra lại biểu mẫu.");
    }

    private String allowedNumber(String value, List<Integer> choices) {
        if (value != null) for (Integer choice : choices) if (choice.toString().equals(value)) return value;
        throw new IllegalArgumentException("Mức Hz, dung lượng RAM hoặc SSD không còn phù hợp với danh sách hiện tại. Vui lòng chọn lại.");
    }

    private String allowedOrDefault(String value, String fallback, String... choices) {
        if (value == null || value.isBlank()) return fallback;
        return allowed(value, choices);
    }

    private List<Integer> selectedGameIds(HttpServletRequest request, boolean preset, String presetName) {
        List<Games> active = gameService.getActiveGames();
        Set<Integer> activeIds = new HashSet<>();
        for (Games item : active) activeIds.add(item.getGameId());
        List<Integer> ids = new ArrayList<>();
        if (preset) {
            String normalized = normalizeGameChoice(presetName);
            for (Games item : active) {
                if (normalizeGameChoice(item.getGameName()).equals(normalized)) {
                    ids.add(item.getGameId());
                    break;
                }
            }
            return ids;
        }
        String[] values = request.getParameterValues("gameProfiles");
        if (values == null) return ids;
        if (values.length > 5) throw new IllegalArgumentException("Chỉ chọn tối đa 5 game để gợi ý.");
        for (String value : values) {
            if (value == null || value.isBlank()) continue;
            String profile = normalizeGameChoice(value);
            for (Games item : active) {
                if (normalizeGameChoice(item.getGameName()).equals(profile) && activeIds.contains(item.getGameId())) {
                    if (!ids.contains(item.getGameId())) ids.add(item.getGameId());
                    break;
                }
            }
        }
        return ids;
    }

    private String firstSelectedGameProfile(HttpServletRequest request) {
        String[] values = request.getParameterValues("gameProfiles");
        if (values == null || values.length == 0) return "general";
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return normalizeGameChoice(value);
            }
        }
        return "general";
    }

    private String gameName(int gameId) {
        for (Games item : gameService.getActiveGames()) if (item.getGameId() == gameId) return item.getGameName();
        return "general";
    }

    private String preferredOption(List<Integer> options, int preferred) {
        if (options.contains(preferred)) return Integer.toString(preferred);
        if (options.isEmpty()) throw new IllegalArgumentException("Kho chưa có RAM hoặc màn hình phù hợp để gợi ý.");
        return Integer.toString(options.get(0));
    }

    private String availableOrPreferred(List<Integer> options, String requested, int preferred, String label) {
        if (options.isEmpty()) throw new IllegalArgumentException("Kho chưa có " + label + " phù hợp đang còn hàng.");
        if (requested != null) {
            try {
                int value = Integer.parseInt(requested);
                if (options.contains(value)) return Integer.toString(value);
            } catch (NumberFormatException ignored) {
                // Quick builds derive these values from current stock when the posted choice is stale or malformed.
            }
        }
        return preferredOption(options, preferred);
    }

    private void setOptions(HttpServletRequest request) {
        request.setAttribute("budgetRange", recommend.availableBudgetRange());
        request.setAttribute("fpsOptions", recommend.availableMonitorRefreshRates());
        request.setAttribute("ramOptions", recommend.availableRamSizes());
        request.setAttribute("ssdStorageOptions", recommend.availableSsdCapacities());
        request.setAttribute("games", gameService.getActiveGames());
    }
}
