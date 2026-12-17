<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@ taglib uri="jakarta.tags.core" prefix="c" %>
<c:set var="adminLayout" value="true" scope="request" />
<c:set var="adminHeaderRole" value="ADMIN" />
<c:choose>
    <c:when test="${not empty sessionScope.userRoles and sessionScope.userRoles.contains('ADMIN')}"><c:set var="adminHeaderRole" value="ADMIN" /></c:when>
    <c:when test="${not empty sessionScope.userRoles and sessionScope.userRoles.contains('OWNER')}"><c:set var="adminHeaderRole" value="OWNER" /></c:when>
    <c:when test="${not empty sessionScope.userRoles and sessionScope.userRoles.contains('STAFF')}"><c:set var="adminHeaderRole" value="STAFF" /></c:when>
    <c:when test="${not empty sessionScope.userRoles and sessionScope.userRoles.contains('SALES')}"><c:set var="adminHeaderRole" value="SALES" /></c:when>
    <c:when test="${not empty sessionScope.userRoles and sessionScope.userRoles.contains('WAREHOUSE')}"><c:set var="adminHeaderRole" value="WAREHOUSE" /></c:when>
    <c:when test="${not empty sessionScope.userRoles and sessionScope.userRoles.contains('TECHNICIAN')}"><c:set var="adminHeaderRole" value="TECHNICIAN" /></c:when>
    <c:when test="${not empty sessionScope.userRoles and sessionScope.userRoles.contains('CONSULTANT')}"><c:set var="adminHeaderRole" value="CONSULTANT" /></c:when>
    <c:when test="${not empty sessionScope.userRoles and sessionScope.userRoles.contains('CSKH')}"><c:set var="adminHeaderRole" value="CSKH" /></c:when>
</c:choose>
<!DOCTYPE html>
<html lang="vi">
    <head>
        <meta charset="UTF-8">
        <meta name="viewport" content="width=device-width, initial-scale=1.0">
        <title>GearZone Admin - Quản trị hệ thống</title>
        <link rel="icon" type="image/png" href="${pageContext.request.contextPath}/views/components/image/GearZone.png">
        <link href="https://cdn.jsdelivr.net/npm/bootstrap@5.3.0/dist/css/bootstrap.min.css" rel="stylesheet">
        <link href="https://cdn.jsdelivr.net/npm/@fortawesome/fontawesome-free@6.4.0/css/all.min.css" rel="stylesheet">
        <link rel="stylesheet" href="${pageContext.request.contextPath}/views/components/css/style.css?v=20261217-shipping-weight3">
    <script src="${pageContext.request.contextPath}/views/components/js/keep-scroll.js?v=1"></script>
        <script>
            /* Mặc định sidebar ẩn (chỉ mở khi bấm nút 3 gạch); nhớ lựa chọn lần trước trên máy tính */
            (function () {
                try {
                    var mobile = window.matchMedia('(max-width: 991.98px)').matches;
                    var saved = localStorage.getItem('gz_sidebar_open');
                    if (mobile || saved !== '1')
                        document.documentElement.classList.add('sb-collapsed');
                } catch (e) {
                    document.documentElement.classList.add('sb-collapsed');
                }
            })();
        </script>

        <style>
            /* Chống lệch trang khi mở modal */
            body.modal-open {
                padding-right: 0 !important;
                overflow: hidden;
            }
            html {
                overflow-y: scroll;
                scrollbar-gutter: stable;
            }
            /* === FIX LỖI LỆCH TRANG DO THANH CUỘN === */
            html {
                scrollbar-gutter: stable;
            }
            body {
                background-color: #f1f5f9;
                font-family: 'Segoe UI', Tahoma, Geneva, Verdana, sans-serif;
                min-height: 100vh;
                display: flex;
                flex-direction: column;
                margin: 0;
            }

            /* === NAVBAR ADMIN (Giống hệt User, chỉ đổi màu) === */
            .navbar-admin {
                background-color: #ffffff;
                border-bottom: 2px solid #3b82f6; /* Màu xanh Admin */
                padding: 15px 0;
                box-shadow: 0 2px 10px rgba(0,0,0,0.05);
                position: sticky;
                top: 0;
                z-index: 1000;
            }
            .navbar-admin .navbar-brand {
                font-size: 24px;
                font-weight: 900;
                color: #0f1117;
                letter-spacing: 1px;
            }
            .navbar-admin .navbar-brand span {
                color: #3b82f6;
            }
            .navbar-admin .nav-link {
                color: #475569;
                font-weight: 600;
                font-size: 15px;
                margin: 0 10px;
                transition: 0.3s;
            }
            .navbar-admin .nav-link:hover {
                color: #3b82f6;
            }

            /* === CẤU TRÚC SIDEBAR + MAIN === */
            .admin-wrapper {
                display: flex;
                flex: 1;
                width: 100%;
            }
            .admin-main {
                flex: 1;
                min-width: 0;
                display: flex;
                flex-direction: column;
            }
            .admin-content {
                flex: 1;
                padding: 24px;
            }
            /* Tiêu đề trang admin cùng cỡ chữ với trang user (h3.fw-bold) */
            .admin-content h1,
            .admin-content h1.h2 {
                font-size: calc(1.3rem + 0.6vw);
                font-weight: 700;
            }
            @media (min-width: 1200px) {
                .admin-content h1,
                .admin-content h1.h2 {
                    font-size: 1.75rem;
                }
            }
            .admin-footer {
                background: #fff;
                border-top: 1px solid #e2e8f0;
                padding: 15px 0;
                text-align: center;
            }
        </style>
    </head>
    <body>
        <!-- Navbar Admin: Dùng container để căn giữa giống User -->
        <nav class="navbar navbar-expand-lg navbar-admin">
            <div class="container">
                <div class="d-flex align-items-center">
                    <button type="button" class="sb-toggle" id="sidebarToggle" aria-label="Ẩn/hiện menu" aria-controls="appSidebar" title="Ẩn/hiện menu">
                        <i class="fas fa-bars"></i>
                    </button>
                    <a class="navbar-brand" href="${pageContext.request.contextPath}/admin/dashboard">GEAR<span>ZONE</span> ${adminHeaderRole}</a>
                </div>
                <button class="navbar-toggler" type="button" data-bs-toggle="collapse" data-bs-target="#adminNavbar">
                    <span class="navbar-toggler-icon"></span>
                </button>
                <div class="collapse navbar-collapse" id="adminNavbar">
                    <!-- Menu bên trái (giống User) -->
                    <ul class="navbar-nav me-auto">
                        <li class="nav-item"><a class="nav-link" href="${pageContext.request.contextPath}/home">Về trang chủ</a></li>
                    </ul>

                    <!-- Menu bên phải (Thông báo, Avatar, Tên) -->
                    <ul class="navbar-nav align-items-center">
                        <li class="nav-item me-2">
                            <a class="nav-link position-relative" href="${pageContext.request.contextPath}/user/notifications" title="Thông báo">
                                <i class="fas fa-bell fs-5"></i>
                                <c:set var="unreadCount" value="${sessionScope.unreadCount}" />
                                <span class="position-absolute top-0 start-100 translate-middle badge rounded-pill bg-danger"
                                      style="font-size: 10px; ${unreadCount > 0 ? '' : 'display:none;'}">
                                    ${unreadCount > 0 ? unreadCount : 0}
                                </span>
                            </a>
                        </li>
                        <li class="nav-item dropdown">
                            <a class="nav-link dropdown-toggle d-flex align-items-center gap-2" href="#" id="adminDropdown" role="button" data-bs-toggle="dropdown" aria-expanded="false">
                                <c:choose>
                                    <c:when test="${not empty sessionScope.loggedUser.avatarUrl}">
                                        <img src="${sessionScope.loggedUser.avatarUrl}" alt="Avatar" class="rounded-circle" style="width: 30px; height: 30px; object-fit: cover; border: 2px solid #3b82f6;">
                                    </c:when>
                                    <c:otherwise>
                                        <i class="fas fa-user-shield fs-4"></i>
                                    </c:otherwise>
                                </c:choose>
                                <span>${sessionScope.loggedUser.fullName}</span>
                            </a>
                            <ul class="dropdown-menu dropdown-menu-end" style="background-color: #ffffff; border: 1px solid #e2e8f0; box-shadow: 0 4px 6px rgba(0,0,0,0.1);">
                                <li><a class="dropdown-item" href="${pageContext.request.contextPath}/home"><i class="fas fa-home me-2 text-muted"></i>Về trang chủ</a></li>
                                <li><hr class="dropdown-divider"></li>
<li>
    <form action="${pageContext.request.contextPath}/auth" method="post" class="m-0">
        <input type="hidden" name="action" value="logout">
        <button type="submit" class="dropdown-item text-danger"><i class="fas fa-sign-out-alt me-2"></i>Đăng xuất</button>
    </form>
</li>
                            </ul>
                        </li>
                    </ul>
                </div>
            </div>
        </nav>

        <div class="admin-wrapper">
