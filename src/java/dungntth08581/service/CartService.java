package dungntth08581.service;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import fourSome.util.JsonTableAccess;
import fourSome.util.JsonUnitOfWork;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Giỏ hàng - JSON-only (cart_items, parts, inventory, categories, pc_builds, pc_build_details, users).
 * Đọc qua JSON cache; thao tác ghi dùng JsonUnitOfWork. Giỏ khách vãng lai nằm trong session/cookie.
 */
public class CartService {

    public static class CartLine {
        private int cartId, partId, quantity, available;
        private String partName, categoryCode;
        private int warrantyMonths;
        private double unitPrice;
        public int getCartId() { return cartId; }
        public int getPartId() { return partId; }
        public int getQuantity() { return quantity; }
        public int getAvailable() { return available; }
        public String getPartName() { return partName; }
        public String getCategoryCode() { return categoryCode; }
        public int getWarrantyMonths() { return warrantyMonths; }
        public double getUnitPrice() { return unitPrice; }
        public double getLineTotal() { return unitPrice * quantity; }
        public boolean isShortage() { return available < quantity; }
    }

    public static class AddResult {
        public boolean ok;
        public String message;
        public List<String> shortages = new ArrayList<>();
    }

    // ---------- helpers JSON ----------
    private interface Tables { JsonArray get(String table) throws Exception; }
    private static final Tables CACHE = JsonTableAccess::rows;

    private static int intOr0(JsonObject o, String k) {
        JsonElement e = o.get(k);
        return e == null || e.isJsonNull() ? 0 : e.getAsInt();
    }
    private static Integer intOrNull(JsonObject o, String k) {
        JsonElement e = o.get(k);
        return e == null || e.isJsonNull() ? null : e.getAsInt();
    }
    private static String str(JsonObject o, String k) {
        JsonElement e = o.get(k);
        return e == null || e.isJsonNull() ? null : e.getAsString();
    }
    private static BigDecimal dec(JsonObject o, String k) {
        JsonElement e = o.get(k);
        return e == null || e.isJsonNull() ? null : e.getAsBigDecimal();
    }
    private static double price(JsonObject part) {
        BigDecimal sale = dec(part, "sale_price");
        BigDecimal p = sale != null ? sale : dec(part, "base_price");
        return p == null ? 0 : p.doubleValue();
    }
    private static JsonObject row(JsonArray rows, String idCol, int id) {
        return JsonTableAccess.find(rows, idCol, id);
    }
    /** Tồn có thể bán phải đồng thời có tồn kho khả dụng và Serial IN_STOCK tương ứng. */
    private static int available(JsonArray inventory, int partId) {
        JsonObject i = row(inventory, "part_id", partId);
        if (i == null) return 0;
        int inventoryAvailable = Math.max(0, intOr0(i, "stock_quantity") - intOr0(i, "reserved_quantity") - intOr0(i, "damaged_quantity"));
        try {
            int serialAvailable = 0;
            for (JsonElement element : JsonTableAccess.rows("part_serials")) {
                if (!element.isJsonObject()) continue;
                JsonObject serial = element.getAsJsonObject();
                if (intOr0(serial, "part_id") == partId && "IN_STOCK".equalsIgnoreCase(str(serial, "status")))
                    serialAvailable++;
            }
            return Math.min(inventoryAvailable, serialAvailable);
        } catch (Exception ex) {
            System.err.println("[CartService] Không xác minh được Serial tồn kho: " + ex.getMessage());
            return 0;
        }
    }
    private static boolean activePart(Tables src, int partId) {
        try {
            JsonObject p = row(src.get("parts"), "part_id", partId);
            return p != null && "ACTIVE".equals(str(p, "status"));
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }
    private static String categoryCode(Tables src, JsonObject part) throws Exception {
        JsonObject category = row(src.get("categories"), "category_id", intOr0(part, "category_id"));
        String code = category == null ? null : str(category, "category_code");
        return code == null ? "" : code;
    }
    private static String now() { return LocalDateTime.now().toString(); }

    // ---------- giỏ của user ----------
    public List<CartLine> getCart(int userId) {
        try {
            return loadLines(CACHE, userId);
        } catch (Exception e) {
            e.printStackTrace();
            return new ArrayList<>();
        }
    }

    public List<CartLine> loadCartLineItems(JsonUnitOfWork uow, int userId) throws Exception {
        return loadLines(uow::table, userId);
    }

    private List<CartLine> loadLines(Tables src, int userId) throws Exception {
        JsonArray parts = src.get("parts"), inventory = src.get("inventory");
        List<JsonObject> carts = new ArrayList<>();
        for (JsonElement e : src.get("cart_items")) {
            JsonObject c = e.getAsJsonObject();
            if (intOr0(c, "user_id") == userId && "ACTIVE".equals(str(c, "status"))) carts.add(c);
        }
        carts.sort((a, b) -> {
            int t = String.valueOf(str(b, "added_at")).compareTo(String.valueOf(str(a, "added_at")));
            return t != 0 ? t : Integer.compare(intOr0(b, "cart_id"), intOr0(a, "cart_id"));
        });
        List<CartLine> list = new ArrayList<>();
        for (JsonObject c : carts) {
            JsonObject p = row(parts, "part_id", intOr0(c, "part_id"));
            if (p == null) continue;
            CartLine l = new CartLine();
            l.cartId = intOr0(c, "cart_id"); l.partId = intOr0(c, "part_id"); l.quantity = intOr0(c, "quantity");
            l.partName = str(p, "part_name"); l.categoryCode = categoryCode(src, p);
                l.warrantyMonths = Math.max(0, intOr0(p, "warranty_months")); l.unitPrice = price(p); l.available = available(inventory, l.partId);
            list.add(l);
        }
        return list;
    }

    /** Số dòng trong giỏ (hiện ở header: session "cartCount"). */
    public int countLines(int userId) {
        int n = 0;
        try {
            for (JsonElement e : JsonTableAccess.rows("cart_items")) {
                JsonObject c = e.getAsJsonObject();
                if (intOr0(c, "user_id") == userId && "ACTIVE".equals(str(c, "status"))) n++;
            }
        } catch (Exception e) { e.printStackTrace(); }
        return n;
    }

    /**
     * UC 98 / 221: thêm toàn bộ linh kiện của cấu hình vào giỏ (món đã có thì cộng dồn số lượng).
     * UC 99: kiểm tra tồn kho cả cấu hình - món thiếu hàng vẫn được thêm nhưng báo trong shortages.
     * Linh kiện đã ngừng bán bị bỏ qua và báo lại.
     */
    public AddResult addBuildToCart(int userId, int buildId) {
        AddResult res = new AddResult();
        try (JsonUnitOfWork uow = JsonUnitOfWork.begin()) {
            JsonObject build = uow.find("pc_builds", "build_id", buildId);
            String bs = build == null ? null : str(build, "status");
            if (build == null || intOr0(build, "user_id") != userId || !("DRAFT".equals(bs) || "SAVED".equals(bs))) {
                res.ok = false; res.message = "Không tìm thấy cấu hình của bạn!"; return res;
            }
            JsonArray parts = uow.table("parts"), inventory = uow.table("inventory");
            // Validate the complete build before writing any cart rows; never add a partial build.
            Map<Integer, Integer> requested = new LinkedHashMap<>();
            for (JsonElement e : uow.table("pc_build_details")) {
                JsonObject bd = e.getAsJsonObject();
                if (intOr0(bd, "build_id") == buildId && "ACTIVE".equals(str(bd, "status"))) requested.merge(intOr0(bd, "part_id"), intOr0(bd, "quantity"), Integer::sum);
            }
            List<String> blocked = new ArrayList<>();
            for (Map.Entry<Integer,Integer> entry : requested.entrySet()) {
                JsonObject p = row(parts, "part_id", entry.getKey());
                String name = p == null ? ("Linh kiện #" + entry.getKey()) : str(p, "part_name");
                int currentQty = 0;
                for (JsonElement ce : uow.table("cart_items")) { JsonObject c = ce.getAsJsonObject(); if (intOr0(c,"user_id")==userId && intOr0(c,"part_id")==entry.getKey() && "ACTIVE".equals(str(c,"status"))) currentQty += intOr0(c,"quantity"); }
                int avail = available(inventory, entry.getKey());
                if (p == null || !"ACTIVE".equals(str(p,"status")) || avail < currentQty + entry.getValue()) blocked.add(name + " (cần " + entry.getValue() + ", còn khả dụng " + Math.max(0, avail-currentQty) + ")");
            }
            if (!blocked.isEmpty()) { res.ok = false; res.shortages.addAll(blocked); res.message = "Không thể thêm cấu hình vì tồn kho không đủ: " + String.join("; ", blocked); return res; }
            int added = 0;
            for (JsonElement e : uow.table("pc_build_details")) {
                JsonObject bd = e.getAsJsonObject();
                if (intOr0(bd, "build_id") != buildId || !"ACTIVE".equals(str(bd, "status"))) continue;
                int partId = intOr0(bd, "part_id"), qty = intOr0(bd, "quantity");
                JsonObject p = row(parts, "part_id", partId);
                if (p == null) continue;
                String name = str(p, "part_name");
                int avail = available(inventory, partId);
                int currentQty = 0;
                for (JsonElement cartElement : uow.table("cart_items")) {
                    JsonObject cart = cartElement.getAsJsonObject();
                    if (intOr0(cart, "user_id") == userId && intOr0(cart, "part_id") == partId
                            && "ACTIVE".equals(str(cart, "status"))) currentQty += intOr0(cart, "quantity");
                }
                if (!"ACTIVE".equals(str(p, "status"))) { res.shortages.add(name + " (đã ngừng bán, không thêm)"); continue; }
                if (avail < currentQty + qty) {
                    res.shortages.add(name + " (còn khả dụng " + Math.max(avail - currentQty, 0) + ", cấu hình cần " + qty + ")");
                    continue;
                }
                upsert(uow, userId, partId, qty);
                added++;
            }
            if (added > 0) uow.commit("Cart: add build " + buildId + " user " + userId);
            res.ok = added > 0;
            res.message = added > 0 ? "Đã thêm " + added + " linh kiện của cấu hình vào giỏ hàng." : "Cấu hình chưa có linh kiện nào để thêm!";
            return res;
        } catch (Exception e) {
            e.printStackTrace();
            res.ok = false; res.message = "Không thêm được vào giỏ hàng, vui lòng thử lại!";
            return res;
        }
    }

    /** Cộng dồn số lượng nếu đã có dòng (mọi trạng thái, bật lại ACTIVE), ngược lại thêm dòng mới. */
    private void upsert(JsonUnitOfWork uow, int userId, int partId, int qty) throws Exception {
        boolean updated = false;
        for (JsonElement e : uow.table("cart_items")) {
            JsonObject c = e.getAsJsonObject();
            if (intOr0(c, "user_id") == userId && intOr0(c, "part_id") == partId) {
                c.addProperty("quantity", intOr0(c, "quantity") + qty);
                c.addProperty("status", "ACTIVE");
                c.addProperty("added_at", now());
                updated = true;
            }
        }
        if (updated) return;
        JsonObject n = new JsonObject();
        n.addProperty("user_id", userId);
        n.addProperty("part_id", partId);
        n.addProperty("quantity", qty);
        n.addProperty("added_at", now());
        n.addProperty("status", "ACTIVE");
        uow.insert("cart_items", "cart_id", n);
    }

    public static final String GUEST_CART_COOKIE = "GZ_GUEST_CART";

    public Map<Integer, Integer> readGuestCartFromCookie(jakarta.servlet.http.HttpServletRequest request) {
        Map<Integer, Integer> map = new LinkedHashMap<>();
        if (request == null || request.getCookies() == null) {
            return map;
        }
        for (jakarta.servlet.http.Cookie c : request.getCookies()) {
            if (GUEST_CART_COOKIE.equals(c.getName()) && c.getValue() != null && !c.getValue().isBlank()) {
                String decoded = java.net.URLDecoder.decode(c.getValue(), java.nio.charset.StandardCharsets.UTF_8);
                for (String token : decoded.split("\\|")) {
                    String[] parts = token.split(":");
                    if (parts.length == 2) {
                        try {
                            int partId = Integer.parseInt(parts[0].trim());
                            int qty = Integer.parseInt(parts[1].trim());
                            if (partId > 0 && qty >= 1 && qty <= 99) {
                                map.put(partId, Math.min(99, map.getOrDefault(partId, 0) + qty));
                            }
                        } catch (NumberFormatException ignored) {
                        }
                    }
                }
                break;
            }
        }
        return map;
    }

    public void writeGuestCartToCookie(jakarta.servlet.http.HttpServletRequest request,
                                       jakarta.servlet.http.HttpServletResponse response,
                                       Map<Integer, Integer> cartMap) {
        if (response == null) {
            return;
        }
        String raw = (cartMap == null || cartMap.isEmpty())
                ? ""
                : cartMap.entrySet().stream()
                        .filter(e -> e.getKey() != null && e.getKey() > 0 && e.getValue() != null && e.getValue() >= 1 && e.getValue() <= 99)
                        .map(e -> e.getKey() + ":" + e.getValue())
                        .collect(java.util.stream.Collectors.joining("|"));
        String encoded = java.net.URLEncoder.encode(raw, java.nio.charset.StandardCharsets.UTF_8);
        jakarta.servlet.http.Cookie cookie = new jakarta.servlet.http.Cookie(GUEST_CART_COOKIE, encoded);
        String ctx = (request == null) ? "" : request.getContextPath();
        cookie.setPath((ctx == null || ctx.isEmpty()) ? "/" : ctx);
        cookie.setHttpOnly(true);
        cookie.setMaxAge(raw.isEmpty() ? 0 : 7 * 24 * 3600);
        response.addCookie(cookie);
    }

    public Map<Integer, Integer> getGuestCartMap(jakarta.servlet.http.HttpServletRequest request,
                                                 jakarta.servlet.http.HttpSession session,
                                                 boolean create) {
        Map<Integer, Integer> map = getGuestCartMap(session, false);
        if (map.isEmpty() && request != null) {
            Map<Integer, Integer> fromCookie = readGuestCartFromCookie(request);
            if (!fromCookie.isEmpty()) {
                map.putAll(fromCookie);
                if (session != null) {
                    session.setAttribute("guestCart", map);
                }
            }
        }
        if (map.isEmpty() && create && session != null && session.getAttribute("guestCart") == null) {
            session.setAttribute("guestCart", map);
        }
        return map;
    }

    public void mergeGuestCartToUser(int userId, Map<Integer, Integer> guestMap) {
        if (userId <= 0 || guestMap == null || guestMap.isEmpty()) {
            return;
        }
        try (JsonUnitOfWork uow = JsonUnitOfWork.begin()) {
            JsonArray parts = uow.table("parts"), inventory = uow.table("inventory");
            boolean changed = false;
            for (Map.Entry<Integer, Integer> entry : guestMap.entrySet()) {
                int partId = entry.getKey();
                int guestQty = entry.getValue();
                if (partId <= 0 || guestQty <= 0) continue;
                JsonObject p = row(parts, "part_id", partId);
                boolean active = p != null && "ACTIVE".equals(str(p, "status"));
                int avail = Math.max(0, available(inventory, partId));
                if (!active || avail <= 0) continue;
                int existingQty = 0;
                for (JsonElement e : uow.table("cart_items")) {
                    JsonObject c = e.getAsJsonObject();
                    if (intOr0(c, "user_id") == userId && intOr0(c, "part_id") == partId && "ACTIVE".equals(str(c, "status"))) {
                        existingQty = intOr0(c, "quantity");
                        break;
                    }
                }
                int targetQty = Math.min(99, Math.min(avail, existingQty + guestQty));
                int delta = targetQty - existingQty;
                if (delta > 0) { upsert(uow, userId, partId, delta); changed = true; }
            }
            if (changed) uow.commit("Cart: merge guest cart into user " + userId);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /** Đọc/ghi giỏ hàng tạm trong session cho khách chưa đăng nhập (Map<Integer, Integer> partId -> quantity). */
    @SuppressWarnings("unchecked")
    public Map<Integer, Integer> getGuestCartMap(jakarta.servlet.http.HttpSession session, boolean create) {
        if (session == null) {
            return new LinkedHashMap<>();
        }
        Object raw = session.getAttribute("guestCart");
        if (raw instanceof Map) {
            Map<Integer, Integer> map = new LinkedHashMap<>();
            ((Map<?, ?>) raw).forEach((k, v) -> {
                if (k instanceof Integer && v instanceof Integer && (Integer) v > 0 && (Integer) v <= 99) {
                    map.put((Integer) k, (Integer) v);
                }
            });
            return map;
        }
        Map<Integer, Integer> created = new LinkedHashMap<>();
        if (create) {
            session.setAttribute("guestCart", created);
        }
        return created;
    }

    public List<CartLine> getGuestCart(jakarta.servlet.http.HttpSession session) {
        List<CartLine> list = new ArrayList<>();
        Map<Integer, Integer> map = getGuestCartMap(session, false);
        if (map.isEmpty()) {
            return list;
        }
        try {
            JsonArray parts = JsonTableAccess.rows("parts"), inventory = JsonTableAccess.rows("inventory");
            int idx = 1;
            for (Map.Entry<Integer, Integer> e : map.entrySet()) {
                JsonObject p = row(parts, "part_id", e.getKey());
                if (p == null || !"ACTIVE".equals(str(p, "status"))) continue;
                CartLine l = new CartLine();
                l.cartId = idx++;
                l.partId = intOr0(p, "part_id");
                l.partName = str(p, "part_name"); l.categoryCode = categoryCode(CACHE, p);
                l.warrantyMonths = Math.max(0, intOr0(p, "warranty_months"));
                l.unitPrice = price(p);
                l.quantity = e.getValue();
                l.available = available(inventory, l.partId);
                list.add(l);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return list;
    }

    public String addGuestPart(jakarta.servlet.http.HttpSession session, int partId, int qty) {
        if (qty < 1 || qty > 99) {
            return "Số lượng phải từ 1 đến 99!";
        }
        if (!activePart(CACHE, partId)) {
            return "Linh kiện không còn được bán!";
        }
        Map<Integer, Integer> map = getGuestCartMap(session, true);
        int nextQty = map.getOrDefault(partId, 0) + qty;
        try {
            int availableNow = available(CACHE.get("inventory"), partId);
            if (nextQty > availableNow) return "Rất tiếc, sản phẩm này chỉ còn tối đa " + Math.max(availableNow - map.getOrDefault(partId, 0), 0) + " chiếc trong kho.";
        } catch (Exception e) { return "Không thể kiểm tra tồn kho, vui lòng thử lại."; }
        if (nextQty > 99) return "Số lượng tối đa mỗi sản phẩm là 99.";
        map.put(partId, nextQty);
        session.setAttribute("guestCart", map);
        return null;
    }

    public String prepareGuestBuyNow(int partId, int qty) {
        if (partId <= 0) return "Dữ liệu sản phẩm không hợp lệ!";
        if (qty < 1 || qty > 99) return "Số lượng phải từ 1 đến 99!";
        if (!activePart(CACHE, partId)) return "Linh kiện không còn được bán!";
        try {
            int availableNow = available(CACHE.get("inventory"), partId);
            return availableNow >= qty ? null : "Sản phẩm chỉ còn " + Math.max(availableNow, 0) + " chiếc trong kho.";
        } catch (Exception e) { return "Không thể kiểm tra tồn kho, vui lòng thử lại."; }
    }

    public boolean updateGuestQuantity(jakarta.servlet.http.HttpSession session, int partId, int qty) {
        if (qty < 0 || qty > 99) {
            return false;
        }
        Map<Integer, Integer> map = getGuestCartMap(session, false);
        if (!map.containsKey(partId)) {
            return false;
        }
        if (qty == 0) {
            map.remove(partId);
        } else {
            try {
                int availableNow = available(CACHE.get("inventory"), partId);
                if (qty > availableNow) return false;
            } catch (Exception e) { return false; }
            map.put(partId, qty);
        }
        session.setAttribute("guestCart", map);
        return true;
    }

    public boolean removeGuestPart(jakarta.servlet.http.HttpSession session, int partId) {
        Map<Integer, Integer> map = getGuestCartMap(session, false);
        if (!map.containsKey(partId)) {
            return false;
        }
        map.remove(partId);
        session.setAttribute("guestCart", map);
        return true;
    }

    public List<PromotionService.Item> toPromotionItemsFromGuest(jakarta.servlet.http.HttpSession session) {
        return toPromotionItems(getGuestCart(session));
    }

    public fourSome.model.CompatibilityResult checkGuestCompatibility(jakarta.servlet.http.HttpSession session) {
        return checkCompatibilityForLines(getGuestCart(session));
    }

    /** Đảm bảo có tài khoản khách vãng lai trong bảng users để lưu đơn hàng không cần đăng nhập. */
    public static int getOrCreateGuestUserId(JsonUnitOfWork uow) throws Exception {
        for (JsonElement e : uow.table("users")) {
            JsonObject u = e.getAsJsonObject();
            String mail = str(u, "email");
            if (mail != null && mail.equalsIgnoreCase("guest@gearzone.local")) return intOr0(u, "user_id");
        }
        JsonObject n = new JsonObject();
        n.addProperty("email", "guest@gearzone.local");
        n.add("phone_number", JsonNull.INSTANCE);
        n.addProperty("password_hash", "GUEST_NO_LOGIN");
        n.addProperty("full_name", "Khách vãng lai");
        n.add("avatar_url", JsonNull.INSTANCE);
        n.addProperty("is_email_verified", false);
        n.addProperty("is_phone_verified", false);
        n.add("last_login_at", JsonNull.INSTANCE);
        n.addProperty("status", "ACTIVE");
        n.addProperty("created_at", now());
        n.addProperty("updated_at", now());
        return uow.insert("users", "user_id", n);
    }

    /** Thêm 1 linh kiện vào giỏ (cộng dồn nếu đã có). Trả null nếu thành công, ngược lại là thông báo lỗi. */
    public String addPart(int userId, int partId, int qty) {
        if (qty < 1 || qty > 99) return "Số lượng phải từ 1 đến 99!";
        try (JsonUnitOfWork uow = JsonUnitOfWork.begin()) {
            if (!activePart(uow::table, partId)) return "Linh kiện không còn được bán!";
            int availableNow = available(uow.table("inventory"), partId);
            int currentQty = 0;
            for (JsonElement e : uow.table("cart_items")) {
                JsonObject cart = e.getAsJsonObject();
                if (intOr0(cart, "user_id") == userId && intOr0(cart, "part_id") == partId && "ACTIVE".equals(str(cart, "status")))
                    currentQty += intOr0(cart, "quantity");
            }
            if (currentQty + qty > availableNow)
                return "Rất tiếc, sản phẩm này chỉ còn tối đa " + Math.max(availableNow - currentQty, 0) + " chiếc trong kho.";
            upsert(uow, userId, partId, qty);
            uow.commit("Cart: add part " + partId + " user " + userId);
            return null;
        } catch (Exception e) {
            e.printStackTrace();
            return "Không thêm được vào giỏ hàng, vui lòng thử lại!";
        }
    }

    /** Thêm nhiều linh kiện trong cùng một lần ghi; một món lỗi thì không thêm món nào. */
    public String addParts(int userId, List<Integer> partIds) {
        if (userId <= 0 || partIds == null || partIds.isEmpty()) {
            return "Danh sách linh kiện cần thêm vào giỏ không hợp lệ!";
        }
        java.util.LinkedHashSet<Integer> uniqueIds = new java.util.LinkedHashSet<>();
        for (Integer id : partIds) {
            if (id == null || id <= 0) return "Mã linh kiện không hợp lệ!";
            uniqueIds.add(id);
        }
        try (JsonUnitOfWork uow = JsonUnitOfWork.begin()) {
            for (Integer partId : uniqueIds) {
                if (!activePart(uow::table, partId)) return "Linh kiện #" + partId + " không còn được bán.";
                int currentQty = 0;
                for (JsonElement e : uow.table("cart_items")) {
                    JsonObject cart = e.getAsJsonObject();
                    if (intOr0(cart, "user_id") == userId && intOr0(cart, "part_id") == partId && "ACTIVE".equals(str(cart, "status")))
                        currentQty += intOr0(cart, "quantity");
                }
                if (currentQty + 1 > available(uow.table("inventory"), partId))
                    return "Linh kiện #" + partId + " đã hết hàng hoặc không đủ số lượng khả dụng.";
            }
            for (Integer partId : uniqueIds) upsert(uow, userId, partId, 1);
            uow.commit("Cart: add " + uniqueIds.size() + " parts user " + userId);
            return null;
        } catch (Exception e) {
            e.printStackTrace();
            return "Không thể thêm toàn bộ linh kiện vào giỏ hàng; mọi thay đổi đã được hoàn tác.";
        }
    }

    /** Kiểm tra hợp lệ món "Mua ngay" để thanh toán riêng lẻ mà không lẫn các món đang giữ trong giỏ hàng. */
    public String prepareBuyNow(int userId, int partId, int qty) {
        if (userId <= 0 || partId <= 0) return "Dữ liệu sản phẩm không hợp lệ!";
        if (qty < 1 || qty > 99) return "Số lượng phải từ 1 đến 99!";
        if (!activePart(CACHE, partId)) return "Linh kiện không còn được bán!";
        try {
            int availableNow = available(CACHE.get("inventory"), partId);
            return availableNow >= qty ? null : "Sản phẩm chỉ còn " + Math.max(availableNow, 0) + " chiếc trong kho.";
        } catch (Exception e) { return "Không thể kiểm tra tồn kho, vui lòng thử lại."; }
    }

    /** Lấy danh sách dòng hàng riêng cho chế độ "Mua ngay" (không đụng tới giỏ hàng đang lưu). */
    public List<CartLine> getBuyNowLines(int partId, int qty) {
        List<CartLine> list = new ArrayList<>();
        if (partId <= 0 || qty < 1 || qty > 99) {
            return list;
        }
        try {
            JsonObject p = row(JsonTableAccess.rows("parts"), "part_id", partId);
            if (p != null && "ACTIVE".equals(str(p, "status"))) {
                CartLine l = new CartLine();
                l.cartId = 0;
                l.partId = intOr0(p, "part_id");
                l.partName = str(p, "part_name"); l.categoryCode = categoryCode(CACHE, p);
                l.warrantyMonths = Math.max(0, intOr0(p, "warranty_months"));
                l.unitPrice = price(p);
                l.quantity = qty;
                l.available = available(JsonTableAccess.rows("inventory"), partId);
                list.add(l);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return list;
    }

    /** Lọc danh sách dòng hàng theo tập partId được chọn (nếu selectedPartIds null -> lấy toàn bộ). */
    public List<CartLine> filterLinesByPartIds(List<CartLine> lines, java.util.Collection<Integer> selectedPartIds) {
        if (lines == null || lines.isEmpty()) {
            return new ArrayList<>();
        }
        if (selectedPartIds == null) {
            return new ArrayList<>(lines);
        }
        if (selectedPartIds.isEmpty()) {
            return new ArrayList<>();
        }
        java.util.Set<Integer> set = new java.util.HashSet<>(selectedPartIds);
        List<CartLine> filtered = new ArrayList<>();
        for (CartLine l : lines) {
            if (set.contains(l.getPartId())) {
                filtered.add(l);
            }
        }
        return filtered;
    }

    /** Chuyển chuỗi partId phân tách dấu phẩy (ví dụ "1,4,7") sang danh sách số nguyên hợp lệ; trả null nếu tham số chưa được truyền. */
    public static java.util.List<Integer> parsePartIdSelection(String raw) {
        if (raw == null) {
            return null;
        }
        java.util.List<Integer> ids = new java.util.ArrayList<>();
        java.util.Set<Integer> seen = new java.util.LinkedHashSet<>();
        for (String token : raw.split(",")) {
            String t = token.trim();
            if (t.isEmpty()) continue;
            try {
                int id = Integer.parseInt(t);
                if (id > 0 && seen.add(id)) {
                    ids.add(id);
                }
            } catch (NumberFormatException ignored) {
            }
        }
        return ids;
    }

    /** Kiểm tra tương thích cho tập linh kiện chỉ định (dùng trong giỏ hàng khi chọn một số món). */
    public fourSome.model.CompatibilityResult checkCompatibilityForLines(List<CartLine> lines) {
        if (lines == null || lines.isEmpty()) {
            return new fourSome.model.CompatibilityResult();
        }
        Map<String, Integer> parts = new HashMap<>();
        try {
            JsonArray partRows = JsonTableAccess.rows("parts"), cats = JsonTableAccess.rows("categories");
            for (CartLine l : lines) {
                String k = slotOfPart(partRows, cats, l.getPartId());
                if (k != null) parts.put(k, l.getPartId());
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        if (parts.size() < 2) {
            return new fourSome.model.CompatibilityResult();
        }
        return new khanhnb08894.service.CompatibilityService().checkBuild(parts);
    }

    private static String slotOfPart(JsonArray partRows, JsonArray cats, int partId) {
        JsonObject p = row(partRows, "part_id", partId);
        Integer cid = p == null ? null : intOrNull(p, "category_id");
        JsonObject ca = cid == null ? null : row(cats, "category_id", cid);
        return slotKey(ca == null ? null : str(ca, "category_code"), ca == null ? null : str(ca, "category_name"));
    }

    public List<PromotionService.Item> toPromotionItems(List<CartLine> lines) {
        List<PromotionService.Item> list = new ArrayList<>();
        if (lines == null || lines.isEmpty()) {
            return list;
        }
        try {
            JsonArray partRows = JsonTableAccess.rows("parts"), cats = JsonTableAccess.rows("categories");
            for (CartLine l : lines) {
                JsonObject p = row(partRows, "part_id", l.getPartId());
                if (p == null) continue;
                PromotionService.Item it = new PromotionService.Item();
                it.partId = intOr0(p, "part_id");
                it.qty = l.getQuantity();
                it.categoryId = intOrNull(p, "category_id");
                it.brandId = intOrNull(p, "brand_id");
                it.seriesId = intOrNull(p, "series_id");
                BigDecimal sale = dec(p, "sale_price");
                it.unitPrice = sale != null ? sale : (dec(p, "base_price") == null ? BigDecimal.ZERO : dec(p, "base_price"));
                JsonObject ca = it.categoryId == null ? null : row(cats, "category_id", it.categoryId);
                it.slot = PromotionService.slotKey(ca == null ? null : str(ca, "category_code"), ca == null ? null : str(ca, "category_name"));
                list.add(it);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return list;
    }

    public boolean updateQuantity(int userId, int cartId, int qty) {
        if (qty < 0 || qty > 99) return false;
        if (qty == 0) {
            return remove(userId, cartId);
        }
        try (JsonUnitOfWork uow = JsonUnitOfWork.begin()) {
            JsonObject c = uow.find("cart_items", "cart_id", cartId);
            if (c == null || intOr0(c, "user_id") != userId) return false;
            int availableNow = available(uow.table("inventory"), intOr0(c, "part_id"));
            if (qty > availableNow) return false;
            c.addProperty("quantity", qty);
            uow.commit("Cart: update qty " + cartId);
            return true;
        } catch (Exception e) { e.printStackTrace(); return false; }
    }

    public boolean remove(int userId, int cartId) {
        try (JsonUnitOfWork uow = JsonUnitOfWork.begin()) {
            int n = uow.removeIf("cart_items", c -> intOr0(c, "cart_id") == cartId && intOr0(c, "user_id") == userId);
            if (n == 0) return false;
            uow.commit("Cart: remove " + cartId);
            return true;
        } catch (Exception e) { e.printStackTrace(); return false; }
    }

    // ---------- UC 219: kiểm tra tương thích các linh kiện trong giỏ (dùng CompatibilityService của Khánh) ----------

    /** Nhận diện loại linh kiện từ mã/tên danh mục (giống BuildPCService.slotKey). Null = không kiểm tra. */
    private static String slotKey(String code, String name) {
        String t = ((code == null ? "" : code) + " " + (name == null ? "" : name)).toUpperCase();
        if (t.contains("COOL") || t.contains("TẢN")) return "cooler";
        if (t.contains("CASE") || t.contains("VỎ MÁY") || t.contains("THÙNG MÁY")) return "case";
        if (t.contains("SSD")) return "ssd";
        if (t.contains("HDD") || t.contains("Ổ CỨNG")) return "hdd";
        if (t.contains("MONITOR") || t.contains("MÀN HÌNH")) return "monitor";
        if (t.contains("PSU") || t.contains("NGUỒN") || t.contains("POWER")) return "psu";
        if (t.contains("VGA") || t.contains("GPU") || t.contains("ĐỒ HỌA")) return "vga";
        if (t.contains("MAIN") || t.contains("MẠCH CHỦ")) return "main";
        if (t.contains("RAM")) return "ram";
        if (t.contains("CPU") || t.contains("VI XỬ LÝ")) return "cpu";
        return null;
    }

    /** Lỗi + cảnh báo tương thích của giỏ hàng. Giỏ có < 2 loại linh kiện cần so sánh thì trả kết quả rỗng. */
    public fourSome.model.CompatibilityResult checkCompatibility(int userId) {
        Map<String, Integer> parts = new HashMap<>();
        try {
            JsonArray partRows = JsonTableAccess.rows("parts"), cats = JsonTableAccess.rows("categories");
            List<JsonObject> carts = new ArrayList<>();
            for (JsonElement e : JsonTableAccess.rows("cart_items")) {
                JsonObject c = e.getAsJsonObject();
                if (intOr0(c, "user_id") == userId && "ACTIVE".equals(str(c, "status"))) carts.add(c);
            }
            carts.sort((a, b) -> {
                int t = String.valueOf(str(a, "added_at")).compareTo(String.valueOf(str(b, "added_at")));
                return t != 0 ? t : Integer.compare(intOr0(a, "cart_id"), intOr0(b, "cart_id"));
            });
            for (JsonObject c : carts) {
                int partId = intOr0(c, "part_id");
                JsonObject p = row(partRows, "part_id", partId);
                Integer cid = p == null ? null : intOrNull(p, "category_id");
                JsonObject ca = cid == null ? null : row(cats, "category_id", cid);
                if (ca == null) continue;   // JOIN categories (inner)
                String k = slotKey(str(ca, "category_code"), str(ca, "category_name"));
                if (k != null) parts.put(k, partId);
            }
        } catch (Exception e) { e.printStackTrace(); }
        if (parts.size() < 2) return new fourSome.model.CompatibilityResult();
        return new khanhnb08894.service.CompatibilityService().checkBuild(parts);
    }
}
