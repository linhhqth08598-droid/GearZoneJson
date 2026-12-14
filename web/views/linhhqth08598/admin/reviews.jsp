<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@ taglib uri="jakarta.tags.core" prefix="c" %>
<%@ taglib uri="jakarta.tags.fmt" prefix="fmt" %>

<jsp:include page="/views/components/admin_header.jsp" />
<jsp:include page="/views/components/admin_sidebar.jsp" />
<style>
    /* CSS cắt chữ 2 dòng có dấu ... */
    .text-clamp-2 {
        display: -webkit-box;
        -webkit-line-clamp: 2;
        -webkit-box-orient: vertical;
        overflow: hidden;
        text-overflow: ellipsis;
        white-space: normal;
        line-height: 1.5em;
        max-height: 3em;
    }
    /* Cho phép tên sản phẩm xuống dòng thay vì cắt cụt */
    .product-name {
        white-space: normal; 
        word-wrap: break-word; 
        max-width: 200px;
    }
</style>

<div class="d-flex justify-content-between flex-wrap flex-md-nowrap align-items-center pt-3 pb-2 mb-3 border-bottom">
    <h1 class="h2"><i class="fas fa-star me-2"></i>Quản lý Đánh giá</h1>
</div>

<c:if test="${not empty sessionScope.message}">
    <div class="alert alert-success alert-dismissible fade show"><i class="fas fa-check-circle me-1"></i> ${sessionScope.message}<button type="button" class="btn-close" data-bs-dismiss="alert"></button></div>
        <c:remove var="message" scope="session"/>
    </c:if>
    <c:if test="${not empty sessionScope.error}">
    <div class="alert alert-danger alert-dismissible fade show"><i class="fas fa-exclamation-circle me-1"></i> ${sessionScope.error}<button type="button" class="btn-close" data-bs-dismiss="alert"></button></div>
        <c:remove var="error" scope="session"/>
    </c:if>

<ul class="nav nav-tabs mb-3">
    <li class="nav-item"><a class="nav-link ${reviewType == 'product' ? 'active fw-bold' : ''}" href="${pageContext.request.contextPath}/admin/reviews?type=product">Đánh giá sản phẩm</a></li>
    <li class="nav-item"><a class="nav-link ${reviewType == 'assembly' ? 'active fw-bold' : ''}" href="${pageContext.request.contextPath}/admin/reviews?type=assembly">Đánh giá dịch vụ lắp ráp</a></li>
    <li class="nav-item"><a class="nav-link ${reviewType == 'build' ? 'active fw-bold' : ''}" href="${pageContext.request.contextPath}/admin/reviews?type=build">Đánh giá cấu hình PC</a></li>
</ul>

<c:if test="${reviewType == 'product'}">
<div class="card shadow-sm border-0 rounded-4">
    <div class="card-body p-4">
<form method="GET" action="${pageContext.request.contextPath}/admin/reviews" class="gz-filterbar gz-admin-filterbar mb-3"><input type="hidden" name="type" value="product"><div class="gz-filter-field gz-filter-search"><label class="form-label small fw-semibold mb-1">Tìm kiếm</label><input class="form-control" type="search" name="keyword" value="<c:out value='${filterKeyword}'/>" placeholder="Mã, sản phẩm, khách hàng, nội dung..."></div><div class="gz-filter-field"><label class="form-label small fw-semibold mb-1">Trạng thái</label><select class="form-select" name="status"><option value="">Tất cả</option><option value="VISIBLE" ${filterStatus == 'VISIBLE' ? 'selected' : ''}>Hiển thị</option><option value="HIDDEN" ${filterStatus == 'HIDDEN' ? 'selected' : ''}>Đã ẩn</option></select></div><div class="gz-filter-field"><label class="form-label small fw-semibold mb-1">Từ ngày</label><input class="form-control" type="date" name="from" value="${filterFrom}"></div><div class="gz-filter-field"><label class="form-label small fw-semibold mb-1">Đến ngày</label><input class="form-control" type="date" name="to" value="${filterTo}"></div><div class="gz-filter-actions"><button class="btn btn-primary" type="submit"><i class="fas fa-filter me-1"></i>Lọc</button><a class="btn btn-outline-secondary" href="${pageContext.request.contextPath}/admin/reviews?type=product" title="Làm mới"><i class="fas fa-rotate"></i></a></div></form>
        <div class="table-responsive">
            <table class="table table-hover align-middle">
                <thead class="table-light">
                    <tr>
                        <th>ID</th>
                        <th>Sản phẩm</th>
                        <th>Khách hàng</th>
                        <th>Đánh giá</th>
                        <th>Nhận xét</th>
                        <th>Ảnh</th>
                        <th>Trạng thái</th>
                        <th class="text-center">Thao tác</th>
                    </tr>
                </thead>
                <tbody>
                    <c:forEach var="r" items="${reviews}">
                        <tr>
                            <td>#${r.reviewId}</td>
                            <!-- SỬA: Dùng class product-name thay vì text-truncate -->
                            <td class="fw-bold product-name">${r.partName}</td>
                            <td><c:out value="${r.userName}"/></td>
                            <td class="text-warning">
                                <!-- Hiển thị số sao (hỗ trợ nửa sao) -->
                                <c:set var="rating" value="${r.qualityRating}" />
                                <c:forEach begin="1" end="5" var="i">
                                    <c:choose>
                                        <c:when test="${rating >= i}"><i class="fas fa-star"></i></c:when>
                                        <c:when test="${rating >= i - 0.5}"><i class="fas fa-star-half-alt"></i></c:when>
                                        <c:otherwise><i class="far fa-star"></i></c:otherwise>
                                    </c:choose>
                                </c:forEach>
                            </td>
                            <!-- SỬA: Bỏ title="${r.comment}" để không hiện mảng trắng -->
                            <td style="max-width: 250px;">
                                <div class="text-clamp-2"><c:out value="${r.comment}"/></div>
                            </td>
                            <td>
                                <c:if test="${not empty r.imageUrl}">
                                    <img src="${r.imageUrl}" alt="Review Image" class="img-thumbnail" style="max-height: 50px; cursor: pointer;" onclick="window.open(this.src)">
                                </c:if>
                            </td>
                            <td>
                                <c:choose>
                                    <c:when test="${r.status == 'VISIBLE'}"><span class="badge bg-success">Hiển thị</span></c:when>
                                    <c:otherwise><span class="badge bg-secondary">Đã ẩn</span></c:otherwise>
                                </c:choose>
                            </td>
                            <td class="text-center">
                                <div class="d-flex gap-2 justify-content-center">
                                    <!-- NÚT XEM CHI TIẾT (Mở Modal) -->
                                    <button type="button" class="btn btn-sm btn-outline-info" data-bs-toggle="modal" data-bs-target="#viewReviewModal-${r.reviewId}">
                                        <i class="fas fa-eye"></i> Xem
                                    </button>

                                    <!-- FORM ẨN/HIỆN -->
                                    <form action="${pageContext.request.contextPath}/admin/reviews" method="POST" class="m-0">
                                        <input type="hidden" name="action" value="toggleStatus">
                                        <input type="hidden" name="reviewId" value="${r.reviewId}">
                                        <input type="hidden" name="status" value="${r.status}">
                                        <c:choose>
                                            <c:when test="${r.status == 'VISIBLE'}">
                                                <button type="submit" class="btn btn-sm btn-outline-danger" onclick="return confirm('Bạn có chắc muốn ẩn đánh giá này?');">
                                                    <i class="fas fa-eye-slash"></i> Ẩn
                                                </button>
                                            </c:when>
                                            <c:otherwise>
                                                <button type="submit" class="btn btn-sm btn-outline-success" onclick="return confirm('Bạn có chắc muốn hiển thị lại đánh giá này?');">
                                                    <i class="fas fa-eye"></i> Hiện
                                                </button>
                                            </c:otherwise>
                                        </c:choose>
                                    </form>
                                </div>
                            </td>
                        </tr>

                </c:forEach>
                </tbody>
            </table>
        </div>
        <jsp:include page="/views/components/pagination.jsp"><jsp:param name="url" value="${paginationUrl}"/></jsp:include>
    </div>
</div>

<!-- MODAL XEM CHI TIẾT (đặt ngoài bảng để không phá cấu trúc <tbody>) -->
<c:forEach var="r" items="${reviews}">
                    <div class="modal fade" id="viewReviewModal-${r.reviewId}" tabindex="-1" aria-hidden="true">
                        <div class="modal-dialog modal-dialog-centered modal-lg">
                            <div class="modal-content border-0 shadow-lg rounded-4">
                                <div class="modal-header bg-white border-bottom border-primary border-3 rounded-top-4 py-3">
                                    <h5 class="modal-title fw-bold text-primary">
                                        <i class="fas fa-comment-dots me-2"></i>Chi tiết Đánh giá #${r.reviewId}
                                    </h5>
                                    <button type="button" class="btn-close" data-bs-dismiss="modal"></button>
                                </div>
                                <div class="modal-body p-4">
                                    <div class="row">
                                        <!-- Cột trái: Thông tin sản phẩm + khách hàng -->
                                        <div class="col-md-5 border-end">
                                            <p class="mb-2"><strong>Sản phẩm:</strong> <br> <span class="text-primary fw-bold"><c:out value="${r.partName}"/></span></p>
                                            <p class="mb-2"><strong>Khách hàng:</strong> <br> <c:out value="${r.userName}"/></p>
                                            <p class="mb-2"><strong>Ngày đánh giá:</strong> <br> <fmt:formatDate value="${r.createdAt}" pattern="dd/MM/yyyy HH:mm"/></p>
                                            <p class="mb-2"><strong>Trạng thái:</strong> 
                                                <c:choose>
                                                    <c:when test="${r.status == 'VISIBLE'}"><span class="badge bg-success">Hiển thị</span></c:when>
                                                    <c:otherwise><span class="badge bg-secondary">Đã ẩn</span></c:otherwise>
                                                </c:choose>
                                            </p>
                                        </div>

                                        <!-- Cột phải: Số sao + Nhận xét + Ảnh -->
                                        <div class="col-md-7">
                                            <p class="mb-2"><strong>Đánh giá chất lượng:</strong></p>
                                            <div class="text-warning fs-5 mb-3">
                                                <c:set var="rating" value="${r.qualityRating}" />
                                                <c:forEach begin="1" end="5" var="i">
                                                    <c:choose>
                                                        <c:when test="${rating >= i}"><i class="fas fa-star"></i></c:when>
                                                        <c:when test="${rating >= i - 0.5}"><i class="fas fa-star-half-alt"></i></c:when>
                                                        <c:otherwise><i class="far fa-star"></i></c:otherwise>
                                                    </c:choose>
                                                </c:forEach>
                                                <span class="text-dark ms-2">(${r.qualityRating} sao)</span>
                                            </div>

                                            <p class="mb-2"><strong>Nhận xét:</strong></p>
                                            <div class="bg-light p-3 rounded border mb-3" style="white-space: pre-wrap;"><c:out value="${r.comment}"/></div>

                                            <c:if test="${not empty r.imageUrl}">
                                                <p class="mb-2"><strong>Ảnh đính kèm:</strong></p>
                                                <img src="${r.imageUrl}" alt="Review Image" class="img-fluid rounded border" style="max-height: 200px;">
                                            </c:if>
                                        </div>
                                    </div>
                                </div>
                                <div class="modal-footer border-0 bg-light rounded-bottom-4 py-3">
                                    <button type="button" class="btn btn-outline-secondary px-4" data-bs-dismiss="modal">Đóng</button>
                                </div>
                            </div>
                        </div>
                    </div>
</c:forEach>
</c:if>

<c:if test="${reviewType == 'assembly' or reviewType == 'build'}">
<div class="card shadow-sm border-0 rounded-4">
    <div class="card-body p-4">
<form method="GET" action="${pageContext.request.contextPath}/admin/reviews" class="gz-filterbar gz-admin-filterbar mb-3"><input type="hidden" name="type" value="${reviewType}"><div class="gz-filter-field gz-filter-search"><label class="form-label small fw-semibold mb-1">Tìm kiếm</label><input class="form-control" type="search" name="keyword" value="<c:out value='${filterKeyword}'/>" placeholder="Mã, tên cấu hình/đơn lắp ráp, khách, nội dung..."></div><div class="gz-filter-field"><label class="form-label small fw-semibold mb-1">Từ ngày</label><input class="form-control" type="date" name="from" value="${filterFrom}"></div><div class="gz-filter-field"><label class="form-label small fw-semibold mb-1">Đến ngày</label><input class="form-control" type="date" name="to" value="${filterTo}"></div><div class="gz-filter-actions"><button class="btn btn-primary" type="submit"><i class="fas fa-filter me-1"></i>Lọc</button><a class="btn btn-outline-secondary" href="${pageContext.request.contextPath}/admin/reviews?type=${reviewType}" title="Làm mới"><i class="fas fa-rotate"></i></a></div></form>
        <h5 class="fw-bold mb-3">${reviewType == 'assembly' ? 'Đánh giá dịch vụ lắp ráp' : 'Đánh giá cấu hình PC đã lưu'}</h5>
        <div class="table-responsive">
            <table class="table table-hover align-middle">
                <thead class="table-light"><tr><th>Mã</th><th>Đối tượng</th><th>Khách hàng</th><th>Đánh giá</th><th>Nhận xét</th><th>Trạng thái</th></tr></thead>
                <tbody>
                    <c:forEach var="r" items="${supplementaryReviews}">
                        <tr>
                            <td>#<c:out value="${r.id}"/></td>
                            <td><c:out value="${r.title}"/></td>
                            <td><c:out value="${r.userName}"/></td>
                            <td class="text-warning text-nowrap"><c:forEach begin="1" end="5" var="i"><i class="fa${i <= r.rating ? 's' : 'r'} fa-star"></i></c:forEach> <span class="text-dark">(${r.rating}/5)</span></td>
                            <td style="white-space:pre-wrap;min-width:220px"><c:out value="${r.comment}"/></td>
                            <td><span class="badge bg-success">Đã gửi</span></td>
                        </tr>
                    </c:forEach>
                    <c:if test="${empty supplementaryReviews}"><tr><td colspan="6" class="text-center text-muted py-4">Chưa có đánh giá nào trong mục này.</td></tr></c:if>
                </tbody>
            </table>
        </div>
        <div class="small text-muted">Mục này hiện chỉ hiển thị đánh giá đã gửi; đánh giá sản phẩm vẫn được quản lý riêng ở tab đầu tiên.</div>
    </div>
</div>
</c:if>

<jsp:include page="/views/components/footer.jsp" />