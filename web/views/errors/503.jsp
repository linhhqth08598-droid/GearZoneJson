<%@page contentType="text/html" pageEncoding="UTF-8" isErrorPage="true"%>
<%@ taglib uri="jakarta.tags.core" prefix="c" %>
<c:set var="gzErrorCode" value="503" scope="request"/>
<c:set var="gzErrorTitle" value="GearZone đang bảo trì" scope="request"/>
<c:set var="gzErrorMessage" value="Hệ thống hiện đang được bảo trì hoặc tạm thời quá tải. Dữ liệu của bạn vẫn an toàn; vui lòng quay lại sau ít phút." scope="request"/>
<jsp:include page="/views/errors/error-template.jsp"/>
