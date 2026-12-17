<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@ taglib uri="jakarta.tags.core" prefix="c" %>
<%@ taglib uri="jakarta.tags.fmt" prefix="fmt" %>

<jsp:include page="/views/components/admin_header.jsp" />
<jsp:include page="/views/components/admin_sidebar.jsp" />

<div class="container-fluid">
    <div class="gz-admin-head d-flex flex-column align-items-stretch mb-3 gap-2">
        <h3 class="gz-admin-title fw-bold mb-0"><i class="fas fa-tools text-primary me-2"></i>Quản lý lắp ráp & bảo dưỡng PC</h3>
        <style>
.assembly-admin-filters{display:grid;grid-template-columns:minmax(230px,2fr) repeat(4,minmax(145px,1fr)) auto;gap:12px;align-items:end}
.assembly-admin-filters .filter-field{min-width:0}
.assembly-admin-filters .form-label{font-size:.82rem;font-weight:600;margin-bottom:.35rem}
.assembly-admin-filter-actions{display:flex;gap:8px}
@media(max-width:1200px){.assembly-admin-filters{grid-template-columns:repeat(3,minmax(0,1fr))}}
@media(max-width:700px){.assembly-admin-filters{grid-template-columns:repeat(2,minmax(0,1fr))}}
@media(max-width:480px){.assembly-admin-filters{grid-template-columns:1fr}}
</style>
<div class="card border-0 shadow-sm rounded-4"><div class="card-body p-3">
<form method="GET" action="${pageContext.request.contextPath}/admin/assembly" class="gz-flatsearch gz-filterbar assembly-admin-filters">
<div class="filter-field"><label class="form-label" for="adminAssemblyKeyword">Tìm kiếm đơn lắp ráp</label><input id="adminAssemblyKeyword" type="search" name="keyword" class="form-control" value="${keyword}" placeholder="Mã đơn, khách hàng, SĐT..."></div>
<div class="filter-field"><label class="form-label" for="adminAssemblyStatus">Trạng thái</label><select id="adminAssemblyStatus" name="status" class="form-select"><option value="">Tất cả trạng thái</option><option value="SCHEDULED" ${status == 'SCHEDULED' ? 'selected' : ''}>Chờ xác nhận lịch</option><option value="CONFIRMED" ${status == 'CONFIRMED' ? 'selected' : ''}>Đã xác nhận lịch</option><option value="IN_PROGRESS" ${status == 'IN_PROGRESS' ? 'selected' : ''}>Đang thực hiện</option><option value="TESTING" ${status == 'TESTING' ? 'selected' : ''}>Đang kiểm tra</option><option value="COMPLETED" ${status == 'COMPLETED' ? 'selected' : ''}>Hoàn tất</option><option value="HANDED_OVER" ${status == 'HANDED_OVER' ? 'selected' : ''}>Đã bàn giao</option><option value="CANCELLED" ${status == 'CANCELLED' ? 'selected' : ''}>Đã hủy</option></select></div>
<div class="filter-field"><label class="form-label" for="adminAssemblyFrom">Từ ngày hẹn</label><input id="adminAssemblyFrom" type="date" name="from" class="form-control" value="${from}"></div>
<div class="filter-field"><label class="form-label" for="adminAssemblyTo">Đến ngày hẹn</label><input id="adminAssemblyTo" type="date" name="to" class="form-control" value="${to}"></div>
<div class="filter-field"><label class="form-label" for="adminAssemblyRating">Đánh giá</label><select id="adminAssemblyRating" name="rating" class="form-select"><option value="">Tất cả</option><option value="unrated" ${rating == 'unrated' ? 'selected' : ''}>Chưa đánh giá</option><c:forEach var="star" begin="1" end="5"><option value="${star}" ${rating == star ? 'selected' : ''}>${star} sao</option></c:forEach></select></div>
<div class="assembly-admin-filter-actions"><button type="submit" class="btn btn-primary"><i class="fas fa-search me-1"></i>Lọc</button><a href="${pageContext.request.contextPath}/admin/assembly" class="btn btn-outline-secondary">Xóa</a></div>
</form></div></div>
    </div>

    <c:if test="${not empty sessionScope.message}">
        <div class="alert alert-success alert-dismissible fade show assembly-flash" style="position:relative;padding-right:3rem;"><c:out value="${sessionScope.message}"/><button type="button" class="btn-close" data-bs-dismiss="alert" style="position:absolute;top:.75rem;right:.75rem;"></button></div>
        <c:remove var="message" scope="session"/>
    </c:if>
    <c:if test="${not empty sessionScope.error}">
        <div class="alert alert-danger alert-dismissible fade show assembly-flash" style="position:relative;padding-right:3rem;"><c:out value="${sessionScope.error}"/><button type="button" class="btn-close" data-bs-dismiss="alert" style="position:absolute;top:.75rem;right:.75rem;"></button></div>
        <c:remove var="error" scope="session"/>
    </c:if>

    <div class="card border-0 shadow-sm rounded-4"><div class="card-body p-3">
        <div class="table-responsive">
            <table class="table table-hover align-middle gz-table-row-auto gz-assembly-table">
                <thead class="table-light"><tr><th>#</th><th>Kh&#225;ch h&#224;ng</th><th>H&#236;nh th&#7913;c</th><th>Ghi ch&#250;</th><th>Ngu&#7891;n</th><th class="text-end">Ph&#237;</th><th>Ng&#224;y h&#7865;n</th><th>K&#7929; thu&#7853;t vi&#234;n</th><th>&#272;&#225;nh gi&#225;</th><th>Tr&#7841;ng th&#225;i</th><th class="text-center gz-action-column" style="width:110px">Thao t&#225;c</th></tr></thead>
                <tbody>
                    <c:forEach var="r" items="${rows}">
                        <tr>
                            <td class="fw-bold">${r.assemblyId}</td>
                            <td><c:out value="${r.customerName}"/><div class="small text-muted"><c:out value="${r.phone}"/></div></td>
                            <td class="gz-assembly-type-cell"><div class="gz-assembly-type-label"><c:out value="${r.typeLabel}"/></div></td>
                            <td class="gz-assembly-note-cell"><c:if test="${not empty r.note}"><div class="small text-muted gz-note-2l gz-assembly-type-note" title="<c:out value='${r.note}'/>"><c:out value="${r.note}"/></div></c:if><c:if test="${empty r.note}"><span class="small text-muted">—</span></c:if></td>
                            <td class="small"><c:if test="${not empty r.orderId}">Đơn #${r.orderId}</c:if><c:if test="${not empty r.buildId}"> Cấu hình #${r.buildId}</c:if></td>
                            <td class="text-end"><fmt:formatNumber value="${r.fee}" type="number" maxFractionDigits="0"/> ₫</td>
                            <td><fmt:formatDate value="${r.scheduledDate}" pattern="dd/MM/yyyy HH:mm"/></td>
                            <td><c:out value="${empty r.technicianName ? '—' : r.technicianName}"/></td>
                            <td><c:choose><c:when test="${not empty r.customerRating}"><span class="text-warning fw-bold">${r.customerRating}/5 <i class="fas fa-star"></i></span></c:when><c:otherwise><span class="text-muted small">Ch&#432;a &#273;&#225;nh gi&#225;</span></c:otherwise></c:choose></td>
                            <td><span class="badge ${r.status == 'SCHEDULED' ? 'bg-warning text-dark' : (r.status == 'CANCELLED' ? 'bg-danger' : 'bg-info text-dark')}"><c:choose><c:when test="${r.status == 'SCHEDULED'}">Chờ xác nhận lịch</c:when><c:when test="${r.status == 'CONFIRMED'}">Đã xác nhận lịch</c:when><c:when test="${r.status == 'IN_PROGRESS'}">Đang thực hiện</c:when><c:when test="${r.status == 'TESTING'}">Đang kiểm tra</c:when><c:when test="${r.status == 'COMPLETED'}">Hoàn tất</c:when><c:when test="${r.status == 'HANDED_OVER'}">Đã bàn giao</c:when><c:when test="${r.status == 'CANCELLED'}">Đã hủy</c:when><c:otherwise>Khác</c:otherwise></c:choose></span></td>
                            <td class="text-center">
<a class="btn btn-sm btn-outline-primary" href="${pageContext.request.contextPath}/admin/assembly?id=${r.assemblyId}"><i class="fas fa-eye me-1"></i>Chi ti&#7871;t</a>
</td>
                        </tr>
                    </c:forEach>
                    <c:if test="${empty rows}"><tr><td colspan="11" class="text-center text-muted py-4">Chưa có đơn dịch vụ nào.</td></tr></c:if>
                </tbody>
            </table>
        </div>
        <jsp:include page="/views/components/pagination.jsp"><jsp:param name="url" value="${paginationUrl}"/></jsp:include>
    </div></div>
</div>

<jsp:include page="/views/components/footer.jsp" />
