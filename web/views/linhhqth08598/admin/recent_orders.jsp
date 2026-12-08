<%@ taglib uri="jakarta.tags.core" prefix="c" %>
<%@ taglib uri="jakarta.tags.fmt" prefix="fmt" %>
<%@ taglib uri="jakarta.tags.functions" prefix="fn" %>
<jsp:include page="/views/components/admin_header.jsp" />
<jsp:include page="/views/components/admin_sidebar.jsp" />
<div class="d-flex justify-content-between align-items-center flex-wrap gap-2 mb-4">
    <div><h1 class="h2 mb-1"><i class="fas fa-clock me-2 text-primary"></i>Danh sách đơn hàng mới nhất</h1>
        <div class="text-muted small">Danh sách đơn có dòng linh kiện khớp với toàn bộ điều kiện lọc.</div></div>
    <a class="btn btn-outline-secondary" href="${pageContext.request.contextPath}/admin/dashboard">Quay lại thống kê</a>
</div>
<c:if test="${not empty error}"><div class="alert alert-danger"><c:out value="${error}"/></div></c:if>
<div class="card border-0 shadow-sm rounded-4 mb-3"><div class="card-body p-3">
    <form method="GET" action="${pageContext.request.contextPath}/admin/recent-orders" class="row g-2 align-items-end">
        <div class="col-lg-2 col-md-6"><label class="form-label small">Từ ngày</label><input type="date" name="from" class="form-control" value="<c:out value='${from}'/>"></div>
        <div class="col-lg-2 col-md-6"><label class="form-label small">Đến ngày</label><input type="date" name="to" class="form-control" value="<c:out value='${to}'/>"></div>
        <div class="col-lg-2 col-md-6"><label class="form-label small">Danh mục</label><select name="categoryId" class="form-select"><option value="0">Tất cả</option><c:forEach var="c" items="${categories}"><option value="${c.categoryId}" ${categoryIdFilter == c.categoryId ? 'selected' : ''}><c:out value="${c.categoryName}"/></option></c:forEach></select></div>
        <div class="col-lg-2 col-md-6"><label class="form-label small">Thương hiệu</label><select name="brandId" class="form-select"><option value="0">Tất cả</option><c:forEach var="b" items="${brands}"><option value="${b.brandId}" ${brandIdFilter == b.brandId ? 'selected' : ''}><c:out value="${b.brandName}"/></option></c:forEach></select></div>
        <div class="col-lg-2 col-md-6"><label class="form-label small">Linh kiện</label><select name="partId" class="form-select"><option value="0">Tất cả</option><c:forEach var="p" items="${parts}"><option value="${p.partId}" data-category-id="${p.categoryId}" data-brand-id="${p.brandId}" ${partIdFilter == p.partId ? 'selected' : ''}><c:out value="${p.productCode}"/> — <c:out value="${p.partName}"/></option></c:forEach></select></div>
        <div class="col-lg-2 col-md-6"><label class="form-label small">Khuyến mãi</label><select name="promotionId" class="form-select"><option value="0">Tất cả</option><c:forEach var="p" items="${promotions}"><option value="${p.id}" ${promotionIdFilter == p.id ? 'selected' : ''}><c:out value="${p.name}"/></option></c:forEach></select></div>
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
    var form = document.querySelector('form[action$="/admin/dashboard"], form[action$="/admin/top-selling"], form[action$="/admin/recent-orders"]');
    if (!form) return;
    var category = form.querySelector('[name="categoryId"]');
    var brand = form.querySelector('[name="brandId"]');
    var part = form.querySelector('[name="partId"]');
    if (!part) return;
    function filterParts() {
        var cat = category ? category.value : '';
        var br = brand ? brand.value : '';
        Array.prototype.forEach.call(part.options, function (option) {
            if (!option.value || option.value === '0') { option.hidden = false; return; }
            var okCat = !cat || cat === '0' || option.getAttribute('data-category-id') === cat;
            var okBrand = !br || br === '0' || option.getAttribute('data-brand-id') === br;
            option.hidden = !(okCat && okBrand);
        });
        var selected = part.options[part.selectedIndex];
        if (selected && selected.hidden) part.value = '';
    }
    if (category) category.addEventListener('change', filterParts);
    if (brand) brand.addEventListener('change', filterParts);
    filterParts();
})();
</script>
<jsp:include page="/views/components/footer.jsp" />
