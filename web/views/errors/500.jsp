<%@page contentType="text/html" pageEncoding="UTF-8" isErrorPage="true"%>
<%@ taglib uri="jakarta.tags.core" prefix="c" %>
<c:set var="gzErrorCode" value="500" scope="request"/>
<c:set var="gzErrorTitle" value="Đã xảy ra lỗi hệ thống" scope="request"/>
<c:set var="gzErrorMessage" value="Hệ thống gặp sự cố khi xử lý yêu cầu. Dữ liệu kỹ thuật đã được giữ trong nhật ký máy chủ; vui lòng thử lại sau." scope="request"/>
<c:set var="gzErrorIcon" value="fa-solid fa-triangle-exclamation" scope="request"/>
<c:set var="gzErrorActionPath" value="/home" scope="request"/>
<c:set var="gzErrorActionLabel" value="Về trang chủ" scope="request"/>
<c:set var="gzErrorActionIcon" value="fa-solid fa-house" scope="request"/>
<jsp:include page="/views/errors/error-template.jsp"/>
