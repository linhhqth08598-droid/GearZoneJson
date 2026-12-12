package khanhnb08894.controller;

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
        response.setContentType("text/html;charset=UTF-8");

        int minIdleDays = parseIdleDays(request.getParameter("idleDays"));
        String keyword = request.getParameter("keyword");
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

        // Tìm theo SKU hoặc tên linh kiện trước khi phân trang.
        Map<Integer, Parts> partsById = new HashMap<>();
        for (Parts part : allParts) {
            partsById.put(part.getPartId(), part);
        }
        List<Inventory> filteredInventory = new ArrayList<>();
        String normalizedKeyword = keyword == null ? "" : keyword.trim().toLowerCase(java.util.Locale.ROOT);
        for (Inventory item : allInventory) {
            Parts part = partsById.get(item.getPartId());
            if (normalizedKeyword.isEmpty()
                    || (part != null && ((part.getProductCode() != null
                    && part.getProductCode().toLowerCase(java.util.Locale.ROOT).contains(normalizedKeyword))
                    || (part.getPartName() != null
                    && part.getPartName().toLowerCase(java.util.Locale.ROOT).contains(normalizedKeyword))))) {
                filteredInventory.add(item);
            }
        }

        // ID linh kiện mới nhất hiển thị trước; ID giảm dần.
        filteredInventory.sort(java.util.Comparator.comparing(
                Inventory::getPartId,
                java.util.Comparator.nullsLast(java.util.Comparator.reverseOrder())));

        PaginationUtil pagination = new PaginationUtil(request.getParameter("page"), 10, filteredInventory.size());
        request.setAttribute("inventoryList", pagination.slice(filteredInventory));
        request.setAttribute("pagination", pagination);
        String paginationUrl = "/admin/inventory";
        if (!normalizedKeyword.isEmpty()) {
            paginationUrl += "?keyword=" + URLEncoder.encode(keyword.trim(), StandardCharsets.UTF_8);
        }
        request.setAttribute("paginationUrl", paginationUrl);
        request.setAttribute("paramKeyword", keyword);
        request.setAttribute("partsList", allParts);
        request.setAttribute("categorySummary", inventoryService.getCategoryStockSummary());
        request.setAttribute("lowStockItems", inventoryService.getLowOrOutOfStockItems());
        request.setAttribute("agingStockItems", inventoryService.getAgingStockItems(minIdleDays));
        request.setAttribute("paramIdleDays", minIdleDays);
        request.setAttribute("serialMismatchReport", inventoryService.getSerialMismatchReport());

        request.getRequestDispatcher("/views/khanhnb08894/admin/inventory.jsp").forward(request, response);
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
            if ("adjustStock".equals(action)) {
                int partId = Integer.parseInt(request.getParameter("partId"));
                String txType = request.getParameter("txType");
                int deltaQty = Integer.parseInt(request.getParameter("deltaQty"));
                String reason = request.getParameter("reason");
                String rawSerials = request.getParameter("serialNumbers");
                List<String> serialNumbers = rawSerials == null ? List.of() : java.util.Arrays.stream(rawSerials.split("\\R"))
                        .map(String::trim).filter(value -> !value.isEmpty()).toList();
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
