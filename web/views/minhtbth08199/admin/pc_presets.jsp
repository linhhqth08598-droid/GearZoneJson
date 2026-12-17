<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@ taglib uri="jakarta.tags.core" prefix="c" %>
<%@ taglib uri="jakarta.tags.fmt" prefix="fmt" %>
<%@ taglib uri="jakarta.tags.functions" prefix="fn" %>

<jsp:include page="/views/components/admin_header.jsp" />
<jsp:include page="/views/components/admin_sidebar.jsp" />

<style>
.gz-preset-table{width:100%;table-layout:fixed}.gz-preset-table th:nth-child(1){width:23%}.gz-preset-table th:nth-child(2){width:8%}.gz-preset-table th:nth-child(3){width:12%}.gz-preset-table th:nth-child(4){width:12%}.gz-preset-table th:nth-child(5){width:8%}.gz-preset-table th:nth-child(6){width:14%}.gz-preset-table th:nth-child(7){width:23%}.gz-preset-table td{overflow-wrap:anywhere}.gz-preset-actions{white-space:nowrap}.gz-preset-actions>div{gap:.35rem!important;padding-right:.35rem!important}.gz-preset-actions .btn{flex:0 0 auto;line-height:1.25;padding:.35rem .5rem}
</style><div class="container-fluid">
    <div class="gz-admin-head d-flex justify-content-between align-items-center flex-wrap gap-2 mb-3">
        <div>
            <h3 class="gz-admin-title fw-bold mb-1"><i class="fas fa-clipboard-list text-primary me-2"></i>Quản lý cấu hình mẫu</h3>
            <p class="text-muted mb-0">Theo dõi các cấu hình PC mẫu đang được hiển thị cho khách hàng.</p>
        </div>
        <a class="btn btn-outline-secondary" href="${pageContext.request.contextPath}/build-presets" target="_blank" rel="noopener">
            <i class="fas fa-up-right-from-square me-1"></i>Xem trang khách
        </a>
    </div>

    <c:if test="${not empty sessionScope.message}">
        <div class="alert alert-success alert-dismissible fade show"><c:out value="${sessionScope.message}"/><button type="button" class="btn-close" data-bs-dismiss="alert"></button></div>
        <c:remove var="message" scope="session"/>
    </c:if>
    <c:if test="${not empty sessionScope.error}">
        <div class="alert alert-danger alert-dismissible fade show"><c:out value="${sessionScope.error}"/><button type="button" class="btn-close" data-bs-dismiss="alert"></button></div>
        <c:remove var="error" scope="session"/>
    </c:if>

    <div class="card border-0 shadow-sm rounded-4">
        <div class="card-header bg-white py-3 d-flex justify-content-between align-items-center">
            <strong>Cấu hình mẫu đang hoạt động</strong>
            <span class="badge bg-primary">${fn:length(presets)} cấu hình</span>
        </div>
        <div class="card-body p-0" style="padding-bottom:12px!important;">
<form id="presetFilterForm" class="gz-flatsearch gz-filterbar gz-admin-filterbar mb-3"><div class="gz-filter-field gz-filter-search"><label class="form-label small fw-semibold mb-1">Tìm theo tên / mã</label><input class="form-control" id="presetKeyword" type="search" placeholder="Tên cấu hình hoặc mã #..."></div><div class="gz-filter-field"><label class="form-label small fw-semibold mb-1">Loại cấu hình</label><select class="form-select" id="presetType"><option value="">Tất cả loại</option><option value="BY_NEED">Theo nhu cầu</option><option value="BY_BUDGET">Theo ngân sách</option><option value="UPGRADABLE">Có khả năng nâng cấp</option><option value="BY_GAME">Theo trò chơi</option></select></div><div class="gz-filter-field"><label class="form-label small fw-semibold mb-1">Ngân sách từ (₫)</label><input class="form-control" id="presetMinBudget" type="number" min="0"></div><div class="gz-filter-field"><label class="form-label small fw-semibold mb-1">Đến (₫)</label><input class="form-control" id="presetMaxBudget" type="number" min="0"></div><div class="gz-filter-field"><label class="form-label small fw-semibold mb-1">Trạng thái</label><select class="form-select" id="presetStatus"><option value="">Tất cả</option><option value="ACTIVE">Đang hoạt động</option></select></div><div class="gz-filter-actions"><button class="btn btn-primary" type="button" id="presetApply"><i class="fas fa-filter me-1"></i>Lọc</button><button class="btn btn-outline-secondary" type="reset" title="Làm mới"><i class="fas fa-rotate"></i></button></div></form><div class="small text-muted mb-2" id="presetFilterCount"></div>
            <div class="table-responsive">
                <table class="table table-hover align-middle mb-0 gz-preset-table">
                    <thead class="table-light">
                        <tr><th>Mã / Tên cấu hình</th><th>Loại</th><th>Ngân sách</th><th>Tổng giá</th><th>Hiệu năng</th><th>Linh kiện</th><th class="text-end gz-action-column">Thao tác</th></tr>
                    </thead>
                    <tbody>
                        <c:forEach var="v" items="${presets}">
                            <tr data-keyword="${v.row.buildId} ${v.row.name}" data-type="${v.row.type}" data-budget="${v.row.budget}" data-status="ACTIVE">
                                <td><strong>#${v.row.buildId}</strong><div><c:out value="${v.row.name}"/></div></td>
                                <td><c:choose><c:when test="${v.row.type eq 'BY_NEED'}">Theo nhu cầu</c:when><c:when test="${v.row.type eq 'BY_BUDGET'}">Theo ngân sách</c:when><c:when test="${v.row.type eq 'UPGRADABLE'}">Có khả năng nâng cấp</c:when><c:when test="${v.row.type eq 'BY_GAME'}">Theo trò chơi</c:when><c:otherwise>Khác</c:otherwise></c:choose></td>
                                <td class="text-nowrap"><fmt:formatNumber value="${v.row.budget}" type="number" maxFractionDigits="0"/> ₫</td>
                                <td class="text-nowrap fw-semibold"><fmt:formatNumber value="${v.row.totalPrice}" type="number" maxFractionDigits="0"/> ₫</td>
                                <td>${v.row.performanceScore}</td>
                                <td><span class="badge bg-light text-dark">${fn:length(v.parts)} linh kiện</span></td>
                                <td class="text-end gz-preset-actions">
                                    <div class="d-flex justify-content-end align-items-center gap-2 flex-nowrap pe-3">
                                    <button type="button" class="btn btn-sm btn-outline-primary" style="min-width:84px;width:auto;white-space:nowrap" data-bs-toggle="modal" data-bs-target="#presetDetail${v.row.buildId}"><i class="fas fa-eye me-1"></i>Chi tiết</button>
                                    <c:choose>
                                        <c:when test="${canManage}">
                                            <c:if test="${canManageProduct}"><form class="d-inline m-0" method="POST" action="${pageContext.request.contextPath}/admin/pc-presets" onsubmit="return confirm('&#7848;n c&#7845;u h&#236;nh m&#7851;u n&#224;y kh&#7887;i trang kh&#225;ch?' );">
                                                <input type="hidden" name="presetId" value="${v.row.buildId}">
                                                <button type="submit" class="btn btn-sm btn-outline-danger" style="min-width:84px;width:auto;white-space:nowrap"><i class="fas fa-eye-slash me-1"></i>Ẩn mẫu</button>
                                            </form></c:if>
                                        </c:when>
                                        <c:otherwise><span class="text-muted small">Chỉ xem</span></c:otherwise>
                                    </c:choose>
                                    </div>
                                </td>
                            </tr>
                        </c:forEach>
                        <c:if test="${empty presets}">
                            <tr><td colspan="7" class="text-center text-muted py-5">Hiện chưa có cấu hình mẫu hợp lệ. Hệ thống sẽ tạo mẫu khi có đủ linh kiện trong kho.</td></tr>
                        </c:if>
                    </tbody>
                </table>
            </div>
        </div>
    </div>
</div>

    <c:forEach var="v" items="${presets}">
        <div class="modal fade" id="presetDetail${v.row.buildId}" tabindex="-1" aria-hidden="true">
            <div class="modal-dialog modal-lg modal-dialog-scrollable"><div class="modal-content">
                <div class="modal-header"><div><h5 class="modal-title fw-bold">Chi tiết cấu hình #${v.row.buildId}</h5><div class="text-muted small"><c:out value="${v.row.name}"/></div></div><button type="button" class="btn-close" data-bs-dismiss="modal" aria-label="Đóng"></button></div>
                <div class="modal-body">
                    <div class="row g-3 mb-3">
                        <div class="col-md-3"><div class="small text-muted">Loại cấu hình</div><strong><c:out value="${v.row.type}"/></strong></div>
                        <div class="col-md-3"><div class="small text-muted">Ngân sách</div><strong><fmt:formatNumber value="${v.row.budget}" type="number" maxFractionDigits="0"/> ₫</strong></div>
                        <div class="col-md-3"><div class="small text-muted">Tổng giá</div><strong><fmt:formatNumber value="${v.row.totalPrice}" type="number" maxFractionDigits="0"/> ₫</strong></div>
                        <div class="col-md-3"><div class="small text-muted">Hiệu năng</div><strong>${v.row.performanceScore}</strong></div>
                    </div>
                    <h6 class="fw-bold">Danh sách linh kiện</h6>
                    <div class="table-responsive"><table class="table table-sm table-bordered align-middle"><thead><tr><th>#</th><th>Linh kiện</th><th class="text-end">Số lượng</th></tr></thead><tbody><c:forEach var="part" items="${v.parts}"><tr><td><c:out value="${part.partId}"/></td><td><c:out value="${part.partName}"/></td><td class="text-end">${part.quantity}</td></tr></c:forEach></tbody></table></div>
                </div>
                <div class="modal-footer"><button type="button" class="btn btn-secondary" data-bs-dismiss="modal">Đóng</button></div>
            </div></div>
        </div>
    </c:forEach>
<style>
.gz-preset-table{width:100%;min-width:1040px;table-layout:fixed}
.gz-preset-table th:last-child,.gz-preset-table td:last-child{text-align:center!important;width:190px;padding-left:8px!important;padding-right:8px!important}
.gz-preset-table th:nth-last-child(2),.gz-preset-table td:nth-last-child(2){width:150px}
.gz-preset-table td:last-child{overflow:visible!important;text-overflow:clip!important;white-space:nowrap!important}
.gz-preset-table td:last-child .gz-preset-actions{display:flex;justify-content:center;align-items:center;gap:6px;flex-wrap:nowrap;min-width:0}
.gz-preset-table td:last-child .gz-preset-actions .btn{flex:0 0 auto;min-width:76px;max-width:none;white-space:nowrap;overflow:visible;text-overflow:clip}.gz-preset-table td:last-child .gz-preset-actions>div{justify-content:center!important;padding-right:0!important}.gz-preset-table td:last-child form{display:inline-flex;margin:0!important}
.gz-preset-table thead th:last-child{text-align:center!important}
</style>

<script>(function(){var form=document.getElementById("presetFilterForm");if(!form)return;var rows=Array.from(document.querySelectorAll(".gz-preset-table tbody tr[data-keyword]"));var key=document.getElementById("presetKeyword"),type=document.getElementById("presetType"),min=document.getElementById("presetMinBudget"),max=document.getElementById("presetMaxBudget"),status=document.getElementById("presetStatus"),count=document.getElementById("presetFilterCount");function applyPresetFilters(){var q=(key.value||"").trim().toLowerCase(),t=type.value,lo=min.value===""?null:Number(min.value),hi=max.value===""?null:Number(max.value),st=status.value,shown=0;rows.forEach(function(row){var b=Number(row.dataset.budget||0),ok=(!q||(row.dataset.keyword||"").toLowerCase().includes(q))&&(!t||row.dataset.type===t)&&(lo===null||b>=lo)&&(hi===null||b<=hi)&&(!st||row.dataset.status===st);row.hidden=!ok;if(ok)shown++;});if(count)count.textContent="Hiển thị "+shown+" / "+rows.length+" cấu hình";}form.addEventListener("input",applyPresetFilters);form.addEventListener("change",applyPresetFilters);form.addEventListener("reset",function(){setTimeout(applyPresetFilters,0)});document.getElementById("presetApply").addEventListener("click",applyPresetFilters);applyPresetFilters();})();</script>
<jsp:include page="/views/components/footer.jsp" />
