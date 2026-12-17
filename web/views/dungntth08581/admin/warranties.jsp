<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@ taglib uri="jakarta.tags.core" prefix="c" %>
<%@ taglib uri="jakarta.tags.fmt" prefix="fmt" %>
<%@ taglib uri="jakarta.tags.functions" prefix="fn" %>
<fmt:setTimeZone value="Asia/Ho_Chi_Minh"/>

<jsp:include page="/views/components/admin_header.jsp" />
<jsp:include page="/views/components/admin_sidebar.jsp" />

<style>
.warranty-claims-table{table-layout:fixed;width:100%}.warranty-claims-table th,.warranty-claims-table td{vertical-align:middle}.warranty-fault-summary{display:block;max-width:100%;overflow:hidden;text-overflow:ellipsis;white-space:nowrap}.warranty-claims-table .warranty-actions{width:112px;white-space:nowrap}.warranty-claims-table .warranty-status{width:130px}.warranty-claims-table .warranty-fault{width:22%}.warranty-claims-table .warranty-part{width:23%}.warranty-claims-table .warranty-customer{width:15%}
.gz-warranty-toast{position:fixed;top:84px;right:24px;z-index:1090;display:flex;align-items:center;gap:12px;max-width:min(440px,calc(100vw - 32px));padding:14px 18px;border-radius:14px;box-shadow:0 12px 34px rgba(15,23,42,.2);background:#fff;border-left:5px solid #198754;transition:opacity .25s ease,transform .25s ease}.gz-warranty-toast.error{border-left-color:#dc3545}.gz-warranty-toast.is-hidden{opacity:0;transform:translateY(-8px);pointer-events:none}.gz-warranty-toast .toast-message{flex:1;overflow-wrap:anywhere}.gz-warranty-toast .toast-close{border:0;background:transparent;font-size:1.2rem;line-height:1;color:#64748b}
.warranty-issued-table{width:100%;table-layout:fixed}.warranty-issued-table th:nth-child(1){width:17%}.warranty-issued-table th:nth-child(2){width:18%}.warranty-issued-table th:nth-child(3){width:23%}.warranty-issued-table th:nth-child(4){width:12%}.warranty-issued-table th:nth-child(5){width:17%}.warranty-issued-table th:nth-child(6){width:13%}.warranty-issued-table td{overflow-wrap:anywhere}</style>
<div class="container-fluid">
    <div class="gz-admin-head mb-2">
        <h3 class="gz-admin-title fw-bold mb-0"><i class="fas fa-shield-halved text-primary me-2"></i>Quản lý Bảo hành</h3>
    </div>
<form method="GET" action="${pageContext.request.contextPath}/admin/warranty" id="warrantyFilterForm" class="gz-flatsearch gz-filterbar mb-3">
        <input type="hidden" name="tab" id="warrantyFilterTab" value="${activeTab}">
        <div class="gz-warranty-filter-grid">
        <div class="gz-filter-field gz-filter-search warranty-keyword"><label for="warrantyKeyword" class="form-label">Tìm mã phiếu / Serial / Khách / SĐT</label><input id="warrantyKeyword" type="search" name="keyword" class="form-control" value="<c:out value='${keyword}'/>" placeholder="Mã phiếu, S/N, tên, số điện thoại"></div>
            <div class="gz-filter-field"><label class="form-label">Danh mục</label><select name="categoryId" class="form-select"><option value="">Tất cả danh mục</option><c:forEach var="cat" items="${categories}"><option value="${cat.categoryId}" ${categoryFilter == cat.categoryId ? 'selected' : ''}><c:out value="${cat.categoryName}"/></option></c:forEach></select></div>
            <div class="gz-filter-field warranty-brand"><label class="form-label" for="warrantyBrandFilter">Hãng sản xuất</label><select id="warrantyBrandFilter" name="brandId" class="form-select"><option value="">Tất cả hãng</option><c:forEach var="brand" items="${brands}"><option value="${brand.brandId}" ${brandFilter == brand.brandId ? 'selected' : ''}><c:out value="${brand.brandName}"/></option></c:forEach></select></div>
            <div class="gz-filter-field warranty-series"><label class="form-label" for="warrantySeriesFilter">Dòng sản phẩm</label><select id="warrantySeriesFilter" name="seriesId" class="form-select"><option value="">Tất cả dòng sản phẩm</option><c:forEach var="series" items="${seriesList}"><option value="${series.seriesId}" data-brand-id="${series.brandId}" ${seriesFilter == series.seriesId ? 'selected' : ''}><c:out value="${series.brandName}"/> &mdash; <c:out value="${series.seriesName}"/></option></c:forEach></select></div>
            <div class="gz-filter-field warranty-status"><label class="form-label">Trạng thái</label><select name="status" class="form-select">
                <option value="">Tất cả trạng thái</option><option value="ACTIVE" ${status == 'ACTIVE' ? 'selected' : ''}>Còn hiệu lực</option><option value="EXPIRED" ${status == 'EXPIRED' ? 'selected' : ''}>Hết hạn</option><option value="RETURNED" ${status == 'RETURNED' ? 'selected' : ''}>Đã hoàn trả</option><option value="PENDING" ${status == 'PENDING' ? 'selected' : ''}>Chờ tiếp nhận</option><option value="RECEIVED" ${status == 'RECEIVED' ? 'selected' : ''}>Đã tiếp nhận</option><option value="APPROVED" ${status == 'APPROVED' ? 'selected' : ''}>Đã duyệt tiếp nhận</option><option value="AT_SERVICE_CENTER" ${status == 'AT_SERVICE_CENTER' ? 'selected' : ''}>Đang gửi bảo hành hãng</option><option value="REPAIRED" ${status == 'REPAIRED' ? 'selected' : ''}>Đã sửa chữa</option><option value="REPLACED" ${status == 'REPLACED' ? 'selected' : ''}>Đã đổi mới</option><option value="REJECTED" ${status == 'REJECTED' ? 'selected' : ''}>Từ chối bảo hành</option><option value="COMPLETED" ${status == 'COMPLETED' ? 'selected' : ''}>Hoàn tất</option>
            </select></div>
            <div class="gz-filter-field warranty-date"><label class="form-label">Từ ngày</label><input type="date" name="fromDate" class="form-control" value="${fromDate}"></div>
            <div class="gz-filter-field warranty-date"><label class="form-label">Đến ngày</label><input type="date" name="toDate" class="form-control" value="${toDate}"></div>
            <div class="gz-filter-actions"><button class="btn btn-primary" type="submit"><i class="fas fa-filter me-1"></i>Lọc</button><a class="btn gz-filter-reset" href="${pageContext.request.contextPath}/admin/warranty?tab=${activeTab}" aria-label="Đặt lại bộ lọc" title="Đặt lại bộ lọc"><i class="fas fa-rotate-left"></i></a></div>
        </div>
    </form>

    <c:if test="${not empty sessionScope.message}">
        <div class="gz-warranty-toast" data-gz-toast role="status"><i class="fas fa-circle-check text-success"></i><span class="toast-message"><c:out value="${sessionScope.message}"/></span><button type="button" class="toast-close" aria-label="Đóng" onclick="this.closest('[data-gz-toast]').remove()">&times;</button></div>
        <c:remove var="message" scope="session"/>
    </c:if>
    <c:if test="${not empty sessionScope.error}">
        <div class="gz-warranty-toast error" data-gz-toast role="alert"><i class="fas fa-circle-exclamation text-danger"></i><span class="toast-message"><c:out value="${sessionScope.error}"/></span><button type="button" class="toast-close" aria-label="Đóng" onclick="this.closest('[data-gz-toast]').remove()">&times;</button></div>
        <c:remove var="error" scope="session"/>
    </c:if>


    <div class="row g-3 mb-4">
        <div class="col-lg-6">
            <div class="card border-0 shadow-sm rounded-4 h-100">
                <div class="card-body p-3">
                    <h6 class="fw-bold mb-2"><i class="fas fa-calendar-check text-primary me-1"></i>Thiết lập hạn bảo hành theo danh mục</h6>
                    <c:if test="${canManageTech}"><form method="POST" action="${pageContext.request.contextPath}/admin/warranty" class="d-flex gap-2 flex-wrap">
                        <input type="hidden" name="action" value="setCategoryPolicy">
                        <input type="hidden" name="statusFilter" value="${status}">
                        <select name="categoryId" class="form-select form-select-sm" style="max-width: 220px;" required>
                            <option value="">-- Chọn danh mục --</option>
                            <c:forEach var="cat" items="${categories}">
                                <option value="${cat.categoryId}"><c:out value="${cat.categoryName}"/></option>
                            </c:forEach>
                        </select>
                        <input type="number" name="warrantyMonths" class="form-control form-control-sm" style="max-width: 110px;" min="0" max="120" value="24" placeholder="Tháng" required>
                        <button type="submit" class="btn btn-sm btn-primary">Lưu chính sách</button>
                    </form></c:if>
                </div>
            </div>
        </div>
        <div class="col-lg-6">
            <div class="card border-0 shadow-sm rounded-4 h-100">
                <div class="card-body p-3">
                    <h6 class="fw-bold mb-2"><i class="fas fa-file-circle-plus text-success me-1"></i>Phát hành phiếu bảo hành điện tử theo Đơn hàng</h6>
                    <c:if test="${canManageTech}"><form method="POST" action="${pageContext.request.contextPath}/admin/warranty" class="d-flex gap-2">
                        <input type="hidden" name="action" value="issueOrder">
                        <input type="hidden" name="statusFilter" value="${status}">
                        <input type="number" name="orderId" class="form-control form-control-sm" style="max-width: 180px;" min="1" placeholder="Nhập Order ID..." required>
                        <button type="submit" class="btn btn-sm btn-success">Phát hành phiếu BH</button>
                    </form></c:if>
                </div>
            </div>
        </div>
    </div>

    <div class="card border-0 shadow-sm rounded-4 mb-4">
        <div class="card-body p-3">
            <h6 class="fw-bold mb-2"><i class="fas fa-industry text-primary me-1"></i>Cấu hình tiêu chuẩn & điều kiện bảo hành theo Hãng sản xuất</h6>
            <c:if test="${canManageTech}"><form method="POST" action="${pageContext.request.contextPath}/admin/warranty" class="row g-3">
                <input type="hidden" name="action" value="setBrandPolicy">
                <input type="hidden" name="statusFilter" value="${status}">
                <div class="col-md-4">
                    <label class="form-label small fw-semibold">Hãng sản xuất</label>
                    <select name="brandId" class="form-select" required>
                        <option value="">-- Chọn hãng --</option>
                        <c:forEach var="brand" items="${brands}"><option value="${brand.brandId}"><c:out value="${brand.brandName}"/></option></c:forEach>
                    </select>
                </div>
                <div class="col-md-4">
                    <label class="form-label small fw-semibold">Trung tâm bảo hành / Địa chỉ tiếp nhận</label>
                    <input type="text" name="warrantyServiceCenter" class="form-control" maxlength="500" placeholder="Tên trung tâm, địa chỉ hoặc URL">
                </div>
                <div class="col-12 col-md-6">
                    <label class="form-label small fw-semibold">Tiêu chuẩn bảo hành của hãng</label>
                    <textarea name="warrantyPolicy" class="form-control" rows="3" minlength="20" maxlength="3000" required placeholder="Nhập điều kiện tiếp nhận, thời hạn và quy trình bảo hành của hãng..."></textarea>
                </div>
                <div class="col-12 col-md-6">
                    <label class="form-label small fw-semibold">Điều kiện loại trừ / Từ chối</label>
                    <textarea name="warrantyExclusions" class="form-control" rows="3" minlength="10" maxlength="2000" required placeholder="Ví dụ: cháy nổ, vào nước, mất tem, móp méo..."></textarea>
                </div>
                <div class="col-12 text-end"><button type="submit" class="btn btn-primary">Lưu tiêu chuẩn bảo hành theo hãng</button></div>
            </form></c:if>
        </div>
    </div>

    <!-- Danh sách phiếu bảo hành điện tử đã phát hành -->
    <ul class="nav nav-tabs mb-3" id="warrantyTabs">
<li class="nav-item"><button type="button" class="nav-link active" data-warranty-tab="issued">Phi&#7871;u b&#7843;o h&#224;nh &#273;&#227; ph&#225;t h&#224;nh</button></li>
<li class="nav-item"><button type="button" class="nav-link" data-warranty-tab="claims">Y&#234;u c&#7847;u b&#7843;o h&#224;nh</button></li>
</ul>
<div id="issuedWarrantyCard" class="card border-0 shadow-sm rounded-4 mb-4">
        <div class="card-header bg-white fw-bold py-3">
            <i class="fas fa-certificate text-success me-2"></i>Phiếu bảo hành điện tử đã phát hành
            <span class="badge bg-success ms-2">${fn:length(issuedWarranties)}</span>
        </div>
        <div class="card-body p-3">
            <div class="table-responsive">
                <table class="table table-hover align-middle warranty-issued-table">
                    <thead class="table-light"><tr><th>Mã phiếu</th><th>Khách hàng</th><th>Linh kiện / Serial</th><th>Đơn hàng</th><th>Thời hạn</th><th>Trạng thái</th></tr></thead>
                    <tbody>
                        <c:forEach var="w" items="${issuedWarranties}">
                            <tr>
                                <td class="fw-semibold"><c:out value="${w.warrantyCode}"/></td>
                                <td><c:out value="${w.customerName}"/><div class="small text-muted"><c:out value="${w.customerEmail}"/></div></td>
                                <td><c:out value="${w.partName}"/><div class="small text-muted">S/N: <c:out value="${w.serialNumber}"/></div></td>
                                <td><a href="${pageContext.request.contextPath}/admin/order?id=${w.orderId}"><c:out value="${w.orderCode}"/></a></td>
                                <td class="small"><fmt:formatDate value="${w.startDate}" pattern="dd/MM/yyyy"/> – <fmt:formatDate value="${w.endDate}" pattern="dd/MM/yyyy"/></td>
                                <td><span class="badge ${w.status == 'ACTIVE' ? 'bg-success' : (w.status == 'RETURNED' ? 'bg-warning text-dark' : 'bg-secondary')}"><c:choose><c:when test="${w.status == 'ACTIVE'}">Còn hiệu lực</c:when><c:when test="${w.status == 'EXPIRED'}">Hết hạn</c:when><c:when test="${w.status == 'RETURNED'}">Đã hoàn trả</c:when><c:otherwise><c:out value="${w.status}"/></c:otherwise></c:choose></span></td>
                            </tr>
                        </c:forEach>
                        <c:if test="${empty issuedWarranties}">
                            <tr><td colspan="6" class="text-center text-muted py-4">Chưa có phiếu bảo hành điện tử nào được phát hành.</td></tr>
                        </c:if>
                    </tbody>
                </table>
            </div>
            <c:set var="pagination" value="${issuedPagination}" scope="request"/>
            <jsp:include page="/views/components/pagination.jsp"><jsp:param name="url" value="${issuedPaginationUrl}"/><jsp:param name="pageParam" value="issuedPage"/></jsp:include>
        </div>
    </div>

    <!-- Danh sách yêu cầu bảo hành (khách đã gửi) -->
    <div id="warrantyClaimsCard" class="card border-0 shadow-sm rounded-4 d-none">
        <div class="card-body p-3">
            <div class="table-responsive">
                <table class="table table-hover align-middle warranty-claims-table">
                    <thead class="table-light">
                        <tr>
                            <th style="width:54px">#</th>
                            <th class="warranty-customer">Khách hàng</th>
                            <th class="warranty-part">Linh kiện & Serial</th>
                            <th class="warranty-fault">Mô tả lỗi</th>
                            <th class="warranty-status">Trạng thái</th>
                            <th class="warranty-actions gz-action-column">Xử lý</th>
                        </tr>
                    </thead>
                    <tbody>
                        <c:forEach var="c" items="${claims}">
                            <tr>
                                <td class="fw-bold">#${c.claimId}</td>
                                <td>
                                    <div class="fw-semibold"><c:out value="${c.customerName}"/></div>
                                    <div class="small text-muted"><c:out value="${c.customerPhone}"/></div>
                                </td>
                                <td>
                                    <div class="fw-semibold"><c:out value="${c.partName}"/></div>
                                    <div class="small text-muted"><c:choose><c:when test="${not empty c.replacementSerialNumber and c.replacementSerialNumber != c.serialNumber}">Serial tiếp nhận (lỗi): </c:when><c:otherwise>Serial: </c:otherwise></c:choose><c:out value="${c.serialNumber}"/></div>
                                    <c:if test="${not empty c.replacementSerialNumber and c.replacementSerialNumber != c.serialNumber}"><div class="small text-success fw-semibold">Serial đổi mới: <c:out value="${c.replacementSerialNumber}"/></div></c:if>
                                    <div class="small text-muted">Hạn: <fmt:formatDate value="${c.endDate}" pattern="dd/MM/yyyy"/></div>
                                </td>
                                <td><span class="warranty-fault-summary" title="<c:out value='${c.faultDescription}'/>"><c:out value="${c.faultDescription}"/></span></td>
                                <td>
                                    <span class="badge ${c.status == 'COMPLETED' ? 'bg-success' : (c.status == 'REJECTED' ? 'bg-danger' : 'bg-warning text-dark')}">
                                        <c:choose>
                                            <c:when test="${c.status == 'APPROVED'}">Đã duyệt tiếp nhận</c:when>
                                            <c:when test="${c.status == 'AT_SERVICE_CENTER'}">Đang gửi bảo hành hãng</c:when>
                                            <c:when test="${c.status == 'REPLACED'}">Đã đổi mới</c:when>
                                            <c:when test="${c.status == 'REJECTED'}">Từ chối bảo hành</c:when>
                                            <c:when test="${c.status == 'PENDING'}">Chờ tiếp nhận</c:when>
                                            <c:when test="${c.status == 'REPAIRED'}">Đã sửa chữa</c:when>
                                            <c:when test="${c.status == 'COMPLETED'}">Hoàn tất</c:when>
                                            <c:otherwise><c:out value="${c.status}"/></c:otherwise>
                                        </c:choose>
                                    </span>
                                </td>
                                <td class="text-center warranty-actions"><button type="button" class="btn btn-sm btn-outline-primary" data-bs-toggle="modal" data-bs-target="#warrantyClaimModal-${c.claimId}"><i class="fas fa-eye me-1"></i>Chi tiết</button></td>
                            </tr>
                        </c:forEach>
                        <c:if test="${empty claims}">
                            <tr><td colspan="6" class="text-center text-muted py-4">Chưa có yêu cầu bảo hành nào.</td></tr>
                        </c:if>
                    </tbody>
                </table>
            </div>
            <c:set var="pagination" value="${claimsPagination}" scope="request"/>
            <jsp:include page="/views/components/pagination.jsp"><jsp:param name="url" value="${claimsPaginationUrl}"/><jsp:param name="pageParam" value="claimsPage"/></jsp:include>
        </div>
    </div>
</div>

<c:forEach var="c" items="${claims}">
<div class="modal fade" id="warrantyClaimModal-${c.claimId}" tabindex="-1" aria-hidden="true"><div class="modal-dialog modal-lg modal-dialog-centered modal-dialog-scrollable"><div class="modal-content border-0 shadow rounded-4">
<div class="modal-header"><div><h5 class="modal-title fw-bold">Chi tiết yêu cầu bảo hành #${c.claimId}</h5><div class="small text-muted"><c:out value="${c.customerName}"/> · <c:out value="${c.partName}"/></div><div class="small mt-1">Serial tiếp nhận (lỗi): <strong><c:out value="${c.serialNumber}"/></strong><c:if test="${not empty c.replacementSerialNumber and c.replacementSerialNumber != c.serialNumber}"> · Serial đổi mới: <strong class="text-success"><c:out value="${c.replacementSerialNumber}"/></strong></c:if></div></div><button type="button" class="btn-close" data-bs-dismiss="modal"></button></div>
<div class="modal-body"><div class="row g-3 mb-3">
<div class="col-md-6"><strong>Khách hàng:</strong> <c:out value="${c.customerName}"/><br><strong>Điện thoại:</strong> <c:out value="${c.customerPhone}"/><br><strong>Đơn hàng gốc:</strong> <a href="${pageContext.request.contextPath}/admin/order?id=${c.orderId}"><c:out value="${c.orderCode}"/></a><br><strong>Ngày mua:</strong> <fmt:formatDate value="${c.purchaseDate}" pattern="dd/MM/yyyy HH:mm"/></div>
<div class="col-md-6"><strong>Linh kiện:</strong> <c:out value="${c.partName}"/><br><strong>Serial tiếp nhận (lỗi):</strong> <c:out value="${c.serialNumber}"/><c:if test="${not empty c.replacementSerialNumber and c.replacementSerialNumber != c.serialNumber}"><br><strong>Serial đổi mới:</strong> <span class="text-success fw-semibold"><c:out value="${c.replacementSerialNumber}"/></span></c:if><br><strong>Hãng:</strong> <c:out value="${c.brandName}"/><br><strong>Hạn bảo hành:</strong> <fmt:formatDate value="${c.endDate}" pattern="dd/MM/yyyy"/></div>
<div class="col-md-6"><strong>Lịch hẹn khách:</strong> <c:out value="${c.appointmentDate}"/> · <c:out value="${c.appointmentSlot}"/></div>
<div class="col-md-6"><strong>Hình thức:</strong> <c:choose><c:when test="${c.appointmentMethod == 'STORE'}">Mang trực tiếp</c:when><c:when test="${c.appointmentMethod == 'COURIER'}">Chuyển phát nhanh</c:when><c:otherwise>Chưa có</c:otherwise></c:choose></div>
<div class="col-12"><strong>Tiêu chuẩn hãng:</strong> <c:out value="${c.warrantyPolicy}"/><br><strong>Điều kiện loại trừ:</strong> <c:out value="${c.warrantyExclusions}"/></div>
<div class="col-12"><strong>Mô tả lỗi:</strong><div class="border rounded p-2 bg-light"><c:out value="${c.faultDescription}"/></div></div>
<c:if test="${not empty c.receivedCondition}"><div class="col-12"><strong>Tình trạng tiếp nhận:</strong> <c:out value="${c.receivedCondition}"/></div></c:if>
<c:if test="${not empty c.serviceCenterName}"><div class="col-12"><strong>Trung tâm bảo hành:</strong> <c:out value="${c.serviceCenterName}"/></div></c:if>
<c:if test="${not empty c.resolutionNote}"><div class="col-12"><strong>Kết quả:</strong> <c:out value="${c.resolutionNote}"/></div></c:if>
<c:if test="${not empty c.rejectionReason}"><div class="col-12 text-danger"><strong>Lý do từ chối:</strong> <c:out value="${c.rejectionReason}"/></div></c:if>
<div class="col-12"><strong>Trạng thái:</strong> <span class="badge bg-secondary">
<c:choose><c:when test="${c.status == 'APPROVED'}">Đã duyệt tiếp nhận</c:when><c:when test="${c.status == 'AT_SERVICE_CENTER'}">Đang gửi bảo hành hãng</c:when><c:when test="${c.status == 'REPLACED'}">Đã đổi mới</c:when><c:when test="${c.status == 'REJECTED'}">Từ chối bảo hành</c:when><c:when test="${c.status == 'PENDING'}">Chờ tiếp nhận</c:when><c:when test="${c.status == 'REPAIRED'}">Đã sửa chữa</c:when><c:when test="${c.status == 'COMPLETED'}">Hoàn tất</c:when><c:otherwise><c:out value="${c.status}"/></c:otherwise></c:choose>
</span></div></div><hr><h6 class="fw-bold">Lịch sử xử lý</h6><div class="border rounded p-3 mb-3"><c:choose><c:when test="${not empty c.logs}"><ol class="mb-0 ps-3"><c:forEach var="log" items="${c.logs}"><li class="mb-2"><strong><c:choose><c:when test="${log.status == 'APPROVED'}">Đã duyệt tiếp nhận</c:when><c:when test="${log.status == 'AT_SERVICE_CENTER'}">Đang gửi bảo hành hãng</c:when><c:when test="${log.status == 'REPLACED'}">Đã đổi mới</c:when><c:when test="${log.status == 'REJECTED'}">Từ chối bảo hành</c:when><c:when test="${log.status == 'PENDING'}">Chờ tiếp nhận</c:when><c:when test="${log.status == 'REPAIRED'}">Đã sửa chữa</c:when><c:when test="${log.status == 'COMPLETED'}">Hoàn tất</c:when><c:otherwise><c:out value="${log.status}"/></c:otherwise></c:choose></strong> · <c:out value="${log.updaterName}"/><div><c:out value="${log.note}"/></div><small class="text-muted"><fmt:formatDate value="${log.createdAt}" pattern="dd/MM/yyyy HH:mm"/></small></li></c:forEach></ol></c:when><c:otherwise><span class="text-muted">Chưa có lịch sử xử lý.</span></c:otherwise></c:choose></div><h6 class="fw-bold">Thao tác xử lý</h6>
<c:if test="${c.status == 'PENDING'}"><c:if test="${canManageTech}"><form method="POST" action="${pageContext.request.contextPath}/admin/warranty" class="border rounded p-3"><input type="hidden" name="action" value="inspect"><input type="hidden" name="claimId" value="${c.claimId}"><input type="hidden" name="statusFilter" value="${status}"><div class="row g-3 mb-3">
<div class="col-md-6"><label class="form-label fw-semibold">Tình trạng ngoại quan tiếp nhận</label><select name="receivedCondition" class="form-select" required><option value="">-- Chọn tình trạng --</option><option>Nguyên vẹn - Đủ tem</option><option>Trầy xước nhẹ</option><option>Rách/Mất tem niêm phong</option><option>Móp méo/Biến dạng vật lý</option><option>Cháy nổ/Vào nước</option></select></div>
<div class="col-md-6"><label class="form-label fw-semibold">Phân loại nguyên nhân lỗi</label><select name="faultCause" class="form-select" required><option value="">-- Chọn nguyên nhân --</option><option>Lỗi kỹ thuật từ Nhà sản xuất (Đủ ĐK bảo hành)</option><option>Lỗi từ phía Người sử dụng (Từ chối / Hỗ trợ sửa dịch vụ)</option><option>Lỗi do quá trình vận chuyển của Shop</option></select></div>
<div class="col-12"><label class="form-label fw-semibold">Lý do từ chối (bắt buộc nếu từ chối)</label><input type="text" name="rejectionReason" class="form-control" placeholder="Nhập lý do cụ thể nếu từ chối"></div>
</div><div class="d-flex flex-wrap gap-2"><button type="submit" name="eligible" value="true" class="btn btn-primary"><i class="fas fa-check me-1"></i>Duyệt bảo hành</button><button type="submit" name="eligible" value="false" class="btn btn-danger"><i class="fas fa-ban me-1"></i>Từ chối</button></div></form></c:if></c:if>
<c:if test="${c.status == 'APPROVED'}"><c:if test="${canManageTech}"><form method="POST" action="${pageContext.request.contextPath}/admin/warranty" class="border rounded p-3 mb-2"><input type="hidden" name="action" value="sendCenter"><input type="hidden" name="claimId" value="${c.claimId}"><input type="hidden" name="statusFilter" value="${status}"><label class="form-label fw-semibold">Hình thức xử lý bảo hành</label><div class="input-group"><select name="serviceCenterMode" class="form-select" required><option value="STORE">Bảo hành tại cửa hàng (GearZone)</option><option value="BRAND">Gửi bảo hành Hãng — <c:out value="${c.brandName}"/></option></select><button class="btn btn-info text-white">Xác nhận chuyển</button></div><div class="form-text">Khi gửi hãng, hệ thống tự lấy thương hiệu của linh kiện: <strong><c:out value="${c.brandName}"/></strong>.</div></form></c:if></c:if>
<c:if test="${c.status == 'APPROVED' || c.status == 'AT_SERVICE_CENTER'}">
<c:if test="${canManageTech}"><form method="POST" action="${pageContext.request.contextPath}/admin/warranty" class="border rounded p-3 mb-2 warranty-resolution-form" data-claim-id="${c.claimId}">
    <input type="hidden" name="action" value="resolve"><input type="hidden" name="claimId" value="${c.claimId}"><input type="hidden" name="statusFilter" value="${status}">
    <label class="form-label fw-semibold">Kết quả xử lý</label>
    <div class="row g-2 mb-2">
        <div class="col-md-4"><select name="resolutionType" class="form-select warranty-resolution-type"><option value="REPAIRED">Sửa chữa</option><option value="REPLACED">Đổi mới</option></select></div>
        <div class="col-md-8 warranty-replacement-field" hidden>
            <label class="form-label mb-1">Serial mới <span class="text-danger fw-bold">*</span></label>
            <input type="search" class="form-control warranty-replacement-search" list="replacementSerialList-${c.claimId}" placeholder="Chọn hoặc gõ để tìm Serial IN_STOCK..." autocomplete="off" disabled>
            <input type="hidden" name="replacementSerial" class="warranty-replacement-value">
            <datalist id="replacementSerialList-${c.claimId}"></datalist>
            <div class="form-text warranty-serial-hint">Khi chọn Đổi mới, hệ thống tự gợi ý Serial IN_STOCK đầu tiên.</div>
        </div>
    </div>
    <div class="input-group"><input type="text" name="resolutionNote" class="form-control" placeholder="Ghi chú kết quả..." required><button class="btn btn-warning">Lưu kết quả</button></div>
</form></c:if>
</c:if>
<c:if test="${c.status == 'REPAIRED' || c.status == 'REPLACED'}"><c:if test="${canManageTech}"><form method="POST" action="${pageContext.request.contextPath}/admin/warranty" class="border rounded p-3 w-100"><input type="hidden" name="action" value="complete"><input type="hidden" name="claimId" value="${c.claimId}"><input type="hidden" name="statusFilter" value="${status}"><label class="form-label">Ghi chú bàn giao</label><div class="input-group"><input type="text" name="finalNote" class="form-control"><button class="btn btn-success">Hoàn tất & bàn giao</button></div></form></c:if></c:if>
<c:if test="${c.status == 'COMPLETED' || c.status == 'REJECTED'}"><div class="alert alert-light mb-0">Yêu cầu đã kết thúc, hiện không còn thao tác xử lý.</div></c:if>
</div><div class="modal-footer"><button type="button" class="btn btn-secondary" data-bs-dismiss="modal">Đóng</button></div></div></div></div>
</c:forEach>
<script>
(function(){
    var tabs=document.getElementById("warrantyTabs");
    var issued=document.getElementById("issuedWarrantyCard");
    var claims=document.getElementById("warrantyClaimsCard");
    if(!tabs||!issued||!claims)return;
    var activeTab="${activeTab == 'claims' ? 'claims' : 'issued'}";
    function show(tab){
        activeTab=tab==="claims"?"claims":"issued";
        var filterTab=document.getElementById("warrantyFilterTab");
        if(filterTab) filterTab.value=activeTab;
        var isIssued=activeTab==="issued";
        issued.classList.toggle("d-none",!isIssued);
        claims.classList.toggle("d-none",isIssued);
        tabs.querySelectorAll("[data-warranty-tab]").forEach(function(x){
            var active=x.getAttribute("data-warranty-tab")===activeTab;
            x.classList.toggle("active",active);
            x.setAttribute("aria-selected",active?"true":"false");
        });
    }
    tabs.querySelectorAll("[data-warranty-tab]").forEach(function(btn){
        btn.addEventListener("click",function(e){e.preventDefault();show(btn.getAttribute("data-warranty-tab"));});
    });
    document.querySelectorAll('form[action$="/admin/warranty"]').forEach(function(form){
        form.addEventListener("submit",function(){
            var tabInput=form.querySelector('input[name="activeTab"]');
            if(!tabInput){tabInput=document.createElement("input");tabInput.type="hidden";tabInput.name="activeTab";form.appendChild(tabInput);}
            tabInput.value=activeTab;
            var scrollInput=form.querySelector('input[name="scrollY"]');
            if(!scrollInput){scrollInput=document.createElement("input");scrollInput.type="hidden";scrollInput.name="scrollY";form.appendChild(scrollInput);}
            scrollInput.value=String(window.scrollY||0);
        });
    });
    show(activeTab);
    var restore=parseInt("${restoreScrollY == null ? '0' : restoreScrollY}",10);
    if(restore>0) requestAnimationFrame(function(){window.scrollTo(0,restore);});
})();
</script>
<script>
(function(){
    var brandFilter=document.getElementById('warrantyBrandFilter');
    var seriesFilter=document.getElementById('warrantySeriesFilter');
    if(brandFilter&&seriesFilter){
        var seriesOptions=Array.prototype.slice.call(seriesFilter.options).filter(function(option){return option.value!=='';});
        function syncWarrantySeries(preserve){
            var brandId=brandFilter.value, selected=preserve?seriesFilter.value:'';
            seriesFilter.disabled=false;
            seriesFilter.replaceChildren(new Option('Tất cả dòng sản phẩm',''));
            seriesOptions.forEach(function(option){
                if(!brandId||option.dataset.brandId===brandId){
                    var clone=option.cloneNode(true);
                    clone.selected=preserve&&clone.value===selected;
                    seriesFilter.add(clone);
                }
            });
            if(preserve)seriesFilter.value=selected;
            else seriesFilter.value='';
        }
        brandFilter.addEventListener('change',function(){syncWarrantySeries(false);});
        syncWarrantySeries(true);
    }
    var contextPath='<%= request.getContextPath() %>';
    document.querySelectorAll('.warranty-resolution-form').forEach(function(form){
        var type=form.querySelector('.warranty-resolution-type');
        var field=form.querySelector('.warranty-replacement-field');
        var search=form.querySelector('.warranty-replacement-search');
        var hidden=form.querySelector('.warranty-replacement-value');
        var list=form.querySelector('datalist');
        var hint=form.querySelector('.warranty-serial-hint');
        var serials=[];
        var loaded=false;
        function resolve(){
            var value=(search.value||'').trim();
            var match=serials.find(function(sn){return sn.toLowerCase()===value.toLowerCase();});
            hidden.value=match||'';
            search.setCustomValidity(match?'':(value?'Chọn một Serial trong danh sách IN_STOCK.':'Vui lòng chọn Serial mới.'));
        }
        async function loadSerials(){
            if(loaded)return;
            hint.textContent='Đang tải Serial IN_STOCK khả dụng...';
            try{
                var response=await fetch(contextPath+'/admin/warranty?action=listReplacementSerials&claimId='+encodeURIComponent(form.dataset.claimId),{credentials:'same-origin',headers:{Accept:'application/json'}});
                if(!response.ok)throw new Error('HTTP '+response.status);
                var result=await response.json();
                if(!result.success)throw new Error(result.message||'Không tải được Serial.');
                serials=Array.isArray(result.serials)?result.serials:[];
                list.replaceChildren();
                serials.forEach(function(sn){var option=document.createElement('option');option.value=sn;list.appendChild(option);});
                loaded=true;
                if(serials.length){search.value=serials[0];resolve();hint.textContent='Đã gợi ý Serial IN_STOCK đầu tiên. Có thể gõ để tìm và chọn Serial khác.';}
                else{search.value='';hidden.value='';hint.textContent='Không còn Serial IN_STOCK khả dụng cho linh kiện này.';}
            }catch(error){hint.textContent='Không tải được Serial: '+error.message;search.setCustomValidity(error.message);}
        }
        function syncMode(){
            var replacement=type.value==='REPLACED';
            field.hidden=!replacement;
            search.disabled=!replacement;
            search.required=replacement;
            if(replacement)loadSerials();
            else{search.value='';hidden.value='';search.setCustomValidity('');}
        }
        type.addEventListener('change',syncMode);
        search.addEventListener('input',resolve);
        search.addEventListener('change',resolve);
        search.addEventListener('blur',resolve);
        form.addEventListener('submit',function(event){
            if(type.value==='REPLACED'){
                resolve();
                if(!hidden.value){event.preventDefault();search.reportValidity();}
            }
        });
        syncMode();
    });
})();
</script>
<script>
(function(){
    document.querySelectorAll('[data-gz-toast]').forEach(function(toast){
        var openModal=document.querySelector('.modal.show');
        if(openModal&&window.bootstrap)window.bootstrap.Modal.getOrCreateInstance(openModal).hide();
        window.setTimeout(function(){toast.classList.add('is-hidden');window.setTimeout(function(){toast.remove();},300);},4500);
    });
})();
</script>
<jsp:include page="/views/components/footer.jsp" />
