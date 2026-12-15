<%@page contentType="text/html" pageEncoding="UTF-8" isErrorPage="true"%>
<%@ taglib uri="jakarta.tags.core" prefix="c" %>
<c:set var="gzErrorCode" value="503" scope="request"/>
<c:set var="gzErrorTitle" value="Dịch vụ tạm thời gián đoạn" scope="request"/>
<c:set var="gzErrorMessage" value="GearZone đang bận hoặc bảo trì trong thời gian ngắn. Vui lòng thử lại sau ít phút." scope="request"/>
<c:set var="gzErrorIcon" value="fa-solid fa-screwdriver-wrench" scope="request"/>
<c:set var="gzErrorActionPath" value="/home" scope="request"/>
<c:set var="gzErrorActionLabel" value="Thử lại sau" scope="request"/>
<c:set var="gzErrorActionIcon" value="fa-solid fa-rotate" scope="request"/>
<jsp:include page="/views/errors/error-template.jsp"/>
