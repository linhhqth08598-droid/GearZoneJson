<%@page contentType="text/html" pageEncoding="UTF-8" isErrorPage="true"%>
<%@ taglib uri="jakarta.tags.core" prefix="c" %>
<c:set var="gzErrorCode" value="404" scope="request"/>
<c:set var="gzErrorTitle" value="Không tìm thấy trang" scope="request"/>
<c:set var="gzErrorMessage" value="Đường dẫn bạn truy cập không tồn tại, đã được thay đổi hoặc hiện không còn khả dụng." scope="request"/>
<c:set var="gzErrorIcon" value="fa-solid fa-compass" scope="request"/>
<c:set var="gzErrorActionPath" value="/home" scope="request"/>
<c:set var="gzErrorActionLabel" value="Khám phá GearZone" scope="request"/>
<c:set var="gzErrorActionIcon" value="fa-solid fa-arrow-right" scope="request"/>
<jsp:include page="/views/errors/error-template.jsp"/>
