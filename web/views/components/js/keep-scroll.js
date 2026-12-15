/* Giữ nguyên vị trí cuộn khi tải lại, quay lại, lọc hoặc đổi mục trong cùng một trang */
(function () {
    var key = 'gz-scroll:' + location.pathname;
    if ('scrollRestoration' in history) history.scrollRestoration = 'manual';

    window.addEventListener('pagehide', function () {
        var menu = document.querySelector('.report-menu');
        try {
            sessionStorage.setItem(key, JSON.stringify({y: window.scrollY, menu: menu ? menu.scrollTop : 0}));
        } catch (e) {}
    });

    var saved;
    try { saved = JSON.parse(sessionStorage.getItem(key)); } catch (e) {}
    if (!saved || location.hash) return;

    var nav = performance.getEntriesByType('navigation')[0];
    var samePage = false;
    try { samePage = !!document.referrer && new URL(document.referrer).pathname === location.pathname; } catch (e) {}
    if (!(samePage || (nav && (nav.type === 'reload' || nav.type === 'back_forward')))) return;

    var stopped = false;
    ['wheel', 'touchstart', 'keydown', 'mousedown'].forEach(function (name) {
        window.addEventListener(name, function () { stopped = true; }, {once: true, passive: true});
    });

    function restore() {
        if (stopped) return;
        window.scrollTo({top: saved.y, behavior: 'instant'});
        var menu = document.querySelector('.report-menu');
        if (menu) menu.scrollTop = saved.menu || 0;
    }
    document.addEventListener('DOMContentLoaded', restore);
    window.addEventListener('load', function () {
        restore();
        setTimeout(restore, 150);
        setTimeout(restore, 500);
    });
})();
