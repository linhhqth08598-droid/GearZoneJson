package fourSome.util;

import fourSome.model.Users;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/**
 * Persistent browser login token. The signature is bound to the user's current
 * password hash, so password changes and account changes invalidate old tokens.
 * The raw token is held only in an HttpOnly browser cookie, never in JSON storage.
 */
public final class RememberMeToken {
    public static final String COOKIE_NAME = "GZ_REMEMBER";
    public static final int MAX_AGE_SECONDS = 365 * 24 * 60 * 60;
    private static final String HMAC_ALGORITHM = "HmacSHA256";

    private RememberMeToken() {}

    public static String issue(Users user) {
        if (user == null || user.getUserId() == null
                || user.getPasswordHash() == null || user.getPasswordHash().isBlank()) {
            throw new IllegalArgumentException("Cannot issue remember token for invalid user.");
        }
        long expiresAt = System.currentTimeMillis() / 1000L + MAX_AGE_SECONDS;
        String payload = user.getUserId() + "." + expiresAt;
        return payload + "." + sign(payload, user.getPasswordHash());
    }

    public static Integer userIdFrom(String token) {
        try {
            String[] parts = token == null ? new String[0] : token.split("\\.", -1);
            if (parts.length != 3) return null;
            int userId = Integer.parseInt(parts[0]);
            long expiresAt = Long.parseLong(parts[1]);
            long now = System.currentTimeMillis() / 1000L;
            if (userId <= 0 || expiresAt <= now
                    || expiresAt > now + MAX_AGE_SECONDS + 60L) return null;
            return userId;
        } catch (RuntimeException ex) {
            return null;
        }
    }

    public static boolean verify(String token, Users user) {
        if (user == null || user.getUserId() == null || user.getPasswordHash() == null) return false;
        Integer tokenUserId = userIdFrom(token);
        if (tokenUserId == null || !tokenUserId.equals(user.getUserId())) return false;
        String[] parts = token.split("\\.", -1);
        String payload = parts[0] + "." + parts[1];
        try {
            byte[] expected = sign(payload, user.getPasswordHash()).getBytes(StandardCharsets.US_ASCII);
            byte[] actual = parts[2].getBytes(StandardCharsets.US_ASCII);
            return MessageDigest.isEqual(expected, actual);
        } catch (RuntimeException ex) {
            return false;
        }
    }

    public static void writeCookie(HttpServletRequest request, HttpServletResponse response, Users user) {
        String path = cookiePath(request);
        String value = COOKIE_NAME + "=" + issue(user)
                + "; Max-Age=" + MAX_AGE_SECONDS
                + "; Path=" + path
                + "; HttpOnly; SameSite=Lax"
                + (isSecureRequest(request) ? "; Secure" : "");
        response.addHeader("Set-Cookie", value);
    }

    public static void clearCookie(HttpServletRequest request, HttpServletResponse response) {
        String value = COOKIE_NAME + "=; Max-Age=0; Expires=Thu, 01 Jan 1970 00:00:00 GMT"
                + "; Path=" + cookiePath(request)
                + "; HttpOnly; SameSite=Lax"
                + (isSecureRequest(request) ? "; Secure" : "");
        response.addHeader("Set-Cookie", value);
    }

    public static String readCookie(HttpServletRequest request) {
        if (request.getCookies() == null) return null;
        for (jakarta.servlet.http.Cookie cookie : request.getCookies()) {
            if (COOKIE_NAME.equals(cookie.getName())) return cookie.getValue();
        }
        return null;
    }

    private static String cookiePath(HttpServletRequest request) {
        String contextPath = request.getContextPath();
        return contextPath == null || contextPath.isBlank() ? "/" : contextPath;
    }

    private static boolean isSecureRequest(HttpServletRequest request) {
        return request.isSecure()
                || "https".equalsIgnoreCase(request.getHeader("X-Forwarded-Proto"));
    }

    private static String sign(String payload, String passwordHash) {
        try {
            byte[] key = MessageDigest.getInstance("SHA-256")
                    .digest(("GearZoneRememberMe:v1:" + passwordHash).getBytes(StandardCharsets.UTF_8));
            Mac mac = Mac.getInstance(HMAC_ALGORITHM);
            mac.init(new SecretKeySpec(key, HMAC_ALGORITHM));
            return Base64.getUrlEncoder().withoutPadding()
                    .encodeToString(mac.doFinal(payload.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception ex) {
            throw new IllegalStateException("Unable to sign persistent login token.", ex);
        }
    }
}
