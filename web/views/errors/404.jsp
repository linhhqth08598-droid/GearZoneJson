<%@page contentType="text/html" pageEncoding="UTF-8" isErrorPage="true"%>
<%@ taglib uri="jakarta.tags.core" prefix="c" %>
<c:set var="gzErrorCode" value="404" scope="request"/>
<c:set var="gzErrorTitle" value="Không tìm thấy trang" scope="request"/>
<c:set var="gzErrorMessage" value="Đường dẫn bạn truy cập không tồn tại, đã được thay đổi hoặc hiện không còn khả dụng. Hãy thử tìm lại nội dung từ trang chủ GearZone." scope="request"/>
<jsp:include page="/views/errors/error-template.jsp"/>
