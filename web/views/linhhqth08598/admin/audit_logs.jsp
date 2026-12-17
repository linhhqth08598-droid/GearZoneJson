<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@ taglib uri="jakarta.tags.core" prefix="c" %>
<%@ taglib uri="jakarta.tags.fmt" prefix="fmt" %>

<jsp:include page="/views/components/admin_header.jsp" />
<jsp:include page="/views/components/admin_sidebar.jsp" />

<style>
    /* Ép chiều cao đồng bộ cho tất cả input, date, button trong thanh tìm kiếm */
    .search-form .form-control,
    .search-form .form-select,
    .search-form .btn {
        height: 42px !important;
        font-size: 14px;
    }
</style>

<div class="gz-admin-head d-flex justify-content-between flex-wrap flex-md-nowrap align-items-center pt-3 pb-2 mb-3 border-bottom">
    <h1 class="gz-admin-title h2"><i class="fas fa-history me-2"></i>Lịch sử Thao tác Nhân viên (Audit Logs)</h1>
</div>

<!-- Thanh tìm kiếm / lọc -->
<div class="card shadow-sm border-0 rounded-4 mb-4">
    <div class="card-body p-3">
        <form action="${pageContext.request.contextPath}/admin/audit-logs" method="GET" class="gz-flatsearch gz-filterbar row g-3 search-form">
            <div class="col-md-3">
                <label class="form-label text-muted" style="font-size: 13px;">Từ khóa</label>
                <input type="text" name="keyword" class="form-control" placeholder="Tìm ID, Action, Bảng..." value="${param.keyword}">
            </div>

            <div class="col-md-2">
                <label class="form-label text-muted" style="font-size: 13px;">Từ ngày</label>
                <input type="date" name="fromDate" class="form-control" value="${param.fromDate}">
            </div>

            <div class="col-md-2">
                <label class="form-label text-muted" style="font-size: 13px;">Đến ngày</label>
                <input type="date" name="toDate" class="form-control" value="${param.toDate}">
            </div>

            <!-- Dùng col-md-5 và align-self-end để nút thẳng hàng với input -->
            <div class="col-md-5 d-flex align-items-end gap-2">
                <!-- Thêm d-inline-flex align-items-center justify-content-center cho cả 2 nút -->
                <button type="submit" class="btn btn-primary d-inline-flex align-items-center justify-content-center" style="height: 42px;">
                    <i class="fas fa-search me-1"></i> Tìm kiếm
                </button>
                <a href="${pageContext.request.contextPath}/admin/audit-logs" class="btn btn-outline-secondary d-inline-flex align-items-center justify-content-center" style="height: 42px;">
                    <i class="fas fa-times me-1"></i> Xóa bộ lọc
                </a>
            </div>
        </form>
    </div>
</div>

<!-- Bảng danh sách Audit Logs -->
<div class="card shadow-sm border-0 rounded-4">
    <div class="card-body p-4">
        <div class="table-responsive">
            <table class="table table-hover align-middle">
                <thead class="table-light">
                    <tr>
                        <th>ID Log</th>
                        <th>Mã NV (Staff ID)</th>
                        <th class="gz-action-column">Hành động (Action)</th>
                        <th>Bảng tác động</th>
                        <th>ID Mục tiêu</th>
                        <th>Mô tả chi tiết</th>
                        <th>Thời gian</th>
                    </tr>
                </thead>
                <tbody>
                    <c:choose>
                        <c:when test="${empty auditLogs}">
                            <tr>
                                <td colspan="7" class="text-center text-muted py-4">
                                    <i class="fas fa-info-circle me-1"></i> Không có dữ liệu lịch sử thao tác nào.
                                </td>
                            </tr>
                        </c:when>
                        <c:otherwise>
                            <c:forEach var="log" items="${auditLogs}">
                                <tr>
                                    <td>#${log.logId}</td>
                                    <td><span class="badge bg-dark">Staff #${log.staffId}</span></td>
                                    <td>
                                        <c:choose>
                                            <c:when test="${log.action == 'Hoàn tất bảo hành'}"><code class="text-primary fw-bold">UPDATE_WARRANTY_COMPLETED</code></c:when>
                                            <c:when test="${log.action == 'Cập nhật kết quả bảo hành'}"><code class="text-primary fw-bold">WARRANTY_RESOLUTION</code></c:when>
                                            <c:when test="${log.action == 'Chuyển trung tâm bảo hành'}"><code class="text-primary fw-bold">UPDATE_WARRANTY_AT_SERVICE_CENTER</code></c:when>
                                            <c:when test="${log.action == 'Tiếp nhận yêu cầu bảo hành'}"><code class="text-primary fw-bold">UPDATE_WARRANTY_APPROVED</code></c:when>
                                            <c:when test="${log.action == 'Từ chối yêu cầu bảo hành'}"><code class="text-primary fw-bold">UPDATE_WARRANTY_REJECTED</code></c:when>
                                            <c:when test="${log.action == 'Tạo yêu cầu bảo hành'}"><code class="text-primary fw-bold">CREATE_WARRANTY_CLAIM</code></c:when>
                                            <c:when test="${log.action == 'Tạo yêu cầu đổi trả'}"><code class="text-primary fw-bold">CREATE_RETURN_REQUEST</code></c:when>
                                            <c:when test="${log.action == 'Cập nhật yêu cầu đổi trả'}"><code class="text-primary fw-bold">UPDATE_RETURN_STATUS</code></c:when>
                                            <c:when test="${log.action == 'Đã nhận hàng hoàn trả'}"><code class="text-primary fw-bold">RETURN_RECEIVED</code></c:when>
                                            <c:when test="${log.action == 'Đã hoàn tiền đổi trả'}"><code class="text-primary fw-bold">RETURN_REFUNDED</code></c:when>
                                            <c:when test="${log.action == 'Đã xác thực OTP'}"><code class="text-primary fw-bold">ORDER_OTP_VERIFIED</code></c:when>
                                            <c:when test="${log.action == 'Đã tạo đơn hàng'}"><code class="text-primary fw-bold">ORDER_CREATED</code></c:when>
                                            <c:when test="${log.action == 'Cửa hàng đã tiếp nhận đơn'}"><code class="text-primary fw-bold">ORDER_CONFIRMED</code></c:when>
                                            <c:when test="${log.action == 'Đang chuẩn bị hàng'}"><code class="text-primary fw-bold">ORDER_ASSEMBLING</code></c:when>
                                            <c:when test="${log.action == 'Đang giao hàng'}"><code class="text-primary fw-bold">ORDER_SHIPPING</code></c:when>
                                            <c:when test="${log.action == 'Đã giao hàng'}"><code class="text-primary fw-bold">ORDER_DELIVERED</code></c:when>
                                            <c:when test="${log.action == 'Đã hoàn tất đơn hàng'}"><code class="text-primary fw-bold">ORDER_COMPLETED</code></c:when>
                                            <c:when test="${log.action == 'Đơn hàng đã hủy'}"><code class="text-primary fw-bold">ORDER_CANCELLED</code></c:when>
                                            <c:when test="${log.action == 'Cập nhật trạng thái đơn hàng'}"><code class="text-primary fw-bold">ORDER_STATUS_CHANGED</code></c:when>
                                            <c:otherwise><code class="text-primary fw-bold"><c:out value="${log.action}"/></code></c:otherwise>
                                        </c:choose>
                                    </td>
                                    <td><code class="text-secondary"><c:choose>
                                        <c:when test="${log.targetTable == 'Yêu cầu bảo hành'}">warranty_claims</c:when>
                                        <c:when test="${log.targetTable == 'Đổi trả hàng'}">product_returns</c:when>
                                        <c:when test="${log.targetTable == 'Lịch sử tồn kho'}">inventory_transactions</c:when>
                                        <c:when test="${log.targetTable == 'Serial linh kiện'}">part_serials</c:when>
                                        <c:when test="${log.targetTable == 'Tồn kho'}">inventory</c:when>
                                        <c:when test="${log.targetTable == 'Đơn hàng'}">orders</c:when>
                                        <c:when test="${log.targetTable == 'Linh kiện'}">parts</c:when>
                                        <c:when test="${log.targetTable == 'Tài khoản'}">users</c:when>
                                        <c:when test="${log.targetTable == 'Phân quyền'}">user_roles</c:when>
                                        <c:when test="${log.targetTable == 'Cấu hình PC'}">pc_builds</c:when>
                                        <c:when test="${log.targetTable == 'Phiếu nhập hàng'}">purchase_orders</c:when>
                                        <c:when test="${log.targetTable == 'Nhà cung cấp'}">suppliers</c:when>
                                        <c:when test="${log.targetTable == 'Khuyến mãi'}">promotions</c:when>
                                        <c:otherwise><c:out value="${log.targetTable}"/></c:otherwise>
                                    </c:choose></code></td>
                                    <td>${log.targetId != 0 ? log.targetId : '-'}</td>
                                    <td class="text-wrap" style="max-width: 250px;"><c:out value='${log.description}'/></td>
                                    <td><fmt:formatDate value="${log.createdAt}" pattern="dd/MM/yyyy HH:mm:ss"/></td>
                                </tr>
                            </c:forEach>
                        </c:otherwise>
                    </c:choose>
                </tbody>
            </table>
        </div>

        <!-- Phân trang gọn: 3 trang quanh trang hiện tại, trang đầu/cuối và dấu lược bỏ -->
        <c:if test="${pagination.totalPages > 1}">
            <c:set var="currentPage" value="${pagination.currentPage}"/>
            <c:set var="totalPages" value="${pagination.totalPages}"/>
            <c:set var="startPage" value="${currentPage - 1}"/>
            <c:set var="endPage" value="${currentPage + 1}"/>
            <c:if test="${currentPage == 1}"><c:set var="endPage" value="1"/></c:if>
            <c:if test="${currentPage == totalPages}"><c:set var="startPage" value="${totalPages}"/></c:if>
            <c:if test="${startPage < 1}"><c:set var="startPage" value="1"/></c:if>
            <c:if test="${endPage > totalPages}"><c:set var="endPage" value="${totalPages}"/></c:if>
            <nav class="mt-3" aria-label="Phân trang lịch sử thao tác">
                <ul class="pagination justify-content-center align-items-center flex-wrap mb-0">
                    <c:url var="prevUrl" value="/admin/audit-logs">
                        <c:param name="keyword" value="${param.keyword}"/><c:param name="fromDate" value="${param.fromDate}"/><c:param name="toDate" value="${param.toDate}"/>
                        <c:param name="page" value="${currentPage - 1}"/>
                    </c:url>
                    <li class="page-item ${pagination.hasPrevious() ? '' : 'disabled'}"><a class="page-link" href="${prevUrl}" aria-label="Trang trước">&laquo; Trước</a></li>
                    <c:if test="${startPage > 1}">
                        <c:url var="firstUrl" value="/admin/audit-logs">
                            <c:param name="keyword" value="${param.keyword}"/><c:param name="fromDate" value="${param.fromDate}"/><c:param name="toDate" value="${param.toDate}"/><c:param name="page" value="1"/>
                        </c:url>
                        <li class="page-item"><a class="page-link" href="${firstUrl}">1</a></li>
                        <c:if test="${startPage > 2}"><li class="page-item disabled" aria-hidden="true"><span class="page-link">…</span></li></c:if>
                    </c:if>
                    <c:forEach begin="${startPage}" end="${endPage}" var="p">
                        <c:url var="pUrl" value="/admin/audit-logs">
                            <c:param name="keyword" value="${param.keyword}"/><c:param name="fromDate" value="${param.fromDate}"/><c:param name="toDate" value="${param.toDate}"/>
                            <c:param name="page" value="${p}"/>
                        </c:url>
                        <li class="page-item ${p == currentPage ? 'active' : ''}"><a class="page-link" href="${pUrl}" ${p == currentPage ? 'aria-current="page"' : ''}>${p}</a></li>
                    </c:forEach>
                    <c:if test="${endPage < totalPages}">
                        <c:if test="${endPage < totalPages - 1}"><li class="page-item disabled" aria-hidden="true"><span class="page-link">…</span></li></c:if>
                        <c:url var="lastUrl" value="/admin/audit-logs">
                            <c:param name="keyword" value="${param.keyword}"/><c:param name="fromDate" value="${param.fromDate}"/><c:param name="toDate" value="${param.toDate}"/><c:param name="page" value="${totalPages}"/>
                        </c:url>
                        <li class="page-item"><a class="page-link" href="${lastUrl}">${totalPages}</a></li>
                    </c:if>
                    <c:url var="nextUrl" value="/admin/audit-logs">
                        <c:param name="keyword" value="${param.keyword}"/><c:param name="fromDate" value="${param.fromDate}"/><c:param name="toDate" value="${param.toDate}"/>
                        <c:param name="page" value="${currentPage + 1}"/>
                    </c:url>
                    <li class="page-item ${pagination.hasNext() ? '' : 'disabled'}"><a class="page-link" href="${nextUrl}" aria-label="Trang sau">Sau &raquo;</a></li>
                </ul>
            </nav>
            <div class="text-center text-muted small mt-2">Trang ${currentPage}/${totalPages} - ${totalLogCount} bản ghi</div>
        </c:if>
    </div>
</div>

<jsp:include page="/views/components/footer.jsp" />