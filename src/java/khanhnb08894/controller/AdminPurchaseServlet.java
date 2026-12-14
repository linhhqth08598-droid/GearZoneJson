
package khanhnb08894.controller;

import fourSome.model.Parts;
import fourSome.model.PurchaseOrderDetails;
import fourSome.model.PurchaseOrders;
import fourSome.model.Suppliers;
import fourSome.util.FormInput;
import fourSome.util.PaginationUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import fourSome.util.JsonTableAccess;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.HashMap;
import java.util.Map;
import khanhnb08894.dao.PartsDAO;
import khanhnb08894.service.SupplierService;

/**
 * Quản lý đơn nhập hàng (PO) và lịch sử giao dịch nhà cung cấp (Module E).
 * - Danh sách: tìm kiếm (mã PO / NCC), lọc trạng thái + NCC, phân trang.
 * - Tạo đơn: nhập luôn các dòng linh kiện trong cùng 1 form; mã đơn tự gợi ý.
 */
@WebServlet(name = "AdminPurchaseServlet", urlPatterns = {"/admin/purchase", "/admin/purchases"})
public class AdminPurchaseServlet extends HttpServlet {

    private static final int PAGE_SIZE = 10;

    private SupplierService supplierService;
    private PartsDAO partsDAO;

    @Override
    public void init() throws ServletException {
        supplierService = new SupplierService();
        partsDAO = new PartsDAO();
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        response.setContentType("text/html;charset=UTF-8");

        Integer filterSupplierId = null;
        String supParam = request.getParameter("supplierId");
        if (supParam != null && supParam.trim().matches("\\d+")) {
            int sid = Integer.parseInt(supParam.trim());
            if (sid > 0) {
                filterSupplierId = sid;
            }
        }
        String q = request.getParameter("q") == null ? "" : request.getParameter("q").trim();
        String status = request.getParameter("status") == null ? "" : request.getParameter("status").trim().toUpperCase();
        if (!status.matches("PENDING|CONFIRMED|RECEIVED|CANCELLED")) {
            status = "";
        }

        List<PurchaseOrders> filtered = new ArrayList<>();
        String qLower = q.toLowerCase();
        for (PurchaseOrders po : supplierService.getAllPurchaseOrders()) {
            if (filterSupplierId != null && !filterSupplierId.equals(po.getSupplierId())) continue;
            if (!status.isEmpty() && !status.equalsIgnoreCase(po.getStatus())) continue;
            if (!qLower.isEmpty()) {
                String hay = ((po.getPoCode() == null ? "" : po.getPoCode()) + " "
                        + (po.getNote() == null ? "" : po.getNote()) + " #" + po.getPoId()).toLowerCase();
                if (!hay.contains(qLower)) continue;
            }
            filtered.add(po);
        }
        // Luôn ưu tiên phiếu nhập mới nhất, độc lập với thứ tự vật lý trong JSON.
        filtered.sort(java.util.Comparator.comparing(PurchaseOrders::getPoId,
                java.util.Comparator.nullsLast(java.util.Comparator.reverseOrder())));

        PaginationUtil pagination = new PaginationUtil(request.getParameter("page"), PAGE_SIZE, filtered.size());
        StringBuilder pageUrl = new StringBuilder("/admin/purchases?");
        if (!q.isEmpty()) pageUrl.append("q=").append(URLEncoder.encode(q, StandardCharsets.UTF_8)).append('&');
        if (!status.isEmpty()) pageUrl.append("status=").append(status).append('&');
        if (filterSupplierId != null) pageUrl.append("supplierId=").append(filterSupplierId).append('&');

        Map<Integer, Double> poDetailTotals = new HashMap<>();
        Map<Integer, Integer> poDetailCounts = new HashMap<>();
        try {
            for (JsonElement element : JsonTableAccess.rows("purchase_order_details")) {
                if (element == null || !element.isJsonObject()) continue;
                JsonObject line = element.getAsJsonObject();
                if (!line.has("po_id") || line.get("po_id").isJsonNull()) continue;
                int poId = line.get("po_id").getAsInt();
                int quantity = line.has("import_quantity") && !line.get("import_quantity").isJsonNull()
                        ? line.get("import_quantity").getAsInt() : 0;
                double unitPrice = line.has("import_unit_price") && !line.get("import_unit_price").isJsonNull()
                        ? line.get("import_unit_price").getAsDouble() : 0d;
                poDetailTotals.merge(poId, quantity * unitPrice, Double::sum);
                poDetailCounts.merge(poId, 1, Integer::sum);
            }
        } catch (Exception ex) {
            getServletContext().log("[AdminPurchaseServlet] Cannot aggregate PO detail rows", ex);
        }
        List<Suppliers> suppliers = supplierService.getAllSuppliers();
        List<Parts> partsList = partsDAO.getAll();

        request.setAttribute("purchases", pagination.slice(filtered));
        request.setAttribute("poDetailTotals", poDetailTotals);
        request.setAttribute("poDetailCounts", poDetailCounts);
        request.setAttribute("pagination", pagination);
        request.setAttribute("pageUrl", pageUrl.substring(0, pageUrl.length() - 1));
        request.setAttribute("suppliers", suppliers);
        request.setAttribute("partsList", partsList);
        request.setAttribute("q", q);
        request.setAttribute("statusFilter", status);
        request.setAttribute("selectedSupplierId", filterSupplierId);
        request.setAttribute("suggestedPoCode", supplierService.suggestPoCode());
        List<java.util.Map<String, Object>> history = supplierService.getSupplierTransactionHistory(filterSupplierId);
        request.setAttribute("supplierHistory", history.size() > 10 ? history.subList(0, 10) : history);

        request.getRequestDispatcher("/views/khanhnb08894/admin/purchases.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        HttpSession session = request.getSession();
        String action = request.getParameter("action");
        String redirect = request.getContextPath() + "/admin/purchases";

        try {
            if ("save".equals(action)) {
                String poCode = request.getParameter("poCode");
                int supplierId = FormInput.parseInt(request.getParameter("supplierId"), "nhà cung cấp", 1, Integer.MAX_VALUE);
                String eta = request.getParameter("expectedDeliveryDate");
                if (eta == null || eta.trim().isEmpty()) throw new IllegalArgumentException("Vui lòng chọn ngày dự kiến giao hàng (ETA).");
                Date parsedEta;
                try {
                    java.time.LocalDate etaDate = java.time.LocalDate.parse(eta.trim());
                    java.time.LocalDate today = java.time.LocalDate.now(java.time.ZoneId.of("Asia/Ho_Chi_Minh"));
                    if (etaDate.isBefore(today)) throw new IllegalArgumentException("Ngày dự kiến giao hàng không được ở quá khứ.");
                    parsedEta = Date.from(etaDate.atStartOfDay(java.time.ZoneId.of("Asia/Ho_Chi_Minh")).toInstant());
                } catch (java.time.format.DateTimeParseException pe) {
                    throw new IllegalArgumentException("Ngày dự kiến giao hàng không hợp lệ.");
                }

                String[] partIds = request.getParameterValues("partId");
                String[] qtys = request.getParameterValues("importQuantity");
                String[] prices = request.getParameterValues("importUnitPrice");
                List<PurchaseOrderDetails> lines = new ArrayList<>();
                int rows = partIds == null ? 0 : partIds.length;
                for (int i = 0; i < rows; i++) {
                    String pid = partIds[i] == null ? "" : partIds[i].trim();
                    String qty = qtys != null && i < qtys.length ? qtys[i] : "";
                    String price = prices != null && i < prices.length ? prices[i] : "";
                    if (pid.isEmpty() && (qty == null || qty.trim().isEmpty()) && (price == null || price.trim().isEmpty())) {
                        continue; // dòng trống: bỏ qua
                    }
                    String where = "Dòng " + (i + 1) + ": ";
                    if (pid.isEmpty()) {
                        throw new IllegalArgumentException(where + "chưa chọn linh kiện. Hãy gõ để tìm và chọn từ danh sách gợi ý.");
                    }
                    PurchaseOrderDetails d = new PurchaseOrderDetails();
                    try {
                        d.setPartId(Integer.parseInt(pid));
                        d.setImportQuantity(FormInput.parseInt(qty, "số lượng", 1, 1_000_000));
                        d.setImportUnitPrice((double) FormInput.parseMoney(price, "đơn giá nhập"));
                    } catch (IllegalArgumentException ex) {
                        throw new IllegalArgumentException(where + FormInput.friendlyError(ex));
                    }
                    lines.add(d);
                }

                int poId = supplierService.createPurchaseOrderWithDetails(poCode, supplierId, parsedEta, lines);
                session.setAttribute("message", "Tạo đơn nhập thành công với " + lines.size()
                        + " linh kiện. Hãy kiểm tra lại rồi chuyển sang \"Đã chốt\" khi xác nhận với nhà cung cấp.");
                redirect = request.getContextPath() + "/admin/purchase-detail?poId=" + poId;
            } else if ("updateStatus".equals(action)) {
                int poId = FormInput.parseInt(request.getParameter("poId"), "mã đơn nhập", 1, Integer.MAX_VALUE);
                String status = request.getParameter("status");

                if (supplierService.updatePurchaseOrderStatus(poId, status)) {
                    session.setAttribute("message", "Cập nhật trạng thái thành công!"
                            + ("RECEIVED".equalsIgnoreCase(status) ? " Hàng đã được cộng vào tồn kho." : ""));
                } else {
                    session.setAttribute("error", "Không cập nhật được trạng thái đơn nhập.");
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
            session.setAttribute("error", FormInput.friendlyError(e));
            if ("save".equals(action)) {
                session.setAttribute("reopenAddPo", Boolean.TRUE);
            }
        }

        response.sendRedirect(redirect);
    }
}
