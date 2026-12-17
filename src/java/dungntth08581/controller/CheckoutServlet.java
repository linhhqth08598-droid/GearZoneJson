package dungntth08581.controller;

import dungntth08581.service.CartService;
import dungntth08581.service.OrderService;
import dungntth08581.service.PaymentService;
import fourSome.util.PayOSUtil;
import dungntth08581.service.PromotionService;
import fourSome.model.ShippingAddresses;
import fourSome.model.Users;
import linhhqth08598.service.UserService;

import java.io.IOException;
import java.util.List;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

/** Đặt hàng (bản gọn, thanh toán khi nhận hàng): /checkout. Địa chỉ lấy từ ShippingAddresses của Linh (UC 223). */
@WebServlet(name = "CheckoutServlet", urlPatterns = {"/checkout"})
public class CheckoutServlet extends HttpServlet {

    private final CartService cartService = new CartService();
    private final OrderService orderService = new OrderService();
    private final UserService userService = new UserService();
    private final PromotionService promotionService = new PromotionService();
    private final PaymentService paymentService = new PaymentService();

    private Users requireLogin(HttpServletRequest req, HttpServletResponse res) throws IOException {
        HttpSession session = req.getSession();
        Users user = (Users) session.getAttribute("loggedUser");
        if (user == null) {
            session.setAttribute("redirectAfterLogin", req.getRequestURI());
            res.sendRedirect(req.getContextPath() + "/auth?action=login");
        }
        return user;
    }

    private boolean isBuyNowMode(HttpServletRequest request) {
        return "1".equals(request.getParameter("buyNow"));
    }

    private Integer getBuyNowPartId(HttpServletRequest request) {
        if (!isBuyNowMode(request)) return null;
        HttpSession session = request.getSession(false);
        if (session == null) return null;
        Object v = session.getAttribute("buyNowPartId");
        return (v instanceof Integer && (Integer) v > 0) ? (Integer) v : null;
    }

    private Integer getBuyNowQty(HttpServletRequest request) {
        if (!isBuyNowMode(request)) return null;
        HttpSession session = request.getSession(false);
        if (session == null) return null;
        Object v = session.getAttribute("buyNowQty");
        return (v instanceof Integer && (Integer) v > 0) ? (Integer) v : null;
    }

    private List<Integer> resolveSelectedPartIds(HttpServletRequest request, HttpSession session, List<CartService.CartLine> allLines) {
        List<Integer> rawIds = CartService.parsePartIdSelection(request.getParameter("selectedPartIds"));
        if (rawIds == null && session != null) {
            Object saved = session.getAttribute("cartSelectedPartIds");
            if (saved instanceof List) {
                @SuppressWarnings("unchecked")
                List<Integer> list = (List<Integer>) saved;
                rawIds = new java.util.ArrayList<>(list);
            }
        }
        if (rawIds == null) {
            return null;
        }
        java.util.Set<Integer> validSet = new java.util.HashSet<>();
        for (CartService.CartLine l : allLines) {
            validSet.add(l.getPartId());
        }
        List<Integer> validIds = new java.util.ArrayList<>();
        for (Integer id : rawIds) {
            if (validSet.contains(id) && !validIds.contains(id)) {
                validIds.add(id);
            }
        }
        if (session != null) {
            session.setAttribute("cartSelectedPartIds", validIds);
        }
        return validIds;
    }

    private static String joinIds(List<Integer> ids) {
        if (ids == null || ids.isEmpty()) return "";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < ids.size(); i++) {
            if (i > 0) sb.append(",");
            sb.append(ids.get(i));
        }
        return sb.toString();
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        HttpSession session = request.getSession();
        Users user = (Users) session.getAttribute("loggedUser");
        int effectiveUserId = (user != null) ? user.getUserId() : 0;
        boolean buyNow = isBuyNowMode(request);
        boolean applyPromotions = !"0".equals(request.getParameter("applyPromotions"));
        boolean applyCombos = !"0".equals(request.getParameter("applyCombos"));
        Integer bnPartId = getBuyNowPartId(request);
        Integer bnQty = getBuyNowQty(request);
        if (buyNow && (bnPartId == null || bnQty == null)) {
            response.sendRedirect(request.getContextPath() + "/checkout");
            return;
        }
        List<CartService.CartLine> allCartLines = buyNow
                ? java.util.Collections.emptyList()
                : ((user != null) ? cartService.getCart(user.getUserId()) : cartService.getGuestCart(session));
        List<Integer> selectedIds = buyNow ? null : resolveSelectedPartIds(request, session, allCartLines);

        if ("preview".equals(request.getParameter("action"))) {
            List<PromotionService.Item> customItems = null;
            if (buyNow) {
                customItems = cartService.toPromotionItems(cartService.getBuyNowLines(bnPartId, bnQty));
            } else {
                List<CartService.CartLine> chosenLines = cartService.filterLinesByPartIds(allCartLines, selectedIds);
                customItems = cartService.toPromotionItems(chosenLines);
            }
            writePreview(request, response, effectiveUserId, customItems, applyPromotions, applyCombos);
            return;
        }
        List<CartService.CartLine> lines = buyNow
                ? cartService.getBuyNowLines(bnPartId, bnQty)
                : cartService.filterLinesByPartIds(allCartLines, selectedIds);
        if (lines.isEmpty()) {
            request.getSession().setAttribute("error", buyNow
                    ? "Sản phẩm mua ngay không còn khả dụng!"
                    : (allCartLines.isEmpty() ? "Giỏ hàng đang trống!" : "Vui lòng chọn ít nhất một sản phẩm trong giỏ hàng để đặt hàng!"));
            response.sendRedirect(request.getContextPath() + "/cart");
            return;
        }
        double total = 0;
        for (CartService.CartLine l : lines) total += l.getLineTotal();
        request.setAttribute("guestCheckout", user == null);
        request.setAttribute("buyNowMode", buyNow);
        request.setAttribute("selectedPartIdsParam", joinIds(selectedIds));
        request.setAttribute("cartLines", lines);
        request.setAttribute("cartTotal", total);
        request.setAttribute("addresses", (user != null) ? userService.getUserAddresses(user.getUserId()) : java.util.Collections.emptyList());
        java.util.List<int[]> shipLines = new java.util.ArrayList<>();
        for (CartService.CartLine l : lines) shipLines.add(new int[]{l.getPartId(), l.getQuantity()});
        java.util.List<OrderService.ShippingMethod> shipMethods = orderService.getShippingMethods(shipLines);
        double defaultShipFee = shipMethods.isEmpty() ? 0.0 : shipMethods.get(0).getFee();
        java.util.List<PromotionService.AvailableCoupon> availableCoupons = promotionService.listAvailableCoupons(
                cartService.toPromotionItems(lines), java.math.BigDecimal.valueOf(defaultShipFee), effectiveUserId);
        PromotionService.AvailableCoupon bestCoupon = null;
        for (PromotionService.AvailableCoupon ac : availableCoupons) {
            if (ac.isRecommended()) {
                bestCoupon = ac;
                break;
            }
        }
        String reqCoupon = request.getParameter("coupon");
        boolean explicitClear = "1".equals(request.getParameter("clearCoupon"));
        String initialCoupon = "";
        if (reqCoupon != null && !reqCoupon.trim().isEmpty()) {
            initialCoupon = reqCoupon.trim().toUpperCase();
        } else if (!explicitClear && bestCoupon != null && bestCoupon.getCode() != null) {
            initialCoupon = bestCoupon.getCode().trim().toUpperCase();
        }
        request.setAttribute("shippingMethods", shipMethods);
        request.setAttribute("availableCoupons", availableCoupons);
        request.setAttribute("recommendedCoupon", bestCoupon);
        request.setAttribute("couponCode", initialCoupon);
        request.setAttribute("suggestedCouponAuto", !explicitClear && (reqCoupon == null || reqCoupon.trim().isEmpty()) && bestCoupon != null && initialCoupon.equalsIgnoreCase(bestCoupon.getCode()));
        request.setAttribute("runningPromotions", promotionService.listPromotions(true));
        request.setAttribute("runningCombos", promotionService.listCombos());
        request.setAttribute("applyPromotions", applyPromotions);
        request.setAttribute("applyCombos", applyCombos);
        request.setAttribute("payosEnabled", PayOSUtil.isConfigured());
        request.setAttribute("maxCodAmount", dungntth08581.service.SettingsService.maxCodAmount());
        request.getRequestDispatcher("/views/dungntth08581/checkout/payment.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        Users user = (Users) request.getSession().getAttribute("loggedUser");
        HttpSession session = request.getSession();
        boolean buyNow = isBuyNowMode(request);
        Integer bnPartId = getBuyNowPartId(request);
        Integer bnQty = getBuyNowQty(request);
        List<CartService.CartLine> allCartLines = buyNow
                ? java.util.Collections.emptyList()
                : ((user != null) ? cartService.getCart(user.getUserId()) : cartService.getGuestCart(session));
        List<Integer> selectedIds = buyNow ? null : resolveSelectedPartIds(request, session, allCartLines);

        int methodId = 0;
        try { methodId = Integer.parseInt(request.getParameter("shippingMethodId")); } catch (Exception ignored) { }
        boolean storePickup = orderService.isActiveStorePickupMethod(methodId);
        ShippingAddresses chosen = null;
        if (user != null) {
            if (storePickup) {
                chosen = new ShippingAddresses();
                String recipient = user.getFullName();
                String phone = user.getPhoneNumber();
                if (recipient == null || recipient.isBlank() || phone == null || phone.isBlank()) {
                    try {
                        ShippingAddresses fallback = null;
                        for (ShippingAddresses saved : userService.getUserAddresses(user.getUserId())) {
                            if (fallback == null) fallback = saved;
                            if (saved.getIsDefault() != null && saved.getIsDefault()) { fallback = saved; break; }
                        }
                        if (fallback != null) {
                            if (recipient == null || recipient.isBlank()) recipient = fallback.getRecipientName();
                            if (phone == null || phone.isBlank()) phone = fallback.getPhone();
                        }
                    } catch (Exception ignored) { }
                }
                chosen.setRecipientName(recipient);
                chosen.setPhone(phone);
                chosen.setDetailedAddress("Nhận tại cửa hàng GearZone");
                chosen.setWard("");
                chosen.setProvince("");
            } else {
                try {
                    int addrId = Integer.parseInt(request.getParameter("addressId"));
                    for (ShippingAddresses a : userService.getUserAddresses(user.getUserId())) {
                        if (a.getAddressId() != null && a.getAddressId() == addrId) { chosen = a; break; }
                    }
                } catch (Exception ignored) { }
            }
        } else {
            String gName = request.getParameter("guestName");
            String gPhone = request.getParameter("guestPhone");
            String gAddress = request.getParameter("guestAddress");
            String gEmail = request.getParameter("guestEmail");
            if (gName != null && !gName.trim().isEmpty()
                    && gPhone != null && !gPhone.trim().isEmpty()
                    && (storePickup || (gAddress != null && !gAddress.trim().isEmpty()))) {
                chosen = new ShippingAddresses();
                chosen.setRecipientName(gName.trim());
                chosen.setPhone(gPhone.trim());
                chosen.setDetailedAddress(storePickup ? "Nhận tại cửa hàng GearZone" : gAddress.trim());
                chosen.setWard("");
                chosen.setProvince("");
                session.setAttribute("guestCheckoutEmail", gEmail == null ? "" : gEmail.trim());
            }
        }

        String payMethod = PaymentService.METHOD_PAYOS.equals(request.getParameter("paymentMethod")) ? PaymentService.METHOD_PAYOS : PaymentService.METHOD_COD;
        OrderService.PlaceResult r;
        if (user != null) {
            r = orderService.placeOrder(user.getUserId(), chosen, methodId, request.getParameter("note"),
                    request.getParameter("couponCode"), payMethod, buyNow ? bnPartId : null, buyNow ? bnQty : null,
                    buyNow ? null : selectedIds, !"0".equals(request.getParameter("applyPromotions")),
                    !"0".equals(request.getParameter("applyCombos")));
        } else {
            r = orderService.placeGuestOrder(session, chosen, methodId, request.getParameter("note"),
                    request.getParameter("couponCode"), payMethod, buyNow ? bnPartId : null, buyNow ? bnQty : null,
                    buyNow ? null : selectedIds, !"0".equals(request.getParameter("applyPromotions")),
                    !"0".equals(request.getParameter("applyCombos")));
        }
        if (r.error != null) {
            session.setAttribute("error", r.error);
            String cc = request.getParameter("couponCode");
            String qSep = buyNow ? "?buyNow=1" : "";
            if (!buyNow && selectedIds != null && !selectedIds.isEmpty()) {
                qSep += (qSep.isEmpty() ? "?" : "&") + "selectedPartIds=" + joinIds(selectedIds);
            }
            if (cc != null && !cc.trim().isEmpty()) {
                qSep += (qSep.isEmpty() ? "?" : "&") + "coupon=" + java.net.URLEncoder.encode(cc.trim(), java.nio.charset.StandardCharsets.UTF_8);
            } else {
                qSep += (qSep.isEmpty() ? "?" : "&") + "clearCoupon=1";
            }
            qSep += (qSep.isEmpty() ? "?" : "&") + "applyPromotions=" + ("0".equals(request.getParameter("applyPromotions")) ? "0" : "1");
            qSep += "&applyCombos=" + ("0".equals(request.getParameter("applyCombos")) ? "0" : "1");
            response.sendRedirect(request.getContextPath() + "/checkout" + qSep);
            return;
        }
        if (user == null) {
            // Khách vãng lai: nhớ đơn vừa đặt trong phiên để OrderServlet cho xem đúng đơn này.
            @SuppressWarnings("unchecked")
            java.util.Set<Integer> mine = (session.getAttribute("guestOrderIds") instanceof java.util.Set)
                    ? (java.util.Set<Integer>) session.getAttribute("guestOrderIds") : new java.util.LinkedHashSet<Integer>();
            mine.add(r.orderId);
            session.setAttribute("guestOrderIds", mine);
        }
        // Ghi cookie ký số cho cả tài khoản đăng nhập: PayOS có thể trả về hostname public
        // khác hostname người dùng đã đăng nhập, khiến trình duyệt không gửi JSESSIONID cũ.
        fourSome.util.GuestData.addSignedId(request, response, fourSome.util.GuestData.ORDERS, r.orderId);
        if (buyNow) {
            session.removeAttribute("buyNowPartId");
            session.removeAttribute("buyNowQty");
        } else {
            int remainingCount = (user != null)
                    ? cartService.countLines(user.getUserId())
                    : cartService.getGuestCart(session).size();
            session.setAttribute("cartCount", remainingCount);
            if (selectedIds != null) {
                java.util.Set<Integer> orderedSet = new java.util.HashSet<>(selectedIds);
                Object savedSel = session.getAttribute("cartSelectedPartIds");
                if (savedSel instanceof List) {
                    @SuppressWarnings("unchecked")
                    List<Integer> prev = (List<Integer>) savedSel;
                    List<Integer> nextSel = new java.util.ArrayList<>();
                    for (Integer id : prev) {
                        if (!orderedSet.contains(id)) {
                            nextSel.add(id);
                        }
                    }
                    session.setAttribute("cartSelectedPartIds", nextSel);
                } else {
                    session.removeAttribute("cartSelectedPartIds");
                }
            } else {
                session.removeAttribute("cartSelectedPartIds");
            }
            if (user == null) {
                cartService.writeGuestCartToCookie(request, response, cartService.getGuestCartMap(session, false));
            }
        }
        if (PaymentService.METHOD_PAYOS.equals(payMethod)) {
            int ownerId = (user != null) ? user.getUserId() : r.ownerUserId;
            PaymentService.LinkResult lr = paymentService.createLink(ownerId, r.orderId, PaymentCallbackServlet.baseUrl(request), PaymentCallbackServlet.browserOriginBaseUrl(request));
            if (lr.url != null) { response.sendRedirect(request.getContextPath() + "/payos-payment?id=" + r.orderId); return; }
            session.setAttribute("error", "Đơn " + r.orderCode + " đã được tạo nhưng chưa mở được trang thanh toán: " + lr.error + " Bạn có thể bấm \"Thanh toán lại\" bên dưới.");
            response.sendRedirect(request.getContextPath() + "/order?id=" + r.orderId);
            return;
        }
        if (r.needOtp && r.demoOtp != null) {
            session.setAttribute("demoOtp_" + r.orderId, r.demoOtp);   // OTP_DEMO_MODE: hiện mã trên trang đơn (chưa có cổng SMS)
        }
        session.setAttribute("message", "Đặt hàng thành công! Mã đơn: " + r.orderCode);
        response.sendRedirect(request.getContextPath() + "/order?id=" + r.orderId);
    }

    /** AJAX: /checkout?action=preview&code=..&shippingMethodId=.. -> JSON giảm giá để cập nhật tổng tiền (UC 224-226). Chỉ để hiển thị, đặt hàng vẫn tính lại ở server. */
    private void writePreview(HttpServletRequest request, HttpServletResponse response, int userId,
            List<PromotionService.Item> customItems, boolean applyPromotions, boolean applyCombos) throws IOException {
        double fee = 0;
        try {
            int mid = Integer.parseInt(request.getParameter("shippingMethodId"));
            java.util.List<int[]> shipLines = new java.util.ArrayList<>();
            if (customItems != null) {
                for (PromotionService.Item it : customItems) shipLines.add(new int[]{it.partId, it.qty});
            } else {
                for (CartService.CartLine l : cartService.getCart(userId)) shipLines.add(new int[]{l.getPartId(), l.getQuantity()});
            }
            for (OrderService.ShippingMethod m : orderService.getShippingMethods(shipLines)) if (m.getId() == mid) fee = m.getFee();
        } catch (Exception ignored) { }
        PromotionService.Result r = (customItems != null)
                ? promotionService.previewItems(customItems, request.getParameter("code"), fee, userId, applyPromotions, applyCombos)
                : promotionService.preview(userId, request.getParameter("code"), fee, applyPromotions, applyCombos);
        java.util.List<PromotionService.Item> effectiveItems = (customItems != null)
                ? customItems
                : (userId > 0 ? cartService.toPromotionItems(cartService.getCart(userId)) : java.util.Collections.emptyList());
        java.util.List<PromotionService.AvailableCoupon> coupons = promotionService.listAvailableCoupons(
                effectiveItems, java.math.BigDecimal.valueOf(fee), userId, applyPromotions, applyCombos);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        String err = r.getError() == null ? "null" : "\"" + r.getError().replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
        response.getWriter().write("{\"subtotal\":" + r.getSubtotal().toPlainString() + ",\"promo\":" + r.getPromoDiscount().add(r.getComboDiscount()).toPlainString()
                + ",\"coupon\":" + r.getCouponDiscount().toPlainString() + ",\"shipDiscount\":" + r.getShippingDiscount().toPlainString()
                + ",\"fee\":" + (long) fee + ",\"error\":" + err + ",\"lines\":" + linesJson(r) + ",\"coupons\":" + couponsJson(coupons) + "}");
    }

    private static String q(String v) { return "\"" + (v == null ? "" : v.replace("\\", "\\\\").replace("\"", "\\\"")) + "\""; }

    private static String couponsJson(List<PromotionService.AvailableCoupon> coupons) {
        StringBuilder sb = new StringBuilder("[");
        if (coupons != null) {
            for (PromotionService.AvailableCoupon c : coupons) {
                if (sb.length() > 1) sb.append(",");
                sb.append("{\"code\":").append(q(c.getCode()))
                  .append(",\"name\":").append(q(c.getName()))
                  .append(",\"type\":").append(q(c.getType()))
                  .append(",\"value\":").append(Math.round(c.getValue()))
                  .append(",\"conditionNote\":").append(q(c.getConditionNote()))
                  .append(",\"reason\":").append(q(c.getReason()))
                  .append(",\"estimatedDiscount\":").append(Math.round(c.getEstimatedDiscount()))
                  .append(",\"eligible\":").append(c.isEligible())
                  .append(",\"recommended\":").append(c.isRecommended())
                  .append("}");
            }
        }
        return sb.append("]").toString();
    }

    /** Chi tiết từng khoản giảm: [{"k":"Combo","n":"tên","a":123}, ...] */
    private static String linesJson(PromotionService.Result r) {
        StringBuilder sb = new StringBuilder("[");
        for (String[] l : r.getLines()) {
            if (sb.length() > 1) sb.append(",");
            sb.append("{\"k\":").append(q(l[0])).append(",\"n\":").append(q(l[1])).append(",\"a\":").append(l[2]).append("}");
        }
        return sb.append("]").toString();
    }
}