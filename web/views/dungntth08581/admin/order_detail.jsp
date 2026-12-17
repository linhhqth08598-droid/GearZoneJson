<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@ taglib uri="jakarta.tags.core" prefix="c" %>
<%@ taglib uri="jakarta.tags.fmt" prefix="fmt" %>
<%@ taglib uri="jakarta.tags.functions" prefix="fn" %>

<jsp:include page="/views/components/admin_header.jsp" />
<jsp:include page="/views/components/admin_sidebar.jsp" />

<div class="container-fluid">
    <div class="gz-admin-head d-flex justify-content-between align-items-center mb-3">
        <h3 class="gz-admin-title fw-bold mb-0"><i class="fas fa-receipt text-primary me-2"></i>Đơn hàng <c:out value="${order.orderCode}"/></h3>
        <div>
            <c:if test="${payMethod == 'PAYOS' && payStatus != 'PAID' && (order.status == 'PENDING_PAYMENT' || order.status == 'PENDING')}">
                <form action="${pageContext.request.contextPath}/admin/order" method="POST" class="d-inline me-2">
                    <input type="hidden" name="id" value="${order.orderId}">
                    <input type="hidden" name="action" value="pay">
                    <button type="submit" class="btn btn-success"><i class="fas fa-qrcode me-1"></i>Mở thanh toán lại</button>
                </form>
            </c:if>
            <c:if test="${order.status != 'CANCELLED'}">
                <a href="${pageContext.request.contextPath}/admin/order?id=${order.orderId}&action=invoice" target="_blank" class="btn btn-outline-primary me-2"><i class="fas fa-print me-1"></i>In hóa đơn</a>
            </c:if>
            <c:choose>
                <c:when test="${order.status == 'PENDING' || order.status == 'PENDING_OTP' || order.status == 'PENDING_PAYMENT'}">
                    <c:if test="${payMethod != 'PAYOS' || payStatus != 'PAID'}">
                        <form method="POST" action="${pageContext.request.contextPath}/admin/order" class="d-inline" data-gz-confirm="Bạn có chắc chắn muốn hủy đơn hàng này? Tồn kho và ưu đãi sẽ được giải phóng.">
                            <input type="hidden" name="id" value="${order.orderId}"><input type="hidden" name="next" value="CANCELLED">
                            <button class="btn btn-outline-danger me-1" type="submit"><i class="fas fa-times me-1"></i>Hủy đơn</button>
                        </form>
                    </c:if>
                </c:when>
                <c:when test="${order.status == 'CONFIRMED'}">
                    <form method="POST" action="${pageContext.request.contextPath}/admin/order" class="d-inline" data-gz-confirm="Duyệt đơn và chuyển sang chuẩn bị hàng?">
                        <input type="hidden" name="id" value="${order.orderId}"><input type="hidden" name="next" value="ASSEMBLING">
                        <button class="btn btn-primary me-1" type="submit">Duyệt đơn hàng</button>
                    </form>
                    <form method="POST" action="${pageContext.request.contextPath}/admin/order" class="d-inline" data-gz-confirm="Bạn có chắc chắn muốn hủy đơn hàng này?">
                        <input type="hidden" name="id" value="${order.orderId}"><input type="hidden" name="next" value="CANCELLED">
                        <button class="btn btn-outline-danger me-1" type="submit">Hủy đơn</button>
                    </form>
                </c:when>
                <c:when test="${order.status == 'ASSEMBLING' && order.storePickup}">
                    <form method="POST" action="${pageContext.request.contextPath}/admin/order" class="d-inline" data-gz-confirm="Xác nhận cửa hàng đã bàn giao trực tiếp đơn hàng cho khách tại quầy?">
                        <input type="hidden" name="id" value="${order.orderId}"><input type="hidden" name="next" value="DELIVERED">
                        <button class="btn btn-success" type="submit"><i class="fas fa-store me-1"></i>Xác nhận đã bàn giao tại cửa hàng</button>
                    </form>
                    <form method="POST" action="${pageContext.request.contextPath}/admin/order" class="d-inline" data-gz-confirm="Bạn có chắc chắn muốn hủy đơn hàng này?">
                        <input type="hidden" name="id" value="${order.orderId}"><input type="hidden" name="next" value="CANCELLED">
                        <button class="btn btn-outline-danger" type="submit">Hủy đơn</button>
                    </form>
                </c:when>
                <c:when test="${order.status == 'ASSEMBLING'}">
                    <form method="POST" action="${pageContext.request.contextPath}/admin/order" class="d-inline-flex gap-1 align-items-center me-1" data-gz-confirm="Bàn giao đơn hàng cho đơn vị vận chuyển và lưu mã vận đơn?">
                        <input type="hidden" name="id" value="${order.orderId}"><input type="hidden" name="next" value="SHIPPING">
                        <input class="form-control" style="width:180px" name="extra" placeholder="Mã vận đơn (bắt buộc)" required maxlength="100">
                        <button class="btn btn-primary" type="submit">Bàn giao vận chuyển</button>
                    </form>
                    <form method="POST" action="${pageContext.request.contextPath}/admin/order" class="d-inline" data-gz-confirm="Bạn có chắc chắn muốn hủy đơn hàng này?">
                        <input type="hidden" name="id" value="${order.orderId}"><input type="hidden" name="next" value="CANCELLED">
                        <button class="btn btn-outline-danger" type="submit">Hủy đơn</button>
                    </form>
                </c:when>
                <c:when test="${order.status == 'SHIPPING' && order.storePickup}">
                    <form method="POST" action="${pageContext.request.contextPath}/admin/order" class="d-inline" data-gz-confirm="Đơn nhận tại cửa hàng. Xác nhận cửa hàng đã bàn giao trực tiếp cho khách?">
                        <input type="hidden" name="id" value="${order.orderId}"><input type="hidden" name="next" value="DELIVERED">
                        <button class="btn btn-success" type="submit"><i class="fas fa-store me-1"></i>Xác nhận đã bàn giao tại cửa hàng</button>
                    </form>
                </c:when>
                <c:when test="${order.status == 'SHIPPING'}">
                    <form method="POST" action="${pageContext.request.contextPath}/admin/order" class="d-inline" data-gz-confirm="Xác nhận đơn vị vận chuyển đã giao hàng thành công?">
                        <input type="hidden" name="id" value="${order.orderId}"><input type="hidden" name="next" value="DELIVERED">
                        <button class="btn btn-success" type="submit">Xác nhận đã giao tới khách</button>
                    </form>
                    <form method="POST" action="${pageContext.request.contextPath}/admin/order" class="d-inline" data-gz-confirm="Xác nhận giao thất bại và hàng đã hoàn về kho? Serial sẽ được trả lại trạng thái sẵn sàng bán.">
                        <input type="hidden" name="id" value="${order.orderId}"><input type="hidden" name="next" value="DELIVERY_FAILED">
                        <input type="hidden" name="extra" value="Đơn vị vận chuyển giao thất bại; hàng đã hoàn về kho.">
                        <button class="btn btn-outline-danger" type="submit">Giao thất bại / Hoàn hàng</button>
                    </form>
                </c:when>
            </c:choose>
            <a href="${pageContext.request.contextPath}/admin/orders" class="btn btn-outline-secondary"><i class="fas fa-arrow-left me-1"></i>Quay lại</a>
        </div>
    </div>

    <c:if test="${not empty paymentNotice}">
        <div class="alert ${paymentNoticeError ? 'alert-danger' : 'alert-info'} alert-dismissible fade show"><c:out value="${paymentNotice}"/><button type="button" class="btn-close" data-bs-dismiss="alert"></button></div>
    </c:if>
    <c:if test="${not empty sessionScope.message}">
        <div class="alert alert-success alert-dismissible fade show"><c:out value="${sessionScope.message}"/><button type="button" class="btn-close" data-bs-dismiss="alert"></button></div>
        <c:remove var="message" scope="session"/>
    </c:if>
    <c:if test="${not empty sessionScope.error}">
        <div class="alert alert-danger alert-dismissible fade show"><c:out value="${sessionScope.error}"/><button type="button" class="btn-close" data-bs-dismiss="alert"></button></div>
        <c:remove var="error" scope="session"/>
    </c:if>

    <div class="card border-0 shadow-sm rounded-4 mb-3"><div class="card-body p-3">
        <div class="d-flex justify-content-between mb-2">
            <span>Trạng thái: <jsp:include page="/views/components/order_status_badge.jsp"><jsp:param name="status" value="${order.status}"/></jsp:include></span>
            <span class="text-muted small"><fmt:formatDate value="${order.createdAt}" pattern="dd/MM/yyyy HH:mm"/></span>
        </div>
        <div><strong>Khách hàng:</strong> <c:out value="${order.customerName}"/></div>
        <div><strong>Người nhận:</strong> <c:out value="${order.recipient}"/> - <c:out value="${order.phone}"/></div>
        <div><strong>${order.storePickup ? 'Hình thức nhận' : 'Địa chỉ'}:</strong> <c:out value="${order.address}"/></div>
        <c:if test="${not empty order.trackingCode}"><div><strong>Mã vận đơn:</strong> <c:out value="${order.trackingCode}"/></div></c:if>
        <c:if test="${not empty order.note}"><div><strong>Ghi chú:</strong> <c:out value="${order.note}"/></div></c:if>
        <c:if test="${not empty order.cancelReason}"><div class="text-danger"><strong>Lý do hủy:</strong> <c:out value="${order.cancelReason}"/></div></c:if>
        <div><strong>Thanh toán:</strong>
            <c:choose>
                <c:when test="${payMethod == 'PAYOS' && payStatus == 'PAID'}"><span class="badge bg-success">PayOS - đã thanh toán</span></c:when>
                <c:when test="${payMethod == 'PAYOS'}"><span class="badge bg-warning text-dark">PayOS - chưa thanh toán</span></c:when>
                <c:otherwise>Khi nhận hàng (COD)</c:otherwise>
            </c:choose>
        </div>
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
    </div></div>

    <c:if test="${order.cancelRequestStatus == 'PENDING' || order.cancelRequestStatus == 'REFUND_PENDING' || order.cancelRequestStatus == 'REFUNDED' || order.cancelRequestStatus == 'REJECTED'}">
        <div class="card border-0 shadow-sm rounded-4 mb-3"><div class="card-body p-3">
            <h5 class="fw-bold mb-2"><i class="fas fa-rotate-left text-primary me-2"></i>Yêu cầu hủy đơn / hoàn tiền</h5>
            <div class="small mb-2">Trạng thái: <strong><c:out value="${order.cancelRequestStatus}"/></strong></div>
            <div class="small mb-2">Lý do khách hàng: <c:out value="${order.cancelRequestReason}"/></div>
            <c:if test="${order.cancelRequestStatus == 'PENDING'}">
                <div class="d-flex flex-wrap gap-2">
                    <form method="POST" action="${pageContext.request.contextPath}/admin/order" data-gz-confirm="Duyệt hủy đơn, giải phóng tồn kho và chuyển khoản sang chờ hoàn tiền?"><input type="hidden" name="id" value="${order.orderId}"><input type="hidden" name="action" value="approveCancelRequest"><button class="btn btn-primary" type="submit">Duyệt hủy đơn</button></form>
                    <form method="POST" action="${pageContext.request.contextPath}/admin/order" class="d-flex gap-2"><input type="hidden" name="id" value="${order.orderId}"><input type="hidden" name="action" value="rejectCancelRequest"><input class="form-control" name="reason" minlength="5" required placeholder="Lý do từ chối"><button class="btn btn-outline-danger" type="submit">Từ chối</button></form>
                </div>
            </c:if>
            <c:if test="${order.cancelRequestStatus == 'REFUND_PENDING'}">
                <div class="alert alert-warning small">Đơn đã hủy, hàng đã giải phóng khỏi kho. Chỉ xác nhận sau khi đã thực sự chuyển tiền cho khách.</div>
                <form method="POST" action="${pageContext.request.contextPath}/admin/order" class="row g-2 align-items-end" data-gz-confirm="Xác nhận giao dịch chuyển khoản hoàn tiền đã thực hiện thành công?">
                    <input type="hidden" name="id" value="${order.orderId}"><input type="hidden" name="action" value="confirmCancelRefund">
                    <div class="col-md-3"><label class="form-label small">Số tiền đã hoàn (₫)</label><input class="form-control" type="number" name="amount" min="1" step="1" value="${order.finalAmount}" required></div>
                    <div class="col-md-5"><label class="form-label small">Mã giao dịch ngân hàng</label><input class="form-control" name="transaction" maxlength="120" required placeholder="Nhập mã giao dịch hoàn tiền"></div>
                    <div class="col-md-auto"><button class="btn btn-primary" type="submit">Xác nhận đã hoàn tiền</button></div>
                </form>
                <div class="small text-muted mt-2">Số tiền phải đúng số tiền PayOS thực tế đã thu. Không nhập nếu chưa chuyển tiền.</div>
            </c:if>
            <c:if test="${order.cancelRequestStatus == 'REFUNDED'}"><div class="text-success fw-semibold">Đã hoàn <fmt:formatNumber value="${order.cancelRefundAmount}" type="number" maxFractionDigits="0"/> ₫ · Mã giao dịch: <c:out value="${order.cancelRefundTransaction}"/></div></c:if>
            <c:if test="${order.cancelRequestStatus == 'REJECTED'}"><div class="text-danger">Lý do từ chối: <c:out value="${order.cancelRequestRejectReason}"/></div></c:if>
        </div></div>
    </c:if>

    <div class="card border-0 shadow-sm rounded-4 mb-3"><div class="card-body p-3">
        <h5 class="fw-bold mb-3"><i class="fas fa-timeline me-2 text-primary"></i>Tiến trình xử lý đơn hàng</h5>
        <c:choose>
            <c:when test="${empty orderTimeline}"><div class="text-muted small">Chưa có mốc lịch sử được ghi nhận cho đơn cũ này.</div></c:when>
            <c:otherwise>
                <div class="position-relative ps-3 border-start">
                    <c:forEach var="event" items="${orderTimeline}">
                        <div class="position-relative pb-3">
                            <span class="position-absolute bg-primary rounded-circle" style="width:10px;height:10px;left:-22px;top:5px"></span>
                            <div class="small text-muted"><c:out value="${event.createdAt}"/></div>
                            <div class="fw-semibold"><c:out value="${event.event}"/></div>
                            <div class="small">Người thực hiện: <c:out value="${event.actor}"/></div>
                            <c:if test="${not empty event.note}"><div class="small text-muted">Ghi chú: <c:out value="${event.note}"/></div></c:if>
                        </div>
                    </c:forEach>
                </div>
            </c:otherwise>
        </c:choose>
    </div></div>

    <div class="card border-0 shadow-sm rounded-4 mb-3"><div class="card-body p-3">
        <h5 class="fw-bold mb-3">Lịch sử đổi trả / hoàn tiền</h5>
        <c:choose>
            <c:when test="${empty returnRequests}"><div class="text-muted">Đơn hàng chưa có yêu cầu đổi trả.</div></c:when>
            <c:otherwise>
                <c:forEach var="r" items="${returnRequests}">
                    <div class="border rounded-3 p-3 mb-2">
                        <div class="d-flex justify-content-between flex-wrap"><strong><c:out value="${r.partName}"/> × ${r.quantity}</strong>
                            <c:choose>
                                <c:when test="${r.status == 'PENDING'}"><span class="badge bg-warning text-dark">Chờ duyệt</span></c:when>
                                <c:when test="${r.status == 'APPROVED'}"><span class="badge bg-info text-dark">Đã duyệt - chờ nhận hàng</span></c:when>
                                <c:when test="${r.status == 'RECEIVED'}"><span class="badge bg-primary">Đã nhận hàng - chờ xử lý</span></c:when>
                                <c:when test="${r.status == 'EXCHANGED'}"><span class="badge bg-success">Đã đổi hàng</span></c:when>
                                <c:when test="${r.status == 'REFUNDED'}"><span class="badge bg-success">Đã hoàn tiền</span></c:when>
                                <c:when test="${r.status == 'REJECTED'}"><span class="badge bg-danger">Từ chối</span></c:when>
                            </c:choose>
                        </div>
                        <div class="small text-primary fw-semibold">Khách mong muốn:
                            <c:choose><c:when test="${r.requestedResolution == 'EXCHANGE'}">Đổi hàng mới cùng mã</c:when><c:otherwise>Hoàn tiền</c:otherwise></c:choose>
                        </div>
                        <div class="small text-muted">Lý do: <c:out value="${r.reason}"/></div>
                        <c:if test="${not empty r.returnedCondition}"><div class="small">Tình trạng hàng nhận: <c:out value="${r.returnedCondition}"/></div></c:if>
                        <c:if test="${r.status == 'REFUNDED'}">
                            <div class="text-success fw-semibold">Đã hoàn: <fmt:formatNumber value="${r.refundAmount}" type="number" maxFractionDigits="0"/> ₫</div>
                            <div class="small">Phương thức: <c:out value="${r.refundMethod}"/></div>
                            <c:if test="${not empty r.refundTransactionCode}"><div class="small">Mã giao dịch: <c:out value="${r.refundTransactionCode}"/></div></c:if>
                            <div class="small text-muted"><fmt:formatDate value="${r.refundedAt}" pattern="dd/MM/yyyy HH:mm"/></div>
                        </c:if>
                        <c:if test="${r.status == 'REJECTED'}"><div class="text-danger small">Lý do từ chối: <c:out value="${r.rejectionReason}"/></div></c:if>
                    </div>
                </c:forEach>
            </c:otherwise>
        </c:choose>
    </div></div>

    <div class="card border-0 shadow-sm rounded-4"><div class="card-body p-3">
        <h5 class="fw-bold mb-3">Sản phẩm khách đặt</h5>
        <div class="table-responsive">
            <table class="table align-middle mb-2 gz-table-row-auto">
                <thead class="table-light"><tr><th>Sản phẩm</th><th>Số Serial (S/N)</th><th class="text-end">Đơn giá</th><th class="text-center">SL</th><th class="text-end">Thành tiền</th></tr></thead>
                <tbody>
                    <c:forEach var="l" items="${lines}">
                        <tr>
                            <td><c:out value="${l.partName}"/></td>
                            <td class="gz-order-sn-cell"><c:choose>
                                <c:when test="${not empty l.serialNumber}">
                                    <div class="gz-order-sn-list">
                                        <c:forEach var="sn" items="${fn:split(l.serialNumber, ',')}">
                                            <code class="gz-order-sn"><c:out value="${fn:trim(sn)}"/></code>
                                        </c:forEach>
                                    </div>
                                </c:when>
                                <c:otherwise><span class="text-muted fst-italic">Chưa xuất kho</span></c:otherwise>
                            </c:choose>
                            <c:if test="${order.status == 'CONFIRMED' || order.status == 'ASSEMBLING' || order.status == 'SHIPPING'}">
                                <a class="gz-order-sn-edit small" data-bs-toggle="collapse" href="#editSn${l.orderItemId}" role="button"><i class="fas fa-pen"></i> Sửa</a>
                                <div class="collapse mt-2" id="editSn${l.orderItemId}">
                                    <form action="${pageContext.request.contextPath}/admin/order" method="POST" class="m-0" data-gz-confirm="Xác nhận cập nhật Serial cho dòng linh kiện này?">
                                        <input type="hidden" name="id" value="${order.orderId}">
                                        <input type="hidden" name="action" value="editSerial">
                                        <input type="hidden" name="orderItemId" value="${l.orderItemId}">
                                        <textarea name="serials" rows="${l.quantity > 4 ? 4 : l.quantity}" class="form-control form-control-sm" required
                                                  placeholder="Nhập đúng ${l.quantity} mã, cách nhau bằng dấu phẩy hoặc xuống dòng"><c:out value="${l.serialNumber}"/></textarea>
                                        <div class="small text-muted my-1">Chỉ nhận serial còn trong kho (IN_STOCK) của đúng linh kiện này.
                                            <a href="${pageContext.request.contextPath}/admin/part-serials?partId=${l.partId}" target="_blank">Xem Serial trong kho</a></div>
                                        <button type="submit" class="btn btn-sm btn-primary">Lưu serial</button>
                                    </form>
                                </div>
                            </c:if></td>
                            <td class="text-end"><fmt:formatNumber value="${l.unitPrice}" type="number" maxFractionDigits="0"/> ₫</td>
                            <td class="text-center">${l.quantity}</td>
                            <td class="text-end"><fmt:formatNumber value="${l.lineTotal}" type="number" maxFractionDigits="0"/> ₫</td>
                        </tr>
                    </c:forEach>
                </tbody>
            </table>
        </div>
        <div class="text-end">
            <div>Tạm tính: <fmt:formatNumber value="${order.total}" type="number" maxFractionDigits="0"/> ₫</div>
            <c:if test="${order.discount > 0}"><div>Giảm giá: -<fmt:formatNumber value="${order.discount}" type="number" maxFractionDigits="0"/> ₫</div></c:if>
            <div>Phí vận chuyển: <fmt:formatNumber value="${order.fee}" type="number" maxFractionDigits="0"/> ₫</div>
            <div class="fw-bold text-danger fs-5">Tổng cộng: <fmt:formatNumber value="${order.finalAmount}" type="number" maxFractionDigits="0"/> ₫</div>
        </div>
    </div></div>
</div>

<jsp:include page="/views/components/footer.jsp" />
