package dungntth08581.controller;

import dungntth08581.service.PromotionService;

import java.io.IOException;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/** Trang khuyến mãi công khai (UC 249): khuyến mãi đang chạy + linh kiện đang giảm giá. Không cần đăng nhập. */
@WebServlet(name = "PromotionServlet", urlPatterns = {"/promotion", "/promotions"})
public class PromotionServlet extends HttpServlet {

    private final PromotionService service = new PromotionService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        request.setAttribute("promotions", service.listPromotions(true));
        fourSome.model.Users loggedUser=(fourSome.model.Users)request.getSession().getAttribute("loggedUser");
        if(loggedUser!=null){
            java.util.List<dungntth08581.service.VoucherService.VoucherRow> claimedVouchers=new dungntth08581.service.VoucherService().listMine(loggedUser.getUserId());
            claimedVouchers.removeIf(v->!"AVAILABLE".equals(v.status)||!"Nh\u1eadn qua Link / Banner".equals(v.source));
            request.setAttribute("myClaimedVouchers",claimedVouchers);
        } else request.setAttribute("myClaimedVouchers",java.util.Collections.emptyList());
        java.util.Date comboNow = new java.util.Date();
        java.util.List<PromotionService.ComboRow> comboRows = service.listCombos();
        java.util.Set<Integer> activeComboIds = comboRows.stream().filter(c -> "ACTIVE".equalsIgnoreCase(c.status) && (c.startDate == null || !c.startDate.after(comboNow)) && (c.endDate == null || !c.endDate.before(comboNow))).map(c -> c.id).collect(java.util.stream.Collectors.toSet());
        request.setAttribute("combos", comboRows);
        request.setAttribute("activeComboIds", activeComboIds);
        java.util.List<PromotionService.CouponRow> publicCoupons = service.listCoupons();
        long now = System.currentTimeMillis();
        publicCoupons.removeIf(c -> !"ACTIVE".equalsIgnoreCase(c.status)
                || (c.startDate != null && c.startDate.getTime() > now)
                || (c.endDate != null && c.endDate.getTime() + 86400000L <= now)
                || (c.usageLimit > 0 && c.usedCount >= c.usageLimit) || c.secretCode || c.claimEnabled || c.rewardOnly);
        request.setAttribute("coupons", publicCoupons);
        request.setAttribute("parts", service.discountedParts(60));
        request.getRequestDispatcher("/views/dungntth08581/promotion/list.jsp").forward(request, response);
    }
}
