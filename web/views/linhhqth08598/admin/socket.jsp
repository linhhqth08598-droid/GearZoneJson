<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@ taglib uri="jakarta.tags.core" prefix="c" %>

<jsp:include page="/views/components/admin_header.jsp" />
<jsp:include page="/views/components/admin_sidebar.jsp" />

<div class="gz-admin-head d-flex justify-content-between flex-wrap flex-md-nowrap align-items-center pt-3 pb-2 mb-3 border-bottom">
    <h1 class="gz-admin-title h2"><i class="fas fa-microchip me-2"></i>Quản lý Socket CPU</h1>
    <c:if test="${canManageCatalog}"><button class="btn btn-primary" data-bs-toggle="modal" data-bs-target="#addSocketModal">
        <i class="fas fa-plus me-1"></i> Thêm Socket
    </button></c:if>
</div>

<!-- Thông báo -->
<c:if test="${not empty sessionScope.message}">
    <div class="alert alert-success alert-dismissible fade show">
        <i class="fas fa-check-circle me-1"></i> ${sessionScope.message}
        <button type="button" class="btn-close" data-bs-dismiss="alert"></button>
    </div>
    <c:remove var="message" scope="session"/>
</c:if>
<c:if test="${not empty sessionScope.error}">
    <div class="alert alert-danger alert-dismissible fade show">
        <i class="fas fa-exclamation-circle me-1"></i> ${sessionScope.error}
        <button type="button" class="btn-close" data-bs-dismiss="alert"></button>
    </div>
    <c:remove var="error" scope="session"/>
</c:if>

<div class="card shadow-sm border-0 rounded-4">
    <div class="card-body p-4">
        <div class="table-responsive">
            <table class="table table-hover align-middle">
                <thead class="table-light">
                    <tr>
                        <th>ID</th>
                        <th>Tên Socket</th>
                        <th>Trạng thái</th>
                        <c:if test="${canManageCatalog}"><th class="text-center gz-action-column">Thao tác</th></c:if>
                    </tr>
                </thead>
                <tbody>
                    <c:forEach var="s" items="${sockets}">
                        <tr>
                            <td>#${s.socketId}</td>
                            <td class="fw-bold">${s.socketName}</td>
                            <td>
                                <c:choose>
                                    <c:when test="${s.status == 'ACTIVE'}"><span class="badge bg-success">Hoạt động</span></c:when>
                                    <c:otherwise><span class="badge bg-danger">Đã ẩn</span></c:otherwise>
                                </c:choose>
                            </td>
                            <c:if test="${canManageCatalog}"><td class="text-center">
                                <div class="d-flex justify-content-center align-items-center gap-2">
                                    <c:if test="${canManageCatalog}"><button class="btn btn-sm btn-outline-primary" data-bs-toggle="modal" data-bs-target="#editSocketModal-${s.socketId}">
                                        <i class="fas fa-edit"></i> Sửa
                                    </button></c:if>
                                    <c:if test="${canManageCatalog}"><form action="${pageContext.request.contextPath}/admin/socket" method="POST" class="m-0">
                                        <input type="hidden" name="action" value="deleteSocket">
                                        <input type="hidden" name="socketId" value="${s.socketId}">
                                        <button type="submit" class="btn btn-sm btn-outline-danger" onclick="return confirm('Bạn có chắc muốn ẩn Socket này?');">
                                            <i class="fas fa-eye-slash"></i> Ẩn
                                        </button>
                                    </form></c:if>
                                </div>
                            </td></c:if>
                        </tr>

                        <!-- Modal Sửa Socket -->
                        
                    </c:forEach>
                </tbody>
            </table>
        </div>
    </div>
</div>

<!-- Modal Thêm mới Socket -->
<c:if test="${canManageCatalog}"><div class="modal fade" id="addSocketModal" tabindex="-1" aria-hidden="true">
    <c:if test="${canManageCatalog}"><div class="modal-dialog modal-dialog-centered">
        <c:if test="${canManageCatalog}"><div class="modal-content border-0 shadow-lg rounded-4">
            <c:if test="${canManageCatalog}"><form action="${pageContext.request.contextPath}/admin/socket" method="POST">
                <input type="hidden" name="action" value="saveSocket">
                <input type="hidden" name="socketId" value="0">
                <c:if test="${canManageCatalog}"><div class="modal-header bg-white border-bottom border-primary border-3 rounded-top-4 py-3">
                    <h5 class="modal-title fw-bold text-primary"><i class="fas fa-plus-circle me-2"></i>Thêm Socket mới</h5>
                    <button type="button" class="btn-close" data-bs-dismiss="modal"></button>
                </div></c:if>
                <c:if test="${canManageCatalog}"><div class="modal-body p-4">
                    <div class="mb-4">
                        <label class="form-label fw-semibold text-dark">Tên Socket</label>
                        <div class="input-group">
                            <span class="input-group-text"><i class="fas fa-microchip"></i></span>
                            <input type="text" name="socketName" class="form-control" required placeholder="VD: LGA 1700, AM4, AM5...">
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
<c:forEach var="s" items="${sockets}">
<c:if test="${canManageCatalog}"><div class="modal fade" id="editSocketModal-${s.socketId}" tabindex="-1" aria-hidden="true">
                            <c:if test="${canManageCatalog}"><div class="modal-dialog modal-dialog-centered">
                                <c:if test="${canManageCatalog}"><div class="modal-content border-0 shadow-lg rounded-4">
                                    <c:if test="${canManageCatalog}"><form action="${pageContext.request.contextPath}/admin/socket" method="POST">
                                        <input type="hidden" name="action" value="saveSocket">
                                        <input type="hidden" name="socketId" value="${s.socketId}">
                                        <c:if test="${canManageCatalog}"><div class="modal-header bg-white border-bottom border-primary border-3 rounded-top-4 py-3">
                                            <h5 class="modal-title fw-bold text-primary"><i class="fas fa-edit me-2"></i>Sửa Socket #${s.socketId}</h5>
                                            <button type="button" class="btn-close" data-bs-dismiss="modal"></button>
                                        </div></c:if>
                                        <c:if test="${canManageCatalog}"><div class="modal-body p-4">
                                            <div class="mb-4">
                                                <label class="form-label fw-semibold text-dark">Tên Socket</label>
                                                <div class="input-group">
                                                    <span class="input-group-text"><i class="fas fa-microchip"></i></span>
                                                    <input type="text" name="socketName" class="form-control" value="${s.socketName}" required>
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