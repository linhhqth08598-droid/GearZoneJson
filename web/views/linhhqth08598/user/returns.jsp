<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@ taglib uri="jakarta.tags.core" prefix="c" %>
<%@ taglib uri="jakarta.tags.fmt" prefix="fmt" %>

<jsp:include page="/views/components/header.jsp" />

<jsp:include page="/views/components/sidebar.jsp" />
<div class="gz-page-frame gz-page-auto">
    <div class="d-flex justify-content-between align-items-center mb-4 gz-page-header">
        <h3 class="gz-page-title fw-bold mb-0"><i class="fas fa-exchange-alt text-danger me-2"></i>Yêu cầu đổi trả</h3>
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

    <section class="gz-rp mb-4" aria-labelledby="gzRpTitle">
        <div class="gz-rp-hero">
            <span class="gz-rp-hero-icon"><i class="fas fa-shield-alt"></i></span>
            <div class="gz-rp-hero-text">
                <h2 id="gzRpTitle" class="gz-rp-title">Mua yên tâm – đổi trả minh bạch</h2>
                <p class="gz-rp-sub">Sản phẩm gặp sự cố? Gửi yêu cầu trong vòng 7 ngày, GearZone kiểm tra và xử lý rõ ràng từng bước, bạn theo dõi được ngay tại trang này.</p>
            </div>
            <ul class="gz-rp-chips">
                <li><i class="fas fa-calendar-check"></i>7 ngày kể từ ngày nhận hàng</li>
                <li><i class="fas fa-sync-alt"></i>Đổi mới cùng mã sản phẩm</li>
                <li><i class="fas fa-wallet"></i>Hoàn tiền theo giá thực trả</li>
            </ul>
        </div>

        <ol class="gz-rp-steps">
            <li class="gz-rp-step gz-rp-step-1">
                <span class="gz-rp-num">1</span>
                <h3><i class="fas fa-paper-plane"></i>Gửi yêu cầu</h3>
                <p>Gửi kèm mã đơn, lý do và ảnh/video. Linh kiện giá trị cao có thể được thu hồi để kiểm tra tình trạng, tem và serial.</p>
            </li>
            <li class="gz-rp-step gz-rp-step-2">
                <span class="gz-rp-num">2</span>
                <h3><i class="fas fa-search"></i>Kiểm tra &amp; xác nhận</h3>
                <p>Nếu đủ điều kiện, cửa hàng xác nhận đổi sản phẩm cùng mã hoặc hoàn tiền theo kết quả kiểm tra và trạng thái thanh toán.</p>
            </li>
            <li class="gz-rp-step gz-rp-step-3">
                <span class="gz-rp-num">3</span>
                <h3><i class="fas fa-box-open"></i>Giữ nguyên tem, phụ kiện</h3>
                <p>Giữ tem/serial và phụ kiện. Trường hợp đổi ý hoặc mua nhầm chỉ được xem xét khi còn nguyên seal, chưa sử dụng; có thể phát sinh phí vận chuyển/xử lý.</p>
            </li>
            <li class="gz-rp-step gz-rp-step-4">
                <span class="gz-rp-num">4</span>
                <h3><i class="fas fa-route"></i>Theo dõi tiến trình</h3>
                <p>Xem trạng thái tiếp nhận, kiểm tra, đổi mới hoặc hoàn tiền ngay trong danh sách yêu cầu bên dưới.</p>
            </li>
        </ol>

        <div class="gz-rp-more">
            <div class="gz-rp-more-title"><i class="fas fa-circle-question"></i>Bạn cần biết thêm?</div>
            <details class="gz-rp-item">
                <summary>Trường hợp nào được đổi trả?</summary>
                <div>Linh kiện/phụ kiện có trong đơn GearZone đã giao và bạn đã xác nhận nhận hàng, khi giao sai, thiếu, hư hỏng lúc vận chuyển hoặc phát sinh lỗi cần GearZone kiểm tra.</div>
            </details>
            <details class="gz-rp-item">
                <summary>Gửi yêu cầu trong bao lâu?</summary>
                <div>Trong vòng <strong>07 ngày kể từ ngày nhận hàng</strong>. Hệ thống chỉ tiếp nhận đơn ở trạng thái đã hoàn tất và có ngày nhận hàng hợp lệ.</div>
            </details>
            <details class="gz-rp-item">
                <summary>Khi nào được đổi sản phẩm mới?</summary>
                <div>Khi kiểm tra xác nhận lỗi thuộc trách nhiệm nhà sản xuất/nhà bán hoặc giao sai, GearZone đổi cùng mã sản phẩm nếu còn hàng khả dụng. Nếu không đủ hàng đổi, CSKH sẽ trao đổi phương án xử lý tiếp theo.</div>
            </details>
            <details class="gz-rp-item">
                <summary>Tiền được hoàn như thế nào?</summary>
                <div>Hoàn tiền thực hiện sau khi cửa hàng nhận và kiểm tra hàng hoàn trả. Số tiền tối đa căn cứ số lượng được chấp nhận và giá trị thực trả sau khi phân bổ giảm giá của đơn, không vượt số tiền bạn đã thanh toán.</div>
            </details>
            <details class="gz-rp-item">
                <summary>Hàng cần ở tình trạng nào?</summary>
                <div>Cung cấp đúng Serial đã bán; giữ tem/Serial đọc được, hộp và phụ kiện đi kèm. Hàng muốn nhập lại kho phải còn nguyên seal, đủ phụ kiện, không trầy xước/hư hỏng, không móp méo, cháy nổ hoặc vào nước. Hàng không đạt điều kiện nhập lại kho sẽ được phân loại xử lý riêng sau kiểm tra.</div>
            </details>
            <p class="gz-rp-note"><i class="fas fa-lightbulb"></i><span><strong>Lưu ý:</strong> phụ kiện giá trị thấp dưới 100.000đ bị lỗi nhà sản xuất hoặc giao sai có thể được xem xét gửi bù/hoàn tiền không cần thu hồi sau khi CSKH xác minh bằng chứng (miễn thu hồi không tự động áp dụng). Quy trình hiện hành không áp dụng bảng khấu hao hoàn tiền theo tháng; mức hoàn tính theo giá trị thực trả và số lượng hợp lệ. Phí vận chuyển/xử lý (nếu có) sẽ được thông báo và xác nhận trước khi thực hiện.</span></p>
        </div>
    </section>

    <c:choose>
        <c:when test="${empty returnsList}">
            <div class="text-center py-5 bg-white rounded-4 shadow-sm">
                <img src="https://cdn-icons-png.flaticon.com/512/11329/11329060.png" alt="Empty" style="width: 120px; opacity: 0.5;" class="mb-3">
                <h5 class="text-muted">Bạn chưa có yêu cầu đổi trả nào.</h5>
                <p class="text-muted mb-4">Nếu sản phẩm gặp lỗi, hãy tạo yêu cầu đổi trả tại đây.</p>
            </div>
        </c:when>
        <c:otherwise>
            <div class="gz-return-grid">
                <c:forEach var="item" items="${returnsList}">
                    <div class="gz-return-item">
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


<style>
.gz-return-grid{display:grid;grid-template-columns:repeat(4,minmax(0,1fr));gap:9px;align-items:stretch}
.gz-return-grid>.col-md-4,.gz-return-grid>.gz-return-policy-card{width:auto;max-width:none;min-width:0;padding:0;margin:0}
.gz-return-policy .card-body{padding:12px!important}.gz-return-policy .gz-return-grid .border{padding:10px!important;min-height:132px}
.gz-return-policy .badge{font-size:.68rem;padding:.3rem .48rem;margin-bottom:.35rem!important}
.gz-return-policy h6{font-size:.88rem;line-height:1.25;margin-bottom:.35rem!important}
.gz-return-policy p{font-size:.76rem;line-height:1.38;color:#475569}
.gz-return-policy>.card-body>h6{margin-bottom:10px!important}
.gz-return-details{border-top:1px solid #e2e8f0;padding-top:12px}.gz-return-details li{margin-bottom:5px;line-height:1.45}.gz-return-policy-card,.gz-return-item{min-width:0}.gz-return-item .card-body{padding:1rem!important}.gz-return-item p{margin-bottom:.45rem}
@media(max-width:1100px){.gz-return-grid{grid-template-columns:repeat(2,minmax(0,1fr))}}
@media(max-width:600px){.gz-return-grid{grid-template-columns:1fr}.gz-return-policy .gz-return-grid .border{min-height:0}}
</style>
</div><%-- /gz-page-frame --%>
<jsp:include page="/views/components/footer.jsp" />
