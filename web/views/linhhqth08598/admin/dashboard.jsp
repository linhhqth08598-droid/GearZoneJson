<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@ taglib uri="jakarta.tags.core" prefix="c" %>
<%@ taglib uri="jakarta.tags.fmt" prefix="fmt" %>
<%@ taglib uri="jakarta.tags.functions" prefix="fn" %>

<jsp:include page="/views/components/admin_header.jsp" />
<jsp:include page="/views/components/admin_sidebar.jsp" />

<!-- NỘI DUNG CHÍNH ĐẶT Ở ĐÂY (Không cần thẻ <main>) -->
<div class="d-flex justify-content-between flex-wrap flex-md-nowrap align-items-center pt-3 pb-2 mb-3 border-bottom">
    <h1 class="h2 mb-0"><i class="fas fa-chart-line me-2"></i>Tổng quan Thống kê</h1>
    <div class="d-flex gap-3 mt-2 mt-md-0">
        <a href="${pageContext.request.contextPath}/admin/export-report?type=revenue&amp;from=${from}&amp;to=${to}&amp;categoryId=${filterCategoryId}&amp;brandId=${filterBrandId}&amp;partId=${filterPartId}&amp;promotionId=${filterPromotionId}&amp;couponId=${filterCouponId}&amp;comboId=${filterComboId}" class="btn btn-success">
            <i class="fas fa-file-excel me-1"></i> Xuất Doanh Thu
        </a>
        <a href="${pageContext.request.contextPath}/admin/export-report?type=inventory" class="btn btn-warning text-white">
            <i class="fas fa-file-excel me-1"></i> Xuất Tồn Kho
        </a>
    </div>
</div>

<c:if test="${not empty requestScope.error}">
    <div class="alert alert-danger alert-dismissible fade show">
        <i class="fas fa-exclamation-circle me-1"></i> <c:out value="${requestScope.error}"/>
        <button type="button" class="btn-close" data-bs-dismiss="alert"></button>
    </div>
</c:if>

<!-- Bộ lọc thời gian -->
<div class="card shadow-sm border-0 rounded-4 mb-4">
    <div class="card-body py-3 px-4">
        <form id="dashboardFilterForm" method="GET" action="${pageContext.request.contextPath}/admin/dashboard" class="gz-filterbar row g-2 align-items-end">
            <div class="col-sm-6 col-lg-2">
                <label for="filterFrom" class="form-label small fw-semibold mb-1">Từ ngày</label>
                <input type="date" id="filterFrom" name="from" class="form-control" value="<c:out value='${from}'/>">
            </div>
            <div class="col-sm-6 col-lg-2">
                <label for="filterTo" class="form-label small fw-semibold mb-1">Đến ngày</label>
                <input type="date" id="filterTo" name="to" class="form-control" value="<c:out value='${to}'/>">
            </div>
            <div class="col-sm-6 col-lg-2">
                <label class="form-label small fw-semibold mb-1">Danh mục</label>
                <select name="categoryId" class="form-select">
                    <option value="">Tất cả danh mục</option>
                    <c:forEach var="cat" items="${filterCategories}">
                        <option value="${cat.categoryId}" ${filterCategoryId == cat.categoryId ? 'selected' : ''}><c:out value="${cat.categoryName}"/></option>
                    </c:forEach>
                </select>
            </div>
            <div class="col-sm-6 col-lg-2">
                <label class="form-label small fw-semibold mb-1">Thương hiệu</label>
                <select name="brandId" class="form-select">
                    <option value="">Tất cả thương hiệu</option>
                    <c:forEach var="brand" items="${filterBrands}">
                        <option value="${brand.brandId}" ${filterBrandId == brand.brandId ? 'selected' : ''}><c:out value="${brand.brandName}"/></option>
                    </c:forEach>
                </select>
            </div>
            <div class="col-sm-6 col-lg-2">
                <label for="partSearch" class="form-label small fw-semibold mb-1">Linh kiện (nhập để tìm)</label>
                <c:set var="selectedPartLabel" value=""/>
                <c:forEach var="part" items="${filterParts}"><c:if test="${filterPartId == part.partId}"><c:set var="selectedPartLabel" value="${part.productCode} — ${part.partName}"/></c:if></c:forEach>
                <input type="text" id="partSearch" class="form-control" list="partFilterOptions" autocomplete="off"
                       placeholder="Nhập SKU hoặc tên linh kiện..." value="<c:out value='${selectedPartLabel}'/>">
                <input type="hidden" name="partId" id="filterPartId" value="<c:out value='${filterPartId}'/>">
                <datalist id="partFilterOptions">
                    <c:forEach var="part" items="${filterParts}">
                        <option value="<c:out value='${part.productCode} — ${part.partName}'/>" data-id="${part.partId}" data-category-id="${part.categoryId}" data-brand-id="${part.brandId}"></option>
                    </c:forEach>
                </datalist>
            </div>
            <div class="col-sm-6 col-lg-2">
                <label class="form-label small fw-semibold mb-1">Khuyến mãi</label>
                <select name="promotionId" class="form-select">
                    <option value="">Tất cả khuyến mãi</option>
                    <c:forEach var="promo" items="${filterPromotions}">
                        <option value="${promo.id}" ${filterPromotionId == promo.id ? 'selected' : ''}><c:out value="${promo.name}"/></option>
                    </c:forEach>
                </select>
            </div>
            <div class="col-sm-6 col-lg-2">
                <label class="form-label small fw-semibold mb-1">Mã giảm giá</label>
                <select name="couponId" class="form-select">
                    <option value="">Tất cả mã giảm giá</option>
                    <c:forEach var="coupon" items="${filterCoupons}">
                        <option value="${coupon.id}" ${filterCouponId == coupon.id ? 'selected' : ''}><c:out value="${coupon.code}"/> — <c:out value="${coupon.name}"/></option>
                    </c:forEach>
                </select>
            </div>
            <div class="col-sm-6 col-lg-2">
                <label class="form-label small fw-semibold mb-1">Combo</label>
                <select name="comboId" class="form-select">
                    <option value="">Tất cả combo</option>
                    <c:forEach var="combo" items="${filterCombos}">
                        <option value="${combo.id}" ${filterComboId == combo.id ? 'selected' : ''}><c:out value="${combo.name}"/></option>
                    </c:forEach>
                </select>
            </div>
            <div class="col-12 gz-dashboard-filter-actions d-flex align-items-center flex-nowrap gap-2 mt-2">
                <button type="submit" class="btn btn-primary"><i class="fas fa-filter me-1"></i> Lọc đơn hàng</button>
                <a href="${pageContext.request.contextPath}/admin/dashboard" class="btn btn-outline-secondary">Xóa lọc</a>
                <button type="button" class="btn btn-outline-primary btn-sm align-self-center gz-preset" data-preset="7d">7 ngày</button>
                <button type="button" class="btn btn-outline-primary btn-sm align-self-center gz-preset" data-preset="30d">30 ngày</button>
                <button type="button" class="btn btn-outline-primary btn-sm align-self-center gz-preset" data-preset="month">Tháng này</button>
            </div>
        </form>
    </div>
</div>

<!-- Thẻ KPI -->
<div class="row mb-4">
    <div class="col-md-4">
        <div class="card shadow-sm border-0 rounded-4 bg-primary text-white h-100" style="background: linear-gradient(135deg, #3b82f6, #2563eb) !important;">
            <div class="card-body p-4">
                <div class="d-flex justify-content-between align-items-center">
                    <div>
                        <h6 class="text-uppercase mb-2 fw-semibold" style="opacity: 0.8;">Tổng Doanh Thu</h6>
                        <h2 class="mb-0 fw-bold"><fmt:formatNumber value="${totalRevenue}" maxFractionDigits="0" type="number"/> ₫</h2>
                    </div>
                    <i class="fas fa-money-bill-wave fa-3x" style="opacity: 0.5;"></i>
                </div>
            </div>
        </div>
    </div>
    <div class="col-md-4">
        <div class="card shadow-sm border-0 rounded-4 bg-success text-white h-100" style="background: linear-gradient(135deg, #10b981, #059669) !important;">
            <div class="card-body p-4">
                <div class="d-flex justify-content-between align-items-center">
                    <div>
                        <h6 class="text-uppercase mb-2 fw-semibold" style="opacity: 0.8;">Tổng Đơn Hàng</h6>
                        <h2 class="mb-0 fw-bold">${totalOrders}</h2>
                    </div>
                    <i class="fas fa-shopping-cart fa-3x" style="opacity: 0.5;"></i>
                </div>
            </div>
        </div>
    </div>
    <div class="col-md-4">
        <div class="card shadow-sm border-0 rounded-4 bg-warning text-dark h-100" style="background: linear-gradient(135deg, #f59e0b, #d97706) !important;">
            <div class="card-body p-4">
                <div class="d-flex justify-content-between align-items-center">
                    <div>
                        <h6 class="text-uppercase mb-2 fw-semibold" style="opacity: 0.8;">Linh Kiện Đã Bán</h6>
                        <h2 class="mb-0 fw-bold">${totalPartsSold}</h2>
                    </div>
                    <i class="fas fa-microchip fa-3x" style="opacity: 0.5;"></i>
                </div>
            </div>
        </div>
    </div>
</div>

<!-- Biểu đồ -->
<div class="row">
    <!-- Biểu đồ tròn: Doanh thu theo danh mục -->
    <div class="col-md-6 mb-4">
        <div class="card shadow-sm border-0 rounded-4 h-100">
            <div class="card-header bg-white py-3">
                <h5 class="mb-0 fw-bold text-dark"><i class="fas fa-chart-pie me-2 text-primary"></i>Doanh thu theo Danh mục</h5>
            </div>
            <div class="card-body p-4">
                <div style="position:relative; height:340px;"><canvas id="revenueChart"></canvas></div>
            </div>
        </div>
    </div>

    <!-- Biểu đồ cột: Top 5 linh kiện bán chạy -->
    <div class="col-md-6 mb-4">
        <div class="card shadow-sm border-0 rounded-4 h-100">
            <div class="card-header bg-white py-3">
                <h5 class="mb-0 fw-bold text-dark"><i class="fas fa-chart-bar me-2 text-success"></i>Top 5 Linh kiện Bán chạy</h5>
            </div>
            <div class="card-body p-4">
                <div style="position:relative; height:340px;"><canvas id="topPartsChart"></canvas></div>
            </div>
        </div>
    </div>
</div>

<script src="https://cdn.jsdelivr.net/npm/chart.js@4.4.1/dist/chart.umd.min.js"></script>
<script>
    // 1. Vẽ biểu đồ tròn (Doanh thu)
    const catLabels = ${categoryLabels};
    const catData = ${categoryData};

    if (catLabels.length > 0) {
        new Chart(document.getElementById('revenueChart'), {
            type: 'doughnut',
            data: {
                labels: catLabels,
                datasets: [{
                        data: catData,
                        backgroundColor: ['#3b82f6', '#10b981', '#f59e0b', '#ef4444', '#8b5cf6', '#06b6d4'],
                        borderWidth: 0
                    }]
            },
            options: {
                responsive: true,
                maintainAspectRatio: false,
                plugins: {
                    legend: {position: 'bottom', labels: {boxWidth: 12, font: {size: 12}}}
                }
            }
        });
    } else {
        document.getElementById('revenueChart').parentElement.innerHTML = '<p class="text-center text-muted py-5">Chưa có dữ liệu doanh thu.</p>';
    }

    // 2. Vẽ biểu đồ cột (Top linh kiện)
    const partLabels = ${partLabels};
    const partData = ${partData};

    if (partLabels.length > 0) {
        const barColors = ['#3b82f6', '#10b981', '#f59e0b', '#ef4444', '#8b5cf6', '#06b6d4'];
        new Chart(document.getElementById('topPartsChart'), {
            type: 'bar',
            data: {
                labels: partLabels,
                datasets: [{
                        label: 'Số lượng bán ra',
                        data: partData,
                        // mỗi sản phẩm một màu để dễ phân biệt
                        backgroundColor: partLabels.map((_, i) => barColors[i % barColors.length]),
                        borderRadius: 5,
                        barThickness: 26
                    }]
            },
            options: {
                indexAxis: 'y', // cột nằm ngang -> tên sản phẩm dài vẫn đọc được
                responsive: true,
                maintainAspectRatio: false,
                plugins: {
                    legend: {display: false}, // 1 dataset, nhiều màu -> bỏ chú thích 1 màu gây hiểu nhầm
                    tooltip: {callbacks: {label: ctx => ' Đã bán: ' + ctx.parsed.x}}
                },
                scales: {
                    x: {beginAtZero: true, ticks: {stepSize: 1}},
                    y: {ticks: {font: {size: 12}}}
                }
            }
        });
    } else {
        document.getElementById('topPartsChart').parentElement.innerHTML = '<p class="text-center text-muted py-5">Chưa có dữ liệu linh kiện bán ra.</p>';
    }

    (function () {
        var form = document.getElementById('dashboardFilterForm');
        var fromEl = document.getElementById('filterFrom');
        var toEl = document.getElementById('filterTo');
        if (!form || !fromEl || !toEl) return;

        function fmtDate(d) {
            var y = d.getFullYear();
            var m = String(d.getMonth() + 1).padStart(2, '0');
            var day = String(d.getDate()).padStart(2, '0');
            return y + '-' + m + '-' + day;
        }

        document.querySelectorAll('.gz-preset').forEach(function (btn) {
            btn.addEventListener('click', function () {
                var today = new Date();
                today.setHours(0, 0, 0, 0);
                var start = new Date(today);
                var type = btn.dataset.preset;
                if (type === '7d') {
                    start.setDate(today.getDate() - 6);
                } else if (type === '30d') {
                    start.setDate(today.getDate() - 29);
                } else if (type === 'month') {
                    start = new Date(today.getFullYear(), today.getMonth(), 1);
                }
                fromEl.value = fmtDate(start);
                toEl.value = fmtDate(today);
                form.submit();
            });
        });
    })();
</script>

<!-- BẢNG THỐNG KÊ CHI TIẾT -->
<div class="row mt-4 mb-4">
    <!-- Bảng Đơn Hàng Mới Nhất -->
    <div class="col-md-6 mb-4">
        <div class="card shadow-sm border-0 rounded-4 h-100">
            <div class="card-header bg-white py-3 d-flex justify-content-between align-items-center">
                <h5 class="mb-0 fw-bold text-dark"><i class="fas fa-clock me-2 text-primary"></i>Đơn Hàng Mới Nhất</h5>
                <a href="${pageContext.request.contextPath}/admin/recent-orders?from=${from}&amp;to=${to}&amp;categoryId=${filterCategoryId}&amp;brandId=${filterBrandId}&amp;partId=${filterPartId}&amp;promotionId=${filterPromotionId}&amp;couponId=${filterCouponId}&amp;comboId=${filterComboId}" class="btn btn-sm btn-outline-primary">Xem tất cả</a>
            </div>
            <div class="card-body p-0">
                <div class="table-responsive border-0">
                    <table class="table table-hover align-middle mb-0 gz-dashboard-orders-table">
                        <thead class="table-light">
                            <tr>
                                <th>Mã Đơn</th>
                                <th>Khách Hàng</th>
                                <th>Sản phẩm / Số lượng</th>
                                <th>Trạng thái / Đổi trả</th>
                                <th>Thực nhận</th>
                                <th>Ngày Đặt</th>
                            </tr>
                        </thead>
                        <tbody>
                            <c:forEach var="order" items="${recentOrders}">
                                <tr>
                                    <td class="fw-bold"><a href="${pageContext.request.contextPath}/admin/order?id=${order.orderId}" class="text-decoration-none"><c:out value="${order.orderCode}"/></a></td>
                                    <td><c:out value="${order.recipientName}"/></td>
                                    <td class="small">
                                        <div class="fw-semibold">${order.itemCount} dòng linh kiện · Tổng SL: ${order.totalQuantity}</div>
                                        <a class="btn btn-sm btn-outline-primary mt-1" href="${pageContext.request.contextPath}/admin/order?id=${order.orderId}">Xem chi tiết</a>
                                    </td>
                                    <td class="small">
                                        <div class="fw-semibold"><c:out value="${order.orderStatus}"/></div>
                                        <div class="text-muted">Đổi trả: <c:out value="${order.returnStatus}"/></div>
                                    </td>
                                    <td class="text-nowrap">
                                        <div class="text-danger fw-semibold"><fmt:formatNumber value="${order.netAmount}" maxFractionDigits="0" type="number"/> ₫</div>
                                        <c:if test="${order.refundedAmount > 0}">
                                            <small class="text-success">Đã hoàn: <fmt:formatNumber value="${order.refundedAmount}" maxFractionDigits="0" type="number"/> ₫</small>
                                        </c:if>
                                    </td>
                                    <td class="text-nowrap"><fmt:formatDate value="${order.createdAt}" pattern="dd/MM/yyyy HH:mm"/></td>
                                </tr>
                            </c:forEach>
                            <c:if test="${empty recentOrders}">
                                <tr><td colspan="6" class="text-center text-muted py-4">Không có đơn hàng phù hợp bộ lọc.</td></tr>
                            </c:if>
                        </tbody>
                    </table>
                </div>
            </div>
        </div>
    </div>

    <!-- Bảng Top Sản Phẩm Bán Chạy -->
    <div class="col-md-6 mb-4">
        <div class="card shadow-sm border-0 rounded-4 h-100">
            <div class="card-header bg-white py-3 d-flex justify-content-between align-items-center">
                <h5 class="mb-0 fw-bold text-dark"><i class="fas fa-fire me-2 text-danger"></i>Sản Phẩm Bán Chạy Nhất</h5>
                <a href="${pageContext.request.contextPath}/admin/top-selling?from=${from}&amp;to=${to}&amp;categoryId=${filterCategoryId}&amp;brandId=${filterBrandId}&amp;partId=${filterPartId}&amp;promotionId=${filterPromotionId}&amp;couponId=${filterCouponId}&amp;comboId=${filterComboId}" class="btn btn-sm btn-outline-primary">Xem tất cả</a>
            </div>
            <div class="card-body p-0">
                <div class="table-responsive border-0">
                    <table class="table table-hover align-middle mb-0">
                        <thead class="table-light">
                            <tr>
                                <th>Tên Linh Kiện</th>
                                <th>Đã Bán</th>
                                <th>Doanh Thu</th>
                            </tr>
                        </thead>
                        <tbody>
                            <c:forEach var="topPart" items="${topSellingPartsDetail}">
                                <tr>
                                    <td class="fw-bold text-truncate" style="max-width: 200px;" title="<c:out value='${topPart.partName}'/>"><c:out value='${topPart.partName}'/></td>
                                    <td><span class="badge bg-success">${topPart.totalSold}</span></td>
                                    <td class="text-danger fw-semibold"><fmt:formatNumber value="${topPart.revenue}" maxFractionDigits="0" type="number"/> ₫</td>
                                </tr>
                            </c:forEach>
                            <c:if test="${empty topSellingPartsDetail}">
                                <tr><td colspan="3" class="text-center text-muted py-4">Chưa có dữ liệu bán ra.</td></tr>
                            </c:if>
                        </tbody>
                    </table>
                </div>
            </div>
        </div>
    </div>
</div>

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

<style>
.gz-dashboard-filter-actions{display:flex!important;flex-wrap:nowrap!important;align-items:center!important;gap:.5rem!important;white-space:nowrap;overflow-x:auto;padding-bottom:2px}
.gz-dashboard-filter-actions>.btn{flex:0 0 auto;white-space:nowrap;min-height:38px}
#dashboardFilterForm>.col-sm-6{min-width:0}
@media(min-width:1200px){#dashboardFilterForm{align-items:end}}
</style>
<jsp:include page="/views/components/footer.jsp" />
