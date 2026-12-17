<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@ taglib uri="jakarta.tags.core" prefix="c" %>
<%@ taglib uri="jakarta.tags.fmt" prefix="fmt" %>
<jsp:include page="/views/components/header.jsp" />
<jsp:include page="/views/components/sidebar.jsp" />
<div class="container gz-page-frame py-4">
  <div class="d-flex flex-wrap justify-content-between align-items-center gap-2 mb-3">
    <div><h3 class="fw-bold mb-1">Kho Voucher</h3><div class="text-muted small">Quản lý Voucher đã được cấp vào tài khoản. Voucher chiến dịch chỉ nhận qua Link riêng hoặc mã QR.</div></div>
    <a class="btn btn-outline-secondary" href="${pageContext.request.contextPath}/home">Tiếp tục mua sắm</a>
  </div>
  <c:if test="${not empty sessionScope.message}"><div class="alert alert-success"><c:out value="${sessionScope.message}"/></div><c:remove var="message" scope="session"/></c:if>
  <c:if test="${not empty sessionScope.error}"><div class="alert alert-danger"><c:out value="${sessionScope.error}"/></div><c:remove var="error" scope="session"/></c:if>
  <c:if test="${not empty campaigns}">
  <section class="mb-4">
    <h5 class="fw-bold mb-3">Voucher có thể nhận</h5>
    <div class="row g-3">
      <c:forEach var="v" items="${campaigns}">
        <div class="col-md-6 col-xl-4" id="campaign-${v.code}"><div class="card h-100 border-0 shadow-sm rounded-4"><div class="card-body">
          <div class="d-flex justify-content-between gap-2"><strong><c:out value="${v.name}"/></strong><span class="badge bg-primary">Có thể nhận</span></div>
          <div class="display-6 fw-bold my-2"><c:choose><c:when test="${v.type == 'PERCENT'}"><fmt:formatNumber value="${v.value}" maxFractionDigits="2"/>%</c:when><c:when test="${v.type == 'FREE_SHIP'}">Mi&#7877;n ph&#237; v&#7853;n chuy&#7875;n (m&#227; c&#361;)</c:when><c:otherwise><fmt:formatNumber value="${v.value}" maxFractionDigits="0"/> &#8363;</c:otherwise></c:choose></div>
          <div class="small text-muted mb-2">Áp dụng: <c:out value="${v.scope}"/> · Đơn tối thiểu <fmt:formatNumber value="${v.minOrder}" maxFractionDigits="0"/> ₫</div>
          <div class="small text-muted mb-3">&#272;&#227; ph&#225;t h&#224;nh: ${v.claimedCount}<c:if test="${v.claimLimit > 0}"> / ${v.claimLimit}</c:if><c:if test="${v.perUserLimit > 0}"> &middot; B&#7841;n &#273;&#227; nh&#7853;n ${v.myClaimCount}/${v.perUserLimit}</c:if> &middot; H&#7841;n: <c:out value="${v.endDate}"/></div>
          <form method="post" action="${pageContext.request.contextPath}/vouchers"><input type="hidden" name="campaignCode" value="${v.code}"><button class="btn btn-primary w-100" <c:if test="${not v.canClaim}">disabled</c:if>><c:choose><c:when test="${v.canClaim}">Nh&#7853;n voucher</c:when><c:otherwise>&#272;&#227; nh&#7853;n &#273;&#7911; l&#432;&#7907;t</c:otherwise></c:choose></button></form>
        </div></div></div>
      </c:forEach>
      <c:if test="${empty campaigns}"><div class="col-12"><div class="text-center text-muted border rounded-4 p-4">Hiện chưa có chiến dịch voucher nào đang mở nhận.</div></div></c:if>
    </div>
  </section>
  </c:if>
  <section>
    <h5 class="fw-bold mb-3">Voucher của tôi</h5>
    <div class="table-responsive bg-white rounded-4 shadow-sm"><table class="table align-middle mb-0">
      <thead><tr><th>Voucher</th><th>Mã sử dụng tại thanh toán</th><th>Nguồn cấp</th><th>Ngày nhận</th><th>Trạng thái</th></tr></thead>
      <tbody>
        <c:forEach var="v" items="${myVouchers}"><tr>
          <td><strong><c:out value="${v.name}"/></strong></td>
          <td><div class="small text-muted mb-1">M&#227; g&#7889;c: <code><c:out value="${v.campaignCode}"/></code></div><code><c:out value="${v.code}"/></code> <button type="button" class="btn btn-sm btn-outline-secondary" onclick="navigator.clipboard.writeText(this.previousElementSibling.textContent)">Sao chép</button></td>
          <td><c:out value="${v.source}"/></td><td><c:out value="${v.issuedAt}"/></td>
          <td><c:choose><c:when test="${v.status == 'AVAILABLE'}"><span class="badge bg-success">Chưa sử dụng</span></c:when><c:when test="${v.status == 'USED'}"><span class="badge bg-secondary">Đã sử dụng</span></c:when><c:otherwise><span class="badge bg-warning text-dark"><c:out value="${v.status}"/></span></c:otherwise></c:choose></td>
        </tr></c:forEach>
        <c:if test="${empty myVouchers}"><tr><td colspan="5" class="text-center text-muted py-4">Bạn chưa nhận voucher nào.</td></tr></c:if>
      </tbody>
    </table></div>
    <p class="small text-muted mt-2">Khi thanh toán, nhập mã voucher này vào ô Mã giảm giá. Voucher chỉ dùng được bởi đúng tài khoản đã nhận.</p>
  </section>
</div>
<jsp:include page="/views/components/footer.jsp" />
