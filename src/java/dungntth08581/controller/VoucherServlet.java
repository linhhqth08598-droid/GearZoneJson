package dungntth08581.controller;

import dungntth08581.service.VoucherService;
import fourSome.model.Users;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

@WebServlet(name="VoucherServlet",urlPatterns={"/vouchers"})
public class VoucherServlet extends HttpServlet {
    private final VoucherService service=new VoucherService();
    @Override protected void doGet(HttpServletRequest request,HttpServletResponse response)throws ServletException,IOException{
        Users user=(Users)request.getSession().getAttribute("loggedUser");
        if(user==null){response.sendRedirect(request.getContextPath()+"/auth?action=login&returnUrl=%2Fvouchers");return;}
        request.setAttribute("campaigns",service.listClaimableCampaigns(user.getUserId()));
        request.setAttribute("selectedCampaignCode",request.getParameter("campaign"));
        request.setAttribute("myVouchers",service.listMine(user.getUserId()));
        request.getRequestDispatcher("/views/dungntth08581/user/vouchers.jsp").forward(request,response);
    }
    @Override protected void doPost(HttpServletRequest request,HttpServletResponse response)throws ServletException,IOException{
        request.setCharacterEncoding("UTF-8");
        Users user=(Users)request.getSession().getAttribute("loggedUser");
        if(user==null){response.sendRedirect(request.getContextPath()+"/auth?action=login&returnUrl=%2Fvouchers");return;}
        String error=service.claim(user.getUserId(),request.getParameter("campaignCode"));
        if(error==null)request.getSession().setAttribute("message","Bạn đã nhận voucher thành công. Mở Kho Voucher để xem mã sử dụng.");
        else request.getSession().setAttribute("error",error);
        response.sendRedirect(request.getContextPath()+"/vouchers");
    }
}
