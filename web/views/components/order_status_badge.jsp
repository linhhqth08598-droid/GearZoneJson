<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@ taglib uri="jakarta.tags.core" prefix="c" %>
<%-- Dùng: <jsp:include page="/views/components/order_status_badge.jsp"><jsp:param name="status" value="${o.status}"/></jsp:include> --%>
<c:choose>
    <c:when test="${param.status == 'PENDING_PAYMENT'}"><span class="badge bg-warning text-dark">Chờ thanh toán</span></c:when>
    <c:when test="${param.status == 'PENDING_OTP'}"><span class="badge bg-warning text-dark">Chờ xác nhận OTP</span></c:when>
    <c:when test="${param.status == 'PENDING'}"><span class="badge bg-warning text-dark">Chờ xử lý</span></c:when>
    <c:when test="${param.status == 'CONFIRMED'}"><span class="badge bg-warning text-dark">Chờ xác nhận</span></c:when>
    <c:when test="${param.status == 'ASSEMBLING'}"><span class="badge bg-secondary">Đang chuẩn bị hàng</span></c:when>
    <c:when test="${param.status == 'SHIPPING'}"><span class="badge bg-primary">Đang giao</span></c:when>
    <c:when test="${param.status == 'DELIVERED'}"><span class="badge bg-warning text-dark">Đã giao - chờ xác nhận nhận hàng</span></c:when>
    <c:when test="${param.status == 'COMPLETED'}"><span class="badge bg-success">Đã nhận hàng</span></c:when>
    <c:when test="${param.status == 'DELIVERY_FAILED'}"><span class="badge bg-danger">Giao thất bại / Hoàn hàng</span></c:when>
    <c:when test="${param.status == 'CANCELLED'}"><span class="badge bg-danger">Đã hủy</span></c:when>
    <c:otherwise><span class="badge bg-secondary"><c:out value="${param.status}"/></span></c:otherwise>
</c:choose>
