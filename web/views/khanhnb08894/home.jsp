<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@ taglib uri="jakarta.tags.core" prefix="c" %>
<%@ taglib uri="jakarta.tags.fmt" prefix="fmt" %>
<fmt:setLocale value="vi_VN"/>
<jsp:include page="/views/components/header.jsp" />
<c:set var="sidebarFlush" value="true" scope="request" />
<jsp:include page="/views/components/sidebar.jsp" />
<style>
.carousel-item img{height:280px;object-fit:cover}.carousel-caption{background:rgba(0,0,0,.5);padding:10px 18px;border-radius:10px;bottom:1.5rem}
.carousel-caption h2{font-size:1.35rem;margin-bottom:4px}.carousel-caption p{font-size:.88rem;margin-bottom:0}
</style>
<div class="gz-home-hero gz-standard-hero gz-page-banner"><div id="heroCarousel" class="carousel slide" data-bs-ride="carousel" data-bs-interval="5000" data-bs-pause="hover" data-bs-keyboard="true">
 <div class="carousel-indicators">
  <button type="button" data-bs-target="#heroCarousel" data-bs-slide-to="0" class="active" aria-label="Slide 1"></button>
  <button type="button" data-bs-target="#heroCarousel" data-bs-slide-to="1" aria-label="Slide 2"></button>
  <button type="button" data-bs-target="#heroCarousel" data-bs-slide-to="2" aria-label="Slide 3"></button>
  <c:set var="homeBannerIndex" value="3"/>
  <c:forEach var="banner" items="${homeBanners}">
   <button type="button" data-bs-target="#heroCarousel" data-bs-slide-to="${homeBannerIndex}" aria-label="Banner chi&#7871;n d&#7883;ch ${homeBannerIndex + 1}"></button>
   <c:set var="homeBannerIndex" value="${homeBannerIndex + 1}"/>
  </c:forEach>
 </div>
 <div class="carousel-inner">
  <div class="carousel-item active"><img src="https://images.unsplash.com/photo-1587202372775-e229f172b9d7?q=80&w=2070&auto=format&fit=crop" class="d-block w-100" alt="GearZone PC"><div class="carousel-caption d-none d-md-block"><h2 class="fw-bold">Chào mừng đến với GearZone</h2><p>Chuyên cung cấp linh kiện PC và phụ kiện Gaming chính hãng.</p></div></div>
  <div class="carousel-item"><img src="https://images.unsplash.com/photo-1593640408182-31c70c8268f5?q=80&w=2042&auto=format&fit=crop" class="d-block w-100" alt="Build PC"><div class="carousel-caption d-none d-md-block"><h2 class="fw-bold">Build PC theo yêu cầu</h2><p>Đội ngũ kỹ thuật viên giàu kinh nghiệm.</p></div></div>
  <div class="carousel-item"><img src="https://images.unsplash.com/photo-1547082299-de196ea013d6?q=80&w=2070&auto=format&fit=crop" class="d-block w-100" alt="Khuyến mãi"><div class="carousel-caption d-none d-md-block"><h2 class="fw-bold">Khuyến mãi hấp dẫn</h2><p>Nhiều ưu đãi đang chờ bạn.</p></div></div>
  <c:forEach var="banner" items="${homeBanners}"><div class="carousel-item"><a href="${pageContext.request.contextPath}/claim-voucher?code=${banner.claimToken}" class="d-block"><img src="<c:out value='${banner.bannerImageUrl}'/>" class="d-block w-100" alt="<c:out value='${banner.bannerTitle}'/>"><div class="carousel-caption d-none d-md-block"><h2 class="fw-bold"><c:out value="${banner.bannerTitle}"/></h2><p><c:out value="${banner.bannerDescription}"/></p></div></a></div></c:forEach>
 </div>
 <button class="carousel-control-prev" type="button" data-bs-target="#heroCarousel" data-bs-slide="prev"><span class="carousel-control-prev-icon"></span></button><button class="carousel-control-next" type="button" data-bs-target="#heroCarousel" data-bs-slide="next"><span class="carousel-control-next-icon"></span></button>
</div></div>
<div class="gz-standard-page my-4 gz-home-content gz-page-frame">
 <c:if test="${not empty sessionScope.message}"><div class="alert alert-success alert-dismissible fade show"><c:out value="${sessionScope.message}"/> <a href="${pageContext.request.contextPath}/cart" class="alert-link ms-2">Xem giỏ hàng</a><button type="button" class="btn-close" data-bs-dismiss="alert"></button></div><c:remove var="message" scope="session"/></c:if>
 <c:if test="${not empty sessionScope.error}"><div class="alert alert-danger"><c:out value="${sessionScope.error}"/></div><c:remove var="error" scope="session"/></c:if>
 <div class="d-flex justify-content-between align-items-center mb-3"><h3 class="gz-page-title fw-bold mb-0"><i class="fas fa-layer-group text-danger me-2"></i>Linh kiện theo danh mục</h3><span class="small text-muted">Tối đa 40 sản phẩm · 5 sản phẩm mỗi hàng</span></div>
 <c:forEach var="row" items="${homeCategoryRows}">
  <section class="gz-home-category mb-4">
   <div class="d-flex justify-content-between align-items-center mb-2"><h5 class="fw-bold mb-0"><c:out value="${row.categoryName}"/></h5><a class="small text-decoration-none" href="${pageContext.request.contextPath}/product?categoryId=${row.categoryId}">Xem tất cả <i class="fas fa-angle-right"></i></a></div>
   <div class="row row-cols-2 row-cols-sm-3 row-cols-lg-5 g-3">
    <c:forEach var="p" items="${row.parts}">
     <div class="col"><div class="pcard">
      <a href="${pageContext.request.contextPath}/product?action=detail&amp;id=${p.partId}" class="pcard-link">
       <div class="pcard-img"><c:choose><c:when test="${not empty p.imageUrl}"><img src="<c:out value='${p.imageUrl}'/>" alt="<c:out value='${p.partName}'/>" loading="lazy"></c:when><c:otherwise><c:choose><c:when test="${row.categoryId == 1}"><i class="fas fa-microchip fa-3x text-secondary" aria-hidden="true"></i></c:when><c:when test="${row.categoryId == 2}"><i class="fas fa-server fa-3x text-secondary" aria-hidden="true"></i></c:when><c:when test="${row.categoryId == 3}"><i class="fas fa-memory fa-3x text-secondary" aria-hidden="true"></i></c:when><c:when test="${row.categoryId == 4}"><i class="fas fa-microchip fa-3x text-secondary" aria-hidden="true"></i></c:when><c:when test="${row.categoryId == 5 or row.categoryId == 6}"><i class="fas fa-hard-drive fa-3x text-secondary" aria-hidden="true"></i></c:when><c:when test="${row.categoryId == 7}"><i class="fas fa-plug fa-3x text-secondary" aria-hidden="true"></i></c:when><c:when test="${row.categoryId == 8}"><i class="fas fa-computer fa-3x text-secondary" aria-hidden="true"></i></c:when><c:when test="${row.categoryId == 9}"><i class="fas fa-fan fa-3x text-secondary" aria-hidden="true"></i></c:when><c:when test="${row.categoryId == 10}"><i class="fas fa-display fa-3x text-secondary" aria-hidden="true"></i></c:when><c:when test="${row.categoryId == 11}"><i class="fas fa-keyboard fa-3x text-secondary" aria-hidden="true"></i></c:when><c:otherwise><i class="fas fa-cubes fa-3x text-secondary" aria-hidden="true"></i></c:otherwise></c:choose></c:otherwise></c:choose></div>
       <span class="badge bg-light text-secondary border mb-2"><c:out value="${row.categoryName}"/></span>
       <h6 class="pcard-name"><c:out value="${p.partName}"/></h6><p class="pcard-spec"><c:out value="${specSummaries[p.partId]}"/></p>
       <c:set var="autoSalePrice" value="${promoSalePriceByPart[p.partId]}"/>
<c:set var="effectivePrice" value="${p.basePrice}"/>
<c:if test="${not empty p.salePrice and p.salePrice > 0 and p.salePrice < effectivePrice}"><c:set var="effectivePrice" value="${p.salePrice}"/></c:if>
<c:if test="${not empty autoSalePrice and autoSalePrice > 0 and autoSalePrice < effectivePrice}"><c:set var="effectivePrice" value="${autoSalePrice}"/></c:if>
<div class="pcard-price-line">
 <span class="pcard-price"><fmt:formatNumber value="${effectivePrice}" pattern="#,##0"/> &#8363;</span>
 <div class="gz-card-offers">
   <c:if test="${not empty p.basePrice and p.basePrice > effectivePrice}"><c:choose><c:when test="${promoTypeByPart[p.partId] == 'COUPON'}"><span class="gz-offer-badge gz-offer-coupon" title="Gi&#225; &#432;&#7899;c t&#237;nh khi nh&#7853;p m&#227; ${promoCodeByPart[p.partId]} t&#7841;i b&#432;&#7899;c thanh to&#225;n">M&#227; -<c:out value="${cardDiscountPercentByPart[p.partId]}"/>%</span></c:when><c:otherwise><span class="gz-offer-badge gz-offer-promo" title="Khuy&#7871;n m&#227;i t&#7921; &#273;&#7897;ng &#273;&#227; &#225;p d&#7909;ng">Khuy&#7871;n m&#227;i -<c:out value="${cardDiscountPercentByPart[p.partId]}"/>%</span></c:otherwise></c:choose></c:if>

 </div>
</div>
<div class="pcard-old-line"><c:if test="${not empty p.basePrice and p.basePrice > effectivePrice}"><span class="pcard-old"><fmt:formatNumber value="${p.basePrice}" pattern="#,##0"/> &#8363;</span></c:if><c:if test="${not empty promoNameByPart[p.partId]}"><span class="small text-danger"><c:out value="${promoNameByPart[p.partId]}"/></span></c:if></div>
      </a>
      <div class="pcard-foot"><c:set var="stockQty" value="${homeStockByPart[p.partId]}"/><span class="stock-label ${stockQty > 0 ? 'in-stock' : 'out-stock'}"><i class="fas ${stockQty > 0 ? 'fa-check-circle' : 'fa-times-circle'}"></i> ${stockQty > 0 ? 'Còn hàng' : 'Hết hàng'}</span>
       <form action="${pageContext.request.contextPath}/cart" method="POST" class="m-0"><input type="hidden" name="action" value="add"><input type="hidden" name="partId" value="${p.partId}"><button type="submit" class="btn btn-danger btn-sm pcard-cart" title="Thêm vào giỏ" aria-label="Thêm vào giỏ"><i class="fas fa-shopping-cart"></i></button></form>
      </div>
     </div></div>
    </c:forEach>
   </div>
  </section>
 </c:forEach>
 <c:if test="${empty homeCategoryRows}"><div class="text-center text-muted py-5">Hiện chưa có linh kiện đang kinh doanh.</div></c:if>
 <div class="text-center"><a href="${pageContext.request.contextPath}/product" class="btn btn-outline-danger">Xem tất cả linh kiện</a></div>
</div>
<div class="gz-standard-page my-4 gz-home-content">
 <h3 class="fw-bold mb-3"><i class="fas fa-tags text-warning me-2"></i>Khuyến mãi hấp dẫn</h3>
 <c:if test="${empty homePromos and empty homeCoupons}"><div class="text-center text-muted py-4">Hiện chưa có chương trình khuyến mãi nào.</div></c:if>
 <div class="row g-3">
  <c:forEach var="c" items="${homeCoupons}"><div class="col-md-4"><div class="card h-100 border rounded-3"><div class="card-body">
   <div class="d-flex justify-content-between align-items-start"><span class="badge bg-warning text-dark"><c:out value="${c.code}"/></span><c:if test="${not empty c.endDate}"><small class="text-muted">HSD: <fmt:formatDate value="${c.endDate}" pattern="dd/MM/yyyy"/></small></c:if></div>
   <h6 class="fw-bold mt-2 mb-1"><c:out value="${c.name}"/></h6><div class="text-danger fw-bold"><c:choose><c:when test="${c.type == 'PERCENT'}"><fmt:formatNumber value="${c.value}" maxFractionDigits="0"/>%</c:when><c:when test="${c.type == 'FREE_SHIP'}">Miễn phí vận chuyển</c:when><c:otherwise>Giảm <fmt:formatNumber value="${c.value}" maxFractionDigits="0"/> ₫</c:otherwise></c:choose></div>
   <c:if test="${c.minOrder > 0}"><small class="text-muted">Đơn từ <fmt:formatNumber value="${c.minOrder}" maxFractionDigits="0"/> ₫</small></c:if>
  </div></div></div></c:forEach>
  <c:forEach var="p" items="${homePromos}"><div class="col-md-4"><div class="card h-100 border rounded-3"><div class="card-body">
   <h6 class="fw-bold mb-1"><i class="fas fa-fire text-danger me-1"></i><c:out value="${p.name}"/></h6><c:if test="${not empty p.targetName}"><div class="small text-muted">Áp dụng: <c:out value="${p.targetName}"/></div></c:if>
   <div class="text-danger fw-bold">Giảm <c:choose><c:when test="${p.discountType == 'PERCENT'}"><fmt:formatNumber value="${p.value}" maxFractionDigits="0"/>%</c:when><c:otherwise><fmt:formatNumber value="${p.value}" maxFractionDigits="0"/> ₫</c:otherwise></c:choose></div>
   <c:if test="${not empty p.endDate}"><small class="text-muted">Đến <fmt:formatDate value="${p.endDate}" pattern="dd/MM/yyyy"/></small></c:if>
  </div></div></div></c:forEach>
 </div>
 <div class="text-center mt-3"><a href="${pageContext.request.contextPath}/promotion" class="btn btn-outline-warning">Xem tất cả khuyến mãi</a></div>
</div>
<style>
.gz-home-hero{width:calc(100% - 36px);max-width:1284px;margin:-16px auto 0;padding:0;box-sizing:border-box}.gz-home-hero #heroCarousel{width:100%;margin:0;border:0;border-radius:0;overflow:hidden;box-shadow:none}.gz-home-hero .carousel-item img{display:block;width:100%;height:280px;object-fit:cover}
.gz-home-hero .carousel-indicators{margin-bottom:.65rem}.gz-card-offers{display:contents}.gz-offer-badge{display:inline-flex;align-items:center;justify-content:center;border-radius:999px;padding:3px 8px;font-size:10px;line-height:1.2;font-weight:800;max-width:100%;white-space:normal;flex:0 1 auto}.gz-offer-promo{background:#dbeafe;color:#1d4ed8}.gz-offer-coupon{background:#dcfce7;color:#15803d}
.pcard .pcard-price-line{display:flex;align-items:center;justify-content:flex-start;flex-wrap:wrap;gap:5px;width:100%;margin-top:auto;text-align:left}.pcard .pcard-old-line{width:100%;min-height:1.25em;margin-top:2px;color:#94a3b8;font-size:.75rem;text-align:left}
@media(max-width:991.98px){.gz-home-hero{width:calc(100% - 69px)}}
@media(max-width:767.98px){.gz-home-hero{width:calc(100% - 32px)}.gz-home-hero .carousel-item img{height:190px}}
</style>
<jsp:include page="/views/components/footer.jsp" />
