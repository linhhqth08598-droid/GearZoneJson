<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@ taglib uri="jakarta.tags.core" prefix="c" %>
<%@ taglib uri="jakarta.tags.functions" prefix="fn" %>
<!DOCTYPE html>
<html lang="vi">
    <head>
        <meta charset="UTF-8">
        <meta name="viewport" content="width=device-width, initial-scale=1.0">
        <title>GearZone - Chuyên linh kiện PC & Gaming</title>

        <%-- ===== MÔ TẢ TRANG WEB KHI GỬI LINK (Discord / Zalo / Facebook / Google) =====
             Trang nào muốn preview riêng thì set request attribute ogTitle / ogDescription / ogImage
             trước khi forward (ProductServlet đã làm cho trang chi tiết sản phẩm). --%>
        <c:set var="ogProto" value="${not empty header['X-Forwarded-Proto'] ? header['X-Forwarded-Proto'] : pageContext.request.scheme}" />
        <c:set var="ogHost" value="${not empty header['X-Forwarded-Host'] ? header['X-Forwarded-Host'] : header['host']}" />
        <c:set var="ogBase" value="${ogProto}://${ogHost}${pageContext.request.contextPath}" />
        <c:set var="ogT" value="${not empty requestScope.ogTitle ? requestScope.ogTitle : 'GearZone - Chuyên linh kiện PC & Phụ kiện Gaming'}" />
        <c:set var="ogD" value="${not empty requestScope.ogDescription ? requestScope.ogDescription : 'Cửa hàng linh kiện PC & phụ kiện gaming chính hãng: CPU, VGA, RAM, mainboard, màn hình, bàn phím, chuột... Build PC theo yêu cầu, bảo hành rõ ràng, nhiều khuyến mãi hấp dẫn.'}" />
        <c:set var="ogI" value="${not empty requestScope.ogImage ? requestScope.ogImage : '/views/components/image/GearZone.png'}" />
        <c:if test="${not fn:startsWith(ogI, 'http')}"><c:set var="ogI" value="${ogBase}${fn:startsWith(ogI, '/') ? '' : '/'}${ogI}" /></c:if>
        <meta name="description" content="<c:out value='${ogD}'/>">
        <meta property="og:site_name" content="GearZone">
        <meta property="og:type" content="website">
        <meta property="og:locale" content="vi_VN">
        <meta property="og:title" content="<c:out value='${ogT}'/>">
        <meta property="og:description" content="<c:out value='${ogD}'/>">
        <meta property="og:image" content="<c:out value='${ogI}'/>">
        <meta property="og:url" content="<c:out value='${ogBase}${requestScope["jakarta.servlet.forward.servlet_path"]}'/>">
        <meta name="twitter:card" content="summary">
        <meta name="twitter:title" content="<c:out value='${ogT}'/>">
        <meta name="twitter:description" content="<c:out value='${ogD}'/>">
        <meta name="twitter:image" content="<c:out value='${ogI}'/>">
        <link rel="icon" type="image/png" href="${pageContext.request.contextPath}/views/components/image/GearZone.png">
        <link href="https://cdn.jsdelivr.net/npm/bootstrap@5.3.0/dist/css/bootstrap.min.css" rel="stylesheet">
        <link href="https://cdn.jsdelivr.net/npm/@fortawesome/fontawesome-free@6.4.0/css/all.min.css" rel="stylesheet">
        <link rel="stylesheet" href="${pageContext.request.contextPath}/views/components/css/style.css?v=47">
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
            /* chống lệch trang khi mở modal */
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
                color: #334155;
                font-family: 'Segoe UI', Tahoma, Geneva, Verdana, sans-serif;
                display: flex;
                flex-direction: column;
                min-height: 100vh;
                margin: 0;
            }
            main {
                flex: 1;
                display: flex;
                flex-direction: column;
                padding: 20px 0;
            }
            footer {
                padding: 15px 0 !important;
            }

            /* === NAVBAR USER === */
            .navbar-custom {
                background-color: #ffffff;
                border-bottom: 2px solid #ff4757;
                padding: 15px 0;
                box-shadow: 0 2px 10px rgba(0,0,0,0.05);
                position: sticky;
                top: 0;
                z-index: 1000;
            }
            .navbar-custom .navbar-brand {
                font-size: 24px;
                font-weight: 900;
                color: #0f1117;
                letter-spacing: 1px;
            }
            .navbar-custom .navbar-brand span {
                color: #ff4757;
            }
            .navbar-custom .nav-link {
                color: #475569;
                font-weight: 600;
                font-size: 15px;
                margin: 0 10px;
                transition: 0.3s;
            }
            .navbar-custom .nav-link:hover {
                color: #ff4757;
            }
            .btn-register {
                background-color: #ff4757;
                color: white !important;
                border-radius: 6px;
                padding: 8px 20px !important;
            }
            .btn-register:hover {
                background-color: #ff2a3d;
            }
        </style>
    </head>
    <body>
        <nav class="navbar navbar-expand-lg navbar-custom">
            <div class="container">
                <div class="d-flex align-items-center">
                    <%-- Nút 3 gạch: mặc định ẩn, sidebar.jsp sẽ hiện nó ở những trang có sidebar --%>
                    <button type="button" class="sb-toggle" id="sidebarToggle" aria-label="Ẩn/hiện menu" aria-controls="appSidebar" title="Ẩn/hiện menu" hidden>
                        <i class="fas fa-bars"></i>
                    </button>
                    <a class="navbar-brand" href="${pageContext.request.contextPath}/home">GEAR<span>ZONE</span></a>
                </div>
                <button class="navbar-toggler" type="button" data-bs-toggle="collapse" data-bs-target="#navbarNav">
                    <span class="navbar-toggler-icon"></span>
                </button>
                <div class="collapse navbar-collapse" id="navbarNav">
                    <ul class="navbar-nav me-auto">
                        <li class="nav-item"><a class="nav-link" href="${pageContext.request.contextPath}/home">Trang chủ</a></li>
                        <li class="nav-item"><a class="nav-link" href="${pageContext.request.contextPath}/product">Linh kiện PC</a></li>
                        <li class="nav-item"><a class="nav-link" href="${pageContext.request.contextPath}/build-pc">Build PC</a></li>
                        <li class="nav-item"><a class="nav-link" href="${pageContext.request.contextPath}/promotion">Khuyến mãi</a></li>
                    </ul>
                    <ul class="navbar-nav align-items-center">
                        <%-- Tài khoản có vai trò quản trị (ADMIN / OWNER / STAFF / SALES / WAREHOUSE / TECHNICIAN / CONSULTANT / CSKH) mới thấy nút chuyển sang trang quản trị --%>
                        <c:if test="${not empty sessionScope.loggedUser and not empty sessionScope.userRoles and (sessionScope.userRoles.contains('ADMIN') or sessionScope.userRoles.contains('OWNER') or sessionScope.userRoles.contains('STAFF') or sessionScope.userRoles.contains('SALES') or sessionScope.userRoles.contains('WAREHOUSE') or sessionScope.userRoles.contains('TECHNICIAN') or sessionScope.userRoles.contains('CONSULTANT') or sessionScope.userRoles.contains('CSKH'))}">
                            <li class="nav-item">
                                <a class="nav-link btn-to-admin" href="${pageContext.request.contextPath}/admin/dashboard" title="Đi tới trang quản trị">
                                    <i class="fas fa-user-shield"></i>Trang quản trị
                                </a>
                            </li>
                        </c:if>
                        <%-- Giỏ hàng & Thông báo: luôn giữ thẻ span.badge để JS cập nhật realtime --%>
                        <%-- Giỏ hàng: khách vãng lai cũng dùng được (giỏ tạm trong session) --%>
                        <li class="nav-item me-2">
                            <a class="nav-link position-relative" href="${pageContext.request.contextPath}/cart" title="Giỏ hàng">
                                <i class="fas fa-shopping-cart fs-5"></i>
                                <span class="position-absolute top-0 start-100 translate-middle badge rounded-pill bg-danger"
                                      style="font-size: 10px; ${sessionScope.cartCount > 0 ? '' : 'display:none;'}">
                                    ${sessionScope.cartCount > 0 ? sessionScope.cartCount : 0}
                                </span>
                            </a>
                        </li>
                        <c:if test="${not empty sessionScope.loggedUser}">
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
                        </c:if>
                        <c:choose>
                            <c:when test="${not empty sessionScope.loggedUser}">
                                <li class="nav-item dropdown">
                                    <a class="nav-link dropdown-toggle d-flex align-items-center gap-2" href="#" id="userDropdown" role="button" data-bs-toggle="dropdown" aria-expanded="false">
                                        <c:choose>
                                            <c:when test="${not empty sessionScope.loggedUser.avatarUrl}">
                                                <img src="${sessionScope.loggedUser.avatarUrl}" alt="Avatar" class="rounded-circle" style="width: 30px; height: 30px; object-fit: cover; border: 2px solid #ff4757;">
                                            </c:when>
                                            <c:otherwise>
                                                <i class="fas fa-user-circle fs-4"></i>
                                            </c:otherwise>
                                        </c:choose>
                                        <span>${sessionScope.loggedUser.fullName}</span>
                                    </a>
                                    <ul class="dropdown-menu dropdown-menu-end" style="background-color: #ffffff; border: 1px solid #e2e8f0; box-shadow: 0 4px 6px rgba(0,0,0,0.1);">
                                        <li><a class="dropdown-item" href="${pageContext.request.contextPath}/user/profile"><i class="fas fa-id-badge me-2 text-muted"></i>Hồ sơ cá nhân</a></li>
                                        <li><a class="dropdown-item" href="${pageContext.request.contextPath}/user/order-history"><i class="fas fa-shopping-bag me-2 text-muted"></i>Lịch sử mua hàng</a></li>
                                        <li><a class="dropdown-item" href="${pageContext.request.contextPath}/user/wishlist"><i class="fas fa-heart me-2 text-muted"></i>Sản phẩm yêu thích</a></li>
                                        <li><a class="dropdown-item" href="${pageContext.request.contextPath}/user/pc-build-history"><i class="fas fa-desktop me-2 text-muted"></i>Lịch sử cấu hình PC</a></li>
                                        <li><a class="dropdown-item" href="${pageContext.request.contextPath}/user/price-alert"><i class="fas fa-bell me-2 text-muted"></i>Theo dõi giá</a></li>
                                        <li><a class="dropdown-item" href="${pageContext.request.contextPath}/user/notifications"><i class="fas fa-envelope me-2 text-muted"></i>Thông báo</a></li>
                                        <li><hr class="dropdown-divider"></li>
<li>
    <form action="${pageContext.request.contextPath}/auth" method="post" class="m-0">
        <input type="hidden" name="action" value="logout">
        <button type="submit" class="dropdown-item text-danger"><i class="fas fa-sign-out-alt me-2"></i>Đăng xuất</button>
    </form>
</li>
                                    </ul>
                                </li>
                            </c:when>
                            <c:otherwise>
                                <c:set var="currentAction" value="${param.action}" />
                                <li class="nav-item">
                                    <a class="nav-link ${currentAction == 'login' ? 'btn-register' : ''} ${currentAction == 'login' ? 'ms-2' : ''}"
                                       href="${pageContext.request.contextPath}/auth?action=login">Đăng nhập</a>
                                </li>
                                <li class="nav-item">
                                    <a class="nav-link ${currentAction == 'register' ? 'btn-register' : ''} ${currentAction != 'login' ? 'ms-2' : ''}"
                                       href="${pageContext.request.contextPath}/auth?action=register">Đăng ký</a>
                                </li>
                            </c:otherwise>
                        </c:choose>
                    </ul>
                </div>
            </div>
        </nav>
        <main class="flex-grow-1 w-100">
