
<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@ taglib uri="jakarta.tags.core" prefix="c" %>
<%@ taglib uri="jakarta.tags.fmt" prefix="fmt" %>

<jsp:include page="/views/components/admin_header.jsp" />
<jsp:include page="/views/components/admin_sidebar.jsp" />

<div class="d-flex justify-content-between flex-wrap flex-md-nowrap align-items-center pt-3 pb-2 mb-3 border-bottom">
    <h1 class="h2"><i class="fas fa-dolly me-2"></i>Quản lý Đơn Nhập Hàng (PO)</h1>
    <div>
        <a href="${pageContext.request.contextPath}/admin/supplier-returns" class="btn btn-outline-danger me-2">
            <i class="fas fa-undo me-1"></i> Quản lý Trả Hàng
        </a>
        <button class="btn btn-primary" data-bs-toggle="modal" data-bs-target="#addPoModal">
            <i class="fas fa-plus me-1"></i> Tạo Đơn Nhập
        </button>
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

<!-- Quy trình nhập hàng -->
<div class="alert alert-info py-2 small">
    <i class="fas fa-info-circle me-1"></i>
    <b>Quy trình:</b> Chờ xác nhận → Đã chốt (nhận hàng, nhập Serial) → Đã nhập kho.
    <b>Tồn kho chỉ được cộng khi đơn chuyển sang "Đã nhập kho".</b>
</div>

<!-- Tìm kiếm & lọc -->
<form action="${pageContext.request.contextPath}/admin/purchases" method="GET" class="row g-2 mb-3">
    <div class="col-md-4">
        <input type="text" name="q" value="<c:out value='${q}'/>" class="form-control" placeholder="Tìm theo mã đơn / tên nhà cung cấp...">
    </div>
    <div class="col-md-3">
        <select name="supplierId" class="form-select">
            <option value="">Tất cả nhà cung cấp</option>
            <c:forEach var="sup" items="${suppliers}">
                <option value="${sup.supplierId}" ${selectedSupplierId == sup.supplierId ? 'selected' : ''}><c:out value="${sup.supplierName}"/></option>
            </c:forEach>
        </select>
    </div>
    <div class="col-md-3">
        <select name="status" class="form-select">
            <option value="">Tất cả trạng thái</option>
            <option value="PENDING" ${statusFilter == 'PENDING' ? 'selected' : ''}>Chờ xác nhận</option>
            <option value="CONFIRMED" ${statusFilter == 'CONFIRMED' ? 'selected' : ''}>Đã chốt</option>
            <option value="RECEIVED" ${statusFilter == 'RECEIVED' ? 'selected' : ''}>Đã nhập kho</option>
            <option value="CANCELLED" ${statusFilter == 'CANCELLED' ? 'selected' : ''}>Đã hủy</option>
        </select>
    </div>
    <div class="col-md-2 d-flex gap-2">
        <button type="submit" class="btn btn-primary flex-fill"><i class="fas fa-search me-1"></i>Lọc</button>
        <a href="${pageContext.request.contextPath}/admin/purchases" class="btn btn-outline-secondary" title="Xóa bộ lọc"><i class="fas fa-times"></i></a>
    </div>
</form>

<div class="card shadow-sm border-0 rounded-4">
    <div class="card-body p-4">
        <div class="table-responsive">
            <table class="table table-hover align-middle">
                <thead class="table-light">
                    <tr>
                        <th>ID</th>
                        <th>Mã Đơn (PO)</th>
                        <th>Nhà Cung Cấp</th>
                        <th>Tổng tiền</th>
                        <th>Ngày tạo</th>
                        <th>Dự kiến giao</th>
                        <th>Trạng thái</th>
                        <th class="text-center">Thao tác</th>
                    </tr>
                </thead>
                <tbody>
                    <c:forEach var="po" items="${purchases}">
                        <tr>
                            <td>#${po.poId}</td>
                            <td>
                                <a href="${pageContext.request.contextPath}/admin/purchase-detail?poId=${po.poId}" class="text-decoration-none fw-bold text-primary" title="Xem chi tiết đơn này">
                                    <code class="fs-6"><c:out value="${po.poCode}"/></code> <i class="fas fa-external-link-alt small ms-1"></i>
                                </a>
                            </td>
                            <td class="fw-bold"><c:out value="${po.note}"/></td>
                            <td class="text-danger fw-semibold">
                                <fmt:formatNumber value="${po.totalCost}" type="currency" currencySymbol="₫" maxFractionDigits="0"/>
                            </td>
                            <td><fmt:formatDate value="${po.createdAt}" pattern="dd/MM/yyyy HH:mm"/></td>
                            <td><fmt:formatDate value="${po.expectedDeliveryDate}" pattern="dd/MM/yyyy"/></td>
                            <td>
                                <c:choose>
                                    <c:when test="${po.status == 'PENDING'}"><span class="badge bg-warning text-dark">Chờ xác nhận</span></c:when>
                                    <c:when test="${po.status == 'CONFIRMED'}"><span class="badge bg-primary">Đã chốt</span></c:when>
                                    <c:when test="${po.status == 'RECEIVED'}"><span class="badge bg-success">Đã nhập kho</span></c:when>
                                    <c:when test="${po.status == 'CANCELLED'}"><span class="badge bg-danger">Đã hủy</span></c:when>
                                    <c:otherwise><span class="badge bg-secondary"><c:out value="${po.status}"/></span></c:otherwise>
                                </c:choose>
                            </td>
                            <td class="text-center">
                                <div class="d-flex gap-1 justify-content-center">
                                    <a href="${pageContext.request.contextPath}/admin/purchase-detail?poId=${po.poId}" class="btn btn-sm btn-outline-secondary" title="Xem chi tiết">
                                        <i class="fas fa-eye"></i>
                                    </a>
                                    <c:if test="${po.status != 'RECEIVED' && po.status != 'CANCELLED'}">
                                        <button type="button" class="btn btn-sm btn-outline-primary btn-edit-po"
                                                data-bs-toggle="modal" data-bs-target="#editStatusModal"
                                                data-id="${po.poId}"
                                                data-code="<c:out value='${po.poCode}'/>"
                                                data-status="${po.status}">
                                            <i class="fas fa-edit"></i> Trạng thái
                                        </button>
                                    </c:if>
                                </div>
                            </td>
                        </tr>
                    </c:forEach>
                    <c:if test="${empty purchases}">
                        <tr>
                            <td colspan="8" class="text-center text-muted py-4">Không có đơn nhập hàng nào phù hợp.</td>
                        </tr>
                    </c:if>
                </tbody>
            </table>
        </div>
        <jsp:include page="/views/components/pagination.jsp"><jsp:param name="url" value="${pageUrl}"/></jsp:include>
    </div>
</div>

<c:if test="${not empty supplierHistory}">
    <div class="card shadow-sm border-0 rounded-4 mt-4">
        <div class="card-body p-4">
            <h5 class="fw-bold mb-3"><i class="fas fa-receipt me-2 text-primary"></i>Lịch sử giao dịch & mốc xử lý đơn nhập (10 đơn gần nhất)</h5>
            <div class="table-responsive">
                <table class="table table-hover align-middle mb-0">
                    <thead class="table-light">
                        <tr>
                            <th>Mã PO</th>
                            <th>Nhà cung cấp</th>
                            <th>Trạng thái</th>
                            <th>Dự kiến giao</th>
                            <th>Chốt đơn</th>
                            <th>Nhận hàng</th>
                            <th class="text-end">SL đã trả</th>
                            <th class="text-end">Giá trị PO</th>
                        </tr>
                    </thead>
                    <tbody>
                        <c:forEach var="h" items="${supplierHistory}">
                            <tr>
                                <td>
                                    <a href="${pageContext.request.contextPath}/admin/purchase-detail?poId=${h['poId']}" class="text-decoration-none fw-semibold">
                                        <code><c:out value="${h['poCode']}"/></code>
                                    </a>
                                </td>
                                <td class="fw-semibold"><c:out value="${h['supplierName']}"/></td>
                                <td><span class="badge bg-secondary"><c:out value="${h['status']}"/></span></td>
                                <td><fmt:formatDate value="${h['expectedDeliveryDate']}" pattern="dd/MM/yyyy"/></td>
                                <td><small><fmt:formatDate value="${h['confirmedAt']}" pattern="dd/MM/yyyy HH:mm"/></small></td>
                                <td><small><fmt:formatDate value="${h['receivedAt']}" pattern="dd/MM/yyyy HH:mm"/></small></td>
                                <td class="text-end text-danger fw-semibold"><c:out value="${h['returnedQty']}"/></td>
                                <td class="text-end fw-bold"><fmt:formatNumber value="${h['totalCost']}" type="currency" currencySymbol="₫" maxFractionDigits="0"/></td>
                            </tr>
                        </c:forEach>
                    </tbody>
                </table>
            </div>
        </div>
    </div>
</c:if>

<!-- Danh sách gợi ý linh kiện (gõ để tìm theo SKU / tên) -->
<datalist id="partsDatalist">
    <c:forEach var="p" items="${partsList}">
        <option value="<c:out value='${p.productCode} - ${p.partName}'/>" data-id="${p.partId}"></option>
    </c:forEach>
</datalist>

<!-- Modal Tạo đơn nhập (kèm chi tiết) -->
<div class="modal fade" id="addPoModal" tabindex="-1">
    <div class="modal-dialog modal-xl modal-dialog-centered modal-dialog-scrollable">
        <div class="modal-content border-0 shadow-lg rounded-4">
            <form action="${pageContext.request.contextPath}/admin/purchases" method="POST" id="addPoForm" novalidate>
                <input type="hidden" name="action" value="save">
                <div class="modal-header bg-white border-bottom border-primary border-3 py-3">
                    <h5 class="modal-title fw-bold text-primary"><i class="fas fa-plus-circle me-2"></i>Tạo Đơn Nhập Hàng</h5>
                    <button type="button" class="btn-close" data-bs-dismiss="modal"></button>
                </div>
                <div class="modal-body p-4">
                    <div id="poFormError" class="alert alert-danger py-2 d-none"></div>
                    <div class="row g-3 mb-3">
                        <div class="col-md-4">
                            <label class="form-label fw-semibold">Mã đơn (PO)</label>
                            <input type="text" name="poCode" class="form-control" maxlength="50"
                                   value="<c:out value='${suggestedPoCode}'/>" placeholder="Để trống = tự sinh mã">
                            <div class="form-text">Hệ thống gợi ý sẵn mã theo ngày, có thể sửa.</div>
                        </div>
                        <div class="col-md-5">
                            <label class="form-label fw-semibold">Nhà cung cấp *</label>
                            <select name="supplierId" id="poSupplier" class="form-select" required>
                                <option value="">-- Chọn Nhà Cung Cấp --</option>
                                <c:forEach var="sup" items="${suppliers}">
                                    <c:if test="${sup.status == 'ACTIVE'}">
                                        <option value="${sup.supplierId}"><c:out value="${sup.supplierName}"/></option>
                                    </c:if>
                                </c:forEach>
                            </select>
                            <div class="form-text">
                                Chưa có nhà cung cấp? <a href="${pageContext.request.contextPath}/admin/suppliers" target="_blank"><i class="fas fa-plus-circle"></i> Thêm nhanh nhà cung cấp</a>
                            </div>
                        </div>
                        <div class="col-md-3">
                            <label class="form-label fw-semibold">Dự kiến giao (ETA)</label>
                            <input type="date" name="expectedDeliveryDate" class="form-control">
                        </div>
                    </div>

                    <div class="d-flex justify-content-between align-items-center mb-2">
                        <h6 class="fw-bold mb-0"><i class="fas fa-boxes me-1 text-primary"></i>Linh kiện cần nhập *</h6>
                        <button type="button" class="btn btn-sm btn-outline-primary" id="btnAddLine"><i class="fas fa-plus me-1"></i>Thêm dòng</button>
                    </div>
                    <div class="table-responsive">
                        <table class="table table-bordered align-middle mb-2">
                            <thead class="table-light">
                                <tr>
                                    <th style="width:42%">Linh kiện (gõ SKU hoặc tên để tìm)</th>
                                    <th style="width:14%">Số lượng</th>
                                    <th style="width:20%">Đơn giá nhập (₫)</th>
                                    <th style="width:18%" class="text-end">Thành tiền</th>
                                    <th style="width:6%"></th>
                                </tr>
                            </thead>
                            <tbody id="poLines"></tbody>
                            <tfoot>
                                <tr>
                                    <td colspan="3" class="text-end fw-bold">Tổng cộng</td>
                                    <td class="text-end fw-bold text-danger" id="poTotal">0 ₫</td>
                                    <td></td>
                                </tr>
                            </tfoot>
                        </table>
                    </div>
                    <div class="form-text">Mỗi linh kiện chỉ chọn 1 dòng. Có thể thêm / sửa dòng sau ở trang chi tiết đơn.</div>
                </div>
                <div class="modal-footer border-0 bg-light py-3">
                    <button type="button" class="btn btn-outline-secondary" data-bs-dismiss="modal">Hủy</button>
                    <button type="submit" class="btn btn-primary"><i class="fas fa-save me-1"></i>Lưu Đơn</button>
                </div>
            </form>
        </div>
    </div>
</div>

<template id="lineTpl">
    <tr>
        <td>
            <input type="text" class="form-control line-part" list="partsDatalist" autocomplete="off" placeholder="VD: CPU-001 - Intel Core i5...">
            <input type="hidden" name="partId" class="line-part-id">
        </td>
        <td><input type="number" name="importQuantity" class="form-control line-qty" min="1" max="1000000" value="1"></td>
        <td><input type="text" name="importUnitPrice" class="form-control line-price" data-money placeholder="VD: 2.500.000"></td>
        <td class="text-end fw-semibold line-sub">—</td>
        <td class="text-center"><button type="button" class="btn btn-sm btn-outline-danger line-del" title="Xóa dòng"><i class="fas fa-trash"></i></button></td>
    </tr>
</template>

<!-- Modal Cập nhật trạng thái -->
<div class="modal fade" id="editStatusModal" tabindex="-1">
    <div class="modal-dialog modal-dialog-centered">
        <div class="modal-content border-0 shadow-lg rounded-4">
            <form action="${pageContext.request.contextPath}/admin/purchases" method="POST">
                <input type="hidden" name="action" value="updateStatus">
                <input type="hidden" name="poId" id="editPoId">
                <div class="modal-header bg-white border-bottom border-primary border-3 py-3">
                    <h5 class="modal-title fw-bold text-primary"><i class="fas fa-edit me-2"></i>Cập nhật Trạng Thái Đơn</h5>
                    <button type="button" class="btn-close" data-bs-dismiss="modal"></button>
                </div>
                <div class="modal-body p-4">
                    <p class="mb-3">Mã đơn: <strong id="displayPoCode" class="text-danger"></strong></p>
                    <div class="mb-3">
                        <label class="form-label fw-semibold">Trạng thái mới</label>
                        <select name="status" id="editPoStatus" class="form-select">
                            <option value="CONFIRMED">Đã chốt (CONFIRMED)</option>
                            <option value="RECEIVED">Đã nhập kho (RECEIVED)</option>
                            <option value="CANCELLED">Đã hủy (CANCELLED)</option>
                        </select>
                        <div class="form-text" id="statusHint"></div>
                    </div>
                </div>
                <div class="modal-footer border-0 bg-light py-3">
                    <button type="button" class="btn btn-outline-secondary" data-bs-dismiss="modal">Hủy</button>
                    <button type="submit" class="btn btn-primary">Cập nhật</button>
                </div>
            </form>
        </div>
    </div>
</div>

<script>
    document.addEventListener('DOMContentLoaded', function () {
        /* ---------- Cập nhật trạng thái: chỉ cho chọn bước kế tiếp hợp lệ ---------- */
        var NEXT = {PENDING: ['CONFIRMED', 'CANCELLED'], CONFIRMED: ['RECEIVED', 'CANCELLED']};
        var HINT = {
            CONFIRMED: 'Chốt đơn sau khi đã xác nhận với nhà cung cấp. Sau bước này mới nhận hàng / nhập Serial được.',
            RECEIVED: 'Hàng đạt chuẩn (đặt nhập − thiếu − giao sai − hỏng) sẽ được CỘNG VÀO TỒN KHO. Không đổi lại được.',
            CANCELLED: 'Chỉ hủy được khi chưa có Serial đã nhận (chưa nhập hàng). Không cộng kho và không đổi lại được.'
        };
        var sel = document.getElementById('editPoStatus');
        var hint = document.getElementById('statusHint');
        function showHint() { hint.textContent = HINT[sel.value] || ''; }
        sel.addEventListener('change', showHint);
        document.querySelectorAll('.btn-edit-po').forEach(function (btn) {
            btn.addEventListener('click', function () {
                var d = btn.dataset;
                document.getElementById('editPoId').value = d.id;
                document.getElementById('displayPoCode').innerText = d.code;
                var allowed = NEXT[d.status] || [];
                var first = null;
                Array.prototype.forEach.call(sel.options, function (o) {
                    var ok = allowed.indexOf(o.value) >= 0;
                    o.hidden = !ok;
                    o.disabled = !ok;
                    if (ok && first === null) first = o.value;
                });
                if (first !== null) sel.value = first;
                showHint();
            });
        });

        /* ---------- Tạo đơn nhập kèm dòng linh kiện ---------- */
        var dl = document.getElementById('partsDatalist');
        var map = {};
        Array.prototype.forEach.call(dl.options, function (o) { map[o.value] = o.getAttribute('data-id'); });
        var body = document.getElementById('poLines');
        var errBox = document.getElementById('poFormError');

        function fmt(n) { return String(n).replace(/\B(?=(\d{3})+(?!\d))/g, '.'); }
        function recalc() {
            var total = 0;
            body.querySelectorAll('tr').forEach(function (tr) {
                var q = parseInt(tr.querySelector('.line-qty').value, 10) || 0;
                var p = parseInt((tr.querySelector('.line-price').value || '').replace(/\D/g, ''), 10) || 0;
                var sub = q * p;
                tr.querySelector('.line-sub').textContent = sub ? fmt(sub) + ' ₫' : '—';
                total += sub;
            });
            document.getElementById('poTotal').textContent = fmt(total) + ' ₫';
        }
        function addRow() {
            var tr = document.getElementById('lineTpl').content.firstElementChild.cloneNode(true);
            body.appendChild(tr);
            var inp = tr.querySelector('.line-part'), hid = tr.querySelector('.line-part-id');
            if (window.gzAttachMoney) window.gzAttachMoney(tr.querySelector('.line-price'));
            inp.addEventListener('input', function () {
                var id = map[inp.value];
                hid.value = id || '';
                inp.classList.toggle('is-invalid', inp.value !== '' && !id);
            });
            tr.querySelector('.line-qty').addEventListener('input', recalc);
            tr.querySelector('.line-price').addEventListener('input', recalc);
            tr.querySelector('.line-del').addEventListener('click', function () {
                tr.remove();
                if (!body.children.length) addRow();
                recalc();
            });
            recalc();
        }
        function showErr(msg) { errBox.textContent = msg; errBox.classList.remove('d-none'); errBox.scrollIntoView({block: 'nearest'}); }

        document.getElementById('btnAddLine').addEventListener('click', function () {
            addRow();
            var last = body.lastElementChild.querySelector('.line-part');
            if (last) last.focus();
        });
        addRow();

        document.getElementById('addPoForm').addEventListener('submit', function (e) {
            errBox.classList.add('d-none');
            if (!document.getElementById('poSupplier').value) { e.preventDefault(); showErr('Vui lòng chọn nhà cung cấp.'); return; }
            var rows = body.querySelectorAll('tr'), used = {}, valid = 0;
            for (var i = 0; i < rows.length; i++) {
                var tr = rows[i], txt = tr.querySelector('.line-part').value.trim(), id = tr.querySelector('.line-part-id').value;
                var q = parseInt(tr.querySelector('.line-qty').value, 10);
                var p = parseInt((tr.querySelector('.line-price').value || '').replace(/\D/g, ''), 10);
                var blank = txt === '' && !p;
                if (blank) continue;
                if (!id) { e.preventDefault(); showErr('Dòng ' + (i + 1) + ': hãy chọn linh kiện từ danh sách gợi ý (gõ SKU hoặc tên rồi chọn).'); return; }
                if (used[id]) { e.preventDefault(); showErr('Dòng ' + (i + 1) + ': linh kiện này đã chọn ở dòng khác, hãy gộp lại và tăng số lượng.'); return; }
                if (!q || q < 1) { e.preventDefault(); showErr('Dòng ' + (i + 1) + ': số lượng phải từ 1 trở lên.'); return; }
                if (!p || p < 1) { e.preventDefault(); showErr('Dòng ' + (i + 1) + ': vui lòng nhập đơn giá nhập (lớn hơn 0).'); return; }
                used[id] = true; valid++;
            }
            if (valid === 0) { e.preventDefault(); showErr('Vui lòng thêm ít nhất 1 linh kiện vào đơn nhập.'); }
        });

        <c:if test="${sessionScope.reopenAddPo}">
        new bootstrap.Modal(document.getElementById('addPoModal')).show();
        </c:if>
    });
</script>
<c:remove var="reopenAddPo" scope="session"/>

<jsp:include page="/views/components/footer.jsp" />
