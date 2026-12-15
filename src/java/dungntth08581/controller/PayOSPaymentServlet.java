package dungntth08581.controller;

import dungntth08581.service.OrderService;
import dungntth08581.service.PaymentService;
import fourSome.model.Users;
import fourSome.util.GuestData;
import java.io.IOException;
import java.util.Set;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

/** In-site PayOS VietQR checkout, local status polling and customer cancellation. */
@WebServlet(name="PayOSPaymentServlet",urlPatterns={"/payos-payment"})
public class PayOSPaymentServlet extends HttpServlet {
    private final OrderService orders=new OrderService();
    private final PaymentService payments=new PaymentService();

    private OrderService.OrderRow authorizedOrder(HttpServletRequest req,int id){
        Users user=(Users)req.getSession().getAttribute("loggedUser");
        if(user!=null)return orders.getUserOrder(user.getUserId(),id);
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
        OrderService.OrderRow order=authorizedOrder(req,id);
        if(order==null){res.sendError(HttpServletResponse.SC_NOT_FOUND);return;}
        PaymentService.CheckoutInfo info=payments.checkoutInfo(id);
        if(info!=null&&info.expiresAt>0&&info.expiresAt<=System.currentTimeMillis()/1000L
                &&("PENDING".equals(info.status)||"PROCESSING".equals(info.status))){
            payments.syncByOrderCode(info.orderCode);
            orders.releaseExpiredOrders();
            order=authorizedOrder(req,id);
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
            String status=paid?"PAID":
                    (order==null||"CANCELLED".equals(order.getStatus())?"CANCELLED":
                    (info==null?"NOT_FOUND":(info.status==null?"PENDING":info.status)));
            json(res,"{\"status\":"+quote(status)+",\"orderUrl\":"+quote(req.getContextPath()+"/order?id="+id)+"}");
            return;
        }
        if(order==null){res.sendError(HttpServletResponse.SC_NOT_FOUND);return;}
        if(payments.isPaidOnline(id)||"CANCELLED".equals(order.getStatus())){
            res.sendRedirect(req.getContextPath()+"/order?id="+id);return;
        }
        if(info==null||info.qrCode==null||info.qrCode.isBlank()){
            req.getSession().setAttribute("error","Không tìm thấy dữ liệu QR PayOS của đơn hàng. Vui lòng thử thanh toán lại.");
            res.sendRedirect(req.getContextPath()+"/order?id="+id);return;
        }
        req.setAttribute("order",order);
        req.setAttribute("payosInfo",info);
        req.setAttribute("payosStatusUrl",req.getContextPath()+"/payos-payment?action=status&id="+id);
        req.setAttribute("payosCancelUrl",req.getContextPath()+"/payos-payment");
        req.getRequestDispatcher("/views/dungntth08581/checkout/payos.jsp").forward(req,res);
    }

    @Override protected void doPost(HttpServletRequest req,HttpServletResponse res)throws ServletException,IOException{
        req.setCharacterEncoding("UTF-8");
        int id=orderId(req);
        OrderService.OrderRow order=authorizedOrder(req,id);
        if(order==null){res.setStatus(404);json(res,"{\"success\":false,\"message\":\"Không tìm thấy đơn hàng.\"}");return;}
        PaymentService.CheckoutInfo info=payments.checkoutInfo(id);
        if(info!=null&&info.orderCode>0)payments.syncByOrderCode(info.orderCode);
        if(payments.isPaidOnline(id)){json(res,"{\"success\":false,\"paid\":true,\"message\":\"Đơn hàng đã thanh toán.\"}");return;}
        String error=orders.cancelByUser(order.getUserId(),id,"Khách hàng hủy thanh toán PayOS");
        if(error!=null){res.setStatus(409);json(res,"{\"success\":false,\"message\":"+quote(error)+"}");return;}
        json(res,"{\"success\":true,\"status\":\"CANCELLED\",\"orderUrl\":"+quote(req.getContextPath()+"/order?id="+id)+"}");
    }
}