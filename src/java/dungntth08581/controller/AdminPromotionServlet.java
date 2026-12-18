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
@jakarta.servlet.annotation.MultipartConfig(maxFileSize=5L*1024*1024,maxRequestSize=6L*1024*1024)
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
            case "combos": request.setAttribute("combos", service.listCombos()); request.setAttribute("categories", new CategoriesDAO().getAll()); request.setAttribute("parts",new khanhnb08894.dao.PartsDAO().getAll()); break;
            case "vouchers": request.setAttribute("rewardRules", voucherService.listRewardRules()); request.setAttribute("voucherCoupons", service.listCoupons().stream().filter(c -> c.claimEnabled || c.rewardOnly).collect(java.util.stream.Collectors.toList())); request.setAttribute("categories", new CategoriesDAO().getAll()); break;
            case "usage":
                try {
                    int id=Integer.parseInt(request.getParameter("id"));
                    String usageType=request.getParameter("type");
                    if(usageType==null||usageType.isBlank())usageType="coupon";
                    request.setAttribute("usageType",usageType);
                    request.setAttribute("usageId",id);
                    if("promotion".equals(usageType)){
                        dungntth08581.service.PromotionService.PromoRow row=service.listPromotions(false).stream().filter(x->x.id==id).findFirst().orElse(null);
                        request.setAttribute("usagePromotion",row);request.setAttribute("usageTitle",row==null?"Khuy\u1ebfn m\u00e3i":row.name);
                        request.setAttribute("usage",service.promotionUsage(id));
                    }else if("combo".equals(usageType)){
                        dungntth08581.service.PromotionService.ComboRow row=service.listCombos().stream().filter(x->x.id==id).findFirst().orElse(null);
                        request.setAttribute("usageCombo",row);request.setAttribute("usageTitle",row==null?"Combo":row.name);
                        request.setAttribute("usage",service.comboUsage(id));
                    }else{
                        request.setAttribute("coupon",service.findCoupon(id));
                        request.setAttribute("usageTitle",service.findCoupon(id)==null?"Voucher / M\u00e3 gi\u1ea3m gi\u00e1":service.findCoupon(id).name);
                        request.setAttribute("usage", "voucher".equals(usageType)?service.voucherUsage(id):service.couponUsage(id));
                    }
                }catch(NumberFormatException e){tab="coupons";}
                break;
            case "broadcast":
                java.util.List<PromotionService.CouponRow> activeCoupons=service.listCoupons().stream()
                        .filter(c->c.enabled&&"ACTIVE".equals(c.status)).collect(java.util.stream.Collectors.toList());
                request.setAttribute("broadcastCoupons",activeCoupons.stream().filter(c->!c.claimEnabled&&!c.rewardOnly).collect(java.util.stream.Collectors.toList()));
                request.setAttribute("broadcastVouchers",activeCoupons.stream().filter(c->c.claimEnabled||c.rewardOnly).collect(java.util.stream.Collectors.toList()));
                request.setAttribute("broadcastPromotions",service.listPromotions(false).stream().filter(p->p.enabled&&"ACTIVE".equals(p.status)).collect(java.util.stream.Collectors.toList()));
                request.setAttribute("customerRecipients",service.listCustomerRecipients());
                request.setAttribute("qaRecipients",service.listQaRecipients());
                request.setAttribute("broadcastHistory", service.broadcastHistory());
                String broadcastDetail = request.getParameter("detail");
                if (broadcastDetail != null && !broadcastDetail.trim().isEmpty()) {
                    request.setAttribute("broadcastDetailId", broadcastDetail.trim());
                    request.setAttribute("broadcastRecipients", service.broadcastRecipients(broadcastDetail.trim()));
                }
                break;
            default: tab = "coupons"; request.setAttribute("coupons", service.listCoupons().stream().filter(c -> !c.claimEnabled && !c.rewardOnly).collect(java.util.stream.Collectors.toList()));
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
                            request.getParameter("perUserLimit"), request.getParameter("maxDiscount"), request.getParameter("categoryId"), request.getParameter("brandId"), request.getParameter("seriesId"), request.getParameter("discountScope"), "on".equalsIgnoreCase(request.getParameter("claimEnabled")), request.getParameter("claimLimit"), request.getParameter("perUserClaimLimit"), "on".equalsIgnoreCase(request.getParameter("secretCode")));
                    if (err == null) {
                        int couponId=id>0?id:service.findCouponIdByCode(request.getParameter("code"));
                        String imageUrl=null;
                        try {
                            jakarta.servlet.http.Part banner=request.getPart("bannerImage");
                            if(banner!=null&&banner.getSize()>0){
                                if(banner.getSize()>5L*1024*1024)throw new java.io.IOException("Ảnh Banner vượt quá 5 MB.");
                                String mime=banner.getContentType();
                                if(mime==null||!java.util.Arrays.asList("image/jpeg","image/png","image/webp","image/gif").contains(mime.toLowerCase(java.util.Locale.ROOT).split(";")[0].trim()))throw new java.io.IOException("Định dạng ảnh Banner chỉ hỗ trợ JPG, PNG, WEBP hoặc GIF.");
                                try(java.io.InputStream in=banner.getInputStream()){imageUrl=fourSome.util.ImageStorageService.upload("promotion",in.readAllBytes(),mime);}
                            }
                            if(couponId>0&&"on".equalsIgnoreCase(request.getParameter("claimEnabled")))err=service.updateVoucherBanner(couponId,request.getParameter("bannerTitle"),request.getParameter("bannerDescription"),"on".equalsIgnoreCase(request.getParameter("showHomeBanner")),imageUrl);
                            if(err==null){ok=id==0?"Đã tạo mã giảm giá.":"Đã cập nhật mã giảm giá.";log(adminId,"COUPON_SAVE",couponId,ok);}
                        }catch(Exception uploadError){getServletContext().log("[AdminPromotionServlet] Banner upload failed",uploadError);err="Không tải được ảnh Banner: "+(uploadError.getMessage()==null?"Vui lòng kiểm tra ảnh và thử lại.":uploadError.getMessage());}
                    }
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
                            request.getParameter("value"), request.getParameter("minOrder"), request.getParameter("maxOrder"), request.getParameter("startDate"), request.getParameter("endDate"), adminId, request.getParameter("discountScope"),request.getParameter("usageLimit"),request.getParameter("perUserLimit"),request.getParameter("maxDiscount"));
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
                            request.getParameter("startDate"), request.getParameter("endDate"), request.getParameter("discountScope"), request.getParameterValues("requiredCategoryIds") == null ? "" : String.join(",", request.getParameterValues("requiredCategoryIds")), request.getParameter("sameProductPartId"),request.getParameter("usageLimit"),request.getParameter("perUserLimit"),request.getParameter("minOrder"),request.getParameter("maxOrder"),request.getParameter("maxDiscount"));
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
                    String campaignRef = request.getParameter("campaignRef");
                    if (campaignRef == null || campaignRef.trim().isEmpty()) {
                        err = "Vui l\u00f2ng ch\u1ecdn ch\u01b0\u01a1ng tr\u00ecnh khuy\u1ebfn m\u00e3i ho\u1eb7c m\u00e3 gi\u1ea3m gi\u00e1 \u0111ang ho\u1ea1t \u0111\u1ed9ng.";
                    } else if ("CUSTOMER".equalsIgnoreCase(scope)) {
                        int customerUserId=Integer.parseInt(request.getParameter("customerUserId"));
                        int n=service.broadcastToCustomerUser(request.getParameter("title"),request.getParameter("content"),customerUserId,campaignRef);
                        if(n==-1)err="Vui l\u00f2ng nh\u1eadp ti\u00eau \u0111\u1ec1 v\u00e0 n\u1ed9i dung!";
                        else if(n==-2)err="Kh\u00e1ch h\u00e0ng ho\u1eb7c ch\u01b0\u01a1ng tr\u00ecnh \u00e1p d\u1ee5ng kh\u00f4ng h\u1ee3p l\u1ec7/kh\u00f4ng c\u00f2n ho\u1ea1t \u0111\u1ed9ng.";
                        else if(n==0)err="Kh\u00f4ng g\u1eedi \u0111\u01b0\u1ee3c th\u00f4ng b\u00e1o t\u1edbi kh\u00e1ch h\u00e0ng \u0111\u00e3 ch\u1ecdn.";
                        else {ok="\u0110\u00e3 g\u1eedi th\u00f4ng b\u00e1o khuy\u1ebfn m\u00e3i t\u1edbi kh\u00e1ch h\u00e0ng #"+customerUserId+" k\u00e8m ch\u01b0\u01a1ng tr\u00ecnh \u00e1p d\u1ee5ng.";log(adminId,"PROMOTION_BROADCAST_CUSTOMER",customerUserId,ok);}
                    } else if ("QA".equalsIgnoreCase(scope)) {
                        err = "Không hỗ trợ gửi thông báo tới tài khoản kiểm thử QA.";
                    } else {
                        int n = service.broadcast(request.getParameter("title"), request.getParameter("content"), campaignRef);
                        if (n == -1) err = "Vui l\u00f2ng nh\u1eadp ti\u00eau \u0111\u1ec1 v\u00e0 n\u1ed9i dung!";
                        else if (n == -2) err = "Ch\u01b0\u01a1ng tr\u00ecnh \u00e1p d\u1ee5ng kh\u00f4ng t\u1ed3n t\u1ea1i ho\u1eb7c kh\u00f4ng c\u00f2n ho\u1ea1t \u0111\u1ed9ng.";
                        else { ok = "\u0110\u00e3 g\u1eedi th\u00f4ng b\u00e1o khuy\u1ebfn m\u00e3i \u0111\u1ebfn " + n + " kh\u00e1ch h\u00e0ng k\u00e8m ch\u01b0\u01a1ng tr\u00ecnh \u00e1p d\u1ee5ng."; log(adminId, "PROMOTION_BROADCAST", null, ok); }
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
