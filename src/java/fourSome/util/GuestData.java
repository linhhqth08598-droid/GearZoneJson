package fourSome.util;

import fourSome.model.ShippingAddresses;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/**
 * Dữ liệu tạm của khách vãng lai (chưa đăng nhập), lưu trong cookie của trình duyệt:
 * yêu thích, theo dõi giá, sổ địa chỉ, đơn đã đặt, cấu hình PC.
 * Khi đăng nhập, GuestMergeService gộp tất cả vào tài khoản rồi xóa cookie.
 * Xóa cookie/bộ nhớ đệm thì dữ liệu tạm mất luôn, không lấy lại được.
 *
 * Danh sách mã đơn / mã cấu hình được ký (HMAC) để khách không sửa cookie xem được đơn hay cấu hình của người khác.
 * Giá trị cookie chỉ dùng ký tự an toàn: chữ, số, '.', '~', '-', '_'.
 */
public final class GuestData {

    public static final String WISH = "GZ_GUEST_WISH";
    public static final String ALERT = "GZ_GUEST_ALERT";
    public static final String ADDR = "GZ_GUEST_ADDR";
    public static final String ORDERS = "GZ_GUEST_ORD";
    public static final String BUILDS = "GZ_GUEST_BLD";

    private static final int MAX_AGE = 365 * 24 * 3600;
    public static final int MAX_WISH = 50, MAX_ALERT = 30, MAX_ADDR = 5, MAX_IDS = 40;
    private static final String SECRET = "GearZone-guest-cookie-v1";

    private GuestData() { }

    // ---------------------------------------------------------------- cookie thô
    public static String read(HttpServletRequest req, String name) {
        Cookie[] cs = req.getCookies();
        if (cs == null) return null;
        for (Cookie c : cs) {
            if (name.equals(c.getName())) return c.getValue();
        }
        return null;
    }

    public static void write(HttpServletRequest req, HttpServletResponse res, String name, String value) {
        Cookie c = new Cookie(name, value);
        c.setPath(req.getContextPath().isEmpty() ? "/" : req.getContextPath());
        c.setMaxAge(value == null || value.isEmpty() ? 0 : MAX_AGE);
        c.setHttpOnly(true);
        res.addCookie(c);
    }

    public static void clear(HttpServletRequest req, HttpServletResponse res, String name) {
        Cookie c = new Cookie(name, "");
        c.setPath(req.getContextPath().isEmpty() ? "/" : req.getContextPath());
        c.setMaxAge(0);
        c.setHttpOnly(true);
        res.addCookie(c);
    }

    // ---------------------------------------------------------------- danh sách mã (yêu thích)
    public static List<Integer> ids(HttpServletRequest req, String name) {
        return parseIds(read(req, name));
    }

    public static void saveIds(HttpServletRequest req, HttpServletResponse res, String name, List<Integer> list, int max) {
        write(req, res, name, joinIds(list, max));
    }

    // ---------------------------------------------------------------- danh sách mã có chữ ký (đơn hàng, cấu hình PC)
    public static List<Integer> signedIds(HttpServletRequest req, String name) {
        String v = read(req, name);
        if (v == null) return new ArrayList<>();
        int i = v.lastIndexOf('~');
        if (i < 0) return new ArrayList<>();
        String body = v.substring(0, i);
        if (!sign(name + ":" + body).equals(v.substring(i + 1))) return new ArrayList<>();
        return parseIds(body);
    }

    public static void saveSignedIds(HttpServletRequest req, HttpServletResponse res, String name, List<Integer> list) {
        String body = joinIds(list, MAX_IDS);
        write(req, res, name, body.isEmpty() ? "" : body + "~" + sign(name + ":" + body));
    }

    public static void addSignedId(HttpServletRequest req, HttpServletResponse res, String name, int id) {
        List<Integer> list = signedIds(req, name);
        list.remove(Integer.valueOf(id));
        list.add(id);
        while (list.size() > MAX_IDS) list.remove(0);
        saveSignedIds(req, res, name, list);
    }

    /** Token xem một đơn sau khi quay về từ cổng thanh toán, không phụ thuộc JSESSIONID. */
    public static String createOrderAccessToken(int orderId, int userId) {
        long expiresAt = System.currentTimeMillis() + 2L * 60L * 60L * 1000L;
        String payload = orderId + "." + userId + "." + expiresAt;
        String encoded = Base64.getUrlEncoder().withoutPadding()
                .encodeToString(payload.getBytes(StandardCharsets.UTF_8));
        return encoded + "~" + sign("ORDER_VIEW:" + payload);
    }

    public static boolean verifyOrderAccessToken(int orderId, int userId, String token) {
        if (token == null || token.isBlank()) return false;
        try {
            int split = token.lastIndexOf('~');
            if (split <= 0) return false;
            String payload = new String(Base64.getUrlDecoder().decode(token.substring(0, split)),
                    StandardCharsets.UTF_8);
            String signature = token.substring(split + 1);
            if (!sign("ORDER_VIEW:" + payload).equals(signature)) return false;
            String[] fields = payload.split("\\.", -1);
            if (fields.length != 3) return false;
            return Integer.parseInt(fields[0]) == orderId
                    && Integer.parseInt(fields[1]) == userId
                    && Long.parseLong(fields[2]) >= System.currentTimeMillis();
        } catch (Exception ex) {
            return false;
        }
    }

    /** Ký origin của trình duyệt để PayOS callback có thể quay lại đúng hostname đã đăng nhập. */
    public static String createPayOsReturnToken(String origin) {
        try {
            java.net.URI uri = java.net.URI.create(origin);
            if (!isAllowedReturnUri(uri)) return null;
            long expiresAt = System.currentTimeMillis() + 2L * 60L * 60L * 1000L;
            String payload = uri.toString() + "|" + expiresAt;
            String encoded = Base64.getUrlEncoder().withoutPadding()
                    .encodeToString(payload.getBytes(StandardCharsets.UTF_8));
            return encoded + "~" + sign("PAYOS_RETURN:" + payload);
        } catch (Exception ex) {
            return null;
        }
    }

    public static String verifyPayOsReturnToken(String token) {
        if (token == null || token.isBlank()) return null;
        try {
            int split = token.lastIndexOf('~');
            if (split <= 0) return null;
            String payload = new String(Base64.getUrlDecoder().decode(token.substring(0, split)),
                    StandardCharsets.UTF_8);
            if (!sign("PAYOS_RETURN:" + payload).equals(token.substring(split + 1))) return null;
            int sep = payload.lastIndexOf('|');
            if (sep <= 0 || Long.parseLong(payload.substring(sep + 1)) < System.currentTimeMillis()) return null;
            String origin = payload.substring(0, sep);
            java.net.URI uri = java.net.URI.create(origin);
            return isAllowedReturnUri(uri) ? uri.toString() : null;
        } catch (Exception ex) {
            return null;
        }
    }

    private static boolean isAllowedReturnUri(java.net.URI uri) {
        if (uri == null || uri.getHost() == null || uri.getUserInfo() != null
                || uri.getQuery() != null || uri.getFragment() != null
                || (uri.getPath() != null && !uri.getPath().isEmpty())) return false;
        String scheme = uri.getScheme();
        if (!"http".equalsIgnoreCase(scheme) && !"https".equalsIgnoreCase(scheme)) return false;
        String host = uri.getHost().toLowerCase(java.util.Locale.ROOT);
        if (host.startsWith("[") && host.endsWith("]")) host = host.substring(1, host.length() - 1);
        if ("localhost".equals(host) || "127.0.0.1".equals(host) || "::1".equals(host)
                || host.startsWith("10.") || host.startsWith("192.168.")
                || host.matches("172\\.(1[6-9]|2[0-9]|3[01])\\..*")) return true;
        String configured = PayOSUtil.appBaseUrl();
        if (configured != null) {
            try { return host.equalsIgnoreCase(java.net.URI.create(configured).getHost()); }
            catch (Exception ignored) { }
        }
        return false;
    }

    // ---------------------------------------------------------------- theo dõi giá: partId -> giá mong muốn
    public static Map<Integer, Double> alerts(HttpServletRequest req) {
        Map<Integer, Double> map = new LinkedHashMap<>();
        String v = read(req, ALERT);
        if (v == null || v.isEmpty()) return map;
        for (String e : v.split("\\.")) {
            String[] p = e.split("~");
            if (p.length != 2) continue;
            try {
                double price = Double.parseDouble(p[1]);
                if (price > 0) map.put(Integer.parseInt(p[0]), price);
            } catch (NumberFormatException ignored) { }
        }
        return map;
    }

    public static void saveAlerts(HttpServletRequest req, HttpServletResponse res, Map<Integer, Double> map) {
        StringBuilder sb = new StringBuilder();
        int n = 0;
        List<Map.Entry<Integer, Double>> es = new ArrayList<>(map.entrySet());
        for (int i = Math.max(0, es.size() - MAX_ALERT); i < es.size(); i++) {
            if (n++ > 0) sb.append('.');
            sb.append(es.get(i).getKey()).append('~').append((long) Math.round(es.get(i).getValue()));
        }
        write(req, res, ALERT, sb.toString());
    }

    // ---------------------------------------------------------------- sổ địa chỉ
    public static List<ShippingAddresses> addresses(HttpServletRequest req) {
        List<ShippingAddresses> list = new ArrayList<>();
        String v = read(req, ADDR);
        if (v == null || v.isEmpty()) return list;
        for (String e : v.split("\\.")) {
            String[] f = e.split("~", -1);
            if (f.length != 8) continue;
            try {
                ShippingAddresses a = new ShippingAddresses();
                a.setAddressId(Integer.parseInt(f[0]));
                a.setRecipientName(dec(f[1]));
                a.setPhone(dec(f[2]));
                a.setProvince(dec(f[3]));
                a.setWard(dec(f[4]));
                a.setDetailedAddress(dec(f[5]));
                String st = dec(f[6]);
                a.setStreetName(st.isEmpty() ? null : st);
                a.setIsDefault("1".equals(f[7]));
                list.add(a);
            } catch (Exception ignored) { }
        }
        return list;
    }

    public static void saveAddresses(HttpServletRequest req, HttpServletResponse res, List<ShippingAddresses> list) {
        StringBuilder sb = new StringBuilder();
        int n = 0;
        for (ShippingAddresses a : list) {
            if (n++ >= MAX_ADDR) break;
            if (sb.length() > 0) sb.append('.');
            sb.append(a.getAddressId()).append('~')
              .append(enc(a.getRecipientName())).append('~').append(enc(a.getPhone())).append('~')
              .append(enc(a.getProvince())).append('~').append(enc(a.getWard())).append('~')
              .append(enc(a.getDetailedAddress())).append('~').append(enc(a.getStreetName())).append('~')
              .append(Boolean.TRUE.equals(a.getIsDefault()) ? "1" : "0");
        }
        write(req, res, ADDR, sb.toString());
    }

    // ---------------------------------------------------------------- tiện ích
    private static List<Integer> parseIds(String v) {
        List<Integer> list = new ArrayList<>();
        if (v == null || v.isEmpty()) return list;
        for (String s : v.split("\\.")) {
            if (s.matches("\\d{1,9}")) {
                Integer id = Integer.valueOf(s);
                if (!list.contains(id)) list.add(id);
            }
        }
        return list;
    }

    private static String joinIds(List<Integer> list, int max) {
        StringBuilder sb = new StringBuilder();
        int from = Math.max(0, list.size() - max);
        for (int i = from; i < list.size(); i++) {
            if (sb.length() > 0) sb.append('.');
            sb.append(list.get(i));
        }
        return sb.toString();
    }

    private static String enc(String s) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString((s == null ? "" : s).getBytes(StandardCharsets.UTF_8));
    }

    private static String dec(String s) {
        return new String(Base64.getUrlDecoder().decode(s), StandardCharsets.UTF_8);
    }

    private static String sign(String data) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(SECRET.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] h = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < 10; i++) sb.append(String.format("%02x", h[i]));
            return sb.toString();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
