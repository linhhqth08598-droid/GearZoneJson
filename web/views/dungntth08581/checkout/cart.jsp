<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@ taglib uri="jakarta.tags.core" prefix="c" %>
<%@ taglib uri="jakarta.tags.fmt" prefix="fmt" %>
<%@ taglib uri="jakarta.tags.functions" prefix="fn" %>

<jsp:include page="/views/components/header.jsp" />
<jsp:include page="/views/components/sidebar.jsp" />

<div class="mx-auto gz-cart-page gz-checkout-shell gz-page-frame">
    <div class="gz-checkout-page-header gz-page-header">
        <h3 class="gz-checkout-heading gz-page-title fw-bold mb-0"><i class="fas fa-shopping-cart gz-cart-title-icon me-2" aria-hidden="true"></i>Gi&#7887; h&#224;ng</h3>
        <nav class="gz-checkout-progress" aria-label="Ti&#7871;n tr&#236;nh &#273;&#7863;t h&#224;ng">
        <ol class="gz-checkout-steps">
            <li class="is-current" aria-current="step"><span class="gz-step-number">1</span><span>Gi&#7887; h&#224;ng</span></li><li class="gz-step-separator" aria-hidden="true">&gt;</li>
            <li><span class="gz-step-number">2</span><span>&#272;&#7863;t h&#224;ng</span></li><li class="gz-step-separator" aria-hidden="true">&gt;</li>
            <li><span class="gz-step-number">3</span><span>Ho&#224;n t&#7845;t</span></li>
        </ol>
    </nav>
    </div>
<c:if test="${not empty sessionScope.message}">
        <div class="alert alert-success alert-dismissible fade show"><i class="fas fa-check-circle me-1"></i> <c:out value="${sessionScope.message}"/><button type="button" class="btn-close" data-bs-dismiss="alert"></button></div>
        <c:remove var="message" scope="session"/>
    </c:if>
    <c:if test="${not empty sessionScope.error}">
        <div class="alert alert-danger alert-dismissible fade show"><i class="fas fa-exclamation-circle me-1"></i> <c:out value="${sessionScope.error}"/><button type="button" class="btn-close" data-bs-dismiss="alert"></button></div>
        <c:remove var="error" scope="session"/>
    </c:if>

    <c:choose>
        <c:when test="${empty cartLines}">
            <div class="text-center py-5 bg-white rounded-4 shadow-sm">
                <p class="text-muted mb-3">Giỏ hàng đang trống.</p>
                <div class="d-flex justify-content-center flex-wrap gap-2"><a href="${pageContext.request.contextPath}/product" class="btn btn-danger"><i class="fas fa-microchip me-1"></i>Linh kiện PC</a><a href="${pageContext.request.contextPath}/build-pc" class="btn btn-primary">Xây dựng cấu hình PC</a></div>
            </div>
        </c:when>
        <c:otherwise>
            <div id="compatAlerts">
                <c:if test="${not empty compat.errors}">
                    <div class="alert alert-danger"><strong><i class="fas fa-times-circle me-1"></i>Linh kiện đang chọn không tương thích:</strong>
                        <ul class="mb-0"><c:forEach var="e" items="${compat.errors}"><li><c:out value="${e}"/></li></c:forEach></ul></div>
                </c:if>
                <c:if test="${not empty compat.warnings}">
                    <div class="alert alert-warning"><strong><i class="fas fa-exclamation-triangle me-1"></i>Lưu ý cho linh kiện đang chọn:</strong>
                        <ul class="mb-0"><c:forEach var="w" items="${compat.warnings}"><li><c:out value="${w}"/></li></c:forEach></ul></div>
                </c:if>
            </div>
            <div class="card gz-cart-table-card border-0 shadow-sm rounded-4"><div class="card-body p-3">
                <div class="table-responsive">
                    <table class="table align-middle mb-0 gz-cart-table">
                        <colgroup>
                            <col style="width:42px;">
                            <col>
                            <col style="width:140px;">
                            <col style="width:155px;">
                            <col style="width:150px;">
                            <col style="width:56px;">
                        </colgroup>
                        <thead class="table-light">
                            <tr>
                                <th class="text-center">
                                    <input type="checkbox" class="form-check-input" id="selectAllCart" title="Chọn tất cả"
                                           <c:if test="${selectedCount == cartLines.size() and not empty cartLines}">checked</c:if>>
                                </th>
                                <th>Linh kiện</th>
                                <th class="text-end">Đơn giá</th>
                                <th class="text-center">Số lượng</th>
                                <th class="text-end">Thành tiền</th>
                                <th></th>
                            </tr>
                        </thead>
                        <tbody>
                            <c:forEach var="l" items="${cartLines}">
                                <c:set var="partNameLower" value="${fn:toLowerCase(l.partName)}"/><c:set var="partCategoryLower" value="${fn:toLowerCase(l.categoryCode)}"/>
                                <c:set var="isChecked" value="false"/>
                                <c:forEach var="sid" items="${selectedPartIds}">
                                    <c:if test="${sid == l.partId}"><c:set var="isChecked" value="true"/></c:if>
                                </c:forEach>
                                <tr class="${isChecked ? '' : 'table-light text-muted'}">
                                    <td class="text-center">
                                        <input type="checkbox" class="form-check-input cart-item-check"
                                               value="${l.partId}" data-part-id="${l.partId}"
                                               aria-label="Chọn ${l.partName}"
                                               <c:if test="${isChecked}">checked</c:if>>
                                    </td>
                                    <td>
                                        <div class="gz-cart-product">
                                            <span class="gz-product-thumb" aria-hidden="true"><c:choose><c:when test="${fn:contains(partNameLower, 'ram') or fn:contains(partNameLower, 'ddr') or fn:contains(partCategoryLower, 'ram')}"><i class="fas fa-memory"></i></c:when><c:when test="${fn:contains(partNameLower, 'ssd') or fn:contains(partNameLower, 'nvme') or fn:contains(partNameLower, 'hdd') or fn:contains(partNameLower, 'wd blue') or fn:contains(partNameLower, 'samsung 980') or fn:contains(partCategoryLower, 'storage') or fn:contains(partCategoryLower, 'ssd') or fn:contains(partCategoryLower, 'hdd')}"><i class="fas fa-hdd"></i></c:when><c:when test="${fn:contains(partNameLower, 'b760') or fn:contains(partNameLower, 'z790') or fn:contains(partNameLower, 'h610') or fn:contains(partNameLower, 'main') or fn:contains(partNameLower, 'board') or fn:contains(partCategoryLower, 'mainboard')}"><i class="fas fa-server"></i></c:when><c:when test="${fn:contains(partNameLower, 'rm750') or fn:contains(partNameLower, 'psu') or fn:contains(partNameLower, 'nguồn') or fn:contains(partNameLower, 'watt') or fn:contains(partNameLower, 'gold') or fn:contains(partCategoryLower, 'power') or fn:contains(partCategoryLower, 'psu')}"><i class="fas fa-bolt"></i></c:when><c:when test="${fn:contains(partNameLower, 'cooler') or fn:contains(partNameLower, 'tản') or fn:contains(partNameLower, 'fan') or fn:contains(partNameLower, 'case') or fn:contains(partCategoryLower, 'cooling') or fn:contains(partCategoryLower, 'cooler') or fn:contains(partCategoryLower, 'case')}"><i class="fas fa-fan"></i></c:when><c:when test="${fn:contains(partNameLower, 'rtx') or fn:contains(partNameLower, 'gtx') or fn:contains(partNameLower, 'geforce') or fn:contains(partNameLower, 'radeon') or fn:contains(partNameLower, 'vga') or fn:contains(partNameLower, 'gpu') or fn:contains(partNameLower, 'graphics') or fn:contains(partCategoryLower, 'vga') or fn:contains(partCategoryLower, 'gpu') or fn:contains(partCategoryLower, 'graphics') or fn:contains(partCategoryLower, 'video')}"><i class="fas fa-microchip"></i></c:when><c:when test="${fn:contains(partNameLower, 'monitor') or fn:contains(partCategoryLower, 'monitor')}"><i class="fas fa-desktop"></i></c:when><c:otherwise><i class="fas fa-microchip"></i></c:otherwise></c:choose></span>
                                            <div class="gz-cart-product-info">
                                                <div class="fw-medium text-break"><c:out value="${l.partName}"/></div><div class="small text-muted mt-1 text-nowrap"><c:if test="${l.warrantyMonths gt 0}">B&#7843;o h&#224;nh ${l.warrantyMonths}T</c:if><c:if test="${l.warrantyMonths gt 0}"> &#8226; </c:if>T&#7891;n kho: <strong><c:out value="${l.available}"/></strong></div>
                                        <c:if test="${l.shortage}">
                                            <div class="small text-danger stock-warn mt-1">
                                                <i class="fas fa-exclamation-triangle me-1"></i>Chỉ còn ${l.available} trong kho
                                            </div>
                                        </c:if>
                                            </div>
                                        </div>
                                    </td>
                                    <td class="text-end text-nowrap"><fmt:formatNumber value="${l.unitPrice}" type="number" maxFractionDigits="0"/> ₫</td>
                                    <td class="text-center text-nowrap">
                                        <div class="d-inline-flex align-items-center justify-content-center cart-qty gz-qty-control" data-cart-id="${l.cartId}" data-part-id="${l.partId}" data-price="${l.unitPrice}" data-available="${l.available}">
                                            <button type="button" class="btn btn-sm btn-outline-secondary qty-minus gz-qty-button" tabindex="-1">−</button>
                                            <input type="number" value="${l.quantity}" min="0" max="99" class="form-control form-control-sm text-center qty-input" style="width:68px">
                                            <button type="button" class="btn btn-sm btn-outline-secondary qty-plus gz-qty-button" tabindex="-1">+</button>
                                        </div>
                                    </td>
                                    <td class="text-end text-nowrap fw-semibold line-total"><fmt:formatNumber value="${l.lineTotal}" type="number" maxFractionDigits="0"/> ₫</td>
                                    <td class="text-end text-nowrap">
                                        <form action="${pageContext.request.contextPath}/cart" method="POST" class="m-0" data-gz-confirm="Bạn có chắc chắn muốn bỏ sản phẩm này khỏi giỏ hàng?">
                                            <input type="hidden" name="action" value="remove">
                                            <c:choose>
                                                <c:when test="${empty sessionScope.loggedUser}"><input type="hidden" name="partId" value="${l.partId}"></c:when>
                                                <c:otherwise><input type="hidden" name="cartId" value="${l.cartId}"></c:otherwise>
                                            </c:choose>
                                            <button type="submit" class="btn btn-sm btn-outline-danger" title="Xóa"><i class="fas fa-trash"></i></button>
                                        </form>
                                    </td>
                                </tr>
                            </c:forEach>
                        </tbody>
                    </table>
                </div>
                <div class="gz-cart-summary d-flex flex-wrap justify-content-between align-items-center gap-2 mt-3">
                    <div class="d-flex align-items-center gap-3">
                        <label class="form-check-label d-inline-flex align-items-center gap-2 mb-0" style="cursor:pointer;">
                            <input type="checkbox" class="form-check-input mt-0" id="selectAllCartBottom"
                                   <c:if test="${selectedCount == cartLines.size() and not empty cartLines}">checked</c:if>>
                            <span>Chọn tất cả (<span id="selectedCountLabel">${selectedCount}</span>/${cartLines.size()})</span>
                        </label>
                        <span class="fs-5 fw-bold">Tổng thanh toán: <span class="text-danger" id="cartTotal"><fmt:formatNumber value="${cartTotal}" type="number" maxFractionDigits="0"/> ₫</span></span>
                    </div>
                    <form action="${pageContext.request.contextPath}/cart" method="POST" id="checkoutSelectedForm" class="m-0">
                        <input type="hidden" name="action" value="checkoutSelected">
                        <input type="hidden" name="selectedPartIds" id="selectedPartIdsInput" value="">
                        <button type="submit" class="btn btn-success" id="btnCheckoutSelected" <c:if test="${selectedCount == 0}">disabled</c:if>>
                            Tiến hành đặt hàng (<span id="btnSelectedCount">${selectedCount}</span>)
                        </button>
                    </form>
                </div>
            </div></div>
        </c:otherwise>
    </c:choose>
</div>


<script>
(function () {
    const url = '${pageContext.request.contextPath}/cart';
    const fmt = n => new Intl.NumberFormat('vi-VN').format(n) + ' ₫';
    // Khách chưa đăng nhập: servlet nhận partId; đã đăng nhập: nhận cartId
    const idParam = '${empty sessionScope.loggedUser ? "partId" : "cartId"}';
    const selectAllTop = document.getElementById('selectAllCart');
    const selectAllBottom = document.getElementById('selectAllCartBottom');
    const selectedInput = document.getElementById('selectedPartIdsInput');
    const btnCheckout = document.getElementById('btnCheckoutSelected');
    const lblSelectedCount = document.getElementById('selectedCountLabel');
    const btnSelectedCount = document.getElementById('btnSelectedCount');
    let selectTimer = null;

    function getCheckedPartIds() {
        const ids = [];
        document.querySelectorAll('.cart-item-check').forEach(cb => {
            if (cb.checked) ids.push(cb.value);
        });
        return ids;
    }

    function escapeHtml(s) {
        return String(s).replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;').replace(/"/g, '&quot;');
    }

    function renderCompatAlerts(errors, warnings) {
        const wrap = document.getElementById('compatAlerts');
        if (!wrap) return;
        let html = '';
        if (errors && errors.length) {
            html += '<div class="alert alert-danger"><strong><i class="fas fa-times-circle me-1"></i>Linh kiện đang chọn không tương thích:</strong><ul class="mb-0">';
            errors.forEach(e => { html += '<li>' + escapeHtml(e) + '</li>'; });
            html += '</ul></div>';
        }
        if (warnings && warnings.length) {
            html += '<div class="alert alert-warning"><strong><i class="fas fa-exclamation-triangle me-1"></i>Lưu ý cho linh kiện đang chọn:</strong><ul class="mb-0">';
            warnings.forEach(w => { html += '<li>' + escapeHtml(w) + '</li>'; });
            html += '</ul></div>';
        }
        wrap.innerHTML = html;
    }

    function recalcTotal() {
        let t = 0;
        let checkedCount = 0;
        const allChecks = document.querySelectorAll('.cart-item-check');
        allChecks.forEach(cb => {
            const row = cb.closest('tr');
            const b = row.querySelector('.cart-qty');
            if (cb.checked) {
                checkedCount++;
                row.classList.remove('table-light', 'text-muted');
                const inp = b.querySelector('.qty-input');
                const raw = parseInt(inp.value, 10);
                const q = isNaN(raw) ? 0 : Math.min(99, Math.max(0, raw));
                t += parseFloat(b.dataset.price) * q;
            } else {
                row.classList.add('table-light', 'text-muted');
            }
        });
        const totalNode = document.getElementById('cartTotal');
        if (totalNode) totalNode.textContent = fmt(t);
        if (lblSelectedCount) lblSelectedCount.textContent = checkedCount;
        if (btnSelectedCount) btnSelectedCount.textContent = checkedCount;
        if (btnCheckout) btnCheckout.disabled = checkedCount === 0;
        if (selectedInput) selectedInput.value = getCheckedPartIds().join(',');
        const allChecked = allChecks.length > 0 && checkedCount === allChecks.length;
        const indeterminate = checkedCount > 0 && checkedCount < allChecks.length;
        [selectAllTop, selectAllBottom].forEach(master => {
            if (!master) return;
            master.checked = allChecked;
            master.indeterminate = indeterminate;
        });
    }

    function syncSelectionToServer() {
        clearTimeout(selectTimer);
        const joined = getCheckedPartIds().join(',');
        if (selectedInput) selectedInput.value = joined;
        selectTimer = setTimeout(() => {
            const body = new URLSearchParams({action: 'select', ajax: '1', selectedPartIds: joined});
            fetch(url, {method: 'POST', body})
                .then(r => r.json())
                .then(d => {
                    if (d && d.success) {
                        const totalNode = document.getElementById('cartTotal');
                        if (totalNode) totalNode.textContent = fmt(d.total);
                        renderCompatAlerts(d.errors, d.warnings);
                    }
                })
                .catch(() => {});
        }, 120);
    }

    document.querySelectorAll('.cart-item-check').forEach(cb => {
        cb.addEventListener('change', () => {
            recalcTotal();
            syncSelectionToServer();
        });
    });

    [selectAllTop, selectAllBottom].forEach(master => {
        if (!master) return;
        master.addEventListener('change', () => {
            const targetState = master.checked;
            document.querySelectorAll('.cart-item-check').forEach(cb => {
                cb.checked = targetState;
            });
            recalcTotal();
            syncSelectionToServer();
        });
    });

    const checkoutForm = document.getElementById('checkoutSelectedForm');
    if (checkoutForm) {
        checkoutForm.addEventListener('submit', e => {
            const ids = getCheckedPartIds();
            if (ids.length === 0) {
                e.preventDefault();
                alert('Vui lòng chọn ít nhất một sản phẩm trong giỏ hàng để đặt hàng!');
                return;
            }
            if (selectedInput) selectedInput.value = ids.join(',');
        });
    }

    recalcTotal();

    document.querySelectorAll('.cart-qty').forEach(box => {
        const itemId = idParam === 'partId' ? box.dataset.partId : box.dataset.cartId;
        const input = box.querySelector('.qty-input'), row = box.closest('tr');
        const price = parseFloat(box.dataset.price);
        let timer = null, last = parseInt(input.value, 10);
        if (isNaN(last) || last < 1) last = 1;
        const clamp = v => {
            const n = parseInt(v, 10);
            if (isNaN(n)) return 0;
            return Math.min(99, Math.max(0, n));
        };
        function renderStockWarn(avail, qty) {
            const limit = typeof avail === 'number' ? avail : (parseInt(box.dataset.available, 10) || 0);
            if (typeof avail === 'number') {
                box.dataset.available = String(avail);
            }
            let warn = row.querySelector('.stock-warn');
            if (qty > limit) {
                if (!warn) {
                    warn = document.createElement('div');
                    warn.className = 'small text-danger stock-warn mt-1';
                    row.children[1].appendChild(warn);
                }
                warn.innerHTML = '<i class="fas fa-exclamation-triangle me-1"></i>Chỉ còn ' + limit + ' trong kho';
            } else if (warn) {
                warn.remove();
            }
        }
        function removeRowNow() {
            input.value = last;
            row.querySelector('.line-total').textContent = fmt(price * last);
            renderStockWarn(null, last);
            recalcTotal();
            clearTimeout(timer);
            const removeForm = row.querySelector('form[data-gz-confirm]');
            if (removeForm) removeForm.requestSubmit();
        }
        function commitTypedValue() {
            const rawStr = input.value.trim();
            if (rawStr === '') {
                input.value = last;
                row.querySelector('.line-total').textContent = fmt(price * last);
                renderStockWarn(null, last);
                recalcTotal();
                return;
            }
            const q = clamp(rawStr);
            input.value = q;
            if (q === 0) {
                removeRowNow();
                return;
            }
            row.querySelector('.line-total').textContent = fmt(price * q);
            renderStockWarn(null, q);
            recalcTotal();
            clearTimeout(timer);
            if (q === last) return;
            const body = new URLSearchParams({action: 'update', ajax: '1', [idParam]: itemId, quantity: q});
            fetch(url, {method: 'POST', body})
                .then(r => r.json())
                .then(d => {
                    if (d.removed) {
                        row.remove();
                        recalcTotal();
                        syncSelectionToServer();
                        if (document.querySelectorAll('.cart-qty').length === 0) location.reload();
                        return;
                    }
                    if (!d.success) { input.value = last; commitTypedValue(); return; }
                    last = q;
                    row.querySelector('.line-total').textContent = fmt(d.lineTotal);
                    const totalNode = document.getElementById('cartTotal');
                        if (totalNode) totalNode.textContent = fmt(d.total);
                    renderStockWarn(d.available, q);
                })
                .catch(() => { input.value = last; commitTypedValue(); });
        }
        function apply() {
            const rawStr = input.value.trim();
            if (rawStr === '') {
                clearTimeout(timer);
                return;
            }
            const q = clamp(rawStr);
            input.value = q;
            if (q === 0) {
                removeRowNow();
                return;
            }
            row.querySelector('.line-total').textContent = fmt(price * q);
            renderStockWarn(null, q);
            recalcTotal();
            clearTimeout(timer);
            timer = setTimeout(() => {
                if (q === last) return;
                const body = new URLSearchParams({action: 'update', ajax: '1', [idParam]: itemId, quantity: q});
                fetch(url, {method: 'POST', body})
                    .then(r => r.json())
                    .then(d => {
                        if (d.removed) {
                            row.remove();
                            recalcTotal();
                            if (document.querySelectorAll('.cart-qty').length === 0) location.reload();
                            return;
                        }
                        if (!d.success) { input.value = last; apply(); return; }
                        last = q;
                        row.querySelector('.line-total').textContent = fmt(d.lineTotal);
                        const totalNode = document.getElementById('cartTotal');
                        if (totalNode) totalNode.textContent = fmt(d.total);
                        renderStockWarn(d.available, q);
                    })
                    .catch(() => { input.value = last; apply(); });
            }, 450);
        }
        input.addEventListener('input', apply);
        input.addEventListener('change', commitTypedValue);
        input.addEventListener('blur', commitTypedValue);
        box.querySelector('.qty-minus').addEventListener('click', () => {
            const cur = parseInt(input.value, 10);
            const next = (isNaN(cur) ? last : cur) - 1;
            if (next <= 0) {
                input.value = 0;
                removeRowNow();
                return;
            }
            input.value = clamp(next);
            commitTypedValue();
        });
        box.querySelector('.qty-plus').addEventListener('click', () => {
            const cur = parseInt(input.value, 10);
            input.value = clamp((isNaN(cur) ? last : cur) + 1);
            commitTypedValue();
        });
    });
})();
</script>

<jsp:include page="/views/components/footer.jsp" />

[executed on device: DESKTOP-7LH9N19 (e50ea4e4-5834-4cd9-b126-4c4e4e486592)]