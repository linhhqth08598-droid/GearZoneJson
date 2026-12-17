package dungntth08581.service;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import fourSome.model.ShippingAddresses;
import fourSome.util.JsonTableAccess;
import fourSome.util.JsonUnitOfWork;
import khanhnb08894.dao.PartSerialsDAO;
import khanhnb08894.service.InventoryService;
import linhhqth08598.service.AuditLogService;
import linhhqth08598.service.NotificationService;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.HashSet;
import java.util.Locale;
import java.util.Random;

/**
 * Đặt hàng / hủy đơn / cập nhật trạng thái (UC 222-235) - JSON-only.
 * Tạo đơn + giữ kho + xóa giỏ + dùng mã giảm giá nằm trong MỘT JsonUnitOfWork (ghi nhiều file JSON,
 * hoàn tác best-effort nếu lỗi - xem JsonUnitOfWork). Giá luôn lấy lại từ dữ liệu JSON, không tin client.
 */
public class OrderService {

    private final InventoryService inventory = new InventoryService();
    private final PartSerialsDAO serialsDAO = new PartSerialsDAO();
    private final NotificationService notifications = new NotificationService();
    private final PromotionService promotions = new PromotionService();
    private final PaymentService paymentService = new PaymentService();

    // ---------- DTO ----------
    public static class ShippingMethod {

        private int id;
        private String name;
        private double fee;
        private Integer days;
        private boolean storePickup;

        public boolean isStorePickup() { return storePickup; }

        public int getId() {
            return id;
        }

        public String getName() {
            return name;
        }

        public double getFee() {
            return fee;
        }

        public Integer getDays() {
            return days;
        }
    }

    public static class OrderRow {

        private int orderId, userId, createdBy;
        private String orderCode, status, recipient, phone, address, note, cancelReason, trackingCode, customerName;
        private boolean storePickup;
        private double total, fee, finalAmount, discount;
        private Timestamp createdAt;
        private String couponCode;
        private String paymentMethod, paymentStatus;
        private String customerEmail, createdByName, salesChannel, customerCompanyName, customerTaxCode;
        private Timestamp expectedDeliveryAt;
        private double memberDiscount, couponDiscount, shippingDiscount;
        private double refundedAmount;
        private int returnCount;
        private String returnStatus;
        private String cancelRequestStatus, cancelRequestReason, cancelRequestRejectReason, cancelRefundTransaction;
        private double cancelRefundAmount;
        private Timestamp cancelRequestedAt, cancelRefundedAt;

        public String getCancelRequestStatus() { return cancelRequestStatus; }
        public String getCancelRequestReason() { return cancelRequestReason; }
        public String getCancelRequestRejectReason() { return cancelRequestRejectReason; }
        public String getCancelRefundTransaction() { return cancelRefundTransaction; }
        public double getCancelRefundAmount() { return cancelRefundAmount; }
        public Timestamp getCancelRequestedAt() { return cancelRequestedAt; }
        public Timestamp getCancelRefundedAt() { return cancelRefundedAt; }
        public double getRefundedAmount() { return refundedAmount; }
        public int getReturnCount() { return returnCount; }
        public String getReturnStatus() { return returnStatus; }
        public double getNetAmount() { return Math.max(0, finalAmount - refundedAmount); }

        public int getOrderId() {
            return orderId;
        }

        public int getUserId() {
            return userId;
        }

        public int getCreatedBy() { return createdBy; }

        public String getOrderCode() {
            return orderCode;
        }

        public String getStatus() {
            return status;
        }

        public boolean isStorePickup() { return storePickup; }

        public String getRecipient() {
            return recipient;
        }

        public String getPhone() {
            return phone;
        }

        public String getAddress() {
            return address;
        }

        public String getNote() {
            return note;
        }

        public String getCancelReason() {
            return cancelReason;
        }

        public String getTrackingCode() {
            return trackingCode;
        }

        public String getCustomerName() {
            return customerName;
        }

        public double getTotal() {
            return total;
        }

        public double getFee() {
            return fee;
        }

        public double getFinalAmount() {
            return finalAmount;
        }

        public double getDiscount() {
            return discount;
        }

        public String getCouponCode() {
            return couponCode;
        }

        public String getPaymentMethod() {
            return paymentMethod;
        }

        public String getPaymentStatus() { return paymentStatus; }
        public String getCustomerEmail() { return customerEmail; }
        public String getCreatedByName() { return createdByName; }
        public String getSalesChannel() { return salesChannel; }
        public String getCustomerCompanyName() { return customerCompanyName; }
        public String getCustomerTaxCode() { return customerTaxCode; }
        public Timestamp getExpectedDeliveryAt() { return expectedDeliveryAt; }
        public String getExpectedDeliveryDateText() { return expectedDeliveryAt == null ? "" : expectedDeliveryAt.toLocalDateTime().format(DateTimeFormatter.ofPattern("dd/MM/yyyy")); }
        public String getCreatedDateText() { return createdAt == null ? "" : createdAt.toLocalDateTime().format(DateTimeFormatter.ofPattern("dd/MM/yyyy")); }
        public String getCreatedTimeText() { return createdAt == null ? "" : createdAt.toLocalDateTime().format(DateTimeFormatter.ofPattern("HH:mm:ss")); }
        public double getMemberDiscount() { return memberDiscount; }
        public double getCouponDiscount() { return couponDiscount; }
        public double getShippingDiscount() { return shippingDiscount; }

        public Timestamp getCreatedAt() {
            return createdAt;
        }

        /** Hạn giữ chỗ (đơn chờ OTP / chờ thanh toán); null nếu đơn không có hạn. */
        private Timestamp expiredAt;

        public Timestamp getExpiredAt() {
            return expiredAt;
        }

        /** Số mili-giây còn lại đến hạn giữ chỗ (0 nếu không có hạn hoặc đã quá hạn). */
        public long getRemainingMillis() {
            return expiredAt == null ? 0 : Math.max(0, expiredAt.getTime() - System.currentTimeMillis());
        }
    }

    public static class OrderLine {

        private int orderItemId, partId;
        private String partName;
        private int quantity;
        private double unitPrice;
        private String serialNumber;
        private int warrantyMonths;

        public int getWarrantyMonths() { return warrantyMonths; }

        public int getOrderItemId() {
            return orderItemId;
        }

        public int getPartId() {
            return partId;
        }

        public String getSerialNumber() {
            return serialNumber;
        }

        public String getPartName() {
            return partName;
        }

        public int getQuantity() {
            return quantity;
        }

        public double getUnitPrice() {
            return unitPrice;
        }

        public double getLineTotal() {
            return unitPrice * quantity;
        }
    }

    public static class PlaceResult {

        public int orderId;
        public int ownerUserId;
        public String orderCode;
        public String error;
        /** Đơn COD đang chờ khách nhập mã OTP. */
        public boolean needOtp;
        /** Mã OTP để hiện ngay trên trang (chỉ khi OTP_DEMO_MODE = true), ngược lại null. */
        public String demoOtp;
        /** Mã OTP thật vừa sinh (luôn có với đơn COD) - dùng để gửi email, không hiển thị ra trang. */
        public String otpCode;
        public int holdMinutes;
    }

    // ---------- helpers JSON ----------
    static int intOr0(JsonObject o, String k) {
        JsonElement e = o.get(k);
        return e == null || e.isJsonNull() ? 0 : e.getAsInt();
    }

    static Integer intOrNull(JsonObject o, String k) {
        JsonElement e = o.get(k);
        return e == null || e.isJsonNull() ? null : e.getAsInt();
    }

    static String str(JsonObject o, String k) {
        JsonElement e = o.get(k);
        return e == null || e.isJsonNull() ? null : e.getAsString();
    }

    static BigDecimal dec(JsonObject o, String k) {
        JsonElement e = o.get(k);
        return e == null || e.isJsonNull() ? null : e.getAsBigDecimal();
    }

    static double dbl(JsonObject o, String k) {
        BigDecimal v = dec(o, k);
        return v == null ? 0 : v.doubleValue();
    }

    static LocalDateTime time(String s) {
        if (s == null || s.isBlank()) return null;
        try { return LocalDateTime.parse(s); } catch (Exception ignored) { }
        try { return OffsetDateTime.parse(s).toLocalDateTime(); } catch (Exception ignored) { }
        try { return LocalDate.parse(s.length() > 10 ? s.substring(0, 10) : s).atStartOfDay(); } catch (Exception ignored) { }
        return null;
    }

    static Timestamp ts(JsonObject o, String k) {
        LocalDateTime t = time(str(o, k));
        return t == null ? null : Timestamp.valueOf(t);
    }

    static String now() {
        return LocalDateTime.now().toString();
    }

    private static String userActor(int userId) {
        try {
            JsonObject user = JsonTableAccess.find(JsonTableAccess.rows("users"), "user_id", userId);
            String name = str(user, "full_name");
            if (name != null && !name.isBlank()) return "Khách hàng: " + name;
        } catch (Exception ignored) { }
        return "Khách hàng #" + userId;
    }

    private static void addOrderEvent(JsonObject order, String event, String actor, String note) {
        JsonArray history = order.has("status_history") && order.get("status_history").isJsonArray()
                ? order.getAsJsonArray("status_history") : new JsonArray();
        JsonObject row = new JsonObject();
        row.addProperty("created_at", now());
        row.addProperty("event", event == null ? "" : event);
        row.addProperty("actor", actor == null ? "Hệ thống" : actor);
        row.addProperty("note", note == null ? "" : note);
        history.add(row);
        order.add("status_history", history);
    }

    private static String vietnameseStatusText(String value) {
        if (value == null || value.isEmpty()) return value;
        String[][] labels = {
            {"ORDER_OTP_VERIFIED", "Đã xác thực OTP"},
            {"ORDER_STATUS_CHANGED", "Cập nhật trạng thái đơn hàng"},
            {"ORDER_CREATED", "Đã tạo đơn hàng"},
            {"ORDER_CONFIRMED", "Cửa hàng đã tiếp nhận đơn"},
            {"ORDER_ASSEMBLING", "Đang chuẩn bị hàng"},
            {"ORDER_SHIPPING", "Đang giao hàng"},
            {"ORDER_DELIVERED", "Đã giao hàng"},
            {"ORDER_COMPLETED", "Đã hoàn tất đơn hàng"},
            {"ORDER_CANCELLED", "Đơn hàng đã hủy"},
            {"PENDING_OTP", "Chờ xác thực OTP"},
            {"PENDING_PAYMENT", "Chờ thanh toán"},
            {"DELIVERY_FAILED", "Giao thất bại / Hoàn hàng"},
            {"ASSEMBLING", "Đang chuẩn bị hàng"},
            {"CONFIRMED", "Chờ xác nhận"},
            {"SHIPPING", "Đang giao hàng"},
            {"DELIVERED", "Đã giao hàng"},
            {"COMPLETED", "Hoàn tất"},
            {"CANCELLED", "Đã hủy"},
            {"PENDING", "Chờ xử lý"}
        };
        String result = value;
        for (String[] label : labels) result = result.replace(label[0], label[1]);
        return result;
    }

    public List<Map<String, String>> getOrderTimeline(int orderId) {
        List<Map<String, String>> result = new ArrayList<>();
        try {
            JsonObject order = JsonTableAccess.find(JsonTableAccess.rows("orders"), "order_id", orderId);
            if (order == null || !order.has("status_history") || !order.get("status_history").isJsonArray()) return result;
            boolean storePickup = isStorePickupOrder(order);
            boolean paidPayOs=false;String paidAt=null;
            for(JsonElement pe:JsonTableAccess.rows("payments")){JsonObject p=pe.getAsJsonObject();if(intOr0(p,"order_id")==orderId&&"PAYOS".equalsIgnoreCase(str(p,"payment_method"))&&"PAID".equalsIgnoreCase(str(p,"payment_status"))){paidPayOs=true;paidAt=str(p,"paid_at");break;}}
            for (JsonElement element : order.getAsJsonArray("status_history")) {
                if (!element.isJsonObject()) continue;
                JsonObject event = element.getAsJsonObject();
                String rawEvent=str(event,"event"),rawNote=str(event,"note");
                if(paidPayOs&&((rawEvent!=null&&(rawEvent.contains("OTP")||rawEvent.contains("chờ thanh toán")))||(rawNote!=null&&(rawNote.contains("giữ hàng")||rawNote.contains("Chờ thanh toán")))))continue;
                // Pickup orders must not show carrier handoff/delivery events.
                if (storePickup && rawEvent != null && rawEvent.contains("Đã bàn giao đơn vị vận chuyển")) continue;
                Map<String, String> row = new HashMap<>();
                LocalDateTime eventTime = time(str(event, "created_at"));
                row.put("createdAt", eventTime == null ? "" : eventTime.format(java.time.format.DateTimeFormatter.ofPattern("HH:mm - dd/MM/yyyy")));
                row.put("createdAtRaw", str(event, "created_at"));
                String displayEvent = str(event, "event");
                String displayNote = str(event, "note");
                if (storePickup && displayEvent != null && displayEvent.contains("Đơn vị vận chuyển báo giao hàng thành công")) {
                    displayEvent = "Cửa hàng xác nhận đã bàn giao hàng cho khách";
                    displayNote = "Đơn nhận tại cửa hàng; cửa hàng xác nhận đã bàn giao trực tiếp cho khách.";
                }
                row.put("event", vietnameseStatusText(displayEvent));
                row.put("actor", vietnameseStatusText(str(event, "actor")));
                row.put("note", vietnameseStatusText(displayNote));
                result.add(row);
            }
            if(paidPayOs){
                boolean hasPaidEvent=result.stream().anyMatch(x->String.valueOf(x.get("event")).toLowerCase(Locale.ROOT).contains("thanh toán thành công"));
                if(!hasPaidEvent){Map<String,String> paidRow=new HashMap<>();LocalDateTime paidTime=time(paidAt);paidRow.put("createdAt",paidTime==null?"":paidTime.format(java.time.format.DateTimeFormatter.ofPattern("HH:mm - dd/MM/yyyy")));paidRow.put("createdAtRaw",paidAt==null?"":paidAt);paidRow.put("event","PayOS xác nhận thanh toán thành công");paidRow.put("actor","PayOS");paidRow.put("note","Đã thanh toán thành công. Đơn chuyển sang Chờ xác nhận; không còn thời hạn giữ chỗ thanh toán.");result.add(paidRow);}
            }
            result.sort((a, b) -> String.valueOf(b.get("createdAtRaw")).compareTo(String.valueOf(a.get("createdAtRaw"))));
        } catch (Exception ex) {
            System.err.println("[OrderService.getOrderTimeline] " + ex.getMessage());
        }
        return result;
    }

    static void putMoney(JsonObject o, String k, BigDecimal v) {
        if (v == null) { o.add(k, JsonNull.INSTANCE); return; }
        BigDecimal n = v.stripTrailingZeros();
        if (n.scale() < 0) n = n.setScale(0);
        o.addProperty(k, n);
    }

    static void putStr(JsonObject o, String k, String v) {
        if (v == null) o.add(k, JsonNull.INSTANCE); else o.addProperty(k, v);
    }

    static void putInt(JsonObject o, String k, Integer v) {
        if (v == null) o.add(k, JsonNull.INSTANCE); else o.addProperty(k, v);
    }

    private static JsonObject row(JsonArray rows, String idCol, int id) {
        return JsonTableAccess.find(rows, idCol, id);
    }

    // ---------- Đọc ----------
    /** Nhận diện phương thức khách tự đến lấy hàng tại cửa hàng. */
    public boolean isStorePickupMethod(int methodId) {
        if (methodId <= 0) return false;
        try {
            for (JsonElement e : JsonTableAccess.rows("shipping_methods")) {
                if (!e.isJsonObject()) continue;
                JsonObject method = e.getAsJsonObject();
                if (intOr0(method, "shipping_method_id") != methodId) continue;
                String code = str(method, "method_code");
                String name = str(method, "method_name");
                return "PICKUP".equalsIgnoreCase(code) || "STORE_PICKUP".equalsIgnoreCase(code)
                        || (name != null && (name.toLowerCase(Locale.ROOT).contains("nhận tại cửa hàng")
                        || name.toLowerCase(Locale.ROOT).contains("nhan tai cua hang")));
            }
        } catch (Exception ignored) { }
        return false;
    }

    /** Resolve fulfillment mode from the explicit order marker, with shipping method fallback for legacy orders. */
    private boolean isStorePickupOrder(JsonObject order) {
        if (order == null) return false;
        String fulfillment = str(order, "fulfillment_type");
        if ("STORE_PICKUP".equalsIgnoreCase(fulfillment)) return true;
        if ("DELIVERY".equalsIgnoreCase(fulfillment)) return false;
        String address = str(order, "shipping_address");
        if (address != null) {
            String normalized = address.trim().toLowerCase(Locale.ROOT);
            if (normalized.contains("nhận tại cửa hàng") || normalized.contains("nhan tai cua hang")) return true;
        }
        return isStorePickupMethod(intOr0(order, "shipping_method_id"));
    }

    /** Only permit pickup during checkout while the method is active. */
    public boolean isActiveStorePickupMethod(int methodId) {
        if (!isStorePickupMethod(methodId)) return false;
        try {
            for (JsonElement e : JsonTableAccess.rows("shipping_methods")) {
                JsonObject method = e.getAsJsonObject();
                if (intOr0(method, "shipping_method_id") == methodId)
                    return "ACTIVE".equals(str(method, "status"));
            }
        } catch (Exception ignored) { }
        return false;
    }

    public List<ShippingMethod> getShippingMethods() {
        List<ShippingMethod> list = new ArrayList<>();
        try {
            for (JsonElement e : JsonTableAccess.rows("shipping_methods")) {
                JsonObject o = e.getAsJsonObject();
                if (!"ACTIVE".equals(str(o, "status"))) continue;
                ShippingMethod m = new ShippingMethod();
                m.id = intOr0(o, "shipping_method_id");
                m.name = str(o, "method_name");
                m.fee = dbl(o, "base_fee");
                m.days = intOrNull(o, "estimated_days");
                m.storePickup = isStorePickupMethod(m.id);
                list.add(m);
            }
            // Default to delivery; store pickup remains available as a separate choice.
            list.sort((a, b) -> {
                if (a.storePickup != b.storePickup) return a.storePickup ? 1 : -1;
                return Double.compare(a.fee, b.fee);
            });
        } catch (Exception e) {
            e.printStackTrace();
        }
        return list;
    }

    /** Phương thức vận chuyển kèm phí ĐÃ TÍNH theo cân nặng/kích thước của các dòng trong giỏ (lines: {partId, quantity}). */
    public List<ShippingMethod> getShippingMethods(List<int[]> lines) {
        List<ShippingMethod> list = getShippingMethods();
        java.util.Map<Integer, BigDecimal> fees = new ShippingService().feesForAllMethods(lines);
        for (ShippingMethod m : list) {
            BigDecimal f = fees.get(m.id);
            if (m.storePickup) {
                m.fee = 0d;
            } else if (f != null) {
                m.fee = f.doubleValue();
            }
        }
        return list;
    }

    /** Thống kê hoàn tiền và trạng thái đổi trả theo đơn. */
    private Map<Integer, double[]> returnStats() throws Exception {
        Map<Integer, double[]> m = new HashMap<>();
        for (JsonElement e : JsonTableAccess.rows("product_returns")) {
            JsonObject r = e.getAsJsonObject();
            double[] s = m.computeIfAbsent(intOr0(r, "order_id"), k -> new double[5]);
            String status = str(r, "status");
            if ("REFUNDED".equals(status)) {
                s[0] += dbl(r, "refund_amount");
                s[2] += 1;
            } else if ("EXCHANGED".equals(status)) {
                s[3] += 1;
            } else if ("PENDING".equals(status) || "APPROVED".equals(status) || "RECEIVED".equals(status)) {
                s[4] += 1;
            }
            s[1] += 1;
        }
        return m;
    }

    private OrderRow map(JsonObject o, Map<Integer, double[]> stats) {
        OrderRow r = new OrderRow();
        r.storePickup = isStorePickupOrder(o);
        r.orderId = intOr0(o, "order_id");
        r.userId = intOr0(o, "user_id");
        r.orderCode = str(o, "order_code");
        r.status = str(o, "order_status");
        r.recipient = str(o, "recipient_name");
        r.phone = str(o, "recipient_phone");
        r.address = r.storePickup ? "Nhận tại cửa hàng GearZone"
                : fourSome.util.FormatUtil.cleanAddress(str(o, "shipping_address"));
        r.note = str(o, "note");
        r.cancelReason = str(o, "cancel_reason");
        r.trackingCode = r.storePickup ? null : str(o, "tracking_code");
        r.total = dbl(o, "total_amount");
        r.fee = dbl(o, "shipping_fee");
        r.finalAmount = dbl(o, "final_amount");
        double[] s = stats.get(r.orderId);
        if (s != null) {
            r.refundedAmount = s[0];
            r.returnCount = (int) s[1];
            int refunded = (int) s[2], exchanged = (int) s[3], pending = (int) s[4];
            if (refunded > 0 && exchanged > 0) r.returnStatus = "Đã đổi hàng & hoàn tiền";
            else if (exchanged > 0) r.returnStatus = "Đã đổi hàng";
            else if (refunded > 0) r.returnStatus = "Đã hoàn tiền";
            else if (pending > 0) r.returnStatus = "Đang xử lý đổi trả";
            else if (r.returnCount > 0) r.returnStatus = "Yêu cầu bị từ chối";
        }
        r.cancelRequestStatus = str(o, "cancel_request_status");
        if ("PENDING".equals(r.cancelRequestStatus)) r.returnStatus = "Yêu cầu hủy - chờ duyệt";
        else if ("REFUND_PENDING".equals(r.cancelRequestStatus)) r.returnStatus = "Đã hủy - chờ hoàn tiền";
        else if ("REFUNDED".equals(r.cancelRequestStatus)) r.returnStatus = "Đã hủy - đã hoàn tiền";
        else if ("REJECTED".equals(r.cancelRequestStatus)) r.returnStatus = "Yêu cầu hủy bị từ chối";
        r.cancelRequestReason = str(o, "cancel_request_reason");
        r.cancelRequestRejectReason = str(o, "cancel_request_reject_reason");
        r.cancelRefundTransaction = str(o, "cancel_refund_transaction");
        r.cancelRefundAmount = dbl(o, "cancel_refund_amount");
        r.cancelRequestedAt = ts(o, "cancel_requested_at");
        r.cancelRefundedAt = ts(o, "cancel_refunded_at");
        r.refundedAmount += r.cancelRefundAmount;
        r.createdAt = ts(o, "created_at");
        r.discount = dbl(o, "discount_amount");
        r.customerEmail = str(o, "customer_email");
        r.createdByName = str(o, "created_by_name");
        r.createdBy = intOr0(o, "created_by");
        r.salesChannel = str(o, "sales_channel");
        r.customerCompanyName = str(o, "customer_company_name");
        r.customerTaxCode = str(o, "customer_tax_code");
        r.expectedDeliveryAt = ts(o, "expected_delivery_at");
        r.memberDiscount = dbl(o, "member_discount_amount");
        r.couponDiscount = dbl(o, "coupon_discount_amount");
        r.shippingDiscount = dbl(o, "shipping_discount_amount");
        r.couponCode = str(o, "coupon_code");
        r.expiredAt = ts(o, "expired_at");
        return r;
    }

    /**
     * Đơn của user (null nếu không phải đơn của họ).
     */
    public OrderRow getUserOrder(int userId, int orderId) {
        try {
            JsonObject o = row(JsonTableAccess.rows("orders"), "order_id", orderId);
            if (o == null || intOr0(o, "user_id") != userId) return null;
            OrderRow r = map(o, returnStats());
            if (r.customerEmail == null) { JsonObject customer = row(JsonTableAccess.rows("users"), "user_id", userId); r.customerEmail = customer == null ? null : str(customer, "email"); }
            Integer cid = intOrNull(o, "coupon_id");
            if (cid != null) {
                JsonObject c = row(JsonTableAccess.rows("coupons"), "coupon_id", cid);
                r.couponCode = c == null ? null : str(c, "code");
            }
            loadPayment(r);
            return r;
        } catch (Exception e) {
            e.printStackTrace();
        }
        return null;
    }

    public OrderRow getAnyOrder(int orderId) {
        try {
            JsonObject o = row(JsonTableAccess.rows("orders"), "order_id", orderId);
            if (o == null) return null;
            OrderRow r = map(o, returnStats());
            if (r.customerEmail == null && r.userId > 0) { JsonObject customer = row(JsonTableAccess.rows("users"), "user_id", r.userId); r.customerEmail = customer == null ? null : str(customer, "email"); }
            Integer cid = intOrNull(o, "coupon_id");
            if (r.couponCode == null && cid != null) { JsonObject c = row(JsonTableAccess.rows("coupons"), "coupon_id", cid); r.couponCode = c == null ? null : str(c, "code"); }
            loadPayment(r);
            return r;
        } catch (Exception e) {
            e.printStackTrace();
        }
        return null;
    }

    /** Nạp phương thức + trạng thái thanh toán mới nhất của đơn. */
    private void loadPayment(OrderRow o) throws Exception {
        JsonObject latest = null;
        for (JsonElement e : JsonTableAccess.rows("payments")) {
            JsonObject p = e.getAsJsonObject();
            if (intOr0(p, "order_id") == o.orderId && (latest == null || intOr0(p, "payment_id") > intOr0(latest, "payment_id"))) latest = p;
        }
        if (latest != null) {
            o.paymentMethod = str(latest, "payment_method");
            o.paymentStatus = str(latest, "payment_status");
        }
    }

    private List<String> verifiedSerials(int partId, String raw, boolean delivered) {
        List<String> result = new ArrayList<>();
        if (raw == null || raw.isBlank()) return result;
        Set<String> seen = new HashSet<>();
        try {
            for (String candidate : PartSerialsDAO.splitSerials(raw)) {
                for (JsonElement element : JsonTableAccess.rows("part_serials")) {
                    JsonObject stock = element.getAsJsonObject();
                    String serial = str(stock, "serial_number"), status = str(stock, "status");
                    boolean allowed = "SOLD".equalsIgnoreCase(status)
                            || (!delivered && "RESERVED".equalsIgnoreCase(status));
                    if (serial != null && serial.equalsIgnoreCase(candidate)
                            && intOr0(stock, "part_id") == partId && allowed
                            && seen.add(serial.toUpperCase(Locale.ROOT))) {
                        result.add(serial);
                        break;
                    }
                }
            }
        } catch (Exception e) {
            System.err.println("[OrderService.verifiedSerials] " + e.getMessage());
        }
        return result;
    }

    public List<OrderLine> getLines(int orderId) {
        List<OrderLine> list = new ArrayList<>();
        // Luôn đối chiếu serial với kho trước khi dựng hóa đơn/chi tiết đơn.
        ensureSerialsForOrder(orderId);
        try {
            OrderRow currentOrder = getAnyOrder(orderId);
            boolean delivered = currentOrder != null
                    && ("DELIVERED".equalsIgnoreCase(currentOrder.status) || "COMPLETED".equalsIgnoreCase(currentOrder.status));
            JsonArray parts = JsonTableAccess.rows("parts");
            JsonArray warrantyRows = JsonTableAccess.rows("e_warranties");
            List<JsonObject> items = new ArrayList<>();
            for (JsonElement e : JsonTableAccess.rows("order_items")) {
                JsonObject oi = e.getAsJsonObject();
                if (intOr0(oi, "order_id") == orderId) items.add(oi);
            }
            items.sort((a, b) -> Integer.compare(intOr0(a, "order_item_id"), intOr0(b, "order_item_id")));
            for (JsonObject oi : items) {
                JsonObject p = row(parts, "part_id", intOr0(oi, "part_id"));
                if (p == null) continue;
                OrderLine l = new OrderLine();
                l.partName = str(p, "part_name");
                l.warrantyMonths = intOr0(p, "warranty_months");
                l.quantity = intOr0(oi, "quantity");
                l.unitPrice = dbl(oi, "unit_price");
                int partId = intOr0(oi, "part_id");
                List<String> verified = verifiedSerials(partId, str(oi, "serial_number"), delivered);
                // Chỉ in serial thật có trong kho, đúng linh kiện và đúng trạng thái.
                if (verified.isEmpty()) {
                    for (JsonElement warrantyElement : warrantyRows) {
                        if (!warrantyElement.isJsonObject()) continue;
                        JsonObject warranty = warrantyElement.getAsJsonObject();
                        if (intOr0(warranty, "order_id") != orderId || intOr0(warranty, "part_id") != partId) continue;
                        String serial = str(warranty, "serial_number");
                        if (serial != null && verifiedSerials(partId, serial, true).stream().anyMatch(real -> real.equalsIgnoreCase(serial))
                                && verified.stream().noneMatch(existing -> existing.equalsIgnoreCase(serial))) verified.add(serial);
                    }
                }
                l.serialNumber = verified.isEmpty() ? null : String.join(", ", verified);
                l.orderItemId = intOr0(oi, "order_item_id");
                l.partId = intOr0(oi, "part_id");
                list.add(l);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return list;
    }

    /**
     * Admin: danh sách đơn, lọc theo trạng thái (null/rỗng = tất cả), mới nhất trước.
     */
    public List<OrderRow> listForAdmin(String status) {
        List<OrderRow> list = new ArrayList<>();
        boolean f = status != null && !status.isEmpty();
        try {
            Map<Integer, double[]> stats = returnStats();
            JsonArray users = JsonTableAccess.rows("users");
            for (JsonElement e : JsonTableAccess.rows("orders")) {
                JsonObject o = e.getAsJsonObject();
                if (f && !status.equals(str(o, "order_status"))) continue;
                OrderRow r = map(o, stats);
                JsonObject u = row(users, "user_id", r.userId);
                r.customerName = u == null ? null : str(u, "full_name");
                list.add(r);
            }
            list.sort((a, b) -> {
                if (a.createdAt == null) return b.createdAt == null ? 0 : 1;
                if (b.createdAt == null) return -1;
                return b.createdAt.compareTo(a.createdAt);
            });
        } catch (Exception e) {
            e.printStackTrace();
        }
        return list;
    }

    // ---------- Đặt hàng (UC 222-227, 229) ----------
    public PlaceResult placeOrder(int userId, ShippingAddresses addr, int shippingMethodId, String note) {
        return placeOrder(userId, addr, shippingMethodId, note, null);
    }

    /**
     * UC 224: couponCode có thể null/rỗng. Giảm giá tính lại ở server; mã
     * sai/hết hạn -> không đặt đơn, báo lỗi để khách sửa.
     */
    public PlaceResult placeOrder(int userId, ShippingAddresses addr, int shippingMethodId, String note, String couponCode) {
        return placeOrder(userId, addr, shippingMethodId, note, couponCode, PaymentService.METHOD_COD);
    }

    /**
     * paymentMethod: COD hoặc PAYOS (UC 228/229). PAYOS: đơn + payments PENDING
     * được tạo, controller gọi PaymentService.createLink để sang trang thanh
     * toán.
     */
    public PlaceResult placeOrder(int userId, ShippingAddresses addr, int shippingMethodId, String note, String couponCode, String paymentMethod) {
        return placeOrder(userId, addr, shippingMethodId, note, couponCode, paymentMethod, null, null);
    }

    public PlaceResult placeOrder(int userId, ShippingAddresses addr, int shippingMethodId, String note, String couponCode, String paymentMethod, Integer buyNowPartId, Integer buyNowQty) {
        return placeOrder(userId, addr, shippingMethodId, note, couponCode, paymentMethod, buyNowPartId, buyNowQty, null);
    }

    public PlaceResult placeOrder(int userId, ShippingAddresses addr, int shippingMethodId, String note, String couponCode, String paymentMethod, Integer buyNowPartId, Integer buyNowQty, java.util.List<Integer> selectedPartIds) {
        return placeOrder(userId, addr, shippingMethodId, note, couponCode, paymentMethod, buyNowPartId, buyNowQty, selectedPartIds, true, true);
    }

    public PlaceResult placeOrder(int userId, ShippingAddresses addr, int shippingMethodId, String note,
            String couponCode, String paymentMethod, Integer buyNowPartId, Integer buyNowQty,
            java.util.List<Integer> selectedPartIds, boolean applyPromotions, boolean applyCombos) {
        return placeOrderInternal(userId, addr, shippingMethodId, note, couponCode, paymentMethod,
                buyNowPartId, buyNowQty, null, false, selectedPartIds, applyPromotions, applyCombos);
    }

    /** Đặt hàng cho khách vãng lai không cần đăng nhập: lưu giỏ tạm trong session và ghi đơn gắn tài khoản khách hệ thống. */
    public PlaceResult placeGuestOrder(jakarta.servlet.http.HttpSession session, ShippingAddresses addr, int shippingMethodId, String note, String couponCode, String paymentMethod, Integer buyNowPartId, Integer buyNowQty) {
        return placeGuestOrder(session, addr, shippingMethodId, note, couponCode, paymentMethod, buyNowPartId, buyNowQty, null);
    }

    public PlaceResult placeGuestOrder(jakarta.servlet.http.HttpSession session, ShippingAddresses addr, int shippingMethodId, String note, String couponCode, String paymentMethod, Integer buyNowPartId, Integer buyNowQty, java.util.List<Integer> selectedPartIds) {
        return placeGuestOrder(session, addr, shippingMethodId, note, couponCode, paymentMethod,
                buyNowPartId, buyNowQty, selectedPartIds, true, true);
    }

    public PlaceResult placeGuestOrder(jakarta.servlet.http.HttpSession session, ShippingAddresses addr,
            int shippingMethodId, String note, String couponCode, String paymentMethod,
            Integer buyNowPartId, Integer buyNowQty, java.util.List<Integer> selectedPartIds,
            boolean applyPromotions, boolean applyCombos) {
        boolean storePickup = isActiveStorePickupMethod(shippingMethodId);
        if (addr == null || addr.getRecipientName() == null || addr.getRecipientName().trim().isEmpty()
                || addr.getPhone() == null || addr.getPhone().trim().isEmpty()
                || (!storePickup && (addr.getDetailedAddress() == null || addr.getDetailedAddress().trim().isEmpty()))) {
            PlaceResult err = new PlaceResult();
            err.error = storePickup ? "Vui lòng nhập Họ tên và Điện thoại người đến nhận hàng!"
                    : "Vui lòng nhập đầy đủ Họ tên, Điện thoại và Địa chỉ nhận hàng!";
            return err;
        }
        if (storePickup) addr.setDetailedAddress("Nhận tại cửa hàng GearZone");
        String gEmail = (session != null) ? (String) session.getAttribute("guestCheckoutEmail") : null;
        String mergedNote = (note == null ? "" : note.trim());
        if (gEmail != null && !gEmail.isEmpty()) {
            mergedNote = (mergedNote.isEmpty() ? "" : mergedNote + " | ") + "Email khách: " + gEmail;
        }
        if (mergedNote.length() > 500) {
            mergedNote = mergedNote.substring(0, 500);
        }
        CartService cs = new CartService();
        List<CartService.CartLine> rawGuestLines = cs.getGuestCart(session);
        List<CartService.CartLine> chosenGuestLines = (buyNowPartId != null && buyNowPartId > 0)
                ? rawGuestLines
                : cs.filterLinesByPartIds(rawGuestLines, selectedPartIds);
        List<PromotionService.Item> guestPromoItems = cs.toPromotionItems(chosenGuestLines);
        PlaceResult res = placeOrderInternal(0, addr, shippingMethodId, mergedNote, couponCode, paymentMethod,
                buyNowPartId, buyNowQty, guestPromoItems, true, selectedPartIds, applyPromotions, applyCombos);
        if (res.error == null && res.needOtp && res.otpCode != null && gEmail != null && !gEmail.isBlank()) {
            sendCodOrderOtpEmail(gEmail.trim(), addr.getRecipientName(), res.orderCode, res.otpCode, res.holdMinutes);
        }
        if (res.error == null && session != null && (buyNowPartId == null || buyNowPartId <= 0)) {
            if (selectedPartIds == null) {
                session.removeAttribute("guestCart");
            } else {
                java.util.Set<Integer> orderedIds = new java.util.HashSet<>(selectedPartIds);
                java.util.Map<Integer, Integer> gMap = cs.getGuestCartMap(session, false);
                gMap.keySet().removeAll(orderedIds);
                if (gMap.isEmpty()) {
                    session.removeAttribute("guestCart");
                } else {
                    session.setAttribute("guestCart", gMap);
                }
            }
        }
        return res;
    }

    // ---------- Phần nghiệp vụ khôi phục JSON (không dùng JDBC) ----------
    private PlaceResult placeOrderInternal(int userId, ShippingAddresses addr, int shippingMethodId,
            String note, String couponCode, String paymentMethod, Integer buyNowPartId, Integer buyNowQty,
            List<PromotionService.Item> customGuestItems, boolean isGuest, List<Integer> selectedPartIds,
            boolean applyPromotions, boolean applyCombos) {
        PlaceResult result = new PlaceResult();
        boolean storePickup = isActiveStorePickupMethod(shippingMethodId);
        if (addr == null || addr.getRecipientName() == null || addr.getPhone() == null
                || addr.getRecipientName().isBlank() || addr.getPhone().isBlank()
                || (!storePickup && (addr.getDetailedAddress() == null || addr.getDetailedAddress().isBlank()))) {
            result.error = storePickup ? "Vui lòng nhập Họ tên và Điện thoại người đến nhận hàng!"
                    : "Vui lòng nhập đầy đủ thông tin nhận hàng!"; return result;
        }
        if (storePickup) addr.setDetailedAddress("Nhận tại cửa hàng GearZone");
        String method = PaymentService.METHOD_PAYOS.equalsIgnoreCase(paymentMethod)
                ? PaymentService.METHOD_PAYOS : PaymentService.METHOD_COD;
        if (PaymentService.METHOD_PAYOS.equals(method) && !fourSome.util.PayOSUtil.isConfigured()) {
            result.error = "Thanh toán online chưa được cấu hình!"; return result;
        }
        try (JsonUnitOfWork uow = JsonUnitOfWork.begin()) {
            int owner = isGuest ? CartService.getOrCreateGuestUserId(uow) : userId;
            result.ownerUserId = owner;
            List<PromotionService.Item> promoItems = new ArrayList<>();
            List<int[]> quantities = new ArrayList<>();
            Map<Integer, BigDecimal[]> prices = new HashMap<>();
            Map<Integer, String> names = new HashMap<>();
            if (buyNowPartId != null && buyNowPartId > 0 && buyNowQty != null && buyNowQty > 0) {
                JsonObject p = uow.find("parts", "part_id", buyNowPartId);
                if (p == null || !"ACTIVE".equals(str(p,"status"))) { result.error="Sản phẩm không còn kinh doanh!"; return result; }
                addOrderItem(p,buyNowQty,promoItems,quantities,prices,names);
            } else if (isGuest) {
                List<PromotionService.Item> guestInput = customGuestItems == null ? new ArrayList<>() : new ArrayList<>(customGuestItems);
                for (PromotionService.Item item : guestInput) {
                    JsonObject p=uow.find("parts","part_id",item.partId);
                    if(p==null||!"ACTIVE".equals(str(p,"status"))) { result.error="Có sản phẩm không còn kinh doanh!"; return result; }
                    addOrderItem(p,item.qty,promoItems,quantities,prices,names);
                }
            } else {
                for (CartService.CartLine line : new CartService().loadCartLineItems(uow, owner)) {
                    if (selectedPartIds != null && !selectedPartIds.contains(line.getPartId())) continue;
                    JsonObject p=uow.find("parts","part_id",line.getPartId());
                    if(p==null||!"ACTIVE".equals(str(p,"status"))) { result.error="Có sản phẩm không còn kinh doanh!"; return result; }
                    addOrderItem(p,line.getQuantity(),promoItems,quantities,prices,names);
                }
            }
            if (quantities.isEmpty()) { result.error="Giỏ hàng đang trống!"; return result; }
            BigDecimal subtotal=BigDecimal.ZERO;
            for(int[] line:quantities) subtotal=subtotal.add(prices.get(line[0])[0].multiply(BigDecimal.valueOf(line[1])));
            List<int[]> shipLines=new ArrayList<>(quantities);
            BigDecimal fee=BigDecimal.ZERO;
            if(shippingMethodId>0) {
                boolean active=false;
                for(JsonElement e:uow.table("shipping_methods")){JsonObject sm=e.getAsJsonObject();if(intOr0(sm,"shipping_method_id")==shippingMethodId&&"ACTIVE".equals(str(sm,"status"))){active=true;break;}}
                if(active) fee = isStorePickupMethod(shippingMethodId)
                        ? BigDecimal.ZERO
                        : new ShippingService().feesForAllMethods(shipLines).getOrDefault(shippingMethodId,BigDecimal.ZERO);
                else shippingMethodId=0;
            }
            PromotionService.Result discount=promotions.calculate(uow,promoItems,fee,isGuest?0:owner,couponCode,applyPromotions,applyCombos);
            if(discount.error!=null){result.error=discount.error;return result;}
            if(discount.couponId!=null&&!promotions.reserveCouponUse(uow,discount.couponId)){result.error="Mã giảm giá đã hết lượt sử dụng!";return result;}
            BigDecimal goodsDiscount=PromotionService.calculateStackedGoodsDiscount(
                    subtotal, discount.promoDiscount, discount.comboDiscount, BigDecimal.ZERO, discount.couponDiscount).total;
            BigDecimal shipping=fee.subtract(discount.getShippingDiscount()).max(BigDecimal.ZERO);
            BigDecimal finalAmount=subtotal.subtract(goodsDiscount).add(shipping);
            long maxCod=SettingsService.maxCodAmount();
            if(PaymentService.METHOD_COD.equals(method)&&finalAmount.longValue()>=maxCod){result.error="Đơn hàng vượt giới hạn COD, vui lòng chọn thanh toán online!";return result;}
            int hold=PaymentService.METHOD_COD.equals(method)?SettingsService.codOtpMinutes():SettingsService.onlinePayMinutes();
            LocalDateTime expires=LocalDateTime.now().plusMinutes(hold);
            String status=PaymentService.METHOD_COD.equals(method)?"PENDING_OTP":"PENDING_PAYMENT";
            String code="GZ"+new java.text.SimpleDateFormat("yyMMddHHmmss").format(new java.util.Date())+(100+new Random().nextInt(900));
            String address = storePickup ? "Nhận tại cửa hàng GearZone"
                    : fourSome.util.FormatUtil.joinAddress(addr.getDetailedAddress(),addr.getWard(),addr.getProvince());
            if(address.length()>255)address=address.substring(0,255);
            JsonObject order=new JsonObject();
            order.addProperty("order_code",code);order.addProperty("user_id",owner);
            order.addProperty("fulfillment_type", storePickup ? "STORE_PICKUP" : "DELIVERY");
            order.addProperty("recipient_name",addr.getRecipientName());order.addProperty("recipient_phone",addr.getPhone());
            order.addProperty("shipping_address",address);putInt(order,"shipping_method_id",shippingMethodId>0?shippingMethodId:null);
            putMoney(order,"shipping_fee",shipping);putMoney(order,"total_amount",subtotal);putMoney(order,"discount_amount",goodsDiscount);
            putMoney(order,"final_amount",finalAmount);order.addProperty("order_status",status);order.addProperty("expired_at",expires.toString());
            putStr(order,"note",note==null?null:note.substring(0,Math.min(500,note.length())));
            putInt(order,"coupon_id",discount.couponId);putInt(order,"promotion_id",discount.promotionId);putInt(order,"combo_id",discount.comboId);
            order.addProperty("created_at",now());
            addOrderEvent(order, "Khách hàng đặt đơn - chờ xác thực OTP", isGuest ? "Khách vãng lai" : userActor(owner),
                    "Đơn được giữ hàng trong " + hold + " phút; trạng thái: " + status);
            int orderId=uow.insert("orders","order_id",order);
            if (discount.voucherId != null) new VoucherService().markUsed(uow, owner, discount.couponCode, orderId);
            for(int[] line:quantities){
                int part=line[0],qty=line[1];
                if(!inventory.reserve(uow,part,qty,orderId)){result.error="Sản phẩm "+names.get(part)+" không đủ tồn kho (cần "+qty+", còn khả dụng "+inventory.getAvailable(uow,part)+").";return result;}
                JsonObject oi=new JsonObject();oi.addProperty("order_id",orderId);oi.addProperty("part_id",part);oi.addProperty("quantity",qty);
                putMoney(oi,"unit_price",prices.get(part)[0]);putMoney(oi,"cost_price",prices.get(part)[1]);oi.addProperty("status","ACTIVE");
                uow.insert("order_items","order_item_id",oi);
            }
            // Giữ serial cùng thời điểm giữ tồn kho để hóa đơn của đơn mới có thể hiển thị serial ngay.
            reserveSerialsForOrder(uow, orderId);
            JsonObject payment=new JsonObject();payment.addProperty("order_id",orderId);payment.addProperty("payment_method",method);
            putMoney(payment,"amount",finalAmount);payment.addProperty("payment_status","PENDING");payment.addProperty("created_at",now());
            uow.insert("payments","payment_id",payment);
            if(!isGuest && (buyNowPartId==null||buyNowPartId<=0)){
                uow.removeIf("cart_items",c->intOr0(c,"user_id")==owner&&(selectedPartIds==null||selectedPartIds.contains(intOr0(c,"part_id"))));
            }
            String otp=null;
            if(PaymentService.METHOD_COD.equals(method)){
                otp=generateSixDigitOtp();JsonObject v=new JsonObject();v.addProperty("user_id",owner);v.addProperty("order_id",orderId);
                v.addProperty("type","ORDER_OTP");v.addProperty("code",otp);v.addProperty("expires_at",expires.toString());
                v.addProperty("is_verified",false);v.addProperty("status","ACTIVE");uow.insert("user_verifications","verification_id",v);
            }
            uow.commit("Place order "+code);
            result.orderId=orderId;result.orderCode=code;result.holdMinutes=hold;
            if(otp!=null){result.needOtp=true;result.otpCode=otp;result.demoOtp=SettingsService.otpDemoMode()?otp:null;if(!isGuest)sendUserCodOtpEmail(owner,addr.getRecipientName(),code,otp,hold);}
            if(!isGuest)notifications.notifyOrder(owner,orderId,"Đơn hàng "+code+" đã được giữ chỗ trong "+hold+" phút.");
            return result;
        } catch(Exception e){e.printStackTrace();result.error="Không đặt được hàng: "+e.getMessage();return result;}
    }

    /**
     * Ghi nhận bán hàng trực tiếp tại quầy. Đơn, chi tiết, serial SOLD, xuất kho,
     * thanh toán PAID và audit log được ghi trong cùng JsonUnitOfWork.
     */
    public PlaceResult createStoreOrder(Integer userId, String guestName, String guestPhone, String guestEmail,
            String fulfillmentType, String deliveryAddress, int shippingMethodId, String paymentMethod,
            String couponCode, List<Integer> partIds, List<Integer> quantities, List<String> serialGroups,
            int staffId, String staffName, String companyName, String customerTaxCode, String note,
            boolean applyPromotions, boolean applyCombos) {
        PlaceResult result = new PlaceResult();
        if (partIds == null || quantities == null || serialGroups == null
                || partIds.isEmpty() || partIds.size() != quantities.size() || partIds.size() != serialGroups.size()) {
            result.error = "Vui lòng thêm sản phẩm và chọn đủ Serial cho từng dòng.";
            return result;
        }
        boolean inStore = "IN_STORE".equalsIgnoreCase(fulfillmentType);
        if (!inStore && !"DELIVERY".equalsIgnoreCase(fulfillmentType)) {
            result.error = "Hình thức nhận hàng không hợp lệ."; return result;
        }
        String method = paymentMethod == null ? "" : paymentMethod.trim().toUpperCase(Locale.ROOT);
        if (!"CASH".equals(method) && !"BANK_TRANSFER".equals(method) && !"PAYOS".equals(method)) {
            result.error = "Phương thức thanh toán không hợp lệ."; return result;
        }
        if (("BANK_TRANSFER".equals(method) || "PAYOS".equals(method)) && !fourSome.util.PayOSUtil.isConfigured()) {
            result.error = "Cổng PayOS chưa được cấu hình; đơn chưa được tạo để tránh giữ tồn kho khi không thể hiển thị QR.";
            return result;
        }
        boolean pendingPayOS = "BANK_TRANSFER".equals(method) || "PAYOS".equals(method);
        try (JsonUnitOfWork uow = JsonUnitOfWork.begin()) {
            JsonObject customer = null;
            if (userId != null && userId > 0) {
                customer = uow.find("users", "user_id", userId);
                if (customer == null || !"ACTIVE".equalsIgnoreCase(str(customer, "status"))) {
                    result.error = "Tài khoản khách hàng không tồn tại hoặc đã bị khóa."; return result;
                }
                Set<Integer> customerRoleIds = new HashSet<>();
                for (JsonElement roleElement : uow.table("roles")) if (roleElement.isJsonObject()) {
                    JsonObject role = roleElement.getAsJsonObject();
                    if ("CUSTOMER".equalsIgnoreCase(str(role, "role_code"))) customerRoleIds.add(intOr0(role, "role_id"));
                }
                if (customerRoleIds.isEmpty()) customerRoleIds.add(4);
                boolean customerRole = false;
                for (JsonElement assignmentElement : uow.table("user_roles")) if (assignmentElement.isJsonObject()) {
                    JsonObject assignment = assignmentElement.getAsJsonObject();
                    if (intOr0(assignment, "user_id") == userId && customerRoleIds.contains(intOr0(assignment, "role_id"))
                            && !"INACTIVE".equalsIgnoreCase(str(assignment, "status"))) { customerRole = true; break; }
                }
                if (!customerRole) { result.error = "Tài khoản được chọn không thuộc nhóm khách hàng GearZone."; return result; }
            }
            String buyerName = customer == null ? (guestName == null ? "" : guestName.trim()) : str(customer, "full_name");
            String buyerPhone = customer == null ? (guestPhone == null ? "" : guestPhone.trim()) : str(customer, "phone_number");
            String buyerEmail = customer == null ? (guestEmail == null ? "" : guestEmail.trim()) : str(customer, "email");
            if (buyerName.isBlank() || buyerPhone.isBlank() || buyerEmail.isBlank()) {
                result.error = "Bắt buộc nhập đầy đủ Tên, SĐT và Email người mua."; return result;
            }
            if (!buyerEmail.matches("(?i)^[A-Z0-9._%+-]+@[A-Z0-9.-]+\\.[A-Z]{2,}$")) {
                result.error = "Email người mua không đúng định dạng."; return result;
            }
            if (buyerPhone.length() > 30 || buyerName.length() > 150 || buyerEmail.length() > 180) {
                result.error = "Thông tin người mua vượt quá độ dài cho phép."; return result;
            }

            List<int[]> lines = new ArrayList<>();
            List<PromotionService.Item> promoItems = new ArrayList<>();
            Map<Integer, JsonObject> partRows = new HashMap<>();
            Set<Integer> uniqueParts = new HashSet<>();
            Set<String> allSerials = new HashSet<>();
            BigDecimal subtotal = BigDecimal.ZERO;
            for (int i = 0; i < partIds.size(); i++) {
                Integer partValue = partIds.get(i), qtyValue = quantities.get(i);
                if (partValue == null || qtyValue == null || partValue <= 0 || qtyValue <= 0 || qtyValue > 100) {
                    result.error = "Sản phẩm hoặc số lượng không hợp lệ."; return result;
                }
                if (!uniqueParts.add(partValue)) { result.error = "Mỗi linh kiện chỉ được xuất hiện một dòng; hãy gộp số lượng."; return result; }
                JsonObject part = uow.find("parts", "part_id", partValue);
                if (part == null || !"ACTIVE".equalsIgnoreCase(str(part, "status"))) {
                    result.error = "Có sản phẩm không còn kinh doanh."; return result;
                }
                int available = inventory.getAvailable(uow, partValue);
                if (available < qtyValue) {
                    result.error = "Sản phẩm " + str(part, "part_name") + " chỉ còn " + available + " sản phẩm khả dụng."; return result;
                }
                BigDecimal price = dec(part, "sale_price");
                if (price == null || price.signum() <= 0) price = dec(part, "base_price");
                if (price == null || price.signum() <= 0) { result.error = "Giá sản phẩm không hợp lệ: " + str(part, "part_name"); return result; }
                List<String> chosen = PartSerialsDAO.parseInput(serialGroups.get(i));
                if (chosen.size() != qtyValue) {
                    result.error = "Sản phẩm " + str(part, "part_name") + " cần chọn đúng " + qtyValue + " Serial."; return result;
                }
                for (String serial : chosen) {
                    String key = serial.toUpperCase(Locale.ROOT);
                    if (serial.length() > 100 || !allSerials.add(key)) {
                        result.error = "Serial trống, quá dài hoặc bị chọn trùng: " + serial; return result;
                    }
                    JsonObject stockSerial = null;
                    for (JsonElement se : uow.table("part_serials")) {
                        JsonObject candidate = se.getAsJsonObject();
                        if (serial.equalsIgnoreCase(str(candidate, "serial_number"))) { stockSerial = candidate; break; }
                    }
                    if (stockSerial == null || intOr0(stockSerial, "part_id") != partValue
                            || !"IN_STOCK".equalsIgnoreCase(str(stockSerial, "status"))) {
                        result.error = "Serial " + serial + " không còn IN_STOCK hoặc không thuộc sản phẩm đã chọn."; return result;
                    }
                }
                subtotal = subtotal.add(price.multiply(BigDecimal.valueOf(qtyValue)));
                lines.add(new int[]{partValue, qtyValue});
                partRows.put(partValue, part);
                PromotionService.Item item = new PromotionService.Item();
                item.partId = partValue; item.qty = qtyValue; item.unitPrice = price;
                item.categoryId = intOrNull(part, "category_id"); item.brandId = intOrNull(part, "brand_id");
                item.seriesId = intOrNull(part, "series_id"); promoItems.add(item);
            }

            BigDecimal shippingFee = BigDecimal.ZERO;
            Integer selectedShippingMethod = null;
            Integer estimatedDays = null;
            if (!inStore) {
                if (deliveryAddress == null || deliveryAddress.trim().length() < 8 || deliveryAddress.trim().length() > 255) {
                    result.error = "Vui lòng nhập địa chỉ giao hàng đầy đủ (8–255 ký tự)."; return result;
                }
                JsonObject shipping = uow.find("shipping_methods", "shipping_method_id", shippingMethodId);
                if (shipping == null || !"ACTIVE".equalsIgnoreCase(str(shipping, "status")) || isStorePickupMethod(shippingMethodId)) {
                    result.error = "Vui lòng chọn đơn vị vận chuyển đang hoạt động."; return result;
                }
                ShippingService.Quote quote = new ShippingService().quote(lines, shippingMethodId);
                shippingFee = quote.fee == null ? BigDecimal.ZERO : quote.fee;
                selectedShippingMethod = shippingMethodId;
                estimatedDays = intOrNull(shipping, "estimated_days");
                if (estimatedDays == null || estimatedDays < 0) estimatedDays = 3;
            }

            PromotionService.Result coupon = promotions.calculate(uow, promoItems, shippingFee,
                    userId == null ? 0 : userId, couponCode == null ? "" : couponCode.trim(), applyPromotions, applyCombos);
            if (coupon.error != null) { result.error = coupon.error; return result; }
            BigDecimal memberDiscount = customer == null ? BigDecimal.ZERO
                    : subtotal.multiply(new BigDecimal("0.03")).setScale(0, java.math.RoundingMode.HALF_UP);
            PromotionService.StackedDiscount stackedDiscount = PromotionService.calculateStackedGoodsDiscount(
                    subtotal, coupon.promoDiscount, coupon.comboDiscount, memberDiscount, coupon.couponDiscount);
            BigDecimal automaticDiscount = stackedDiscount.promotion.add(stackedDiscount.combo);
            memberDiscount = stackedDiscount.member;
            BigDecimal couponGoodsDiscount = stackedDiscount.coupon;
            BigDecimal goodsDiscount = stackedDiscount.total;
            BigDecimal shippingDiscount = coupon.getShippingDiscount().max(BigDecimal.ZERO).min(shippingFee);
            BigDecimal finalAmount = subtotal.subtract(goodsDiscount).add(shippingFee.subtract(shippingDiscount)).max(BigDecimal.ZERO);
            if (coupon.couponId != null && !promotions.reserveCouponUse(uow, coupon.couponId)) {
                result.error = "Mã giảm giá vừa hết lượt sử dụng."; return result;
            }

            String code = "GZ" + new java.text.SimpleDateFormat("yyMMddHHmmss").format(new java.util.Date())
                    + (100 + new java.security.SecureRandom().nextInt(900));
            String created = now();
            String address = inStore ? "Nhận tại cửa hàng GearZone" : deliveryAddress.trim();
            LocalDateTime expected = !inStore ? LocalDateTime.now().plusDays(estimatedDays) : null;
            JsonObject order = new JsonObject();
            order.addProperty("order_code", code);
            putInt(order, "user_id", customer == null ? null : userId);
            order.addProperty("recipient_name", buyerName);
            order.addProperty("recipient_phone", buyerPhone);
            order.addProperty("customer_email", buyerEmail);
            order.addProperty("shipping_address", address);
            order.addProperty("fulfillment_type", inStore ? "STORE_PICKUP" : "DELIVERY");
            order.addProperty("sales_channel", "STORE");
            putInt(order, "shipping_method_id", selectedShippingMethod);
            putInt(order, "coupon_id", coupon.couponId);
            putInt(order, "promotion_id", coupon.promotionId);
            putInt(order, "combo_id", coupon.comboId);
            putMoney(order, "shipping_fee", shippingFee);
            putMoney(order, "total_amount", subtotal);
            putMoney(order, "member_discount_amount", memberDiscount);
            putMoney(order, "coupon_discount_amount", couponGoodsDiscount);
            putMoney(order, "discount_amount", goodsDiscount);
            putMoney(order, "shipping_discount_amount", shippingDiscount);
            putMoney(order, "final_amount", finalAmount);
            order.addProperty("order_status", pendingPayOS ? "PENDING_PAYMENT" : (inStore ? "COMPLETED" : "SHIPPING"));
            if (pendingPayOS) order.addProperty("expired_at", LocalDateTime.now().plusMinutes(15).toString());
            order.addProperty("created_at", created);
            order.addProperty("created_by", staffId);
            putStr(order, "created_by_name", staffName == null ? "Nhân viên cửa hàng" : staffName.trim());
            putStr(order, "customer_company_name", companyName == null ? null : companyName.trim());
            putStr(order, "customer_tax_code", customerTaxCode == null ? null : customerTaxCode.trim());
            putStr(order, "coupon_code", coupon.couponCode);
            putStr(order, "note", note == null ? null : note.trim().substring(0, Math.min(500, note.trim().length())));
            if (expected != null) order.addProperty("expected_delivery_at", expected.toString());
            addOrderEvent(order, pendingPayOS ? "Tạo đơn bán tại cửa hàng - chờ thanh toán PayOS"
                            : (inStore ? "Bán hàng tại quầy - đã bàn giao trực tiếp" : "Tạo đơn bán tại cửa hàng - chờ giao hàng"),
                    staffName == null ? "Nhân viên #" + staffId : staffName,
                    "Kênh bán tại cửa hàng; thanh toán " + ("CASH".equals(method) ? "tiền mặt" : "chuyển khoản")
                            + "; trạng thái thanh toán: " + (pendingPayOS ? "chờ PayOS xác nhận" : "đã thanh toán") + ".");
            int orderId = nextStoreOrderId(uow);
            order.addProperty("order_id", orderId);
            uow.insert("orders", "order_id", order);

            if (coupon.couponId != null && coupon.voucherId != null)
                new VoucherService().markUsed(uow, userId == null ? 0 : userId, coupon.couponCode, orderId);

            for (int i = 0; i < lines.size(); i++) {
                int partId = lines.get(i)[0], qty = lines.get(i)[1];
                JsonObject part = partRows.get(partId);
                List<String> chosen = PartSerialsDAO.parseInput(serialGroups.get(i));
                for (String serial : chosen) {
                    JsonObject stockSerial = null;
                    for (JsonElement se : uow.table("part_serials")) {
                        JsonObject candidate = se.getAsJsonObject();
                        if (serial.equalsIgnoreCase(str(candidate, "serial_number"))) { stockSerial = candidate; break; }
                    }
                    if (stockSerial == null || !"IN_STOCK".equalsIgnoreCase(str(stockSerial, "status"))
                            || intOr0(stockSerial, "part_id") != partId) {
                        result.error = "Serial " + serial + " vừa được bán ở giao dịch khác; vui lòng tải lại."; return result;
                    }
                    stockSerial.addProperty("status", pendingPayOS ? "RESERVED" : "SOLD");
                    stockSerial.addProperty("order_id", orderId);
                    if (pendingPayOS) stockSerial.addProperty("reserved_at", created);
                    else stockSerial.addProperty("sold_at", created);
                }
                BigDecimal unit = dec(part, "sale_price");
                if (unit == null || unit.signum() <= 0) unit = dec(part, "base_price");
                if (pendingPayOS) {
                    if (!inventory.reserve(uow, partId, qty, orderId))
                        throw new IllegalStateException("Tồn kho vừa thay đổi, không thể giữ đủ số lượng cho đơn thanh toán.");
                } else {
                    inventory.sellDirect(uow, partId, qty, orderId);
                }
                JsonObject item = new JsonObject();
                item.addProperty("order_id", orderId); item.addProperty("part_id", partId);
                item.addProperty("quantity", qty); putMoney(item, "unit_price", unit);
                putMoney(item, "cost_price", dec(part, "avg_cost_price"));
                item.addProperty("serial_number", String.join(", ", chosen));
                item.addProperty("status", "ACTIVE");
                uow.insert("order_items", "order_item_id", item);
                if (!pendingPayOS) part.addProperty("sold_count", intOr0(part, "sold_count") + qty);
            }

            JsonObject payment = new JsonObject();
            payment.addProperty("order_id", orderId);
            payment.addProperty("payment_method", pendingPayOS ? PaymentService.METHOD_PAYOS : method);
            putMoney(payment, "amount", finalAmount);
            payment.addProperty("payment_status", pendingPayOS ? "PENDING" : "PAID");
            payment.addProperty("created_at", created);
            if (!pendingPayOS) payment.addProperty("paid_at", created);
            payment.addProperty("payment_note", pendingPayOS ? "Chờ khách quét QR PayOS tại quầy"
                    : "Thanh toán tiền mặt tại quầy bởi nhân viên #" + staffId);
            uow.insert("payments", "payment_id", payment);

            JsonObject auditLog = new JsonObject();
            auditLog.addProperty("staff_id", staffId);
            auditLog.addProperty("action", "CREATE_STORE_ORDER");
            auditLog.addProperty("target_table", "orders");
            auditLog.addProperty("target_id", orderId);
            auditLog.addProperty("description", "Tạo đơn " + code + "; " + (customer == null ? "khách lẻ" : "user #" + userId)
                    + "; " + (inStore ? "nhận tại cửa hàng" : "giao tận nơi") + "; " + lines.size()
                    + " dòng hàng; " + allSerials.size() + " serial; giảm thành viên " + memberDiscount.toPlainString() + " VND.");
            auditLog.addProperty("created_at", java.time.Instant.now().toString());
            auditLog.addProperty("status", "ACTIVE");
            uow.insert("staff_audit_logs", "log_id", auditLog);
            uow.commit("Create store sales order " + code);

            result.orderId = orderId; result.orderCode = code; result.ownerUserId = userId == null ? 0 : userId;
        } catch (Exception ex) {
            ex.printStackTrace();
            result.error = "Không ghi nhận được đơn bán: " + ex.getMessage();
            return result;
        }
        if (!pendingPayOS) {
            try { new WarrantyService().issueWarrantiesForOrder(result.orderId, null); }
            catch (Exception ex) { System.err.println("[STORE_ORDER] Không cấp được bảo hành tự động: " + ex.getMessage()); }
        }
        if (result.ownerUserId > 0)
            notifications.notifyOrder(result.ownerUserId, result.orderId, "Đơn mua tại cửa hàng " + result.orderCode + " đã được ghi nhận và xuất hiện trong lịch sử mua hàng.");
        return result;
    }

    /** Chọn ID đơn mới lớn hơn cả các bảng tham chiếu, tránh tái sử dụng ID bị sót orphan ở order_items/serial. */
    private int nextStoreOrderId(JsonUnitOfWork uow) throws Exception {
        int max = 0;
        String[] tables = {"orders", "order_items", "payments", "part_serials", "e_warranties",
                "product_returns", "return_requests", "inventory_transactions", "notifications"};
        for (String table : tables) {
            for (JsonElement element : uow.table(table)) {
                if (!element.isJsonObject()) continue;
                JsonObject row = element.getAsJsonObject();
                max = Math.max(max, intOr0(row, "order_id"));
            }
        }
        for (JsonElement element : uow.table("staff_audit_logs")) {
            if (!element.isJsonObject()) continue;
            JsonObject row = element.getAsJsonObject();
            if ("orders".equalsIgnoreCase(str(row, "target_table")))
                max = Math.max(max, intOr0(row, "target_id"));
        }
        return max + 1;
    }

    private void addOrderItem(JsonObject part,int qty,List<PromotionService.Item> promo,List<int[]> lines,
            Map<Integer,BigDecimal[]> prices,Map<Integer,String> names) {
        if(qty<=0)throw new IllegalArgumentException("Số lượng không hợp lệ");
        int id=intOr0(part,"part_id");
        BigDecimal sale=dec(part,"sale_price"),unit=sale!=null&&sale.signum()>0?sale:dec(part,"base_price");
        if(unit==null||unit.signum()<=0)throw new IllegalArgumentException("Giá sản phẩm không hợp lệ");
        lines.add(new int[]{id,qty});prices.put(id,new BigDecimal[]{unit,dec(part,"avg_cost_price")});names.put(id,str(part,"part_name"));
        PromotionService.Item item=new PromotionService.Item();item.partId=id;item.qty=qty;item.unitPrice=unit;
        item.categoryId=intOrNull(part,"category_id");item.brandId=intOrNull(part,"brand_id");
        item.seriesId=intOrNull(part,"series_id");promo.add(item);
    }

    private void sendUserCodOtpEmail(int userId,String recipientName,String orderCode,String otpCode,int minutes){
        try{for(JsonElement e:JsonTableAccess.rows("users")){JsonObject u=e.getAsJsonObject();if(intOr0(u,"user_id")==userId){String email=str(u,"email");if(email!=null)sendCodOrderOtpEmail(email,recipientName==null?str(u,"full_name"):recipientName,orderCode,otpCode,minutes);return;}}}catch(Exception e){e.printStackTrace();}
    }
    private String generateSixDigitOtp(){return String.format("%06d",new java.security.SecureRandom().nextInt(1_000_000));}
    private void sendCodOrderOtpEmail(String email,String name,String code,String otp,int minutes){
        if(email==null||email.isBlank())return;
        fourSome.util.EmailUtil.guiMaOTP(email.trim(),name==null?"Khách hàng":name,otp,minutes,
            "Mã OTP xác nhận đơn hàng COD #"+code,"Vui lòng nhập mã OTP để xác nhận đơn hàng COD #"+code+".");
    }
    private void sendOrderEmailAsync(int userId,String orderCode,String statusKey,String bodyText){
        try{for(JsonElement e:JsonTableAccess.rows("users")){JsonObject u=e.getAsJsonObject();if(intOr0(u,"user_id")==userId&&"ACTIVE".equals(str(u,"status"))){String email=str(u,"email");if(email!=null)fourSome.util.EmailUtil.sendAsync(email,"[GearZone] Đơn hàng #"+orderCode,escapeHtml(bodyText),true,null);return;}}}catch(Exception e){e.printStackTrace();}
    }
    private static String escapeHtml(String s){if(s==null)return "";return s.replace("&","&amp;").replace("<","&lt;").replace(">","&gt;").replace("\"","&quot;");}
    public String cancelByUser(int userId,int orderId,String reason){
        OrderRow o=getUserOrder(userId,orderId);if(o==null)return "Không tìm thấy đơn hàng!";
        if(paymentService.isPaidOnline(orderId))return requestPaidCancellation(userId,orderId,reason);
        return cancel(o,reason==null||reason.isBlank()?"Khách hàng hủy đơn":reason.trim(),userActor(userId));
    }

    /** Paid orders can only enter a cancellation/refund request before handoff to the carrier. */
    public String requestPaidCancellation(int userId,int orderId,String reason){
        if(reason==null||reason.trim().length()<5)return "Vui lòng nhập lý do hủy tối thiểu 5 ký tự.";
        try(JsonUnitOfWork uow=JsonUnitOfWork.begin()){
            JsonObject o=uow.find("orders","order_id",orderId);
            if(o==null||intOr0(o,"user_id")!=userId)return "Không tìm thấy đơn hàng!";
            String st=str(o,"order_status");
            if(!java.util.Arrays.asList("CONFIRMED","ASSEMBLING").contains(st))return "Đơn đã bàn giao cho vận chuyển hoặc đã giao; không thể hủy trực tiếp. Vui lòng dùng quy trình trả hàng/hoàn tiền sau khi nhận hàng.";
            if(!paymentService.isPaidOnline(orderId))return "Đơn chưa được xác nhận thanh toán; vui lòng tải lại trang trước khi gửi yêu cầu.";
            String existing=str(o,"cancel_request_status");
            if("PENDING".equals(existing)||"REFUND_PENDING".equals(existing)||"REFUNDED".equals(existing))return "Đơn đã có yêu cầu hủy/hoàn tiền, không thể gửi trùng.";
            o.addProperty("cancel_request_status","PENDING");o.addProperty("cancel_request_reason",reason.trim().substring(0,Math.min(500,reason.trim().length())));o.addProperty("cancel_requested_at",now());
            addOrderEvent(o,"Khách hàng gửi yêu cầu hủy đơn đã thanh toán","Khách hàng #"+userId,"Chờ cửa hàng duyệt; chưa hủy đơn và chưa hoàn tiền.");
            uow.commit("Request paid order cancellation "+orderId);
        }catch(Exception e){e.printStackTrace();return "Không gửi được yêu cầu hủy đơn, vui lòng thử lại!";}
        notifications.notifyOrder(userId,orderId,"Yêu cầu hủy đơn đã được gửi. Đơn chỉ được hủy sau khi cửa hàng duyệt; tiền sẽ được hoàn sau khi cửa hàng xác nhận giao dịch hoàn.");
        return null;
    }

    public String processPaidCancellation(int orderId,boolean approve,String reason,int adminId){
        try(JsonUnitOfWork uow=JsonUnitOfWork.begin()){
            JsonObject o=uow.find("orders","order_id",orderId);if(o==null)return "Không tìm thấy đơn hàng!";
            if(!"PENDING".equals(str(o,"cancel_request_status")))return "Yêu cầu không còn ở trạng thái chờ duyệt.";
            String st=str(o,"order_status");if(!java.util.Arrays.asList("CONFIRMED","ASSEMBLING").contains(st))return "Đơn đã bàn giao vận chuyển; không thể duyệt hủy trực tiếp.";
            if(!paymentService.isPaidOnline(orderId))return "Không tìm thấy giao dịch PayOS đã thanh toán.";
            if(!approve){if(reason==null||reason.trim().isEmpty())return "Vui lòng nhập lý do từ chối.";o.addProperty("cancel_request_status","REJECTED");o.addProperty("cancel_request_reject_reason",reason.trim());addOrderEvent(o,"Cửa hàng từ chối yêu cầu hủy đơn","Admin #"+adminId,reason.trim());}
            else{
                releaseItems(uow,orderId);releaseSerials(uow,orderId);promotions.releaseCouponUse(uow,orderId);
                o.addProperty("order_status","CANCELLED");o.addProperty("cancel_reason",str(o,"cancel_request_reason")==null?"Khách yêu cầu hủy":str(o,"cancel_request_reason"));o.addProperty("cancelled_at",now());o.addProperty("cancel_request_status","REFUND_PENDING");
                for(JsonElement e:uow.table("payments")){JsonObject p=e.getAsJsonObject();if(intOr0(p,"order_id")==orderId&&"PENDING".equals(str(p,"payment_status")))p.addProperty("payment_status","FAILED");}
                addOrderEvent(o,"Cửa hàng duyệt hủy đơn - chờ hoàn tiền","Admin #"+adminId,"Đã hủy đơn và giải phóng tồn kho/Serial. Tiền PayOS vẫn cần được hoàn thủ công và xác nhận giao dịch.");
            }
            uow.commit("Process paid cancellation "+orderId);
        }catch(Exception e){e.printStackTrace();return "Không xử lý được yêu cầu hủy đơn." ;}
        OrderRow order=getAnyOrder(orderId);if(order!=null&&order.userId>0)notifications.notifyOrder(order.userId,orderId,approve?"Yêu cầu hủy đã được duyệt. Cửa hàng đang chờ hoàn tiền.":"Yêu cầu hủy đơn bị từ chối: "+reason);
        return null;
    }

    public String confirmPaidCancellationRefund(int orderId,double amount,String transaction,int adminId){
        if(transaction==null||transaction.trim().isEmpty())return "Bắt buộc nhập mã giao dịch hoàn tiền ngân hàng.";
        try(JsonUnitOfWork uow=JsonUnitOfWork.begin()){
            JsonObject o=uow.find("orders","order_id",orderId);if(o==null)return "Không tìm thấy đơn hàng!";
            if(!"REFUND_PENDING".equals(str(o,"cancel_request_status")))return "Đơn chưa ở trạng thái chờ hoàn tiền.";
            BigDecimal paid=null;for(JsonElement e:uow.table("payments")){JsonObject p=e.getAsJsonObject();if(intOr0(p,"order_id")==orderId&&"PAYOS".equals(str(p,"payment_method"))&&"PAID".equals(str(p,"payment_status"))){paid=p.get("amount").getAsBigDecimal().setScale(0,java.math.RoundingMode.HALF_UP);break;}}
            if(paid==null)return "Không tìm thấy số tiền PayOS đã thu.";
            BigDecimal entered=BigDecimal.valueOf(amount).setScale(0,java.math.RoundingMode.HALF_UP);if(entered.compareTo(paid)!=0)return "Số tiền hoàn phải đúng số tiền thực tế PayOS đã thu: "+String.format("%,.0f",paid.doubleValue())+" ₫.";
            o.addProperty("cancel_refund_amount",entered.doubleValue());o.addProperty("cancel_refund_transaction",transaction.trim());o.addProperty("cancel_refunded_at",now());o.addProperty("cancel_refunded_by",adminId);o.addProperty("cancel_request_status","REFUNDED");
            addOrderEvent(o,"Cửa hàng xác nhận đã hoàn tiền","Admin #"+adminId,"Đã hoàn "+String.format("%,.0f",entered.doubleValue())+" ₫ qua chuyển khoản. Mã giao dịch: "+transaction.trim());
            uow.commit("Confirm paid order cancellation refund "+orderId);
        }catch(Exception e){e.printStackTrace();return "Không ghi nhận được giao dịch hoàn tiền." ;}
        OrderRow order=getAnyOrder(orderId);if(order!=null&&order.userId>0)notifications.notifyOrder(order.userId,orderId,"Cửa hàng đã xác nhận hoàn "+String.format("%,.0f",amount)+" ₫ cho đơn "+order.orderCode+".");
        return null;
    }
    public String confirmReceived(int userId,int orderId){
        OrderRow current=getUserOrder(userId,orderId);
        if(current==null)return "Không tìm thấy đơn hàng!";
        if(!"DELIVERED".equals(current.status))return "Chỉ xác nhận nhận hàng khi người bán đã cập nhật đơn là đã giao!";
        try(JsonUnitOfWork uow=JsonUnitOfWork.begin()){
            JsonObject order=uow.find("orders","order_id",orderId);
            if(order==null||intOr0(order,"user_id")!=userId)return "Không tìm thấy đơn hàng!";
            if(!"DELIVERED".equalsIgnoreCase(str(order,"order_status")))return "Trạng thái đơn đã thay đổi, vui lòng tải lại trang!";
            order.addProperty("order_status","COMPLETED");
            addOrderEvent(order, "Khách hàng xác nhận đã nhận hàng - hoàn thành đơn", userActor(userId), "Khách xác nhận đã nhận đủ hàng.");
            order.addProperty("received_at",now());
            order.addProperty("completed_at",now());
            new VoucherService().issueRewards(uow, userId);
            for (JsonElement itemElement : uow.table("order_items")) {
                JsonObject item = itemElement.getAsJsonObject();
                if (intOr0(item, "order_id") == orderId)
                    serialsDAO.confirmReservedSerials(uow, str(item, "serial_number"));
            }
            uow.commit("Customer confirmed receipt for order "+orderId);
        }catch(Exception e){e.printStackTrace();return "Không thể xác nhận đã nhận hàng, vui lòng thử lại!";}
        try{new WarrantyService().issueWarrantiesForOrder(orderId,null);}catch(Exception e){e.printStackTrace();}
        if(userId>0) {
            String receivedMessage = "Bạn đã xác nhận nhận hàng cho đơn " + current.orderCode
                    + ". Cảm ơn bạn đã mua sắm tại GearZone!";
            notifications.notifyOrder(userId, orderId, receivedMessage);
            // Chỉ gửi email ở mốc khách xác nhận đã nhận hàng; không gửi email cho các bước trung gian.
            sendOrderEmailAsync(userId, current.orderCode, "COMPLETED", receivedMessage);
        }
        return null;
    }
    public String verifyCodOtp(int orderId,Integer userIdOrNull,String inputOtp){
        if(inputOtp==null||!inputOtp.trim().matches("\\d{6}"))return "Vui lòng nhập đúng mã OTP 6 chữ số!";
        try(JsonUnitOfWork uow=JsonUnitOfWork.begin()){
            JsonObject order=uow.find("orders","order_id",orderId);
            if(order==null||(userIdOrNull!=null&&intOr0(order,"user_id")!=userIdOrNull))return "Không tìm thấy đơn hàng!";
            if(!"PENDING_OTP".equals(str(order,"order_status")))return "Đơn không ở trạng thái chờ OTP!";
            LocalDateTime exp=time(str(order,"expired_at"));if(exp!=null&&exp.isBefore(LocalDateTime.now()))return "Mã OTP đã hết hạn giữ hàng!";
            JsonObject ver=null;for(JsonElement e:uow.table("user_verifications")){JsonObject v=e.getAsJsonObject();if(intOr0(v,"order_id")==orderId&&"ORDER_OTP".equals(str(v,"type"))&&"ACTIVE".equals(str(v,"status")))ver=v;}
            if(ver==null||!inputOtp.trim().equals(str(ver,"code")))return "Mã OTP không chính xác!";
            ver.addProperty("is_verified",true);ver.addProperty("status","USED");order.addProperty("order_status","CONFIRMED");order.add("expired_at",JsonNull.INSTANCE);
            addOrderEvent(order, "Xác thực OTP thành công - đặt hàng thành công", userActor(intOr0(order,"user_id")), "Đã xác thực OTP, chuyển sang chờ cửa hàng duyệt.");
            assignSerials(uow,orderId);uow.commit("Verify COD OTP order "+orderId);return null;
        }catch(Exception e){e.printStackTrace();return "Không xác thực được OTP!";}
    }
    public int releaseExpiredOrders(){
        int count=0;
        try(JsonUnitOfWork uow=JsonUnitOfWork.begin()){
            count=releaseExpiredOrders(uow);
            int completed=autoCompleteDeliveredOrders(uow);
            if(count>0 || completed>0)uow.commit("Release expired orders and auto-complete delivered orders");
            count+=completed;
        }catch(Exception e){e.printStackTrace();expiredDeferred.remove();completedDeferred.remove();return 0;}
        flushExpiredSideEffects();
        List<Integer> completedOrders=completedDeferred.get();
        completedDeferred.remove();
        for(Integer completedId:completedOrders){
            try{new WarrantyService().issueWarrantiesForOrder(completedId,null);}
            catch(Exception ex){System.err.println("[WARRANTY] Auto-complete order #"+completedId+": "+ex.getMessage());}
        }
        return count;
    }
    private final ThreadLocal<List<Integer>> completedDeferred=ThreadLocal.withInitial(ArrayList::new);

    private int autoCompleteDeliveredOrders(JsonUnitOfWork uow) throws Exception {
        int completed=0;
        LocalDateTime cutoff=LocalDateTime.now().minusDays(5);
        for(JsonElement element:uow.table("orders")){
            if(!element.isJsonObject())continue;
            JsonObject order=element.getAsJsonObject();
            if(!"DELIVERED".equalsIgnoreCase(str(order,"order_status")))continue;
            LocalDateTime deliveredAt=time(str(order,"delivered_at"));
            if(deliveredAt==null || deliveredAt.isAfter(cutoff))continue;
            order.addProperty("order_status","COMPLETED");
            order.addProperty("received_at",now());
            order.addProperty("completed_at",now());
            addOrderEvent(order,"Hệ thống tự động hoàn thành đơn sau 5 ngày kể từ khi giao thành công",
                    "Hệ thống tự động","Không ghi nhận khiếu nại trong thời hạn xác nhận nhận hàng.");
            for(JsonElement itemElement:uow.table("order_items")){
                JsonObject item=itemElement.getAsJsonObject();
                if(intOr0(item,"order_id")==intOr0(order,"order_id"))
                    serialsDAO.confirmReservedSerials(uow,str(item,"serial_number"));
            }
            completedDeferred.get().add(intOr0(order,"order_id"));
            new VoucherService().issueRewards(uow, intOr0(order,"user_id"));
            completed++;
        }
        return completed;
    }
    private final ThreadLocal<List<int[]>> expiredDeferred=ThreadLocal.withInitial(ArrayList::new);
    private void flushExpiredSideEffects(){List<int[]> done=expiredDeferred.get();expiredDeferred.remove();for(int[] r:done){paymentService.cancelOnlineLink(r[0],"Hết hạn giữ chỗ");if(r[1]>0)notifications.notifyOrder(r[1],r[0],"Đơn hàng #"+r[0]+" đã tự hủy do quá hạn.");}}
    private int releaseExpiredOrders(JsonUnitOfWork uow)throws Exception{
        int count=0;LocalDateTime now=LocalDateTime.now();
        for(JsonElement e:uow.table("orders")){JsonObject o=e.getAsJsonObject();String st=str(o,"order_status");LocalDateTime ex=time(str(o,"expired_at"));
            if(("PENDING_OTP".equals(st)||"PENDING_PAYMENT".equals(st)||"UNPAID".equals(st))&&ex!=null&&!ex.isAfter(now)){
                int id=intOr0(o,"order_id"),uid=intOr0(o,"user_id");
                boolean storePayOs=false;
                for(JsonElement pe:uow.table("payments")) {
                    JsonObject payment=pe.getAsJsonObject();
                    if(intOr0(payment,"order_id")==id && "PAYOS".equalsIgnoreCase(str(payment,"payment_method"))
                            && !"PAID".equalsIgnoreCase(str(payment,"payment_status"))) storePayOs=true;
                }
                String cancelReason=storePayOs && "STORE".equalsIgnoreCase(str(o,"sales_channel"))
                        ? "Tự động hủy do quá thời hạn thanh toán PayOS 15 phút"
                        : "Tự động hủy do quá hạn xác nhận/thanh toán";
                o.addProperty("order_status","CANCELLED");o.addProperty("cancel_reason",cancelReason);o.addProperty("cancelled_at",now.toString());
                addOrderEvent(o,cancelReason,"Hệ thống tự động","Đã giải phóng Serial, số lượng tồn kho đang giữ và ưu đãi giữ chỗ.");
                releaseItems(uow,id);releaseSerials(uow,id);promotions.releaseCouponUse(uow,id);
                for(JsonElement pe:uow.table("payments")){JsonObject p=pe.getAsJsonObject();if(intOr0(p,"order_id")==id&&( "PENDING".equalsIgnoreCase(str(p,"payment_status")) || "UNPAID".equalsIgnoreCase(str(p,"payment_status"))))p.addProperty("payment_status","FAILED");}
                expiredDeferred.get().add(new int[]{id,uid});count++;
            }
        }return count;
    }
    private String cancel(OrderRow order,String reason,String actor){
        if(!java.util.Arrays.asList("PENDING","PENDING_OTP","PENDING_PAYMENT","CONFIRMED","ASSEMBLING").contains(order.status))return "Đơn đã bàn giao cho vận chuyển hoặc đã giao; không thể hủy trực tiếp. Vui lòng chuyển sang quy trình trả hàng/hoàn tiền!";
        try(JsonUnitOfWork uow=JsonUnitOfWork.begin()){
            JsonObject o=uow.find("orders","order_id",order.orderId);if(o==null)return "Không tìm thấy đơn hàng!";
            releaseItems(uow,order.orderId);releaseSerials(uow,order.orderId);promotions.releaseCouponUse(uow,order.orderId);
            o.addProperty("order_status","CANCELLED");o.addProperty("cancel_reason",reason.length()>500?reason.substring(0,500):reason);o.addProperty("cancelled_at",now());
            addOrderEvent(o, "Đơn hàng đã hủy", actor, reason.length()>500?reason.substring(0,500):reason);
            for(JsonElement e:uow.table("payments")){JsonObject p=e.getAsJsonObject();if(intOr0(p,"order_id")==order.orderId&&"PENDING".equals(str(p,"payment_status")))p.addProperty("payment_status","FAILED");}
            uow.commit("Cancel order "+order.orderId);
        }catch(Exception e){e.printStackTrace();return "Không hủy được đơn, vui lòng thử lại!";}
        paymentService.cancelOnlineLink(order.orderId,reason);if(order.userId>0)notifications.notifyOrder(order.userId,order.orderId,"Đơn hàng "+order.orderCode+" đã được hủy.");return null;
    }
    /**
     * Backfill serials for orders created before serial reservation was added.
     * Viewing an invoice/detail can reserve an available real serial for this order.
     */
    private boolean needsSerialBackfill(int orderId) {
        try {
            for (JsonElement e : JsonTableAccess.rows("order_items")) {
                JsonObject item = e.getAsJsonObject();
                if (intOr0(item, "order_id") == orderId) {
                    String serial = str(item, "serial_number");
                    if (serial == null || serial.isBlank()) return true;
                }
            }
        } catch (Exception ignored) { }
        return false;
    }

    private void ensureSerialsForOrder(int orderId) {
        boolean shouldIssueWarranty = false;
        try (JsonUnitOfWork uow = JsonUnitOfWork.begin()) {
            JsonObject order = uow.find("orders", "order_id", orderId);
            if (order == null || "CANCELLED".equalsIgnoreCase(str(order, "order_status"))) return;
            String status = str(order, "order_status");
            shouldIssueWarranty = "DELIVERED".equalsIgnoreCase(status) || "COMPLETED".equalsIgnoreCase(status);
            boolean changed = shouldIssueWarranty ? assignSerials(uow, orderId) : reserveSerialsForOrder(uow, orderId);
            if (changed) uow.commit("Ensure serial assignment for order " + orderId);
        } catch (Exception e) {
            System.err.println("[OrderService.ensureSerialsForOrder] " + e.getMessage());
            return;
        }
        // Chỉ đọc/ghi e_warranties sau khi JsonUnitOfWork đã đóng để tránh đọc cache/ghi đè chéo.
        if (shouldIssueWarranty) {
            try { new WarrantyService().issueWarrantiesForOrder(orderId, null); }
            catch (Exception warrantyError) {
                System.err.println("[WARRANTY] Backfill khi đọc đơn #" + orderId + ": " + warrantyError.getMessage());
            }
        }
    }

    private boolean reserveSerialsForOrder(JsonUnitOfWork uow, int orderId) throws Exception {
        boolean changed = false;
        for (JsonElement e : uow.table("order_items")) {
            JsonObject item = e.getAsJsonObject();
            if (intOr0(item, "order_id") != orderId) continue;
            String existing = str(item, "serial_number");
            if (existing != null && !existing.isBlank()) continue;
            List<String> serials = serialsDAO.pickForReservation(uow, intOr0(item, "part_id"), intOr0(item, "quantity"));
            if (!serials.isEmpty()) {
                item.addProperty("serial_number", String.join(", ", serials));
                changed = true;
            }
        }
        return changed;
    }

    public boolean assignSerials(JsonUnitOfWork uow,int orderId)throws Exception{
        boolean anyChanged = false;
        for(JsonElement e:uow.table("order_items")) {
            JsonObject item=e.getAsJsonObject();
            if(intOr0(item,"order_id")!=orderId) continue;
            int partId = intOr0(item,"part_id");
            int quantity = Math.max(0, intOr0(item,"quantity"));
            List<String> original = PartSerialsDAO.splitSerials(str(item,"serial_number"));
            List<String> serials = new ArrayList<>();
            // Bỏ serial cũ không tồn tại trong part_serials hoặc thuộc linh kiện khác.
            for (String candidate : original) {
                for (JsonElement se : uow.table("part_serials")) {
                    JsonObject stockSerial = se.getAsJsonObject();
                    String actual = str(stockSerial,"serial_number");
                    String status = str(stockSerial,"status");
                    if (actual != null && actual.equalsIgnoreCase(candidate)
                            && intOr0(stockSerial,"part_id") == partId
                            && ("RESERVED".equalsIgnoreCase(status) || "SOLD".equalsIgnoreCase(status))) {
                        if (serials.stream().noneMatch(x -> x.equalsIgnoreCase(actual))) serials.add(actual);
                        break;
                    }
                }
            }
            boolean itemChanged = serials.size() != original.size();
            if (!serials.isEmpty() && serialsDAO.confirmReservedSerials(uow, String.join(", ", serials))) itemChanged = true;
            int missing = Math.max(0, quantity - serials.size());
            if (missing > 0) {
                List<String> extra = serialsDAO.pickForSale(uow, partId, missing);
                if (!extra.isEmpty()) { serials.addAll(extra); itemChanged = true; }
            }
            String normalized = serials.isEmpty() ? null : String.join(", ", serials);
            String before = str(item,"serial_number");
            if (itemChanged || !java.util.Objects.equals(before, normalized)) {
                if (normalized == null) item.add("serial_number", com.google.gson.JsonNull.INSTANCE);
                else item.addProperty("serial_number", normalized);
                anyChanged = true;
            }
        }
        return anyChanged;
    }
    public static boolean canEditSerials(String status){return "CONFIRMED".equals(status)||"ASSEMBLING".equals(status)||"SHIPPING".equals(status);}
    public String editSerials(int orderId,int orderItemId,String raw,int staffId){
        List<String> news=PartSerialsDAO.parseInput(raw);
        try(JsonUnitOfWork uow=JsonUnitOfWork.begin()){
            JsonObject order=uow.find("orders","order_id",orderId),item=uow.find("order_items","order_item_id",orderItemId);
            if(order==null)return "Không tìm thấy đơn hàng!";if(!canEditSerials(str(order,"order_status")))return "Trạng thái đơn không cho phép sửa serial!";
            if(item==null||intOr0(item,"order_id")!=orderId)return "Không tìm thấy dòng sản phẩm!";
            int part=intOr0(item,"part_id"),qty=intOr0(item,"quantity");if(news.size()!=qty)return "Cần nhập đúng "+qty+" mã serial!";
            java.util.Set<String> seen=new java.util.HashSet<>();for(String sn:news)if(sn.length()>100||!seen.add(sn.toUpperCase()))return "Serial không hợp lệ hoặc bị trùng: "+sn;
            List<String> old=PartSerialsDAO.splitSerials(str(item,"serial_number"));
            for(String sn:old)if(!news.stream().anyMatch(n->n.equalsIgnoreCase(sn)))serialsDAO.releaseSerials(uow,sn);
            for(String sn:news)if(old.stream().noneMatch(x->x.equalsIgnoreCase(sn))&&!serialsDAO.moveStatus(uow,sn,part,"IN_STOCK","SOLD"))return "Serial "+sn+" không có sẵn cho linh kiện này!";
            serialsDAO.confirmReservedSerials(uow, String.join(", ", news));
            item.addProperty("serial_number",String.join(", ",news));uow.commit("Edit order serials "+orderId);
            new AuditLogService().logAction(staffId,"EDIT_ORDER_SERIAL","order_items",orderItemId,"Đơn #"+orderId+" cập nhật serial.");
            return null;
        }catch(Exception e){e.printStackTrace();return "Không sửa được serial!";}
    }
    private void releaseSerials(JsonUnitOfWork uow,int orderId)throws Exception{
        for(JsonElement e:uow.table("order_items")){JsonObject item=e.getAsJsonObject();if(intOr0(item,"order_id")==orderId){serialsDAO.releaseSerials(uow,str(item,"serial_number"));item.add("serial_number",JsonNull.INSTANCE);}}
    }
    private void releaseItems(JsonUnitOfWork uow,int orderId)throws Exception{
        for(JsonElement e:uow.table("order_items")){JsonObject item=e.getAsJsonObject();if(intOr0(item,"order_id")==orderId)inventory.release(uow,intOr0(item,"part_id"),intOr0(item,"quantity"),orderId);}
    }
    public String adminUpdateStatus(int orderId,String newStatus,String trackingOrReason){
        return adminUpdateStatus(orderId,newStatus,trackingOrReason,"Nhân viên cửa hàng");
    }

    public String adminUpdateStatus(int orderId,String newStatus,String trackingOrReason,String actorName){
        OrderRow order=getAnyOrder(orderId);if(order==null)return "Không tìm thấy đơn hàng!";
        String actor = actorName == null || actorName.isBlank() ? "Nhân viên cửa hàng" : actorName;
        if("CANCELLED".equals(newStatus)){
            if(paymentService.isPaidOnline(orderId))return "Đơn đã thanh toán PayOS. Không được hủy trực tiếp tại Admin; hãy xử lý Yêu cầu hủy đơn / hoàn tiền để lưu vết và đối soát giao dịch.";
            return cancel(order,trackingOrReason==null||trackingOrReason.isBlank()?"Cửa hàng hủy đơn":trackingOrReason.trim(),actor);
        }
        if("DELIVERY_FAILED".equals(newStatus)){
            if (order.storePickup) return "Đơn nhận tại cửa hàng không có đơn vị vận chuyển để ghi nhận giao thất bại.";
            if(!"SHIPPING".equals(order.status))return "Chỉ ghi nhận giao thất bại khi đơn đang được vận chuyển.";
            try(JsonUnitOfWork uow=JsonUnitOfWork.begin()){
                JsonObject failed=uow.find("orders","order_id",orderId);
                if(failed==null)return "Không tìm thấy đơn hàng!";
                releaseItems(uow,orderId);
                releaseSerials(uow,orderId);
                failed.addProperty("order_status","DELIVERY_FAILED");
                failed.addProperty("delivery_failure_reason",trackingOrReason==null?"Giao hàng thất bại - hoàn hàng về kho":trackingOrReason.trim());
                addOrderEvent(failed,"Giao hàng thất bại - hoàn hàng về kho",actor,
                        trackingOrReason==null?"Đã hoàn lại Serial về trạng thái sẵn sàng bán.":trackingOrReason.trim());
                uow.commit("Delivery failed and returned to stock for order "+orderId);
            }catch(Exception ex){ex.printStackTrace();return "Không thể ghi nhận giao thất bại / hoàn hàng.";}
            if(order.userId>0)notifications.notifyOrder(order.userId,orderId,"Đơn hàng "+order.orderCode+" giao không thành công và đang được hoàn về kho.");
            return null;
        }
        boolean storePickup = order.storePickup;
        if (storePickup && ("SHIPPING".equals(newStatus) || "DELIVERY_FAILED".equals(newStatus)))
            return "Đơn nhận tại cửa hàng không được bàn giao cho đơn vị vận chuyển.";
        String expected=("PENDING".equals(order.status)||"PENDING_PAYMENT".equals(order.status))?"CONFIRMED"
                :"CONFIRMED".equals(order.status)?"ASSEMBLING"
                :"ASSEMBLING".equals(order.status)?(storePickup?"DELIVERED":"SHIPPING")
                :"SHIPPING".equals(order.status)?"DELIVERED":null;
        if(expected==null||!expected.equals(newStatus))return "Đơn ở trạng thái này không thể chuyển tiếp!";
        if("CONFIRMED".equals(newStatus)&&"PAYOS".equals(order.paymentMethod)&&!"PAID".equals(order.paymentStatus))return "Đơn PayOS chưa thanh toán!";
        try(JsonUnitOfWork uow=JsonUnitOfWork.begin()){
            JsonObject o=uow.find("orders","order_id",orderId);if(o==null)return "Không tìm thấy đơn hàng!";
            if("CONFIRMED".equals(newStatus) || "ASSEMBLING".equals(newStatus))assignSerials(uow,orderId);
            if("DELIVERED".equals(newStatus)){
                // Đồng bộ serial thật (kể cả đơn cũ) trước khi xuất kho và phát hành bảo hành.
                assignSerials(uow, orderId);
                for(JsonElement e:uow.table("order_items")){JsonObject i=e.getAsJsonObject();if(intOr0(i,"order_id")==orderId)inventory.exportStock(uow,intOr0(i,"part_id"),intOr0(i,"quantity"),orderId);}
                for(JsonElement e:uow.table("payments")){JsonObject p=e.getAsJsonObject();if(intOr0(p,"order_id")==orderId&&"COD".equals(str(p,"payment_method"))&&"PENDING".equals(str(p,"payment_status"))){p.addProperty("payment_status","PAID");p.addProperty("paid_at",now());}}
                o.addProperty("delivered_at",now());
            }
            o.addProperty("order_status",newStatus);
            String eventName = "CONFIRMED".equals(newStatus) ? "Cửa hàng xác nhận đơn" :
                    ("ASSEMBLING".equals(newStatus) ? "Admin duyệt đơn - đang chuẩn bị hàng" :
                    ("SHIPPING".equals(newStatus) ? "Đã bàn giao đơn vị vận chuyển" :
                    ("DELIVERED".equals(newStatus) ? (storePickup ? "Cửa hàng xác nhận đã bàn giao hàng cho khách" : "Đơn vị vận chuyển báo giao hàng thành công") : "Cập nhật trạng thái đơn")));
            if (storePickup && "DELIVERED".equals(newStatus)) {
                o.add("tracking_code", JsonNull.INSTANCE);
                o.addProperty("pickup_handed_over_at", now());
            }
            if("SHIPPING".equals(newStatus)&&trackingOrReason!=null&&!trackingOrReason.isBlank())o.addProperty("tracking_code",trackingOrReason.substring(0,Math.min(100,trackingOrReason.length())));
            if ("SHIPPING".equals(newStatus) && (trackingOrReason == null || trackingOrReason.trim().isEmpty()))
                return "Bắt buộc nhập mã vận đơn trước khi bàn giao vận chuyển!";
            String eventNote = "SHIPPING".equals(newStatus) ? "Mã vận đơn: " + trackingOrReason
                    : (storePickup && "DELIVERED".equals(newStatus)
                    ? "Cửa hàng đã bàn giao trực tiếp sản phẩm cho khách tại quầy nhận hàng."
                    : "Trạng thái mới: " + newStatus);
            addOrderEvent(o, eventName, actor, eventNote);
            uow.commit("Order "+orderId+" status "+newStatus);
        }catch(Exception e){e.printStackTrace();return "Không cập nhật được trạng thái đơn!";}
        // Bảo hành chỉ được phát hành khi khách xác nhận nhận hàng hoặc hệ thống tự hoàn thành sau 5 ngày.
        if ("DELIVERED".equals(newStatus)) {
            try { getLines(orderId); }
            catch (Exception serialError) { System.err.println("[ORDER] Serial check for order #" + orderId + ": " + serialError.getMessage()); }
        }
        String msg="CONFIRMED".equals(newStatus)?"đã được cửa hàng xác nhận và chuyển sang chuẩn bị hàng."
                :"SHIPPING".equals(newStatus)?"đã được bàn giao cho đơn vị vận chuyển."
                :"DELIVERED".equals(newStatus)?(storePickup
                    ?"đã được cửa hàng bàn giao trực tiếp tại quầy. Bạn vui lòng xác nhận nhận hàng để kích hoạt bảo hành."
                    :"đã được giao thành công. Bạn vui lòng xác nhận nhận hàng để kích hoạt bảo hành.")
                :"DELIVERY_FAILED".equals(newStatus)?"giao hàng không thành công và đang được hoàn về kho.":"đã được cập nhật trạng thái.";
        if(order.userId>0)notifications.notifyOrder(order.userId,orderId,"Đơn hàng "+order.orderCode+" "+msg);
        // Resend có hạn mức gửi/ngày: email vòng đời đơn chỉ gửi ở trạng thái DELIVERED.
        // CONFIRMED và SHIPPING vẫn có thông báo trong website, không gửi email.
        if(order.userId>0 && "DELIVERED".equals(newStatus)) {
            sendOrderEmailAsync(order.userId, order.orderCode, newStatus,
                    storePickup
                    ? "Đơn hàng " + order.orderCode + " đã được cửa hàng bàn giao trực tiếp tại quầy nhận hàng. Phiếu bảo hành sẽ được cấp theo serial sản phẩm."
                    : "Đơn hàng " + order.orderCode + " đã được cửa hàng xác nhận giao thành công. Phiếu bảo hành sẽ được cấp theo serial sản phẩm.");
        }
        return null;
    }

}
