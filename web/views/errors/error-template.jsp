<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@ taglib uri="jakarta.tags.core" prefix="c" %>
<!DOCTYPE html>
<html lang="vi">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <meta name="robots" content="noindex, nofollow">
    <meta name="theme-color" content="#f8fafc">
    <title><c:out value="${requestScope.gzErrorCode}"/> - <c:out value="${requestScope.gzErrorTitle}"/> | GearZone</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/views/components/css/style.css?v=20261217-real-logo2">
    <link rel="stylesheet" href="https://cdnjs.cloudflare.com/ajax/libs/font-awesome/6.5.2/css/all.min.css">
</head>
<body class="gz-error-body">
<main class="gz-error-shell" aria-labelledby="gzErrorHeading">
    <section class="gz-error-card">
        <a class="gz-error-brand" href="${pageContext.request.contextPath}/home" aria-label="GearZone - Trang chủ">
            <img src="${pageContext.request.contextPath}/views/components/image/GearZone.png" alt="GEARZONE" class="gz-error-brand-logo">
            <span>GEARZONE</span>
            <small>PC COMPONENTS &amp; GAMING</small>
        </a>
        <div class="gz-error-visual gz-error-visual-${requestScope.gzErrorCode}" aria-hidden="true">
            <div class="gz-error-orbit gz-error-orbit-one"></div><div class="gz-error-orbit gz-error-orbit-two"></div>
            <c:choose>
                <c:when test="${requestScope.gzErrorCode eq '401'}">
                    <svg viewBox="0 0 220 170" role="img" xmlns="http://www.w3.org/2000/svg"><path d="M110 20 169 43v39c0 35-24 57-59 73C75 139 51 117 51 82V43z" fill="#fff1f2" stroke="#fb7185" stroke-width="3"/><rect x="78" y="76" width="64" height="49" rx="9" fill="#ff4757"/><path d="M91 76V61a19 19 0 0 1 38 0v15" fill="none" stroke="#e11d48" stroke-width="8" stroke-linecap="round"/><circle cx="110" cy="98" r="5" fill="#fff"/><path d="M110 103v9" stroke="#fff" stroke-width="4" stroke-linecap="round"/><circle cx="169" cy="38" r="8" fill="#2563eb"/><path d="m165 38 3 3 6-7" fill="none" stroke="#fff" stroke-width="2" stroke-linecap="round"/></svg>
                </c:when>
                <c:when test="${requestScope.gzErrorCode eq '403'}">
                    <svg viewBox="0 0 220 170" xmlns="http://www.w3.org/2000/svg"><path d="M110 18 169 42v40c0 34-25 58-59 74-34-16-59-40-59-74V42z" fill="#eff6ff" stroke="#60a5fa" stroke-width="3"/><path d="M110 42 148 57v25c0 23-15 41-38 53-23-12-38-30-38-53V57z" fill="#2563eb"/><path d="M110 60v38" stroke="#fff" stroke-width="8" stroke-linecap="round"/><circle cx="110" cy="112" r="5" fill="#fff"/><path d="m45 42-10-10m150 10 10-10" stroke="#93c5fd" stroke-width="4" stroke-linecap="round"/></svg>
                </c:when>
                <c:when test="${requestScope.gzErrorCode eq '404'}">
                    <svg viewBox="0 0 220 170" xmlns="http://www.w3.org/2000/svg"><circle cx="104" cy="78" r="53" fill="#fff1f2" stroke="#fb7185" stroke-width="3"/><circle cx="104" cy="78" r="38" fill="#fff" stroke="#fecdd3" stroke-width="2"/><path d="m104 47 9 31-9 31-9-31z" fill="#ff4757"/><path d="m104 47 9 31-9-8z" fill="#2563eb"/><path d="m147 119 28 28" stroke="#e11d48" stroke-width="12" stroke-linecap="round"/><circle cx="104" cy="78" r="5" fill="#0f172a"/><path d="M104 13v9M169 78h-9M39 78h9" stroke="#fb7185" stroke-width="3" stroke-linecap="round"/></svg>
                </c:when>
                <c:when test="${requestScope.gzErrorCode eq '500'}">
                    <svg viewBox="0 0 220 170" xmlns="http://www.w3.org/2000/svg"><path d="m110 19 79 133H31z" fill="#fff7ed" stroke="#fb923c" stroke-width="3" stroke-linejoin="round"/><path d="m110 48 53 91H57z" fill="#ffedd5"/><path d="M110 73v31" stroke="#c2410c" stroke-width="10" stroke-linecap="round"/><circle cx="110" cy="120" r="6" fill="#c2410c"/><path d="M45 35h19m92 0h19" stroke="#fdba74" stroke-width="4" stroke-linecap="round"/></svg>
                </c:when>
                <c:otherwise>
                    <svg viewBox="0 0 220 170" xmlns="http://www.w3.org/2000/svg"><rect x="47" y="35" width="126" height="98" rx="15" fill="#eff6ff" stroke="#60a5fa" stroke-width="3"/><rect x="61" y="49" width="98" height="68" rx="8" fill="#fff"/><path d="M82 87a28 28 0 0 1 56 0" fill="none" stroke="#2563eb" stroke-width="7" stroke-linecap="round"/><path d="m110 87 16-16" stroke="#ff4757" stroke-width="5" stroke-linecap="round"/><circle cx="110" cy="87" r="5" fill="#0f172a"/><path d="M82 145h56m-28-12v12" stroke="#2563eb" stroke-width="5" stroke-linecap="round"/><path d="M36 58h-9m166 0h-9" stroke="#93c5fd" stroke-width="4" stroke-linecap="round"/></svg>
                </c:otherwise>
            </c:choose>
        </div>
        <div class="gz-error-code"><c:out value="${requestScope.gzErrorCode}"/></div>
        <div class="gz-error-eyebrow"><span></span> GEARZONE SYSTEM MESSAGE <span></span></div>
        <h1 id="gzErrorHeading"><c:out value="${requestScope.gzErrorTitle}"/></h1>
        <p class="gz-error-description">
            <c:choose>
                <c:when test="${not empty requestScope.gearZone403Message and requestScope.gzErrorCode eq '403'}"><c:out value="${requestScope.gearZone403Message}"/></c:when>
                <c:otherwise><c:out value="${requestScope.gzErrorMessage}"/></c:otherwise>
            </c:choose>
        </p>
        <div class="gz-error-actions">
            <c:choose>
                <c:when test="${requestScope.gzErrorCode eq '401'}">
                    <a class="gz-error-button gz-error-button-primary" href="${pageContext.request.contextPath}/auth?action=login"><i class="fa-solid fa-right-to-bracket" aria-hidden="true"></i> Đăng nhập ngay</a>
                    <a class="gz-error-button gz-error-button-secondary" href="${pageContext.request.contextPath}/home"><i class="fa-solid fa-house" aria-hidden="true"></i> Về trang chủ</a>
                </c:when>
                <c:otherwise>
                    <a class="gz-error-button gz-error-button-primary" href="${pageContext.request.contextPath}/home"><i class="fa-solid fa-house" aria-hidden="true"></i> Về trang chủ</a>
                </c:otherwise>
            </c:choose>
            <button class="gz-error-button gz-error-button-back" type="button" onclick="if(window.history.length>1){window.history.back();}else{window.location.href='${pageContext.request.contextPath}/home';}"><i class="fa-solid fa-arrow-left" aria-hidden="true"></i> Quay lại trang trước</button>
        </div>
        <div class="gz-error-footnote"><span>GEARZONE</span><span class="gz-error-footnote-dot"></span><span>Chuyên linh kiện PC &amp; Phụ kiện Gaming</span></div>
    </section>
    <div class="gz-error-bottom"><i class="fa-solid fa-shield-halved" aria-hidden="true"></i> Kết nối an toàn · Trải nghiệm công nghệ đáng tin cậy</div>
</main>
</body>
</html>