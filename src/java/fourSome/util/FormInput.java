package fourSome.util;

import java.sql.SQLException;

/**
 * Đọc dữ liệu form an toàn + đổi lỗi kỹ thuật thành thông báo tiếng Việt dễ hiểu.
 */
public final class FormInput {

    private FormInput() {
    }

    /** Đọc số tiền VNĐ (cho phép dấu chấm/phẩy ngăn cách hàng nghìn: "2.500.000" -> 2500000). */
    public static long parseMoney(String raw, String fieldName) {
        if (raw == null || raw.trim().isEmpty()) {
            throw new IllegalArgumentException("Vui lòng nhập " + fieldName + ".");
        }
        String digits = raw.replaceAll("[\\s.,₫đVNDvnd]", "");
        if (!digits.matches("\\d+")) {
            throw new IllegalArgumentException(capitalize(fieldName) + " chỉ được nhập số (VD: 2.500.000).");
        }
        if (digits.length() > 12) {
            throw new IllegalArgumentException(capitalize(fieldName) + " quá lớn.");
        }
        return Long.parseLong(digits);
    }

    /** Đọc số nguyên trong khoảng [min, max], báo lỗi nêu rõ tên trường. */
    public static int parseInt(String raw, String fieldName, int min, int max) {
        if (raw == null || raw.trim().isEmpty()) {
            throw new IllegalArgumentException("Vui lòng nhập " + fieldName + ".");
        }
        int v;
        try {
            v = Integer.parseInt(raw.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(capitalize(fieldName) + " phải là số nguyên.");
        }
        if (v < min || v > max) {
            throw new IllegalArgumentException(capitalize(fieldName) + " phải nằm trong khoảng " + min + " – " + max + ".");
        }
        return v;
    }

    /** Thông báo lỗi thân thiện cho người dùng cuối (không lộ chi tiết kỹ thuật). */
    public static String friendlyError(Throwable e) {
        if (e == null) {
            return "Đã xảy ra lỗi không xác định. Vui lòng thử lại.";
        }
        if (e instanceof NumberFormatException) {
            return "Dữ liệu số không hợp lệ. Vui lòng kiểm tra lại các ô số lượng / giá tiền.";
        }
        if (e instanceof IllegalArgumentException || e instanceof IllegalStateException) {
            String m = e.getMessage();
            return (m == null || m.trim().isEmpty()) ? "Dữ liệu không hợp lệ. Vui lòng kiểm tra lại." : m;
        }
        Throwable root = e;
        while (root.getCause() != null && root.getCause() != root) {
            root = root.getCause();
        }
        String m = String.valueOf(root.getMessage()).toLowerCase();
        if (e instanceof SQLException || root instanceof SQLException) {
            if (m.contains("duplicate") || m.contains("unique")) {
                return "Dữ liệu bị trùng (mã hoặc tên đã tồn tại). Vui lòng dùng giá trị khác.";
            }
            if (m.contains("foreign key") || m.contains("reference constraint")) {
                return "Dữ liệu liên quan không tồn tại hoặc đang được sử dụng ở nơi khác nên không thể lưu / xóa.";
            }
            if (m.contains("truncated")) {
                return "Nội dung nhập quá dài so với giới hạn cho phép. Vui lòng rút gọn.";
            }
            if (m.contains("check constraint")) {
                return "Có giá trị nằm ngoài phạm vi cho phép. Vui lòng kiểm tra lại.";
            }
            if (m.contains("cannot insert the value null") || m.contains("does not allow nulls")) {
                return "Còn thiếu thông tin bắt buộc. Vui lòng điền đầy đủ các ô có dấu *.";
            }
            if (m.contains("arithmetic overflow") || m.contains("out-of-range")) {
                return "Giá trị số quá lớn. Vui lòng nhập nhỏ hơn.";
            }
            return "Không lưu được vào cơ sở dữ liệu. Vui lòng kiểm tra lại thông tin và thử lại.";
        }
        return "Hệ thống gặp sự cố khi xử lý yêu cầu. Vui lòng thử lại sau.";
    }

    private static String capitalize(String s) {
        return (s == null || s.isEmpty()) ? "" : Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }
}
