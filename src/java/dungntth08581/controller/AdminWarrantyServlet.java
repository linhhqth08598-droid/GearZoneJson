package dungntth08581.controller;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dungntth08581.service.WarrantyService;
import fourSome.model.EWarranties;
import fourSome.model.Users;
import fourSome.util.JsonTableAccess;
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
                if (!"DELIVERED".equalsIgnoreCase(orderStatus) && !"COMPLETED".equalsIgnoreCase(orderStatus)) continue;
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
        req.setAttribute("status", status == null ? "" : status);
        req.setAttribute("claims", claims);
        req.setAttribute("issuedWarranties", new dungntth08581.dao.EWarrantiesDAO().listAllDetailed());
        req.setAttribute("categories", loadCategories());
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
            } else if ("issueOrder".equals(action)) {
                int id=Integer.parseInt(req.getParameter("orderId")); List<EWarranties> issued=warrantyService.issueWarrantiesForOrder(id,staff.getUserId());
                msg="Đã phát hành / kích hoạt "+issued.size()+" phiếu bảo hành điện tử cho đơn #"+id+".";
            } else if ("inspect".equals(action)) {
                int id=Integer.parseInt(req.getParameter("claimId")); boolean eligible="true".equals(req.getParameter("eligible"));
                err=warrantyService.receiveAndInspectClaim(id,staff.getUserId(),req.getParameter("receivedCondition"),eligible,req.getParameter("rejectionReason"));
                if(err==null) msg=eligible?"Đã duyệt yêu cầu bảo hành #"+id:"Đã từ chối yêu cầu bảo hành #"+id;
            } else if ("sendCenter".equals(action)) {
                int id=Integer.parseInt(req.getParameter("claimId")); err=warrantyService.sendToServiceCenter(id,staff.getUserId(),req.getParameter("serviceCenterName"),req.getParameter("note"));
                if(err==null) msg="Đã chuyển yêu cầu #"+id+" đến trung tâm bảo hành.";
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
        String url=req.getContextPath()+"/admin/warranty";
        if(filter!=null&&!filter.trim().isEmpty()) url+="?status="+java.net.URLEncoder.encode(filter.trim(),java.nio.charset.StandardCharsets.UTF_8);
        resp.sendRedirect(url);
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