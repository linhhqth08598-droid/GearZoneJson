package khanhnb08894.controller;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import fourSome.model.Users;
import fourSome.util.JsonTableAccess;
import fourSome.util.JsonUnitOfWork;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.PrintWriter;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@WebServlet(name = "AdminPartSerialsServlet", urlPatterns = {"/admin/part-serials"})
public class AdminPartSerialsServlet extends HttpServlet {
    private static final int PAGE_SIZE = 20;

    private static String str(JsonObject o, String k) {
        return o == null || !o.has(k) || o.get(k).isJsonNull() ? null : o.get(k).getAsString();
    }

    private static int num(JsonObject o, String k) {
        return o == null || !o.has(k) || o.get(k).isJsonNull() ? 0 : o.get(k).getAsInt();
    }

    private static String esc(String t) {
        return t == null ? "" : t.replace("&", "&amp;").replace("<", "&lt;")
                .replace(">", "&gt;").replace("'", "&#39;").replace("\"", "&quot;");
    }

    private static String badge(String status) {
        String state = status == null ? "" : status.toUpperCase(Locale.ROOT);
        switch (state) {
            case "IN_STOCK": return "<span class='badge bg-success'>Sẵn sàng bán</span>";
            case "RESERVED": return "<span class='badge bg-warning text-dark'>Đang giữ đơn</span>";
            case "SOLD": return "<span class='badge bg-primary'>Đã bán</span>";
            case "RETURNED": return "<span class='badge bg-secondary'>Khách trả</span>";
            case "DAMAGED":
            case "DEFECTIVE": return "<span class='badge bg-danger'>Hỏng / lỗi</span>";
            default: return "<span class='badge bg-secondary'>" + esc(status) + "</span>";
        }
    }

    private static Date date(String value) {
        if (value == null) return null;
        try { return Date.from(java.time.Instant.parse(value)); }
        catch (Exception e) {
            try { return java.sql.Timestamp.valueOf(value.replace("T", " ")); }
            catch (Exception ignored) { return null; }
        }
    }

    private static boolean matchesStatus(String requested, String actual) {
        if (requested == null || requested.isBlank()) return true;
        if ("DAMAGED".equals(requested)) return "DAMAGED".equalsIgnoreCase(actual) || "DEFECTIVE".equalsIgnoreCase(actual);
        return requested.equalsIgnoreCase(actual);
    }

    private void writeSerialJson(int partId, String requestedStatus, String query, int requestedPage, HttpServletResponse response) throws Exception {
        String status = requestedStatus == null ? "" : requestedStatus.trim().toUpperCase(Locale.ROOT);
        if (!status.matches("|IN_STOCK|RESERVED|SOLD|RETURNED|DAMAGED|DEFECTIVE")) status = "";
        if ("DEFECTIVE".equals(status)) status = "DAMAGED";
        String q = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        int pageSize = PAGE_SIZE;
        int page = Math.max(1, requestedPage);
        int[] counts = new int[5];
        List<JsonObject> matches = new ArrayList<>();
        for (JsonElement element : JsonTableAccess.rows("part_serials")) {
            if (!element.isJsonObject()) continue;
            JsonObject serial = element.getAsJsonObject();
            if (num(serial, "part_id") != partId) continue;
            String state = str(serial, "status");
            if ("IN_STOCK".equalsIgnoreCase(state)) counts[0]++;
            else if ("RESERVED".equalsIgnoreCase(state)) counts[1]++;
            else if ("DAMAGED".equalsIgnoreCase(state) || "DEFECTIVE".equalsIgnoreCase(state)) counts[2]++;
            else if ("SOLD".equalsIgnoreCase(state)) counts[3]++;
            else if ("RETURNED".equalsIgnoreCase(state)) counts[4]++;
            if (!matchesStatus(status, state)) continue;
            String serialNo = str(serial, "serial_number");
            if (!q.isEmpty() && (serialNo == null || !serialNo.toLowerCase(Locale.ROOT).contains(q))) continue;
            matches.add(serial);
        }
        matches.sort(Comparator.comparing((JsonObject o) -> str(o, "imported_at"), Comparator.nullsLast(String::compareTo))
                .thenComparingInt(o -> num(o, "serial_id")));
        int total = matches.size();
        int pages = Math.max(1, (total + pageSize - 1) / pageSize);
        page = Math.min(page, pages);
        int from = Math.min(total, (page - 1) * pageSize);
        int to = Math.min(total, from + pageSize);

        Map<Integer, String> orderCodes = new HashMap<>();
        for (JsonElement element : JsonTableAccess.rows("orders")) {
            if (element.isJsonObject()) orderCodes.put(num(element.getAsJsonObject(), "order_id"), str(element.getAsJsonObject(), "order_code"));
        }
        Map<String, String> orderCodeBySerial = new HashMap<>();
        for (JsonElement element : JsonTableAccess.rows("order_items")) {
            if (!element.isJsonObject()) continue;
            JsonObject item = element.getAsJsonObject();
            if (num(item, "part_id") != partId) continue;
            String csv = str(item, "serial_number");
            String orderCode = orderCodes.get(num(item, "order_id"));
            if (csv != null && orderCode != null) {
                for (String serial : csv.split(",")) if (!serial.isBlank()) orderCodeBySerial.put(serial.trim().toUpperCase(Locale.ROOT), orderCode);
            }
        }
        JsonArray items = new JsonArray();
        for (JsonObject serial : matches.subList(from, to)) {
            JsonObject row = new JsonObject();
            row.addProperty("serialId", num(serial, "serial_id"));
            row.addProperty("serialNumber", str(serial, "serial_number"));
            row.addProperty("status", str(serial, "status"));
            row.addProperty("importedAt", str(serial, "imported_at"));
            String serialNo = str(serial, "serial_number");
            row.addProperty("orderCode", serialNo == null ? null : orderCodeBySerial.get(serialNo.toUpperCase(Locale.ROOT)));
            items.add(row);
        }
        JsonObject result = new JsonObject();
        result.add("items", items);
        result.addProperty("page", page);
        result.addProperty("pageSize", pageSize);
        result.addProperty("total", total);
        result.addProperty("pages", pages);
        JsonObject statusCounts = new JsonObject();
        statusCounts.addProperty("IN_STOCK", counts[0]); statusCounts.addProperty("RESERVED", counts[1]);
        statusCounts.addProperty("DAMAGED", counts[2]); statusCounts.addProperty("SOLD", counts[3]); statusCounts.addProperty("RETURNED", counts[4]);
        result.add("counts", statusCounts);
        response.setContentType("application/json;charset=UTF-8");
        response.setHeader("Cache-Control", "no-store");
        response.getWriter().write(new Gson().toJson(result));
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        if ("json".equalsIgnoreCase(request.getParameter("format"))) {
            try {
                int jsonPartId = Integer.parseInt(request.getParameter("partId"));
                if (jsonPartId <= 0) throw new NumberFormatException();
                String jsonStatus = request.getParameter("status");
                String jsonQuery = request.getParameter("q");
                int jsonPage = 1;
                try { jsonPage = Math.max(1, Integer.parseInt(request.getParameter("page"))); } catch (Exception ignored) { }
                writeSerialJson(jsonPartId, jsonStatus, jsonQuery, jsonPage, response);
            } catch (Exception e) {
                response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                response.setContentType("application/json;charset=UTF-8");
                response.getWriter().write("{\"error\":\"Mã linh kiện không hợp lệ.\"}");
            }
            return;
        }
        response.setContentType("text/html;charset=UTF-8");
        request.setCharacterEncoding("UTF-8");

        int partId;
        try {
            partId = Integer.parseInt(request.getParameter("partId"));
            if (partId <= 0) throw new NumberFormatException();
        } catch (Exception e) {
            response.sendRedirect(request.getContextPath() + "/admin/inventory");
            return;
        }

        String status = request.getParameter("status");
        if (status != null && !status.matches("IN_STOCK|RESERVED|SOLD|RETURNED|DAMAGED|DEFECTIVE")) status = null;
        if ("DEFECTIVE".equals(status)) status = "DAMAGED";
        String q = request.getParameter("q");
        if (q != null) { q = q.trim(); if (q.isEmpty()) q = null; }

        int page = 1;
        try { page = Math.max(1, Integer.parseInt(request.getParameter("page"))); }
        catch (Exception ignored) { }

        String partName = "Linh kiện #" + partId, sku = "";
        int[] counts = new int[5]; // IN_STOCK, RESERVED, DAMAGED, SOLD, RETURNED
        int allSerialCount = 0;
        List<JsonObject> rows = new ArrayList<>();
        Map<String, String> orderCodeBySerial = new HashMap<>();
        int total = 0;

        try {
            for (JsonElement element : JsonTableAccess.rows("parts")) {
                if (!element.isJsonObject()) continue;
                JsonObject part = element.getAsJsonObject();
                if (num(part, "part_id") == partId) {
                    partName = str(part, "part_name");
                    sku = str(part, "product_code");
                    break;
                }
            }

            Map<Integer, String> orderCodes = new HashMap<>();
            for (JsonElement element : JsonTableAccess.rows("orders")) {
                if (element.isJsonObject()) orderCodes.put(num(element.getAsJsonObject(), "order_id"), str(element.getAsJsonObject(), "order_code"));
            }
            for (JsonElement element : JsonTableAccess.rows("order_items")) {
                if (!element.isJsonObject()) continue;
                JsonObject item = element.getAsJsonObject();
                if (num(item, "part_id") != partId) continue;
                String csv = str(item, "serial_number");
                String orderCode = orderCodes.get(num(item, "order_id"));
                if (csv != null && orderCode != null) {
                    for (String serial : csv.split(",")) if (!serial.isBlank()) orderCodeBySerial.put(serial.trim().toUpperCase(Locale.ROOT), orderCode);
                }
            }

            for (JsonElement element : JsonTableAccess.rows("part_serials")) {
                if (!element.isJsonObject()) continue;
                JsonObject serial = element.getAsJsonObject();
                if (num(serial, "part_id") != partId) continue;
                allSerialCount++;
                String state = str(serial, "status");
                if ("IN_STOCK".equalsIgnoreCase(state)) counts[0]++;
                else if ("RESERVED".equalsIgnoreCase(state)) counts[1]++;
                else if ("DAMAGED".equalsIgnoreCase(state) || "DEFECTIVE".equalsIgnoreCase(state)) counts[2]++;
                else if ("SOLD".equalsIgnoreCase(state)) counts[3]++;
                else if ("RETURNED".equalsIgnoreCase(state)) counts[4]++;

                if (!matchesStatus(status, state)) continue;
                String serialNo = str(serial, "serial_number");
                if (q != null && (serialNo == null || !serialNo.toLowerCase(Locale.ROOT).contains(q.toLowerCase(Locale.ROOT)))) continue;
                rows.add(serial);
            }
            rows.sort(Comparator.comparing((JsonObject o) -> str(o, "imported_at"), Comparator.nullsLast(String::compareTo))
                    .thenComparingInt(o -> num(o, "serial_id")));
            total = rows.size();
        } catch (Exception e) {
            e.printStackTrace();
        }

        int pages = Math.max(1, (total + PAGE_SIZE - 1) / PAGE_SIZE);
        page = Math.min(page, pages);
        int from = Math.min(total, (page - 1) * PAGE_SIZE), to = Math.min(total, from + PAGE_SIZE);
        SimpleDateFormat fmt = new SimpleDateFormat("dd/MM/yyyy HH:mm");
        StringBuilder html = new StringBuilder();

        for (JsonObject serial : rows.subList(from, to)) {
            String serialNo = str(serial, "serial_number"), state = str(serial, "status");
            Date importedAt = date(str(serial, "imported_at"));
            String orderCode = serialNo == null ? null : orderCodeBySerial.get(serialNo.toUpperCase(Locale.ROOT));
            boolean selectable = "IN_STOCK".equalsIgnoreCase(state) || "DAMAGED".equalsIgnoreCase(state) || "DEFECTIVE".equalsIgnoreCase(state);
            int serialId = num(serial, "serial_id");
            html.append("<tr><td class='text-center'>");
            if (selectable && serialId > 0) {
                html.append("<input class='form-check-input serial-row-check' type='checkbox' name='serialIds' value='")
                        .append(serialId).append("' aria-label='Chọn Serial ").append(esc(serialNo)).append("'>");
            } else {
                html.append("<input class='form-check-input' type='checkbox' disabled aria-label='Serial không thể điều chỉnh'>");
            }
            html.append("</td><td><code>").append(esc(serialNo)).append("</code></td><td>")
                    .append(badge(state)).append("</td><td>")
                    .append(importedAt == null ? "" : fmt.format(importedAt)).append("</td><td>")
                    .append(orderCode == null ? "<span class='text-muted'>—</span>" : "<b>#" + esc(orderCode) + "</b>")
                    .append("</td></tr>");
        }

        String base = request.getContextPath() + "/admin/part-serials?partId=" + partId
                + (status == null ? "" : "&status=" + status)
                + (q == null ? "" : "&q=" + URLEncoder.encode(q, StandardCharsets.UTF_8));
        String selectedAction = "DAMAGED".equals(status) ? "IN_STOCK" : "DAMAGED";
        String message = (String) request.getSession().getAttribute("partSerialMessage");
        String error = (String) request.getSession().getAttribute("partSerialError");
        request.getSession().removeAttribute("partSerialMessage");
        request.getSession().removeAttribute("partSerialError");

        try (PrintWriter out = response.getWriter()) {
            request.getRequestDispatcher("/views/components/admin_header.jsp").include(request, response);
            request.getRequestDispatcher("/views/components/admin_sidebar.jsp").include(request, response);

            out.println("<div class='d-flex justify-content-between align-items-center flex-wrap gap-2 mb-4'><h3>Serial của: "
                    + esc(partName) + (sku == null ? "" : " <small class='text-muted'>(" + esc(sku) + ")</small>")
                    + "</h3><a href='" + request.getContextPath() + "/admin/inventory' class='btn btn-outline-secondary'>Tồn kho</a></div>");
            if (message != null) out.println("<div class='alert alert-success'>" + esc(message) + "</div>");
            if (error != null) out.println("<div class='alert alert-danger'>" + esc(error) + "</div>");

            String[][] tabs = {
                {"", "Tất cả", String.valueOf(allSerialCount), "dark"},
                {"IN_STOCK", "Sẵn sàng bán", String.valueOf(counts[0]), "success"},
                {"RESERVED", "Đang giữ đơn", String.valueOf(counts[1]), "warning"},
                {"DAMAGED", "Hỏng / lỗi", String.valueOf(counts[2]), "danger"},
                {"SOLD", "Đã bán", String.valueOf(counts[3]), "primary"},
                {"RETURNED", "Khách trả", String.valueOf(counts[4]), "secondary"}
            };
            out.println("<div class='d-flex flex-wrap gap-2 mb-3'>");
            for (String[] tab : tabs) {
                boolean active = tab[0].equals(status == null ? "" : status);
                out.println("<a class='btn btn-" + (active ? "" : "outline-") + tab[3] + "' href='"
                        + request.getContextPath() + "/admin/part-serials?partId=" + partId
                        + (tab[0].isEmpty() ? "" : "&status=" + tab[0]) + "'>" + tab[1]
                        + " <span class='badge bg-light text-dark'>" + tab[2] + "</span></a>");
            }
            out.println("</div>");

            out.println("<form class='row g-2 mb-3' method='GET' action='" + request.getContextPath() + "/admin/part-serials'>"
                    + "<input type='hidden' name='partId' value='" + partId + "'>"
                    + (status == null ? "" : "<input type='hidden' name='status' value='" + status + "'>")
                    + "<div class='col-md-4'><input name='q' value='" + esc(q) + "' class='form-control' placeholder='Tìm mã Serial...'></div>"
                    + "<div class='col-auto'><button class='btn btn-primary'>Tìm</button></div></form>");

            out.println("<div class='alert alert-info small'>Chọn Serial <b>Sẵn sàng bán</b> để báo hỏng/lỗi hoặc chọn Serial <b>Hỏng/lỗi</b> để phục hồi về khả dụng. Serial đang giữ đơn, đã bán hoặc khách trả không thể đổi trạng thái tại đây.</div>");
            out.println("<form id='serialBulkForm' method='POST' action='" + request.getContextPath() + "/admin/part-serials' data-gz-confirm='Cập nhật trạng thái cho các Serial đã chọn?'>"
                    + "<input type='hidden' name='action' value='bulkUpdateStatus'><input type='hidden' name='partId' value='" + partId + "'>"
                    + "<input type='hidden' name='returnStatus' value='" + esc(status) + "'><input type='hidden' name='returnQuery' value='" + esc(q) + "'>"
                    + "<div class='d-flex flex-wrap gap-2 align-items-center mb-2'><select class='form-select form-select-sm' style='max-width:300px' id='serialTargetStatus' name='targetStatus'>"
                    + "<option value='DAMAGED'" + ("DAMAGED".equals(selectedAction) ? " selected" : "") + ">Báo hỏng / lỗi (giảm khả dụng)</option>"
                    + "<option value='IN_STOCK'" + ("IN_STOCK".equals(selectedAction) ? " selected" : "") + ">Phục hồi về sẵn sàng bán</option>"
                    + "</select><button type='submit' class='btn btn-sm btn-primary'>Áp dụng cho Serial đã chọn</button>"
                    + "<span class='small text-muted' id='serialSelectionCount'>Đã chọn 0 Serial</span></div>");

            out.println("<div class='card shadow-sm border-0 rounded-4'><div class='card-body p-4'><div class='table-responsive'><table class='table table-hover align-middle'>"
                    + "<thead class='table-light'><tr><th class='text-center'><input type='checkbox' class='form-check-input' id='serialSelectAll' aria-label='Chọn tất cả Serial có thể điều chỉnh'></th>"
                    + "<th>Số Serial</th><th>Trạng thái</th><th>Ngày nhập kho</th><th>Đơn hàng đã bán</th></tr></thead><tbody>"
                    + (html.length() == 0 ? "<tr><td colspan='5' class='text-center text-muted py-4'>Không có Serial nào.</td></tr>" : html.toString())
                    + "</tbody></table></div>");
            StringBuilder pager = new StringBuilder();
            pager.append("<div class='gz-serial-pagination'>");
            if (pages > 1) {
                pager.append("<nav class='mt-3'><ul class='pagination justify-content-center mb-0'>");
                pager.append("<li class='page-item").append(page > 1 ? "" : " disabled").append("'><a class='page-link' href='")
                        .append(base).append("&page=").append(Math.max(1, page - 1)).append("'>&laquo; Trước</a></li>");
                if (page > 4) {
                    pager.append("<li class='page-item'><a class='page-link' href='").append(base).append("&page=1'>1</a></li>");
                    if (page > 5) pager.append("<li class='page-item disabled'><span class='page-link'>…</span></li>");
                }
                for (int p = (page > 3 ? page - 2 : 1); p <= Math.min(pages, page + 2); p++) {
                    pager.append("<li class='page-item").append(p == page ? " active" : "").append("'><a class='page-link' href='")
                            .append(base).append("&page=").append(p).append("'>").append(p).append("</a></li>");
                }
                if (page < pages - 3) {
                    if (page < pages - 4) pager.append("<li class='page-item disabled'><span class='page-link'>…</span></li>");
                    pager.append("<li class='page-item'><a class='page-link' href='").append(base).append("&page=").append(pages)
                            .append("'>").append(pages).append("</a></li>");
                }
                pager.append("<li class='page-item").append(page < pages ? "" : " disabled").append("'><a class='page-link' href='")
                        .append(base).append("&page=").append(Math.min(pages, page + 1)).append("'>Sau &raquo;</a></li>");
                pager.append("</ul></nav>");
            }
            pager.append("<div class='serial-page-summary'>T&#7893;ng ").append(total).append(" Serial &bull; Trang ").append(page).append("/").append(pages).append("</div></div>");
            out.println(pager + "</div></div></form>");

            out.println("<script>(function(){var form=document.getElementById('serialBulkForm');if(!form)return;"
                    + "var all=document.getElementById('serialSelectAll'),count=document.getElementById('serialSelectionCount'),target=document.getElementById('serialTargetStatus');"
                    + "function update(){var boxes=Array.from(form.querySelectorAll('.serial-row-check'));var checked=boxes.filter(x=>x.checked).length;"
                    + "count.textContent='Đã chọn '+checked+' Serial';if(all){all.checked=boxes.length>0&&checked===boxes.length;all.indeterminate=checked>0&&checked<boxes.length;}}"
                    + "if(all)all.addEventListener('change',function(){form.querySelectorAll('.serial-row-check').forEach(x=>x.checked=all.checked);update();});"
                    + "form.querySelectorAll('.serial-row-check').forEach(x=>x.addEventListener('change',update));"
                    + "target.addEventListener('change',function(){form.setAttribute('data-gz-confirm',target.value==='DAMAGED'?'Chuyển các Serial đã chọn sang Hỏng/Lỗi và giảm tồn khả dụng?':'Phục hồi các Serial đã chọn về Sẵn sàng bán?');});"
                    + "form.addEventListener('submit',function(e){if(!form.querySelector('.serial-row-check:checked')){e.preventDefault();window.alert('Vui lòng chọn ít nhất một Serial có thể điều chỉnh.');}});update();})();</script>");

            request.getRequestDispatcher("/views/components/footer.jsp").include(request, response);
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        int partId;
        try { partId = Integer.parseInt(request.getParameter("partId")); }
        catch (Exception e) { response.sendRedirect(request.getContextPath() + "/admin/inventory"); return; }

        String returnStatus = request.getParameter("returnStatus");
        String returnQuery = request.getParameter("returnQuery");
        String target = request.getParameter("targetStatus");
        String[] selectedIds = request.getParameterValues("serialIds");
        boolean ajax = "true".equalsIgnoreCase(request.getParameter("ajax"));
        int changedCount = 0;
        String resultMessage = null;
        String errorMessage = null;
        try {
            if (!"bulkUpdateStatus".equals(request.getParameter("action"))) throw new IllegalArgumentException("Thao tác Serial không hợp lệ.");
            if (!"DAMAGED".equals(target) && !"IN_STOCK".equals(target)) throw new IllegalArgumentException("Trạng thái đích không hợp lệ.");
            if (selectedIds == null || selectedIds.length == 0) throw new IllegalArgumentException("Vui lòng chọn ít nhất một Serial.");

            try (JsonUnitOfWork uow = JsonUnitOfWork.begin()) {
                JsonArray serialRows = uow.table("part_serials");
                JsonArray inventoryRows = uow.table("inventory");
                JsonArray transactions = uow.table("inventory_transactions");
                JsonObject inventory = null;
                for (JsonElement element : inventoryRows) {
                    if (element.isJsonObject() && num(element.getAsJsonObject(), "part_id") == partId) {
                        inventory = element.getAsJsonObject();
                        break;
                    }
                }
                if (inventory == null) throw new IllegalStateException("Linh kiện chưa có bản ghi tồn kho.");

                Set<Integer> ids = new HashSet<>();
                for (String raw : selectedIds) {
                    int id = Integer.parseInt(raw);
                    if (!ids.add(id)) throw new IllegalArgumentException("Danh sách Serial có mã trùng.");
                }

                int changed = 0;
                for (int id : ids) {
                    JsonObject serial = null;
                    for (JsonElement element : serialRows) {
                        if (element.isJsonObject() && num(element.getAsJsonObject(), "serial_id") == id
                                && num(element.getAsJsonObject(), "part_id") == partId) {
                            serial = element.getAsJsonObject();
                            break;
                        }
                    }
                    if (serial == null) throw new IllegalStateException("Không tìm thấy Serial ID " + id + " thuộc linh kiện này.");
                    String current = str(serial, "status");
                    if ("DAMAGED".equals(target)) {
                        if (!"IN_STOCK".equalsIgnoreCase(current)) throw new IllegalStateException("Chỉ có thể báo hỏng Serial đang Sẵn sàng bán.");
                    } else if (!"DAMAGED".equalsIgnoreCase(current) && !"DEFECTIVE".equalsIgnoreCase(current)) {
                        throw new IllegalStateException("Chỉ có thể phục hồi Serial đang Hỏng/Lỗi.");
                    }
                    serial.addProperty("status", target);
                    changed++;
                }
                if (changed == 0) throw new IllegalStateException("Không có Serial nào được cập nhật.");

                int stock = num(inventory, "stock_quantity");
                int reserved = num(inventory, "reserved_quantity");
                int damagedBefore = num(inventory, "damaged_quantity");
                int availableBefore = Math.max(0, stock - reserved - damagedBefore);
                int damagedAfter = "DAMAGED".equals(target) ? damagedBefore + changed : Math.max(0, damagedBefore - changed);
                int availableAfter = Math.max(0, stock - reserved - damagedAfter);
                inventory.addProperty("damaged_quantity", damagedAfter);
                inventory.addProperty("updated_at", LocalDateTime.now().toString());

                Object loggedUser = request.getSession().getAttribute("loggedUser");
                int staffId = loggedUser instanceof Users ? ((Users) loggedUser).getUserId() : 0;
                JsonObject tx = new JsonObject();
                tx.addProperty("transaction_id", JsonTableAccess.nextId(transactions, "transaction_id"));
                tx.addProperty("part_id", partId);
                tx.addProperty("transaction_type", "DAMAGED".equals(target) ? "SERIAL_MARK_DAMAGED" : "SERIAL_RESTORE");
                tx.addProperty("quantity_change", availableAfter - availableBefore);
                tx.addProperty("quantity_before", availableBefore);
                tx.addProperty("quantity_after", availableAfter);
                tx.addProperty("reference_type", "SERIAL_BULK_UPDATE");
                tx.addProperty("reference_id", partId);
                tx.addProperty("reason", "Cập nhật trạng thái " + changed + " Serial: "
                        + ("DAMAGED".equals(target) ? "báo hỏng/lỗi" : "phục hồi về sẵn sàng bán"));
                tx.addProperty("created_by", staffId);
                tx.addProperty("created_at", LocalDateTime.now().toString());
                tx.addProperty("status", "ACTIVE");
                transactions.add(tx);

                uow.commit("Bulk update serial status for part " + partId);
                changedCount = changed;
                resultMessage = "Đã cập nhật " + changed + " Serial; số tồn khả dụng đã được tính lại.";
            }
        } catch (Exception e) {
            errorMessage = e.getMessage() == null ? "Không thể cập nhật Serial." : e.getMessage();
        }

        if (ajax) {
            JsonObject result = new JsonObject();
            result.addProperty("success", errorMessage == null);
            result.addProperty("message", errorMessage == null ? resultMessage : errorMessage);
            result.addProperty("changed", changedCount);
            response.setStatus(errorMessage == null ? HttpServletResponse.SC_OK : HttpServletResponse.SC_BAD_REQUEST);
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write(new Gson().toJson(result));
            return;
        }
        if (resultMessage != null) request.getSession().setAttribute("partSerialMessage", resultMessage);
        if (errorMessage != null) request.getSession().setAttribute("partSerialError", errorMessage);

        String redirect = request.getContextPath() + "/admin/part-serials?partId=" + partId;
        if (returnStatus != null && !returnStatus.isBlank()) redirect += "&status=" + URLEncoder.encode(returnStatus, StandardCharsets.UTF_8);
        if (returnQuery != null && !returnQuery.isBlank()) redirect += "&q=" + URLEncoder.encode(returnQuery, StandardCharsets.UTF_8);
        response.sendRedirect(redirect);
    }
}
