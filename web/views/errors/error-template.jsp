<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@ taglib uri="jakarta.tags.core" prefix="c" %>
<!DOCTYPE html>
<html lang="vi">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <meta name="robots" content="noindex, nofollow">
    <title><c:out value="${requestScope.gzErrorCode}"/> - <c:out value="${requestScope.gzErrorTitle}"/> | GearZone</title>
    <link href="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/css/bootstrap.min.css" rel="stylesheet">
    <link href="https://cdnjs.cloudflare.com/ajax/libs/font-awesome/6.5.2/css/all.min.css" rel="stylesheet">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/views/components/css/style.css?v=20261215-error-brand2">
</head>
<body class="gz-error-body">
    <main class="gz-error-shell" aria-labelledby="gzErrorHeading">
        <section class="gz-error-card">
            <a class="gz-error-brand" href="${pageContext.request.contextPath}/home" aria-label="GearZone - Trang chủ">
                <img src="${pageContext.request.contextPath}/views/components/image/GearZone.png" alt="" aria-hidden="true">
                <span>GEAR</span><strong>ZONE</strong>
            </a>
            <div class="gz-error-art" aria-hidden="true">
                <i class="${requestScope.gzErrorIcon}"></i>
            </div>
            <div class="gz-error-code"><c:out value="${requestScope.gzErrorCode}"/></div>
            <span class="gz-error-eyebrow">GEARZONE SYSTEM MESSAGE</span>
            <h1 id="gzErrorHeading"><c:out value="${requestScope.gzErrorTitle}"/></h1>
            <p class="gz-error-description">
                <c:choose>
                    <c:when test="${not empty requestScope.gearZone403Message and requestScope.gzErrorCode eq '403'}">
                        <c:out value="${requestScope.gearZone403Message}"/>
                    </c:when>
                    <c:otherwise>
                        <c:out value="${requestScope.gzErrorMessage}"/>
                    </c:otherwise>
                </c:choose>
            </p>
            <div class="gz-error-actions">
                <a class="btn gz-error-primary" href="${pageContext.request.contextPath}${requestScope.gzErrorActionPath}">
                    <i class="${requestScope.gzErrorActionIcon}" aria-hidden="true"></i>
                    <c:out value="${requestScope.gzErrorActionLabel}"/>
                </a>
                <a class="btn gz-error-secondary" href="${pageContext.request.contextPath}/home">
                    <i class="fa-solid fa-house" aria-hidden="true"></i> Trang chủ
                </a>
            </div>
            <div class="gz-error-footnote">
                <span>GEARZONE</span><span>·</span><span>Chuyên linh kiện PC &amp; Phụ kiện Gaming</span>
            </div>
        </section>
    </main>
</body>
</html>
