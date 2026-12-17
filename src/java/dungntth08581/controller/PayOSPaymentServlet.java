package dungntth08581.controller;

import dungntth08581.service.OrderService;
import dungntth08581.service.PaymentService;
import fourSome.model.Users;
import fourSome.util.GuestData;
import linhhqth08598.dao.RolePermissionsDAO;
import linhhqth08598.dao.UserRolesDAO;
import java.io.IOException;
import java.util.Set;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

/** In-site PayOS VietQR checkout, local status polling and customer cancellation. */
@WebServlet(name="PayOSPaymentServlet",urlPatterns={"/payos-payment","/admin/payos-payment"})
public class PayOSPaymentServlet extends HttpServlet {
    private final OrderService orders=new OrderService();
    private final PaymentService payments=new PaymentService();

    private boolean isAdminOrderManager(HttpServletRequest req) {
        Users user = (Users) req.getSession().getAttribute("loggedUser");
        if (user == null) return false;
        try {
            java.util.List<String> roles = new UserRolesDAO().getRoleCodesByUserId(user.getUserId());
            if (roles.contains("ADMIN") || roles.contains("OWNER")) return true;
            return new RolePermissionsDAO().getPermissionCodesByUserId(user.getUserId()).contains("ORDER_MANAGE");
        } catch (Exception ignored) { return false; }
    }

    private boolean isStoreOrderStaff(HttpServletRequest req) {
        Users user = (Users) req.getSession().getAttribute("loggedUser");
        if (user == null) return false;
        try {
            java.util.List<String> roles = new UserRolesDAO().getRoleCodesByUserId(user.getUserId());
            return roles.contains("STAFF") || roles.contains("SALES");
        } catch (Exception ignored) { return false; }
    }

    private boolean adminRoute(HttpServletRequest req) {
        return req.getServletPath() != null && req.getServletPath().startsWith("/admin/");
    }

    private String paymentRoute(HttpServletRequest req) {
        return req.getContextPath() + (adminRoute(req) ? "/admin/payos-payment" : "/payos-payment");
    }

    private String orderReturnUrl(HttpServletRequest req, int id, boolean adminMode, OrderService.OrderRow order) {
        String url = req.getContextPath() + (adminMode ? "/admin/order?id=" : "/order?id=") + id;
        if (adminMode && order != null && "STORE".equalsIgnoreCase(order.getSalesChannel())
                && "PAID".equalsIgnoreCase(order.getPaymentStatus())) url += "&action=invoice";
        return url;
    }

    private OrderService.OrderRow authorizedOrder(HttpServletRequest req,int id){
        Users user=(Users)req.getSession().getAttribute("loggedUser");
        if (user != null) {
            if (!adminRoute(req)) return orders.getUserOrder(user.getUserId(), id);
            if (isAdminOrderManager(req)) return orders.getAnyOrder(id);
            if (isStoreOrderStaff(req)) {
                OrderService.OrderRow storeOrder = orders.getAnyOrder(id);
                return storeOrder != null && "STORE".equalsIgnoreCase(storeOrder.getSalesChannel())
                        && storeOrder.getCreatedBy() == user.getUserId() ? storeOrder : null;
            }
            return null;
        }
        OrderService.OrderRow order=orders.getAnyOrder(id);
        if(order==null)return null;
        HttpSession session=req.getSession(false);
        Object ids=session==null?null:session.getAttribute("guestOrderIds");
        if(ids instanceof Set && ((Set<?>)ids).contains(id))return order;
        if(GuestData.signedIds(req,GuestData.ORDERS).contains(id))return order;
        String token=req.getParameter("orderToken");
        return token!=null&&GuestData.verifyOrderAccessToken(id,order.getUserId(),token)?order:null;
    }

    private int orderId(HttpServletRequest req){
        try{return Integer.parseInt(req.getParameter("id"));}catch(Exception e){return 0;}
    }
    private void json(HttpServletResponse res,String body)throws IOException{
        res.setContentType("application/json;charset=UTF-8");
        res.setHeader("Cache-Control","no-store");
        res.getWriter().write(body);
    }
    private String quote(String s){
        if(s==null)return "null";
        return "\""+s.replace("\\","\\\\").replace("\"","\\\"").replace("\r","").replace("\n","\\n")+"\"";
    }

    @Override protected void doGet(HttpServletRequest req,HttpServletResponse res)throws ServletException,IOException{
        int id=orderId(req);
        boolean adminMode = adminRoute(req);
        if (adminMode && !isAdminOrderManager(req) && !isStoreOrderStaff(req)) { res.sendError(HttpServletResponse.SC_FORBIDDEN); return; }
        OrderService.OrderRow order=authorizedOrder(req,id);
        if(order==null){res.sendError(HttpServletResponse.SC_NOT_FOUND);return;}
        String orderUrl = orderReturnUrl(req, id, adminMode, order);
        PaymentService.CheckoutInfo info=payments.checkoutInfo(id);
        if(info!=null&&info.expiresAt>0&&info.expiresAt<=System.currentTimeMillis()/1000L){
            if(info.orderCode>0&&!payments.isPaidOnline(id))payments.syncByOrderCode(info.orderCode);
            orders.releaseExpiredOrders();
            order=authorizedOrder(req,id);
            orderUrl = orderReturnUrl(req, id, adminMode, order);
            info=payments.checkoutInfo(id);
        }
        if("status".equals(req.getParameter("action"))){
            boolean paid=payments.isPaidOnline(id);
            // Webhook/callback may be delayed or unreachable: verify the live PayOS link.
            if(!paid&&info!=null&&info.orderCode>0){
                PaymentService.SyncResult sync=payments.syncByOrderCode(info.orderCode);
                paid=sync.paid||payments.isPaidOnline(id);
            }
            order=authorizedOrder(req,id);
            orderUrl = orderReturnUrl(req, id, adminMode, order);
            String status=paid?"PAID":
                    (order==null||"CANCELLED".equals(order.getStatus())?"CANCELLED":
                    (info==null?"NOT_FOUND":(info.status==null?"PENDING":info.status)));
            json(res,"{\"status\":"+quote(status)+",\"orderUrl\":"+quote(orderUrl)+"}");
            return;
        }
        if(order==null){res.sendError(HttpServletResponse.SC_NOT_FOUND);return;}
        if(payments.isPaidOnline(id)||"CANCELLED".equals(order.getStatus())){
            res.sendRedirect(orderUrl);return;
        }
        if(info==null||info.qrCode==null||info.qrCode.isBlank()){
            req.getSession().setAttribute("error","Không tìm thấy dữ liệu QR PayOS của đơn hàng. Vui lòng mở thanh toán lại từ chi tiết đơn.");
            res.sendRedirect(orderUrl);return;
        }
        req.setAttribute("order",order);
        req.setAttribute("payosInfo",info);
        req.setAttribute("payosStatusUrl",paymentRoute(req)+"?action=status&id="+id);
        req.setAttribute("payosCancelUrl", paymentRoute(req));
        req.setAttribute("payosOrderUrl", orderUrl);
        req.setAttribute("payosAdminMode", adminMode);
        req.getRequestDispatcher("/views/dungntth08581/checkout/payos.jsp").forward(req,res);
    }

    @Override protected void doPost(HttpServletRequest req,HttpServletResponse res)throws ServletException,IOException{
        req.setCharacterEncoding("UTF-8");
        boolean adminMode = adminRoute(req);
        boolean autoExpiry = "true".equalsIgnoreCase(req.getParameter("autoExpiry"));
        if (adminMode && !isAdminOrderManager(req) && !(autoExpiry && isStoreOrderStaff(req))) {
            res.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }
        int id=orderId(req);
        String orderUrl = req.getContextPath() + (adminMode ? "/admin/order?id=" : "/order?id=") + id;
        OrderService.OrderRow order=authorizedOrder(req,id);
        if(order==null){res.setStatus(404);json(res,"{\"success\":false,\"message\":\"Không tìm thấy đơn hàng.\"}");return;}
        PaymentService.CheckoutInfo info=payments.checkoutInfo(id);
        if (autoExpiry && "CANCELLED".equalsIgnoreCase(order.getStatus())) {
            json(res,"{\"success\":true,\"status\":\"CANCELLED\",\"orderUrl\":"+quote(orderReturnUrl(req,id,adminMode,order))+"}"); return;
        }
        if(!"PAYOS".equalsIgnoreCase(order.getPaymentMethod())
                || !("PENDING_PAYMENT".equals(order.getStatus()) || "PENDING".equals(order.getStatus()) || "UNPAID".equals(order.getStatus()))) {
            res.setStatus(409);
            json(res,"{\"success\":false,\"message\":\"Đơn không còn ở trạng thái chờ thanh toán PayOS.\"}");
            return;
        }
        if(info!=null&&info.orderCode>0)payments.syncByOrderCode(info.orderCode);
        if(payments.isPaidOnline(id)){OrderService.OrderRow paidOrder=orders.getAnyOrder(id);json(res,"{\"success\":false,\"paid\":true,\"message\":\"Đơn hàng đã thanh toán.\",\"orderUrl\":"+quote(orderReturnUrl(req,id,adminMode,paidOrder))+"}");return;}
        if (autoExpiry) {
            if (info == null || info.expiresAt <= 0 || info.expiresAt > System.currentTimeMillis() / 1000L) {
                res.setStatus(HttpServletResponse.SC_CONFLICT);
                json(res,"{\"success\":false,\"message\":\"Đơn hàng chưa hết thời hạn thanh toán.\"}"); return;
            }
            orders.releaseExpiredOrders();
            OrderService.OrderRow expired = orders.getAnyOrder(id);
            if (expired != null && "CANCELLED".equalsIgnoreCase(expired.getStatus())) {
                json(res,"{\"success\":true,\"status\":\"CANCELLED\",\"orderUrl\":" + quote(orderReturnUrl(req,id,adminMode,expired)) + "}");
            } else {
                res.setStatus(HttpServletResponse.SC_CONFLICT);
                json(res,"{\"success\":false,\"message\":\"Hệ thống đang đối soát PayOS, vui lòng thử lại sau ít giây.\"}");
            }
            return;
        }
        String error;
        if (adminMode) {
            Users admin = (Users) req.getSession().getAttribute("loggedUser");
            String actor = admin == null ? "Admin" : "Admin: " + admin.getFullName();
            error = orders.adminUpdateStatus(id,"CANCELLED","Admin hủy thanh toán PayOS",actor);
        } else {
            error = orders.cancelByUser(order.getUserId(),id,"Khách hàng hủy thanh toán PayOS");
        }
        if(error!=null){res.setStatus(409);json(res,"{\"success\":false,\"message\":"+quote(error)+"}");return;}
        json(res,"{\"success\":true,\"status\":\"CANCELLED\",\"orderUrl\":"+quote(orderUrl)+"}");
    }
}