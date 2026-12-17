<%@page contentType="text/html" pageEncoding="UTF-8" isErrorPage="true"%>
<%@ taglib uri="jakarta.tags.core" prefix="c" %>
<c:set var="gzErrorCode" value="401" scope="request"/>
<c:set var="gzErrorTitle" value="Bạn cần đăng nhập" scope="request"/>
<c:set var="gzErrorMessage" value="Phiên truy cập chưa được xác thực hoặc đã hết hạn. Vui lòng đăng nhập để tiếp tục." scope="request"/>
<jsp:include page="/views/errors/error-template.jsp"/>
