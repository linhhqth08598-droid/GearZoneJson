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

    <section class="card border rounded-3 mb-4 gz-return-policy">
      <div class="card-body p-3">
        <h6 class="fw-bold mb-3"><i class="fas fa-info-circle text-primary me-2"></i>Chính sách đổi trả &amp; hoàn tiền</h6>
        <div class="gz-return-grid">
  <div class="col-md-4"><div class="h-100 border rounded-3 p-3"><span class="badge bg-primary mb-2">B&#432;&#7899;c 1</span><h6 class="fw-bold">Ti&#7871;p nh&#7853;n &amp; ki&#7875;m tra</h6><p class="small mb-0">G&#7917;i y&#234;u c&#7847;u k&#232;m m&#227; &#273;&#417;n, l&#253; do v&#224; &#7843;nh/video. Linh ki&#7879;n gi&#225; tr&#7883; cao c&#243; th&#7875; &#273;&#432;&#7907;c thu h&#7891;i &#273;&#7875; ki&#7875;m tra t&#236;nh tr&#7841;ng, tem v&#224; serial.</p></div></div>
  <div class="col-md-4"><div class="h-100 border rounded-3 p-3"><span class="badge bg-success mb-2">B&#432;&#7899;c 2</span><h6 class="fw-bold">&#272;&#7893;i m&#7899;i ho&#7863;c ho&#224;n ti&#7873;n</h6><p class="small mb-0">N&#7871;u &#273;&#7911; &#273;i&#7873;u ki&#7879;n, c&#7917;a h&#224;ng x&#225;c nh&#7853;n ph&#432;&#417;ng &#225;n &#273;&#7893;i s&#7843;n ph&#7849;m c&#249;ng m&#227; ho&#7863;c ho&#224;n ti&#7873;n theo k&#7871;t qu&#7843; ki&#7875;m tra v&#224; tr&#7841;ng th&#225;i thanh to&#225;n.</p></div></div>
  <div class="col-md-4"><div class="h-100 border rounded-3 p-3"><span class="badge bg-warning text-dark mb-2">B&#432;&#7899;c 3</span><h6 class="fw-bold">&#272;i&#7873;u ki&#7879;n &#225;p d&#7909;ng</h6><p class="small mb-0">Gi&#7919; tem/serial v&#224; ph&#7909; ki&#7879;n. Tr&#432;&#7901;ng h&#7907;p &#273;&#7893;i &#253; ho&#7863;c mua nh&#7847;m ch&#7881; &#273;&#432;&#7907;c xem x&#233;t khi c&#242;n nguy&#234;n seal/ch&#432;a s&#7917; d&#7909;ng; c&#243; th&#7875; ph&#225;t sinh ph&#237; v&#7853;n chuy&#7875;n/x&#7917; l&#253;.</p></div></div>
  <div class="gz-return-policy-card"><div class="h-100 border rounded-3 p-3"><span class="badge bg-info text-dark mb-2">B&#432;&#7899;c 4</span><h6 class="fw-bold">Theo d&#245;i ti&#7871;n tr&#236;nh</h6><p class="small mb-0">Theo d&#245;i tr&#7841;ng th&#225;i ti&#7871;p nh&#7853;n, ki&#7875;m tra, &#273;&#7893;i m&#7899;i ho&#7863;c ho&#224;n ti&#7873;n ngay trong danh s&#225;ch y&#234;u c&#7847;u &#273;&#7893;i tr&#7843;.</p></div></div>
</div><p class="small text-muted mt-3 mb-0">Phụ kiện giá trị thấp dưới 100.000đ bị lỗi nhà sản xuất hoặc giao sai có thể được xem xét gửi bù/hoàn tiền không cần thu hồi sau khi CSKH xác minh bằng chứng. Miễn thu hồi không tự động áp dụng.</p>
<div class="gz-return-details mt-3"><h6 class="fw-bold">Điều kiện và cách xử lý</h6><ul class="small mb-2">
<li><strong>Phạm vi:</strong> linh kiện/phụ kiện có trong đơn GearZone đã giao và khách đã xác nhận nhận hàng; áp dụng khi giao sai, thiếu, hư hỏng khi vận chuyển hoặc phát sinh lỗi cần GearZone kiểm tra.</li>
<li><strong>Thời hạn:</strong> gửi yêu cầu trong vòng <strong>07 ngày kể từ ngày nhận hàng</strong>. Hệ thống chỉ tiếp nhận đơn ở trạng thái đã hoàn tất và có ngày nhận hàng hợp lệ.</li>
<li><strong>Đổi mới:</strong> áp dụng khi kiểm tra xác nhận lỗi thuộc trách nhiệm nhà sản xuất/nhà bán hoặc giao sai; đổi cùng mã sản phẩm khi còn hàng khả dụng. Nếu không đủ hàng đổi, CSKH trao đổi phương án xử lý tiếp theo.</li>
<li><strong>Hoàn tiền:</strong> thực hiện sau khi cửa hàng nhận và kiểm tra hàng hoàn trả. Số tiền tối đa căn cứ số lượng được chấp nhận và giá trị thực trả sau khi phân bổ giảm giá của đơn; không vượt số tiền khách đã thanh toán.</li>
<li><strong>Tình trạng linh kiện:</strong> cung cấp đúng Serial đã bán; giữ tem/Serial đọc được, hộp và phụ kiện đi kèm. Hàng muốn nhập lại kho phải còn nguyên seal, đủ phụ kiện, không trầy xước/hư hỏng, không móp méo, cháy nổ hoặc vào nước. Hàng không đạt điều kiện nhập lại kho được phân loại xử lý riêng sau kiểm tra.</li>
</ul><p class="small text-muted mb-0"><strong>Lưu ý:</strong> quy trình hiện hành không áp dụng bảng khấu hao hoàn tiền theo tháng. Mức hoàn được tính theo giá trị thực trả và số lượng hợp lệ; không tự trừ tỷ lệ khấu hao ngoài quy tắc này. Phí vận chuyển/xử lý (nếu có) cần được thông báo và xác nhận trước khi thực hiện.</p></div>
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
<jsp:include page="/views/components/footer.jsp" />
