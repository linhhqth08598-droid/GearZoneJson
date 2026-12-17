<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@ taglib uri="jakarta.tags.core" prefix="c" %>
<%@ taglib uri="jakarta.tags.functions" prefix="fn" %>

<%-- Sidebar hiện cho CẢ khách vãng lai lẫn người đã đăng nhập (layout giống nhau).
     Khách bấm vào mục cần tài khoản (có ổ khóa) sẽ được chuyển tới trang đăng nhập. --%>
<%-- Báo cho footer.jsp biết đây là layout có sidebar (để đóng đúng các thẻ) --%>
<c:set var="userSidebarLayout" value="true" scope="request" />
<c:set var="sbGuest" value="${empty sessionScope.loggedUser}" />
<c:set var="sbCtx" value="${pageContext.request.contextPath}" />
<c:set var="sbLogin" value="${pageContext.request.contextPath}/auth?action=login" />

<%-- URL hiện tại (gộp URL servlet gốc + URL file JSP, "_" -> "-") để tô sáng mục đang xem --%>
<c:set var="currentURL" value="${fn:replace(requestScope['jakarta.servlet.forward.request_uri'], '_', '-')} ${fn:replace(pageContext.request.requestURL, '_', '-')}" />

<style>
    /* Layout: sidebar sát mép trái + nội dung bên phải (giống trang Admin).
       CSS của sidebar dùng chung với admin nằm trong css/style.css (.app-sidebar) */
    main:has(> .user-wrapper) { padding: 0 !important; }
    .user-wrapper { display: flex; flex: 1; width: 100%; }
    .user-main { flex: 1; min-width: 0; display: flex; flex-direction: column; }
    .user-content { flex: 1; padding: 24px; }
    .user-footer { background: #fff; border-top: 1px solid #e2e8f0; padding: 15px 0; text-align: center; }
</style>

<script>
    /* Trang có sidebar -> hiện nút 3 gạch trên header (trang không có sidebar thì nút vẫn ẩn) */
    (function () {
        var btn = document.getElementById('sidebarToggle');
        if (btn) btn.hidden = false;
    })();
</script>

<div class="user-wrapper">
    <nav class="sidebar-user app-sidebar d-flex flex-column" id="appSidebar">
        <ul class="nav flex-column">
            <li class="nav-item"><span class="sb-group-label">Mua sắm</span></li>
            <li class="nav-item">
                <a class="nav-link" href="${sbCtx}/home">
                    <i class="fas fa-store"></i><span>Trang chủ</span>
                </a>
            </li>
            <li class="nav-item">
                <a class="nav-link ${fn:contains(currentURL, '/product') && !fn:contains(currentURL, '/compare') ? 'active' : ''}" href="${sbCtx}/product">
                    <i class="fas fa-microchip"></i><span>Linh kiện PC</span>
                </a>
            </li>
            <li class="nav-item">
                <a class="nav-link ${fn:contains(currentURL, '/compare') && !fn:contains(currentURL, 'compare-builds') ? 'active' : ''}" href="${sbCtx}/compare">
                    <i class="fas fa-balance-scale"></i><span>So sánh linh kiện</span>
                </a>
            </li>
            <li class="nav-item">
                <a class="nav-link ${fn:contains(currentURL, '/build-pc') ? 'active' : ''}" href="${sbCtx}/build-pc">
                    <i class="fas fa-screwdriver-wrench"></i><span>Build PC</span>
                </a>
            </li>
            <li class="nav-item">
                <a class="nav-link ${fn:contains(currentURL, '/recommend-pc') ? 'active' : ''}" href="${sbCtx}/recommend-pc">
                    <i class="fas fa-wand-magic-sparkles"></i><span>Gợi ý cấu hình PC</span>
                </a>
            </li>
            <li class="nav-item">
                <a class="nav-link ${fn:contains(currentURL, '/build-presets') ? 'active' : ''}" href="${sbCtx}/build-presets">
                    <i class="fas fa-clipboard-list"></i><span>Cấu hình mẫu</span>
                </a>
            </li>
            <li class="nav-item">
                <a class="nav-link ${fn:contains(currentURL, 'compare-builds') ? 'active' : ''}" href="${sbCtx}/user/compare-builds">
                    <i class="fas fa-scale-balanced"></i><span>So sánh hiệu năng cấu hình</span>
                </a>
            </li>
            <li class="nav-item">
                <a class="nav-link ${fn:contains(currentURL, '/promotion') ? 'active' : ''}" href="${sbCtx}/promotion">
                    <i class="fas fa-percent"></i><span>Khuyến mãi</span>
                </a>
            </li>
<li class="nav-item"><a class="nav-link" href="${sbCtx}/vouchers"><i class="fas fa-ticket-alt"></i><span>Kho Voucher</span></a></li>
            <li class="nav-item">
                <a class="nav-link ${fn:contains(currentURL, '/cart') ? 'active' : ''}" href="${sbCtx}/cart">
                    <i class="fas fa-shopping-cart"></i><span>Giỏ hàng</span>
                </a>
            </li>
            <li class="nav-item">
                <a class="nav-link ${fn:contains(currentURL, '/warranty-lookup') ? 'active' : ''}" href="${sbCtx}/warranty-lookup">
                    <i class="fas fa-magnifying-glass"></i><span>Tra cứu bảo hành</span>
                </a>
            </li>

            <li class="nav-item"><span class="sb-group-label">Tài khoản</span></li>
            <li class="nav-item">
                <a class="nav-link ${fn:contains(currentURL, '/user/profile') ? 'active' : ''}" href="${sbGuest ? sbLogin : (sbCtx += '/user/profile')}">
                    <i class="fas fa-id-badge"></i><span>Hồ sơ cá nhân</span>
                </a>
            </li>
            <li class="nav-item">
                <a class="nav-link ${fn:contains(currentURL, '/user/address') ? 'active' : ''}" href="${sbCtx}/user?action=address">
                    <i class="fas fa-map-marker-alt"></i><span>Quản lý địa chỉ</span>
                </a>
            </li>
            <li class="nav-item">
                <a class="nav-link ${fn:contains(currentURL, '/user/notifications') ? 'active' : ''}" href="${sbGuest ? sbLogin : (sbCtx += '/user/notifications')}">
                    <i class="fas fa-envelope"></i><span>Thông báo</span>
                </a>
            </li>

            <li class="nav-item"><span class="sb-group-label">Đơn hàng & Dịch vụ</span></li>
            <li class="nav-item">
                <a class="nav-link ${fn:contains(currentURL, '/user/order-history') ? 'active' : ''}" href="${sbCtx}/user/order-history">
                    <i class="fas fa-shopping-bag"></i><span>Lịch sử mua hàng</span>
                </a>
            </li>
            <li class="nav-item">
                <a class="nav-link ${fn:contains(currentURL, '/user/returns') ? 'active' : ''}" href="${sbGuest ? sbLogin : (sbCtx += '/user/returns')}">
                    <i class="fas fa-undo-alt"></i><span>Yêu cầu đổi trả</span>
                </a>
            </li>
            <li class="nav-item">
                <a class="nav-link ${fn:contains(currentURL, '/assembly') ? 'active' : ''}" href="${sbGuest ? sbLogin : (sbCtx += '/assembly')}">
                    <i class="fas fa-tools"></i><span>Lắp ráp PC</span>
                </a>
            </li>
            <li class="nav-item">
                <a class="nav-link ${fn:contains(currentURL, '/warranty') && !fn:contains(currentURL, '/warranty-lookup') ? 'active' : ''}" href="${sbGuest ? sbLogin : (sbCtx += '/warranty')}">
                    <i class="fas fa-shield-halved"></i><span>Bảo hành</span>
                </a>
            </li>
            <li class="nav-item">
                <a class="nav-link ${fn:contains(currentURL, '/upgrade-pc') ? 'active' : ''}" href="${sbGuest ? sbLogin : (sbCtx += '/upgrade-pc')}">
                    <i class="fas fa-arrow-up-right-dots"></i><span>Nâng cấp PC</span>
                </a>
            </li>

            <li class="nav-item"><span class="sb-group-label">Cá nhân hóa</span></li>
            <li class="nav-item">
                <a class="nav-link ${fn:contains(currentURL, '/user/wishlist') ? 'active' : ''}" href="${sbCtx}/user/wishlist">
                    <i class="fas fa-heart"></i><span>Sản phẩm yêu thích</span>
                </a>
            </li>
            <li class="nav-item">
                <a class="nav-link ${fn:contains(currentURL, '/user/price-alert') ? 'active' : ''}" href="${sbCtx}/user/price-alert">
                    <i class="fas fa-bell"></i><span>Theo dõi giá</span>
                </a>
            </li>
            <li class="nav-item">
                <a class="nav-link ${fn:contains(currentURL, '/user/pc-build-history') ? 'active' : ''}" href="${sbCtx}/user/pc-build-history">
                    <i class="fas fa-desktop"></i><span>Lịch sử cấu hình PC</span>
                </a>
            </li>

            <li class="nav-item"><span class="sb-group-label">Hỗ trợ</span></li>
<li class="nav-item">
                <a class="nav-link" href="${sbGuest ? sbLogin : (sbCtx += '/build-pc?openConsultation=1&type=BUILD_CONSULTING')}">
                    <i class="fas fa-comments"></i><span>Tư vấn trực tiếp</span>
                </a>
            </li>
            <li class="nav-item">
                <a class="nav-link ${fn:contains(currentURL, '/contact') || fn:contains(currentURL, '/user/support') ? 'active' : ''}" href="${sbGuest ? (sbCtx += '/contact') : (sbCtx += '/user/support')}">
                    <i class="fas fa-headset"></i><span>Hỗ trợ khách hàng</span>
                </a>
            </li>
            <c:choose>
                <c:when test="${sbGuest}">
                    <li class="nav-item">
                        <a class="nav-link text-primary" href="${sbLogin}">
                            <i class="fas fa-sign-in-alt"></i><span>Đăng nhập</span>
                        </a>
                    </li>
                    <li class="nav-item">
                        <a class="nav-link" href="${sbCtx}/auth?action=register">
                            <i class="fas fa-user-plus"></i><span>Đăng ký</span>
                        </a>
                    </li>
                </c:when>
                <c:otherwise>
                    <li class="nav-item">
                        <form action="${sbCtx}/auth" method="post" class="m-0">
    <input type="hidden" name="action" value="logout">
    <button type="submit" class="nav-link text-danger border-0 bg-transparent w-100 text-start">
        <i class="fas fa-sign-out-alt"></i><span>Đăng xuất</span>
    </button>
</form>
                    </li>
                </c:otherwise>
            </c:choose>
        </ul>
    </nav>
<script>
(function () {
    var nav = document.getElementById('appSidebar');
    if (!nav) return;
    var key = 'gz-sidebar-scroll-v1:' + (nav.classList.contains('sidebar-admin') ? 'admin' : 'user');
    try {
        var saved = sessionStorage.getItem(key);
        if (saved !== null) requestAnimationFrame(function () { nav.scrollTop = Math.max(0, parseInt(saved, 10) || 0); });
        var save = function () { sessionStorage.setItem(key, String(nav.scrollTop)); };
        nav.addEventListener('scroll', save, { passive: true });
        window.addEventListener('pagehide', save);
    } catch (e) {}
})();
</script>

    <!-- Cột phải: nội dung chính (footer.jsp sẽ đóng các thẻ này) -->
    <div class="user-main">
        <div class="user-content ${requestScope.sidebarFlush ? 'p-0' : ''}">

<script>
(function(){
 function applyActiveSidebar(){
  var nav=document.getElementById('appSidebar');if(!nav)return;
  var currentUrl=new URL(window.location.href);
  var current=(currentUrl.pathname||'').replace(/\/+$/,'')||'/';
  var matchPath=current.replace(/\/admin\/product-form$/,'/admin/products').replace(/\/admin\/order-detail$/,'/admin/orders').replace(/\/admin\/user-detail$/,'/admin/users');
  var links=Array.from(nav.querySelectorAll('a.nav-link[href]'));
  var matches=[];
  links.forEach(function(link){
   try{
    var targetUrl=new URL(link.href,window.location.href);
    var target=targetUrl.pathname.replace(/\/+$/,'')||'/';
    var actionMatch=target===current && targetUrl.searchParams.get('action') && targetUrl.searchParams.get('action')===currentUrl.searchParams.get('action');
    if(actionMatch || matchPath===target || (target!=='/' && matchPath.indexOf(target+'/')===0)) matches.push({link:link,length:target.length});
   }catch(e){}
  });
  if(matches.length){
   matches.sort(function(a,b){return b.length-a.length;});
   links.forEach(function(link){link.classList.remove('active');});
   matches[0].link.classList.add('active');
   matches[0].link.setAttribute('aria-current','page');
  }else{
   var active=nav.querySelector('.nav-link.active');if(active)active.setAttribute('aria-current','page');
  }
 }
 if(document.readyState==='loading')document.addEventListener('DOMContentLoaded',applyActiveSidebar,{once:true});else applyActiveSidebar();
})();
</script>
