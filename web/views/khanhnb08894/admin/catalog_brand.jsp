<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@ taglib uri="jakarta.tags.core" prefix="c" %>

<jsp:include page="/views/components/admin_header.jsp" />
<jsp:include page="/views/components/admin_sidebar.jsp" />

<div class="gz-admin-head d-flex justify-content-between flex-wrap flex-md-nowrap align-items-center pt-3 pb-2 mb-3 border-bottom">
    <div>
        <h1 class="gz-admin-title h2 mb-3"><i class="fas fa-trademark me-2"></i>Quản lý Thương hiệu</h1>
        <ul class="nav nav-tabs">
            <li class="nav-item">
                <a class="nav-link ${param.type == 'brand' || empty param.type ? 'active fw-bold' : ''}"
                   href="${pageContext.request.contextPath}/admin/catalog?type=brand">
                    <i class="fas fa-trademark me-1"></i> Thương hiệu
                </a>
            </li>
            <li class="nav-item">
                <a class="nav-link ${param.type == 'category' ? 'active fw-bold' : ''}"
                   href="${pageContext.request.contextPath}/admin/catalog?type=category">
                    <i class="fas fa-list-alt me-1"></i> Danh mục
                </a>
            </li>
        </ul>
    </div>
    <div class="d-flex flex-wrap gap-2 align-items-center"><c:if test="${canManageCatalog}"><button class="btn btn-primary" data-bs-toggle="modal" data-bs-target="#addBrandModal"><i class="fas fa-plus me-1"></i> Thêm thương hiệu</button></c:if></div>
</div>


<div class="card shadow-sm border-0 rounded-4 mt-3"><div class="card-header bg-white py-3 d-flex justify-content-between align-items-center"><strong><i class="fas fa-trademark text-primary me-2"></i>Danh sách thương hiệu (Brand)</strong><span class="small text-muted">Quản lý tên, logo và quốc gia</span></div><div class="card-body p-0"><div class="table-responsive"><table class="table table-hover align-middle mb-0"><thead class="table-light"><tr><th style="width:7%">ID</th><th style="width:14%">Logo</th><th style="width:29%">Tên thương hiệu</th><th style="width:18%">Quốc gia</th><th style="width:13%">Trạng thái</th><c:if test="${canManageCatalog}"><th style="width:19%" class="text-center gz-action-column">Thao tác</th></c:if></tr></thead><tbody><c:forEach var="brand" items="${brands}"><tr><td>#${brand.brandId}</td><td><span class="gz-logo-frame"><c:if test="${not empty brand.logoUrl}"><img src="<c:out value='${brand.logoUrl}'/>" alt="Logo"></c:if></span></td><td class="fw-semibold"><c:out value="${brand.brandName}"/></td><td><c:out value="${brand.country}"/></td><td><c:choose><c:when test="${brand.status == 'ACTIVE'}"><span class="badge bg-success">Đang hoạt động</span></c:when><c:otherwise><span class="badge bg-secondary">Đã ẩn</span></c:otherwise></c:choose></td><c:if test="${canManageCatalog}"><td class="text-center text-nowrap"><c:if test="${canManageCatalog}"><button type="button" class="btn btn-sm btn-outline-primary" data-bs-toggle="modal" data-bs-target="#editBrandModal-${brand.brandId}"><i class="fas fa-edit me-1"></i>Sửa</button></c:if><c:if test="${brand.status == 'ACTIVE'}"><c:if test="${canManageCatalog}"><form action="${pageContext.request.contextPath}/admin/catalog" method="POST" class="d-inline m-0" onsubmit="return confirm(&quot;Ẩn thương hiệu này?&quot;)"><input type="hidden" name="action" value="deleteBrand"><input type="hidden" name="brandId" value="${brand.brandId}"><button type="submit" class="btn btn-sm btn-outline-danger"><i class="fas fa-eye-slash me-1"></i>Ẩn</button></form></c:if></c:if></td></c:if></tr></c:forEach><c:if test="${empty brands}"><tr><td colspan="${canManageCatalog ? 6 : 5}" class="text-center text-muted py-4">Chưa có thương hiệu.</td></tr></c:if></tbody></table></div></div></div>
<div class="card shadow-sm border-0 rounded-4 mt-4">
    <div class="card-body p-4">
        <h5 class="fw-bold mb-2"><i class="fas fa-layer-group text-primary me-2"></i>Dòng sản phẩm (Product Series)</h5>
        <c:if test="${canManageCatalog}"><form action="${pageContext.request.contextPath}/admin/catalog" method="POST" class="row g-3 align-items-end mb-4">
            <input type="hidden" name="action" value="saveSeries">
            <div class="col-md-5">
                <label class="form-label fw-semibold">Thương hiệu</label>
                <select name="brandId" class="form-select" required>
                    <option value="">-- Chọn thương hiệu --</option>
                    <c:forEach var="b" items="${brands}">
                        <option value="${b.brandId}"><c:out value="${b.brandName}"/></option>
                    </c:forEach>
                </select>
            </div>
            <div class="col-md-5">
                <label class="form-label fw-semibold">Tên dòng sản phẩm</label>
                <input type="text" name="seriesName" class="form-control" maxlength="100" required placeholder="VD: ROG Strix, TUF Gaming, ProArt...">
            </div>
            <div class="col-md-2">
                <button type="submit" class="btn btn-primary w-100"><i class="fas fa-plus me-1"></i> Thêm</button>
            </div>
        </form></c:if>
        <div class="table-responsive">
            <table class="table table-sm table-hover align-middle mb-0">
                <thead class="table-light">
                    <tr>
                        <th>ID</th>
                        <th>Thương hiệu</th>
                        <th>Tên dòng sản phẩm</th>
                        <th>Trạng thái</th>
                        <c:if test="${canManageCatalog}"><th class="text-end gz-action-column">Thao tác</th></c:if>
                    </tr>
                </thead>
                <tbody>
                    <c:forEach var="s" items="${seriesList}">
                        <tr>
                            <td>#${s.seriesId}</td>
                            <td>
                                <c:choose>
                                    <c:when test="${not empty s.brandName}"><c:out value="${s.brandName}"/></c:when>
                                    <c:otherwise>Thương hiệu #${s.brandId}</c:otherwise>
                                </c:choose>
                            </td>
                            <td class="fw-semibold"><c:out value="${s.seriesName}"/></td>
                            <td><span class="badge ${s.status == 'ACTIVE' ? 'bg-success' : 'bg-secondary'}"><c:out value="${s.status}"/></span></td>
                            <c:if test="${canManageCatalog}"><td class="text-end">
                                <c:if test="${canManageCatalog}"><button type="button" class="btn btn-sm btn-outline-primary"
                                        data-bs-toggle="modal" data-bs-target="#editSeriesModal"
                                        data-series-id="${s.seriesId}" data-brand-id="${s.brandId}"
                                        data-series-name="<c:out value='${s.seriesName}'/>">
                                    <i class="fas fa-edit me-1"></i>Sửa
                                </button></c:if>
                            </td></c:if>
                        </tr>
                    </c:forEach>
                </tbody>
            </table>
        </div>
    </div>
</div>

<!-- Modal sửa dòng sản phẩm -->
<c:if test="${canManageCatalog}"><div class="modal fade" id="editSeriesModal" tabindex="-1" aria-hidden="true">
    <c:if test="${canManageCatalog}"><div class="modal-dialog modal-dialog-centered"><c:if test="${canManageCatalog}"><div class="modal-content border-0 shadow rounded-4">
        <c:if test="${canManageCatalog}"><form action="${pageContext.request.contextPath}/admin/catalog" method="POST">
            <input type="hidden" name="action" value="saveSeries"><input type="hidden" name="seriesId" id="editSeriesId">
            <c:if test="${canManageCatalog}"><div class="modal-header"><h5 class="modal-title fw-bold">Sửa dòng sản phẩm</h5><button type="button" class="btn-close" data-bs-dismiss="modal"></button></div></c:if>
            <c:if test="${canManageCatalog}"><div class="modal-body">
                <label class="form-label">Thương hiệu</label>
                <select name="brandId" id="editSeriesBrand" class="form-select mb-3" required><c:forEach var="b" items="${brands}"><option value="${b.brandId}"><c:out value="${b.brandName}"/></option></c:forEach></select>
                <label class="form-label">Tên dòng sản phẩm</label><input type="text" name="seriesName" id="editSeriesName" class="form-control" maxlength="100" required>
            </div></c:if>
            <c:if test="${canManageCatalog}"><div class="modal-footer"><button type="button" class="btn btn-light" data-bs-dismiss="modal">Hủy</button><button type="submit" class="btn btn-primary">Lưu thay đổi</button></div></c:if>
        </form></c:if>
    </div></c:if></div></c:if>
</div></c:if>
<script>
document.getElementById('editSeriesModal').addEventListener('show.bs.modal', function (event) {
    var button = event.relatedTarget;
    document.getElementById('editSeriesId').value = button.getAttribute('data-series-id');
    document.getElementById('editSeriesBrand').value = button.getAttribute('data-brand-id');
    document.getElementById('editSeriesName').value = button.getAttribute('data-series-name');
});
</script>

<!-- Modal Thêm mới Brand -->
<c:if test="${canManageCatalog}"><div class="modal fade" id="addBrandModal" tabindex="-1" aria-hidden="true">
    <c:if test="${canManageCatalog}"><div class="modal-dialog modal-dialog-centered">
        <c:if test="${canManageCatalog}"><div class="modal-content border-0 shadow-lg rounded-4">
            <c:if test="${canManageCatalog}"><form action="${pageContext.request.contextPath}/admin/catalog" method="POST" enctype="multipart/form-data">
                <input type="hidden" name="action" value="saveBrand">
                <input type="hidden" name="brandId" value="0">
                <c:if test="${canManageCatalog}"><div class="modal-header bg-white border-bottom border-primary border-3 rounded-top-4 py-3">
                    <h5 class="modal-title fw-bold text-primary"><i class="fas fa-plus-circle me-2"></i>Thêm Thương hiệu mới</h5>
                    <button type="button" class="btn-close" data-bs-dismiss="modal"></button>
                </div></c:if>
                <c:if test="${canManageCatalog}"><div class="modal-body p-4">
                    <div class="mb-4">
                        <label class="form-label fw-semibold text-dark">Tên thương hiệu</label>
                        <div class="input-group">
                            <span class="input-group-text"><i class="fas fa-tag"></i></span>
                            <input type="text" name="brandName" class="form-control" required placeholder="VD: Asus, MSI...">
                        </div>
                    </div>
                    <div class="mb-4">
                        <label class="form-label fw-semibold text-dark">Quốc gia</label>
                        <div class="input-group">
                            <span class="input-group-text"><i class="fas fa-globe"></i></span>
                            <input type="text" name="country" class="form-control" placeholder="VD: Đài Loan, Mỹ...">
                        </div>
                    </div>
                    <div class="mb-4">
                        <label class="form-label fw-semibold text-dark">Logo URL</label>
                        <div class="input-group">
                            <span class="input-group-text"><i class="fas fa-link"></i></span>
                            <input type="text" name="logoUrl" class="form-control" placeholder="https://...">
                            <input type="file" name="logoFile" class="form-control mt-2" accept="image/jpeg,image/png,image/webp,image/gif">
                        </div>
                    </div>
                </div></c:if>
                <c:if test="${canManageCatalog}"><div class="modal-footer border-0 bg-light rounded-bottom-4 py-3">
                    <button type="button" class="btn btn-outline-secondary px-4" data-bs-dismiss="modal">Hủy</button>
                    <button type="submit" class="btn btn-primary px-4"><i class="fas fa-plus me-1"></i> Thêm mới</button>
                </div></c:if>
            </form></c:if>
        </div></c:if>
    </div></c:if>
</div></c:if>


<!-- Các modal đặt ngoài bảng (đặt trong <tbody> là HTML sai cấu trúc) -->
<c:forEach var="brand" items="${brands}">
<c:if test="${canManageCatalog}"><div class="modal fade" id="editBrandModal-${brand.brandId}" tabindex="-1" aria-hidden="true">
                            <c:if test="${canManageCatalog}"><div class="modal-dialog modal-dialog-centered">
                                <c:if test="${canManageCatalog}"><div class="modal-content border-0 shadow-lg rounded-4">
                                    <c:if test="${canManageCatalog}"><form action="${pageContext.request.contextPath}/admin/catalog" method="POST" enctype="multipart/form-data">
                                        <input type="hidden" name="action" value="saveBrand">
                                        <input type="hidden" name="brandId" value="${brand.brandId}">
                                        <c:if test="${canManageCatalog}"><div class="modal-header bg-white border-bottom border-primary border-3 rounded-top-4 py-3">
                                            <h5 class="modal-title fw-bold text-primary"><i class="fas fa-edit me-2"></i>Sửa Thương hiệu #${brand.brandId}</h5>
                                            <button type="button" class="btn-close" data-bs-dismiss="modal"></button>
                                        </div></c:if>
                                        <c:if test="${canManageCatalog}"><div class="modal-body p-4">
                                            <div class="mb-4">
                                                <label class="form-label fw-semibold text-dark">Tên thương hiệu</label>
                                                <div class="input-group">
                                                    <span class="input-group-text"><i class="fas fa-tag"></i></span>
                                                    <input type="text" name="brandName" class="form-control" value="${brand.brandName}" required>
                                                </div>
                                            </div>
                                            <div class="mb-4">
                                                <label class="form-label fw-semibold text-dark">Quốc gia</label>
                                                <div class="input-group">
                                                    <span class="input-group-text"><i class="fas fa-globe"></i></span>
                                                    <input type="text" name="country" class="form-control" value="${brand.country}">
                                                </div>
                                            </div>
                                            <div class="mb-4">
                                                <label class="form-label fw-semibold text-dark">Logo URL</label>
                                                <div class="input-group">
                                                    <span class="input-group-text"><i class="fas fa-link"></i></span>
                                                    <input type="text" name="logoUrl" class="form-control" value="${brand.logoUrl}">
                                                    <input type="file" name="logoFile" class="form-control mt-2" accept="image/jpeg,image/png,image/webp,image/gif">
                                                </div>
                                            </div>
                                        </div></c:if>
                                        <c:if test="${canManageCatalog}"><div class="modal-footer border-0 bg-light rounded-bottom-4 py-3">
                                            <button type="button" class="btn btn-outline-secondary px-4" data-bs-dismiss="modal">Hủy</button>
                                            <button type="submit" class="btn btn-primary px-4"><i class="fas fa-save me-1"></i> Lưu thay đổi</button>
                                        </div></c:if>
                                    </form></c:if>
                                </div></c:if>
                            </div></c:if>
                        </div></c:if>
</c:forEach>

<jsp:include page="/views/components/footer.jsp" />
