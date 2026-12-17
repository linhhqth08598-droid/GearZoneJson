<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@ taglib uri="jakarta.tags.core" prefix="c" %>
<%@ taglib uri="jakarta.tags.fmt" prefix="fmt" %>
<%@ taglib uri="jakarta.tags.functions" prefix="fn" %>

<jsp:include page="/views/components/header.jsp" />
<jsp:include page="/views/components/sidebar.jsp" />

<div class="mx-auto gz-checkout-page gz-checkout-shell gz-page-frame">
    <div class="gz-checkout-page-header gz-page-header">
        <h3 class="gz-checkout-heading fw-bold mb-0 gz-page-title"><i class="fas fa-credit-card gz-cart-title-icon me-2" aria-hidden="true"></i>Đặt hàng</h3>
        <nav class="gz-checkout-progress" aria-label="Ti&#7871;n tr&#236;nh &#273;&#7863;t h&#224;ng">
        <ol class="gz-checkout-steps">
            <li class="is-complete"><span class="gz-step-number"><i class="fas fa-check" aria-hidden="true"></i></span><span>Gi&#7887; h&#224;ng</span></li><li class="gz-step-separator" aria-hidden="true">&gt;</li>
            <li class="is-current" aria-current="step"><span class="gz-step-number">2</span><span>&#272;&#7863;t h&#224;ng</span></li><li class="gz-step-separator" aria-hidden="true">&gt;</li>
            <li><span class="gz-step-number">3</span><span>Ho&#224;n t&#7845;t</span></li>
        </ol>
        </nav>
    </div>

    <c:if test="${not empty sessionScope.error}">
        <div class="gz-checkout-server-error alert alert-danger alert-dismissible fade show" role="alert" tabindex="-1"><i class="fas fa-exclamation-circle me-1"></i> <c:out value="${sessionScope.error}"/><button type="button" class="btn-close" data-bs-dismiss="alert"></button></div>
            <c:remove var="error" scope="session"/>
        </c:if>

    <form id="checkoutOrderForm" class="gz-checkout-form" action="${pageContext.request.contextPath}/checkout${buyNowMode ? '?buyNow=1' : (not empty selectedPartIdsParam ? '?selectedPartIds=' += selectedPartIdsParam : '')}" method="POST" data-gz-checkout-confirm="true">
        <section id="checkoutErrorSummary" class="gz-checkout-error-summary alert alert-danger d-none" role="alert" aria-labelledby="checkoutErrorHeading" tabindex="-1">
            <h5 id="checkoutErrorHeading" class="gz-error-summary-title"><i class="fas fa-exclamation-circle me-2" aria-hidden="true"></i>Vui l&#242;ng ki&#7875;m tra th&#244;ng tin &#273;&#7863;t h&#224;ng</h5>
            <p class="mb-1 small">C&#243; tr&#432;&#7901;ng th&#244;ng tin c&#7847;n &#273;&#432;&#7907;c b&#7893; sung ho&#7863;c &#273;i&#7873;u ch&#7881;nh:</p>
            <ul class="mb-0"></ul>
        </section>
        <c:if test="${not buyNowMode and not empty selectedPartIdsParam}">
            <input type="hidden" name="selectedPartIds" value="<c:out value='${selectedPartIdsParam}'/>">
        </c:if>
        <input type="hidden" name="applyPromotions" id="applyPromotionsValue" value="${applyPromotions ? '1' : '0'}">
        <input type="hidden" name="applyCombos" id="applyCombosValue" value="${applyCombos ? '1' : '0'}">
        <div class="row g-3 gz-checkout-columns">
            <div class="col-lg-7">
                <div class="card border-0 shadow-sm rounded-4 mb-3"><div class="card-body p-3">
                        <c:choose>
                            <c:when test="${guestCheckout}">
                                <div class="gz-checkout-card-heading"><h5 class="fw-bold mb-0"><span class="gz-checkout-card-step">1</span>&#272;&#7883;a ch&#7881; nh&#7853;n h&#224;ng</h5></div>
                                <div class="row g-2">
                                    <div class="col-md-6">
                                        <label class="form-label small fw-semibold">Họ tên *</label>
                                        <input type="text" name="guestName" class="form-control" required maxlength="100" placeholder="Nhập họ tên người nhận">
                                    </div>
                                    <div class="col-md-6">
                                        <label class="form-label small fw-semibold">Điện thoại *</label>
                                        <input type="text" name="guestPhone" class="form-control" required maxlength="20" placeholder="Nhập số điện thoại">
                                    </div>
                                    <div class="col-12" id="checkoutGuestAddressField">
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
                                <div id="checkoutSavedAddressPicker">
                                <div class="gz-checkout-card-heading"><h5 class="fw-bold mb-0"><span class="gz-checkout-card-step">1</span>&#272;&#7883;a ch&#7881; nh&#7853;n h&#224;ng</h5><button type="button" class="btn btn-sm gz-checkout-utility-btn" data-bs-toggle="modal" data-bs-target="#checkoutAddAddressModal"><i class="fas fa-plus me-1"></i> &#x54;&#x68;&#xEA;&#x6D; &#x111;&#x1ECB;&#x61; &#x63;&#x68;&#x1EC9; &#x6D;&#x1EDB;&#x69;</button></div>
                                <div id="checkoutAddressList">
                                    <p class="text-muted mb-2" id="noCheckoutAddress">Bạn chưa có địa chỉ giao hàng.</p>
                                </div>
                                </div>
                            </c:when>
                            <c:otherwise>
                                <div id="checkoutSavedAddressPicker">
                                <div class="gz-checkout-card-heading"><h5 class="fw-bold mb-0"><span class="gz-checkout-card-step">1</span>&#272;&#7883;a ch&#7881; nh&#7853;n h&#224;ng</h5><button type="button" class="btn btn-sm gz-checkout-utility-btn" data-bs-toggle="modal" data-bs-target="#checkoutAddAddressModal"><i class="fas fa-plus me-1"></i> &#x54;&#x68;&#xEA;&#x6D; &#x111;&#x1ECB;&#x61; &#x63;&#x68;&#x1EC9; &#x6D;&#x1EDB;&#x69;</button></div>
                                <div id="checkoutAddressList">
                                    <c:forEach var="a" items="${addresses}">
                                        <label class="gz-checkout-option gz-checkout-address-option d-flex gap-2 border rounded-3 p-3 mb-2" style="cursor:pointer">
                                            <input type="radio" name="addressId" value="${a.addressId}" class="form-check-input mt-1" ${a.isDefault ? 'checked' : ''} required>
                                            <span>
                                                <span class="fw-semibold"><c:out value="${a.recipientName}"/></span> - <c:out value="${a.phone}"/>
                                                <c:if test="${a.isDefault}"><span class="badge bg-success ms-1">Mặc định</span></c:if><br>
                                                <span class="text-muted small"><c:out value="${fn:replace(fn:replace(a.detailedAddress, ',,', ','), ' ,', ',')}"/>, <c:out value="${a.ward}"/>, <c:out value="${a.province}"/></span>
                                            </span>
                                        </label>
                                    </c:forEach>
                                </div>
                                </div>
                            </c:otherwise>
                        </c:choose>
                    </div></div>

                <div class="card border-0 shadow-sm rounded-4 mb-3"><div class="card-body p-3">
                        <div class="gz-checkout-card-heading"><h5 class="fw-bold mb-0"><span class="gz-checkout-card-step">2</span>Phương thức vận chuyển</h5></div>
                        <c:forEach var="m" items="${shippingMethods}" varStatus="st">
                            <label class="gz-checkout-option gz-checkout-shipping-option d-flex gap-2 border rounded-3 p-3 mb-2" style="cursor:pointer">
                                <input type="radio" name="shippingMethodId" value="${m.id}" data-store-pickup="${m.storePickup}" class="form-check-input mt-1" ${st.first ? 'checked' : ''}>
                                <span class="gz-option-copy"><span class="gz-shipping-main-row"><span class="gz-option-title"><c:out value="${m.name}"/></span><span class="gz-shipping-fee ${m.fee ge 30000 ? 'gz-shipping-fee-high' : 'gz-shipping-fee-low'}"><fmt:formatNumber value="${m.fee}" type="number" maxFractionDigits="0"/> ₫</span></span><c:if test="${m.days != null}"><span class="gz-option-description">(dự kiến ${m.days} ngày)</span></c:if></span>
                                </label>
                        </c:forEach>
                        <c:if test="${empty shippingMethods}"><p class="text-muted mb-0">Miễn phí vận chuyển.</p></c:if>
                        <small class="gz-shipping-fee-note d-block mt-1">Giao h&#224;ng: C&#432;&#7899;c c&#417; b&#7843;n bao g&#7891;m 2 kg &#273;&#7847;u; ph&#7847;n v&#432;&#7907;t c&#226;n t&#237;nh theo kg v&#224; h&#224;ng c&#7891;ng k&#7873;nh c&#243; ph&#7909; ph&#237;. Nh&#7853;n t&#7841;i c&#7917;a h&#224;ng lu&#244;n 0&#273;.</small>
                        </div></div>

                    <div class="card border-0 shadow-sm rounded-4"><div class="card-body p-3">
                            <div class="gz-checkout-card-heading"><h5 class="fw-bold mb-0"><span class="gz-checkout-card-step">3</span>Phương thức thanh toán & ghi chú</h5></div>
                            <div id="codLimitAlert" class="alert alert-warning py-2 small d-none mb-2"></div>
                            <label class="gz-checkout-option gz-checkout-payment-option d-flex gap-2 border rounded-3 p-3 mb-2" style="cursor:pointer" id="codOptionLabel">
                                <input type="radio" name="paymentMethod" id="payCodRadio" value="COD" class="form-check-input mt-1" checked>
                                <span class="gz-option-copy"><span class="gz-option-title"><i class="fas fa-money-bill-wave text-success me-2"></i>Thanh toán khi nhận hàng (COD)</span><span class="gz-option-description">Kiểm tra ngoại quan hộp linh kiện trước khi thanh toán tiền mặt cho shipper</span></span>
                            </label>
                        <c:if test="${payosEnabled}">
                            <label class="gz-checkout-option gz-checkout-payment-option d-flex gap-2 border rounded-3 p-3 mb-3" style="cursor:pointer">
                                <input type="radio" name="paymentMethod" value="PAYOS" class="form-check-input mt-1">
                                <span class="gz-option-copy"><span class="gz-option-title"><i class="fas fa-qrcode me-2"></i>Thanh toán online qua PayOS</span><span class="gz-option-description">(quét mã QR / chuyển khoản, sau khi đặt hàng sẽ chuyển sang trang thanh toán)</span></span>
                            </label>
                        </c:if>
                        <textarea name="note" class="form-control" rows="2" maxlength="500" placeholder="Ghi chú cho đơn hàng (không bắt buộc)"></textarea>
                    </div></div>
            </div>

            <div class="col-lg-5 gz-checkout-summary-column">
                <div class="card gz-checkout-summary-card border-0 shadow-sm rounded-4"><div class="card-body p-3">
                        <h5 class="fw-bold mb-3">Đơn hàng của bạn (${fn:length(cartLines)} sản phẩm)</h5>
                        <c:forEach var="l" items="${cartLines}">
                            <c:set var="partNameLower" value="${fn:toLowerCase(l.partName)}"/><c:set var="partCategoryLower" value="${fn:toLowerCase(l.categoryCode)}"/>
                            <div class="gz-order-item border-bottom py-2 small">
                                <span class="gz-product-thumb gz-order-thumb" aria-hidden="true"><c:choose><c:when test="${fn:contains(partNameLower, 'ram') or fn:contains(partNameLower, 'ddr') or fn:contains(partCategoryLower, 'ram')}"><i class="fas fa-memory"></i></c:when><c:when test="${fn:contains(partNameLower, 'ssd') or fn:contains(partNameLower, 'nvme') or fn:contains(partNameLower, 'hdd') or fn:contains(partNameLower, 'wd blue') or fn:contains(partNameLower, 'samsung 980') or fn:contains(partCategoryLower, 'storage') or fn:contains(partCategoryLower, 'ssd') or fn:contains(partCategoryLower, 'hdd')}"><i class="fas fa-hdd"></i></c:when><c:when test="${fn:contains(partNameLower, 'b760') or fn:contains(partNameLower, 'z790') or fn:contains(partNameLower, 'h610') or fn:contains(partNameLower, 'main') or fn:contains(partNameLower, 'board') or fn:contains(partCategoryLower, 'mainboard')}"><i class="fas fa-server"></i></c:when><c:when test="${fn:contains(partNameLower, 'rm750') or fn:contains(partNameLower, 'psu') or fn:contains(partNameLower, 'nguồn') or fn:contains(partNameLower, 'watt') or fn:contains(partNameLower, 'gold') or fn:contains(partCategoryLower, 'power') or fn:contains(partCategoryLower, 'psu')}"><i class="fas fa-bolt"></i></c:when><c:when test="${fn:contains(partNameLower, 'cooler') or fn:contains(partNameLower, 'tản') or fn:contains(partNameLower, 'fan') or fn:contains(partNameLower, 'case') or fn:contains(partCategoryLower, 'cooling') or fn:contains(partCategoryLower, 'cooler') or fn:contains(partCategoryLower, 'case')}"><i class="fas fa-fan"></i></c:when><c:when test="${fn:contains(partNameLower, 'rtx') or fn:contains(partNameLower, 'gtx') or fn:contains(partNameLower, 'geforce') or fn:contains(partNameLower, 'radeon') or fn:contains(partNameLower, 'vga') or fn:contains(partCategoryLower, 'vga') or fn:contains(partCategoryLower, 'monitor')}"><i class="fas fa-desktop"></i></c:when><c:otherwise><i class="fas fa-microchip"></i></c:otherwise></c:choose></span>
                                <div class="gz-order-item-info"><div class="gz-order-item-name"><c:out value="${l.partName}"/></div><div class="gz-order-item-meta">S&#7889; l&#432;&#7907;ng: ${l.quantity}<c:if test="${l.warrantyMonths gt 0}"> &#8226; B&#7843;o h&#224;nh ${l.warrantyMonths}T</c:if></div></div>
                                <span class="gz-order-item-price"><fmt:formatNumber value="${l.lineTotal}" type="number" maxFractionDigits="0"/> &#8363;</span>
                            </div>
                        </c:forEach>
                        <div class="d-flex justify-content-between fs-5 fw-bold mt-3">
                            <span>Tạm tính</span><span class="text-danger"><fmt:formatNumber value="${cartTotal}" type="number" maxFractionDigits="0"/> ₫</span>
                        </div>
                        <div class="gz-coupon-controls mt-3">
                            <input type="text" id="couponCode" name="couponCode" value="<c:out value='${couponCode}'/>" class="form-control text-uppercase" maxlength="30" placeholder="Nhập mã giảm giá (hoặc để trống nếu không dùng)">
                            <button type="button" class="btn gz-checkout-soft-btn" id="btnCoupon">Áp dụng</button>
                            <button type="button" class="btn gz-checkout-utility-btn gz-coupon-clear-btn" id="btnNoCoupon">Bỏ mã</button>
                        </div>
                        <div id="couponMsg" class="small mt-1"></div>

                        <div id="recommendedCouponBox" class="alert alert-info py-2 px-3 small mt-2 ${empty recommendedCoupon ? 'd-none' : ''}">
                            <div class="d-flex justify-content-between align-items-center gap-2">
                                <div>
                                    <span class="badge gz-recommended-badge me-1"><i class="fas fa-sparkles me-1"></i>Gợi ý tốt nhất</span>
                                    <strong id="recCouponCode"><c:out value="${recommendedCoupon.code}"/></strong>
                                    <span class="text-muted" id="recCouponDesc">
                                        <c:if test="${not empty recommendedCoupon}"> - <c:out value="${recommendedCoupon.reason}"/></c:if>
                                    </span>
                                    <span id="recAutoHint" class="badge bg-light text-primary border ms-1 ${suggestedCouponAuto ? '' : 'd-none'}">Đang gợi ý áp dụng (có thể đổi hoặc bỏ)</span>
                                </div>
                                <button type="button" class="btn btn-sm gz-checkout-soft-btn" id="btnApplyRecommended" data-code="<c:out value='${recommendedCoupon.code}'/>">Dùng mã</button>
                            </div>
                        </div>

                            <div class="border rounded-3 p-2 mt-2 bg-light-subtle" id="voucherListSection">
                                <div class="d-flex justify-content-between align-items-center mb-1">
                                    <span class="small fw-semibold gz-voucher-heading"><i class="fas fa-ticket-alt gz-voucher-blue-icon me-1"></i>Voucher khả dụng</span>
                                    <button type="button" id="btnClearCoupon" class="btn btn-link btn-sm p-0 text-decoration-none gz-checkout-clear-link">Không dùng mã</button>
                                </div>
                                <div id="voucherListBox" class="d-flex flex-column gap-2 gz-voucher-list">
                                    <c:choose>
                                        <c:when test="${empty availableCoupons}">
                                            <div class="small text-muted py-1">Hiện chưa có mã giảm giá nào đang hoạt động.</div>
                                        </c:when>
                                        <c:otherwise>
                                            <c:forEach var="vc" items="${availableCoupons}">
                                                <div class="border rounded-3 p-2 bg-white ${vc.recommended ? 'gz-voucher-recommended' : ''} ${vc.code eq couponCode ? 'gz-voucher-applied' : ''} ${not vc.eligible ? 'opacity-75' : ''}" data-coupon-type="${vc.type}" data-base-eligible="${vc.eligible}" data-coupon-code="<c:out value='${vc.code}'/>" data-base-reason="<c:out value='${vc.reason}'/>">
                                                    <div class="d-flex justify-content-between align-items-start gap-2">
                                                        <div>
                                                            <span class="fw-bold gz-voucher-code"><c:out value="${vc.code}"/></span>
                                                            <c:if test="${vc.recommended}"><span class="badge gz-voucher-best-badge ms-1">Tốt nhất</span></c:if>
                                                            <div class="small fw-semibold"><c:out value="${vc.name}"/></div>
                                                            <div class="small text-muted"><c:out value="${vc.conditionNote}"/></div>
                                                            <div class="small mt-1 gz-voucher-reason ${vc.eligible ? 'text-success fw-semibold' : 'text-secondary'}">
                                                                <c:out value="${vc.reason}"/>
                                                            </div>
                                                        </div>
                                                        <button type="button"
                                                                class="btn btn-sm ${vc.eligible ? 'gz-checkout-outline-btn' : 'btn-outline-secondary'} apply-voucher-btn flex-shrink-0"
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
                                    <div class="fw-semibold small mb-2 gz-auto-promotion-heading"><i class="fas fa-tags gz-voucher-blue-icon me-1"></i>Ưu đãi tự động (có thể bật/tắt)</div>
                                    <div class="form-check">
                                        <input class="form-check-input gz-auto-promotion-toggle" type="checkbox" id="applyPromotionsToggle" ${applyPromotions ? 'checked' : ''}>
                                        <label class="form-check-label small" for="applyPromotionsToggle">Áp dụng khuyến mãi tự động cho linh kiện</label>
                                    </div>
                                    <div class="form-check">
                                        <input class="form-check-input gz-auto-promotion-toggle" type="checkbox" id="applyCombosToggle" ${applyCombos ? 'checked' : ''}>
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
                            <a href="${pageContext.request.contextPath}/cart" class="gz-checkout-back-link w-100"><i class="fas fa-arrow-left me-2"></i>Quay lại giỏ hàng</a>
                        </div></div>
            </div>
        </div>
    </form>
</div>



<div class="modal fade gz-checkout-modal" id="checkoutAddAddressModal" tabindex="-1" aria-hidden="true">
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
                <button type="submit" form="checkoutAddAddressForm" id="checkoutSaveAddressBtn" class="btn gz-checkout-primary-btn px-4">Lưu địa chỉ</button>
            </div>
        </div>
    </div>
</div>


<script>
(function () {
    var form = document.getElementById('checkoutOrderForm');
    var summary = document.getElementById('checkoutErrorSummary');
    if (!form || !summary) return;
    var pending = false;
    function labelFor(field) {
        if (field.labels && field.labels.length && field.labels[0].textContent.trim()) return field.labels[0].textContent.trim().replace(/\s+/g, ' ');
        return field.getAttribute('aria-label') || field.getAttribute('placeholder') || field.name || 'Invalid field';
    }
    function renderSummary() {
        pending = false;
        var invalid = Array.prototype.filter.call(form.querySelectorAll('input, select, textarea'), function (field) {
            return !field.disabled && !field.validity.valid && field.type !== 'hidden';
        });
        var list = summary.querySelector('ul'); list.textContent = '';
        invalid.forEach(function (field) {
            var item = document.createElement('li'), button = document.createElement('button');
            button.type = 'button'; button.className = 'gz-error-field-link';
            button.textContent = labelFor(field) + ': ' + (field.validationMessage || 'Please check this field.');
            button.addEventListener('click', function () { field.focus(); if (field.reportValidity) field.reportValidity(); });
            item.appendChild(button); list.appendChild(item);
        });
        if (invalid.length) { summary.classList.remove('d-none'); summary.focus(); }
    }
    form.addEventListener('invalid', function () {
        if (pending) return; pending = true; window.setTimeout(renderSummary, 0);
    }, true);
    form.addEventListener('input', function (event) {
        if (event.target && event.target.validity && event.target.validity.valid && !form.querySelector(':invalid')) summary.classList.add('d-none');
    });
})();
</script>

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
                        + (isSelected ? 'gz-voucher-applied ' : (c.recommended ? 'border-primary ' : ''))
                        + (!c.eligible ? 'opacity-75 ' : '');

                var topRow = document.createElement('div');
                topRow.className = 'd-flex justify-content-between align-items-start gap-2';

                var info = document.createElement('div');
                var codeEl = document.createElement('span');
                codeEl.className = 'fw-bold gz-voucher-code';
                codeEl.textContent = c.code || '';
                info.appendChild(codeEl);

                if (c.recommended) {
                    var badge = document.createElement('span');
                    badge.className = 'badge gz-voucher-best-badge ms-1';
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
                reasonEl.className = 'small mt-1 gz-voucher-reason ' + (c.eligible ? 'text-success fw-semibold' : 'text-secondary');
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
        var noCouponBtnEl = document.getElementById('btnNoCoupon');
        if (noCouponBtnEl) noCouponBtnEl.addEventListener('click', function () {
            userOptedOut = true;
            document.getElementById('couponCode').value = '';
            refresh();
        });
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

<script>
(function () {
    var form = document.getElementById('checkoutOrderForm');
    if (!form) return;
    function syncPickupMode() {
        var selected = form.querySelector('input[name="shippingMethodId"]:checked');
        var pickup = !!(selected && selected.dataset.storePickup === 'true');
        var guestAddressField = document.getElementById('checkoutGuestAddressField');
        if (guestAddressField) {
            // Keep the address block visible for both fulfillment modes; pickup simply makes it optional.
            guestAddressField.hidden = false;
            var guestAddress = guestAddressField.querySelector('input[name="guestAddress"]');
            if (guestAddress) guestAddress.required = !pickup;
        }
        var savedAddressPicker = document.getElementById('checkoutSavedAddressPicker');
        if (savedAddressPicker) savedAddressPicker.hidden = false;
        form.querySelectorAll('input[name="addressId"]').forEach(function (radio) { radio.required = !pickup; });
        var placeButton = document.getElementById('placeOrderBtn');
        if (placeButton) {
            var hasAddress = !!form.querySelector('input[name="addressId"]:checked');
            var guestCheckout = !!form.querySelector('input[name="guestName"]');
            placeButton.disabled = !pickup && !guestCheckout && !hasAddress;
        }
        var couponInput = document.getElementById('couponCode');
        var freeShipCards = document.querySelectorAll('[data-coupon-type="FREE_SHIP"]');
        freeShipCards.forEach(function (card) {
            var button = card.querySelector('.apply-voucher-btn');
            var reason = card.querySelector('.gz-voucher-reason');
            var baseEligible = card.dataset.baseEligible === 'true';
            if (button) button.disabled = pickup || !baseEligible;
            if (reason) reason.textContent = pickup
                ? 'Mã miễn phí vận chuyển chỉ áp dụng khi chọn giao hàng.'
                : (card.dataset.baseReason || '');
        });
        if (pickup && couponInput) {
            var activeFreeShip = Array.prototype.some.call(freeShipCards, function (card) {
                return (card.dataset.couponCode || '').toUpperCase() === couponInput.value.trim().toUpperCase();
            });
            if (activeFreeShip) couponInput.value = '';
        }
    }
    var replayingChange = false;
    form.querySelectorAll('input[name="shippingMethodId"]').forEach(function (radio) {
        radio.addEventListener('change', function () {
            var couponInput = document.getElementById('couponCode');
            var beforeCode = couponInput ? couponInput.value : '';
            syncPickupMode();
            if (!replayingChange && couponInput && beforeCode !== couponInput.value) {
                replayingChange = true;
                radio.dispatchEvent(new Event('change'));
                replayingChange = false;
            }
        });
    });
    syncPickupMode();
    var selected = form.querySelector('input[name="shippingMethodId"]:checked');
    if (selected) selected.dispatchEvent(new Event('change'));
})();
</script>

<jsp:include page="/views/components/footer.jsp" />
