<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@ taglib uri="jakarta.tags.core" prefix="c" %>
<%@ taglib uri="jakarta.tags.fmt" prefix="fmt" %>
<%@ taglib uri="jakarta.tags.functions" prefix="fn" %>

<jsp:include page="/views/components/admin_header.jsp" />
<jsp:include page="/views/components/admin_sidebar.jsp" />

<div class="container-fluid">
    <div class="d-flex justify-content-between align-items-center flex-wrap gap-2 mb-3">
        <div>
            <h3 class="fw-bold mb-1"><i class="fas fa-clipboard-list text-primary me-2"></i>Quản lý cấu hình mẫu</h3>
            <p class="text-muted mb-0">Theo dõi các cấu hình PC mẫu đang được hiển thị cho khách hàng.</p>
        </div>
        <a class="btn btn-outline-secondary" href="${pageContext.request.contextPath}/build-presets" target="_blank" rel="noopener">
            <i class="fas fa-up-right-from-square me-1"></i>Xem trang khách
        </a>
    </div>

    <c:if test="${not empty sessionScope.message}">
        <div class="alert alert-success alert-dismissible fade show"><c:out value="${sessionScope.message}"/><button type="button" class="btn-close" data-bs-dismiss="alert"></button></div>
        <c:remove var="message" scope="session"/>
    </c:if>
    <c:if test="${not empty sessionScope.error}">
        <div class="alert alert-danger alert-dismissible fade show"><c:out value="${sessionScope.error}"/><button type="button" class="btn-close" data-bs-dismiss="alert"></button></div>
        <c:remove var="error" scope="session"/>
    </c:if>

    <div class="card border-0 shadow-sm rounded-4">
        <div class="card-header bg-white py-3 d-flex justify-content-between align-items-center">
            <strong>Cấu hình mẫu đang hoạt động</strong>
            <span class="badge bg-primary">${fn:length(presets)} cấu hình</span>
        </div>
        <div class="card-body p-0">
            <div class="table-responsive">
                <table class="table table-hover align-middle mb-0">
                    <thead class="table-light">
                        <tr><th>Mã / Tên cấu hình</th><th>Loại</th><th>Ngân sách</th><th>Tổng giá</th><th>Hiệu năng</th><th>Linh kiện</th><th class="text-end">Thao tác</th></tr>
                    </thead>
                    <tbody>
                        <c:forEach var="v" items="${presets}">
                            <tr>
                                <td><strong>#${v.row.buildId}</strong><div><c:out value="${v.row.name}"/></div></td>
                                <td><c:out value="${v.row.type}"/></td>
                                <td class="text-nowrap"><fmt:formatNumber value="${v.row.budget}" type="number" maxFractionDigits="0"/> ₫</td>
                                <td class="text-nowrap fw-semibold"><fmt:formatNumber value="${v.row.totalPrice}" type="number" maxFractionDigits="0"/> ₫</td>
                                <td>${v.row.performanceScore}</td>
                                <td>
                                    <div class="small">
                                        <c:forEach var="part" items="${v.parts}">
                                            <div><c:out value="${part.partName}"/> × ${part.quantity}</div>
                                        </c:forEach>
                                    </div>
                                </td>
                                <td class="text-end">
                                    <c:choose>
                                        <c:when test="${canManage}">
                                            <form method="POST" action="${pageContext.request.contextPath}/admin/pc-presets" onsubmit="return confirm('Ẩn cấu hình mẫu này khỏi trang khách?');">
                                                <input type="hidden" name="presetId" value="${v.row.buildId}">
                                                <button type="submit" class="btn btn-sm btn-outline-danger"><i class="fas fa-eye-slash me-1"></i>Ẩn mẫu</button>
                                            </form>
                                        </c:when>
                                        <c:otherwise><span class="text-muted small">Chỉ xem</span></c:otherwise>
                                    </c:choose>
                                </td>
                            </tr>
                        </c:forEach>
                        <c:if test="${empty presets}">
                            <tr><td colspan="7" class="text-center text-muted py-5">Hiện chưa có cấu hình mẫu hợp lệ. Hệ thống sẽ tạo mẫu khi có đủ linh kiện trong kho.</td></tr>
                        </c:if>
                    </tbody>
                </table>
            </div>
        </div>
    </div>
</div>

<jsp:include page="/views/components/footer.jsp" />
