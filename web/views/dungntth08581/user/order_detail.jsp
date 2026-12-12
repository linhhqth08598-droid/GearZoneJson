<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@ taglib uri="jakarta.tags.core" prefix="c" %>
<%@ taglib uri="jakarta.tags.fmt" prefix="fmt" %>

<jsp:include page="/views/components/header.jsp" />
<jsp:include page="/views/components/sidebar.jsp" />

<div class="mx-auto" style="max-width: 1140px;">
    <div class="d-flex justify-content-between align-items-center mb-3">
        <h3 class="fw-bold mb-0"><i class="fas fa-receipt text-primary me-2"></i>Đơn hàng #<c:out value="${order.orderCode}"/></h3>
        <div class="d-flex gap-2">
            <c:if test="${order.status != 'CANCELLED' && !(payMethod == 'PAYOS' && payStatus != 'PAID')}"><a href="${pageContext.request.contextPath}/order?id=${order.orderId}&action=invoice" target="_blank" class="btn btn-outline-primary"><i class="fas fa-print me-1"></i>Hóa đơn</a></c:if>
            <c:if test="${!guestView}"><a href="${pageContext.request.contextPath}/user/order-history" class="btn btn-outline-secondary">Lịch sử mua hàng</a></c:if>
            <c:if test="${guestView}"><a href="${pageContext.request.contextPath}/home" class="btn btn-outline-secondary">Tiếp tục mua sắm</a></c:if>
        </div>
    </div>

    <c:if test="${not empty paymentNotice}">
        <div class="alert ${paymentNoticeError ? 'alert-danger' : 'alert-info'} alert-dismissible fade show"><c:out value="${paymentNotice}"/><button type="button" class="btn-close" data-bs-dismiss="alert"></button></div>
    </c:if>
    <c:if test="${not empty sessionScope.message}">
        <div class="alert alert-success alert-dismissible fade show"><i class="fas fa-check-circle me-1"></i> <c:out value="${sessionScope.message}"/><button type="button" class="btn-close" data-bs-dismiss="alert"></button></div>
        <c:remove var="message" scope="session"/>
    </c:if>
    <c:if test="${not empty sessionScope.error}">
        <div class="alert alert-danger alert-dismissible fade show"><i class="fas fa-exclamation-circle me-1"></i> <c:out value="${sessionScope.error}"/><button type="button" class="btn-close" data-bs-dismiss="alert"></button></div>
        <c:remove var="error" scope="session"/>
    </c:if>

    <div class="card border-0 shadow-sm rounded-4 mb-3"><div class="card-body p-3">
        <div class="d-flex justify-content-between mb-2">
            <span>Trạng thái: <jsp:include page="/views/components/order_status_badge.jsp"><jsp:param name="status" value="${order.status}"/></jsp:include></span>
            <span class="text-muted small"><fmt:formatDate value="${order.createdAt}" pattern="dd/MM/yyyy HH:mm"/></span>
        </div>
        <div><strong>Người nhận:</strong> <c:out value="${order.recipient}"/> - <c:out value="${order.phone}"/></div>
        <div><strong>Địa chỉ:</strong> <c:out value="${order.address}"/></div>
        <c:if test="${not empty order.trackingCode}"><div><strong>Mã vận đơn:</strong> <c:out value="${order.trackingCode}"/></div></c:if>
        <c:if test="${not empty order.note}"><div><strong>Ghi chú:</strong> <c:out value="${order.note}"/></div></c:if>
        <c:if test="${not empty order.cancelReason}"><div class="text-danger"><strong>Lý do hủy:</strong> <c:out value="${order.cancelReason}"/></div></c:if>
        <div><strong>Thanh toán:</strong>
            <c:choose>
                <c:when test="${payMethod == 'PAYOS' && payStatus == 'PAID'}"><span class="badge bg-success">PayOS - đã thanh toán</span></c:when>
                <c:when test="${payMethod == 'PAYOS'}"><span class="badge bg-warning text-dark">PayOS - chờ thanh toán</span></c:when>
                <c:otherwise>Khi nhận hàng (COD)</c:otherwise>
            </c:choose>
        </div>
        <c:if test="${payMethod == 'PAYOS' && payStatus != 'PAID' && (order.status == 'PENDING' || order.status == 'PENDING_PAYMENT')}">
            <div class="d-flex flex-wrap gap-2 mt-2 align-items-center">
                <form action="${pageContext.request.contextPath}/order" method="POST" class="m-0">
                    <input type="hidden" name="id" value="${order.orderId}"><input type="hidden" name="action" value="pay">
                    <c:if test="${not empty orderAccessToken}"><input type="hidden" name="orderToken" value="<c:out value='${orderAccessToken}'/>"></c:if>
                    <button type="submit" class="btn btn-success"><i class="fas fa-credit-card me-1"></i>Thanh toán lại</button>
                </form>
                <c:if test="${!guestView}">
                    <form action="${pageContext.request.contextPath}/order" method="POST" class="m-0"
                          onsubmit="var reason=prompt('Vui lòng nhập lý do hủy đơn hàng:'); if(reason===null)return false; reason=reason.trim(); if(reason.length<5){alert('Lý do hủy cần ít nhất 5 ký tự.');return false;} this.reason.value=reason; return confirm('Xác nhận hủy đơn? Tồn kho và ưu đãi sẽ được hoàn lại.');">
                        <input type="hidden" name="id" value="${order.orderId}">
                        <input type="hidden" name="action" value="cancel">
                        <input type="hidden" name="reason" value="">
                        <button type="submit" class="btn btn-outline-danger"><i class="fas fa-times me-1"></i>Hủy đơn</button>
                    </form>
                </c:if>
            </div>
        </c:if>
        <c:if test="${!guestView}">
            <div class="mt-2 border-top pt-2">
                <div><strong>Trạng thái đổi trả:</strong>
                    <c:choose>
                        <c:when test="${order.refundedAmount > 0}"><span class="badge bg-success">Đã hoàn tiền</span></c:when>
                        <c:when test="${order.returnCount > 0}"><span class="badge bg-warning text-dark">Đang xử lý</span></c:when>
                        <c:otherwise><span class="text-muted">Không có yêu cầu</span></c:otherwise>
                    </c:choose>
                </div>
                <div>Tổng tiền đơn gốc: <fmt:formatNumber value="${order.finalAmount}" type="number" maxFractionDigits="0"/> ₫</div>
                <div class="text-success">Đã hoàn tiền: -<fmt:formatNumber value="${order.refundedAmount}" type="number" maxFractionDigits="0"/> ₫</div>
                <div class="fw-bold">Giá trị thuần sau hoàn: <fmt:formatNumber value="${order.netAmount}" type="number" maxFractionDigits="0"/> ₫</div>
            </div>
        </c:if>
    </div></div>

    <c:if test="${!guestView && not empty returnRequests}">
        <div class="card border-0 shadow-sm rounded-4 mb-3"><div class="card-body p-3">
            <h5 class="fw-bold mb-3">Lịch sử đổi trả / hoàn tiền</h5>
            <c:forEach var="r" items="${returnRequests}">
                <div class="border rounded-3 p-3 mb-2">
                    <div class="d-flex justify-content-between flex-wrap"><strong><c:out value="${r.partName}"/> × ${r.quantity}</strong>
                    <c:choose>
                        <c:when test="${r.status == 'PENDING'}"><span class="badge bg-warning text-dark">Chờ duyệt</span></c:when>
                        <c:when test="${r.status == 'APPROVED'}"><span class="badge bg-info text-dark">Đã duyệt - chờ nhận hàng</span></c:when>
                        <c:when test="${r.status == 'RECEIVED'}"><span class="badge bg-primary">Đã nhận hàng - chờ hoàn tiền</span></c:when>
                        <c:when test="${r.status == 'REFUNDED'}"><span class="badge bg-success">Đã hoàn tiền</span></c:when>
                        <c:when test="${r.status == 'REJECTED'}"><span class="badge bg-danger">Từ chối</span></c:when>
                    </c:choose>
                </div>
                    <div class="small text-muted">Lý do: <c:out value="${r.reason}"/></div>
                    <c:if test="${r.status == 'REFUNDED'}">
                        <div class="text-success fw-semibold">Đã hoàn: <fmt:formatNumber value="${r.refundAmount}" type="number" maxFractionDigits="0"/> ₫</div>
                        <div class="small">Phương thức: <c:out value="${r.refundMethod}"/></div>
                        <c:if test="${not empty r.refundTransactionCode}"><div class="small">Mã giao dịch: <c:out value="${r.refundTransactionCode}"/></div></c:if>
                        <div class="small text-muted"><fmt:formatDate value="${r.refundedAt}" pattern="dd/MM/yyyy HH:mm"/></div>
                    </c:if>
                    <c:if test="${r.status == 'REJECTED'}"><div class="text-danger small">Lý do từ chối: <c:out value="${r.rejectionReason}"/></div></c:if>
                </div>
            </c:forEach>
        </div></div>
    </c:if>

    <div class="card border-0 shadow-sm rounded-4 mb-3">
        <div class="card-header bg-white fw-bold"><i class="fas fa-timeline me-2 text-primary"></i>Tiến trình đơn hàng</div>
        <div class="card-body">
            <c:choose>
                <c:when test="${empty orderTimeline}"><span class="text-muted small">Đơn hàng cũ chưa có lịch sử sự kiện chi tiết.</span></c:when>
                <c:otherwise><div class="border-start ps-3 ms-2">
                    <c:forEach var="event" items="${orderTimeline}">
                        <div class="pb-3"><div class="small text-muted"><c:out value="${event.createdAt}"/></div>
                            <div class="fw-semibold"><c:out value="${event.event}"/></div>
                            <div class="small text-muted"><c:out value="${event.note}"/></div>
                        </div>
                    </c:forEach>
                </div></c:otherwise>
            </c:choose>
        </div>
    </div>

    <div class="card border-0 shadow-sm rounded-4 mb-3"><div class="card-body p-3">
        <table class="table align-middle mb-2">
            <thead class="table-light"><tr><th>Sản phẩm</th><th class="text-end">Đơn giá</th><th class="text-center">SL</th><th class="text-end">Thành tiền</th></tr></thead>
            <tbody>
                <c:forEach var="l" items="${lines}">
                    <tr><td><c:out value="${l.partName}"/>
                        <c:choose><c:when test="${not empty l.serialNumber}"><div class="small text-muted">S/N: <strong><c:out value="${l.serialNumber}"/></strong></div></c:when>
                        <c:when test="${order.status == 'PENDING'}"><div class="small text-muted fst-italic">Chờ xuất kho</div></c:when></c:choose></td>
                        <td class="text-end"><fmt:formatNumber value="${l.unitPrice}" type="number" maxFractionDigits="0"/> ₫</td>
                        <td class="text-center">${l.quantity}</td>
                        <td class="text-end"><fmt:formatNumber value="${l.lineTotal}" type="number" maxFractionDigits="0"/> ₫</td></tr>
                </c:forEach>
            </tbody>
        </table>
        <div class="text-end">
            <div>Tạm tính: <fmt:formatNumber value="${order.total}" type="number" maxFractionDigits="0"/> ₫</div>
            <c:if test="${order.discount > 0}"><div class="text-success">Giảm giá<c:if test="${not empty order.couponCode}"> (<c:out value="${order.couponCode}"/>)</c:if>: -<fmt:formatNumber value="${order.discount}" type="number" maxFractionDigits="0"/> ₫</div></c:if>
            <div>Phí vận chuyển: <fmt:formatNumber value="${order.fee}" type="number" maxFractionDigits="0"/> ₫</div>
            <div class="fs-5 fw-bold text-danger">Tổng cộng: <fmt:formatNumber value="${order.finalAmount}" type="number" maxFractionDigits="0"/> ₫</div>
        </div>
    </div></div>

    <c:if test="${order.status == 'PENDING_OTP'}">
        <form action="${pageContext.request.contextPath}/order" method="POST" class="card border-0 shadow-sm rounded-4 mb-3">
            <div class="card-body p-3">
                <h6 class="fw-bold mb-2"><i class="fas fa-shield-alt text-primary me-1"></i>Xác thực mã OTP đơn hàng COD</h6>
                <p class="small text-muted mb-2">Nhập mã OTP 6 số đã gửi để xác nhận đơn hàng trước khi hết thời gian giữ chỗ.</p>
                <c:set var="demoOtpKey" value="${'demoOtp_'.concat(order.orderId)}"/>
                <c:if test="${not empty sessionScope[demoOtpKey]}">
                    <div class="alert alert-warning py-2 small mb-2">Chế độ demo (chưa có SMS): mã OTP của đơn là <strong class="fs-6">${sessionScope[demoOtpKey]}</strong></div>
                </c:if>
                <input type="hidden" name="action" value="verifyOtp">
                <input type="hidden" name="id" value="${order.orderId}">
                <label class="form-label small fw-semibold">Mã OTP <span class="text-danger">*</span></label>
                <div class="d-flex gap-2" style="max-width: 340px;">
                    <input type="text" name="otp" class="form-control" maxlength="6" pattern="\d{6}" required placeholder="Nhập 6 số OTP">
                    <button type="submit" class="btn btn-primary text-nowrap">Xác nhận OTP</button>
                </div>
            </div>
        </form>
    </c:if>
    <c:if test="${!guestView && order.status == 'DELIVERED'}">
        <div class="alert alert-info py-2 small mb-2"><i class="fas fa-box-open me-1"></i>Người bán đã xác nhận giao hàng. Hãy bấm xác nhận khi bạn đã nhận được hàng; nếu chưa bấm, đơn vẫn được giữ ở trạng thái đã giao để bạn xác nhận sau.</div>
        <form action="${pageContext.request.contextPath}/order" method="POST" onsubmit="return confirm('Xác nhận bạn đã nhận được hàng?');" class="mb-3">
            <input type="hidden" name="action" value="received">
            <input type="hidden" name="id" value="${order.orderId}">
            <button type="submit" class="btn btn-success text-nowrap"><i class="fas fa-check me-1"></i> Đã nhận hàng</button>
        </form>
    </c:if>
    <c:if test="${!guestView && (order.status == 'PENDING' || order.status == 'CONFIRMED' || order.status == 'ASSEMBLING')}">
        <form action="${pageContext.request.contextPath}/order" method="POST"
              onsubmit="return this.reason.value.trim().length >= 5 && confirm('Xác nhận hủy đơn? Lý do: ' + this.reason.value.trim() + '. Tồn kho và ưu đãi sẽ được hoàn lại.');" class="d-flex gap-2">
            <input type="hidden" name="action" value="cancel">
            <input type="hidden" name="id" value="${order.orderId}">
            <input type="text" name="reason" class="form-control" minlength="5" maxlength="500" placeholder="Nhập lý do hủy (ít nhất 5 ký tự)" required>
            <button type="submit" class="btn btn-outline-danger text-nowrap"><i class="fas fa-times me-1"></i> Hủy đơn</button>
        </form>
    </c:if>
</div>

<jsp:include page="/views/components/footer.jsp" />
