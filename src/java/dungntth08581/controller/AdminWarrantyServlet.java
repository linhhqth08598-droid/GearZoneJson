package dungntth08581.controller;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dungntth08581.service.WarrantyService;
import fourSome.model.EWarranties;
import fourSome.model.Users;
import fourSome.util.JsonTableAccess;
import fourSome.util.PaginationUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

@WebServlet(name = "AdminWarrantyServlet", urlPatterns = {"/admin/warranty"})
public class AdminWarrantyServlet extends HttpServlet {
    private final WarrantyService warrantyService = new WarrantyService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        if ("listReplacementSerials".equals(req.getParameter("action"))) {
            resp.setContentType("application/json;charset=UTF-8");
            java.util.Map<String,Object> payload = new java.util.LinkedHashMap<>();
            try {
                int claimId = Integer.parseInt(req.getParameter("claimId"));
                JsonObject claim = findJsonRow(JsonTableAccess.rows("warranty_claims"), "claim_id", claimId);
                JsonObject warranty = claim == null ? null : findJsonRow(JsonTableAccess.rows("e_warranties"),
                        "warranty_id", claim.get("warranty_id").getAsInt());
                if (warranty == null) throw new IllegalArgumentException("Không tìm thấy phiếu bảo hành của yêu cầu.");
                int partId = warranty.get("part_id").getAsInt();
                List<JsonObject> candidates = new ArrayList<>();
                for (JsonElement element : JsonTableAccess.rows("part_serials")) {
                    JsonObject serial = element.getAsJsonObject();
                    if (serial.get("part_id").getAsInt() == partId
                            && "IN_STOCK".equalsIgnoreCase(serial.get("status").getAsString())) candidates.add(serial);
                }
                candidates.sort((left, right) -> {
                    int cmp = khanhnb08894.dao.PartSerialsDAO.compareSerialNumbers(
                            left.get("serial_number").getAsString(), right.get("serial_number").getAsString());
                    if (cmp != 0) return cmp;
                    String leftDate = left.has("imported_at") && !left.get("imported_at").isJsonNull() ? left.get("imported_at").getAsString() : null;
                    String rightDate = right.has("imported_at") && !right.get("imported_at").isJsonNull() ? right.get("imported_at").getAsString() : null;
                    if (leftDate == null) return rightDate == null ? 0 : 1;
                    if (rightDate == null) return -1;
                    cmp = leftDate.compareTo(rightDate);
                    return cmp != 0 ? cmp : Integer.compare(left.get("serial_id").getAsInt(), right.get("serial_id").getAsInt());
                });
                List<String> available = new ArrayList<>();
                for (JsonObject serial : candidates) available.add(serial.get("serial_number").getAsString());
                payload.put("partId", partId);
                payload.put("serials", available);
                payload.put("success", true);
            } catch (Exception ex) {
                payload.put("success", false);
                payload.put("message", ex.getMessage() == null ? "Không tải được Serial khả dụng." : ex.getMessage());
            }
            resp.getWriter().write(new com.google.gson.Gson().toJson(payload));
            return;
        }
        String status = req.getParameter("status");
        // Tự đối soát và phát hành bổ sung cho đơn đã giao/thanh toán còn thiếu phiếu hợp lệ.
        try {
            dungntth08581.service.OrderService orders = new dungntth08581.service.OrderService();
            com.google.gson.JsonArray allItems = JsonTableAccess.rows("order_items");
            com.google.gson.JsonArray allWarranties = JsonTableAccess.rows("e_warranties");
            com.google.gson.JsonArray allSerials = JsonTableAccess.rows("part_serials");
            com.google.gson.JsonArray allPayments = JsonTableAccess.rows("payments");
            for (JsonElement orderElement : JsonTableAccess.rows("orders")) {
                JsonObject order = orderElement.getAsJsonObject();
                String orderStatus = order.has("order_status") && !order.get("order_status").isJsonNull()
                        ? order.get("order_status").getAsString() : "";
                if (!"COMPLETED".equalsIgnoreCase(orderStatus)) continue;
                int orderId = order.get("order_id").getAsInt();
                boolean paid = false;
                for (JsonElement paymentElement : allPayments) {
                    JsonObject payment = paymentElement.getAsJsonObject();
                    if (payment.has("order_id") && !payment.get("order_id").isJsonNull()
                            && payment.get("order_id").getAsInt() == orderId
                            && payment.has("payment_status") && "PAID".equalsIgnoreCase(payment.get("payment_status").getAsString())) {
                        paid = true;
                        break;
                    }
                }
                if (!paid) continue;
                int expected = 0, validIssued = 0;
                for (JsonElement itemElement : allItems) {
                    JsonObject item = itemElement.getAsJsonObject();
                    if (item.get("order_id").getAsInt() == orderId) expected += Math.max(0, item.get("quantity").getAsInt());
                }
                for (JsonElement warrantyElement : allWarranties) {
                    JsonObject warranty = warrantyElement.getAsJsonObject();
                    if (!warranty.has("order_id") || warranty.get("order_id").isJsonNull()
                            || warranty.get("order_id").getAsInt() != orderId
                            || !warranty.has("serial_number") || warranty.get("serial_number").isJsonNull()
                            || !warranty.has("part_id") || warranty.get("part_id").isJsonNull()) continue;
                    String sn = warranty.get("serial_number").getAsString();
                    for (JsonElement serialElement : allSerials) {
                        JsonObject stock = serialElement.getAsJsonObject();
                        if (!stock.has("serial_number") || stock.get("serial_number").isJsonNull()
                                || !stock.has("part_id") || stock.get("part_id").isJsonNull()
                                || !stock.has("status") || stock.get("status").isJsonNull()) continue;
                        if (sn.equalsIgnoreCase(stock.get("serial_number").getAsString())
                                && warranty.get("part_id").getAsInt() == stock.get("part_id").getAsInt()
                                && "SOLD".equalsIgnoreCase(stock.get("status").getAsString())) {
                            validIssued++;
                            break;
                        }
                    }
                }
                if (expected <= 0 || validIssued >= expected) continue;
                try {
                    orders.getLines(orderId); // Đồng bộ serial thật từ kho trước khi phát hành.
                    warrantyService.issueWarrantiesForOrder(orderId, null);
                } catch (Exception issueError) {
                    System.err.println("[WARRANTY-BACKFILL] Order #" + orderId + ": " + issueError.getMessage());
                }
            }
        } catch (Exception backfillError) {
            System.err.println("[WARRANTY-BACKFILL] " + backfillError.getMessage());
        }
        List<HashMap<String, Object>> claims = warrantyService.getAdminClaims(status);
        for (HashMap<String, Object> c : claims) c.put("logs", warrantyService.getClaimLogs((Integer)c.get("claimId")));
        List<HashMap<String,Object>> issued = new dungntth08581.dao.EWarrantiesDAO().listAllDetailed();
        String keyword=req.getParameter("keyword");
        Integer categoryFilter=parsePositive(req.getParameter("categoryId"));
        Integer brandFilter=parsePositive(req.getParameter("brandId"));
        Integer seriesFilter=parsePositive(req.getParameter("seriesId"));
        java.time.LocalDate from=parseLocalDate(req.getParameter("fromDate"));
        java.time.LocalDate to=parseLocalDate(req.getParameter("toDate"));
        applyWarrantySeriesIds(claims);
        applyWarrantySeriesIds(issued);
        claims.removeIf(row -> !matchesWarrantyFilters(row,keyword,categoryFilter,brandFilter,seriesFilter,from,to,true,status));
        issued.removeIf(row -> !matchesWarrantyFilters(row,keyword,categoryFilter,brandFilter,seriesFilter,from,to,false,status));
        PaginationUtil issuedPagination=new PaginationUtil(req.getParameter("issuedPage"),15,issued.size());
        PaginationUtil claimsPagination=new PaginationUtil(req.getParameter("claimsPage"),15,claims.size());
        req.setAttribute("issuedPagination",issuedPagination);
        req.setAttribute("claimsPagination",claimsPagination);
        req.setAttribute("issuedWarranties",new ArrayList<>(issuedPagination.slice(issued)));
        req.setAttribute("claims",new ArrayList<>(claimsPagination.slice(claims)));
        req.setAttribute("issuedPaginationUrl",buildWarrantyFilterUrl(req,"issued"));
        req.setAttribute("claimsPaginationUrl",buildWarrantyFilterUrl(req,"claims"));
        req.setAttribute("keyword",keyword==null?"":keyword);
        req.setAttribute("categoryFilter",categoryFilter);
        req.setAttribute("brandFilter",brandFilter);
        req.setAttribute("seriesFilter",seriesFilter);
        List<fourSome.model.ProductSeries> warrantySeries = new khanhnb08894.service.CatalogService().getAllSeries();
        warrantySeries.removeIf(item -> !"ACTIVE".equalsIgnoreCase(item.getStatus()));
        req.setAttribute("seriesList",warrantySeries);
        req.setAttribute("fromDate",req.getParameter("fromDate"));
        req.setAttribute("toDate",req.getParameter("toDate"));
        req.setAttribute("status", status == null ? "" : status);
        req.setAttribute("activeTab", "claims".equals(req.getParameter("tab")) ? "claims" : "issued");
        req.setAttribute("restoreScrollY", req.getParameter("scrollY"));
        req.setAttribute("categories", loadCategories());
        req.setAttribute("brands", new khanhnb08894.dao.BrandsDAO().getAll());
        req.getRequestDispatcher("/views/dungntth08581/admin/warranties.jsp").forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setCharacterEncoding("UTF-8");
        HttpSession session = req.getSession(false);
        Users staff = session == null ? null : (Users) session.getAttribute("loggedUser");
        if (staff == null) { resp.sendRedirect(req.getContextPath() + "/auth?action=login"); return; }
        String action=req.getParameter("action"), filter=req.getParameter("statusFilter"), err=null, msg=null;
        try {
            if ("setCategoryPolicy".equals(action)) {
                int categoryId=Integer.parseInt(req.getParameter("categoryId")), months=Integer.parseInt(req.getParameter("warrantyMonths"));
                err=warrantyService.setWarrantyMonthsForCategory(staff.getUserId(),categoryId,months);
                if(err==null) msg="Đã cập nhật thời hạn bảo hành cho danh mục thành "+months+" tháng.";
            } else if ("setBrandPolicy".equals(action)) {
                int brandId=Integer.parseInt(req.getParameter("brandId"));
                err=warrantyService.setWarrantyPolicyForBrand(staff.getUserId(),brandId,req.getParameter("warrantyPolicy"),
                        req.getParameter("warrantyExclusions"),req.getParameter("warrantyServiceCenter"));
                if(err==null) msg="Đã lưu tiêu chuẩn và điều kiện bảo hành cho hãng sản xuất.";
            } else if ("issueOrder".equals(action)) {
                int id=Integer.parseInt(req.getParameter("orderId")); List<EWarranties> issued=warrantyService.issueWarrantiesForOrder(id,staff.getUserId());
                msg="Đã phát hành / kích hoạt "+issued.size()+" phiếu bảo hành điện tử cho đơn #"+id+".";
            } else if ("inspect".equals(action)) {
                int id=Integer.parseInt(req.getParameter("claimId")); boolean eligible="true".equals(req.getParameter("eligible"));
                String condition=req.getParameter("receivedCondition");
                String cause=req.getParameter("faultCause");
                if(cause==null||cause.isBlank()) throw new IllegalArgumentException("Vui lòng chọn nguyên nhân lỗi.");
                if(cause.startsWith("Lỗi từ phía Người sử dụng")) eligible=false;
                err=warrantyService.receiveAndInspectClaim(id,staff.getUserId(),condition + " | Nguyên nhân: " + cause,eligible,req.getParameter("rejectionReason"));
                if(err==null) msg=eligible?"Đã duyệt yêu cầu bảo hành #"+id:"Đã từ chối yêu cầu bảo hành #"+id;
            } else if ("sendCenter".equals(action)) {
                int id=Integer.parseInt(req.getParameter("claimId"));
                String center=resolveServiceCenter(id,req.getParameter("serviceCenterMode"));
                err=warrantyService.sendToServiceCenter(id,staff.getUserId(),center,req.getParameter("note"));
                if(err==null) msg="Đã chuyển yêu cầu #"+id+" đến "+center+".";
            } else if ("progress".equals(action)) {
                int id=Integer.parseInt(req.getParameter("claimId")); err=warrantyService.updateProgress(id,staff.getUserId(),req.getParameter("newStatus"),req.getParameter("note"));
                if(err==null) msg="Đã cập nhật tiến độ yêu cầu #"+id+".";
            } else if ("resolve".equals(action)) {
                int id=Integer.parseInt(req.getParameter("claimId")); err=warrantyService.recordResolution(id,staff.getUserId(),"REPLACED".equals(req.getParameter("resolutionType")),req.getParameter("replacementSerial"),req.getParameter("resolutionNote"));
                if(err==null) msg="Đã ghi nhận kết quả bảo hành cho yêu cầu #"+id+".";
            } else if ("complete".equals(action)) {
                int id=Integer.parseInt(req.getParameter("claimId")); err=warrantyService.completeClaim(id,staff.getUserId(),req.getParameter("finalNote"));
                if(err==null) msg="Đã hoàn tất & bàn giao bảo hành #"+id+".";
            }
        } catch(Exception e) { err="Lỗi thao tác: "+e.getMessage(); }
        if(err!=null) session.setAttribute("error",err);
        if(msg!=null) session.setAttribute("message",msg);
        String tab=req.getParameter("activeTab");
        if(!"claims".equals(tab)) tab="issued";
        String url=buildWarrantyFilterUrl(req,tab);
        if(filter!=null&&!filter.isBlank()&&req.getParameter("status")==null)
            url+="&status="+java.net.URLEncoder.encode(filter.trim(),java.nio.charset.StandardCharsets.UTF_8);
        String scroll=req.getParameter("scrollY");
        if(scroll!=null&&scroll.matches("\\d{1,8}")) url+="&scrollY="+scroll;
        resp.sendRedirect(url);
    }

    private static Integer parsePositive(String raw) {
        try { int value=Integer.parseInt(raw); return value>0?value:null; } catch(Exception ex) { return null; }
    }

    private static java.time.LocalDate parseLocalDate(String raw) {
        try { return raw==null||raw.isBlank()?null:java.time.LocalDate.parse(raw); } catch(Exception ex) { return null; }
    }

    private static JsonObject findJsonRow(JsonArray rows, String idColumn, int id) {
        for (JsonElement element : rows) {
            if (!element.isJsonObject()) continue;
            JsonObject row = element.getAsJsonObject();
            if (row.has(idColumn) && !row.get(idColumn).isJsonNull() && row.get(idColumn).getAsInt() == id) return row;
        }
        return null;
    }

    private String resolveServiceCenter(int claimId, String mode) throws Exception {
        if ("STORE".equalsIgnoreCase(mode)) return "Bảo hành tại cửa hàng (GearZone)";
        if (!"BRAND".equalsIgnoreCase(mode)) throw new IllegalArgumentException("Vui lòng chọn hình thức xử lý bảo hành.");
        JsonObject claim = findJsonRow(JsonTableAccess.rows("warranty_claims"), "claim_id", claimId);
        JsonObject warranty = claim == null ? null : findJsonRow(JsonTableAccess.rows("e_warranties"),
                "warranty_id", claim.get("warranty_id").getAsInt());
        JsonObject part = warranty == null ? null : findJsonRow(JsonTableAccess.rows("parts"),
                "part_id", warranty.get("part_id").getAsInt());
        JsonObject brand = part == null ? null : findJsonRow(JsonTableAccess.rows("brands"),
                "brand_id", part.get("brand_id").getAsInt());
        if (brand == null || !brand.has("brand_name") || brand.get("brand_name").isJsonNull()
                || brand.get("brand_name").getAsString().isBlank())
            throw new IllegalArgumentException("Không xác định được thương hiệu của linh kiện này.");
        return brand.get("brand_name").getAsString().trim();
    }

    private static boolean matchesWarrantyFilters(HashMap<String,Object> row,String keyword,Integer categoryId,
            Integer brandId,Integer seriesId,java.time.LocalDate from,java.time.LocalDate to,boolean claim,String status) {
        if(status!=null&&!status.isBlank()&&!status.equalsIgnoreCase(String.valueOf(row.get("status"))))return false;
        if(categoryId!=null&&!categoryId.equals(row.get("categoryId")))return false;
        if(brandId!=null&&!brandId.equals(row.get("brandId")))return false;
        if(seriesId!=null&&!seriesId.equals(row.get("seriesId")))return false;
        if(keyword!=null&&!keyword.isBlank()){
            String q=keyword.trim().toLowerCase(java.util.Locale.ROOT);
            String hay=String.valueOf(row.get("warrantyCode"))+" "+String.valueOf(row.get("serialNumber"))+" "+
                    String.valueOf(row.get("customerName"))+" "+String.valueOf(row.get("customerPhone"))+" "+
                    String.valueOf(row.get("orderCode"))+" "+String.valueOf(row.get("claimId"));
            if(!hay.toLowerCase(java.util.Locale.ROOT).contains(q))return false;
        }
        Object rawDate=claim?row.get("createdAt"):row.get("startDate");
        if(rawDate instanceof java.util.Date){
            java.time.LocalDate date=((java.util.Date)rawDate).toInstant().atZone(java.time.ZoneId.systemDefault()).toLocalDate();
            if(from!=null&&date.isBefore(from))return false;
            if(to!=null&&date.isAfter(to))return false;
        } else if(from!=null||to!=null) return false;
        return true;
    }

    private String buildWarrantyFilterUrl(HttpServletRequest req,String tab) {
        StringBuilder url=new StringBuilder(req.getContextPath()).append("/admin/warranty?tab=").append(tab);
        for(String key:new String[]{"keyword","categoryId","brandId","seriesId","status","fromDate","toDate"}){
            String value=req.getParameter(key);
            if(value!=null&&!value.isBlank())url.append("&").append(key).append("=")
                    .append(java.net.URLEncoder.encode(value,java.nio.charset.StandardCharsets.UTF_8));
        }
        return url.toString();
    }

    private static void applyWarrantySeriesIds(List<HashMap<String,Object>> rows) {
        java.util.Map<String,Integer> seriesByProductCode = new java.util.HashMap<>();
        try {
            for (JsonElement element : JsonTableAccess.rows("parts")) {
                if (!element.isJsonObject()) continue;
                JsonObject part = element.getAsJsonObject();
                if (!part.has("product_code") || part.get("product_code").isJsonNull()
                        || !part.has("series_id") || part.get("series_id").isJsonNull()) continue;
                seriesByProductCode.put(part.get("product_code").getAsString(),
                        part.get("series_id").getAsInt());
            }
            for (HashMap<String,Object> row : rows) {
                Integer seriesId = seriesByProductCode.get(String.valueOf(row.get("productCode")));
                row.put("seriesId", seriesId);
            }
        } catch (Exception ex) {
            System.err.println("[AdminWarrantyServlet] Cannot map warranty product series: " + ex.getMessage());
        }
    }
    private List<HashMap<String,Object>> loadCategories() {
        List<HashMap<String,Object>> list=new ArrayList<>();
        try {
            for(JsonElement e:JsonTableAccess.rows("categories")) {
                JsonObject o=e.getAsJsonObject();
                if(!o.has("status")||!"ACTIVE".equals(o.get("status").getAsString())) continue;
                HashMap<String,Object> row=new HashMap<>();
                row.put("categoryId",o.get("category_id").getAsInt());
                row.put("categoryName",o.has("category_name")&&!o.get("category_name").isJsonNull()?o.get("category_name").getAsString():null);
                list.add(row);
            }
            list.sort((a,b)->String.valueOf(a.get("categoryName")).compareToIgnoreCase(String.valueOf(b.get("categoryName"))));
        } catch(Exception e) { e.printStackTrace(); }
        return list;
    }
}