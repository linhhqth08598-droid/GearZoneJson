package dungntth08581.controller;

import dungntth08581.service.VoucherService;
import fourSome.model.Users;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

@WebServlet(name="VoucherServlet",urlPatterns={"/vouchers","/claim-voucher"})
public class VoucherServlet extends HttpServlet {
    private final VoucherService service=new VoucherService();
    @Override protected void doGet(HttpServletRequest request,HttpServletResponse response)throws ServletException,IOException{
        Users user=(Users)request.getSession().getAttribute("loggedUser");
        if(request.getServletPath().endsWith("/claim-voucher")){
            if(user==null){request.getSession().setAttribute("redirectAfterLogin",request.getRequestURI()+(request.getQueryString()==null?"":"?"+request.getQueryString()));response.sendRedirect(request.getContextPath()+"/auth?action=login");return;}
            String error=service.claimByToken(user.getUserId(),request.getParameter("code"));
            if(error==null)request.getSession().setAttribute("message","Chúc mừng! Bạn đã nhận Voucher thành công vào Kho Voucher.");
            else request.getSession().setAttribute("error",error);
            response.sendRedirect(request.getContextPath()+"/vouchers");return;
        }
        if(user==null){response.sendRedirect(request.getContextPath()+"/auth?action=login&returnUrl=%2Fvouchers");return;}
        request.setAttribute("campaigns",java.util.Collections.emptyList()); // Campaign vouchers are private: claim only via the signed campaign URL/banner.
        request.setAttribute("selectedCampaignCode",request.getParameter("campaign"));
        request.setAttribute("myVouchers",service.listMine(user.getUserId()));
        request.getRequestDispatcher("/views/dungntth08581/user/vouchers.jsp").forward(request,response);
    }
    @Override protected void doPost(HttpServletRequest request,HttpServletResponse response)throws ServletException,IOException{
        request.setCharacterEncoding("UTF-8");
        Users user=(Users)request.getSession().getAttribute("loggedUser");
        if(user==null){response.sendRedirect(request.getContextPath()+"/auth?action=login&returnUrl=%2Fvouchers");return;}
        String error="Voucher chiến dịch được phát hành riêng; vui lòng mở đúng Link nhận Voucher hoặc quét mã QR của chiến dịch.";
        request.getSession().setAttribute("error",error);
        response.sendRedirect(request.getContextPath()+"/vouchers");
    }
}
