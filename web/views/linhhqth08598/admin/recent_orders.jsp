<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@ taglib uri="jakarta.tags.core" prefix="c" %>
<%@ taglib uri="jakarta.tags.fmt" prefix="fmt" %>
<%@ taglib uri="jakarta.tags.functions" prefix="fn" %>
<jsp:include page="/views/components/admin_header.jsp" />
<jsp:include page="/views/components/admin_sidebar.jsp" />
<div class="gz-admin-head d-flex justify-content-between align-items-center flex-wrap gap-2 mb-4">
    <div><h1 class="gz-admin-title h2 mb-1"><i class="fas fa-clock me-2 text-primary"></i>Danh sách đơn hàng mới nhất</h1>
        <div class="text-muted small">Danh sách đơn có dòng linh kiện khớp với toàn bộ điều kiện lọc.</div></div>
    <a class="btn btn-outline-secondary" href="${pageContext.request.contextPath}/admin/dashboard">Quay lại thống kê</a>
</div>
<c:if test="${not empty error}"><div class="alert alert-danger"><c:out value="${error}"/></div></c:if>
<div class="card border-0 shadow-sm rounded-4 mb-3"><div class="card-body p-3">
    <form method="GET" action="${pageContext.request.contextPath}/admin/recent-orders" class="gz-flatsearch gz-filterbar row g-2 align-items-end">
        <div class="col-lg-2 col-md-6"><label class="form-label small">Từ ngày</label><input type="date" name="from" class="form-control" value="<c:out value='${from}'/>"></div>
        <div class="col-lg-2 col-md-6"><label class="form-label small">Đến ngày</label><input type="date" name="to" class="form-control" value="<c:out value='${to}'/>"></div>
        <div class="col-lg-2 col-md-6"><label class="form-label small">Danh mục</label><select name="categoryId" class="form-select"><option value="0">Tất cả</option><c:forEach var="c" items="${categories}"><option value="${c.categoryId}" ${categoryIdFilter == c.categoryId ? 'selected' : ''}><c:out value="${c.categoryName}"/></option></c:forEach></select></div>
        <div class="col-lg-2 col-md-6"><label class="form-label small">Thương hiệu</label><select name="brandId" class="form-select"><option value="0">Tất cả</option><c:forEach var="b" items="${brands}"><option value="${b.brandId}" ${brandIdFilter == b.brandId ? 'selected' : ''}><c:out value="${b.brandName}"/></option></c:forEach></select></div>
        <div class="col-lg-2 col-md-6"><label for="partSearch" class="form-label small">Linh kiện (nhập để tìm)</label>
            <c:set var="selectedPartLabel" value=""/><c:forEach var="p" items="${parts}"><c:if test="${partIdFilter == p.partId}"><c:set var="selectedPartLabel" value="${p.productCode} — ${p.partName}"/></c:if></c:forEach>
            <input type="text" id="partSearch" class="form-control" list="partFilterOptions" autocomplete="off" placeholder="Nhập SKU hoặc tên..." value="<c:out value='${selectedPartLabel}'/>">
            <input type="hidden" name="partId" id="filterPartId" value="<c:out value='${partIdFilter}'/>">
            <datalist id="partFilterOptions"><c:forEach var="p" items="${parts}"><option value="<c:out value='${p.productCode} — ${p.partName}'/>" data-id="${p.partId}" data-category-id="${p.categoryId}" data-brand-id="${p.brandId}"></option></c:forEach></datalist></div>
        <div class="col-lg-2 col-md-6"><label class="form-label small">Khuyến mãi</label><select name="promotionId" class="form-select"><option value="0">Tất cả</option><c:forEach var="p" items="${promotions}"><option value="${p.id}" ${promotionIdFilter == p.id ? 'selected' : ''}><c:out value="${p.name}"/></option></c:forEach></select></div>
        <div class="col-lg-2 col-md-6"><label class="form-label small">Mã giảm giá</label><select name="couponId" class="form-select"><option value="0">Tất cả mã</option><c:forEach var="c" items="${coupons}"><option value="${c.id}" ${couponIdFilter == c.id ? 'selected' : ''}><c:out value="${c.code}"/> — <c:out value="${c.name}"/></option></c:forEach></select></div>
        <div class="col-lg-2 col-md-6"><label class="form-label small">Combo</label><select name="comboId" class="form-select"><option value="0">Tất cả combo</option><c:forEach var="c" items="${combos}"><option value="${c.id}" ${comboIdFilter == c.id ? 'selected' : ''}><c:out value="${c.name}"/></option></c:forEach></select></div>
        <div class="col-12 d-flex gap-2"><button class="btn btn-primary" type="submit"><i class="fas fa-filter me-1"></i>Lọc</button>
            <a class="btn btn-outline-secondary" href="${pageContext.request.contextPath}/admin/recent-orders">Xóa lọc</a></div>
    </form>
</div></div>
<div class="card border-0 shadow-sm rounded-4"><div class="card-body p-3">
    <div class="d-flex justify-content-between align-items-center mb-3"><h5 class="fw-bold mb-0">Đơn hàng phù hợp</h5><span class="badge bg-light text-dark border">${fn:length(recentOrders)} kết quả</span></div>
    <div class="table-responsive"><table class="table table-hover align-middle mb-0">
        <thead class="table-light"><tr><th>Mã đơn</th><th>Khách hàng</th><th>Linh kiện khớp lọc</th><th>Trạng thái / đổi trả</th><th class="text-end">Thực nhận</th><th>Ngày đặt</th><th></th></tr></thead>
        <tbody><c:forEach var="o" items="${recentOrders}">
            <tr><td class="fw-bold"><c:out value="${o.orderCode}"/></td><td><c:out value="${o.recipientName}"/></td>
                <td><c:forEach var="line" items="${o.items}"><div><c:out value="${line.partName}"/> × ${line.quantity}</div></c:forEach><small class="text-muted">Tổng SL khớp: ${o.totalQuantity}</small></td>
                <td><div class="fw-semibold"><c:out value="${o.orderStatus}"/></div><small class="text-muted"><c:out value="${o.returnStatus}"/></small></td>
                <td class="text-end text-nowrap"><fmt:formatNumber value="${o.netAmount}" maxFractionDigits="0"/> ₫<c:if test="${o.refundedAmount > 0}"><div class="small text-success">Đã hoàn: <fmt:formatNumber value="${o.refundedAmount}" maxFractionDigits="0"/> ₫</div></c:if></td>
                <td class="text-nowrap"><fmt:formatDate value="${o.createdAt}" pattern="dd/MM/yyyy HH:mm"/></td>
                <td><a class="btn btn-sm btn-outline-primary" href="${pageContext.request.contextPath}/admin/order?id=${o.orderId}">Xem chi tiết</a></td></tr>
        </c:forEach><c:if test="${empty recentOrders}"><tr><td colspan="7" class="text-center text-muted py-4">Không có đơn hàng phù hợp bộ lọc.</td></tr></c:if></tbody>
    </table></div>
</div></div>
<script>
(function () {
    var form = document.getElementById('dashboardFilterForm')
        || document.querySelector('form[action$="/admin/top-selling"], form[action$="/admin/recent-orders"]');
    if (!form) return;
    var category = form.querySelector('[name="categoryId"]');
    var brand = form.querySelector('[name="brandId"]');
    var input = form.querySelector('#partSearch');
    var hidden = form.querySelector('[name="partId"]');
    var list = document.getElementById('partFilterOptions');
    if (!input || !hidden || !list) return;
    function selectedOption() {
        return Array.prototype.find.call(list.options, function (option) { return option.value === input.value; }) || null;
    }
    function syncPart() {
        var option = selectedOption();
        var cat = category ? category.value : '';
        var br = brand ? brand.value : '';
        var matches = option
            && (!cat || cat === '0' || option.getAttribute('data-category-id') === cat)
            && (!br || br === '0' || option.getAttribute('data-brand-id') === br);
        hidden.value = matches ? option.getAttribute('data-id') : '';
        input.setCustomValidity(input.value && !matches ? 'Hãy chọn linh kiện trong danh sách gợi ý.' : '');
    }
    input.addEventListener('input', syncPart);
    if (category) category.addEventListener('change', syncPart);
    if (brand) brand.addEventListener('change', syncPart);
    form.addEventListener('submit', function (event) {
        syncPart();
        if (input.value && !hidden.value) { event.preventDefault(); input.reportValidity(); }
    });
    syncPart();
})();
</script>
<jsp:include page="/views/components/footer.jsp" />
