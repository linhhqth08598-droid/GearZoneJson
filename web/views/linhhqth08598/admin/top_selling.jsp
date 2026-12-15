<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@ taglib uri="jakarta.tags.core" prefix="c" %>
<%@ taglib uri="jakarta.tags.fmt" prefix="fmt" %>
<%@ taglib uri="jakarta.tags.functions" prefix="fn" %>
<jsp:include page="/views/components/admin_header.jsp" />
<jsp:include page="/views/components/admin_sidebar.jsp" />
<div class="gz-admin-head d-flex justify-content-between align-items-center flex-wrap gap-2 mb-4">
    <div><h1 class="gz-admin-title h2 mb-1"><i class="fas fa-fire me-2 text-danger"></i>Chi tiết sản phẩm bán chạy</h1><div class="text-muted small">Thống kê số lượng bán thực tế sau khi trừ số lượng đã hoàn tiền.</div></div>
    <c:url var="topSellingExportUrl" value="/admin/export-report"><c:param name="type" value="top_selling"/><c:param name="from" value="${from}"/><c:param name="to" value="${to}"/><c:param name="categoryId" value="${categoryIdFilter}"/><c:param name="brandId" value="${brandIdFilter}"/><c:param name="partId" value="${partIdFilter}"/><c:param name="promotionId" value="${promotionIdFilter}"/><c:param name="couponId" value="${couponIdFilter}"/><c:param name="comboId" value="${comboIdFilter}"/><c:param name="q" value="${q}"/></c:url>
    <a class="btn btn-success" href="${topSellingExportUrl}"><i class="fas fa-file-excel me-1"></i>Xuất XLSX theo bộ lọc</a>
</div>
<c:if test="${not empty error}"><div class="alert alert-danger"><c:out value="${error}"/></div></c:if>
<div class="card border-0 shadow-sm rounded-4 mb-3"><div class="card-body p-3">
    <form method="GET" action="${pageContext.request.contextPath}/admin/top-selling" class="gz-flatsearch gz-filterbar row g-2 align-items-end">
        <div class="col-lg-3 col-md-6"><label class="form-label small">Tìm SKU / tên linh kiện</label><input name="q" class="form-control" value="<c:out value='${q}'/>" placeholder="Ví dụ: RTX 5070 / CPU-R7..."></div>
        <div class="col-lg-2 col-md-6"><label class="form-label small">Danh mục</label><select name="categoryId" class="form-select"><option value="0">Tất cả danh mục</option><c:forEach var="c" items="${categories}"><option value="${c.categoryId}" ${categoryIdFilter == c.categoryId ? 'selected' : ''}><c:out value="${c.categoryName}"/></option></c:forEach></select></div>
        <div class="col-lg-2 col-md-6"><label class="form-label small">Thương hiệu</label><select name="brandId" class="form-select"><option value="0">Tất cả thương hiệu</option><c:forEach var="b" items="${brands}"><option value="${b.brandId}" ${brandIdFilter == b.brandId ? 'selected' : ''}><c:out value="${b.brandName}"/></option></c:forEach></select></div>
        <div class="col-lg-2 col-md-6"><label for="partSearch" class="form-label small">Linh kiện (nhập để tìm)</label>
            <c:set var="selectedPartLabel" value=""/><c:forEach var="p" items="${parts}"><c:if test="${partIdFilter == p.partId}"><c:set var="selectedPartLabel" value="${p.productCode} — ${p.partName}"/></c:if></c:forEach>
            <input type="text" id="partSearch" class="form-control" list="partFilterOptions" autocomplete="off" placeholder="Nhập SKU hoặc tên..." value="<c:out value='${selectedPartLabel}'/>">
            <input type="hidden" name="partId" id="filterPartId" value="<c:out value='${partIdFilter}'/>">
            <datalist id="partFilterOptions"><c:forEach var="p" items="${parts}"><option value="<c:out value='${p.productCode} — ${p.partName}'/>" data-id="${p.partId}" data-category-id="${p.categoryId}" data-brand-id="${p.brandId}"></option></c:forEach></datalist></div>
        <div class="col-lg-2 col-md-6"><label class="form-label small">Khuyến mãi</label><select name="promotionId" class="form-select"><option value="0">Tất cả khuyến mãi</option><c:forEach var="p" items="${promotions}"><option value="${p.id}" ${promotionIdFilter == p.id ? 'selected' : ''}><c:out value="${p.name}"/></option></c:forEach></select></div>
        <div class="col-lg-2 col-md-6"><label class="form-label small">Mã giảm giá</label><select name="couponId" class="form-select"><option value="0">Tất cả mã</option><c:forEach var="c" items="${coupons}"><option value="${c.id}" ${couponIdFilter == c.id ? 'selected' : ''}><c:out value="${c.code}"/> — <c:out value="${c.name}"/></option></c:forEach></select></div>
        <div class="col-lg-2 col-md-6"><label class="form-label small">Combo</label><select name="comboId" class="form-select"><option value="0">Tất cả combo</option><c:forEach var="c" items="${combos}"><option value="${c.id}" ${comboIdFilter == c.id ? 'selected' : ''}><c:out value="${c.name}"/></option></c:forEach></select></div>
        <div class="col-lg-2 col-md-6"><label class="form-label small">Từ ngày</label><input type="date" name="from" class="form-control" value="<c:out value='${from}'/>"></div>
        <div class="col-lg-2 col-md-6"><label class="form-label small">Đến ngày</label><input type="date" name="to" class="form-control" value="<c:out value='${to}'/>"></div>
        <div class="col-lg-1 col-md-6 d-grid"><button class="btn btn-primary" type="submit"><i class="fas fa-filter"></i> Lọc</button></div>
        <div class="col-12"><a href="${pageContext.request.contextPath}/admin/top-selling" class="btn btn-sm btn-outline-secondary">Xóa bộ lọc</a></div>
    </form>
</div></div>
<div class="card border-0 shadow-sm rounded-4"><div class="card-body p-3">
    <div class="d-flex justify-content-between align-items-center mb-3"><h5 class="fw-bold mb-0">Danh sách linh kiện</h5><span class="badge bg-light text-dark border">${fn:length(topSellingItems)} kết quả</span></div>
    <div class="table-responsive"><table class="table table-hover align-middle mb-0">
        <thead class="table-light"><tr><th>#</th><th>SKU</th><th>Linh kiện</th><th>Danh mục</th><th>Thương hiệu</th><th class="text-end">Đã bán</th><th class="text-end">Doanh thu</th></tr></thead>
        <tbody><c:forEach var="item" items="${topSellingItems}" varStatus="st">
            <tr><td>${st.count}</td><td><code><c:out value="${item.productCode}"/></code></td><td class="fw-semibold"><c:out value="${item.partName}"/></td><td><c:out value="${item.categoryName}"/></td><td><c:out value="${item.brandName}"/></td><td class="text-end fw-bold text-success">${item.totalSold}</td><td class="text-end fw-semibold text-danger"><fmt:formatNumber value="${item.revenue}" maxFractionDigits="0"/> ₫</td></tr>
        </c:forEach><c:if test="${empty topSellingItems}"><tr><td colspan="7" class="text-center text-muted py-4">Không có dữ liệu phù hợp với bộ lọc.</td></tr></c:if></tbody>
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