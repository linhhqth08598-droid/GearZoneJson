<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@taglib uri="jakarta.tags.core" prefix="c"%>
<%@taglib uri="jakarta.tags.fmt" prefix="fmt"%>
<jsp:include page="/views/components/header.jsp"/>
<jsp:include page="/views/components/sidebar.jsp"/>
<div class="gz-page-frame gz-page-auto">

<div class="container py-4" style="max-width: 960px;">
    <div class="card shadow-sm border-0">
        <div class="card-body p-4">
            <div class="d-flex align-items-center justify-content-between flex-wrap gap-2 mb-3 gz-page-header">
                <h2 class="gz-page-title fw-bold text-success mb-0">
                    <i class="fas fa-check-circle me-2"></i>Đặt hàng / Thao tác thành công
                </h2>
                <a href="${pageContext.request.contextPath}/home" class="btn btn-outline-secondary btn-sm">
                    <i class="fas fa-home me-1"></i>Trang chủ
                </a>
            </div>

            <c:choose>
                <c:when test="${not empty sessionScope.message}">
                    <div class="alert alert-success">
                        <c:out value="${sessionScope.message}"/>
                    </div>
                    <c:remove var="message" scope="session"/>
                </c:when>
                <c:otherwise>
                    <p class="text-muted mb-3">Yêu cầu của bạn tại <strong>GearZone</strong> đã được ghi nhận.</p>
                </c:otherwise>
            </c:choose>

            <div class="d-flex flex-wrap gap-2 mt-3">
                <c:if test="${not empty param.orderId}">
                    <a href="${pageContext.request.contextPath}/order?id=${param.orderId}" class="btn btn-primary">
                        <i class="fas fa-receipt me-1"></i>Xem chi tiết đơn hàng
                    </a>
                </c:if>
                <a href="${pageContext.request.contextPath}/user/order-history" class="btn btn-outline-primary">
                    <i class="fas fa-history me-1"></i>Lịch sử đơn hàng
                </a>
                <a href="${pageContext.request.contextPath}/product" class="btn btn-outline-success">
                    <i class="fas fa-microchip me-1"></i>Tiếp tục mua linh kiện
                </a>
            </div>
        </div>
    </div>
</div>

</div><%-- /gz-page-frame --%>
<jsp:include page="/views/components/footer.jsp"/>
