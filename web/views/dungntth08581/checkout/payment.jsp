<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@ taglib uri="jakarta.tags.core" prefix="c" %>
<%@ taglib uri="jakarta.tags.fmt" prefix="fmt" %>
<%@ taglib uri="jakarta.tags.functions" prefix="fn" %>

<jsp:include page="/views/components/header.jsp" />
<jsp:include page="/views/components/sidebar.jsp" />

<div class="mx-auto" style="max-width: 1140px;">
    <h3 class="fw-bold mb-4"><i class="fas fa-credit-card text-primary me-2"></i>Đặt hàng</h3>

    <c:if test="${not empty sessionScope.error}">
        <div class="alert alert-danger alert-dismissible fade show"><i class="fas fa-exclamation-circle me-1"></i> <c:out value="${sessionScope.error}"/><button type="button" class="btn-close" data-bs-dismiss="alert"></button></div>
            <c:remove var="error" scope="session"/>
        </c:if>

    <form id="checkoutOrderForm" action="${pageContext.request.contextPath}/checkout${buyNowMode ? '?buyNow=1' : (not empty selectedPartIdsParam ? '?selectedPartIds=' += selectedPartIdsParam : '')}" method="POST" onsubmit="return confirmOrderSummary(this);">
        <c:if test="${not buyNowMode and not empty selectedPartIdsParam}">
            <input type="hidden" name="selectedPartIds" value="<c:out value='${selectedPartIdsParam}'/>">
        </c:if>
        <input type="hidden" name="applyPromotions" id="applyPromotionsValue" value="${applyPromotions ? '1' : '0'}">
        <input type="hidden" name="applyCombos" id="applyCombosValue" value="${applyCombos ? '1' : '0'}">
        <div class="row g-3">
            <div class="col-lg-7">
                <div class="card border-0 shadow-sm rounded-4 mb-3"><div class="card-body p-3">
                        <h5 class="fw-bold mb-3">Địa chỉ nhận hàng</h5>
                        <c:choose>
                            <c:when test="${guestCheckout}">
                                <div class="row g-2">
                                    <div class="col-md-6">
                                        <label class="form-label small fw-semibold">Họ tên *</label>
                                        <input type="text" name="guestName" class="form-control" required maxlength="100" placeholder="Nhập họ tên người nhận">
                                    </div>
                                    <div class="col-md-6">
                                        <label class="form-label small fw-semibold">Điện thoại *</label>
                                        <input type="text" name="guestPhone" class="form-control" required maxlength="20" placeholder="Nhập số điện thoại">
                                    </div>
                                    <div class="col-12">
                                        <label class="form-label small fw-semibold">Địa chỉ nhận hàng *</label>
                                        <input type="text" name="guestAddress" class="form-control" required maxlength="255" placeholder="Số nhà, đường, phường/xã, tỉnh/thành phố">
                                    </div>
                                    <div class="col-12">
                                        <label class="form-label small fw-semibold">Email (không bắt buộc)</label>
                                        <input type="email" name="guestEmail" class="form-control" maxlength="255" placeholder="email@example.com">
                                    </div>
                                </div>
                            </c:when>
                            <c:when test="${empty addresses}">
                                <div id="checkoutAddressList">
                                    <p class="text-muted mb-2" id="noCheckoutAddress">Bạn chưa có địa chỉ giao hàng.</p>
                                </div>
                                <button type="button" class="btn btn-outline-primary" data-bs-toggle="modal" data-bs-target="#checkoutAddAddressModal">
                                    <i class="fas fa-plus me-1"></i> Thêm địa chỉ ngay
                                </button>
                            </c:when>
                            <c:otherwise>
                                <div id="checkoutAddressList">
                                    <c:forEach var="a" items="${addresses}">
                                        <label class="d-flex gap-2 border rounded-3 p-3 mb-2" style="cursor:pointer">
                                            <input type="radio" name="addressId" value="${a.addressId}" class="form-check-input mt-1" ${a.isDefault ? 'checked' : ''} required>
                                            <span>
                                                <span class="fw-semibold"><c:out value="${a.recipientName}"/></span> - <c:out value="${a.phone}"/>
                                                <c:if test="${a.isDefault}"><span class="badge bg-success ms-1">Mặc định</span></c:if><br>
                                                <span class="text-muted small"><c:out value="${fn:replace(fn:replace(a.detailedAddress, ',,', ','), ' ,', ',')}"/>, <c:out value="${a.ward}"/>, <c:out value="${a.province}"/></span>
                                            </span>
                                        </label>
                                    </c:forEach>
                                </div>
                                <button type="button" class="btn btn-sm btn-outline-primary mt-1" data-bs-toggle="modal" data-bs-target="#checkoutAddAddressModal">
                                    <i class="fas fa-plus me-1"></i> Thêm địa chỉ mới
                                </button>
                            </c:otherwise>
                        </c:choose>
                    </div></div>

                <div class="card border-0 shadow-sm rounded-4 mb-3"><div class="card-body p-3">
                        <h5 class="fw-bold mb-3">Vận chuyển</h5>
                        <c:forEach var="m" items="${shippingMethods}" varStatus="st">
                            <label class="d-flex gap-2 border rounded-3 p-3 mb-2" style="cursor:pointer">
                                <input type="radio" name="shippingMethodId" value="${m.id}" class="form-check-input mt-1" ${st.first ? 'checked' : ''}>
                                <span><c:out value="${m.name}"/> - <fmt:formatNumber value="${m.fee}" type="number" maxFractionDigits="0"/> ₫
                                    <c:if test="${m.days != null}"><span class="text-muted small">(dự kiến ${m.days} ngày)</span></c:if></span>
                                </label>
                        </c:forEach>
                        <c:if test="${empty shippingMethods}"><p class="text-muted mb-0">Miễn phí vận chuyển.</p></c:if>
                        </div></div>

                    <div class="card border-0 shadow-sm rounded-4"><div class="card-body p-3">
                            <h5 class="fw-bold mb-3">Thanh toán & ghi chú</h5>
                            <div id="codLimitAlert" class="alert alert-warning py-2 small d-none mb-2"></div>
                            <label class="d-flex gap-2 border rounded-3 p-3 mb-2" style="cursor:pointer" id="codOptionLabel">
                                <input type="radio" name="paymentMethod" id="payCodRadio" value="COD" class="form-check-input mt-1" checked>
                                <span><i class="fas fa-money-bill-wave text-success me-2"></i>Thanh toán khi nhận hàng (COD)</span>
                            </label>
                        <c:if test="${payosEnabled}">
                            <label class="d-flex gap-2 border rounded-3 p-3 mb-3" style="cursor:pointer">
                                <input type="radio" name="paymentMethod" value="PAYOS" class="form-check-input mt-1">
                                <span><i class="fas fa-qrcode text-primary me-2"></i>Thanh toán online qua PayOS <span class="text-muted small">(quét mã QR / chuyển khoản, sau khi đặt hàng sẽ chuyển sang trang thanh toán)</span></span>
                            </label>
                        </c:if>
                        <textarea name="note" class="form-control" rows="2" maxlength="500" placeholder="Ghi chú cho đơn hàng (không bắt buộc)"></textarea>
                    </div></div>
            </div>

            <div class="col-lg-5">
                <div class="card border-0 shadow-sm rounded-4"><div class="card-body p-3">
                        <h5 class="fw-bold mb-3">Đơn hàng của bạn</h5>
                        <c:forEach var="l" items="${cartLines}">
                            <div class="d-flex justify-content-between border-bottom py-2 small">
                                <span><c:out value="${l.partName}"/> <span class="text-muted">x${l.quantity}</span></span>
                                <span><fmt:formatNumber value="${l.lineTotal}" type="number" maxFractionDigits="0"/> ₫</span>
                            </div>
                        </c:forEach>
                        <div class="d-flex justify-content-between fs-5 fw-bold mt-3">
                            <span>Tạm tính</span><span class="text-danger"><fmt:formatNumber value="${cartTotal}" type="number" maxFractionDigits="0"/> ₫</span>
                        </div>
                        <div class="input-group mt-3">
                            <input type="text" id="couponCode" name="couponCode" value="<c:out value='${couponCode}'/>" class="form-control text-uppercase" maxlength="30" placeholder="Nhập mã giảm giá (hoặc để trống nếu không dùng)">
                            <button type="button" class="btn btn-outline-primary" id="btnCoupon">Áp dụng</button>
                            <button type="button" class="btn btn-outline-secondary" id="btnNoCoupon">Không dùng mã</button>
                        </div>
                        <div id="couponMsg" class="small mt-1"></div>

                        <div id="recommendedCouponBox" class="alert alert-info py-2 px-3 small mt-2 ${empty recommendedCoupon ? 'd-none' : ''}">
                            <div class="d-flex justify-content-between align-items-center gap-2">
                                <div>
                                    <span class="badge bg-primary me-1"><i class="fas fa-sparkles me-1"></i>Gợi ý tốt nhất</span>
                                    <strong id="recCouponCode"><c:out value="${recommendedCoupon.code}"/></strong>
                                    <span class="text-muted" id="recCouponDesc">
                                        <c:if test="${not empty recommendedCoupon}"> - <c:out value="${recommendedCoupon.reason}"/></c:if>
                                    </span>
                                    <span id="recAutoHint" class="badge bg-light text-primary border ms-1 ${suggestedCouponAuto ? '' : 'd-none'}">Đang gợi ý áp dụng (có thể đổi hoặc bỏ)</span>
                                </div>
                                <button type="button" class="btn btn-sm btn-primary" id="btnApplyRecommended" data-code="<c:out value='${recommendedCoupon.code}'/>">Dùng mã</button>
                            </div>
                        </div>

                            <div class="border rounded-3 p-2 mt-2 bg-light-subtle" id="voucherListSection">
                                <div class="d-flex justify-content-between align-items-center mb-1">
                                    <span class="small fw-semibold"><i class="fas fa-ticket-alt text-primary me-1"></i>Voucher khả dụng</span>
                                    <button type="button" class="btn btn-link btn-sm p-0 text-decoration-none" id="btnClearCoupon">Không dùng mã</button>
                                </div>
                                <div id="voucherListBox" class="d-flex flex-column gap-2" style="max-height: 180px; overflow-y: auto;">
                                    <c:choose>
                                        <c:when test="${empty availableCoupons}">
                                            <div class="small text-muted py-1">Hiện chưa có mã giảm giá nào đang hoạt động.</div>
                                        </c:when>
                                        <c:otherwise>
                                            <c:forEach var="vc" items="${availableCoupons}">
                                                <div class="border rounded-3 p-2 bg-white ${vc.recommended ? 'border-primary' : ''} ${not vc.eligible ? 'opacity-75' : ''}">
                                                    <div class="d-flex justify-content-between align-items-start gap-2">
                                                        <div>
                                                            <span class="fw-bold text-primary"><c:out value="${vc.code}"/></span>
                                                            <c:if test="${vc.recommended}"><span class="badge bg-primary ms-1">Tốt nhất</span></c:if>
                                                            <div class="small fw-semibold"><c:out value="${vc.name}"/></div>
                                                            <div class="small text-muted"><c:out value="${vc.conditionNote}"/></div>
                                                            <div class="small mt-1 ${vc.eligible ? 'text-success fw-semibold' : 'text-danger'}">
                                                                <c:out value="${vc.reason}"/>
                                                            </div>
                                                        </div>
                                                        <button type="button"
                                                                class="btn btn-sm ${vc.eligible ? 'btn-outline-primary' : 'btn-outline-secondary'} apply-voucher-btn flex-shrink-0"
                                                                data-code="<c:out value='${vc.code}'/>"
                                                                ${not vc.eligible ? 'disabled' : ''}>
                                                            Áp dụng
                                                        </button>
                                                    </div>
                                                </div>
                                            </c:forEach>
                                        </c:otherwise>
                                    </c:choose>
                                </div>
                            </div>
                            <c:if test="${not empty runningPromotions or not empty runningCombos}">
                                <div class="border rounded-3 p-2 mt-2">
                                    <div class="fw-semibold small mb-2"><i class="fas fa-tags text-primary me-1"></i>Ưu đãi tự động (có thể bật/tắt)</div>
                                    <div class="form-check">
                                        <input class="form-check-input" type="checkbox" id="applyPromotionsToggle" ${applyPromotions ? 'checked' : ''}>
                                        <label class="form-check-label small" for="applyPromotionsToggle">Áp dụng khuyến mãi tự động cho linh kiện</label>
                                    </div>
                                    <div class="form-check">
                                        <input class="form-check-input" type="checkbox" id="applyCombosToggle" ${applyCombos ? 'checked' : ''}>
                                        <label class="form-check-label small" for="applyCombosToggle">Áp dụng ưu đãi combo</label>
                                    </div>
                                    <div class="small text-muted mt-1">Bạn có thể bỏ chọn từng ưu đãi. Mã giảm giá vẫn được áp dụng riêng nếu bạn nhập mã.</div>
                                    <div class="small mt-1"><a href="${pageContext.request.contextPath}/promotion" target="_blank">Xem chi tiết chương trình khuyến mãi</a></div>
                                </div>
                            </c:if>
                            <div class="border rounded-3 p-3 mt-3 bg-light-subtle">
                                <div class="small">
                                    <div class="d-flex justify-content-between"><span>Phí vận chuyển</span><span id="sumFee">-</span></div>
                                    <div class="d-flex justify-content-between text-success"><span>Ưu đãi tự động (khuyến mãi + combo)</span><span id="sumPromo">0 ₫</span></div>
                                    <div id="discountLines" class="small text-muted ps-3 mb-1"></div>
                                    <div class="d-flex justify-content-between text-success"><span>Mã giảm giá</span><span id="sumCoupon">0 ₫</span></div>
                                    <div class="d-flex justify-content-between fw-bold fs-5 border-top pt-2 mt-2"><span>Tổng thanh toán</span><span class="text-danger" id="sumTotal">-</span></div>
                                </div>
                                <div class="form-text">Số tiền cuối cùng được hệ thống tính lại khi đặt hàng.</div>
                            </div>
                            <button type="submit" id="placeOrderBtn" class="btn btn-success w-100 mt-3" ${empty addresses and not guestCheckout ? 'disabled' : ''}><i class="fas fa-check me-1"></i> Xác nhận đặt hàng</button>
                            <a href="${pageContext.request.contextPath}/cart" class="btn btn-link w-100">Quay lại giỏ hàng</a>
                        </div></div>
            </div>
        </div>
    </form>
</div>

<script>
function confirmOrderSummary(form) {
    var name = '', phone = '', address = '';
    var guestName = form.querySelector('[name="guestName"]');
    var guestPhone = form.querySelector('[name="guestPhone"]');
    var guestAddress = form.querySelector('[name="guestAddress"]');
    if (guestName) {
        name = guestName.value.trim(); phone = guestPhone ? guestPhone.value.trim() : '';
        address = guestAddress ? guestAddress.value.trim() : '';
    } else {
        var selected = form.querySelector('[name="addressId"]:checked');
        if (selected) {
            var label = selected.closest('label');
            var lines = label ? label.innerText.split('\n').map(function(x){return x.trim();}).filter(Boolean) : [];
            name = lines[0] || ''; address = lines.slice(1).join(' ');
            var phoneMatch = name.match(/-\s*([0-9+ ]+)$/);
            if (phoneMatch) { phone = phoneMatch[1].trim(); name = name.replace(phoneMatch[0], '').trim(); }
        }
    }
    var payment = form.querySelector('[name="paymentMethod"]:checked');
    var totalNode = document.getElementById('sumTotal') || document.getElementById('cartTotal');
    var total = totalNode ? totalNode.textContent.trim() : 'Đang tính';
    var method = payment && payment.value === 'PAYOS' ? 'Thanh toán online PayOS' : 'Thanh toán khi nhận hàng (COD)';
    return confirm('Vui lòng xác nhận thông tin đặt hàng:\n\nNgười nhận: ' + name
        + '\nSố điện thoại: ' + phone + '\nĐịa chỉ: ' + address
        + '\nTổng tiền: ' + total + '\nThanh toán: ' + method
        + '\n\nXác nhận đặt hàng?');
}
</script>

<div class="modal fade" id="checkoutAddAddressModal" tabindex="-1" aria-hidden="true">
    <div class="modal-dialog modal-dialog-centered">
        <div class="modal-content border-0 shadow-lg rounded-4">
            <div class="modal-header bg-white border-bottom border-primary border-3 rounded-top-4 py-3">
                <h5 class="modal-title fw-bold text-primary">Thêm địa chỉ giao hàng</h5>
                <button type="button" class="btn-close" data-bs-dismiss="modal" aria-label="Đóng"></button>
            </div>
            <div class="modal-body p-4">
                <div id="checkoutAddressError" class="alert alert-danger d-none" role="alert"></div>
                <form id="checkoutAddAddressForm">
                    <div class="mb-3">
                        <label class="form-label fw-semibold">Tên người nhận *</label>
                        <input type="text" name="recipientName" class="form-control" minlength="2" maxlength="100" required>
                    </div>
                    <div class="mb-3">
                        <label class="form-label fw-semibold">Số điện thoại *</label>
                        <input type="tel" name="phone" class="form-control" maxlength="20" placeholder="0912345678" required>
                    </div>
                    <div class="row mb-3">
                        <div class="col-md-6">
                            <label class="form-label fw-semibold">Tỉnh/Thành *</label>
                            <input type="text" name="province" class="form-control" maxlength="100" placeholder="VD: Hà Nội" required>
                        </div>
                        <div class="col-md-6">
                            <label class="form-label fw-semibold">Phường/Xã *</label>
                            <input type="text" name="ward" class="form-control" maxlength="100" placeholder="VD: Phường Dịch Vọng" required>
                        </div>
                    </div>
                    <div class="mb-3">
                        <label class="form-label fw-semibold">Số nhà / Thôn / Xóm *</label>
                        <input type="text" name="detailedAddress" class="form-control" minlength="3" maxlength="255" placeholder="VD: Số 12, thôn Đông" required>
                    </div>
                    <div class="mb-3">
                        <label class="form-label fw-semibold">Tên đường <span class="text-muted fw-normal">(không bắt buộc)</span></label>
                        <input type="text" name="streetName" class="form-control" maxlength="100" placeholder="VD: Đường Nguyễn Trãi">
                        <div class="form-text">Tên đường sẽ được ghép vào đầu địa chỉ chi tiết, giống trang quản lý địa chỉ.</div>
                    </div>
                    <div class="form-check">
                        <input class="form-check-input" type="checkbox" name="isDefault" id="checkoutAddressDefault">
                        <label class="form-check-label fw-semibold" for="checkoutAddressDefault">Đặt làm địa chỉ mặc định</label>
                    </div>
                </form>
            </div>
            <div class="modal-footer border-0 bg-light rounded-bottom-4 py-3">
                <button type="button" class="btn btn-outline-secondary px-4" data-bs-dismiss="modal">Hủy</button>
                <button type="submit" form="checkoutAddAddressForm" id="checkoutSaveAddressBtn" class="btn btn-primary px-4">Lưu địa chỉ</button>
            </div>
        </div>
    </div>
</div>

<script>
    (function () {
        var addressForm = document.getElementById('checkoutAddAddressForm');
        if (addressForm) {
            addressForm.addEventListener('submit', function (event) {
                event.preventDefault();
                if (!addressForm.reportValidity()) return;
                var saveBtn = document.getElementById('checkoutSaveAddressBtn');
                var errorBox = document.getElementById('checkoutAddressError');
                saveBtn.disabled = true;
                saveBtn.textContent = 'Đang lưu...';
                errorBox.classList.add('d-none');
                var data = new FormData(addressForm);
                data.append('action', 'saveAddress');
                fetch('${pageContext.request.contextPath}/user', {
                    method: 'POST',
                    headers: {'Accept': 'application/json'},
                    body: data,
                    credentials: 'same-origin'
                }).then(function (response) {
                    return response.json().then(function (body) {
                        if (!response.ok || !body.success) throw new Error(body.error || 'Không thể lưu địa chỉ.');
                        return body.address;
                    });
                }).then(function (a) {
                    var list = document.getElementById('checkoutAddressList');
                    var empty = document.getElementById('noCheckoutAddress');
                    if (empty) empty.remove();
                    var label = document.createElement('label');
                    label.className = 'd-flex gap-2 border rounded-3 p-3 mb-2';
                    label.style.cursor = 'pointer';
                    var radio = document.createElement('input');
                    radio.type = 'radio';
                    radio.name = 'addressId';
                    radio.value = a.addressId;
                    radio.required = true;
                    radio.checked = true;
                    radio.className = 'form-check-input mt-1';
                    var content = document.createElement('span');
                    var title = document.createElement('span');
                    title.className = 'fw-semibold';
                    title.textContent = a.recipientName;
                    content.appendChild(title);
                    content.appendChild(document.createTextNode(' - ' + a.phone + ' '));
                    if (a.isDefault) {
                        var badge = document.createElement('span');
                        badge.className = 'badge bg-success ms-1';
                        badge.textContent = 'Mặc định';
                        content.appendChild(badge);
                    }
                    content.appendChild(document.createElement('br'));
                    var detail = document.createElement('span');
                    detail.className = 'text-muted small';
                    detail.textContent = [a.detailedAddress, a.ward, a.province].filter(Boolean).join(', ');
                    content.appendChild(detail);
                    label.appendChild(radio);
                    label.appendChild(content);
                    list.appendChild(label);
                    document.getElementById('placeOrderBtn').disabled = false;
                    addressForm.reset();
                    var modalEl = document.getElementById('checkoutAddAddressModal');
                    bootstrap.Modal.getOrCreateInstance(modalEl).hide();
                }).catch(function (error) {
                    errorBox.textContent = error.message || 'Có lỗi khi lưu địa chỉ.';
                    errorBox.classList.remove('d-none');
                }).finally(function () {
                    saveBtn.disabled = false;
                    saveBtn.textContent = 'Lưu địa chỉ';
                });
            });
        }
    })();
</script>

<script>
    (function () {
        var base = '${pageContext.request.contextPath}/checkout';
        var buyNow = ${buyNowMode ? 'true' : 'false'};
        var selectedPartIds = '${fn:escapeXml(selectedPartIdsParam)}';
        var vnd = function (n) {
            return Math.round(n).toLocaleString('vi-VN') + ' ₫';
        };
        var msg = document.getElementById('couponMsg');
        var userOptedOut = ${explicitClear ? 'true' : 'false'};
        var dError = false;
        function refresh() {
            var m = document.querySelector('input[name=shippingMethodId]:checked');
            var codeInput = document.getElementById('couponCode');
            var code = codeInput.value.trim();
            var url = base + '?action=preview'
                    + (buyNow ? '&buyNow=1' : (selectedPartIds ? '&selectedPartIds=' + encodeURIComponent(selectedPartIds) : ''))
                    + '&code=' + encodeURIComponent(code)
                    + '&shippingMethodId=' + (m ? m.value : 0)
                    + '&applyPromotions=' + (document.getElementById('applyPromotionsValue').value || '0')
                    + '&applyCombos=' + (document.getElementById('applyCombosValue').value || '0');
            fetch(url, {headers: {'Accept': 'application/json'}}).then(function (r) {
                return r.json();
            }).then(function (d) {
                dError = !!d.error;
                var fee = Math.max(d.fee - d.shipDiscount, 0);
                document.getElementById('sumFee').textContent = vnd(fee);
                document.getElementById('sumPromo').textContent = '-' + vnd(d.promo);
                var box = document.getElementById('discountLines');
                box.innerHTML = '';
                (d.lines || []).forEach(function (l) {
                    var row = document.createElement('div');
                    row.className = 'd-flex justify-content-between';
                    var left = document.createElement('span');
                    left.textContent = '• ' + l.k + ': ' + l.n;
                    var right = document.createElement('span');
                    right.textContent = '-' + vnd(l.a);
                    row.appendChild(left);
                    row.appendChild(right);
                    box.appendChild(row);
                });
                document.getElementById('sumCoupon').textContent = '-' + vnd(d.coupon);
                var finalPay = Math.max(0, d.subtotal - d.promo - d.coupon + fee);
                document.getElementById('sumTotal').textContent = vnd(finalPay);
                var maxCod = Number('${empty maxCodAmount ? 5000000 : maxCodAmount}');
                var codRadio = document.getElementById('payCodRadio');
                var payosRadio = document.querySelector('input[name=paymentMethod][value=PAYOS]');
                var codAlert = document.getElementById('codLimitAlert');
                if (codRadio && codAlert) {
                    if (maxCod > 0 && finalPay >= maxCod) {
                        codRadio.disabled = true;
                        if (codRadio.checked && payosRadio) {
                            payosRadio.checked = true;
                        }
                        codAlert.textContent = 'Đơn hàng từ ' + vnd(maxCod) + ' trở lên không hỗ trợ COD, vui lòng chọn thanh toán online.';
                        codAlert.classList.remove('d-none');
                    } else {
                        codRadio.disabled = false;
                        codAlert.classList.add('d-none');
                    }
                }
                if (code === '') {
                    msg.className = 'small mt-1 text-muted';
                    msg.textContent = userOptedOut ? 'Đang không dùng mã giảm giá.' : '';
                } else if (d.error) {
                    msg.className = 'small mt-1 text-danger';
                    msg.textContent = d.error;
                } else {
                    var isAutoSuggested = false;
                    for (var i = 0; i < (d.coupons || []).length; i++) {
                        if (d.coupons[i].recommended && d.coupons[i].code && d.coupons[i].code.toUpperCase() === code.toUpperCase()) {
                            isAutoSuggested = true;
                            break;
                        }
                    }
                    msg.className = 'small mt-1 text-success';
                    msg.textContent = (isAutoSuggested ? 'Đã điền gợi ý tốt nhất: ' : 'Đã áp dụng mã giảm giá: ')
                            + code.toUpperCase()
                            + ' (có thể đổi mã khác hoặc bấm "Không dùng mã").';
                }
                renderCoupons(d.coupons || [], code);
            }).catch(function () {
                msg.className = 'small mt-1 text-danger';
                msg.textContent = 'Không kiểm tra được mã, vui lòng thử lại!';
            });
        }

        function renderCoupons(list, activeCode) {
            var box = document.getElementById('voucherListBox');
            var recBox = document.getElementById('recommendedCouponBox');
            var recCode = document.getElementById('recCouponCode');
            var recDesc = document.getElementById('recCouponDesc');
            var recBtn = document.getElementById('btnApplyRecommended');
            if (!box) return;

            var best = null;
            for (var i = 0; i < list.length; i++) {
                if (list[i].recommended) {
                    best = list[i];
                    break;
                }
            }
            if (recBox && recCode && recDesc && recBtn) {
                if (best) {
                    recCode.textContent = best.code;
                    recDesc.textContent = ' - ' + best.reason;
                    recBtn.setAttribute('data-code', best.code);
                    recBtn.disabled = false;
                    recBox.classList.remove('d-none');
                } else {
                    recBtn.setAttribute('data-code', '');
                    recBtn.disabled = true;
                    recBox.classList.add('d-none');
                }
            }

            box.innerHTML = '';
            if (!list.length) {
                box.innerHTML = '<div class="small text-muted py-1">Hiện chưa có mã giảm giá nào đang hoạt động.</div>';
                return;
            }
            var normActive = (activeCode || '').trim().toUpperCase();
            list.forEach(function (c) {
                var isSelected = normActive && c.code && c.code.toUpperCase() === normActive && !dError;
                var card = document.createElement('div');
                card.className = 'border rounded-3 p-2 bg-white '
                        + (c.recommended ? 'border-primary ' : '')
                        + (!c.eligible ? 'opacity-75 ' : '');

                var topRow = document.createElement('div');
                topRow.className = 'd-flex justify-content-between align-items-start gap-2';

                var info = document.createElement('div');
                var codeEl = document.createElement('span');
                codeEl.className = 'fw-bold text-primary';
                codeEl.textContent = c.code || '';
                info.appendChild(codeEl);

                if (c.recommended) {
                    var badge = document.createElement('span');
                    badge.className = 'badge bg-primary ms-1';
                    badge.textContent = 'Tốt nhất';
                    info.appendChild(badge);
                }

                var nameEl = document.createElement('div');
                nameEl.className = 'small fw-semibold';
                nameEl.textContent = c.name || '';
                info.appendChild(nameEl);

                var condEl = document.createElement('div');
                condEl.className = 'small text-muted';
                condEl.textContent = c.conditionNote || '';
                info.appendChild(condEl);

                var reasonEl = document.createElement('div');
                reasonEl.className = 'small mt-1 ' + (c.eligible ? 'text-success fw-semibold' : 'text-danger');
                reasonEl.textContent = c.reason || '';
                info.appendChild(reasonEl);

                var btn = document.createElement('button');
                btn.type = 'button';
                btn.className = 'btn btn-sm flex-shrink-0 '
                        + (isSelected ? 'btn-success' : (c.eligible ? 'btn-outline-primary' : 'btn-outline-secondary'));
                btn.disabled = !c.eligible;
                btn.textContent = isSelected ? 'Đang dùng' : 'Áp dụng';
                btn.addEventListener('click', function () {
                    document.getElementById('couponCode').value = c.code;
                    refresh();
                });

                topRow.appendChild(info);
                topRow.appendChild(btn);
                card.appendChild(topRow);
                box.appendChild(card);
            });
        }

        var dError = false;
        document.getElementById('btnCoupon').addEventListener('click', refresh);
        document.getElementById('voucherListBox').addEventListener('click', function (ev) {
            var target = ev.target.closest('.apply-voucher-btn');
            if (target && !target.disabled) {
                var codeVal = target.getAttribute('data-code') || '';
                if (codeVal) {
                    document.getElementById('couponCode').value = codeVal;
                    refresh();
                }
            }
        });
        var recBtnEl = document.getElementById('btnApplyRecommended');
        if (recBtnEl) {
            recBtnEl.addEventListener('click', function () {
                var codeVal = recBtnEl.getAttribute('data-code') || '';
                if (codeVal) {
                    document.getElementById('couponCode').value = codeVal;
                    refresh();
                }
            });
        }
        var clearBtnEl = document.getElementById('btnClearCoupon');
        if (clearBtnEl) {
            clearBtnEl.addEventListener('click', function () {
                document.getElementById('couponCode').value = '';
                refresh();
            });
        }
        document.querySelectorAll('input[name=shippingMethodId]').forEach(function (e) {
            e.addEventListener('change', refresh);
        });
        [['applyPromotionsToggle', 'applyPromotionsValue'], ['applyCombosToggle', 'applyCombosValue']].forEach(function (pair) {
            var toggle = document.getElementById(pair[0]);
            var hidden = document.getElementById(pair[1]);
            if (!toggle || !hidden) return;
            toggle.addEventListener('change', function () {
                hidden.value = toggle.checked ? '1' : '0';
                refresh();
            });
        });
        refresh();
    })();
</script>

<jsp:include page="/views/components/footer.jsp" />
