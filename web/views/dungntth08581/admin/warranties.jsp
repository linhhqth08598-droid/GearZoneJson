<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@ taglib uri="jakarta.tags.core" prefix="c" %>
<%@ taglib uri="jakarta.tags.fmt" prefix="fmt" %>
<%@ taglib uri="jakarta.tags.functions" prefix="fn" %>

<jsp:include page="/views/components/admin_header.jsp" />
<jsp:include page="/views/components/admin_sidebar.jsp" />

<style>
.warranty-claims-table{table-layout:fixed;width:100%}.warranty-claims-table th,.warranty-claims-table td{vertical-align:middle}.warranty-fault-summary{display:block;max-width:100%;overflow:hidden;text-overflow:ellipsis;white-space:nowrap}.warranty-claims-table .warranty-actions{width:112px;white-space:nowrap}.warranty-claims-table .warranty-status{width:130px}.warranty-claims-table .warranty-fault{width:22%}.warranty-claims-table .warranty-part{width:23%}.warranty-claims-table .warranty-customer{width:15%}
</style>
<div class="container-fluid">
    <div class="d-flex justify-content-between align-items-center mb-3 flex-wrap gap-2">
        <h3 class="fw-bold mb-0"><i class="fas fa-shield-halved text-primary me-2"></i>Quản lý Bảo hành</h3>
        <form method="GET" action="${pageContext.request.contextPath}/admin/warranty" class="d-flex gap-2">
            <select name="status" class="form-select" onchange="this.form.submit()">
                <option value="">Tất cả trạng thái</option>
                <option value="PENDING" ${status == 'PENDING' ? 'selected' : ''}>Chờ tiếp nhận (PENDING)</option>
                <option value="APPROVED" ${status == 'APPROVED' ? 'selected' : ''}>Đã duyệt (APPROVED)</option>
                <option value="AT_SERVICE_CENTER" ${status == 'AT_SERVICE_CENTER' ? 'selected' : ''}>Đang ở trung tâm BH</option>
                <option value="REPAIRED" ${status == 'REPAIRED' ? 'selected' : ''}>Đã sửa chữa (REPAIRED)</option>
                <option value="REPLACED" ${status == 'REPLACED' ? 'selected' : ''}>Đã đổi mới (REPLACED)</option>
                <option value="COMPLETED" ${status == 'COMPLETED' ? 'selected' : ''}>Hoàn tất (COMPLETED)</option>
                <option value="REJECTED" ${status == 'REJECTED' ? 'selected' : ''}>Từ chối (REJECTED)</option>
            </select>
        </form>
    </div>

    <c:if test="${not empty sessionScope.message}">
        <div class="alert alert-success alert-dismissible fade show"><c:out value="${sessionScope.message}"/><button type="button" class="btn-close" data-bs-dismiss="alert"></button></div>
        <c:remove var="message" scope="session"/>
    </c:if>
    <c:if test="${not empty sessionScope.error}">
        <div class="alert alert-danger alert-dismissible fade show"><c:out value="${sessionScope.error}"/><button type="button" class="btn-close" data-bs-dismiss="alert"></button></div>
        <c:remove var="error" scope="session"/>
    </c:if>

    <!-- Thanh công cụ nhanh: UC 271 (Hạn BH theo danh mục) & UC 272 (Phát hành phiếu BH cho đơn hàng) -->
    <div class="row g-3 mb-4">
        <div class="col-lg-6">
            <div class="card border-0 shadow-sm rounded-4 h-100">
                <div class="card-body p-3">
                    <h6 class="fw-bold mb-2"><i class="fas fa-calendar-check text-primary me-1"></i>Thiết lập hạn bảo hành theo danh mục (UC 271)</h6>
                    <form method="POST" action="${pageContext.request.contextPath}/admin/warranty" class="d-flex gap-2 flex-wrap">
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
                    </form>
                </div>
            </div>
        </div>
        <div class="col-lg-6">
            <div class="card border-0 shadow-sm rounded-4 h-100">
                <div class="card-body p-3">
                    <h6 class="fw-bold mb-2"><i class="fas fa-file-circle-plus text-success me-1"></i>Phát hành phiếu bảo hành điện tử theo Đơn hàng (UC 272)</h6>
                    <form method="POST" action="${pageContext.request.contextPath}/admin/warranty" class="d-flex gap-2">
                        <input type="hidden" name="action" value="issueOrder">
                        <input type="hidden" name="statusFilter" value="${status}">
                        <input type="number" name="orderId" class="form-control form-control-sm" style="max-width: 180px;" min="1" placeholder="Nhập Order ID..." required>
                        <button type="submit" class="btn btn-sm btn-success">Phát hành phiếu BH</button>
                    </form>
                </div>
            </div>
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
                <table class="table table-hover align-middle">
                    <thead class="table-light"><tr><th>Mã phiếu</th><th>Khách hàng</th><th>Linh kiện / Serial</th><th>Đơn hàng</th><th>Thời hạn</th><th>Trạng thái</th></tr></thead>
                    <tbody>
                        <c:forEach var="w" items="${issuedWarranties}">
                            <tr>
                                <td class="fw-semibold"><c:out value="${w.warrantyCode}"/></td>
                                <td><c:out value="${w.customerName}"/><div class="small text-muted"><c:out value="${w.customerEmail}"/></div></td>
                                <td><c:out value="${w.partName}"/><div class="small text-muted">S/N: <c:out value="${w.serialNumber}"/></div></td>
                                <td><a href="${pageContext.request.contextPath}/admin/order?id=${w.orderId}"><c:out value="${w.orderCode}"/></a></td>
                                <td class="small"><fmt:formatDate value="${w.startDate}" pattern="dd/MM/yyyy"/> – <fmt:formatDate value="${w.endDate}" pattern="dd/MM/yyyy"/></td>
                                <td><span class="badge ${w.status == 'ACTIVE' ? 'bg-success' : (w.status == 'RETURNED' ? 'bg-warning text-dark' : 'bg-secondary')}"><c:out value="${w.status}"/></span></td>
                            </tr>
                        </c:forEach>
                        <c:if test="${empty issuedWarranties}">
                            <tr><td colspan="6" class="text-center text-muted py-4">Chưa có phiếu bảo hành điện tử nào được phát hành.</td></tr>
                        </c:if>
                    </tbody>
                </table>
            </div>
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
                            <th class="warranty-actions">Xử lý</th>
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
                                    <div class="small text-muted">S/N: <c:out value="${c.serialNumber}"/></div>
                                    <div class="small text-muted">Hạn: <fmt:formatDate value="${c.endDate}" pattern="dd/MM/yyyy"/></div>
                                </td>
                                <td><span class="warranty-fault-summary" title="<c:out value='${c.faultDescription}'/>"><c:out value="${c.faultDescription}"/></span></td>
                                <td>
                                    <span class="badge ${c.status == 'COMPLETED' ? 'bg-success' : (c.status == 'REJECTED' ? 'bg-danger' : 'bg-warning text-dark')}">
                                        <c:out value="${c.status}"/>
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
        </div>
    </div>
</div>

<c:forEach var="c" items="${claims}">
<div class="modal fade" id="warrantyClaimModal-${c.claimId}" tabindex="-1" aria-hidden="true"><div class="modal-dialog modal-lg modal-dialog-centered modal-dialog-scrollable"><div class="modal-content border-0 shadow rounded-4">
<div class="modal-header"><div><h5 class="modal-title fw-bold">Chi tiết yêu cầu bảo hành #${c.claimId}</h5><div class="small text-muted"><c:out value="${c.customerName}"/> · <c:out value="${c.partName}"/> · S/N: <c:out value="${c.serialNumber}"/></div></div><button type="button" class="btn-close" data-bs-dismiss="modal"></button></div>
<div class="modal-body"><div class="row g-3 mb-3">
<div class="col-md-6"><strong>Khách hàng:</strong> <c:out value="${c.customerName}"/><br><strong>Điện thoại:</strong> <c:out value="${c.customerPhone}"/></div>
<div class="col-md-6"><strong>Linh kiện:</strong> <c:out value="${c.partName}"/><br><strong>Hạn bảo hành:</strong> <fmt:formatDate value="${c.endDate}" pattern="dd/MM/yyyy"/></div>
<div class="col-12"><strong>Mô tả lỗi:</strong><div class="border rounded p-2 bg-light"><c:out value="${c.faultDescription}"/></div></div>
<c:if test="${not empty c.receivedCondition}"><div class="col-12"><strong>Tình trạng tiếp nhận:</strong> <c:out value="${c.receivedCondition}"/></div></c:if>
<c:if test="${not empty c.serviceCenterName}"><div class="col-12"><strong>Trung tâm bảo hành:</strong> <c:out value="${c.serviceCenterName}"/></div></c:if>
<c:if test="${not empty c.resolutionNote}"><div class="col-12"><strong>Kết quả:</strong> <c:out value="${c.resolutionNote}"/></div></c:if>
<c:if test="${not empty c.rejectionReason}"><div class="col-12 text-danger"><strong>Lý do từ chối:</strong> <c:out value="${c.rejectionReason}"/></div></c:if>
<div class="col-12"><strong>Trạng thái:</strong> <span class="badge bg-secondary"><c:out value="${c.status}"/></span></div></div><hr><h6 class="fw-bold">Lịch sử xử lý</h6><div class="border rounded p-3 mb-3"><c:choose><c:when test="${not empty c.logs}"><ol class="mb-0 ps-3"><c:forEach var="log" items="${c.logs}"><li class="mb-2"><strong><c:out value="${log.status}"/></strong> · <c:out value="${log.updaterName}"/><div><c:out value="${log.note}"/></div><small class="text-muted"><fmt:formatDate value="${log.createdAt}" pattern="dd/MM/yyyy HH:mm"/></small></li></c:forEach></ol></c:when><c:otherwise><span class="text-muted">Chưa có lịch sử xử lý.</span></c:otherwise></c:choose></div><h6 class="fw-bold">Thao tác xử lý</h6>
<c:if test="${c.status == 'PENDING'}"><form method="POST" action="${pageContext.request.contextPath}/admin/warranty" class="border rounded p-3"><input type="hidden" name="action" value="inspect"><input type="hidden" name="claimId" value="${c.claimId}"><input type="hidden" name="statusFilter" value="${status}"><div class="row g-3 mb-3"><div class="col-md-6"><label class="form-label fw-semibold">Tình trạng tiếp nhận</label><input type="text" name="receivedCondition" class="form-control" placeholder="Tem, ngoại hình, phụ kiện..." required></div><div class="col-md-6"><label class="form-label fw-semibold">Lý do từ chối (nếu có)</label><input type="text" name="rejectionReason" class="form-control" placeholder="Chỉ nhập nếu từ chối"></div></div><div class="d-flex flex-wrap gap-2"><button type="submit" name="eligible" value="true" class="btn btn-primary"><i class="fas fa-check me-1"></i>Duyệt bảo hành</button><button type="submit" name="eligible" value="false" class="btn btn-danger"><i class="fas fa-ban me-1"></i>Từ chối</button></div></form></c:if>
<c:if test="${c.status == 'APPROVED'}"><form method="POST" action="${pageContext.request.contextPath}/admin/warranty" class="border rounded p-3 mb-2"><input type="hidden" name="action" value="sendCenter"><input type="hidden" name="claimId" value="${c.claimId}"><input type="hidden" name="statusFilter" value="${status}"><label class="form-label">Tên trung tâm bảo hành / hãng</label><div class="input-group"><input type="text" name="serviceCenterName" class="form-control" required><button class="btn btn-info text-white">Chuyển TTBH</button></div></form></c:if>
<c:if test="${c.status == 'APPROVED' || c.status == 'AT_SERVICE_CENTER'}"><form method="POST" action="${pageContext.request.contextPath}/admin/warranty" class="border rounded p-3 mb-2"><input type="hidden" name="action" value="resolve"><input type="hidden" name="claimId" value="${c.claimId}"><input type="hidden" name="statusFilter" value="${status}"><label class="form-label">Kết quả xử lý</label><div class="row g-2 mb-2"><div class="col-md-4"><select name="resolutionType" class="form-select"><option value="REPAIRED">Sửa chữa</option><option value="REPLACED">Đổi mới</option></select></div><div class="col-md-8"><input type="text" name="replacementSerial" class="form-control" placeholder="Serial mới (nếu đổi)"></div></div><div class="input-group"><input type="text" name="resolutionNote" class="form-control" placeholder="Ghi chú kết quả..." required><button class="btn btn-warning">Lưu kết quả</button></div></form></c:if>
<c:if test="${c.status == 'REPAIRED' || c.status == 'REPLACED'}"><form method="POST" action="${pageContext.request.contextPath}/admin/warranty" class="border rounded p-3"><input type="hidden" name="action" value="complete"><input type="hidden" name="claimId" value="${c.claimId}"><input type="hidden" name="statusFilter" value="${status}"><label class="form-label">Ghi chú bàn giao</label><div class="input-group"><input type="text" name="finalNote" class="form-control"><button class="btn btn-success">Hoàn tất & bàn giao</button></div></form></c:if>
<c:if test="${c.status == 'COMPLETED' || c.status == 'REJECTED'}"><div class="alert alert-light mb-0">Yêu cầu đã kết thúc, hiện không còn thao tác xử lý.</div></c:if>
</div><div class="modal-footer"><button type="button" class="btn btn-secondary" data-bs-dismiss="modal">Đóng</button></div></div></div></div>
</c:forEach>
<script>(function(){var tabs=document.getElementById("warrantyTabs");var a=document.getElementById("issuedWarrantyCard");var b=document.getElementById("warrantyClaimsCard");if(!tabs||!a||!b)return;function show(tab){var issued=tab==="issued";a.classList.toggle("d-none",!issued);b.classList.toggle("d-none",issued);tabs.querySelectorAll("[data-warranty-tab]").forEach(function(x){var active=x.getAttribute("data-warranty-tab")===tab;x.classList.toggle("active",active);x.setAttribute("aria-selected",active?"true":"false");});}tabs.querySelectorAll("[data-warranty-tab]").forEach(function(btn){btn.addEventListener("click",function(e){e.preventDefault();show(btn.getAttribute("data-warranty-tab"));});});show("issued");})();</script><jsp:include page="/views/components/footer.jsp" />