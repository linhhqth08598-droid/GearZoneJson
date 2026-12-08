package linhhqth08598.service;

import fourSome.model.PriceDropNotifications;
import linhhqth08598.dao.PriceDropNotificationsDAO;
import java.util.List;

public class PriceAlertService {
    private PriceDropNotificationsDAO dao = new PriceDropNotificationsDAO();

    public String registerPriceAlert(int userId, int partId) {
        double currentPrice = dao.getCurrentPrice(partId);
        if (currentPrice <= 0) return "Không tìm thấy sản phẩm hoặc giá hiện tại không hợp lệ!";
        if (dao.insertOrUpdate(userId, partId, currentPrice)) return null;
        return "Lỗi khi đăng ký theo dõi giá!";
    }

    public List<PriceDropNotifications> getAlerts(int userId) {
        return dao.getByUserId(userId);
    }

    public String deleteAlert(int notificationId, int userId) {
        if (dao.delete(notificationId, userId)) {
            return null;
        }
        return "Lỗi khi hủy theo dõi giá!";
    }
    
    // ==========================================
    // THÊM HÀM NÀY VÀO (Dùng cho nút Chuông ở detail.jsp)
    // ==========================================
    public String cancelAlertByPartId(int userId, int partId) {
        if (dao.deleteByPartId(userId, partId)) {
            return null;
        }
        return "Lỗi khi hủy theo dõi giá!";
    }
}
