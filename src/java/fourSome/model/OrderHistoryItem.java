package fourSome.model;

import java.util.Date;

public class OrderHistoryItem {
    private int orderId;
    private String orderCode;
    private String orderStatus;
    private Date orderDate;
    private double totalAmount;
    
    // Thông tin sản phẩm
    private int partId;
    private String partName;
    private int categoryId;
    private String categoryName;
    private int brandId;
    private String brandName;
    private int quantity;
    private double unitPrice;
    private String imageUrl;
    private String serialNumber;
    private Double reviewQuality;
    private Integer reviewPerformance;
    private String reviewComment;
    private String reviewImage;
    private Date reviewDate;
    private boolean reviewed; // đã đánh giá sản phẩm này trong đơn này
    private int returnReservedQty;
    private int refundedQty;
    private double orderRefundedAmount;

    public double getOrderRefundedAmount() { return orderRefundedAmount; }
    public void setOrderRefundedAmount(double v) { this.orderRefundedAmount = v; }
    public double getNetTotalAmount() { return Math.max(0, totalAmount - orderRefundedAmount); }
    private double refundedAmount;
    private String returnStatus;
    private String refundMethod;
    private String refundTransactionCode;

    public int getReturnReservedQty() { return returnReservedQty; }
    public void setReturnReservedQty(int v) { this.returnReservedQty = v; }
    public int getRemainingReturnQty() { return Math.max(0, quantity - Math.max(returnReservedQty, refundedQty)); }
    public int getRefundedQty() { return refundedQty; }
    public void setRefundedQty(int v) { this.refundedQty = v; }
    public double getRefundedAmount() { return refundedAmount; }
    public void setRefundedAmount(double v) { this.refundedAmount = v; }
    public String getReturnStatus() { return returnStatus; }
    public void setReturnStatus(String v) { this.returnStatus = v; }
    public String getRefundMethod() { return refundMethod; }
    public void setRefundMethod(String v) { this.refundMethod = v; }
    public String getRefundTransactionCode() { return refundTransactionCode; }
    public void setRefundTransactionCode(String v) { this.refundTransactionCode = v; }

    // Getters and Setters
    public int getOrderId() { return orderId; }
    public void setOrderId(int orderId) { this.orderId = orderId; }

    public String getOrderCode() { return orderCode; }
    public void setOrderCode(String orderCode) { this.orderCode = orderCode; }

    public String getOrderStatus() { return orderStatus; }
    public void setOrderStatus(String orderStatus) { this.orderStatus = orderStatus; }

    public Date getOrderDate() { return orderDate; }
    public void setOrderDate(Date orderDate) { this.orderDate = orderDate; }
    public String getOrderDateText() {
        if (orderDate == null) return "";
        java.text.SimpleDateFormat format = new java.text.SimpleDateFormat("dd/MM/yyyy HH:mm");
        format.setTimeZone(java.util.TimeZone.getTimeZone("Asia/Ho_Chi_Minh"));
        return format.format(orderDate);
    }

    public double getTotalAmount() { return totalAmount; }
    public void setTotalAmount(double totalAmount) { this.totalAmount = totalAmount; }

    public int getPartId() { return partId; }
    public void setPartId(int partId) { this.partId = partId; }

    public String getPartName() { return partName; }
    public void setPartName(String partName) { this.partName = partName; }

    public int getCategoryId() { return categoryId; }
    public void setCategoryId(int categoryId) { this.categoryId = categoryId; }

    public String getCategoryName() { return categoryName; }
    public void setCategoryName(String categoryName) { this.categoryName = categoryName; }

    public int getBrandId() { return brandId; }
    public void setBrandId(int brandId) { this.brandId = brandId; }

    public String getBrandName() { return brandName; }
    public void setBrandName(String brandName) { this.brandName = brandName; }

    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) { this.quantity = quantity; }

    public double getUnitPrice() { return unitPrice; }
    public void setUnitPrice(double unitPrice) { this.unitPrice = unitPrice; }

    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }

    public String getSerialNumber() { return serialNumber; }
    public void setSerialNumber(String serialNumber) { this.serialNumber = serialNumber; }

    public boolean isReviewed() { return reviewed; }
    public void setReviewed(boolean reviewed) { this.reviewed = reviewed; }
    public Double getReviewQuality() { return reviewQuality; }
    public void setReviewQuality(Double v) { this.reviewQuality = v; }
    public Integer getReviewPerformance() { return reviewPerformance; }
    public void setReviewPerformance(Integer v) { this.reviewPerformance = v; }
    public String getReviewComment() { return reviewComment; }
    public void setReviewComment(String v) { this.reviewComment = v; }
    public String getReviewImage() { return reviewImage; }
    public void setReviewImage(String v) { this.reviewImage = v; }
    public Date getReviewDate() { return reviewDate; }
    public void setReviewDate(Date v) { this.reviewDate = v; }
}
