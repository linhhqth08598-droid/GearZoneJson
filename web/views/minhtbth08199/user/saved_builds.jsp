<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@taglib prefix="c" uri="jakarta.tags.core"%>
<%@taglib prefix="fmt" uri="jakarta.tags.fmt"%>
<jsp:include page="/views/components/header.jsp"/>
<jsp:include page="/views/components/sidebar.jsp"/>
<div class="gz-page-frame gz-page-auto">

<div class="container py-4">
    <div class="d-flex justify-content-between align-items-center flex-wrap gap-2 mb-4 gz-page-header">
        <div>
            <h3 class="gz-page-title fw-bold mb-0"><i class="fas ${compareMode ? 'fa-scale-balanced' : 'fa-bookmark'} text-danger me-2"></i><c:choose><c:when test="${compareMode}">Chọn cấu hình để so sánh hiệu năng</c:when><c:otherwise>Cấu hình PC đã lưu</c:otherwise></c:choose></h3>
            <small class="text-muted"><c:choose><c:when test="${compareMode}">Chọn từ 2 đến 3 cấu hình PC của bạn để xem bảng so sánh hiệu năng, giá và FPS.</c:when><c:otherwise>Danh sách cấu hình đã lưu hoặc bản nháp của bạn.</c:otherwise></c:choose></small>
        </div>
        <div class="d-flex gap-2">
            <a href="${pageContext.request.contextPath}/user/pc-build-history" class="btn btn-outline-secondary btn-sm">
                <i class="fas fa-history me-1"></i>Lịch sử cấu hình
            </a>
            <a href="${pageContext.request.contextPath}/build-pc" class="btn btn-danger btn-sm">
                <i class="fas fa-plus me-1"></i>Tạo cấu hình mới
            </a>
        </div>
    </div>

    <c:if test="${not empty sessionScope.error}">
        <div class="alert alert-danger alert-dismissible fade show"><c:out value="${sessionScope.error}"/>
            <button type="button" class="btn-close" data-bs-dismiss="alert"></button></div>
        <c:remove var="error" scope="session"/>
    </c:if>
    <c:choose>
        <c:when test="${empty buildHistoryList}">
            <div class="text-center py-5 bg-white rounded-4 shadow-sm">
                <p class="text-muted mb-3"><c:choose><c:when test="${compareMode}">Bạn chưa có cấu hình PC nào để so sánh. Hãy tạo và lưu ít nhất 2 cấu hình trước nhé.</c:when><c:otherwise>Chưa có cấu hình PC nào trong danh sách.</c:otherwise></c:choose></p>
                <a href="${pageContext.request.contextPath}/build-pc" class="btn btn-danger">Tạo cấu hình ngay</a>
            </div>
        </c:when>
        <c:otherwise>
            <form id="cmpForm" method="get" action="${pageContext.request.contextPath}/user/compare-builds"></form>
            <div class="d-flex align-items-center flex-wrap gap-2 mb-3">
                <button id="cmpBtn" type="submit" form="cmpForm" class="btn btn-danger btn-sm" disabled>
                    <i class="fas fa-scale-balanced me-1"></i><c:choose><c:when test="${compareMode}">So sánh hiệu năng ngay</c:when><c:otherwise>So sánh cấu hình đã chọn</c:otherwise></c:choose>
                </button>
                <small class="text-muted">Tick 2–3 cấu hình để so sánh hiệu năng, giá và FPS.</small>
            </div>
            <div class="row g-3">
                <c:forEach var="b" items="${buildHistoryList}">
                    <div class="${compareMode ? 'col-md-4' : 'col-md-6'}">
                        <div class="card border-0 shadow-sm rounded-4 h-100">
                            <div class="card-body p-4 d-flex flex-column">
                                <div class="d-flex justify-content-between align-items-start gap-2 mb-2">
                                    <h5 class="fw-bold mb-0"><label class="d-flex align-items-center gap-2" style="cursor:pointer">
                                        <input form="cmpForm" class="form-check-input cmp-check mt-0" type="checkbox" name="id" value="${b.buildId}">
                                        <span><c:out value="${b.buildName}"/></span></label></h5>
                                    <c:choose><c:when test="${b.status == 'SAVED'}"><span class="badge bg-success">Đã lưu</span></c:when><c:otherwise><span class="badge bg-warning text-dark">Bản nháp</span></c:otherwise></c:choose>
                                </div>
                                <div class="text-danger fw-bold fs-5 mb-2">
                                    <fmt:formatNumber value="${b.totalPrice}" maxFractionDigits="0" type="number"/> ₫
                                </div>
                                <div class="small text-muted mb-3">
                                    Ngày tạo: <fmt:formatDate value="${b.createdAt}" pattern="dd/MM/yyyy HH:mm"/>
                                </div>
                                <div class="mt-auto d-flex flex-wrap gap-2">
                                    <a href="${pageContext.request.contextPath}/build-pc?buildId=${b.buildId}" class="btn btn-sm btn-outline-primary">Mở trong Build PC</a>
                                    <a href="${pageContext.request.contextPath}/user/pc-build-history" class="btn btn-sm btn-outline-secondary">Quản lý / Chia sẻ</a>
                                </div>
                            </div>
                        </div>
                    </div>
                </c:forEach>
            </div>
        </c:otherwise>
    </c:choose>
</div>

<script>
    (function () {
        const boxes = Array.from(document.querySelectorAll('.cmp-check'));
        const btn = document.getElementById('cmpBtn');
        if (!btn) return;
        function sync() {
            const n = boxes.filter(b => b.checked).length;
            btn.disabled = n < 2 || n > 3;
            boxes.forEach(b => { if (!b.checked) b.disabled = n >= 3; });   // tối đa 3 cấu hình
        }
        boxes.forEach(b => b.addEventListener('change', sync));
        sync();
    })();
</script>
</div><%-- /gz-page-frame --%>
<jsp:include page="/views/components/footer.jsp"/>
