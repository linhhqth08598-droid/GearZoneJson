package dungntth08581.controller;

import dungntth08581.service.PromotionService;
import dungntth08581.service.VoucherService;
import fourSome.model.Users;
import khanhnb08894.dao.BrandsDAO;
import khanhnb08894.dao.CategoriesDAO;
import linhhqth08598.service.AuditLogService;

import java.io.IOException;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

/**
 * Quản lý mã giảm giá / khuyến mãi / combo + gửi thông báo khuyến mãi (UC 236-250), admin: /admin/promotion?tab=coupons|promotions|combos|usage|broadcast.
 * Quyền do AdminAuthFilter (khu PROMOTION). Mọi thao tác ghi staff_audit_logs.
 */
@WebServlet(name = "AdminPromotionServlet", urlPatterns = {"/admin/promotion"})
public class AdminPromotionServlet extends HttpServlet {

    private final PromotionService service = new PromotionService();
    private final VoucherService voucherService = new VoucherService();
    private final AuditLogService audit = new AuditLogService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        HttpSession session = request.getSession();
        Object roleValue = session.getAttribute("userRoles");
        Object permissionValue = session.getAttribute("userPermissions");
        java.util.Collection<?> roleCodes = roleValue instanceof java.util.Collection
                ? (java.util.Collection<?>) roleValue : java.util.Collections.emptyList();
        java.util.Collection<?> permissionCodes = permissionValue instanceof java.util.Collection
                ? (java.util.Collection<?>) permissionValue : java.util.Collections.emptyList();
        boolean fullPromotionAccess = roleCodes.contains("ADMIN") || roleCodes.contains("OWNER");
        request.setAttribute("canManagePromotion",
                fullPromotionAccess || permissionCodes.contains("PROMOTION_MANAGE"));
        request.setAttribute("canManageRewardRules",
                fullPromotionAccess || ((roleCodes.contains("STAFF") || roleCodes.contains("SALES"))
                && (permissionCodes.contains("PROMOTION_VIEW") || permissionCodes.contains("PROMOTION_MANAGE"))));
        String tab = request.getParameter("tab");
        if (tab == null) tab = "coupons";
        switch (tab) {
            case "promotions": request.setAttribute("promotions", service.listPromotions(false)); break;
            case "combos": request.setAttribute("combos", service.listCombos()); request.setAttribute("categories", new CategoriesDAO().getAll()); break;
            case "vouchers": request.setAttribute("rewardRules", voucherService.listRewardRules()); request.setAttribute("voucherCoupons", service.listCoupons().stream().filter(c -> c.claimEnabled && c.enabled).collect(java.util.stream.Collectors.toList())); request.setAttribute("categories", new CategoriesDAO().getAll()); break;
            case "usage":
                try {
                    int id = Integer.parseInt(request.getParameter("id"));
                    request.setAttribute("coupon", service.findCoupon(id));
                    request.setAttribute("usage", service.couponUsage(id));
                } catch (NumberFormatException e) { tab = "coupons"; }
                if (!"usage".equals(tab)) request.setAttribute("coupons", service.listCoupons());
                break;
            case "broadcast":
                request.setAttribute("qaRecipients", service.listQaRecipients());
                request.setAttribute("broadcastHistory", service.broadcastHistory());
                String broadcastDetail = request.getParameter("detail");
                if (broadcastDetail != null && !broadcastDetail.trim().isEmpty()) {
                    request.setAttribute("broadcastDetailId", broadcastDetail.trim());
                    request.setAttribute("broadcastRecipients", service.broadcastRecipients(broadcastDetail.trim()));
                }
                break;
            default: tab = "coupons"; request.setAttribute("coupons", service.listCoupons());
        }
        if ("coupons".equals(tab) || "promotions".equals(tab)) {
            request.setAttribute("categories", new CategoriesDAO().getAll());
            request.setAttribute("brands", new BrandsDAO().getAll());
            request.setAttribute("parts", new khanhnb08894.dao.PartsDAO().getAll());
            request.setAttribute("seriesList", new khanhnb08894.dao.ProductSeriesDAO().getAll());
        }
        request.setAttribute("tab", tab);
        request.getRequestDispatcher("/views/dungntth08581/admin/promotions.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        HttpSession session = request.getSession();
        Users admin = (Users) session.getAttribute("loggedUser");
        int adminId = admin == null ? 0 : admin.getUserId();
        String action = request.getParameter("action") == null ? "" : request.getParameter("action");
        String tab = "coupons";
        String err = null, ok = null;
        try {
            switch (action) {
                case "saveCoupon": {
                    int id = request.getParameter("id") == null || request.getParameter("id").isEmpty() ? 0 : Integer.parseInt(request.getParameter("id"));
                    err = service.saveCoupon(id, request.getParameter("code"), request.getParameter("name"), request.getParameter("type"), request.getParameter("value"),
                            request.getParameter("minOrder"), request.getParameter("maxOrder"), request.getParameter("startDate"), request.getParameter("endDate"), request.getParameter("usageLimit"),
                            request.getParameter("perUserLimit"), request.getParameter("maxDiscount"), request.getParameter("categoryId"), request.getParameter("brandId"), request.getParameter("seriesId"), request.getParameter("discountScope"), "on".equalsIgnoreCase(request.getParameter("claimEnabled")), request.getParameter("claimLimit"), request.getParameter("perUserClaimLimit"));
                    if (err == null) { ok = id == 0 ? "Đã tạo mã giảm giá." : "Đã cập nhật mã giảm giá."; log(adminId, "COUPON_SAVE", id, ok); }
                    break;
                }
                case "deleteCoupon": {
                    tab = "coupons"; int id=Integer.parseInt(request.getParameter("id")); err=service.deleteCoupon(id);
                    if(err==null){ok="Đã xóa mã giảm giá chưa phát hành/chưa sử dụng.";log(adminId,"COUPON_DELETE",id,ok);}
                    break;
                }
                case "toggleCoupon": {
                    int id = Integer.parseInt(request.getParameter("id"));
                    if (service.toggleCoupon(id)) { ok = "Đã đổi trạng thái mã giảm giá."; log(adminId, "COUPON_TOGGLE", id, ok); } else err = "Không đổi được trạng thái!";
                    break;
                }
                case "savePromotion":
                    tab = "promotions";
                    int promotionId=request.getParameter("id")==null||request.getParameter("id").trim().isEmpty()?0:Integer.parseInt(request.getParameter("id"));
                    err = service.savePromotion(promotionId, request.getParameter("name"), request.getParameter("targetKind"), request.getParameter("targetId"), request.getParameter("type"),
                            request.getParameter("value"), request.getParameter("minOrder"), request.getParameter("maxOrder"), request.getParameter("startDate"), request.getParameter("endDate"), adminId, request.getParameter("discountScope"));
                    if (err == null) { ok = promotionId>0?"Đã cập nhật khuyến mãi.":"Đã tạo khuyến mãi."; log(adminId, promotionId>0?"PROMOTION_UPDATE":"PROMOTION_CREATE", promotionId>0?promotionId:null, ok); }
                    break;
                case "deletePromotion": { tab="promotions";int id=Integer.parseInt(request.getParameter("id"));err=service.deletePromotion(id);if(err==null){ok="Đã xóa khuyến mãi chưa được dùng trong đơn hàng.";log(adminId,"PROMOTION_DELETE",id,ok);}break; }
                case "togglePromotion": {
                    tab = "promotions";
                    int id = Integer.parseInt(request.getParameter("id"));
                    if (service.togglePromotion(id)) { ok = "Đã đổi trạng thái khuyến mãi."; log(adminId, "PROMOTION_TOGGLE", id, ok); } else err = "Không đổi được trạng thái!";
                    break;
                }
                case "saveCombo":
                    tab = "combos";
                    int comboId=request.getParameter("id")==null||request.getParameter("id").trim().isEmpty()?0:Integer.parseInt(request.getParameter("id"));
                    err = service.saveCombo(comboId, request.getParameter("name"), request.getParameter("type"), request.getParameter("percent"), request.getParameter("minParts"),
                            request.getParameter("startDate"), request.getParameter("endDate"), request.getParameter("discountScope"), request.getParameterValues("requiredCategoryIds") == null ? "" : String.join(",", request.getParameterValues("requiredCategoryIds")));
                    if (err == null) { ok = comboId>0?"Đã cập nhật combo.":"Đã tạo combo."; log(adminId, comboId>0?"COMBO_UPDATE":"COMBO_CREATE", comboId>0?comboId:null, ok); }
                    break;
                case "saveRewardRule": {
                    tab = "vouchers";
                    String[] rewardCategories=request.getParameterValues("requiredCategoryIds"); String rewardCategoryIds=rewardCategories==null?"":String.join(",",rewardCategories);
                    int ruleId = request.getParameter("id") == null || request.getParameter("id").trim().isEmpty() ? 0 : Integer.parseInt(request.getParameter("id"));
                    err = voucherService.saveRewardRule(ruleId, Integer.parseInt(request.getParameter("couponId")), request.getParameter("metric"), request.getParameter("threshold"), rewardCategoryIds, request.getParameter("startDate"), request.getParameter("endDate"));
                    if (err == null) { ok = ruleId > 0 ? "Đã cập nhật quy tắc tặng voucher." : "Đã tạo quy tắc tặng voucher tự động."; log(adminId, ruleId > 0 ? "VOUCHER_REWARD_RULE_UPDATE" : "VOUCHER_REWARD_RULE_CREATE", ruleId > 0 ? ruleId : null, ok); }
                    break;
                }
                case "deleteRewardRule": {
                    tab = "vouchers"; int id=Integer.parseInt(request.getParameter("id")); err=voucherService.deleteRewardRule(id);
                    if(err==null){ok="Đã xóa quy tắc thưởng chưa cấp voucher.";log(adminId,"VOUCHER_REWARD_RULE_DELETE",id,ok);}
                    break;
                }
                case "toggleRewardRule": {
                    tab = "vouchers";
                    int id = Integer.parseInt(request.getParameter("id"));
                    if (voucherService.toggleRewardRule(id)) { ok = "Đã đổi trạng thái quy tắc tặng voucher."; log(adminId, "VOUCHER_REWARD_RULE_TOGGLE", id, ok); } else err = "Không đổi được trạng thái quy tắc!";
                    break;
                }
                case "deleteCombo": { tab="combos";int id=Integer.parseInt(request.getParameter("id"));err=service.deleteCombo(id);if(err==null){ok="Đã xóa combo chưa được dùng trong đơn hàng.";log(adminId,"COMBO_DELETE",id,ok);}break; }
                case "toggleCombo": {
                    tab = "combos";
                    int id = Integer.parseInt(request.getParameter("id"));
                    if (service.toggleCombo(id)) { ok = "Đã đổi trạng thái combo."; log(adminId, "COMBO_TOGGLE", id, ok); } else err = "Không đổi được trạng thái!";
                    break;
                }
                case "broadcast": {
                    tab = "broadcast";
                    String scope = request.getParameter("recipientScope");
                    if ("QA".equalsIgnoreCase(scope)) {
                        int qaUserId = Integer.parseInt(request.getParameter("qaUserId"));
                        int n = service.broadcastToQaUser(request.getParameter("title"), request.getParameter("content"), qaUserId);
                        if (n == -1) err = "Vui lòng nhập tiêu đề và nội dung!";
                        else if (n == -2) err = "Chỉ được gửi riêng tới một khách hàng được chỉ định đang hoạt động.";
                        else if (n == 0) err = "Không gửi được thông báo tới khách hàng đã chọn.";
                        else { ok = "Đã gửi thông báo IN-APP riêng tới khách hàng #" + qaUserId + ". Không gửi email và không phát tới khách hàng khác."; log(adminId, "PROMOTION_BROADCAST_QA", qaUserId, ok); }
                    } else {
                        int n = service.broadcast(request.getParameter("title"), request.getParameter("content"));
                        if (n < 0) err = "Vui lòng nhập tiêu đề và nội dung!"; else { ok = "Đã gửi thông báo khuyến mãi đến " + n + " khách hàng."; log(adminId, "PROMOTION_BROADCAST", null, ok); }
                    }
                    break;
                }
                default: err = "Thao tác không hợp lệ!";
            }
        } catch (NumberFormatException e) { err = "Dữ liệu không hợp lệ!"; }
        if (ok != null) session.setAttribute("message", ok);
        if (err != null) session.setAttribute("error", err);
        response.sendRedirect(request.getContextPath() + "/admin/promotion?tab=" + tab);
    }

    private void log(int adminId, String action, Integer targetId, String desc) {
        if (adminId > 0) audit.logAction(adminId, action, "promotions", targetId, desc);
    }
}
