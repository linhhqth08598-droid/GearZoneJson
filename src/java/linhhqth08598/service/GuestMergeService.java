package linhhqth08598.service;

import dungntth08581.service.CartService;
import fourSome.model.ShippingAddresses;
import fourSome.util.GuestData;
import fourSome.util.JsonUnitOfWork;
import com.google.gson.JsonObject;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import linhhqth08598.dao.PriceDropNotificationsDAO;
import linhhqth08598.dao.ShippingAddressesDAO;
import linhhqth08598.dao.UserWishlistsDAO;

/**
 * Gộp dữ liệu tạm của khách (cookie) vào tài khoản vừa đăng nhập, rồi xóa cookie.
 * Mỗi nhóm dữ liệu gộp riêng: lỗi ở nhóm này không làm mất nhóm khác.
 */
public class GuestMergeService {

    public void mergeAll(HttpServletRequest req, HttpServletResponse res, int userId) {
        mergeWishlist(req, userId);
        mergeAlerts(req, userId);
        mergeAddresses(req, userId);
        mergeOrders(req, userId);
        mergeBuilds(req, userId);
        for (String c : new String[]{GuestData.WISH, GuestData.ALERT, GuestData.ADDR, GuestData.ORDERS, GuestData.BUILDS}) {
            if (GuestData.read(req, c) != null) GuestData.clear(req, res, c);
        }
        req.getSession().removeAttribute("guestOrderIds");
        req.getSession().removeAttribute("guestBuildIds");
    }

    private void mergeWishlist(HttpServletRequest req, int userId) {
        try {
            UserWishlistsDAO dao = new UserWishlistsDAO();
            for (Integer partId : GuestData.ids(req, GuestData.WISH)) dao.addToWishlist(userId, partId);
        } catch (Exception e) { e.printStackTrace(); }
    }

    private void mergeAlerts(HttpServletRequest req, int userId) {
        try {
            PriceDropNotificationsDAO dao = new PriceDropNotificationsDAO();
            for (Map.Entry<Integer, Double> e : GuestData.alerts(req).entrySet()) {
                if (!dao.checkExist(userId, e.getKey())) dao.insertOrUpdate(userId, e.getKey(), e.getValue());   // đã theo dõi rồi thì giữ mức giá cũ của tài khoản
            }
        } catch (Exception e) { e.printStackTrace(); }
    }

    private void mergeAddresses(HttpServletRequest req, int userId) {
        try {
            List<ShippingAddresses> guest = GuestData.addresses(req);
            if (guest.isEmpty()) return;
            ShippingAddressesDAO dao = new ShippingAddressesDAO();
            boolean hasDefault = false;
            for (ShippingAddresses a : dao.findByUserId(userId)) if (Boolean.TRUE.equals(a.getIsDefault())) hasDefault = true;
            for (ShippingAddresses a : guest) {
                a.setAddressId(null);
                a.setUserId(userId);
                boolean makeDefault = Boolean.TRUE.equals(a.getIsDefault()) && !hasDefault;
                a.setIsDefault(makeDefault);
                if (dao.insert(a) && makeDefault) hasDefault = true;
            }
        } catch (Exception e) { e.printStackTrace(); }
    }

    /** Đơn khách đã đặt (user_id = tài khoản khách dùng chung) chuyển sang tài khoản đăng nhập. */
    private void mergeOrders(HttpServletRequest req, int userId) {
        List<Integer> ids = new ArrayList<>(GuestData.signedIds(req, GuestData.ORDERS));
        Object s = req.getSession().getAttribute("guestOrderIds");
        if (s instanceof java.util.Collection) {
            for (Object o : (java.util.Collection<?>) s) if (o instanceof Integer && !ids.contains(o)) ids.add((Integer) o);
        }
        if (ids.isEmpty()) return;
        try (JsonUnitOfWork uow = JsonUnitOfWork.begin()) {
            int guestId = CartService.getOrCreateGuestUserId(uow);
            boolean changed = false;
            for (Integer id : ids) {
                JsonObject order = uow.find("orders", "order_id", id);
                if (order != null && integer(order, "user_id") == guestId) {
                    order.addProperty("user_id", userId);
                    changed = true;
                }
            }
            if (changed) uow.commit("GuestMerge: transfer guest orders to user " + userId);
        } catch (Exception e) { e.printStackTrace(); }
    }

    /** Cấu hình PC khách đã lưu (user_id NULL) gắn vào tài khoản. */
    private void mergeBuilds(HttpServletRequest req, int userId) {
        List<Integer> ids = new ArrayList<>(GuestData.signedIds(req, GuestData.BUILDS));
        Object s = req.getSession().getAttribute("guestBuildIds");
        if (s instanceof java.util.Collection) {
            for (Object o : (java.util.Collection<?>) s) if (o instanceof Integer && !ids.contains(o)) ids.add((Integer) o);
        }
        if (ids.isEmpty()) return;
        try (JsonUnitOfWork uow = JsonUnitOfWork.begin()) {
            boolean changed = false;
            for (Integer id : ids) {
                JsonObject build = uow.find("pc_builds", "build_id", id);
                if (build != null && (!build.has("user_id") || build.get("user_id").isJsonNull())) {
                    build.addProperty("user_id", userId);
                    changed = true;
                }
            }
            if (changed) uow.commit("GuestMerge: transfer guest builds to user " + userId);
        } catch (Exception e) { e.printStackTrace(); }
    }

    private static int integer(JsonObject row, String key) {
        return row == null || !row.has(key) || row.get(key).isJsonNull() ? 0 : row.get(key).getAsInt();
    }
}
