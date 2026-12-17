<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@ taglib uri="jakarta.tags.core" prefix="c" %>
<%@ taglib uri="jakarta.tags.fmt" prefix="fmt" %>
<jsp:include page="/views/components/header.jsp" />
<jsp:include page="/views/components/sidebar.jsp" />
<div class="gz-page-frame gz-page-auto">

<div class="container py-4">
    <div class="d-flex justify-content-between align-items-center flex-wrap gap-2 mb-3 gz-page-header">
        <div>
            <h3 class="gz-page-title fw-bold mb-1"><i class="fas fa-tags text-danger me-2"></i>Khuyến mãi & mã giảm giá</h3>
            <div class="text-muted small">Tìm chương trình phù hợp, sao chép mã và dán vào ô mã giảm giá khi thanh toán.</div>
        </div>
        <a href="${pageContext.request.contextPath}/product" class="btn btn-outline-danger btn-sm"><i class="fas fa-store me-1"></i>Tiếp tục mua sắm</a>
    </div>

    <c:if test="${not empty myClaimedVouchers}">
    <section class="mb-4" id="myClaimedVouchers">
      <div class="d-flex justify-content-between align-items-center mb-2"><h5 class="fw-bold mb-0"><i class="fas fa-ticket-alt text-danger me-2"></i>Voucher &#273;&#227; nh&#7853;n c&#7911;a b&#7841;n</h5><a class="small text-danger text-decoration-none" href="${pageContext.request.contextPath}/vouchers">Xem Kho Voucher <i class="fas fa-angle-right"></i></a></div>
      <div class="row g-3"><c:forEach var="v" items="${myClaimedVouchers}">
        <div class="col-md-6 col-xl-4"><div class="card h-100 border-0 shadow-sm rounded-3"><div class="card-body d-flex flex-column">
         <div class="d-flex justify-content-between gap-2"><strong><c:out value="${v.name}"/></strong><span class="badge bg-success">Ch&#432;a s&#7917; d&#7909;ng</span></div>
         <div class="small text-muted mt-2">M&#227; c&#225; nh&#226;n: <code><c:out value="${v.code}"/></code></div>
         <div class="small text-muted">M&#227; g&#7889;c: <code><c:out value="${v.campaignCode}"/></code></div>
         <div class="small text-muted mt-1">Nh&#7853;n l&#250;c: <c:out value="${v.issuedAt}"/></div>
         <a class="btn btn-danger btn-sm mt-auto mt-3" href="${pageContext.request.contextPath}/checkout?coupon=${v.code}"><i class="fas fa-shopping-cart me-1"></i>D&#249;ng m&#227;</a>
        </div></div></div>
      </c:forEach></div>
    </section>
    </c:if>
    <div class="nav nav-pills gz-promo-tabs mb-3" role="tablist"><button type="button" class="nav-link active" data-promo-tab="coupon">Mã giảm giá</button><button type="button" class="nav-link" data-promo-tab="promotion">Khuyến mãi</button><button type="button" class="nav-link" data-promo-tab="combo">Combo</button></div>
    <style>.gz-promo-tabs{gap:.45rem}.gz-promo-tabs .nav-link{border:1px solid #dee2e6;color:#495057;padding:.45rem .9rem}.gz-promo-tabs .nav-link.active{background:#dc3545;border-color:#dc3545}.gz-promo-grid{display:grid;grid-template-columns:repeat(4,minmax(0,1fr));gap:12px}.gz-promo-grid>[data-promo-item]{min-width:0}.gz-promo-grid .card-body{padding:12px!important}.gz-promo-grid .fs-4{font-size:1.25rem!important}@media(max-width:1100px){.gz-promo-grid{grid-template-columns:repeat(3,minmax(0,1fr))}}@media(max-width:760px){.gz-promo-grid{grid-template-columns:repeat(2,minmax(0,1fr))}}@media(max-width:480px){.gz-promo-grid{grid-template-columns:1fr}}</style>
    <div class="card border-0 shadow-sm rounded-4 mb-4">
        <div class="card-body">
            <div class="row g-2">
                <div class="col-md-8">
                    <label for="promoSearch" class="form-label small fw-semibold">Tìm kiếm khuyến mãi</label>
                    <input id="promoSearch" type="search" class="form-control" placeholder="Nhập tên chương trình, mã voucher, linh kiện hoặc thương hiệu...">
                </div>
                <div class="col-md-4">
                    <label for="promoKind" class="form-label small fw-semibold">Lọc theo loại</label>
                    <select id="promoKind" class="form-select">
                        <option value="">Tất cả</option>
                        <option value="coupon">Mã giảm giá có thể sao chép</option>
                        <option value="promotion">Khuyến mãi tự động</option>
                        <option value="part">Linh kiện đang giảm giá</option><option value="combo">Combo</option>
                    </select>
                </div>
            </div>
            <div id="promoResultCount" class="small text-muted mt-2" aria-live="polite"></div>
        </div>
    </div>

    <section id="couponSection" class="mb-4 gz-promo-panel">
        <h5 class="fw-bold mb-3"><i class="fas fa-ticket-alt text-primary me-2"></i>Mã giảm giá</h5>
        <c:choose>
            <c:when test="${empty coupons}">
                <div class="text-muted small border rounded-3 p-3">Hiện chưa có mã giảm giá nào còn hiệu lực.</div>
            </c:when>
            <c:otherwise>
                <div class="gz-promo-grid">
                    <c:forEach var="c" items="${coupons}">
                        <div data-promo-item data-promo-kind="coupon"
                             data-search="<c:out value='${c.code}'/> <c:out value='${c.name}'/> <c:out value='${c.categoryName}'/> <c:out value='${c.brandName}'/>">
                            <div class="card h-100 border-0 shadow-sm rounded-4">
                                <div class="card-body d-flex flex-column">
                                    <div class="d-flex justify-content-between align-items-start gap-2">
                                        <div class="fw-bold text-primary fs-5"><c:out value="${c.code}"/></div>
                                        <span class="badge bg-success">Đang hoạt động</span>
                                    </div>
                                    <div class="fw-semibold mt-1"><c:out value="${c.name}"/></div>
                                    <div class="fs-4 fw-bold text-danger my-2">
                                        <c:choose>
                                            <c:when test="${c.type == 'PERCENT'}">Giảm ${c.value}%</c:when>
                                            <c:when test="${c.type == 'FREE_SHIP'}">Miễn phí vận chuyển</c:when>
                                            <c:otherwise>Giảm <fmt:formatNumber value="${c.value}" maxFractionDigits="0"/> ₫</c:otherwise>
                                        </c:choose>
                                    </div>
                                    <div class="small text-muted">
                                        <c:if test="${c.minOrder > 0}">Đơn từ <fmt:formatNumber value="${c.minOrder}" maxFractionDigits="0"/> ₫</c:if>
                                        <c:if test="${c.maxDiscount > 0}"> · Giảm tối đa <fmt:formatNumber value="${c.maxDiscount}" maxFractionDigits="0"/> ₫</c:if>
                                    </div>
                                    <c:if test="${not empty c.categoryName or not empty c.brandName}">
                                        <div class="small text-muted mt-1">Áp dụng:
                                            <c:if test="${not empty c.categoryName}"><c:out value="${c.categoryName}"/></c:if>
                                            <c:if test="${not empty c.brandName}"> · <c:out value="${c.brandName}"/></c:if>
                                        </div>
                                    </c:if>
                                    <div class="small text-muted mt-1 mb-3">
                                        <c:if test="${not empty c.endDate}">Hạn dùng đến <fmt:formatDate value="${c.endDate}" pattern="dd/MM/yyyy"/></c:if>
                                        <c:if test="${c.usageLimit > 0}"> · Còn ${c.usageLimit - c.usedCount} lượt</c:if>
                                    </div>
                                    <div class="mt-auto d-flex gap-2">
                                        <button type="button" class="btn btn-outline-primary flex-grow-1 copy-promo-code" data-copy-code="<c:out value='${c.code}'/>">
                                            <i class="fas fa-copy me-1"></i>Sao chép mã
                                        </button>
                                        <a class="btn btn-danger" href="${pageContext.request.contextPath}/cart" title="Vào giỏ hàng, nhập mã ở bước thanh toán">Dùng mã</a>
                                    </div>
                                </div>
                            </div>
                        </div>
                    </c:forEach>
                </div>
            </c:otherwise>
        </c:choose>
    </section>

    <section id="automaticPromoSection" class="mb-4 gz-promo-panel">
        <h5 class="fw-bold mb-3"><i class="fas fa-bolt text-warning me-2"></i>Khuyến mãi tự động đang diễn ra</h5>
        <c:choose>
            <c:when test="${empty promotions}">
                <div class="text-muted small border rounded-3 p-3">Hiện chưa có chương trình khuyến mãi tự động nào.</div>
            </c:when>
            <c:otherwise>
                <div class="gz-promo-grid">
                    <c:forEach var="p" items="${promotions}">
                        <div data-promo-item data-promo-kind="promotion"
                             data-search="<c:out value='${p.name}'/> <c:out value='${p.targetName}'/>">
                            <div class="card border-0 shadow-sm rounded-4 h-100"><div class="card-body p-3">
                                <div class="fw-bold mb-1"><c:out value="${p.name}"/></div>
                                <div class="text-muted small mb-2">Áp dụng: <c:out value="${p.targetName}"/></div>
                                <div class="fs-4 fw-bold text-danger">
                                    <c:choose><c:when test="${p.discountType == 'PERCENT'}">-${p.value}%</c:when>
                                        <c:otherwise>-<fmt:formatNumber value="${p.value}" maxFractionDigits="0"/> ₫</c:otherwise></c:choose>
                                </div>
                                <c:if test="${p.minOrder > 0}"><div class="small text-muted">Đơn từ <fmt:formatNumber value="${p.minOrder}" maxFractionDigits="0"/> ₫</div></c:if>
                                <c:if test="${not empty p.endDate}"><div class="small text-muted">Đến hết <fmt:formatDate value="${p.endDate}" pattern="dd/MM/yyyy"/></div></c:if>
                                <div class="small text-success mt-2">Tự động áp dụng nếu đơn hàng đủ điều kiện.</div>
                            </div></div>
                        </div>
                    </c:forEach>
                </div>
            </c:otherwise>
        </c:choose>
    </section>

    <section id="comboSection" class="mb-4 gz-promo-panel d-none"><h5 class="fw-bold mb-3">Combo linh kiện</h5><c:choose><c:when test="${empty combos}"><div class="text-muted small border rounded-3 p-3">Hiện chưa có combo đang hoạt động.</div></c:when><c:otherwise><div class="gz-promo-grid"><c:forEach var="combo" items="${combos}"><div data-promo-item data-promo-kind="combo" data-search="<c:out value='${combo.name}'/>"><div class="card h-100 border-0 shadow-sm rounded-4"><div class="card-body d-flex flex-column"><div class="fw-bold"><c:out value="${combo.name}"/></div><div class="text-danger fw-bold fs-4 my-2">Giảm <fmt:formatNumber value="${combo.percent}" maxFractionDigits="0"/>%</div><div class="small text-muted">Tối thiểu ${combo.minParts} linh kiện</div><div class="small text-muted mt-1"><c:if test="${not empty combo.endDate}">Đến hết <fmt:formatDate value="${combo.endDate}" pattern="dd/MM/yyyy"/></c:if></div><c:choose><c:when test="${activeComboIds.contains(combo.id)}"><div class="small text-success mt-auto pt-2">Áp dụng tự động khi cấu hình đủ điều kiện.</div></c:when><c:otherwise><div class="small text-muted mt-auto pt-2">Chương trình hiện không còn hiệu lực.</div></c:otherwise></c:choose></div></div></div></c:forEach></div></c:otherwise></c:choose></section>
    <c:if test="${not empty parts}">
        <section id="discountedPartsSection" class="mb-4 gz-promo-panel">
            <h5 class="fw-bold mb-3">Linh kiện đang được giảm giá</h5>
            <div class="card border-0 shadow-sm rounded-4"><div class="card-body p-3"><div class="table-responsive">
                <table class="table align-middle mb-0">
                    <thead class="table-light"><tr><th>Linh kiện</th><th>Chương trình</th><th class="text-end">Giá gốc</th><th class="text-end">Giá sau giảm</th></tr></thead>
                    <tbody>
                        <c:forEach var="x" items="${parts}">
                            <tr data-promo-item data-promo-kind="part" data-search="<c:out value='${x.partName}'/> <c:out value='${x.promotionName}'/>">
                                <td><c:out value="${x.partName}"/></td><td class="small text-muted"><c:out value="${x.promotionName}"/></td>
                                <td class="text-end text-decoration-line-through text-muted"><fmt:formatNumber value="${x.price}" maxFractionDigits="0"/> ₫</td>
                                <td class="text-end fw-bold text-danger"><fmt:formatNumber value="${x.salePrice}" maxFractionDigits="0"/> ₫</td>
                            </tr>
                        </c:forEach>
                    </tbody>
                </table>
            </div></div></div>
        </section>
    </c:if>
    <div id="promoNoResults" class="alert alert-light border d-none">Không tìm thấy khuyến mãi phù hợp.</div>
</div>

<script>
(function () {
    var search = document.getElementById('promoSearch');
    var kind = document.getElementById('promoKind');
    var items = Array.from(document.querySelectorAll('[data-promo-item]'));
    var activeTab = 'coupon';
    document.querySelectorAll('[data-promo-tab]').forEach(function(tab){tab.addEventListener('click',function(){activeTab=tab.dataset.promoTab;kind.value='';document.querySelectorAll('[data-promo-tab]').forEach(x=>x.classList.toggle('active',x===tab));filterItems();});});
    var count = document.getElementById('promoResultCount');
    var noResults = document.getElementById('promoNoResults');
    function filterItems() {
        var q = (search.value || '').trim().toLocaleLowerCase('vi');
        var k = kind.value;
        var visible = 0;
        items.forEach(function (item) {
            var matches = ((activeTab==='coupon' && item.dataset.promoKind==='coupon') || (activeTab==='promotion' && (item.dataset.promoKind==='promotion'||item.dataset.promoKind==='part')) || (activeTab==='combo' && item.dataset.promoKind==='combo')) && (!k || item.dataset.promoKind === k)
                    && (!q || (item.dataset.search || '').toLocaleLowerCase('vi').includes(q));
            item.classList.toggle('d-none', !matches);
            if (matches) visible++;
        });
        ['couponSection','automaticPromoSection','discountedPartsSection','comboSection'].forEach(function (id) {
            var section = document.getElementById(id);
            if (!section) return;
            var hasVisible = section.querySelector('[data-promo-item]:not(.d-none)');
            section.classList.toggle('d-none', !hasVisible || (activeTab==='coupon' && id!=='couponSection') || (activeTab==='promotion' && id==='couponSection') || (activeTab==='combo' && id!=='comboSection'));
        });
        count.textContent = 'Hiển thị ' + visible + '/' + items.length + ' kết quả';
        noResults.classList.toggle('d-none', visible > 0);
    }
    search.addEventListener('input', filterItems);
    kind.addEventListener('change', filterItems);
    document.querySelectorAll('.copy-promo-code').forEach(function (button) {
        button.addEventListener('click', async function () {
            var code = this.dataset.copyCode || '';
            try {
                if (navigator.clipboard && window.isSecureContext) {
                    await navigator.clipboard.writeText(code);
                } else {
                    var temp = document.createElement('textarea');
                    temp.value = code; temp.style.position = 'fixed'; temp.style.opacity = '0';
                    document.body.appendChild(temp); temp.select();
                    var ok = document.execCommand('copy'); temp.remove();
                    if (!ok) throw new Error('Không thể sao chép');
                }
                var old = this.innerHTML;
                this.innerHTML = '<i class="fas fa-check me-1"></i>Đã sao chép';
                this.classList.remove('btn-outline-primary'); this.classList.add('btn-success');
                var btn = this;
                window.setTimeout(function () { btn.innerHTML = old; btn.classList.add('btn-outline-primary'); btn.classList.remove('btn-success'); }, 1600);
            } catch (e) {
                this.textContent = 'Không sao chép được';
            }
        });
    });
    filterItems();
})();
</script>
</div><%-- /gz-page-frame --%>
<jsp:include page="/views/components/footer.jsp" />
