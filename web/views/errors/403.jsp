<%@page contentType="text/html" pageEncoding="UTF-8" isErrorPage="true"%>
<%@ taglib uri="jakarta.tags.core" prefix="c" %>
<c:set var="gzErrorCode" value="403" scope="request"/>
<c:set var="gzErrorTitle" value="Không có quyền truy cập" scope="request"/>
<c:set var="gzErrorMessage" value="Tài khoản của bạn chưa được cấp quyền sử dụng chức năng này." scope="request"/>
<c:set var="gzErrorIcon" value="fa-solid fa-shield-halved" scope="request"/>
<c:set var="gzErrorActionPath" value="/home" scope="request"/>
<c:set var="gzErrorActionLabel" value="Về trang chủ" scope="request"/>
<c:set var="gzErrorActionIcon" value="fa-solid fa-house" scope="request"/>
<jsp:include page="/views/errors/error-template.jsp"/>
