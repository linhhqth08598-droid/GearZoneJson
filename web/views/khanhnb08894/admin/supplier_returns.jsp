<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@ taglib uri="jakarta.tags.core" prefix="c" %>
<%@ taglib uri="jakarta.tags.fmt" prefix="fmt" %>

<jsp:include page="/views/components/admin_header.jsp" />
<jsp:include page="/views/components/admin_sidebar.jsp" />

<div class="gz-admin-head d-flex justify-content-between align-items-center flex-wrap gap-2 mb-4">
    <h1 class="gz-admin-title h2 mb-0"><i class="fas fa-undo me-2 text-danger"></i>Quản lý Trả hàng Nhà Cung Cấp</h1>
    <div>
        <a href="${pageContext.request.contextPath}/admin/purchases" class="btn btn-outline-primary me-2">
            <i class="fas fa-dolly me-1"></i> Đơn Nhập Hàng
        </a>
        <a href="${pageContext.request.contextPath}/admin/inventory" class="btn btn-outline-secondary">
            <i class="fas fa-warehouse me-1"></i> Tồn Kho
        </a>
    </div>
</div>

<c:if test="${not empty sessionScope.message}">
    <div class="alert alert-success alert-dismissible fade show">
        <i class="fas fa-check-circle me-1"></i> <c:out value="${sessionScope.message}"/>
        <button type="button" class="btn-close" data-bs-dismiss="alert"></button>
    </div>
    <c:remove var="message" scope="session"/>
</c:if>
<c:if test="${not empty sessionScope.error}">
    <div class="alert alert-danger alert-dismissible fade show">
        <i class="fas fa-exclamation-circle me-1"></i> <c:out value="${sessionScope.error}"/>
        <button type="button" class="btn-close" data-bs-dismiss="alert"></button>
    </div>
    <c:remove var="error" scope="session"/>
</c:if>
<c:if test="${not empty requestScope.error}">
    <div class="alert alert-warning alert-dismissible fade show">
        <i class="fas fa-exclamation-triangle me-1"></i> <c:out value="${requestScope.error}"/>
        <button type="button" class="btn-close" data-bs-dismiss="alert"></button>
    </div>
</c:if>

<style>
.supplier-return-filters{display:grid;grid-template-columns:minmax(280px,2fr) repeat(2,minmax(190px,1fr));gap:16px;align-items:end}
.supplier-return-filters .filter-field{min-width:0}
.supplier-return-filters > .col-12{grid-column:1 / -1;width:auto;min-width:0}
.supplier-return-filters > .col-12 > span{margin-left:auto;text-align:right;max-width:100%;white-space:normal}
.supplier-return-filters .form-label{white-space:nowrap}
@media(max-width:900px){.supplier-return-filters{grid-template-columns:repeat(2,minmax(0,1fr))}}
@media(max-width:700px){.supplier-return-filters{grid-template-columns:repeat(2,minmax(0,1fr))}}
@media(max-width:480px){.supplier-return-filters{grid-template-columns:1fr}}
</style>
<div class="card shadow-sm border-0 rounded-4 mb-3">
    <div class="card-body p-4">
        <form method="GET" action="${pageContext.request.contextPath}/admin/supplier-returns" class="gz-flatsearch gz-filterbar supplier-return-filters">
            <div class="filter-field">
                <label class="form-label fw-semibold" for="returnKeyword">Tìm kiếm</label>
                <input id="returnKeyword" type="search" name="keyword" class="form-control"
                       value="<c:out value='${filterKeyword}'/>"
                       placeholder="Mã phiếu, tên NCC, mã PO, SKU, tên linh kiện, lý do...">
            </div>
            <div class="filter-field">
                <label class="form-label fw-semibold" for="returnSupplier">Nhà cung cấp</label>
                <select id="returnSupplier" name="supplierId" class="form-select">
                    <option value="">Tất cả NCC</option>
                    <c:forEach var="sup" items="${suppliers}">
                        <option value="${sup.supplierId}" ${filterSupplierId == sup.supplierId ? 'selected' : ''}>
                            <c:out value="${sup.supplierName}"/>
                        </option>
                    </c:forEach>
                </select>
            </div>
            <div class="filter-field">
                <label class="form-label fw-semibold" for="returnStatus">Trạng thái</label>
                <select id="returnStatus" name="status" class="form-select">
                    <option value="">Tất cả trạng thái</option>
                    <option value="PENDING" ${filterStatus == 'PENDING' ? 'selected' : ''}>Chờ xử lý</option>
                    <option value="SENT" ${filterStatus == 'SENT' ? 'selected' : ''}>Đã gửi NCC</option>
                    <option value="COMPLETED" ${filterStatus == 'COMPLETED' ? 'selected' : ''}>Hoàn thành</option>
                    <option value="REJECTED" ${filterStatus == 'REJECTED' ? 'selected' : ''}>Từ chối</option>
                </select>
            </div>
            <div class="filter-field">
                <label class="form-label fw-semibold" for="returnDefect">Loại lỗi</label>
                <select id="returnDefect" name="defectType" class="form-select">
                    <option value="">Tất cả loại lỗi</option>
                    <option value="DEFECTIVE" ${filterDefectType == 'DEFECTIVE' ? 'selected' : ''}>Lỗi kỹ thuật</option>
                    <option value="DAMAGED" ${filterDefectType == 'DAMAGED' ? 'selected' : ''}>Hư hỏng</option>
                    <option value="WRONG_ITEM" ${filterDefectType == 'WRONG_ITEM' ? 'selected' : ''}>Giao sai loại</option>
                    <option value="OTHER" ${filterDefectType == 'OTHER' ? 'selected' : ''}>Khác</option>
                </select>
            </div>
            <div class="filter-field">
                <label class="form-label fw-semibold" for="returnFrom">Từ ngày</label>
                <input id="returnFrom" type="date" name="dateFrom" class="form-control" value="<c:out value='${filterDateFrom}'/>">
            </div>
            <div class="filter-field">
                <label class="form-label fw-semibold" for="returnTo">Đến ngày</label>
                <input id="returnTo" type="date" name="dateTo" class="form-control" value="<c:out value='${filterDateTo}'/>">
            </div>
            <div class="col-12 d-flex gap-2 flex-wrap">
                <button type="submit" class="btn btn-primary"><i class="fas fa-search me-1"></i> Tìm kiếm / Lọc</button>
                <a href="${pageContext.request.contextPath}/admin/supplier-returns" class="btn btn-outline-secondary">
                    <i class="fas fa-undo me-1"></i> Xóa bộ lọc
                </a>
            </div>
        </form>
    </div>
</div>

<div class="card shadow-sm border-0 rounded-4">
    <div class="card-body p-4">
        <div class="d-flex justify-content-between align-items-center mb-3">
            <h5 class="mb-0 fw-bold">Danh sách phiếu trả hàng</h5>
            <span class="badge bg-light text-dark">${returnCount} kết quả</span>
        </div>
        <div class="table-responsive">
            <table class="table table-sm table-hover align-middle mb-0 gz-supplier-return-table">
                <thead class="table-light">
                    <tr>
                        <th>ID</th>
                        <th>Mã Phiếu</th>
                        <th>NCC</th>
                        <th>Đơn PO</th>
                        <th>Linh kiện</th>
                        <th>SL Trả</th>
                        <th>Loại lỗi</th>
                        <th>Lý do</th>
                        <th>Trạng thái</th>
                        <th>Ngày tạo</th>
                        <c:if test="${canManageInventory}"><th class="text-center gz-action-column">Cập nhật</th></c:if>
                    </tr>
                </thead>
                <tbody>
                    <c:forEach var="item" items="${returnList}">
                        <tr>
                            <td>#${item.supplierReturnId}</td>
                            <td class="gz-return-code"><code><c:out value="${item.returnCode}"/></code></td>
                            <td class="fw-semibold">NCC #<c:out value="${item.supplierId}"/></td>
                            <td>
                                <a href="${pageContext.request.contextPath}/admin/purchase-detail?poId=${item.poId}" class="text-decoration-none fw-semibold">
                                    PO #<c:out value="${item.poId}"/>
                                </a>
                            </td>
                            <td>Part #<c:out value="${item.partId}"/></td>
                            <td class="fw-bold text-danger text-center gz-return-qty">-<c:out value="${item.quantity}"/></td>
                            <td>
                                <c:choose>
                                    <c:when test="${item.defectType == 'DEFECTIVE'}"><span class="badge bg-secondary">Lỗi kỹ thuật</span></c:when>
                                    <c:when test="${item.defectType == 'DAMAGED'}"><span class="badge bg-warning text-dark">Móp méo / Hư hỏng</span></c:when>
                                    <c:when test="${item.defectType == 'WRONG_ITEM'}"><span class="badge bg-info text-dark">Giao sai loại</span></c:when>
                                    <c:otherwise><span class="badge bg-secondary"><c:out value="${item.defectType}"/></span></c:otherwise>
                                </c:choose>
                            </td>
                            <td><small><c:out value="${empty item.reason ? '-' : item.reason}"/></small></td>
                            <td>
                                <c:choose>
                                    <c:when test="${item.status == 'COMPLETED'}"><span class="badge bg-success">Hoàn thành</span></c:when>
                                    <c:when test="${item.status == 'SENT'}"><span class="badge bg-primary">Đã gửi NCC</span></c:when>
                                    <c:when test="${item.status == 'REJECTED'}"><span class="badge bg-danger">Từ chối</span></c:when>
                                    <c:otherwise><span class="badge bg-warning text-dark">Chờ xử lý</span></c:otherwise>
                                </c:choose>
                            </td>
                            <td><small><fmt:formatDate value="${item.createdAt}" pattern="dd/MM/yyyy"/></small></td>
                            <c:if test="${canManageInventory}"><td class="text-center">
                                <c:choose>
                                    <c:when test="${item.status == 'COMPLETED' or item.status == 'REJECTED'}">
                                        <span class="text-muted small">Đã khóa</span>
                                    </c:when>
                                    <c:otherwise>
                                        <c:if test="${canManageInventory}"><form action="${pageContext.request.contextPath}/admin/supplier-returns" method="POST" class="gz-return-update-form">
                                            <input type="hidden" name="action" value="updateStatus">
                                            <input type="hidden" name="returnId" value="${item.supplierReturnId}">
                                            <select name="status" class="form-select form-select-sm">
                                                <c:if test="${item.status == 'PENDING'}">
                                                    <option value="PENDING" selected>Chờ xử lý</option>
                                                    <option value="SENT">Đã gửi NCC</option>
                                                </c:if>
                                                <c:if test="${item.status == 'PENDING' or item.status == 'SENT'}">
                                                    <option value="COMPLETED" ${item.status == 'SENT' ? 'selected' : ''}>Hoàn thành</option>
                                                    <option value="REJECTED">Từ chối</option>
                                                </c:if>
                                            </select>
                                            <button type="submit" class="btn btn-sm btn-outline-primary">Lưu</button>
                                        </form></c:if>
                                    </c:otherwise>
                                </c:choose>
                            </td></c:if>
                        </tr>
                    </c:forEach>
                    <c:if test="${empty returnList}">
                        <tr><td colspan="${canManageInventory ? 11 : 10}" class="text-center text-muted py-4">Chưa có phiếu trả hàng nhà cung cấp nào.</td></tr>
                    </c:if>
                </tbody>
            </table>
        </div>
    </div>
</div>

<script>
(function(){
    var form=document.querySelector('.supplier-return-filters');
    var from=document.getElementById('returnFrom');
    var to=document.getElementById('returnTo');
    if(!form||!from||!to)return;
    function syncBounds(){
        to.min=from.value||'';
        from.max=to.value||'';
    }
    from.addEventListener('change',function(){syncBounds();});
    to.addEventListener('change',function(){syncBounds();});
    form.addEventListener('submit',function(e){
        if(from.value&&to.value&&from.value>to.value){
            e.preventDefault();
            alert('Ngày Từ ngày không được lớn hơn Đến ngày.');
            from.focus();
        }
    });
    syncBounds();
})();
</script>
<style>.gz-supplier-return-table{width:100%;table-layout:fixed;font-size:.82rem}.gz-supplier-return-table th,.gz-supplier-return-table td{padding:.45rem .35rem;vertical-align:middle;overflow-wrap:anywhere}.gz-supplier-return-table th:nth-child(1){width:4%}.gz-supplier-return-table th:nth-child(2){width:15%}.gz-supplier-return-table th:nth-child(3){width:7%}.gz-supplier-return-table th:nth-child(4){width:6%}.gz-supplier-return-table th:nth-child(5){width:6%}.gz-supplier-return-table th:nth-child(6){width:4%}.gz-supplier-return-table th:nth-child(7){width:9%}.gz-supplier-return-table th:nth-child(8){width:11%}.gz-supplier-return-table th:nth-child(9){width:9%}.gz-supplier-return-table th:nth-child(10){width:7%}.gz-supplier-return-table th:nth-child(11){width:22%}.gz-return-code{white-space:nowrap}.gz-return-code code{font-size:.76rem;white-space:nowrap}.gz-return-qty{white-space:nowrap}.gz-return-update-form{display:flex;align-items:center;justify-content:center;gap:5px;min-width:0}.gz-return-update-form select{width:118px;min-width:0}.gz-return-update-form button{flex:0 0 auto;white-space:nowrap;padding:.25rem .45rem}</style>
<jsp:include page="/views/components/footer.jsp" />
