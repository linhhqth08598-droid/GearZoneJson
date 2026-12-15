<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@ taglib uri="jakarta.tags.core" prefix="c" %>
<%@ taglib uri="jakarta.tags.fmt" prefix="fmt" %>

<jsp:include page="/views/components/header.jsp" />

<jsp:include page="/views/components/sidebar.jsp" />
<div class="gz-page-frame gz-page-auto">
    <div class="d-flex justify-content-between align-items-center mb-4 gz-page-header">
        <h3 class="gz-page-title fw-bold mb-0"><i class="fas fa-heart text-danger me-2"></i>Sản phẩm yêu thích</h3>
        <a href="${pageContext.request.contextPath}/home" class="btn btn-outline-secondary">
            <i class="fas fa-arrow-left me-1"></i> Tiếp tục mua sắm
        </a>
    </div>

    <!-- Hiển thị thông báo -->
    <c:if test="${not empty sessionScope.message}">
        <div class="alert alert-success alert-dismissible fade show" role="alert">
            <i class="fas fa-check-circle me-1"></i> ${sessionScope.message}
            <button type="button" class="btn-close" data-bs-dismiss="alert" aria-label="Close"></button>
        </div>
        <c:remove var="message" scope="session"/>
    </c:if>
    <c:if test="${not empty sessionScope.error}">
        <div class="alert alert-danger alert-dismissible fade show" role="alert">
            <i class="fas fa-exclamation-circle me-1"></i> ${sessionScope.error}
            <button type="button" class="btn-close" data-bs-dismiss="alert" aria-label="Close"></button>
        </div>
        <c:remove var="error" scope="session"/>
    </c:if>

    <c:choose>
        <c:when test="${empty wishlist}">
            <div class="text-center py-5 bg-white rounded-4 shadow-sm">
                <img src="https://cdn-icons-png.flaticon.com/512/11329/11329060.png" alt="Empty Wishlist" style="width: 120px; opacity: 0.5;" class="mb-3">
                <h5 class="text-muted">Danh sách yêu thích của bạn đang trống.</h5>
                <p class="text-muted mb-4">Hãy dạo quanh cửa hàng và thêm những linh kiện bạn thích nhé!</p>
                <a href="${pageContext.request.contextPath}/home" class="btn btn-primary px-4 py-2" style="border-radius: 8px;">Khám phá ngay</a>
            </div>
        </c:when>
        <c:otherwise>
            <div class="gz-wishlist-grid">
                <c:forEach var="item" items="${wishlist}">
                    <div class="gz-wishlist-item">
                        <div class="card h-100 shadow-sm border rounded-3 product-card position-relative gz-wishlist-card" data-href="${pageContext.request.contextPath}/product?action=detail&amp;id=${item.partId}" onclick="window.location.href=this.dataset.href">
                            <!-- Ảnh sản phẩm -->
                            <button type="button" class="btn btn-light rounded-circle shadow-sm position-absolute wishlist-heart"
                                    style="top: 10px; right: 10px; width: 38px; height: 38px; z-index: 2; color: #ff4757;"
                                    onclick="event.stopPropagation();toggleWishlist(${item.partId}, this)" title="Bỏ yêu thích / Thêm yêu thích">
                                <i class="fas fa-heart"></i>
                            </button>
                            <div class="p-3 text-center bg-light rounded-top-4" style="height: 132px; display: flex; align-items: center; justify-content: center;">
                                <c:choose>
                                    <c:when test="${not empty item.primaryImageUrl}">
                                        <img src="${item.primaryImageUrl}" alt="<c:out value='${item.partName}'/>" class="img-fluid" style="max-height: 100%; max-width:100%; object-fit: contain;">
                                    </c:when>
                                    <c:otherwise>
                                        <i class="fas fa-image text-muted" style="font-size:4rem;"></i>
                                    </c:otherwise>
                                </c:choose>
                            </div>

                            <!-- Nội dung -->
                            <div class="card-body d-flex flex-column p-2">
                                <small class="text-muted mb-1">Mã: ${item.productCode}</small>
                                <h6 class="card-title fw-bold text-dark mb-1" style="min-height: 2.6em; overflow: hidden; display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical;">
                                    <c:out value='${item.partName}'/>
                                </h6>

                                <div class="mt-auto">
                                    <c:set var="basePrice" value="${basePriceByPart[item.partId]}"/><c:set var="promoPrice" value="${promoSalePriceByPart[item.partId]}"/><c:set var="effectivePrice" value="${not empty promoPrice and promoPrice > 0 and promoPrice < basePrice ? promoPrice : basePrice}"/>
                                    <h5 class="text-danger fw-bold mb-1">
                                        <fmt:formatNumber value="${effectivePrice}" maxFractionDigits="0"/> ₫
                                    </h5>
                                    <c:if test="${not empty promoPrice and promoPrice > 0 and promoPrice < basePrice}"><div class="small text-muted text-decoration-line-through mb-1"><fmt:formatNumber value="${basePrice}" maxFractionDigits="0"/> ₫ <span class="pcard-discount">-<fmt:formatNumber value="${(basePrice-promoPrice)*100/basePrice}" maxFractionDigits="0"/>%</span></div></c:if>
                                    <c:set var="stockQty" value="${availableStockByPart[item.partId]}"/><div class="small ${stockQty > 0 ? 'text-success' : 'text-danger'} mb-2"><i class="fas ${stockQty > 0 ? 'fa-check-circle' : 'fa-times-circle'} me-1"></i>${stockQty > 0 ? 'Còn hàng' : 'Hết hàng'}</div>
                                    <div class="d-flex gap-2">
                                        <a onclick="event.stopPropagation()" href="${pageContext.request.contextPath}/product?action=detail&id=${item.partId}" class="btn btn-outline-primary btn-sm flex-grow-1">
                                            <i class="fas fa-eye"></i> Xem
                                        </a>
                                        <form action="${pageContext.request.contextPath}/cart" method="POST" class="m-0 flex-grow-1" onclick="event.stopPropagation()"><input type="hidden" name="action" value="add"><input type="hidden" name="partId" value="${item.partId}"><button type="submit" class="btn btn-danger btn-sm w-100" ${stockQty <= 0 ? 'disabled' : ''} title="Thêm vào giỏ"><i class="fas fa-cart-plus"></i></button></form>
                                    </div>
                                </div>
                            </div>
                        </div>
                    </div>
                </c:forEach>
            </div>
        </c:otherwise>
    </c:choose>


<script>
    // Bấm tim: bỏ yêu thích (tim xám) hoặc thêm lại (tim đỏ). Thẻ vẫn giữ trên trang đến khi tải lại.
    function toggleWishlist(partId, btn) {
        fetch('${pageContext.request.contextPath}/user/wishlist?action=toggle&partId=' + partId, { method: 'POST' })
            .then(res => res.json())
            .then(data => {
                if (data.success) {
                    btn.style.color = data.isWishlisted ? '#ff4757' : '#ccc';
                    btn.closest('.product-card').style.opacity = data.isWishlisted ? '1' : '0.6';
                }
            });
    }
</script>

<!-- CSS tùy chỉnh nhỏ cho thẻ sản phẩm -->
<style>
    .product-card {
        transition: transform 0.3s ease, box-shadow 0.3s ease;
    }
    .product-card:hover {
        transform: translateY(-5px);
        box-shadow: 0 10px 20px rgba(0,0,0,0.1) !important;
    }
 .gz-wishlist-grid{display:grid;grid-template-columns:repeat(5,minmax(0,1fr));gap:12px}.gz-wishlist-item{min-width:0}.gz-wishlist-card{cursor:pointer;transition:transform .2s ease,box-shadow .2s ease}.gz-wishlist-card:hover{transform:translateY(-3px);box-shadow:0 8px 18px rgba(0,0,0,.1)!important}.gz-wishlist-card .wishlist-heart{width:32px!important;height:32px!important;top:7px!important;right:7px!important}.gz-wishlist-card .card-body{min-width:0}@media(max-width:1200px){.gz-wishlist-grid{grid-template-columns:repeat(4,minmax(0,1fr))}}@media(max-width:992px){.gz-wishlist-grid{grid-template-columns:repeat(3,minmax(0,1fr))}}@media(max-width:700px){.gz-wishlist-grid{grid-template-columns:repeat(2,minmax(0,1fr))}}@media(max-width:420px){.gz-wishlist-grid{grid-template-columns:1fr}}</style>

</div><%-- /gz-page-frame --%>
<jsp:include page="/views/components/footer.jsp" />
