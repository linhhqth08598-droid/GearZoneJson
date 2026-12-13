package minhtbth08199.controller;

import java.io.IOException;
import java.io.PrintWriter;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import fourSome.model.Parts;
import fourSome.model.PcBuilds;
import minhtbth08199.dao.BuildPartsDAO;
import minhtbth08199.model.BuildPartItem;
import minhtbth08199.service.BuildPCService;
import khanhnb08894.service.CompatibilityService;
import fourSome.model.CompatibilityResult;

@WebServlet(name = "BuildApiServlet", urlPatterns = {"/api/build/*"})
public class BuildApiServlet extends HttpServlet {
    private final BuildPartsDAO catalog = new BuildPartsDAO();
    private final BuildPCService builds = new BuildPCService();
    private final CompatibilityService compatibility = new CompatibilityService();
    //=============================================================================================================================================
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        response.setContentType("application/json;charset=UTF-8");
        try {
            PrintWriter out = response.getWriter();
            if ("/parts".equals(request.getPathInfo())) {
                int categoryId = Integer.parseInt(request.getParameter("categoryId"));
                List<Parts> parts = catalog.findPickerParts(categoryId, request.getParameter("q"), 20);
                StringBuilder json = new StringBuilder("{\"items\":[");
                for (Parts part : parts) {
                    if (json.charAt(json.length() - 1) != '[') json.append(',');
                    double price = part.getSalePrice() != null ? part.getSalePrice() : part.getBasePrice();
                    int available = catalog.availableQuantity(part.getPartId());
                    json.append("{\"id\":").append(part.getPartId())
                        .append(",\"name\":\"").append(escape(part.getPartName()))
                        .append("\",\"price\":").append(price)
                        .append(",\"availableQuantity\":").append(available)
                        .append(",\"selectable\":").append(available > 0)
                        .append(",\"stockStatus\":\"").append(available > 0 ? "Còn hàng" : "Hết hàng").append("\"}");
                }
                out.print(json.append("]}").toString());

                return;
            }
            if ("/suggest".equals(request.getPathInfo())) {
                int buildId = intParameter(request, "buildId");
                requireAccess(request, buildId);
                out.print(suggestJson(builds.suggest(buildId, intParameter(request, "categoryId"), request.getParameter("mode"),
                        request.getParameter("currentPartId") == null ? null : intParameter(request, "currentPartId"))));
                return;
            }
            if ("/cost".equals(request.getPathInfo())) {
                int buildId = intParameter(request, "buildId");
                requireAccess(request, buildId);
                out.print(costJson(builds.cost(buildId, request.getParameter("assemblyType"))));
                return;
            }
            if ("/state".equals(request.getPathInfo())) {
                int buildId = intParameter(request, "buildId");
                requireAccess(request, buildId);
                out.print(stateJson(buildId));
                return;
            }
            response.setStatus(HttpServletResponse.SC_NOT_FOUND);
            out.print("{\"error\":\"Không tìm thấy API\"}");
        } catch (Exception e) {
            if (!response.isCommitted()) response.resetBuffer();
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            response.getWriter().print("{\"error\":\"" + escape(e.getMessage()) + "\"}");
        }
    }
    //=============================================================================================================================================
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        response.setContentType("application/json;charset=UTF-8");
        try {
            PrintWriter out = response.getWriter();
            int buildId = intParameter(request, "buildId");
            requireAccess(request, buildId);
            String path = request.getPathInfo();
            if ("/part".equals(path)) {
                builds.setPart(buildId, intParameter(request, "partId"), intParameter(request, "quantity"));
                out.print(stateJson(buildId)); return;
            }
            if ("/remove".equals(path)) {
                builds.removePart(buildId, intParameter(request, "partId"));
                out.print(stateJson(buildId)); return;
            }
            if ("/replace".equals(path)) {
                int oldPartId = intParameter(request, "oldPartId");
                int newPartId = intParameter(request, "newPartId");
                int quantity = request.getParameter("quantity") != null ? intParameter(request, "quantity") : 1;
                builds.replacePart(buildId, oldPartId, newPartId, quantity);
                out.print(stateJson(buildId)); return;
            }
            if ("/alternatives".equals(path)) {
                int categoryId = intParameter(request, "categoryId");
                int currentPartId = request.getParameter("currentPartId") != null ? intParameter(request, "currentPartId") : 0;
                String mode = request.getParameter("mode") == null ? "BALANCED" : request.getParameter("mode").trim();
                Double maxPrice = null;
                if (request.getParameter("maxPrice") != null && !request.getParameter("maxPrice").isBlank()) {
                    maxPrice = Double.parseDouble(request.getParameter("maxPrice").trim());
                }
                Integer minPerf = null;
                if (request.getParameter("minPerf") != null && !request.getParameter("minPerf").isBlank()) {
                    minPerf = Integer.parseInt(request.getParameter("minPerf").trim());
                }
                minhtbth08199.service.RecommendPCService recService = new minhtbth08199.service.RecommendPCService();
                Map<String,Integer> currentIds = new HashMap<>();
                int ssdIndex = 0, hddIndex = 0;
                for (BuildPartItem selected : builds.getSelectedParts(buildId)) {
                    int cat = selected.getCategoryId();
                    String key = switch(cat) {
                        case 1 -> "cpu"; case 2 -> "main"; case 3 -> "ram"; case 4 -> "vga";
                        case 5 -> ssdIndex++ == 0 ? "ssd" : "ssd" + (ssdIndex - 1);
                        case 6 -> hddIndex++ == 0 ? "hdd" : "hdd" + (hddIndex - 1);
                        case 7 -> "psu"; case 8 -> "case"; case 9 -> "cooler"; case 10 -> "monitor";
                        default -> null;
                    };
                    if (key != null) currentIds.put(key, selected.getPartId());
                    if (cat == 3) currentIds.put("ramQty", selected.getQuantity());
                    if (cat == 5 || cat == 6) currentIds.put(key + "Qty", selected.getQuantity());
                }
                List<Parts> alts = recService.findReplacementCandidates(categoryId, currentPartId, mode, maxPrice, minPerf, 8, currentIds);
                StringBuilder json = new StringBuilder("{\"items\":[");
                for (Parts part : alts) {
                    if (json.charAt(json.length() - 1) != '[') json.append(',');
                    double pPrice = part.getSalePrice() != null ? part.getSalePrice() : part.getBasePrice();
                    int score = part.getGamingPerformanceScore() == null ? 0 : part.getGamingPerformanceScore();
                    json.append("{\"id\":").append(part.getPartId())
                        .append(",\"name\":\"").append(escape(part.getPartName()))
                        .append("\",\"price\":").append(pPrice)
                        .append(",\"score\":").append(score).append('}');
                }
                if (alts.isEmpty()) json.append("],\"message\":\"Không có linh kiện cùng danh mục còn hàng và tương thích với toàn bộ cấu hình hiện tại. Hãy kiểm tra socket, chuẩn giao tiếp, kích thước, đầu nguồn và tồn kho.\"}");
                else json.append("]}");
                out.print(json.toString());
                return;
            }
            response.setStatus(HttpServletResponse.SC_NOT_FOUND);
            out.print("{\"error\":\"Không tìm thấy API\"}");
        } catch (Exception e) {
            if (!response.isCommitted()) response.resetBuffer();
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            response.getWriter().print("{\"error\":\"" + escape(e.getMessage()) + "\"}");
        }
    }
    //=============================================================================================================================================
    private int intParameter(HttpServletRequest request, String name) {
        try { return Integer.parseInt(request.getParameter(name)); }
        catch (Exception e) { throw new IllegalArgumentException("Tham số " + name + " không hợp lệ"); }
    }
//=============================================================================================================================================
    private String stateJson(int buildId) {
        if (builds.get(buildId) == null) throw new IllegalArgumentException("Cấu hình không tồn tại");
        List<BuildPartItem> selectedParts = builds.getSelectedParts(buildId);
        PcBuilds currentBuild = builds.get(buildId);
        StringBuilder json = new StringBuilder("{\"totalPrice\":").append(currentBuild.getTotalPrice())
                .append(",\"estimatedBudget\":").append(currentBuild.getEstimatedBudget() == null ? "null" : currentBuild.getEstimatedBudget())
                .append(",\"items\":[");
        Map<String, Integer> ids = new HashMap<>();
        Map<Integer, Double> categoryTotals = new java.util.TreeMap<>();
        int ssdIndex = 0, hddIndex = 0;
        for (BuildPartItem item : selectedParts) {
            if (json.charAt(json.length() - 1) != '[') json.append(',');
            json.append("{\"id\":").append(item.getPartId()).append(",\"categoryId\":").append(item.getCategoryId())
                .append(",\"name\":\"").append(escape(item.getPartName())).append("\",\"quantity\":").append(item.getQuantity())
                .append(",\"price\":").append(item.getUnitPrice())
                .append(",\"availableQuantity\":").append(item.getAvailableQuantity())
                .append(",\"stockShortage\":").append(item.getAvailableQuantity() < item.getQuantity()).append('}');
            categoryTotals.merge(item.getCategoryId(), item.getUnitPrice() * item.getQuantity(), Double::sum);
            int category = item.getCategoryId();
            if (category == 5) { String key = ssdIndex == 0 ? "ssd" : "ssd" + ssdIndex; ssdIndex++; ids.put(key, item.getPartId()); ids.put(key + "Qty", item.getQuantity()); }
            else if (category == 6) { String key = hddIndex == 0 ? "hdd" : "hdd" + hddIndex; hddIndex++; ids.put(key, item.getPartId()); ids.put(key + "Qty", item.getQuantity()); }
            else {
                String key = switch (category) {
                    case 1 -> "cpu"; case 2 -> "main"; case 3 -> "ram"; case 4 -> "vga";
                    case 7 -> "psu"; case 8 -> "case"; case 9 -> "cooler"; case 10 -> "monitor"; default -> null;
                };
                if (key != null) ids.put(key, item.getPartId());
            }
            if (category == 3) ids.put("ramQty", item.getQuantity());
        }
        CompatibilityResult result = compatibility.checkBuild(ids);
        for (BuildPartItem item : selectedParts) {
            int category = item.getCategoryId();
            if ((category == 1 || category == 2 || category == 3 || category == 4 || category == 5 || category == 6 || category == 7 || category == 8 || category == 9 || category == 10)
                    && !catalog.hasCompatibilitySpecs(category, item.getPartId())) {
                result.addWarning("Thiếu dữ liệu kỹ thuật của " + item.getPartName() + "; chưa thể xác nhận đầy đủ tính tương thích.");
            }
        }
        boolean inventoryReady = selectedParts.stream().allMatch(item -> item.getAvailableQuantity() >= item.getQuantity());
        json.append("],\"categoryTotals\":[");
        for (Map.Entry<Integer, Double> entry : categoryTotals.entrySet()) {
            if (json.charAt(json.length() - 1) != '[') json.append(',');
            json.append("{\"categoryId\":").append(entry.getKey()).append(",\"amount\":").append(entry.getValue()).append('}');
        }
        json.append("],\"inventoryReady\":").append(inventoryReady).append(",\"compatibility\":{\"compatible\":").append(result.isCompatible())
            .append(",\"estimatedSystemWattage\":").append(result.getEstimatedSystemWattage())
            .append(",\"recommendedPsuWattage\":").append(result.getRecommendedPsuWattage())
            .append(",\"errors\":").append(stringArray(result.getErrors()))
            .append(",\"warnings\":").append(stringArray(result.getWarnings())).append("}}");
        return json.toString();
    }
    //=============================================================================================================================================

    private String suggestJson(BuildPCService.SuggestionResult r) {
        StringBuilder json = new StringBuilder("{\"current\":{\"id\":").append(r.currentPartId)
                .append(",\"name\":\"").append(escape(r.currentName))
                .append("\",\"price\":").append(Math.round(r.currentPrice))
                .append(",\"score\":").append(r.currentScore)
                .append(",\"quantity\":").append(r.quantity).append('}')
                .append(",\"remainingBudget\":").append(Math.round(r.remainingBudget))
                .append(",\"errorsBefore\":").append(r.errorsBefore)
.append(",\"message\":\"").append(escape(r.message)).append("\"")
                .append(",\"items\":[");
        boolean first = true;
        for (BuildPCService.Suggestion s : r.items) {
            if (!first) json.append(',');
            first = false;
            json.append("{\"id\":").append(s.partId)
                .append(",\"name\":\"").append(escape(s.name))
                .append("\",\"price\":").append(Math.round(s.price))
                .append(",\"score\":").append(s.score)
                .append(",\"scoreDelta\":").append(s.scoreDelta)
.append(",\"performancePercent\":").append(r.currentScore > 0 ? Math.round(s.score * 1000.0 / r.currentScore) / 10.0 : 0)
                .append(",\"saving\":").append(Math.round(s.saving))
                .append(",\"errorsAfter\":").append(s.errorsAfter).append('}');
        }
        return json.append("]}").toString();
    }

    private String costJson(BuildPCService.CostSummary c) {
        return new StringBuilder("{\"subtotal\":").append(Math.round(c.subtotal))
                .append(",\"promoDiscount\":").append(Math.round(c.promoDiscount))
                .append(",\"comboDiscount\":").append(Math.round(c.comboDiscount))
                .append(",\"comboName\":\"").append(escape(c.comboName)).append('"')
                .append(",\"fullBuild\":").append(c.fullBuild)
                .append(",\"afterDiscount\":").append(Math.round(c.afterDiscount))
                .append(",\"assemblyType\":\"").append(escape(c.assemblyType)).append('"')
                .append(",\"assemblyFee\":").append(Math.round(c.assemblyFee))
                .append(",\"total\":").append(Math.round(c.totalWithAssembly)).append('}').toString();
    }

    private String stringArray(List<String> values) {
        StringBuilder json = new StringBuilder("[");
        for (String value : values) {
            if (json.length() > 1) json.append(',');
            json.append('"').append(escape(value)).append('"');
        }
        return json.append(']').toString();
    }

    private void requireAccess(HttpServletRequest request, int buildId) {
        PcBuilds build = builds.get(buildId);
        if (build == null || !BuildPCServlet.canAccess(request, build)) {
            throw new IllegalArgumentException("Bạn không có quyền sửa cấu hình này");
        }
    }

    private String escape(String value) {
        if (value == null) return "";
        StringBuilder escaped = new StringBuilder(value.length() + 16);
        for (int i = 0; i < value.length(); i++) {
            char ch = value.charAt(i);
            switch (ch) {
                case '"' -> escaped.append("\\\"");
                case '\\' -> escaped.append("\\\\");
                case '\b' -> escaped.append("\\b");
                case '\f' -> escaped.append("\\f");
                case '\n' -> escaped.append("\\n");
                case '\r' -> escaped.append("\\r");
                case '\t' -> escaped.append("\\t");
                default -> {
                    if (ch < 0x20) escaped.append(String.format("\\u%04x", (int) ch));
                    else escaped.append(ch);
                }
            }
        }
        return escaped.toString();
    }

}
