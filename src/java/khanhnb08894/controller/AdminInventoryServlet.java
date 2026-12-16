package khanhnb08894.controller;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import fourSome.util.JsonTableAccess;
import fourSome.model.Users;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import fourSome.model.Inventory;
import fourSome.model.Parts;
import fourSome.util.PaginationUtil;
import khanhnb08894.dao.PartsDAO;
import khanhnb08894.service.InventoryService;

/**
 * Quản lý tồn kho, điều chỉnh kiểm kê/lỗi/thất thoát và thống kê danh mục (Module D).
 */
@WebServlet(name = "AdminInventoryServlet", urlPatterns = {"/admin/inventory"})
public class AdminInventoryServlet extends HttpServlet {

    private final InventoryService inventoryService = new InventoryService();
    private final PartsDAO partsDAO = new PartsDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        String ajaxAction = request.getParameter("action");
        if ("listAvailableSerials".equals(ajaxAction)) {
            response.setContentType("application/json;charset=UTF-8");
            int partId = parsePositiveInt(request.getParameter("partId"));
            response.getWriter().write(new Gson().toJson(inventoryService.getAvailableSerials(partId)));
            return;
        }
        response.setContentType("text/html;charset=UTF-8");

        int minIdleDays = parseIdleDays(request.getParameter("idleDays"));
        String keyword = request.getParameter("keyword");
        Integer categoryFilter = parsePositiveIntOrNull(request.getParameter("categoryId"));
        Integer brandFilter = parsePositiveIntOrNull(request.getParameter("brandId"));
        String stockFilter = request.getParameter("stockStatus");
        if (stockFilter == null || !java.util.Set.of("ALL", "STABLE", "LOW", "OUT").contains(stockFilter)) stockFilter = "ALL";
        List<Inventory> allInventory = inventoryService.getAllInventory();
        // Một số bản ghi JSON cũ có thể lặp part_id. Gộp để mỗi linh kiện chỉ xuất hiện một dòng.
        Map<Integer, Inventory> consolidatedInventory = new LinkedHashMap<>();
        for (Inventory current : allInventory) {
            if (current == null || current.getPartId() == null) continue;
            Inventory first = consolidatedInventory.get(current.getPartId());
            if (first == null) consolidatedInventory.put(current.getPartId(), current);
            else {
                first.setStockQuantity(nvl(first.getStockQuantity()) + nvl(current.getStockQuantity()));
                first.setReservedQuantity(nvl(first.getReservedQuantity()) + nvl(current.getReservedQuantity()));
                first.setDamagedQuantity(nvl(first.getDamagedQuantity()) + nvl(current.getDamagedQuantity()));
                first.setLowStockThreshold(Math.max(nvl(first.getLowStockThreshold()), nvl(current.getLowStockThreshold())));
            }
        }
        allInventory = new ArrayList<>(consolidatedInventory.values());
        List<Parts> allParts = partsDAO.getAllWithImages();
        allParts.removeIf(part -> {
            String code = part == null || part.getProductCode() == null ? "" : part.getProductCode().trim().toUpperCase(java.util.Locale.ROOT);
            return code.startsWith("TEST_QA_") || code.startsWith("TEST_QA_FIXTURE_") || code.startsWith("QA_R12_");
        });

        Map<Integer, Parts> partsById = new HashMap<>();
        Map<Integer, String> categoryNames = new LinkedHashMap<>();
        Map<Integer, String> brandNames = new LinkedHashMap<>();
        for (Parts part : allParts) partsById.put(part.getPartId(), part);
        try {
            for (JsonElement element : JsonTableAccess.rows("categories")) {
                JsonObject row = element.getAsJsonObject();
                categoryNames.put(row.get("category_id").getAsInt(), row.get("category_name").getAsString());
            }
            for (JsonElement element : JsonTableAccess.rows("brands")) {
                JsonObject row = element.getAsJsonObject();
                brandNames.put(row.get("brand_id").getAsInt(), row.get("brand_name").getAsString());
            }
        } catch (Exception ex) {
            System.err.println("[AdminInventoryServlet] Không tải được danh mục/hãng lọc kho: " + ex.getMessage());
        }
        List<Map<String,Object>> categoryOptions = new ArrayList<>();
        List<Map<String,Object>> brandOptions = new ArrayList<>();
        java.util.Set<Integer> usedCategories = new java.util.TreeSet<>();
        java.util.Set<Integer> usedBrands = new java.util.TreeSet<>();
        for (Parts part : allParts) {
            if (part.getCategoryId() != null) usedCategories.add(part.getCategoryId());
            if (part.getBrandId() != null) usedBrands.add(part.getBrandId());
        }
        for (Integer id : usedCategories) {
            Map<String,Object> option = new LinkedHashMap<>();
            option.put("id", id); option.put("name", categoryNames.getOrDefault(id, "Danh mục #" + id));
            categoryOptions.add(option);
        }
        for (Integer id : usedBrands) {
            Map<String,Object> option = new LinkedHashMap<>();
            option.put("id", id); option.put("name", brandNames.getOrDefault(id, "Hãng #" + id));
            brandOptions.add(option);
        }

        // Áp dụng đồng thời từ khóa, danh mục, hãng và tình trạng tồn trước khi phân trang.
        List<Inventory> filteredInventory = new ArrayList<>();
        String normalizedKeyword = keyword == null ? "" : keyword.trim().toLowerCase(java.util.Locale.ROOT);
        for (Inventory item : allInventory) {
            Parts part = partsById.get(item.getPartId());
            if (part == null) continue;
            if (!normalizedKeyword.isEmpty()
                    && !(part.getProductCode() != null && part.getProductCode().toLowerCase(java.util.Locale.ROOT).contains(normalizedKeyword))
                    && !(part.getPartName() != null && part.getPartName().toLowerCase(java.util.Locale.ROOT).contains(normalizedKeyword))) continue;
            if (categoryFilter != null && !categoryFilter.equals(part.getCategoryId())) continue;
            if (brandFilter != null && !brandFilter.equals(part.getBrandId())) continue;
            int available = Math.max(0, nvl(item.getStockQuantity()) - nvl(item.getReservedQuantity()) - nvl(item.getDamagedQuantity()));
            int threshold = item.getLowStockThreshold() != null && item.getLowStockThreshold() > 0 ? item.getLowStockThreshold() : 5;
            if ("STABLE".equals(stockFilter) && available < threshold) continue;
            if ("LOW".equals(stockFilter) && (available <= 0 || available >= threshold)) continue;
            if ("OUT".equals(stockFilter) && available > 0) continue;
            filteredInventory.add(item);
        }

        filteredInventory.sort(java.util.Comparator.comparing(
                Inventory::getPartId,
                java.util.Comparator.nullsLast(java.util.Comparator.reverseOrder())));

        PaginationUtil pagination = new PaginationUtil(request.getParameter("page"), 10, filteredInventory.size());
        request.setAttribute("inventoryList", pagination.slice(filteredInventory));
        request.setAttribute("pagination", pagination);
        String paginationUrl = buildInventoryFilterUrl(keyword, categoryFilter, brandFilter, stockFilter);
        request.setAttribute("paginationUrl", paginationUrl);
        request.setAttribute("paramKeyword", keyword);
        request.setAttribute("categoryFilter", categoryFilter);
        request.setAttribute("brandFilter", brandFilter);
        request.setAttribute("stockFilter", stockFilter);
        request.setAttribute("inventoryCategories", categoryOptions);
        request.setAttribute("inventoryBrands", brandOptions);
        request.setAttribute("partsList", allParts);
        request.setAttribute("categorySummary", inventoryService.getCategoryStockSummary());
        List<Map<String,Object>> lowStockItems = inventoryService.getLowOrOutOfStockItems();
        PaginationUtil lowStockPagination = new PaginationUtil(request.getParameter("alertPage"), 10, lowStockItems.size());
        request.setAttribute("lowStockItems", lowStockPagination.slice(lowStockItems));
        request.setAttribute("lowStockPagination", lowStockPagination);
        request.setAttribute("lowStockPaginationUrl", paginationUrl);
        request.setAttribute("agingStockItems", inventoryService.getAgingStockItems(minIdleDays));
        request.setAttribute("paramIdleDays", minIdleDays);
        request.setAttribute("serialMismatchReport", inventoryService.getSerialMismatchReport());

        request.getRequestDispatcher("/views/khanhnb08894/admin/inventory.jsp").forward(request, response);
    }

    private int parsePositiveInt(String raw) {
        try { return raw == null ? 0 : Math.max(0, Integer.parseInt(raw.trim())); }
        catch (NumberFormatException ex) { return 0; }
    }

    private Integer parsePositiveIntOrNull(String raw) {
        try { int value = Integer.parseInt(raw == null ? "" : raw.trim()); return value > 0 ? value : null; }
        catch (NumberFormatException ex) { return null; }
    }

    private String buildInventoryFilterUrl(String keyword, Integer categoryId, Integer brandId, String stockStatus) {
        StringBuilder url = new StringBuilder("/admin/inventory");
        List<String> params = new ArrayList<>();
        if (keyword != null && !keyword.isBlank()) params.add("keyword=" + URLEncoder.encode(keyword.trim(), StandardCharsets.UTF_8));
        if (categoryId != null) params.add("categoryId=" + categoryId);
        if (brandId != null) params.add("brandId=" + brandId);
        if (stockStatus != null && !"ALL".equals(stockStatus)) params.add("stockStatus=" + stockStatus);
        if (!params.isEmpty()) url.append("?").append(String.join("&", params));
        return url.toString();
    }

    private int parseIdleDays(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            return 30;
        }
        try {
            return Math.max(1, Integer.parseInt(raw.trim()));
        } catch (NumberFormatException e) {
            return 30;
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        HttpSession session = request.getSession();
        String action = request.getParameter("action");

        try {
            if ("syncInventoryToSerials".equals(action)) {
                int changed = inventoryService.syncInventoryToSerials();
                session.setAttribute("message", "Đã đồng bộ " + changed + " dòng tồn kho theo trạng thái Serial thực tế.");
            } else if ("fillMissingSerials".equals(action)) {
                int partId = Integer.parseInt(request.getParameter("partId"));
                int added = inventoryService.fillMissingSerials(partId);
                session.setAttribute("message", added > 0
                        ? "Đã bổ sung " + added + " Serial IN_STOCK còn thiếu; không thay đổi số tồn kho."
                        : "Linh kiện này không thiếu Serial IN_STOCK.");
            } else if ("adjustStock".equals(action)) {
                int partId = Integer.parseInt(request.getParameter("partId"));
                String txType = request.getParameter("txType");
                int enteredQty = Integer.parseInt(request.getParameter("deltaQty"));
                int deltaQty = enteredQty;
                String reason = request.getParameter("reason");
                String rawSerials = request.getParameter("serialNumbers");
                String[] selected = request.getParameterValues("selectedSerialNumbers");
                List<String> serialNumbers = selected != null ? java.util.Arrays.stream(selected).map(String::trim).filter(value -> !value.isEmpty()).toList()
                        : rawSerials == null ? List.of() : java.util.Arrays.stream(rawSerials.split("\\R")).map(String::trim).filter(value -> !value.isEmpty()).toList();
                if ("ADJUSTMENT_INCREASE".equals(txType)) { txType = "ADJUSTMENT"; deltaQty = Math.abs(enteredQty); }
                else if ("ADJUSTMENT_DECREASE".equals(txType)) { txType = "ADJUSTMENT"; deltaQty = -Math.abs(enteredQty); }
                else if ("DAMAGED".equals(txType) || "LOST".equals(txType)) { deltaQty = Math.abs(enteredQty); }
                Users loggedUser = (Users) session.getAttribute("loggedUser");
                Integer staffId = loggedUser != null ? loggedUser.getUserId() : null;

                if (inventoryService.adjustStock(partId, txType, deltaQty, reason, serialNumbers, staffId)) {
                    session.setAttribute("message", "Đã cập nhật điều chỉnh tồn kho và ghi lịch sử giao dịch.");
                } else {
                    session.setAttribute("error", "Không thể điều chỉnh tồn kho.");
                }
            } else if ("updateAvailabilityStatus".equals(action)) {
                int partId = Integer.parseInt(request.getParameter("partId"));
                if (inventoryService.updateAvailabilityStatus(partId)) {
                    session.setAttribute("message", "Đã cập nhật trạng thái còn hàng cho linh kiện.");
                } else {
                    session.setAttribute("error", "Không thể cập nhật trạng thái: linh kiện không tồn tại hoặc tồn kho bằng 0.");
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
            session.setAttribute("error", "Lỗi điều chỉnh tồn kho: " + e.getMessage());
        }

        response.sendRedirect(request.getContextPath() + "/admin/inventory");
    }

    private static int nvl(Integer value) { return value == null ? 0 : value; }
}
