package linhhqth08598.service;

import fourSome.model.ProductReturns;
import fourSome.model.Users;
import linhhqth08598.dao.ProductReturnsDAO;
import java.util.List;

/** Nghiệp vụ đổi trả / hoàn tiền (UC 288 - 295). */
public class ReturnService {

    private final ProductReturnsDAO dao = new ProductReturnsDAO();
    private final NotificationService notifications = new NotificationService();

    /** UC 288 + UC 289: khách gửi yêu cầu, hệ thống kiểm tra điều kiện trước khi ghi nhận. */
    public String createReturnRequest(int userId, int orderId, int partId, int quantity, String reason, String serial) {
        return createReturnRequest(userId, orderId, partId, quantity, reason, serial, "REFUND");
    }

    public String createReturnRequest(int userId, int orderId, int partId, int quantity, String reason,
            String serial, String requestedResolution) {
        if (!"REFUND".equalsIgnoreCase(requestedResolution) && !"EXCHANGE".equalsIgnoreCase(requestedResolution))
            return "Vui lòng chọn phương án đổi hàng hoặc hoàn tiền.";
        if (quantity <= 0) {
            return "Số lượng trả lại phải lớn hơn 0!";
        }
        if (reason == null || reason.trim().isEmpty()) {
            return "Vui lòng nhập lý do đổi trả!";
        }
        String eligibility = dao.checkEligibility(userId, orderId, partId, quantity);
        if (eligibility != null) {
            return eligibility;
        }

        ProductReturns request = new ProductReturns();
        request.setOrderId(orderId);
        request.setPartId(partId);
        request.setQuantity(quantity);
        request.setReason(reason.trim());
        request.setSerialNumber(serial);
        request.setRequestedResolution(requestedResolution.toUpperCase(java.util.Locale.ROOT));

        if (dao.insertReturnRequest(request)) {
            return null;
        }
        return "Lỗi hệ thống khi gửi yêu cầu!";
    }

    /** UC 289 dùng riêng (kiểm tra trước khi hiển thị form). */
    public String checkEligibility(int userId, int orderId, int partId, int quantity) {
        return dao.checkEligibility(userId, orderId, partId, quantity);
    }

    public List<ProductReturns> getUserReturns(int userId) {
        return dao.getByUserId(userId);
    }

    public List<ProductReturns> getAllReturnsForAdmin() {
        return dao.getAllReturnsForAdmin();
    }

    public double maxRefundAmount(int returnId) {
        return dao.maxRefundAmount(returnId);
    }

    /** UC 290 / 291: duyệt hoặc từ chối. */
    public String processReturnRequest(int returnId, String status, String rejectionReason, Users adminUser) {
        if (adminUser == null) return "Bạn chưa đăng nhập!";
        if (!"APPROVED".equals(status) && !"REJECTED".equals(status)) {
            return "Trạng thái không hợp lệ!";
        }
        if ("REJECTED".equals(status) && (rejectionReason == null || rejectionReason.trim().isEmpty())) {
            return "Vui lòng nhập lý do từ chối!";
        }
        if (dao.updateReturnStatus(returnId, status, rejectionReason == null ? null : rejectionReason.trim(), adminUser.getUserId())) {
            audit(adminUser, "UPDATE_RETURN_STATUS", returnId, "chuyển trạng thái yêu cầu đổi trả #" + returnId + " thành: " + status);
            notifyCustomer(returnId, "APPROVED".equals(status)
                    ? "Yêu cầu đổi trả #" + returnId + " đã được duyệt. Vui lòng gửi hàng về cửa hàng."
                    : "Yêu cầu đổi trả #" + returnId + " bị từ chối: " + rejectionReason);
            return null;
        }
        return "Không thể cập nhật: yêu cầu không còn ở trạng thái chờ duyệt!";
    }

    /** UC 292 + UC 293: tiếp nhận hàng hoàn trả, ghi tình trạng, nhập lại kho nếu còn dùng được. */
    public String receiveReturnedItem(int returnId, String condition, boolean restock, Users adminUser) {
        if (adminUser == null) return "Bạn chưa đăng nhập!";
        if (condition == null || condition.trim().isEmpty()) {
            return "Vui lòng ghi nhận tình trạng linh kiện hoàn trả!";
        }
        String err = dao.receiveReturn(returnId, condition.trim(), restock, adminUser.getUserId());
        if (err == null) {
            audit(adminUser, "RECEIVE_RETURN", returnId, "nhận hàng hoàn #" + returnId
                    + (restock ? " (nhập lại kho)" : " (hàng lỗi)") + ": " + condition.trim());
            notifyCustomer(returnId, "Cửa hàng đã nhận lại hàng của yêu cầu đổi trả #" + returnId + ". Cửa hàng sẽ kiểm tra và xử lý theo phương án đổi mới hoặc hoàn tiền.");
        }
        return err;
    }

    /** Đổi mới cùng mã linh kiện sau khi đã tiếp nhận và kiểm tra hàng hoàn. */
    public String processExchange(int returnId, Users adminUser) {
        if (adminUser == null) return "Bạn chưa đăng nhập!";
        String error = dao.exchange(returnId, adminUser.getUserId());
        if (error != null) return error;
        try {
            new dungntth08581.service.WarrantyService().issueWarrantiesForExchange(returnId, adminUser.getUserId());
        } catch (Exception warrantyError) {
            System.err.println("[RETURN] Không thể phát hành bảo hành cho hàng đổi #" + returnId + ": " + warrantyError.getMessage());
        }
        audit(adminUser, "EXCHANGE_RETURN", returnId, "xuất hàng thay thế cho yêu cầu #"+returnId);
        notifyCustomer(returnId, "Yêu cầu đổi trả #"+returnId+" đã được xử lý theo hình thức đổi mới. Cửa hàng đã xuất linh kiện thay thế cùng mã hàng; serial và phiếu bảo hành mới (nếu có) được hiển thị trong chi tiết yêu cầu.");
        return null;
    }

    /** UC 294: ghi nhận hoàn tiền. */
    public String processRefund(int returnId, double amount, String method, String txCode, Users adminUser) {
        if (adminUser == null) return "Bạn chưa đăng nhập!";
        if (!"CASH".equals(method) && !"BANK_TRANSFER".equals(method) && !"ORIGINAL_PAYMENT".equals(method)) {
            return "Phương thức hoàn tiền không hợp lệ!";
        }
        if (amount <= 0) return "Số tiền hoàn phải lớn hơn 0!";
        double max = dao.maxRefundAmount(returnId);
        if (max > 0 && amount > max + 0.5) {
            return "Số tiền hoàn vượt quá giá trị hàng trả (tối đa " + String.format("%,.0f", max) + " ₫)!";
        }
        if (!"CASH".equals(method) && (txCode == null || txCode.trim().isEmpty())) {
            return "Vui lòng nhập mã giao dịch hoàn tiền!";
        }
        if (!dao.refund(returnId, amount, method, txCode, adminUser.getUserId())) {
            return "Chỉ hoàn tiền cho yêu cầu đã nhận lại hàng!";
        }
        audit(adminUser, "REFUND_RETURN", returnId, "hoàn tiền " + String.format("%,.0f", amount) + " ₫ cho yêu cầu #" + returnId);
        notifyCustomer(returnId, "Yêu cầu đổi trả #" + returnId + " đã được hoàn tiền " + String.format("%,.0f", amount) + " ₫.");
        return null;
    }

    private void audit(Users admin, String action, int returnId, String text) {
        new AuditLogService().logAction(admin.getUserId(), action, "product_returns", returnId,
                "Admin " + admin.getEmail() + " đã " + text);
    }

    private void notifyCustomer(int returnId, String message) {
        int uid = dao.findOwnerUserId(returnId);
        if (uid > 0) {
            notifications.send(uid, "ORDER", "Đổi trả #" + returnId, message, "RETURN", returnId);
        }
    }
}
