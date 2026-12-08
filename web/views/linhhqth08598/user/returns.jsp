<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@ taglib uri="jakarta.tags.core" prefix="c" %>
<%@ taglib uri="jakarta.tags.fmt" prefix="fmt" %>

<jsp:include page="/views/components/header.jsp" />

<jsp:include page="/views/components/sidebar.jsp" />
    <div class="d-flex justify-content-between align-items-center mb-4">
        <h3 class="fw-bold mb-0"><i class="fas fa-exchange-alt text-danger me-2"></i>Yêu cầu đổi trả</h3>
        <a href="${pageContext.request.contextPath}/user/order-history" class="btn btn-outline-secondary">
            <i class="fas fa-history me-1"></i> Lịch sử mua hàng
        </a>
    </div>

    <c:if test="${not empty sessionScope.message}">
        <div class="alert alert-success alert-dismissible fade show" role="alert">
            <i class="fas fa-check-circle me-1"></i> ${sessionScope.message}
            <button type="button" class="btn-close" data-bs-dismiss="alert" aria-label="Close"></button>
        </div>
        <c:remove var="message" scope="session"/>
    </c:if>
    <c:if test="${not empty sessionScope.error}">
        <div class="alert alert-danger alert-dismissible fade show" role="alert">
            <i class="fas fa-exclamation-circle me-1"></i> ${sessionScope.error}
            <button type="button" class="btn-close" data-bs-dismiss="alert" aria-label="Close"></button>
        </div>
        <c:remove var="error" scope="session"/>
    </c:if>

    <div class="alert alert-info small mb-4">
        <h6 class="fw-bold mb-2"><i class="fas fa-info-circle me-1"></i>Chính sách đổi trả &amp; hoàn tiền</h6>
        <ul class="mb-0 ps-3">
            <li>Phụ kiện giá trị thấp dưới 100.000đ bị lỗi nhà sản xuất hoặc giao sai có thể được xem xét gửi bù/hoàn tiền không cần thu hồi, sau khi CSKH xác minh ảnh hoặc video chứng minh.</li>
            <li>Linh kiện PC và thiết bị giá trị cao cần thu hồi để kiểm tra tình trạng, tem và serial trước khi đổi mới hoặc hoàn tiền.</li>
            <li>Vui lòng giữ nguyên tem/serial và cung cấp video mở hộp liền mạch khi cần chứng minh giao thiếu hoặc hư hỏng do vận chuyển.</li>
            <li>Trường hợp đổi ý, mua nhầm thông số nhưng sản phẩm không lỗi chỉ được xem xét khi còn nguyên seal/chưa sử dụng; khách hàng có thể phải chịu phí vận chuyển hoặc phí xử lý.</li>
        </ul>
        <div class="mt-2">Việc miễn thu hồi không tự động áp dụng; cửa hàng sẽ xác minh bằng chứng và thông báo phương án xử lý cho từng yêu cầu.</div>
    </div>

    <c:choose>
        <c:when test="${empty returnsList}">
            <div class="text-center py-5 bg-white rounded-4 shadow-sm">
                <img src="https://cdn-icons-png.flaticon.com/512/11329/11329060.png" alt="Empty" style="width: 120px; opacity: 0.5;" class="mb-3">
                <h5 class="text-muted">Bạn chưa có yêu cầu đổi trả nào.</h5>
                <p class="text-muted mb-4">Nếu sản phẩm gặp lỗi, hãy tạo yêu cầu đổi trả tại đây.</p>
            </div>
        </c:when>
        <c:otherwise>
            <div class="row">
                <c:forEach var="item" items="${returnsList}">
                    <div class="col-md-6 mb-4">
                        <div class="card shadow-sm border-0 rounded-4 h-100">
                            <div class="card-body p-4">
                                <div class="d-flex justify-content-between align-items-start mb-3">
                                    <h6 class="fw-bold text-dark mb-0">Mã đơn: #${item.orderId}</h6>
                                    <c:choose>
                                        <c:when test="${item.status == 'PENDING'}"><span class="badge bg-warning text-dark">Chờ duyệt</span></c:when>
                                        <c:when test="${item.status == 'APPROVED'}"><span class="badge bg-primary">Đã duyệt</span></c:when>
                                        <c:when test="${item.status == 'RECEIVED'}"><span class="badge bg-info text-dark">Đã nhận hàng - chờ xử lý</span></c:when>
                                        <c:when test="${item.status == 'REJECTED'}"><span class="badge bg-danger">Từ chối</span></c:when>
                                        <c:when test="${item.status == 'REFUNDED'}"><span class="badge bg-success">Đã hoàn tiền</span></c:when>
                                        <c:when test="${item.status == 'EXCHANGED'}"><span class="badge bg-primary">Đã đổi hàng</span></c:when>
                                        <c:otherwise><span class="badge bg-secondary">${item.status}</span></c:otherwise>
                                    </c:choose>
                                </div>
                                <p class="mb-1"><span class="text-muted">Linh kiện:</span> <c:out value='${item.partName}'/></p>
                                <p class="mb-1"><span class="text-muted">Số lượng:</span> ${item.quantity}</p>
                                <p class="mb-1"><span class="text-muted">Phương án mong muốn:</span>
                                    <c:choose><c:when test="${item.requestedResolution == 'EXCHANGE'}"><span class="text-primary fw-semibold">Đổi hàng mới cùng mã</span></c:when><c:otherwise><span class="text-success fw-semibold">Hoàn tiền</span></c:otherwise></c:choose>
                                </p>
                                <p class="mb-1"><span class="text-muted">Lý do:</span> <c:out value='${item.reason}'/></p>
                                <c:if test="${item.status == 'REJECTED' && not empty item.rejectionReason}">
                                    <p class="mb-1 text-danger"><span class="text-muted">Lý do từ chối:</span> <c:out value='${item.rejectionReason}'/></p>
                                </c:if>
                                <c:if test="${not empty item.receivedAt}">
                                    <p class="mb-1"><span class="text-muted">Cửa hàng nhận hàng:</span> <fmt:formatDate value="${item.receivedAt}" pattern="dd/MM/yyyy HH:mm"/></p>
                                </c:if>
                                <c:if test="${item.status == 'EXCHANGED'}">
                                    <div class="alert alert-info py-2 px-3 mb-2 small">
                                        <strong>Đã đổi mới sản phẩm cùng mã.</strong>
                                        <c:if test="${not empty item.exchangeSerialNumber}">
                                            <div>Serial mới:
                                                <c:forTokens items="${item.exchangeSerialNumber}" delims="," var="newSerial">
                                                    <a href="${pageContext.request.contextPath}/warranty?serial=${newSerial}" class="badge bg-light text-primary border text-decoration-none me-1"><c:out value="${newSerial}"/> · Bảo hành</a>
                                                </c:forTokens>
                                            </div>
                                        </c:if>
                                        <div>Thời gian: <fmt:formatDate value="${item.exchangedAt}" pattern="dd/MM/yyyy HH:mm"/></div>
                                    </div>
                                </c:if>
                                <c:if test="${item.status == 'REFUNDED'}">
                                    <div class="alert alert-success py-2 px-3 mb-2 small">
                                        <div><strong>Đã hoàn: <fmt:formatNumber value="${item.refundAmount}" pattern="#,##0"/> ₫</strong> (<c:out value='${item.refundMethod}'/>)</div>
                                        <c:if test="${not empty item.refundTransactionCode}"><div>Mã giao dịch: <c:out value='${item.refundTransactionCode}'/></div></c:if>
                                        <div>Thời gian: <fmt:formatDate value="${item.refundedAt}" pattern="dd/MM/yyyy HH:mm"/></div>
                                    </div>
                                </c:if>
                                <p class="text-muted fst-italic" style="font-size: 13px;">
                                    <i class="far fa-clock me-1"></i> Ngày gửi: <fmt:formatDate value="${item.createdAt}" pattern="dd/MM/yyyy HH:mm"/>
                                </p>
                            </div>
                        </div>
                    </div>
                </c:forEach>
            </div>
        </c:otherwise>
    </c:choose>


<jsp:include page="/views/components/footer.jsp" />