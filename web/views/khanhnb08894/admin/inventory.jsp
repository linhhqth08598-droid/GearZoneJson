<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@ taglib uri="jakarta.tags.core" prefix="c" %>
<%@ taglib uri="jakarta.tags.fmt" prefix="fmt" %>

<jsp:include page="/views/components/admin_header.jsp" />
<jsp:include page="/views/components/admin_sidebar.jsp" />

<div class="d-flex justify-content-between align-items-center flex-wrap gap-2 mb-4">
    <h1 class="h2 mb-0"><i class="fas fa-warehouse me-2 text-primary"></i>Quản lý Tồn kho Linh kiện</h1>
    <div class="d-flex gap-2">
        <a href="${pageContext.request.contextPath}/admin/inventory-transactions" class="btn btn-outline-secondary">
            <i class="fas fa-history me-1"></i> Lịch sử giao dịch
        </a>
        <a href="${pageContext.request.contextPath}/admin/purchases" class="btn btn-outline-primary">
            <i class="fas fa-dolly me-1"></i> Đơn Nhập Hàng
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

<c:if test="${not empty serialMismatchReport}">
    <div class="alert alert-warning border shadow-sm mb-4">
        <div class="fw-bold mb-1"><i class="fas fa-triangle-exclamation me-2"></i>Phát hiện ${serialMismatchReport.size()} linh kiện lệch giữa tồn kho và Serial</div>
        <div class="small mb-2">Hệ thống đang áp dụng chế độ an toàn: không cho bán vượt số Serial IN_STOCK và không cho điều chỉnh tổng tồn nếu chưa chọn đúng Serial. Không tự sinh Serial giả để bù số lượng.</div>
        <details>
            <summary class="small fw-semibold">Xem danh sách chênh lệch (tối đa 20 dòng đầu)</summary>
            <div class="table-responsive mt-2"><table class="table table-sm table-bordered bg-white mb-0">
                <thead><tr><th>Part ID</th><th>Tồn kho JSON</th><th>Serial IN_STOCK</th><th>Serial RESERVED</th><th>Chênh lệch</th></tr></thead>
                <tbody><c:forEach var="mismatch" items="${serialMismatchReport}" begin="0" end="19">
                    <tr><td>#${mismatch.partId}</td><td>${mismatch.stockQuantity}</td><td>${mismatch.serialInStock}</td><td>${mismatch.serialReserved}</td><td class="text-danger fw-semibold">${mismatch.difference}</td></tr>
                </c:forEach></tbody>
            </table></div>
        </details>
    </div>
</c:if>

<div class="card shadow-sm border-0 rounded-4 mb-4">
    <div class="card-body p-4">
        <h5 class="card-title fw-bold text-primary mb-3"><i class="fas fa-sliders-h me-2"></i>Điều chỉnh tồn kho / Kiểm kê / Hỏng & thất thoát</h5>
        <form action="${pageContext.request.contextPath}/admin/inventory" method="POST" class="row g-3 align-items-end">
            <input type="hidden" name="action" value="adjustStock">
            <div class="col-md-4">
                <label class="form-label fw-semibold">Linh kiện *</label>
                <select name="partId" class="form-select" required>
                    <option value="">-- Chọn linh kiện --</option>
                    <c:forEach var="p" items="${partsList}">
                        <option value="${p.partId}"><c:out value="${p.productCode}"/> - <c:out value="${p.partName}"/></option>
                    </c:forEach>
                </select>
            </div>
            <div class="col-md-3">
                <label class="form-label fw-semibold">Loại điều chỉnh *</label>
                <select name="txType" class="form-select" required>
                    <option value="ADJUSTMENT">Kiểm kê / Điều chỉnh (+/-)</option>
                    <option value="DAMAGED">Ghi nhận lỗi / hư hỏng (-)</option>
                    <option value="LOST">Ghi nhận thất thoát (-)</option>
                </select>
            </div>
            <div class="col-md-2">
                <label class="form-label fw-semibold">Số lượng *</label>
                <input type="number" name="deltaQty" class="form-control" required placeholder="VD: 5 hoặc -2">
            </div>
            <div class="col-md-3">
                <label class="form-label fw-semibold">Lý do *</label>
                <input type="text" name="reason" class="form-control" maxlength="500" placeholder="Kiểm kê định kỳ, rơi vỡ..." required>
            </div>
            <div class="col-12">
                <label class="form-label fw-semibold">Danh sách Serial (mỗi dòng một Serial, bắt buộc đúng bằng số lượng điều chỉnh) *</label>
                <textarea name="serialNumbers" class="form-control font-monospace" rows="3" required
                          placeholder="VD:\nSN000001\nSN000002"></textarea>
                <div class="form-text">Tăng tồn: nhập Serial mới chưa tồn tại. Giảm tồn / hỏng / thất thoát: nhập đúng Serial đang IN_STOCK. Serial đang được giữ cho đơn hàng không thể điều chỉnh.</div>
            </div>
            <div class="col-12">
                <button type="submit" class="btn btn-primary"><i class="fas fa-save me-1"></i> Cập nhật tồn kho</button>
            </div>
        </form>
    </div>
</div>

<div class="card shadow-sm border-0 rounded-4 mb-4">
    <div class="card-body p-4">
        <div class="d-flex justify-content-between align-items-center flex-wrap gap-2 mb-3">
            <div>
                <h5 class="fw-bold mb-1">Danh sách tồn kho chi tiết</h5>
                <small class="text-muted">Thứ tự mặc định: ID linh kiện mới nhất → cũ nhất (ID giảm dần).</small>
            </div>
            <c:url var="inventoryExportUrl" value="/admin/export-report"><c:param name="type" value="inventory"/><c:param name="keyword" value="${paramKeyword}"/></c:url>
            <form action="${pageContext.request.contextPath}/admin/inventory" method="GET" class="d-flex gap-2">
                <input type="text" name="keyword" value="<c:out value='${paramKeyword}'/>"
                       class="form-control form-control-sm" placeholder="Tìm theo tên hoặc mã SKU..." style="min-width:260px">
                <button type="submit" class="btn btn-sm btn-primary"><i class="fas fa-search me-1"></i>Tìm</button>
                <a href="${pageContext.request.contextPath}/admin/inventory" class="btn btn-sm btn-outline-secondary">Xóa lọc</a>
                <a href="${inventoryExportUrl}" class="btn btn-sm btn-success"><i class="fas fa-file-excel me-1"></i>Xuất XLSX</a>
            </form>
        </div>
        <div class="table-responsive">
            <table class="table table-hover align-middle mb-0">
                <thead class="table-light">
                    <tr>
                        <th>ID</th>
                        <th>Linh kiện</th>
                        <th>Tồn kho</th>
                        <th>Đang giữ</th>
                        <th>Khả dụng</th>
                        <th>Hỏng / Lỗi</th>
                        <th>Ngưỡng báo</th>
                        <th class="text-center">Tình trạng tồn</th>
                        <th class="text-center">Trạng thái kho / cập nhật</th>
                        <th class="text-center">Serial</th>
                    </tr>
                </thead>
                <tbody>
                    <c:forEach var="item" items="${inventoryList}">
                        <c:set var="avail" value="${item.stockQuantity - item.reservedQuantity}"/>
                        <tr>
                            <td>#${item.inventoryId}</td>
                            <td>
                                <c:set var="matchedName" value=""/>
                                <c:forEach var="p" items="${partsList}">
                                    <c:if test="${p.partId == item.partId}">
                                        <c:set var="matchedName" value="${p.productCode} - ${p.partName}"/>
                                    </c:if>
                                </c:forEach>
                                <span class="fw-semibold"><c:out value="${not empty matchedName ? matchedName : 'Part #' += item.partId}"/></span>
                                <small class="text-muted">(#<c:out value="${item.partId}"/>)</small>
                            </td>
                            <td class="fw-bold text-primary"><c:out value="${item.stockQuantity}"/></td>
                            <td><c:out value="${item.reservedQuantity}"/></td>
                            <td class="fw-semibold text-success"><c:out value="${avail > 0 ? avail : 0}"/></td>
                            <td class="text-danger"><c:out value="${item.damagedQuantity}"/></td>
                            <td>30</td>
                            <td class="text-center">
                                <c:choose>
                                    <c:when test="${avail >= 30}"><span class="badge bg-success">Ổn định</span></c:when>
                                    <c:when test="${avail > 0}"><span class="badge bg-warning text-dark">Sắp hết</span></c:when>
                                    <c:otherwise><span class="badge bg-danger">Hết hàng</span></c:otherwise>
                                </c:choose>
                            </td>
                            <td class="text-center text-nowrap">
                                <c:choose>
                                    <c:when test="${item.status == 'ACTIVE'}"><span class="badge bg-success">ACTIVE</span></c:when>
                                    <c:otherwise><span class="badge bg-secondary"><c:out value="${item.status}"/></span></c:otherwise>
                                </c:choose>
                                <form action="${pageContext.request.contextPath}/admin/inventory" method="POST" class="mt-1">
                                    <input type="hidden" name="action" value="updateAvailabilityStatus">
                                    <input type="hidden" name="partId" value="${item.partId}">
                                    <button type="submit" class="btn btn-sm btn-outline-primary" ${item.stockQuantity <= 0 ? 'disabled' : ''}>
                                        <i class="fas fa-sync-alt me-1"></i>Cập nhật còn hàng
                                    </button>
                                </form>
                            </td>
                            <td class="text-center text-nowrap">
                                <a class="btn btn-sm btn-outline-dark" href="${pageContext.request.contextPath}/admin/part-serials?partId=${item.partId}">
                                    <i class="fas fa-barcode"></i> Xem Serial
                                </a>
                            </td>
                        </tr>
                    </c:forEach>
                    <c:if test="${empty inventoryList}">
                        <tr><td colspan="10" class="text-center text-muted py-4">Chưa có dữ liệu tồn kho.</td></tr>
                    </c:if>
                </tbody>
            </table>
        </div>
        <jsp:include page="/views/components/pagination.jsp">
            <jsp:param name="url" value="${paginationUrl}"/>
        </jsp:include>
    </div>
</div>

<c:if test="${not empty lowStockItems or not empty agingStockItems}">
    <div class="row g-4 mb-4">
        <div class="col-lg-6">
            <div class="card shadow-sm border-0 rounded-4 h-100">
                <div class="card-body p-4">
                    <h5 class="fw-bold text-danger mb-3">
                        <i class="fas fa-exclamation-triangle me-2"></i>Cảnh báo sắp hết / hết hàng (<c:out value="${lowStockItems.size()}"/>)
                    </h5>
                    <div class="table-responsive">
                        <table class="table table-sm table-hover align-middle mb-0">
                            <thead class="table-light">
                                <tr>
                                    <th>Linh kiện</th>
                                    <th class="text-end">Khả dụng</th>
                                    <th class="text-end">Ngưỡng</th>
                                    <th class="text-center">Mức cảnh báo</th>
                                </tr>
                            </thead>
                            <tbody>
                                <c:forEach var="ls" items="${lowStockItems}">
                                    <tr>
                                        <td>
                                            <span class="fw-semibold"><c:out value="${ls['productCode']}"/></span> -
                                            <c:out value="${ls['partName']}"/>
                                        </td>
                                        <td class="text-end fw-bold"><c:out value="${ls['availableStock']}"/></td>
                                        <td class="text-end"><c:out value="${ls['lowStockThreshold']}"/></td>
                                        <td class="text-center">
                                            <c:choose>
                                                <c:when test="${ls['alertType'] == 'OUT_OF_STOCK'}">
                                                    <span class="badge bg-danger">Hết hàng</span>
                                                </c:when>
                                                <c:otherwise>
                                                    <span class="badge bg-warning text-dark">Sắp hết</span>
                                                </c:otherwise>
                                            </c:choose>
                                        </td>
                                    </tr>
                                </c:forEach>
                                <c:if test="${empty lowStockItems}">
                                    <tr><td colspan="4" class="text-center text-muted py-3">Không có mặt hàng sắp hết hoặc hết hàng.</td></tr>
                                </c:if>
                            </tbody>
                        </table>
                    </div>
                </div>
            </div>
        </div>
        <div class="col-lg-6">
            <div class="card shadow-sm border-0 rounded-4 h-100">
                <div class="card-body p-4">
                    <div class="d-flex justify-content-between align-items-center flex-wrap gap-2 mb-3">
                        <h5 class="fw-bold text-warning mb-0">
                            <i class="fas fa-clock me-2"></i>Tồn kho lâu ngày (&ge; <c:out value="${paramIdleDays}"/> ngày)
                        </h5>
                        <form action="${pageContext.request.contextPath}/admin/inventory" method="GET" class="d-flex align-items-center gap-2">
                            <input type="number" name="idleDays" min="1" value="${paramIdleDays}" class="form-control form-control-sm" style="width: 80px;">
                            <button type="submit" class="btn btn-sm btn-outline-secondary">Lọc</button>
                        </form>
                    </div>
                    <div class="table-responsive">
                        <table class="table table-sm table-hover align-middle mb-0">
                            <thead class="table-light">
                                <tr>
                                    <th>Linh kiện</th>
                                    <th class="text-end">Tồn kho</th>
                                    <th class="text-end">Số ngày đứng</th>
                                </tr>
                            </thead>
                            <tbody>
                                <c:forEach var="ag" items="${agingStockItems}">
                                    <tr>
                                        <td>
                                            <span class="fw-semibold"><c:out value="${ag['productCode']}"/></span> -
                                            <c:out value="${ag['partName']}"/>
                                        </td>
                                        <td class="text-end fw-semibold"><c:out value="${ag['stockQuantity']}"/></td>
                                        <td class="text-end"><span class="badge bg-secondary"><c:out value="${ag['idleDays']}"/> ngày</span></td>
                                    </tr>
                                </c:forEach>
                                <c:if test="${empty agingStockItems}">
                                    <tr><td colspan="3" class="text-center text-muted py-3">Không có mặt hàng tồn kho lâu ngày.</td></tr>
                                </c:if>
                            </tbody>
                        </table>
                    </div>
                </div>
            </div>
        </div>
    </div>
</c:if>

<c:if test="${not empty categorySummary}">
    <div class="card shadow-sm border-0 rounded-4">
        <div class="card-body p-4">
            <h5 class="fw-bold mb-3"><i class="fas fa-chart-bar me-2 text-primary"></i>Thống kê tồn kho theo danh mục</h5>
            <div class="table-responsive">
                <table class="table table-hover align-middle mb-0">
                    <thead class="table-light">
                        <tr>
                            <th>Danh mục</th>
                            <th class="text-end">Số mã linh kiện</th>
                            <th class="text-end">Tổng tồn kho</th>
                            <th class="text-end">Đang giữ</th>
                            <th class="text-end">Khả dụng</th>
                            <th class="text-end">Hỏng / lỗi</th>
                        </tr>
                    </thead>
                    <tbody>
                        <c:forEach var="cs" items="${categorySummary}">
                            <tr>
                                <td class="fw-semibold"><c:out value="${cs['categoryName']}"/></td>
                                <td class="text-end"><c:out value="${cs['partCount']}"/></td>
                                <td class="text-end fw-bold"><c:out value="${cs['totalStock']}"/></td>
                                <td class="text-end"><c:out value="${cs['totalReserved']}"/></td>
                                <td class="text-end text-success fw-semibold"><c:out value="${cs['availableStock']}"/></td>
                                <td class="text-end text-danger"><c:out value="${cs['totalDamaged']}"/></td>
                            </tr>
                        </c:forEach>
                    </tbody>
                </table>
            </div>
        </div>
    </div>
</c:if>

<jsp:include page="/views/components/footer.jsp" />
