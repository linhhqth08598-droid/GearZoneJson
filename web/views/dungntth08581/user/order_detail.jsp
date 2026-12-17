<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@ taglib uri="jakarta.tags.core" prefix="c" %>
<%@ taglib uri="jakarta.tags.fmt" prefix="fmt" %>
<%@ taglib uri="jakarta.tags.functions" prefix="fn" %>

<jsp:include page="/views/components/header.jsp" />
<jsp:include page="/views/components/sidebar.jsp" />

<div class="gz-order-detail-page gz-checkout-shell mx-auto gz-page-frame">
    <div class="gz-checkout-page-header gz-page-header">
        <h3 class="gz-checkout-heading fw-bold mb-0 gz-page-title"><i class="fas fa-receipt gz-cart-title-icon me-2" aria-hidden="true"></i>Đơn hàng #<c:out value="${order.orderCode}"/></h3>
        <div class="gz-order-detail-actions">
            <c:if test="${order.status != 'CANCELLED' && !(payMethod == 'PAYOS' && payStatus != 'PAID')}"><a href="${pageContext.request.contextPath}/order?id=${order.orderId}&action=invoice" target="_blank" class="btn gz-order-invoice-btn"><i class="fas fa-print me-1"></i>Hóa đơn</a></c:if>
            <c:if test="${!guestView}"><a href="${pageContext.request.contextPath}/user/order-history" class="btn gz-order-history-btn">Lịch sử mua hàng</a></c:if>
            <c:if test="${guestView}"><a href="${pageContext.request.contextPath}/home" class="btn btn-outline-secondary">Tiếp tục mua sắm</a></c:if>
        </div>
        <c:if test="${order.status != 'CANCELLED'}">
            <nav class="gz-checkout-progress" aria-label="Tiến trình đặt hàng">
                <ol class="gz-checkout-steps">
                    <li class="is-complete"><span class="gz-step-number"><i class="fas fa-check" aria-hidden="true"></i></span><span>Giỏ hàng</span></li><li class="gz-step-separator" aria-hidden="true">&gt;</li>
                    <li class="is-complete"><span class="gz-step-number"><i class="fas fa-check" aria-hidden="true"></i></span><span>Đặt hàng</span></li><li class="gz-step-separator" aria-hidden="true">&gt;</li>
                    <c:choose>
                        <c:when test="${order.status == 'DELIVERED' || order.status == 'COMPLETED'}">
                            <li class="is-complete"><span class="gz-step-number"><i class="fas fa-check" aria-hidden="true"></i></span><span>Hoàn tất</span></li>
                        </c:when>
                        <c:otherwise>
                            <li class="is-current" aria-current="step"><span class="gz-step-number">3</span><span>Theo d&#245;i &#273;&#417;n</span></li>
                        </c:otherwise>
                    </c:choose>
                </ol>
            </nav>
        </c:if>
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
                        <c:when test="${order.cancelRequestStatus == 'REFUNDED'}"><span class="badge bg-success">Đã hủy - đã hoàn tiền</span></c:when>
                        <c:when test="${order.cancelRequestStatus == 'REFUND_PENDING'}"><span class="badge bg-warning text-dark">Đã hủy - chờ hoàn tiền</span></c:when>
                        <c:when test="${order.cancelRequestStatus == 'PENDING'}"><span class="badge bg-warning text-dark">Yêu cầu hủy - chờ duyệt</span></c:when>
                        <c:when test="${order.cancelRequestStatus == 'REJECTED'}"><span class="badge bg-danger">Yêu cầu hủy bị từ chối</span></c:when>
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
                <c:otherwise><div class="gz-order-timeline">
                    <c:forEach var="event" items="${orderTimeline}">
                        <div class="gz-order-timeline-event"><div class="small text-muted"><c:out value="${event.createdAt}"/></div>
                            <div class="fw-semibold"><c:out value="${event.event}"/></div>
                            <div class="small text-muted"><c:out value="${event.note}"/></div>
                        </div>
                    </c:forEach>
                </div></c:otherwise>
            </c:choose>
        </div>
    </div>

    <div class="card border-0 shadow-sm rounded-4 mb-3 gz-order-products-card"><div class="card-body p-3">
        <table class="table align-middle mb-2 gz-order-products-table">
            <thead class="table-light"><tr><th style="width:52%">Sản phẩm</th><th class="text-end">Đơn giá</th><th class="text-center">SL</th><th class="text-end">Thành tiền</th></tr></thead>
            <tbody>
                <c:forEach var="l" items="${lines}">
                    <tr><td><div class="gz-order-product-cell"><c:set var="partNameLower" value="${fn:toLowerCase(l.partName)}"/><span class="gz-product-thumb" aria-hidden="true"><c:choose>
<c:when test="${fn:contains(partNameLower, 'ram') or fn:contains(partNameLower, 'ddr')}"><i class="fas fa-memory"></i></c:when>
<c:when test="${fn:contains(partNameLower, 'ssd') or fn:contains(partNameLower, 'nvme') or fn:contains(partNameLower, 'hdd')}"><i class="fas fa-hdd"></i></c:when>
<c:when test="${fn:contains(partNameLower, 'main') or fn:contains(partNameLower, 'board') or fn:contains(partNameLower, 'b760') or fn:contains(partNameLower, 'z790') or fn:contains(partNameLower, 'h610')}"><i class="fas fa-server"></i></c:when>
<c:when test="${fn:contains(partNameLower, 'psu') or fn:contains(partNameLower, 'nguồn') or fn:contains(partNameLower, 'watt')}"><i class="fas fa-bolt"></i></c:when>
<c:when test="${fn:contains(partNameLower, 'cooler') or fn:contains(partNameLower, 'tản') or fn:contains(partNameLower, 'fan') or fn:contains(partNameLower, 'case')}"><i class="fas fa-fan"></i></c:when>
<c:when test="${fn:contains(partNameLower, 'rtx') or fn:contains(partNameLower, 'gtx') or fn:contains(partNameLower, 'geforce') or fn:contains(partNameLower, 'radeon') or fn:contains(partNameLower, 'vga')}"><i class="fas fa-desktop"></i></c:when>
<c:otherwise><i class="fas fa-microchip"></i></c:otherwise></c:choose></span><div class="gz-order-product-info"><strong><c:out value="${l.partName}"/></strong>
                        <c:choose><c:when test="${not empty l.serialNumber}"><div class="small text-muted">S/N: <code class="gz-serial-badge"><c:out value="${l.serialNumber}"/></code></div></c:when>
                        <c:when test="${order.status == 'PENDING'}"><div class="small text-muted fst-italic">Chờ xuất kho</div></c:when></c:choose></div></div></td>
                        <td class="text-end"><fmt:formatNumber value="${l.unitPrice}" type="number" maxFractionDigits="0"/> ₫</td>
                        <td class="text-center">${l.quantity}</td>
                        <td class="text-end"><fmt:formatNumber value="${l.lineTotal}" type="number" maxFractionDigits="0"/> ₫</td></tr>
                </c:forEach>
            </tbody>
        </table>
        <c:if test="${!guestView && order.status == 'COMPLETED'}">
            <div class="border rounded-3 p-3 mb-3 bg-light">
                <h6 class="fw-bold mb-2"><i class="fas fa-rotate-left text-danger me-1"></i>Gửi yêu cầu trả hàng / hoàn tiền</h6>
                <p class="small text-muted mb-2">Chỉ áp dụng trong 07 ngày từ ngày nhận hàng. Cửa hàng sẽ kiểm tra điều kiện trước khi duyệt.</p>
                <form action="${pageContext.request.contextPath}/user/returns" method="POST" class="row g-2 align-items-end">
                    <input type="hidden" name="orderId" value="${order.orderId}">
                    <div class="col-md-4"><label class="form-label small">Sản phẩm</label><select name="partId" class="form-select" required><c:forEach var="returnLine" items="${lines}"><option value="${returnLine.partId}"><c:out value="${returnLine.partName}"/> × ${returnLine.quantity}</option></c:forEach></select></div>
                    <div class="col-md-2"><label class="form-label small">Số lượng</label><input type="number" name="quantity" class="form-control" min="1" value="1" required></div>
                    <div class="col-md-3"><label class="form-label small">Phương án</label><select name="requestedResolution" class="form-select"><option value="REFUND">Hoàn tiền</option><option value="EXCHANGE">Đổi hàng cùng mã</option></select></div>
                    <div class="col-md-3"><label class="form-label small">Serial (nếu biết)</label><input name="serialNumber" class="form-control" maxlength="500" placeholder="Có thể để trống"></div>
                    <div class="col-12"><label class="form-label small">Lý do trả hàng</label><textarea name="reason" class="form-control" rows="2" minlength="5" maxlength="500" required placeholder="Mô tả tình trạng sản phẩm và lý do yêu cầu..."></textarea></div>
                    <div class="col-12"><button type="submit" class="btn btn-danger btn-sm"><i class="fas fa-paper-plane me-1"></i>Gửi yêu cầu</button></div>
                </form>
            </div>
        </c:if>
        <div class="text-end">
            <div>Tạm tính: <fmt:formatNumber value="${order.total}" type="number" maxFractionDigits="0"/> ₫</div>
            <c:if test="${order.discount > 0}"><div class="text-success">Giảm giá<c:if test="${not empty order.couponCode}"> (<c:out value="${order.couponCode}"/>)</c:if>: -<fmt:formatNumber value="${order.discount}" type="number" maxFractionDigits="0"/> ₫</div></c:if>
            <div>Phí vận chuyển: <fmt:formatNumber value="${order.fee}" type="number" maxFractionDigits="0"/> ₫</div>
            <div class="fs-5 fw-bold text-danger">Tổng cộng: <fmt:formatNumber value="${order.finalAmount}" type="number" maxFractionDigits="0"/> ₫</div>
        </div>
    </div></div>

    <c:if test="${order.status == 'PENDING_OTP'}">
        <form action="${pageContext.request.contextPath}/order" method="POST" class="card border-0 shadow-sm rounded-4 mb-3 gz-order-otp-card">
            <div class="card-body p-3">
                <h6 class="fw-bold mb-2"><i class="fas fa-shield-alt gz-otp-shield-icon me-1"></i>Xác thực mã OTP đơn hàng COD</h6>
                <p class="small text-muted mb-2">Nhập mã OTP 6 số đã gửi để xác nhận đơn hàng trước khi hết thời gian giữ chỗ.</p>

                <input type="hidden" name="action" value="verifyOtp">
                <input type="hidden" name="id" value="${order.orderId}">
                <label class="form-label small fw-semibold">Mã OTP <span class="text-danger">*</span></label>
                <div class="gz-order-otp-controls">
                    <div class="gz-otp-digit-group" data-no-required-mark="true" role="group" aria-label="Nhập mã OTP gồm 6 chữ số">
                        <input type="text" class="gz-otp-digit" inputmode="numeric" autocomplete="one-time-code" maxlength="1" pattern="[0-9]" placeholder="-" aria-label="Số OTP thứ nhất" data-no-required-mark="true">
                        <input type="text" class="gz-otp-digit" inputmode="numeric" maxlength="1" pattern="[0-9]" placeholder="-" aria-label="Số OTP thứ hai" data-no-required-mark="true">
                        <input type="text" class="gz-otp-digit" inputmode="numeric" maxlength="1" pattern="[0-9]" placeholder="-" aria-label="Số OTP thứ ba" data-no-required-mark="true">
                        <input type="text" class="gz-otp-digit" inputmode="numeric" maxlength="1" pattern="[0-9]" placeholder="-" aria-label="Số OTP thứ tư" data-no-required-mark="true">
                        <input type="text" class="gz-otp-digit" inputmode="numeric" maxlength="1" pattern="[0-9]" placeholder="-" aria-label="Số OTP thứ năm" data-no-required-mark="true">
                        <input type="text" class="gz-otp-digit" inputmode="numeric" maxlength="1" pattern="[0-9]" placeholder="-" aria-label="Số OTP thứ sáu" data-no-required-mark="true">
                    </div>
                    <input type="hidden" name="otp" id="otp" value="">
                    <button type="submit" class="btn btn-danger text-nowrap gz-otp-submit-btn" data-no-required-mark="true">Xác nhận OTP</button>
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
    <c:if test="${!guestView && order.status == 'COMPLETED'}">
        <a href="${pageContext.request.contextPath}/user/returns" class="btn btn-outline-danger btn-sm mb-3"><i class="fas fa-rotate-left me-1"></i>Yêu cầu trả hàng / hoàn tiền</a>
    </c:if>
    <c:if test="${!guestView && order.cancelRequestStatus == 'PENDING'}"><div class="alert alert-warning small mb-3"><i class="fas fa-clock me-1"></i>Yêu cầu hủy đơn đã gửi và đang chờ cửa hàng duyệt. Đơn chưa được hủy và tiền chưa được hoàn.</div></c:if>
    <c:if test="${!guestView && order.cancelRequestStatus == 'REFUND_PENDING'}"><div class="alert alert-info small mb-3">Yêu cầu hủy đã được duyệt. Cửa hàng đang thực hiện hoàn tiền; trạng thái chỉ chuyển thành đã hoàn tiền sau khi có mã giao dịch xác nhận.</div></c:if>
    <c:if test="${!guestView && order.cancelRequestStatus == 'REFUNDED'}"><div class="alert alert-success small mb-3"><i class="fas fa-check-circle me-1"></i>Đã hoàn <strong><fmt:formatNumber value="${order.cancelRefundAmount}" type="number" maxFractionDigits="0"/> ₫</strong>. Mã giao dịch: <c:out value="${order.cancelRefundTransaction}"/>.</div></c:if>
    <c:if test="${!guestView && order.cancelRequestStatus == 'REJECTED'}"><div class="alert alert-danger small mb-3">Yêu cầu hủy bị từ chối: <c:out value="${order.cancelRequestRejectReason}"/></div></c:if>
    <c:if test="${(order.status == 'PENDING' || order.status == 'PENDING_OTP' || order.status == 'CONFIRMED' || order.status == 'ASSEMBLING') && empty order.cancelRequestStatus}">
        <form action="${pageContext.request.contextPath}/order" method="POST" onsubmit="return this.reason.value.trim().length >= 5 && confirm('Bạn chắc chắn muốn gửi yêu cầu? Với đơn PayOS đã thanh toán, cửa hàng cần duyệt và hoàn tiền riêng.');" class="d-flex gap-2 flex-wrap">
            <input type="hidden" name="action" value="cancel"><input type="hidden" name="id" value="${order.orderId}">
            <c:if test="${not empty orderAccessToken}"><input type="hidden" name="orderToken" value="<c:out value='${orderAccessToken}'/>"></c:if>
            <input type="text" name="reason" class="form-control" style="max-width:420px" minlength="5" maxlength="500" placeholder="Nhập lý do (ít nhất 5 ký tự)" required>
            <button type="submit" class="btn btn-outline-danger text-nowrap"><i class="fas fa-times me-1"></i><c:choose><c:when test="${payMethod == 'PAYOS' && payStatus == 'PAID'}">Gửi yêu cầu hủy &amp; hoàn tiền</c:when><c:otherwise>Hủy đơn</c:otherwise></c:choose></button>
        </form>
        <c:if test="${payMethod == 'PAYOS' && payStatus == 'PAID'}"><div class="small text-muted mt-2">Đơn đã thanh toán: yêu cầu cần cửa hàng duyệt. Tiền chỉ được ghi nhận đã hoàn khi cửa hàng nhập mã giao dịch ngân hàng.</div></c:if>
    </c:if>
    <c:if test="${!guestView && order.status == 'SHIPPING'}"><div class="alert alert-warning small mb-0"><i class="fas fa-truck me-1"></i>Đơn đã bàn giao cho vận chuyển nên không thể hủy trực tiếp. Vui lòng nhận hàng và gửi yêu cầu trả hàng/hoàn tiền theo chính sách sau khi đơn được giao.</div></c:if>
</div>

<script>
(function () {
    var form = document.querySelector('.gz-order-otp-card');
    if (!form) return;
    var digits = Array.prototype.slice.call(form.querySelectorAll('.gz-otp-digit'));
    var combined = form.querySelector('input[name="otp"]');
    if (!digits.length || !combined) return;
    function syncOtp() {
        combined.value = digits.map(function (field) { return field.value.replace(/[^0-9]/g, '').slice(0, 1); }).join('');
    }
    digits.forEach(function (field, index) {
        field.addEventListener('input', function () {
            field.value = field.value.replace(/[^0-9]/g, '').slice(-1);
            syncOtp();
            if (field.value && digits[index + 1]) digits[index + 1].focus();
        });
        field.addEventListener('keydown', function (event) {
            if (event.key === 'Backspace' && !field.value && digits[index - 1]) {
                digits[index - 1].focus(); digits[index - 1].value = ''; syncOtp(); event.preventDefault();
            } else if (event.key === 'ArrowLeft' && digits[index - 1]) { digits[index - 1].focus(); event.preventDefault(); }
            else if (event.key === 'ArrowRight' && digits[index + 1]) { digits[index + 1].focus(); event.preventDefault(); }
        });
        field.addEventListener('paste', function (event) {
            var pasted = (event.clipboardData || window.clipboardData).getData('text').replace(/[^0-9]/g, '').slice(0, 6);
            if (!pasted) return;
            event.preventDefault();
            pasted.split('').forEach(function (digit, i) { if (digits[i]) digits[i].value = digit; });
            syncOtp(); digits[Math.min(pasted.length, 5)].focus();
        });
    });
    form.addEventListener('submit', function (event) {
        syncOtp();
        if (!/^[0-9]{6}$/.test(combined.value)) {
            event.preventDefault();
            var firstEmpty = digits.find(function (field) { return !field.value; });
            if (firstEmpty) firstEmpty.focus();
        }
    });
})();
</script>
<jsp:include page="/views/components/footer.jsp" />
