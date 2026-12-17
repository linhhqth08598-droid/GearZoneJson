
<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@ taglib uri="jakarta.tags.core" prefix="c" %>
<%@ taglib uri="jakarta.tags.fmt" prefix="fmt" %>

<jsp:include page="/views/components/admin_header.jsp" />
<jsp:include page="/views/components/admin_sidebar.jsp" />

<div class="gz-admin-head d-flex justify-content-between flex-wrap flex-md-nowrap align-items-center pt-3 pb-2 mb-3 border-bottom">
    <h1 class="gz-admin-title h2"><i class="fas fa-dolly me-2"></i>Quản lý Đơn Nhập Hàng (PO)</h1>
    <div>
        <a href="${pageContext.request.contextPath}/admin/supplier-returns" class="btn btn-outline-danger me-2">
            <i class="fas fa-undo me-1"></i> Quản lý Trả Hàng
        </a>
        <c:if test="${canManageInventory}"><button class="btn btn-primary" data-bs-toggle="modal" data-bs-target="#addPoModal">
            <i class="fas fa-plus me-1"></i> Tạo Đơn Nhập
        </button></c:if>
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

<div id="quickSupplierPageFeedback" class="alert alert-success alert-dismissible fade show d-none" role="status" aria-live="polite"><i class="fas fa-check-circle me-1"></i><span id="quickSupplierPageFeedbackText"></span><button type="button" class="btn-close" data-bs-dismiss="alert" aria-label="Close"></button></div>

<!-- Quy trình nhập hàng -->
<div class="alert alert-info py-2 small">
    <i class="fas fa-info-circle me-1"></i>
    <b>Quy trình:</b> Chờ xác nhận → Đã chốt (nhận hàng, nhập Serial) → Đã nhập kho.
    <b>Tồn kho chỉ được cộng khi đơn chuyển sang "Đã nhập kho".</b>
</div>

<!-- Tìm kiếm & lọc -->
<form action="${pageContext.request.contextPath}/admin/purchases" method="GET" class="gz-flatsearch gz-filterbar gz-admin-filterbar mb-3">
    <div class="gz-filter-field gz-filter-search">
        <label class="form-label small text-muted mb-1">Tìm kiếm</label>
        <input type="text" name="q" value="<c:out value='${q}'/>" class="form-control" placeholder="Mã PO, tên nhà cung cấp...">
    </div>
    <div class="gz-filter-field">
        <label class="form-label small text-muted mb-1">Nhà cung cấp</label>
        <select name="supplierId" class="form-select">
            <option value="">Tất cả nhà cung cấp</option>
            <c:forEach var="sup" items="${suppliers}">
                <option value="${sup.supplierId}" ${selectedSupplierId == sup.supplierId ? 'selected' : ''}><c:out value="${sup.supplierName}"/></option>
            </c:forEach>
        </select>
    </div>
    <div class="gz-filter-field">
        <label class="form-label small text-muted mb-1">Trạng thái</label>
        <select name="status" class="form-select">
            <option value="">Tất cả trạng thái</option>
            <option value="PENDING" ${statusFilter == 'PENDING' ? 'selected' : ''}>Chờ xác nhận</option>
            <option value="CONFIRMED" ${statusFilter == 'CONFIRMED' ? 'selected' : ''}>Đã chốt</option>
            <option value="RECEIVED" ${statusFilter == 'RECEIVED' ? 'selected' : ''}>Đã nhập kho</option>
            <option value="CANCELLED" ${statusFilter == 'CANCELLED' ? 'selected' : ''}>Đã hủy</option>
        </select>
    </div>
    <div class="gz-filter-actions">
        <button type="submit" class="btn btn-primary px-4"><i class="fas fa-filter me-1"></i>Lọc</button>
        <a href="${pageContext.request.contextPath}/admin/purchases" class="btn btn-outline-secondary" title="Làm mới bộ lọc" aria-label="Làm mới bộ lọc"><i class="fas fa-sync-alt"></i></a>
    </div>
</form>

<div class="card shadow-sm border-0 rounded-4">
    <div class="card-body p-4">
        <div class="table-responsive">
            <table class="table table-hover align-middle gz-purchase-list-table">
                <thead class="table-light">
                    <tr>
                        <th>ID</th>
                        <th>Mã Đơn (PO)</th>
                        <th>Nhà Cung Cấp</th>
                        <th>Tổng tiền</th>
                        <th>Ngày tạo</th>
                        <th>Dự kiến giao</th>
                        <th>Trạng thái</th>
                        <th class="text-center gz-action-column">Thao tác</th>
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
                            <td class="text-end text-nowrap">
                                <c:choose>
                                    <c:when test="${poDetailCounts[po.poId] > 0}">
                                        <span class="text-danger fw-semibold"><fmt:formatNumber value="${poDetailTotals[po.poId]}" maxFractionDigits="0" type="number"/> ₫</span>
                                    </c:when>
                                    <c:otherwise><span class="text-muted small">Chưa có</span></c:otherwise>
                                </c:choose>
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
                            <td class="text-center gz-po-action-cell"><div class="d-flex gap-1 justify-content-center align-items-center flex-nowrap">
                                    <a href="${pageContext.request.contextPath}/admin/purchase-detail?poId=${po.poId}" class="btn btn-sm btn-outline-secondary" title="Xem chi tiết">
                                        <i class="fas fa-eye"></i>
                                    </a>
                                    <c:if test="${po.status != 'RECEIVED' && po.status != 'CANCELLED'}">
                                        <c:if test="${canManageInventory}"><button type="button" class="btn btn-sm btn-outline-primary btn-edit-po"
                                                data-bs-toggle="modal" data-bs-target="#editStatusModal"
                                                data-id="${po.poId}"
                                                data-code="<c:out value='${po.poCode}'/>"
                                                data-status="${po.status}">
                                            <i class="fas fa-edit"></i> Trạng thái
                                        </button></c:if>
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
                                <td><c:choose><c:when test="${h['expectedEstimated']}"><span class="text-muted small">Ước tính · </span><fmt:formatDate value="${h['expectedDeliveryDate']}" pattern="dd/MM/yyyy"/></c:when><c:when test="${not empty h['expectedDeliveryDate']}"><fmt:formatDate value="${h['expectedDeliveryDate']}" pattern="dd/MM/yyyy"/></c:when><c:otherwise><span class="text-muted">Chưa có dữ liệu</span></c:otherwise></c:choose></td>
                                <td><small><c:choose><c:when test="${h['confirmedEstimated']}"><span class="text-muted">Ước tính · </span><fmt:formatDate value="${h['confirmedAt']}" pattern="dd/MM/yyyy HH:mm"/></c:when><c:when test="${not empty h['confirmedAt']}"><fmt:formatDate value="${h['confirmedAt']}" pattern="dd/MM/yyyy HH:mm"/></c:when><c:otherwise><span class="text-muted">Chưa có</span></c:otherwise></c:choose></small></td>
                                <td><small><c:choose><c:when test="${h['receivedEstimated']}"><span class="text-muted">Ước tính · </span><fmt:formatDate value="${h['receivedAt']}" pattern="dd/MM/yyyy HH:mm"/></c:when><c:when test="${not empty h['receivedAt']}"><fmt:formatDate value="${h['receivedAt']}" pattern="dd/MM/yyyy HH:mm"/></c:when><c:otherwise><span class="text-muted">Chưa có</span></c:otherwise></c:choose></small></td>
                                <td class="text-end text-danger fw-semibold"><c:out value="${h['returnedQty']}"/></td>
                                <td class="text-end fw-bold"><c:choose><c:when test="${not empty h['totalCost']}"><fmt:formatNumber value="${h['totalCost']}" maxFractionDigits="0" type="number"/> ₫</c:when><c:otherwise><span class="text-muted">Chưa có chi tiết</span></c:otherwise></c:choose></td>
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

<!-- Template dòng linh kiện; các modal được render ở cuối body qua footer.jsp. -->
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

<script>
    document.addEventListener('DOMContentLoaded', function () {
        /* ---------- Cập nhật trạng thái: chỉ cho chọn bước kế tiếp hợp lệ ---------- */
        var NEXT = {PENDING: ['CONFIRMED', 'CANCELLED'], CONFIRMED: ['RECEIVED', 'CANCELLED']};
        var STATUS_LABEL = {PENDING: 'Chờ xác nhận', CONFIRMED: 'Đã chốt', RECEIVED: 'Đã nhập kho', CANCELLED: 'Đã hủy'};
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
                document.getElementById('displayPoCurrentStatus').textContent = STATUS_LABEL[d.status] || d.status || 'Không xác định';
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
        var etaInput = document.getElementById('poExpectedDeliveryDate');
        if (etaInput) { var now = new Date(); var localToday = new Date(now.getTime() - now.getTimezoneOffset() * 60000).toISOString().slice(0, 10); etaInput.min = localToday; }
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
            if (!etaInput || !etaInput.value || etaInput.value < etaInput.min) { e.preventDefault(); showErr('Vui lòng chọn ETA từ hôm nay trở đi.'); if (etaInput) etaInput.focus(); return; }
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
<script>
document.addEventListener('DOMContentLoaded', function () {
(function () {
    var q = document.getElementById('quickSupplierModal'), p = document.getElementById('addPoModal');
    if (!q || !p) return;
    var quickForm = document.getElementById('quickSupplierForm');
    var supplierSelect = document.getElementById('poSupplier');
    var pageFeedback = document.getElementById('quickSupplierPageFeedback');
    var pageFeedbackText = document.getElementById('quickSupplierPageFeedbackText');
    var quickFeedback = document.getElementById('quickSupplierFeedback');
    if (quickForm && supplierSelect) {
        quickForm.addEventListener('submit', async function (event) {
            event.preventDefault();
            if (!quickForm.reportValidity()) return;
            var submitButton = quickForm.querySelector('button[type="submit"]');
            var originalButtonHtml = submitButton ? submitButton.innerHTML : '';
            if (submitButton) { submitButton.disabled = true; submitButton.innerHTML = '<i class="fas fa-spinner fa-spin me-1"></i>\u0110ang l\u01B0u...'; }
            if (quickFeedback) { quickFeedback.className = 'alert alert-danger py-2 d-none'; quickFeedback.textContent = ''; }
            try {
                var response = await fetch(quickForm.getAttribute('action'), {method:'POST', body:new URLSearchParams(new FormData(quickForm)), headers:{'Accept':'application/json','X-Requested-With':'XMLHttpRequest'}, credentials:'same-origin'});
                var result = await response.json();
                if (!response.ok || !result.success || !result.supplier) throw new Error(result.message || 'Kh\u00F4ng th\u1EC3 l\u01B0u nh\u00E0 cung c\u1EA5p.');
                var supplierId = String(result.supplier.id), supplierName = String(result.supplier.name);
                var option = Array.prototype.find.call(supplierSelect.options, function (item) { return item.value === supplierId; });
                if (!option) { option = new Option(supplierName, supplierId, true, true); supplierSelect.add(option); } else { option.text = supplierName; option.selected = true; }
                supplierSelect.value = supplierId;
                supplierSelect.dispatchEvent(new Event('change', {bubbles:true}));
                quickForm.reset();
                if (window.bootstrap && bootstrap.Modal) bootstrap.Modal.getOrCreateInstance(q).hide();
                if (pageFeedback && pageFeedbackText) { pageFeedbackText.textContent = result.message || ('\u0110\u00E3 th\u00EAm nh\u00E0 cung c\u1EA5p ' + supplierName + ' th\u00E0nh c\u00F4ng.'); pageFeedback.classList.remove('d-none'); pageFeedback.scrollIntoView({behavior:'smooth',block:'nearest'}); }
            } catch (error) {
                if (quickFeedback) { quickFeedback.textContent = error.message || 'C\u00F3 l\u1ED7i x\u1EA3y ra khi l\u01B0u nh\u00E0 cung c\u1EA5p.'; quickFeedback.classList.remove('d-none'); }
                else window.alert(error.message || 'C\u00F3 l\u1ED7i x\u1EA3y ra khi l\u01B0u nh\u00E0 cung c\u1EA5p.');
            } finally { if (submitButton) { submitButton.disabled = false; submitButton.innerHTML = originalButtonHtml; } }
        });
    }
    q.addEventListener('show.bs.modal', function () { q.style.zIndex = 1075; });
    q.addEventListener('shown.bs.modal', function () {
        var b = document.querySelectorAll('.modal-backdrop');
        if (b.length > 1) b[b.length - 1].style.zIndex = 1070;
    });
    q.addEventListener('hidden.bs.modal', function () {
        if (p.classList.contains('show')) {
            document.body.classList.add('modal-open');
            document.body.style.overflow = 'hidden';
            document.body.style.paddingRight = '0';
        }
    });
})();
});
</script>
<c:remove var="reopenAddPo" scope="session"/>


<style>
.gz-purchase-list-table{table-layout:fixed;width:100%;min-width:980px}.gz-purchase-list-table th,.gz-purchase-list-table td{padding:10px 9px;vertical-align:middle}.gz-purchase-list-table th:nth-child(1),.gz-purchase-list-table td:nth-child(1){width:6%;min-width:58px;padding-left:14px;white-space:nowrap;font-variant-numeric:tabular-nums}.gz-purchase-list-table th:nth-child(2),.gz-purchase-list-table td:nth-child(2){width:19%}.gz-purchase-list-table th:nth-child(3),.gz-purchase-list-table td:nth-child(3){width:17%}.gz-purchase-list-table th:nth-child(4),.gz-purchase-list-table td:nth-child(4){width:14%}.gz-purchase-list-table th:nth-child(5),.gz-purchase-list-table td:nth-child(5){width:13%}.gz-purchase-list-table th:nth-child(6),.gz-purchase-list-table td:nth-child(6){width:12%}.gz-purchase-list-table th:nth-child(7),.gz-purchase-list-table td:nth-child(7){width:11%}.gz-purchase-list-table th:nth-child(8),.gz-purchase-list-table td:nth-child(8){width:8%;text-align:center}.gz-purchase-list-table .gz-po-action-cell{white-space:nowrap}.gz-purchase-list-table .gz-po-action-cell .btn{min-width:34px;height:34px;display:inline-flex;align-items:center;justify-content:center;margin:0}.gz-purchase-list-table td:nth-child(2) code{font-size:.78rem;white-space:nowrap}.gz-purchase-list-table td:nth-child(4){font-variant-numeric:tabular-nums}
</style>
<c:set var="renderPurchaseModals" value="true" scope="request"/>
<jsp:include page="/views/components/footer.jsp" />
