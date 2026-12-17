<%@page contentType="text/html" pageEncoding="UTF-8" isErrorPage="true"%>
<%@ taglib uri="jakarta.tags.core" prefix="c" %>
<c:set var="gzErrorCode" value="403" scope="request"/>
<c:set var="gzErrorTitle" value="Không có quyền truy cập" scope="request"/>
<c:set var="gzErrorMessage" value="Tài khoản của bạn chưa được cấp quyền sử dụng chức năng này. Nếu bạn cho rằng đây là nhầm lẫn, hãy liên hệ bộ phận hỗ trợ GearZone." scope="request"/>
<jsp:include page="/views/errors/error-template.jsp"/>
