<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@ taglib uri="jakarta.tags.core" prefix="c" %>
<%@ taglib uri="jakarta.tags.fmt" prefix="fmt" %>

<jsp:include page="/views/components/admin_header.jsp" />
<jsp:include page="/views/components/admin_sidebar.jsp" />

<div class="gz-admin-head d-flex justify-content-between align-items-center flex-wrap gap-2 mb-4">
    <h1 class="gz-admin-title h2 mb-0"><i class="fas fa-warehouse me-2 text-primary"></i>Quản lý Tồn kho Linh kiện</h1>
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
        <div class="small mb-2">Đối soát theo tồn vật lý = IN_STOCK + RESERVED + DAMAGED; khả dụng = tồn kho - đang giữ - hỏng/lỗi. Hãy kiểm tra dữ liệu trước khi tiếp tục bán hàng.</div>
        <c:if test="${canManageInventory}"><form action="${pageContext.request.contextPath}/admin/inventory" method="POST" class="d-inline">
            <input type="hidden" name="action" value="syncInventoryToSerials">
            <button type="submit" class="btn btn-sm btn-warning" data-gz-confirm="Đồng bộ số tồn vật lý theo trạng thái Serial hiện có? Thao tác này sẽ cập nhật các số tổng tồn/đang giữ/hỏng, không tạo Serial mới.">
                <i class="fas fa-rotate me-1"></i>Đồng bộ tồn kho theo Serial
            </button>
        </form></c:if>
        <details class="mt-2">
            <summary class="small fw-semibold">Xem danh sách chênh lệch</summary>
            <div class="table-responsive mt-2"><table class="table table-sm table-bordered bg-white mb-0">
                <thead><tr><th>Part ID</th><th>Tồn vật lý</th><th>Đang giữ</th><th>Hỏng/lỗi</th><th>Serial khả dụng</th><th>Serial giữ</th><th>Serial hỏng</th><th>Chênh lệch tổng</th></tr></thead>
                <tbody><c:forEach var="mismatch" items="${serialMismatchReport}" begin="0" end="49">
                    <tr><td>#${mismatch.partId}</td><td>${mismatch.stockQuantity}</td><td>${mismatch.reservedQuantity}</td><td>${mismatch.damagedQuantity}</td><td>${mismatch.serialInStock}</td><td>${mismatch.serialReserved}</td><td>${mismatch.serialDamaged}</td><td class="text-danger fw-semibold">${mismatch.difference}</td></tr>
                </c:forEach></tbody>
            </table></div>
        </details>
    </div>
</c:if>
<c:if test="${empty serialMismatchReport}">
    <div class="alert alert-success border shadow-sm mb-4">
        <i class="fas fa-check-circle me-2"></i><strong>Đối soát Serial: 0 linh kiện lệch Serial.</strong>
        <span class="small ms-1">Số tồn vật lý, số đang giữ và số hỏng/lỗi khớp với trạng thái Serial.</span>
    </div>
</c:if>

<datalist id="inventoryPartSuggestions">
    <c:forEach var="p" items="${partsList}">
        <option value="<c:out value='${p.productCode}'/> — <c:out value='${p.partName}'/> (#${p.partId})" data-part-id="${p.partId}"></option>
    </c:forEach>
</datalist>

<div class="card shadow-sm border-0 rounded-4 mb-4">
    <div class="card-body p-4">
        <h5 class="card-title fw-bold text-primary mb-3"><i class="fas fa-sliders-h me-2"></i>Điều chỉnh tồn kho / Kiểm kê / Hỏng & thất thoát</h5>
        <c:if test="${canManageInventory}"><form id="inventoryAdjustForm" action="${pageContext.request.contextPath}/admin/inventory" method="POST" class="row g-3 align-items-end">
            <input type="hidden" name="action" value="adjustStock">
            <div class="col-lg-4">
                <label class="form-label fw-semibold">Linh kiện</label>
                <input type="search" id="inventoryPartSearch" class="form-control" list="inventoryPartSuggestions"
                       data-hidden-target="inventoryPartId" placeholder="Gõ tên linh kiện hoặc mã SKU để tìm..." autocomplete="off" required>
                <input type="hidden" name="partId" id="inventoryPartId">
            </div>
            <div class="col-lg-3">
                <label class="form-label fw-semibold">Loại điều chỉnh</label>
                <select name="txType" id="inventoryTxType" class="form-select" required>
                    <option value="ADJUSTMENT_INCREASE">Kiểm kê tăng (+) / nhập bổ sung</option>
                    <option value="DAMAGED">Kiểm kê giảm (-) / Ghi nhận hỏng &amp; thất thoát</option>
                </select>
            </div>
            <div class="col-lg-2">
                <label class="form-label fw-semibold">Số lượng</label>
                <input type="number" name="deltaQty" id="inventoryDeltaQty" class="form-control" min="1" step="1" value="1" required>
            </div>
            <div class="col-lg-3">
                <label class="form-label fw-semibold">Lý do</label>
                <input type="text" name="reason" class="form-control" maxlength="500" placeholder="Kiểm kê định kỳ, rơi vỡ..." required>
            </div>
            <div class="col-12" id="newSerialEntry">
                <label class="form-label fw-semibold mb-2" for="newSerialTagInput">Serial mới</label>
                <textarea name="serialNumbers" id="newSerialNumbers" class="d-none" aria-hidden="true" tabindex="-1"></textarea>
                <div class="gz-serial-editor" id="newSerialTagEditor" role="group" aria-label="Danh sách Serial mới">
                    <input type="text" class="gz-serial-chip-edit" id="newSerialTagInput" autocomplete="off" aria-label="Nhập mã Serial mới" placeholder="Nhập Serial, nhấn Enter hoặc dấu phẩy để thêm...">
                </div>
                <div class="gz-serial-tools">
                    <label class="btn btn-sm btn-outline-secondary mb-0" for="serialImportFile"><i class="fas fa-file-import me-1"></i>Nhập CSV/TXT</label>
                    <input type="file" id="serialImportFile" accept=".csv,.txt,text/csv,text/plain" hidden>
                    <span class="small text-muted" id="serialTagCount">0 Serial</span>
                </div>
                <div class="form-text">Dán nhiều mã Serial theo từng dòng, dấu phẩy hoặc chấm phẩy. Bấm vào tag để chỉnh sửa; nhấn Enter để xác nhận.</div>

</div>
            <div class="col-12" id="existingSerialPicker" hidden>
                <div class="d-flex justify-content-between align-items-center gap-2 flex-wrap">
                    <label class="form-label fw-semibold mb-1">Chọn Serial IN_STOCK cần giảm / ghi nhận hỏng / thất thoát</label>
                    <span class="badge bg-primary" id="selectedSerialCount">Đã chọn 0 Serial</span>
                </div>
                <input type="search" id="serialSearch" class="form-control form-control-sm mb-2" placeholder="Tìm theo mã Serial...">
                <div id="serialSelectionList" class="border rounded-3 p-2 bg-light" style="max-height:240px;overflow-y:auto;">
                    <div class="small text-muted">Chọn linh kiện để tải danh sách Serial khả dụng.</div>
                </div>
                <div id="serialSelectionHint" class="form-text">Số lượng sẽ tự cập nhật theo số Serial được tích chọn. Serial đang giữ cho đơn hàng không xuất hiện trong danh sách.</div>
            </div>
            <div class="col-12">
                <button type="submit" class="btn btn-primary"><i class="fas fa-save me-1"></i> Cập nhật tồn kho</button>
            </div>
        </form></c:if>
    </div>
</div>

<div class="card shadow-sm border-0 rounded-4 mb-4">
    <div class="card-body p-4">
        <h6 class="fw-bold mb-2"><i class="fas fa-barcode text-primary me-2"></i>Bổ sung Serial cho tồn kho cũ</h6>
        <p class="small text-muted mb-3">Tạo Serial IN_STOCK còn thiếu theo số tồn khả dụng đã ghi nhận (tồn kho - đang giữ - hỏng/lỗi). Số tồn kho không bị tăng thêm.</p>
        <c:if test="${canManageInventory}"><form action="${pageContext.request.contextPath}/admin/inventory" method="POST" class="row g-2 align-items-end gz-admin-filterbar">
            <input type="hidden" name="action" value="fillMissingSerials">
            <div class="col-md-8">
                <label class="form-label fw-semibold">Linh kiện cần đối soát</label>
                <input type="search" id="missingSerialPartSearch" class="form-control" list="inventoryPartSuggestions"
                       data-hidden-target="missingSerialPartId" placeholder="Gõ tên linh kiện hoặc mã SKU để tìm..." autocomplete="off" required>
                <input type="hidden" name="partId" id="missingSerialPartId">
            </div>
            <div class="col-md-4">
                <button type="submit" class="btn btn-outline-primary w-100" data-gz-confirm="Bổ sung đúng số Serial IN_STOCK còn thiếu cho linh kiện này? Số tồn kho hiện tại sẽ được giữ nguyên.">
                    <i class="fas fa-plus-circle me-1"></i>Bổ sung Serial thiếu
                </button>
            </div>
        </form></c:if>
    </div>
</div>

<div class="card shadow-sm border-0 rounded-4 mb-4">
    <div class="card-body p-4">
        <div class="d-flex justify-content-between align-items-center flex-wrap gap-2 mb-3">
            <div>
                <h5 class="fw-bold mb-1">Danh sách tồn kho chi tiết</h5>
                <small class="text-muted">Thứ tự mặc định: ID linh kiện mới nhất → cũ nhất (ID giảm dần).</small>
            </div>
            <c:url var="inventoryExportUrl" value="/admin/export-report">
                <c:param name="type" value="inventory"/><c:param name="keyword" value="${paramKeyword}"/>
                <c:param name="categoryId" value="${categoryFilter}"/><c:param name="brandId" value="${brandFilter}"/>
                <c:param name="stockStatus" value="${stockFilter}"/>
            </c:url>
            <form action="${pageContext.request.contextPath}/admin/inventory" method="GET" class="gz-flatsearch gz-filterbar row g-2 align-items-end gz-admin-filterbar">
                <div class="col-xl-3 col-md-6"><label class="form-label small mb-1">Từ khóa</label>
                    <input type="search" name="keyword" value="<c:out value='${paramKeyword}'/>" class="form-control form-control-sm" placeholder="Tên linh kiện hoặc mã SKU..."></div>
                <div class="col-xl-2 col-md-6"><label class="form-label small mb-1">Danh mục linh kiện</label>
                    <select name="categoryId" class="form-select form-select-sm"><option value="">Tất cả danh mục</option>
                        <c:forEach var="cat" items="${inventoryCategories}"><option value="${cat.id}" ${categoryFilter == cat.id ? 'selected' : ''}><c:out value="${cat.name}"/></option></c:forEach>
                    </select></div>
                <div class="col-xl-2 col-md-6"><label class="form-label small mb-1">Hãng sản xuất</label>
                    <select name="brandId" class="form-select form-select-sm"><option value="">Tất cả thương hiệu</option>
                        <c:forEach var="brand" items="${inventoryBrands}"><option value="${brand.id}" ${brandFilter == brand.id ? 'selected' : ''}><c:out value="${brand.name}"/></option></c:forEach>
                    </select></div>
                <div class="col-xl-2 col-md-6"><label class="form-label small mb-1">Tình trạng tồn</label>
                    <select name="stockStatus" class="form-select form-select-sm">
                        <option value="ALL" ${stockFilter == 'ALL' ? 'selected' : ''}>Tất cả</option>
                        <option value="STABLE" ${stockFilter == 'STABLE' ? 'selected' : ''}>Ổn định</option>
                        <option value="LOW" ${stockFilter == 'LOW' ? 'selected' : ''}>Sắp hết</option>
                        <option value="OUT" ${stockFilter == 'OUT' ? 'selected' : ''}>Hết hàng</option>
                    </select></div>
                <div class="col-xl-3 col-md-12 d-flex gap-2">
                    <button type="submit" class="btn btn-sm btn-primary"><i class="fas fa-filter me-1"></i>Lọc</button>
                    <a href="${pageContext.request.contextPath}/admin/inventory" class="btn btn-sm btn-outline-secondary">Xóa lọc</a>
                    <a href="${inventoryExportUrl}" class="btn btn-sm btn-success"><i class="fas fa-file-excel me-1"></i>Xuất XLSX</a>
                </div>
            </form>
        </div>
        <div class="table-responsive">
            <table class="table table-sm table-hover align-middle mb-0 gz-inventory-table gz-table-row-auto">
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
                        <th class="text-center gz-action-column">Trạng thái kho / cập nhật</th>
                        <th class="text-center">Serial</th>
                    </tr>
                </thead>
                <tbody>
                    <c:forEach var="item" items="${inventoryList}">
                        <c:set var="avail" value="${item.stockQuantity - item.reservedQuantity - item.damagedQuantity}"/>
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
                            <td class="text-center gz-inventory-actions">
                                <c:choose>
                                    <c:when test="${item.status == 'ACTIVE'}"><span class="badge bg-success">Đang hoạt động</span></c:when>
                                    <c:otherwise><span class="badge bg-secondary">Ngừng hoạt động</span></c:otherwise>
                                </c:choose>
                                <c:if test="${canManageInventory}"><form action="${pageContext.request.contextPath}/admin/inventory" method="POST" class="mt-1">
                                    <input type="hidden" name="action" value="updateAvailabilityStatus">
                                    <input type="hidden" name="partId" value="${item.partId}">
                                    <button type="submit" class="btn btn-sm btn-outline-primary gz-inventory-refresh" title="Đồng bộ trạng thái còn hàng" aria-label="Đồng bộ trạng thái còn hàng" ${avail <= 0 ? 'disabled' : ''}>
                                        <i class="fas fa-rotate"></i>
                                    </button>
                                </form></c:if>
                            </td>
                            <td class="text-center gz-inventory-actions">
                                <button type="button" class="btn btn-sm btn-outline-dark js-open-serial-modal"
                                        data-serial-part-id="${item.partId}" data-serial-part-name="<c:out value='${matchedName}'/>">
                                    <i class="fas fa-barcode"></i> Xem Serial
                                </button>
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
                        <i class="fas fa-exclamation-triangle me-2"></i>Cảnh báo sắp hết / hết hàng (<c:out value="${lowStockPagination.totalItems}"/>)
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
                    <c:set var="pagination" value="${lowStockPagination}" scope="request"/>
                    <jsp:include page="/views/components/pagination.jsp">
                        <jsp:param name="url" value="${lowStockPaginationUrl}"/>
                        <jsp:param name="pageParam" value="alertPage"/>
                    </jsp:include>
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

<div class="modal fade" id="inventorySerialModal" tabindex="-1" aria-hidden="true">
    <div class="modal-dialog modal-xl modal-dialog-scrollable">
        <div class="modal-content rounded-4 border-0 shadow">
            <div class="modal-header">
                <div>
                    <h5 class="modal-title fw-bold mb-1" id="inventorySerialModalTitle">Danh sách Serial</h5>
                    <div class="small text-muted">Lọc trạng thái, tìm mã và cập nhật nhiều Serial cùng lúc.</div>
                </div>
                <button type="button" class="btn-close" data-bs-dismiss="modal" aria-label="Đóng"></button>
            </div>
            <div class="modal-body">
                <div class="row g-2 align-items-end mb-3">
                    <div class="col-md-3">
                        <label class="form-label small fw-semibold" for="inventorySerialStatusFilter">Trạng thái</label>
                        <select id="inventorySerialStatusFilter" class="form-select form-select-sm">
                            <option value="">Tất cả trạng thái</option>
                            <option value="IN_STOCK">Sẵn sàng bán</option>
                            <option value="RESERVED">Đang giữ đơn</option>
                            <option value="DAMAGED">Hỏng / lỗi</option>
                            <option value="SOLD">Đã bán</option>
                            <option value="RETURNED">Khách trả</option>
                        </select>
                    </div>
                    <div class="col-md-3">
                        <label class="form-label small fw-semibold" for="inventorySerialSearch">Tìm Serial</label>
                        <input type="search" id="inventorySerialSearch" class="form-control form-control-sm" placeholder="Nhập mã Serial...">
                    </div>
                    <div class="col-md-4">
                        <label class="form-label small fw-semibold" for="inventorySerialTarget">Thao tác nhanh</label>
                        <select id="inventorySerialTarget" class="form-select form-select-sm">
                            <option value="DAMAGED">Báo hỏng / lỗi (giảm khả dụng)</option>
                            <option value="IN_STOCK">Phục hồi về sẵn sàng bán</option>
                        </select>
                    </div>
                    <div class="col-md-2">
                        <button type="button" id="inventorySerialApply" class="btn btn-sm btn-primary w-100" disabled>Áp dụng</button>
                    </div>
                </div>
                <div class="d-flex justify-content-between align-items-center mb-2">
                    <span class="small text-muted" id="inventorySerialSummary">Đang tải Serial...</span>
                    <span class="badge bg-primary" id="inventorySerialSelectedCount">Đã chọn 0 Serial</span>
                </div>
                <div id="inventorySerialMessage" class="alert d-none py-2 small" role="alert"></div>
                <div class="table-responsive border rounded-3" id="inventorySerialScroll" style="max-height:46vh;overflow-y:auto">
                    <table class="table table-hover table-sm align-middle mb-0">
                        <thead class="table-light">
                            <tr>
                                <th class="text-center"><input type="checkbox" class="form-check-input" id="inventorySerialSelectAll" aria-label="Chọn tất cả Serial có thể điều chỉnh"></th>
                                <th>Mã Serial</th>
                                <th>Trạng thái</th>
                                <th>Ngày nhập</th>
                                <th>Đơn hàng</th>
                            </tr>
                        </thead>
                        <tbody id="inventorySerialRows">
                            <tr><td colspan="5" class="text-center text-muted py-4">Đang tải Serial...</td></tr>
                        </tbody>
                    </table>
                </div>
                <div class="form-text mt-2">Chỉ Serial IN_STOCK mới có thể chuyển sang Hỏng/Lỗi; chỉ Serial DAMAGED mới có thể phục hồi. Serial RESERVED, SOLD và RETURNED được khóa để bảo toàn lịch sử đơn hàng.</div>
                <nav id="inventorySerialPagination" class="d-flex justify-content-center align-items-center flex-wrap gap-1 mt-2 py-2 bg-white" style="position:sticky;bottom:0;z-index:2" aria-label="Phân trang Serial"></nav>
            </div>
            <div class="modal-footer justify-content-between">
                <a href="#" id="inventorySerialFullPage" class="btn btn-sm btn-outline-secondary">Mở trang Serial đầy đủ</a>
                <button type="button" class="btn btn-secondary" data-bs-dismiss="modal">Đóng</button>
            </div>
        </div>
    </div>
</div>

<script>
(function(){
 var form=document.getElementById('inventoryAdjustForm'),hidden=document.getElementById('newSerialNumbers'),editor=document.getElementById('newSerialTagEditor'),input=document.getElementById('newSerialTagInput'),file=document.getElementById('serialImportFile'),count=document.getElementById('serialTagCount');
 if(!form||!hidden||!editor||!input)return;var tags=[],editing=-1;
 function unique(list){var seen=new Set();return list.map(function(x){return String(x||"").trim();}).filter(function(x){var k=x.toUpperCase();if(!k||seen.has(k))return false;seen.add(k);return true;});}
 function sync(){hidden.value=tags.join('\n');if(count)count.textContent=tags.length+' Serial';}
 function render(){editor.querySelectorAll(".gz-serial-chip").forEach(function(n){n.remove();});tags.forEach(function(v,i){var chip=document.createElement("button");chip.type="button";chip.className="gz-serial-chip";chip.textContent=v;chip.title="Bấm để sửa Serial này";chip.addEventListener("click",function(){if(editing>=0&&input.value.trim())commit();editing=i;input.value=tags[i];input.focus();input.select();});editor.insertBefore(chip,input);});sync();}
 function commit(){var v=input.value.trim();if(!v)return;if(editing>=0){tags[editing]=v;editing=-1;}else tags.push(v);tags=unique(tags);input.value="";render();}
 function addMany(raw){var vals=String(raw||"").split(/[\r\n,;]+/).map(function(v){return v.trim();}).filter(Boolean);if(input.value.trim())commit();tags=unique(tags.concat(vals));render();}
 input.addEventListener("keydown",function(e){if(e.key==="Enter"||e.key===","){e.preventDefault();e.stopPropagation();commit();input.focus();}else if(e.key==="Backspace"&&!input.value&&tags.length){e.preventDefault();input.value=tags.pop();editing=-1;render();input.focus();}});
 input.addEventListener("beforeinput",function(e){if(e.inputType==="insertLineBreak"||e.inputType==="insertParagraph"){e.preventDefault();commit();}});
 input.addEventListener("paste",function(e){var txt=(e.clipboardData||window.clipboardData).getData("text");if(/[\r\n,;]/.test(txt)){e.preventDefault();addMany(txt);input.focus();}});
 input.addEventListener("blur",function(){if(input.value.trim())commit();});editor.addEventListener("click",function(e){if(e.target===editor)input.focus();});
 if(file)file.addEventListener("change",function(){var f=file.files&&file.files[0];if(!f)return;var reader=new FileReader();reader.onload=function(){addMany(reader.result||"");file.value="";};reader.onerror=function(){window.alert("Cannot read the selected Serial file.");file.value="";};reader.readAsText(f);});
 form.addEventListener("submit",function(){if(input.value.trim())commit();sync();});render();
})();
</script>
<script>
(function () {
    var datalist = document.getElementById('inventoryPartSuggestions');
    if (!datalist) return;
    var options = Array.from(datalist.options);
    document.querySelectorAll('[data-hidden-target]').forEach(function (searchInput) {
        var hidden = document.getElementById(searchInput.dataset.hiddenTarget);
        if (!hidden) return;
        function resolve() {
            var value = (searchInput.value || '').trim().toLocaleLowerCase();
            var match = options.find(function (option) {
                return option.value.trim().toLocaleLowerCase() === value;
            });
            hidden.value = match ? (match.dataset.partId || '') : '';
            searchInput.setCustomValidity(match ? '' : 'Chọn linh kiện từ danh sách gợi ý theo tên hoặc SKU.');
            if (hidden.id === 'inventoryPartId') hidden.dispatchEvent(new Event('change', {bubbles:true}));
        }
        searchInput.addEventListener('input', resolve);
        searchInput.addEventListener('change', resolve);
        searchInput.addEventListener('blur', resolve);
        searchInput.form.addEventListener('submit', function (event) {
            resolve();
            if (!hidden.value) { event.preventDefault(); searchInput.reportValidity(); }
        });
    });
})();
</script>
<script>
(function () {
    var form = document.getElementById('inventoryAdjustForm');
    if (!form) return;
    var part = document.getElementById('inventoryPartId');
    var type = document.getElementById('inventoryTxType');
    var qty = document.getElementById('inventoryDeltaQty');
    var entry = document.getElementById('newSerialEntry');
    var newSerials = document.getElementById('newSerialNumbers');
    var picker = document.getElementById('existingSerialPicker');
    var list = document.getElementById('serialSelectionList');
    var countBadge = document.getElementById('selectedSerialCount');
    var search = document.getElementById('serialSearch');
    var requestId = 0;
    function selectedCount() { return list ? list.querySelectorAll('input[name="selectedSerialNumbers"]:checked').length : 0; }
    function refreshCount() {
        var count = selectedCount();
        qty.value = count;
        if (countBadge) countBadge.textContent = 'Đã chọn ' + count + ' Serial';
    }
    function filterSerials() {
        var q = (search.value || '').trim().toLowerCase();
        list.querySelectorAll('label[data-serial]').forEach(function (label) { label.hidden = !!q && !label.dataset.serial.includes(q); });
    }
    function renderSerials(serials) {
        list.replaceChildren();
        if (!serials.length) {
            var empty = document.createElement('div');
            empty.className = 'small text-muted py-2';
            empty.textContent = 'Linh kiện này hiện không có Serial IN_STOCK để chọn.';
            list.appendChild(empty);
            refreshCount();
            return;
        }
        serials.forEach(function (serial) {
            var label = document.createElement('label');
            label.className = 'd-flex align-items-center gap-2 py-1 border-bottom small';
            label.dataset.serial = String(serial).toLowerCase();
            var checkbox = document.createElement('input');
            checkbox.type = 'checkbox';
            checkbox.name = 'selectedSerialNumbers';
            checkbox.value = serial;
            checkbox.className = 'form-check-input mt-0';
            checkbox.addEventListener('change', refreshCount);
            var value = document.createElement('span');
            value.className = 'font-monospace';
            value.textContent = serial;
            label.appendChild(checkbox);
            label.appendChild(value);
            list.appendChild(label);
        });
        refreshCount();
        filterSerials();
    }
    async function loadSerials() {
        var id = ++requestId;
        if (!part.value) { list.textContent = 'Chọn linh kiện để tải danh sách Serial khả dụng.'; refreshCount(); return; }
        list.textContent = 'Đang tải Serial IN_STOCK...';
        try {
            var url = '${pageContext.request.contextPath}/admin/inventory?action=listAvailableSerials&partId=' + encodeURIComponent(part.value);
            var response = await fetch(url, {headers: {'Accept': 'application/json'}, credentials: 'same-origin'});
            if (!response.ok) throw new Error('HTTP ' + response.status);
            var serials = await response.json();
            if (id !== requestId) return;
            renderSerials(Array.isArray(serials) ? serials : []);
        } catch (error) {
            if (id !== requestId) return;
            list.textContent = 'Không tải được danh sách Serial. Vui lòng tải lại trang và thử lại.';
        }
    }
    function refreshMode() {
        var increase = type.value === 'ADJUSTMENT_INCREASE';
        entry.hidden = !increase;
        picker.hidden = increase;
        newSerials.required = false;
        qty.readOnly = !increase;
        if (increase) qty.value = Math.max(1, parseInt(qty.value, 10) || 1);
        else { refreshCount(); loadSerials(); }
    }
    type.addEventListener('change', refreshMode);
    part.addEventListener('change', function () { if (type.value !== 'ADJUSTMENT_INCREASE') loadSerials(); });
    search.addEventListener('input', filterSerials);
    form.addEventListener('submit', function (event) {
        if (type.value === 'ADJUSTMENT_INCREASE') {
            var entered = newSerials.value.split(/\r?\n/).map(function (x) { return x.trim(); }).filter(Boolean);
            if (entered.length !== Number(qty.value)) { event.preventDefault(); window.alert('Số Serial mới phải đúng bằng số lượng tăng.'); }
        } else if (selectedCount() !== Number(qty.value) || selectedCount() === 0) {
            event.preventDefault();
            window.alert('Vui lòng tích chọn đúng số lượng Serial IN_STOCK cần điều chỉnh.');
        }
    });
    refreshMode();
})();


(function () {
    function initializeSerialModal() {
        var modalElement = document.getElementById('inventorySerialModal');
        if (!modalElement || typeof bootstrap === 'undefined') return;
        var modal = bootstrap.Modal.getOrCreateInstance(modalElement);
        var title = document.getElementById('inventorySerialModalTitle');
        var statusFilter = document.getElementById('inventorySerialStatusFilter');
        var search = document.getElementById('inventorySerialSearch');
        var target = document.getElementById('inventorySerialTarget');
        var applyButton = document.getElementById('inventorySerialApply');
        var selectAll = document.getElementById('inventorySerialSelectAll');
        var selectedCount = document.getElementById('inventorySerialSelectedCount');
        var summary = document.getElementById('inventorySerialSummary');
        var tbody = document.getElementById('inventorySerialRows');
        var message = document.getElementById('inventorySerialMessage');
        var fullPage = document.getElementById('inventorySerialFullPage');
        var contextPath = '<%= request.getContextPath() %>';
        var currentPartId = null;
        var serials = [];
        var serialPage = {page:1,pages:1,total:0,pageSize:20};
        var serialRequestId = 0;
        var searchTimer = null;

        function showMessage(text, isError) {
            message.textContent = text;
            message.className = 'alert py-2 small ' + (isError ? 'alert-danger' : 'alert-success');
        }
        function statusLabel(state) {
            var labels = {IN_STOCK:'Sẵn sàng bán', RESERVED:'Đang giữ đơn', DAMAGED:'Hỏng / lỗi',
                DEFECTIVE:'Hỏng / lỗi', SOLD:'Đã bán', RETURNED:'Khách trả'};
            return labels[state] || state || 'Không rõ';
        }
        function statusClass(state) {
            if (state === 'IN_STOCK') return 'bg-success';
            if (state === 'RESERVED') return 'bg-warning text-dark';
            if (state === 'DAMAGED' || state === 'DEFECTIVE') return 'bg-danger';
            if (state === 'SOLD') return 'bg-primary';
            return 'bg-secondary';
        }
        function isSelectable(state) {
            return target.value === 'DAMAGED' ? state === 'IN_STOCK'
                : (state === 'DAMAGED' || state === 'DEFECTIVE');
        }
        function updateSelection() {
            var boxes = Array.from(tbody.querySelectorAll('.serial-row-check:not(:disabled)'));
            var checked = boxes.filter(function (box) { return box.checked; }).length;
            selectedCount.textContent = 'Đã chọn ' + checked + ' Serial';
            applyButton.disabled = checked === 0;
            selectAll.checked = boxes.length > 0 && checked === boxes.length;
            selectAll.indeterminate = checked > 0 && checked < boxes.length;
        }
        function renderPagination() {
            var nav = document.getElementById('inventorySerialPagination');
            if (!nav) return;
            nav.replaceChildren();
            function add(label, page, disabled, active) {
                var button = document.createElement('button');
                button.type = 'button';
                button.className = 'btn btn-sm ' + (active ? 'btn-primary' : 'btn-outline-secondary');
                button.textContent = label;
                button.disabled = !!disabled;
                if (active) button.setAttribute('aria-current','page');
                button.addEventListener('click', function () { loadSerials(page); });
                nav.appendChild(button);
            }
            add('« Trước', serialPage.page - 1, serialPage.page <= 1, false);
            var pages = [], current = serialPage.page, last = serialPage.pages;
            pages.push(1);
            for (var n=Math.max(2,current-1); n<=Math.min(last-1,current+1); n++) pages.push(n);
            if (last > 1) pages.push(last);
            var previous = 0;
            pages.forEach(function (n) {
                if (previous && n > previous + 1) {
                    var dots=document.createElement('span'); dots.className='px-1 text-muted'; dots.textContent='\u2026'; nav.appendChild(dots);
                }
                add(String(n), n, false, n===current); previous=n;
            });
            add('Sau »', serialPage.page + 1, serialPage.page >= last, false);
        }
        function render() {
            tbody.replaceChildren();
            tbody.style.opacity = ''; tbody.style.pointerEvents = ''; var scrollBox = document.getElementById('inventorySerialScroll'); if (scrollBox) scrollBox.scrollTop = 0;
            summary.textContent = 'Hiển thị ' + serials.length + ' / ' + serialPage.total + ' Serial - Trang ' + serialPage.page + '/' + serialPage.pages;
            if (!serials.length) {
                var empty = document.createElement('tr');
                var cell = document.createElement('td'); cell.colSpan = 5;
                cell.className = 'text-center text-muted py-4';
                cell.textContent = 'Không có Serial phù hợp bộ lọc.';
                empty.appendChild(cell); tbody.appendChild(empty);
                updateSelection(); renderPagination(); return;
            }
            serials.forEach(function (item) {
                var state = String(item.status || '').toUpperCase();
                var row = document.createElement('tr');
                var checkCell = document.createElement('td'); checkCell.className = 'text-center';
                var check = document.createElement('input'); check.type = 'checkbox';
                check.className = 'form-check-input serial-row-check'; check.value = item.serialId;
                check.disabled = !isSelectable(state) || !item.serialId;
                check.addEventListener('change', updateSelection); checkCell.appendChild(check); row.appendChild(checkCell);
                var serialCell = document.createElement('td'); var serialCode = document.createElement('code');
                serialCode.textContent = item.serialNumber || ''; serialCell.appendChild(serialCode); row.appendChild(serialCell);
                var statusCell = document.createElement('td'); var badge = document.createElement('span');
                badge.className = 'badge ' + statusClass(state); badge.textContent = statusLabel(state);
                statusCell.appendChild(badge); row.appendChild(statusCell);
                var dateCell = document.createElement('td'); dateCell.className = 'small text-muted';
                if (item.importedAt) { var date = new Date(item.importedAt); dateCell.textContent = isNaN(date.getTime()) ? String(item.importedAt).replace('T',' ') : date.toLocaleString('vi-VN'); }
                else dateCell.textContent = '\u2014'; row.appendChild(dateCell);
                var orderCell = document.createElement('td'); orderCell.className = 'small';
                orderCell.textContent = item.orderCode || '\u2014'; row.appendChild(orderCell); tbody.appendChild(row);
            });
            updateSelection(); renderPagination();
        }
        async function loadSerials(page) {
            var requestId = ++serialRequestId;
            var requestedPage = page || 1;
            if (!tbody.querySelector('tr')) { tbody.innerHTML = '<tr><td colspan="5" class="text-center text-muted py-4">Đang tải trang Serial...</td></tr>'; } else { tbody.style.opacity = '.45'; tbody.style.pointerEvents = 'none'; }
            summary.textContent = 'Đang tải Serial...';
            try {
                var params = new URLSearchParams({partId:currentPartId,format:'json',page:String(requestedPage),status:statusFilter.value,q:search.value.trim()});
                var response = await fetch(contextPath + '/admin/part-serials?' + params.toString(),
                    {headers:{'Accept':'application/json'}, credentials:'same-origin'});
                if (!response.ok) throw new Error('Không tải được Serial (HTTP ' + response.status + ').');
                var result = await response.json();
                if (requestId !== serialRequestId) return;
                serials = Array.isArray(result.items) ? result.items : [];
                serialPage = {page:Number(result.page)||1,pages:Number(result.pages)||1,total:Number(result.total)||0,pageSize:Number(result.pageSize)||20};
                render();
            } catch (error) {
                if (requestId !== serialRequestId) return;
                tbody.innerHTML = '<tr><td colspan="5" class="text-center text-danger py-4"></td></tr>';
                tbody.querySelector('td').textContent = error.message;
                summary.textContent = 'Không tải được dữ liệu.';
                var nav=document.getElementById('inventorySerialPagination'); if(nav)nav.replaceChildren();
            }
        }
        document.querySelectorAll('.js-open-serial-modal').forEach(function (button) {
            button.addEventListener('click', function () {
                currentPartId = button.dataset.serialPartId;
                title.textContent = 'Serial: ' + (button.dataset.serialPartName || ('Linh kiện #' + currentPartId));
                fullPage.href = contextPath + '/admin/part-serials?partId=' + encodeURIComponent(currentPartId);
                statusFilter.value = '';
                search.value = '';
                target.value = 'DAMAGED';
                message.className = 'alert d-none py-2 small'; tbody.replaceChildren(); tbody.style.opacity = ''; tbody.style.pointerEvents = '';
                serials = [];
                serialPage = {page:1,pages:1,total:0,pageSize:20};
                modal.show();
                loadSerials(1);
            });
        });
        statusFilter.addEventListener('change', function () { loadSerials(1); });
        search.addEventListener('input', function () {
            window.clearTimeout(searchTimer);
            searchTimer = window.setTimeout(function () { loadSerials(1); }, 250);
        });
        target.addEventListener('change', render);
        selectAll.addEventListener('change', function () {
            tbody.querySelectorAll('.serial-row-check:not(:disabled)').forEach(function (box) { box.checked = selectAll.checked; });
            updateSelection();
        });
        applyButton.addEventListener('click', async function () {
            var selected = Array.from(tbody.querySelectorAll('.serial-row-check:checked'));
            if (!selected.length || !currentPartId) return;
            var actionLabel = target.value === 'DAMAGED' ? 'chuyển sang Hỏng/Lỗi' : 'phục hồi về Sẵn sàng bán';
            if (!window.confirm('Bạn có chắc chắn muốn ' + actionLabel + ' ' + selected.length + ' Serial đã chọn?')) return;
            var data = new FormData();
            data.append('action', 'bulkUpdateStatus');
            data.append('partId', currentPartId);
            data.append('targetStatus', target.value);
            data.append('ajax', 'true');
            selected.forEach(function (box) { data.append('serialIds', box.value); });
            applyButton.disabled = true;
            try {
                var response = await fetch(contextPath + '/admin/part-serials', {method:'POST', body:data, credentials:'same-origin'});
                var result = await response.json();
                if (!response.ok || !result.success) throw new Error(result.message || 'Không thể cập nhật Serial.');
                showMessage(result.message, false);
                await loadSerials(serialPage.page);
                window.setTimeout(function () { window.location.reload(); }, 900);
            } catch (error) {
                showMessage(error.message, true);
                updateSelection();
            }
        });
    }
    if (document.readyState === 'loading') document.addEventListener('DOMContentLoaded', initializeSerialModal, {once:true});
    else initializeSerialModal();
})();
</script>

<style>.gz-inventory-table{width:100%;table-layout:fixed;font-size:.82rem}.gz-inventory-table th,.gz-inventory-table td{padding:.45rem .35rem;overflow-wrap:anywhere}.gz-inventory-table th:nth-child(1){width:5%}.gz-inventory-table th:nth-child(2){width:23%}.gz-inventory-table th:nth-child(3),.gz-inventory-table th:nth-child(4),.gz-inventory-table th:nth-child(5),.gz-inventory-table th:nth-child(6),.gz-inventory-table th:nth-child(7){width:7%}.gz-inventory-table th:nth-child(8){width:9%}.gz-inventory-table th:nth-child(9){width:16%}.gz-inventory-table th:nth-child(10){width:12%}.gz-inventory-refresh{width:30px;height:28px;padding:0;display:inline-flex;align-items:center;justify-content:center}.gz-inventory-actions form{margin-top:4px!important}</style>

<style>
.gz-inventory-table{width:100%!important;min-width:0!important;table-layout:fixed;font-size:.78rem}
.gz-inventory-table th,.gz-inventory-table td{padding:.38rem .32rem!important;vertical-align:middle;overflow-wrap:anywhere}
.gz-inventory-table th:nth-child(1){width:4%}.gz-inventory-table th:nth-child(2){width:22%}
.gz-inventory-table th:nth-child(3),.gz-inventory-table th:nth-child(4),.gz-inventory-table th:nth-child(5),.gz-inventory-table th:nth-child(6){width:7%}
.gz-inventory-table th:nth-child(7){width:7%}.gz-inventory-table th:nth-child(8){width:10%}
.gz-inventory-table th:nth-child(9){width:15%}.gz-inventory-table th:nth-child(10){width:14%}
.gz-inventory-table .gz-inventory-actions .btn{max-width:100%;padding:.25rem .35rem;font-size:.72rem;white-space:normal}
.gz-inventory-table .gz-inventory-refresh{width:30px}.gz-inventory-table .gz-inventory-actions form{margin:0!important}
</style>
<style>
.gz-inventory-table td:nth-child(9){white-space:nowrap}
.gz-inventory-table td:nth-child(9) .badge{vertical-align:middle;padding:.45em .7em;font-weight:600}
.gz-inventory-table td:nth-child(9) form{display:inline-block!important;margin:0 0 0 8px!important;vertical-align:middle}
.gz-inventory-table td:nth-child(9) .gz-inventory-refresh{width:30px!important;min-width:30px!important;max-width:30px!important;height:30px!important;min-height:30px!important;border-radius:50%!important;flex:none!important}
#inventorySerialScroll thead th{position:sticky;top:0;z-index:1;background:#f8f9fa}
#inventorySerialRows code{white-space:nowrap}
</style>
<jsp:include page="/views/components/footer.jsp" />
