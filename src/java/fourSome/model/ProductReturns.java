package fourSome.model;

import java.util.Date;

public class ProductReturns {

    private Integer returnId;
    private Integer orderId;
    private Integer partId;
    private Integer quantity;
    private String serialNumber;
    private String reason;
    private String requestedResolution;
    private Double refundAmount;
    private String refundMethod;
    private String refundTransactionCode;
    private Date refundedAt;
    private String status;
    private String rejectionReason;
    private Date receivedAt;
    private String returnedCondition;
    private String exchangeSerialNumber;
    private Date exchangedAt;
    private Integer exchangeProcessedBy;
    private Integer processedBy;
    private Date createdAt;

    public ProductReturns() {}

    public Integer getReturnId() { return returnId; }
    public void setReturnId(Integer returnId) { this.returnId = returnId; }

    public Integer getOrderId() { return orderId; }
    public void setOrderId(Integer orderId) { this.orderId = orderId; }

    public Integer getPartId() { return partId; }
    public void setPartId(Integer partId) { this.partId = partId; }

    public Integer getQuantity() { return quantity; }
    public void setQuantity(Integer quantity) { this.quantity = quantity; }

    public String getSerialNumber() { return serialNumber; }
    public void setSerialNumber(String serialNumber) { this.serialNumber = serialNumber; }

    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }

    public String getRequestedResolution() { return requestedResolution; }
    public void setRequestedResolution(String requestedResolution) { this.requestedResolution = requestedResolution; }

    public Double getRefundAmount() { return refundAmount; }
    public void setRefundAmount(Double refundAmount) { this.refundAmount = refundAmount; }

    public String getRefundMethod() { return refundMethod; }
    public void setRefundMethod(String refundMethod) { this.refundMethod = refundMethod; }

    public String getRefundTransactionCode() { return refundTransactionCode; }
    public void setRefundTransactionCode(String refundTransactionCode) { this.refundTransactionCode = refundTransactionCode; }

    public Date getRefundedAt() { return refundedAt; }
    public void setRefundedAt(Date refundedAt) { this.refundedAt = refundedAt; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getRejectionReason() { return rejectionReason; }
    public void setRejectionReason(String rejectionReason) { this.rejectionReason = rejectionReason; }

    public Date getReceivedAt() { return receivedAt; }
    public void setReceivedAt(Date receivedAt) { this.receivedAt = receivedAt; }

    public String getReturnedCondition() { return returnedCondition; }
    public void setReturnedCondition(String returnedCondition) { this.returnedCondition = returnedCondition; }

    public String getExchangeSerialNumber() { return exchangeSerialNumber; }
    public void setExchangeSerialNumber(String exchangeSerialNumber) { this.exchangeSerialNumber = exchangeSerialNumber; }

    public Date getExchangedAt() { return exchangedAt; }
    public void setExchangedAt(Date exchangedAt) { this.exchangedAt = exchangedAt; }

    public Integer getExchangeProcessedBy() { return exchangeProcessedBy; }
    public void setExchangeProcessedBy(Integer exchangeProcessedBy) { this.exchangeProcessedBy = exchangeProcessedBy; }

    public Integer getProcessedBy() { return processedBy; }
    public void setProcessedBy(Integer processedBy) { this.processedBy = processedBy; }

    public Date getCreatedAt() { return createdAt; }
    public void setCreatedAt(Date createdAt) { this.createdAt = createdAt; }

    // ===== Trường hiển thị (join từ orders/parts/users, không lưu trong bảng) =====
    private String partName;
    private String orderCode;
    private String customerName;
    private String customerEmail;
    private Double maxRefundAmount;

    public Double getMaxRefundAmount() { return maxRefundAmount; }
    public void setMaxRefundAmount(Double maxRefundAmount) { this.maxRefundAmount = maxRefundAmount; }

    public String getPartName() { return partName; }
    public void setPartName(String partName) { this.partName = partName; }

    public String getOrderCode() { return orderCode; }
    public void setOrderCode(String orderCode) { this.orderCode = orderCode; }

    public String getCustomerName() { return customerName; }
    public void setCustomerName(String customerName) { this.customerName = customerName; }

    public String getCustomerEmail() { return customerEmail; }
    public void setCustomerEmail(String customerEmail) { this.customerEmail = customerEmail; }

}
