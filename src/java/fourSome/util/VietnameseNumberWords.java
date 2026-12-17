package fourSome.util;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Chuyển số tiền VND thành chữ để in trên hóa đơn. */
public final class VietnameseNumberWords {
    private static final String[] DIGITS = {"không","một","hai","ba","bốn","năm","sáu","bảy","tám","chín"};
    private static final String[] GROUPS = {"","nghìn","triệu","tỷ","nghìn tỷ"};
    private VietnameseNumberWords() {}

    public static String toWords(double amount) {
        long value = BigDecimal.valueOf(Math.max(0d, amount)).setScale(0, RoundingMode.HALF_UP).longValue();
        if (value == 0) return "Không đồng";
        String raw = Long.toString(value);
        java.util.List<Integer> chunks = new java.util.ArrayList<>();
        while (value > 0) { chunks.add((int)(value % 1000)); value /= 1000; }
        StringBuilder out = new StringBuilder();
        for (int i = chunks.size() - 1; i >= 0; i--) {
            int n = chunks.get(i);
            if (n == 0) continue;
            boolean full = i != chunks.size() - 1;
            String part = readThree(n, full);
            if (!part.isEmpty()) {
                if (out.length() > 0) out.append(' ');
                out.append(part);
                if (i < GROUPS.length) out.append(' ').append(GROUPS[i]);
                else out.append(" tỷ");
            }
        }
        String result = out.toString().trim();
        return result.substring(0,1).toUpperCase(java.util.Locale.ROOT) + result.substring(1) + " đồng";
    }

    private static String readThree(int n, boolean full) {
        int h = n / 100, t = (n / 10) % 10, u = n % 10;
        StringBuilder s = new StringBuilder();
        if (h > 0) s.append(DIGITS[h]).append(" trăm");
        else if (full) s.append("không trăm");
        if (t > 1) {
            if (s.length() > 0) s.append(' ');
            s.append(DIGITS[t]).append(" mươi");
            if (u == 1) s.append(" mốt");
            else if (u == 4) s.append(" tư");
            else if (u == 5) s.append(" lăm");
            else if (u > 0) s.append(' ').append(DIGITS[u]);
        } else if (t == 1) {
            if (s.length() > 0) s.append(' ');
            s.append("mười");
            if (u == 5) s.append(" lăm");
            else if (u > 0) s.append(' ').append(DIGITS[u]);
        } else if (u > 0) {
            if (s.length() > 0) s.append(" lẻ ");
            s.append(DIGITS[u]);
        }
        return s.toString();
    }
}
