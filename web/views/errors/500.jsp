<%@page contentType="text/html" pageEncoding="UTF-8" isErrorPage="true"%>
<%@ taglib uri="jakarta.tags.core" prefix="c" %>
<c:set var="gzErrorCode" value="500" scope="request"/>
<c:set var="gzErrorTitle" value="Đã xảy ra lỗi hệ thống" scope="request"/>
<c:set var="gzErrorMessage" value="Máy chủ gặp sự cố khi xử lý yêu cầu. Hệ thống đã ghi nhận lỗi kỹ thuật; vui lòng thử lại sau ít phút." scope="request"/>
<jsp:include page="/views/errors/error-template.jsp"/>
