<%@page contentType="text/html" pageEncoding="UTF-8"%><%@taglib prefix="c" uri="jakarta.tags.core"%><%@taglib prefix="fmt" uri="jakarta.tags.fmt"%>
<jsp:include page="/views/components/header.jsp" />
<jsp:include page="/views/components/sidebar.jsp" />
<style>
    .build-hero{
        background:linear-gradient(130deg,#111827,#243b61);
        border-radius:20px;
        color:#fff;
        overflow:hidden;
        position:relative
    }
    .build-hero:after{
        content:'🖥';
        position:absolute;
        right:4%;
        bottom:-35px;
        font-size:180px;
        opacity:.13
    }
    .component-card{
        border:1px solid #e6eaf0;
        border-radius:14px;
        transition:.18s;
        height:100%;
        cursor:pointer;
        min-width:0
    }
    .component-card:hover{
        border-color:#ff4757;
        transform:translateY(-2px);
        box-shadow:0 .5rem 1.4rem rgba(15,23,42,.1)
    }
    .component-icon{
        width:42px;
        height:42px;
        flex:0 0 42px;
        border-radius:11px;
        background:#fff0f1;
        color:#ff4757;
        display:grid;
        place-items:center;
        font-size:19px
    }
    .component-card .name{
        font-weight:700;
        color:#1e293b
    }
    .component-card .selection{
        font-size:.82rem;
        color:#64748b;
        min-height:40px;
        white-space:normal;
        overflow-wrap:anywhere;
        word-break:break-word
    }
    .component-card .flex-grow-1{
        min-width:0
    }
    .summary-card{
        position:sticky;
        top:95px;
        border-radius:16px
    }
    .summary-total{
        font-size:1.9rem;
        font-weight:800;
        color:#ff4757
    }
    .progress{
        height:8px
    }
    .picker-modal{
        background:rgba(15,23,42,.58)
    }
    .part-row{
        border:1px solid #edf0f4;
        border-radius:12px;
        transition:.15s
    }
    .part-row:hover{
        border-color:#ff9da7;
        background:#fffafb
    }
    .build-empty{
        border:2px dashed #d8dee8;
        border-radius:18px;
        background:#fff
    }
    .btn-gear{
        background:#ff4757;
        border-color:#ff4757;
        color:#fff
    }
    .btn-gear:hover{
        background:#e53b4d;
        border-color:#e53b4d;
        color:#fff
    }
    @media(min-width:1200px){
        #slots>.col-md-6{
            width:50%
        }
    }
    @media(max-width:991px){
        .summary-card{
            position:static
        }
    }
</style>
<div class="container py-4 py-lg-5">
    <c:if test="${not empty sessionScope.message}">
        <div class="alert alert-success alert-dismissible fade show" role="alert"><c:out value="${sessionScope.message}"/><button type="button" class="btn-close" data-bs-dismiss="alert"></button></div>
            <c:remove var="message" scope="session"/>
        </c:if>
        <c:if test="${not empty sessionScope.error}">
        <div class="alert alert-danger alert-dismissible fade show" role="alert"><c:out value="${sessionScope.error}"/><button type="button" class="btn-close" data-bs-dismiss="alert"></button></div>
            <c:remove var="error" scope="session"/>
        </c:if>
    <div class="build-hero p-4 p-md-5 mb-4 shadow-sm"><div class="position-relative" style="z-index:1"><span class="badge text-bg-danger mb-2">GEARZONE PC BUILDER</span><h1 class="fw-bold mb-2">Tự xây dựng dàn PC của bạn</h1><p class="mb-0 text-white-50">Chọn linh kiện theo nhu cầu, kiểm tra giá và hoàn thiện cấu hình chỉ trong vài phút.</p></div></div>
<div class="d-flex justify-content-end mb-3">
<c:choose>
<c:when test="${not empty build}">
<c:choose><c:when test="${not empty sessionScope.loggedUser}"><button type="button" class="btn btn-outline-primary" data-gz-open-consultation data-consult-type="BUILD_CONSULTING" data-build-id="${build.buildId}"><i class="fas fa-comments me-1"></i>H&#7887;i t&#432; v&#7845;n c&#7845;u h&#236;nh n&#224;y</button></c:when><c:otherwise><a class="btn btn-outline-primary" href="${pageContext.request.contextPath}/auth?action=login"><i class="fas fa-comments me-1"></i>Đăng nhập để hỏi tư vấn</a></c:otherwise></c:choose>
</c:when>
<c:otherwise>
<c:choose><c:when test="${not empty sessionScope.loggedUser}"><button type="button" class="btn btn-outline-primary" data-gz-open-consultation data-consult-type="BUILD_CONSULTING"><i class="fas fa-comments me-1"></i>H&#7887;i t&#432; v&#7845;n c&#7845;u h&#236;nh PC</button></c:when><c:otherwise><a class="btn btn-outline-primary" href="${pageContext.request.contextPath}/auth?action=login"><i class="fas fa-comments me-1"></i>Đăng nhập để hỏi tư vấn</a></c:otherwise></c:choose>
</c:otherwise>
</c:choose>
</div>

    <div class="card border-0 shadow-sm rounded-4 mb-4" id="game-builder"><div class="card-body p-4"><c:if test="${not empty gameBuildError}"><div class="alert alert-danger py-2 mb-3" role="alert"><c:out value="${gameBuildError}"/></div></c:if><div class="row align-items-center g-3"><div class="col-lg-5"><span class="badge text-bg-danger mb-2">NGÂN SÁCH 3–500 TRIỆU</span><h4 class="fw-bold mb-1">Gợi ý nhanh theo game</h4><p class="text-muted mb-0">Nhập ngân sách tùy ý để GearZone tự ghép linh kiện đang có trong kho.</p></div><div class="col-lg-7"><form class="row g-2 align-items-end" method="post" action="${pageContext.request.contextPath}/recommend-pc"><input type="hidden" name="preset" value="true"><input type="hidden" name="purpose" value="gaming"><input type="hidden" name="resolution" value="1080p"><input type="hidden" name="priority" value="cost"><div class="col-sm-5"><label class="form-label small fw-semibold" for="gameProfile">Game</label><select class="form-select" id="gameProfile" name="gameProfile" onchange="updateGameHint()"><c:choose><c:when test="${not empty games}"><c:forEach var="g" items="${games}"><option value="${g.gameName}" data-min-cpu="${g.minCpuScore}" data-rec-cpu="${g.recommendedCpuScore}" data-min-gpu="${g.minGpuScore}" data-rec-gpu="${g.recommendedGpuScore}" data-genre="${g.genre}" ${param.gameProfile == g.gameName ? 'selected' : ''}><c:out value="${g.gameName}"/></option></c:forEach></c:when><c:otherwise><option value="valorant" ${param.gameProfile == 'valorant' ? 'selected' : ''}>Valorant</option><option value="lol" ${param.gameProfile == 'lol' ? 'selected' : ''}>Liên Minh Huyền Thoại</option><option value="cs2" ${param.gameProfile == 'cs2' ? 'selected' : ''}>Counter-Strike 2</option></c:otherwise></c:choose></select></div><div class="col-sm-4"><label class="form-label small fw-semibold" for="gameBudget">Ngân sách (₫)</label><div class="input-group"><select class="form-select" id="gameBudgetQuick" style="max-width:112px" aria-label="Chọn nhanh ngân sách"><option value="">Tự nhập</option><option value="10000000" ${not budgetRange.available || 10000000 < budgetRange.min || 10000000 > budgetRange.max ? 'disabled' : ''}>10 triệu</option><option value="20000000" ${not budgetRange.available || 20000000 < budgetRange.min || 20000000 > budgetRange.max ? 'disabled' : ''}>20 triệu</option><option value="30000000" ${not budgetRange.available || 30000000 < budgetRange.min || 30000000 > budgetRange.max ? 'disabled' : ''}>30 triệu</option></select><input type="text" class="form-control" id="gameBudget" name="budget" data-money value="<c:out value='${not empty param.gameBudget ? param.gameBudget : param.budget}'/>" placeholder="Nhập số tiền" required></div></div><div class="col-sm-3 d-grid"><button class="btn btn-gear" type="submit">Tạo build</button></div></form></div></div><div class="small text-muted mt-2">Chọn nhanh 10, 20 hoặc 30 triệu; hoặc nhập số tiền bất kỳ từ 3.000.000 đến 500.000.000 ₫. Ngân sách là mức trần tối đa, không phải mục tiêu phải chi hết; cấu hình phụ thuộc linh kiện thực tế còn hàng và tương thích.</div>
            <div class="small mt-2 ${budgetRange.available ? 'text-success' : 'text-warning'}" aria-live="polite">
                <c:choose>
                    <c:when test="${budgetRange.available}">Ngân sách khả dụng từ <strong><fmt:formatNumber value="${budgetRange.min}" type="number" groupingUsed="true"/> đ</strong> đến <strong><fmt:formatNumber value="${budgetRange.max}" type="number" groupingUsed="true"/> đ</strong> (giá gốc, đủ 8 nhóm, còn Serial và tương thích).</c:when>
                    <c:otherwise><c:out value="${budgetRange.message}"/></c:otherwise>
                </c:choose>
            </div>
            <div id="gameHint" class="small text-muted mt-2" aria-live="polite"></div></div></div><script>function updateGameHint() {
            const g = document.getElementById('gameProfile'), b = document.getElementById('gameBudget'), h = document.getElementById('gameHint');
            if (!g || !b || !h)
                return;
            const opt = g.options[g.selectedIndex];
            const val = (g.value || '').toLowerCase();
            const minCpu = parseInt(opt && opt.dataset ? opt.dataset.minCpu : '0', 10) || 0;
            const recCpu = parseInt(opt && opt.dataset ? opt.dataset.recCpu : '0', 10) || 0;
            const minGpu = parseInt(opt && opt.dataset ? opt.dataset.minGpu : '0', 10) || 0;
            const recGpu = parseInt(opt && opt.dataset ? opt.dataset.recGpu : '0', 10) || 0;
            let focus = val.includes('cs2') || val.includes('counter-strike') ? 'Ưu tiên nhịp khung hình và CPU.' : (val.includes('valorant') || val.includes('liên minh') || val.includes('lol')) ? 'Ưu tiên cấu hình cân bằng CPU và đồ họa.' : 'Tự ghép cấu hình theo điểm CPU/GPU và ngân sách.';
            const cpuHint = recCpu > 0 ? 'CPU khuyến nghị: ' + recCpu
                    : (minCpu > 0 ? 'CPU tối thiểu: ' + minCpu : '');
            const gpuHint = recGpu > 0 ? 'GPU khuyến nghị: ' + recGpu
                    : (minGpu > 0 ? 'GPU tối thiểu: ' + minGpu : '');
            const hints = [cpuHint, gpuHint].filter(Boolean);
            if (hints.length) {
                focus += ' (' + hints.join(', ') + ').';
            }
            if (recGpu <= 0 && minGpu <= 0) {
                focus += ' Game chưa có điểm GPU tham chiếu; hệ thống sẽ chọn card theo hàng còn kho, benchmark hiện có và ngân sách.';
            }
            const budgetDigits = String(b.value || '').replace(/\D/g, '');
            const budgetText = budgetDigits
                    ? budgetDigits.replace(/\B(?=(\d{3})+(?!\d))/g, '.') + ' ₫'
                    : 'chưa nhập ngân sách';
            h.textContent = 'Build ' + opt.text + ' · ngân sách ' + budgetText + ' · mục tiêu 1080p. ' + focus + ' RAM và màn hình được chọn theo hàng còn kho; hệ thống kiểm tra socket, chuẩn DDR và nguồn.';
        }
        const gameBudgetInput = document.getElementById('gameBudget');
        const gameBudgetQuick = document.getElementById('gameBudgetQuick');
        if (gameBudgetInput) gameBudgetInput.addEventListener('input', function () {
            if (gameBudgetQuick) gameBudgetQuick.value = ['10000000','20000000','30000000'].includes(this.value.replace(/\D/g, '')) ? this.value.replace(/\D/g, '') : '';
            updateGameHint();
        });
        if (gameBudgetQuick) gameBudgetQuick.addEventListener('change', function () {
            if (this.value && gameBudgetInput) {
                gameBudgetInput.value = window.gzFormatMoney ? window.gzFormatMoney(this.value) : this.value;
                updateGameHint();
            } else if (gameBudgetInput) gameBudgetInput.focus();
        });
        if (gameBudgetInput && gameBudgetQuick) {
            const initialBudget = gameBudgetInput.value.replace(/\D/g, '');
            if (['10000000','20000000','30000000'].includes(initialBudget)) gameBudgetQuick.value = initialBudget;
        }
        updateGameHint();</script>
    <c:choose><c:when test="${empty build}"><div class="build-empty text-center p-5"><i class="fas fa-desktop fa-3x text-danger mb-3"></i><h3 class="fw-bold">Bắt đầu cấu hình mới</h3><p class="text-muted mb-4">Đặt tên cho bộ PC để dễ lưu và chia sẻ sau này.</p><form class="d-flex justify-content-center gap-2" method="post" action="${pageContext.request.contextPath}/build-pc"><input class="form-control" style="max-width:330px" name="buildName" maxlength="150" placeholder="VD: PC Gaming 25 triệu" required><button class="btn btn-gear px-4" type="submit"><i class="fas fa-plus me-1"></i>Tạo cấu hình</button></form></div></c:when><c:otherwise>
            <div class="d-flex justify-content-between align-items-center flex-wrap gap-3 mb-4"><div><div class="text-muted small mb-1">CẤU HÌNH ĐANG CHỈNH SỬA</div><h2 class="fw-bold mb-0"><c:out value="${build.buildName}" default="Cấu hình PC mới"/></h2></div><div class="d-flex gap-2 flex-wrap"><form method="post" action="${pageContext.request.contextPath}/build-pc"><input type="hidden" name="buildName" value="Cấu hình PC mới"><button class="btn btn-outline-secondary" type="submit"><i class="fas fa-plus me-1"></i>Build mới</button></form><a class="btn btn-outline-secondary" href="${pageContext.request.contextPath}/recommend-pc"><i class="fas fa-wand-magic-sparkles me-1"></i>Nhờ gợi ý</a><a class="btn btn-outline-secondary" href="${pageContext.request.contextPath}/build-export?buildId=${build.buildId}&format=csv"><i class="fas fa-file-csv me-1"></i>Xuất CSV</a><a class="btn btn-outline-success" href="${pageContext.request.contextPath}/build-export?buildId=${build.buildId}&format=xlsx"><i class="fas fa-file-excel me-1"></i>Xuất XLSX</a>
                    <form method="post" action="${pageContext.request.contextPath}/build-pc" class="d-flex gap-1 align-items-center">
                        <input type="hidden" name="action" value="saveBuild"><input type="hidden" name="buildId" value="${build.buildId}">
                        <input class="form-control form-control-sm" style="width:180px" name="buildName" maxlength="150" value="<c:out value='${build.buildName}'/>" aria-label="Tên cấu hình cần lưu">
                        <button class="btn btn-outline-success" type="submit"><i class="fas fa-save me-1"></i>Lưu</button>
                    </form>
                    <a class="btn btn-outline-primary" href="${pageContext.request.contextPath}/shared-build?token=${build.shareToken}" target="_blank" rel="noopener"><i class="fas fa-share-alt me-1"></i>Chia sẻ</a>
                    <form method="post" action="${pageContext.request.contextPath}/build-pc" onsubmit="return confirm('Bạn có chắc muốn xóa cấu hình này?');">
                        <input type="hidden" name="action" value="deleteBuild"><input type="hidden" name="buildId" value="${build.buildId}">
                        <button class="btn btn-outline-danger" type="submit"><i class="fas fa-trash me-1"></i>Xóa</button>
                    </form>
                    <form method="post" action="${pageContext.request.contextPath}/build-pc"><input type="hidden" name="action" value="addToCart"><input type="hidden" name="buildId" value="${build.buildId}"><button class="btn btn-gear" type="submit"><i class="fas fa-cart-plus me-1"></i>Bỏ vào giỏ hàng</button></form></div></div>
            <div class="row g-4"><section class="col-lg-8"><div class="card border-0 shadow-sm rounded-4"><div class="card-body p-3 p-md-4"><div class="d-flex align-items-center justify-content-between border-bottom pb-3 mb-3"><div><h5 class="fw-bold mb-1">Linh kiện cấu hình</h5><span class="small text-muted">Nhấn vào từng ô để tìm và chọn linh kiện.</span></div><span class="badge text-bg-light border text-secondary"><span id="selectedCount">0</span>/7 bắt buộc</span></div><div id="slots" class="row g-3"></div></div></div></section><aside class="col-lg-4"><div class="card border-0 shadow-sm summary-card"><div class="card-body p-4"><div class="d-flex justify-content-between"><span class="text-muted">Tạm tính</span><i class="fas fa-receipt text-danger"></i></div><div id="total" class="summary-total my-2">0 ₫</div><div class="d-flex justify-content-between small text-muted mb-2"><span>Tiến độ lắp ráp</span><span id="progressText">0/7</span></div><div class="progress mb-4"><div id="progressBar" class="progress-bar bg-danger" style="width:0%"></div></div><div id="budgetAnalysis" class="small mb-3"></div><div id="notice" class="alert alert-danger small py-2 d-none" role="alert"></div><div id="compatibility" class="alert alert-info small py-2" role="status">Kiểm tra tương thích sẽ hiện ở đây.</div><div class="border-top pt-3 small text-muted"><p class="mb-2"><i class="fas fa-shield-halved text-success me-2"></i>Giá được kiểm tra lại tại máy chủ</p><div class="mb-3"><div class="fw-semibold text-dark mb-2"><i class="fas fa-calculator text-danger me-2"></i>Tổng chi phí dự kiến</div><select id="assemblyType" class="form-select form-select-sm mb-2" onchange="loadCost()"><option value="NONE">Không đăng ký lắp ráp</option><option value="AT_STORE">Lắp tại cửa hàng (+<fmt:formatNumber value="${assemblyAtStoreFee}" type="number" groupingUsed="true"/> ₫)</option><option value="DELIVER_ASSEMBLED">Lắp sẵn và giao PC (+<fmt:formatNumber value="${assemblyDeliveryFee}" type="number" groupingUsed="true"/> ₫)</option></select><div id="costBreakdown" class="text-muted">Chọn linh kiện để xem chi phí.</div><div class="mt-1"><i class="fas fa-tags text-primary me-1"></i><a href="${pageContext.request.contextPath}/promotion">Xem khuyến mãi</a></div></div><a href="${pageContext.request.contextPath}/assembly/order">Đăng ký dịch vụ lắp ráp</a></div></div></div></aside></div>
            <div id="picker" class="modal fade picker-modal" tabindex="-1"><div class="modal-dialog modal-dialog-scrollable modal-lg"><div class="modal-content border-0 rounded-4"><div class="modal-header"><div><h5 id="dialogTitle" class="modal-title fw-bold">Chọn linh kiện</h5><span class="small text-muted">Chỉ hiển thị sản phẩm đang còn hàng.</span></div><button type="button" class="btn-close" onclick="closePicker()"></button></div><div class="modal-body"><div class="input-group mb-3"><span class="input-group-text bg-white"><i class="fas fa-search"></i></span><input id="search" class="form-control" placeholder="Tìm theo tên linh kiện"><button class="btn btn-gear" type="button" onclick="loadParts()">Tìm kiếm</button></div><div id="partList"></div></div></div></div></div>
            <div id="altModal" class="modal fade picker-modal" tabindex="-1"><div class="modal-dialog modal-dialog-scrollable modal-lg"><div class="modal-content border-0 rounded-4"><div class="modal-header"><div><h5 id="altTitle" class="modal-title fw-bold">Gợi ý thay thế</h5><span id="altCurrent" class="small text-muted"></span></div><button type="button" class="btn-close" onclick="closeAlt()"></button></div><div class="modal-body"><div class="btn-group w-100 mb-3" role="group"><button type="button" class="btn btn-outline-success" data-alt-mode="CHEAPER" onclick="loadAlt('CHEAPER')">Rẻ hơn, hiệu năng tương đương</button><button type="button" class="btn btn-outline-primary" data-alt-mode="STRONGER" onclick="loadAlt('STRONGER')">Mạnh hơn trong ngân sách dư</button><button type="button" class="btn btn-outline-danger" data-alt-mode="FIX" onclick="loadAlt('FIX')">Sửa lỗi tương thích</button></div><div id="altNotice" class="alert alert-danger small py-2 d-none"></div><div id="altList"></div></div></div></div></div>
                                </c:otherwise></c:choose>
    </div>
<c:if test="${not empty build}"><script>
    const ctx = '${pageContext.request.contextPath}', buildId =${build.buildId};
    const slots = [{id: 1, name: 'CPU', icon: 'fa-microchip', required: true}, {id: 2, name: 'Mainboard', icon: 'fa-server', required: true}, {id: 3, name: 'RAM', icon: 'fa-memory', required: true}, {id: 4, name: 'Card đồ họa', icon: 'fa-gamepad', required: true}, {id: 5, name: 'SSD', icon: 'fa-hard-drive', required: true}, {id: 6, name: 'HDD', icon: 'fa-database'}, {id: 7, name: 'Nguồn (PSU)', icon: 'fa-bolt', required: true}, {id: 8, name: 'Vỏ máy (Case)', icon: 'fa-box', required: true}, {id: 9, name: 'Tản nhiệt', icon: 'fa-fan'}, {id: 10, name: 'Màn hình', icon: 'fa-display'}, {id: 11, name: 'Phụ kiện gaming', icon: 'fa-keyboard'}];
    let selected = {}, selectedStorage = [], activeSlot = null, modal, searchTimer = null, partsRequestSeq = 0;
    const money = v => new Intl.NumberFormat('vi-VN', {maximumFractionDigits: 0}).format(v || 0) + ' ₫';
    function el(t, c, x) {
        let e = document.createElement(t);
        e.className = c || '';
        if (x !== undefined)
            e.textContent = x;
        return e
    }
    //=============================================================================================================================================
    function render() {
        let root = document.getElementById('slots');
        root.replaceChildren();
        let n = 0;
        slots.forEach(s => {
            let i = selected[s.id];
            if (s.id === 5) {
                const items = selectedStorage || [];
                if (items.length && s.required) n++;
                let col = el('div', 'col-md-6'), card = el('div', 'component-card p-3'), head = el('div', 'd-flex gap-3 align-items-start'), icon = el('div', 'component-icon');
                icon.innerHTML = '<i class="fas ' + s.icon + '"></i>';
                let info = el('div', 'flex-grow-1');
                info.append(el('div', 'name', s.name + ' *'), el('div', 'selection text-truncate', items.length ? items.length + ' ổ lưu trữ đã chọn' : 'Chưa chọn ổ lưu trữ'));
                head.append(icon, info); card.append(head);
                items.forEach(item => {
                    let line = el('div', 'd-flex justify-content-between align-items-center gap-2 border-top mt-2 pt-2');
                    let label = el('div', 'small flex-grow-1', item.name + ' · ' + money(item.price * item.quantity) + ' · SL ' + item.quantity);
                    if (item.stockShortage || item.availableQuantity < item.quantity) label.classList.add('text-danger');
                    let rm = el('button', 'btn btn-sm btn-outline-secondary', 'Xóa'); rm.type = 'button';
                    rm.onclick = ev => { ev.stopPropagation(); removePart(item.id); };
                    line.append(label, rm); card.append(line);
                });
                let foot = el('div', 'd-flex justify-content-between align-items-center mt-3 pt-2 border-top');
                const sum = items.reduce((v, item) => v + item.price * item.quantity, 0);
                foot.append(el('small', items.length ? 'text-danger fw-bold' : 'text-muted', items.length ? money(sum) : 'Chọn ổ lưu trữ'));
                let add = el('button', 'btn btn-sm btn-gear', '+ Thêm ổ cứng'); add.type = 'button';
                add.onclick = ev => { ev.stopPropagation(); openPicker(s); }; foot.append(add); card.append(foot);
                card.onclick = () => openPicker(s); col.append(card); root.append(col); return;
            }
            if (i && s.required) n++;
            let col = el('div', 'col-md-6'), card = el('div', 'component-card p-3'), head = el('div', 'd-flex gap-3 align-items-start'), icon = el('div', 'component-icon');
            icon.innerHTML = '<i class="fas ' + s.icon + '"></i>';
            let info = el('div', 'flex-grow-1');
            info.append(el('div', 'name', s.name + (s.required ? ' *' : '')), el('div', 'selection text-truncate', i ? i.name + ' · SL ' + i.quantity : 'Chưa chọn linh kiện'));
            head.append(icon, info);
            card.append(head);
            let foot = el('div', 'd-flex justify-content-between align-items-center mt-3 pt-2 border-top');
            foot.append(el('small', i ? 'text-danger fw-bold' : 'text-muted', i ? money(i.price * i.quantity) : 'Chọn ngay'));
            let b = el('button', i ? 'btn btn-sm btn-outline-danger' : 'btn btn-sm btn-gear', i ? 'Thay đổi' : 'Chọn');
            b.type = 'button';
            b.onclick = () => openPicker(s);
            foot.append(b);
            if (i) {
                let alt = el('button', 'btn btn-sm btn-outline-primary ms-2', 'Gợi ý thay');
                alt.type = 'button';
                alt.onclick = ev => {
                    ev.stopPropagation();
                    openAlt(s, i);
                };
                foot.append(alt);
            }
            if (i) {
                let rm = el('button', 'btn btn-sm text-secondary ms-2', 'Xóa');
                rm.type = 'button';
                rm.onclick = () => removePart(i.id);
                foot.append(rm)
            }
            card.append(foot);
            card.onclick = () => openPicker(s);
            col.append(card);
            root.append(col)
        });
        document.getElementById('selectedCount').textContent = n;
        document.getElementById('progressText').textContent = n + '/7';
        document.getElementById('progressBar').style.width = (n / 7 * 100) + '%'
    }
    //=============================================================================================================================================
    async function api(u, o) {
        let r = await fetch(u, o), d = await r.json();
        if (!r.ok)
            throw Error(d.error || 'Không thể xử lý yêu cầu');
        return d
    }
    function notice(m = '') {
        let n = document.getElementById('notice');
        n.textContent = m;
        n.classList.toggle('d-none', !m)
    }
    function showCompatibility(c, inventoryReady) {
        let box = document.getElementById('compatibility');
        if (!c) {
            box.className = 'alert alert-info small py-2';
            box.textContent = 'Chưa đủ linh kiện để kiểm tra tương thích.';
            return;
        }
        const missingRequired = slots.filter(s => s.required && !selected[s.id]).map(s => s.name);
        const errors = c.errors || [];
        const warnings = c.warnings || [];
        box.replaceChildren();
        box.className = 'alert small py-2 ' + (errors.length ? 'alert-danger'
                : missingRequired.length ? 'alert-info'
                : (warnings.length || !inventoryReady) ? 'alert-warning' : 'alert-success');
        errors.forEach(x => box.append(el('div', 'mb-1', 'Không tương thích: ' + x)));
        if (missingRequired.length) {
            box.append(el('div', 'mb-1 fw-semibold',
                    'Chưa đủ 7 nhóm linh kiện bắt buộc để xác nhận cấu hình. Còn thiếu: ' + missingRequired.join(', ') + '.'));
        }
        warnings.forEach(x => box.append(el('div', 'mb-1', 'Lưu ý: ' + x)));
        if (Number(c.estimatedSystemWattage) > 0) {
            box.append(el('div', 'mt-2 border-top pt-2 fw-semibold',
                    'Công suất tiêu thụ dự kiến: ' + c.estimatedSystemWattage + ' W · PSU khuyến nghị: ' + c.recommendedPsuWattage + ' W'));
        }
        if (!inventoryReady)
            box.append(el('div', 'mb-1 fw-semibold',
                    'Tồn kho đã thay đổi: một hoặc nhiều linh kiện không đủ số lượng. Hãy thay linh kiện trước khi đặt hàng.'));
        if (!errors.length && !missingRequired.length && !warnings.length) {
            box.append(el('div', '', 'Các linh kiện đã chọn tương thích theo thông số hiện có.'));
        }
        box.append(el('div', 'mt-2 border-top pt-2',
                'DDR4/DDR5 của RAM hệ thống cần khớp với Mainboard; GDDR trên card đồ họa là bộ nhớ riêng, không cần trùng chuẩn DDR của RAM.'));
    }
    function showBudgetAnalysis(d) {
        const box = document.getElementById('budgetAnalysis');
        box.replaceChildren();
        if (d.estimatedBudget == null) {
            box.append(el('div', 'text-muted', 'Chưa có ngân sách tham chiếu cho cấu hình này.'));
            return;
        }
        const remaining = d.estimatedBudget - d.totalPrice;
        const usedPercent = d.estimatedBudget > 0 ? Math.min(100, Math.round(d.totalPrice / d.estimatedBudget * 100)) : 0;
        const summary = el('div', 'alert py-2 px-3 mb-2 ' + (remaining < 0 ? 'alert-danger' : 'alert-success'));
        summary.append(el('div', 'fw-semibold', 'Ngân sách: ' + money(d.estimatedBudget)));
        summary.append(el('div', '', (remaining < 0 ? 'Vượt ' : 'Còn ') + money(Math.abs(remaining)) + ' · đã dùng ' + usedPercent + '%'));
        box.append(summary);
        if (remaining < 0) {
            const lower = el('button', 'btn btn-sm btn-outline-danger w-100 mb-2', 'Hạ cấu hình về đúng ngân sách');
            lower.type = 'button';
            lower.addEventListener('click', () => autoLowerBudget(d));
            box.append(lower);
        }
        const names = {1: 'CPU', 2: 'Mainboard', 3: 'RAM', 4: 'Card đồ họa', 5: 'SSD', 6: 'HDD', 7: 'Nguồn', 8: 'Vỏ máy', 9: 'Tản nhiệt', 10: 'Màn hình', 11: 'Phụ kiện'};
        (d.categoryTotals || []).forEach(row => {
            const percent = d.totalPrice > 0 ? Math.round(row.amount / d.totalPrice * 100) : 0;
            const line = el('div', 'd-flex justify-content-between border-bottom py-1');
            line.append(el('span', 'text-muted', names[row.categoryId] || 'Linh kiện'));
            line.append(el('span', 'fw-semibold', money(row.amount) + ' · ' + percent + '%'));
            box.append(line);
        });
    }
    async function autoLowerBudget(snapshot) {
        const budget = Number(snapshot.estimatedBudget || 0);
        if (!(budget > 0)) return;
        const button = document.querySelector('#budgetAnalysis button');
        if (button) { button.disabled = true; button.textContent = 'Đang tối ưu cấu hình…'; }
        try {
            let current = snapshot;
            const candidates = [...(snapshot.items || [])].sort((a, b) => (b.price * b.quantity) - (a.price * a.quantity));
            for (const item of candidates) {
                if (Number(current.totalPrice) <= budget) break;
                const suggestion = await api(ctx + '/api/build/suggest?buildId=' + buildId
                    + '&categoryId=' + item.categoryId + '&currentPartId=' + item.id + '&mode=CHEAPER');
                const cheaper = (suggestion.items || [])
                    .filter(x => Number(x.price) > 0 && Number(x.price) < Number(item.price))
                    .sort((a, b) => a.price - b.price);
                if (!cheaper.length) continue;
                const selectedAlternative = cheaper[0];
                current = await api(ctx + '/api/build/replace', {
                    method: 'POST',
                    headers: {'Content-Type': 'application/x-www-form-urlencoded;charset=UTF-8'},
                    body: new URLSearchParams({
                        buildId: String(buildId),
                        oldPartId: String(item.id),
                        newPartId: String(selectedAlternative.id),
                        quantity: String(item.quantity || 1)
                    })
                });
                state(current);
            }
            if (Number(current.totalPrice) > budget) {
                notice('Đã thay các linh kiện có phương án rẻ hơn tương thích và còn hàng, nhưng vẫn chưa thể đạt ngân sách. Cần tăng ngân sách hoặc thay đổi mục tiêu cấu hình.');
            } else {
                notice('Đã tự động hạ cấu hình xuống trong ngân sách ' + money(budget) + '. Tiết kiệm ' + money(Math.max(0, Number(snapshot.totalPrice) - Number(current.totalPrice))) + '. Vui lòng kiểm tra lại thông số trước khi lưu.');
            }
        } catch (error) {
            notice(error.message || 'Không thể tự động tối ưu ngân sách.');
        } finally {
            const fresh = await api(ctx + '/api/build/state?buildId=' + buildId).catch(() => null);
            if (fresh) state(fresh);
        }
    }
    function state(d) {
        selected = {};
        selectedStorage = [];
        d.items.forEach(x => {
            if (x.categoryId === 5) { selectedStorage.push(x); if (!selected[5]) selected[5] = x; }
            else selected[x.categoryId] = x;
        });
        document.getElementById('total').textContent = money(d.totalPrice);
        showCompatibility(d.compatibility, d.inventoryReady);
        showBudgetAnalysis(d);
        loadCost();
        render()
    }
    // UC 93, 129, 130, 165, 166, 167, 169: gợi ý linh kiện thay thế (rẻ hơn / mạnh hơn trong ngân sách dư / sửa lỗi tương thích)
    let altModal = null, altSlot = null, altCurrent = null;
    function openAlt(s, item) {
        altSlot = s;
        altCurrent = item;
        document.getElementById('altTitle').textContent = 'Gợi ý thay thế · ' + s.name;
        document.getElementById('altCurrent').textContent = 'Đang chọn: ' + item.name + ' · ' + money(item.price * item.quantity);
        const m = document.getElementById('altModal');
        if (!altModal && window.bootstrap)
            altModal = new bootstrap.Modal(m);
        if (altModal)
            altModal.show();
        else {
            m.style.display = 'block';
            m.classList.add('show');
        }
        loadAlt('CHEAPER');
    }
    function closeAlt() {
        if (altModal)
            altModal.hide();
        else {
            const m = document.getElementById('altModal');
            m.style.display = 'none';
            m.classList.remove('show');
        }
    }
    async function loadAlt(mode) {
        document.querySelectorAll('[data-alt-mode]').forEach(b => b.classList.toggle('active', b.dataset.altMode === mode));
        const list = document.getElementById('altList'), nt = document.getElementById('altNotice');
        nt.classList.add('d-none');
        list.replaceChildren(el('div', 'text-center py-4 text-muted', 'Đang tìm linh kiện phù hợp…'));
        try {
            const d = await api(ctx + '/api/build/suggest?buildId=' + buildId + '&categoryId=' + altSlot.id + '&currentPartId=' + altCurrent.id + '&mode=' + mode);
            list.replaceChildren();
            let hint = '';
            if (mode === 'STRONGER')
                hint = d.remainingBudget >= 0 ? 'Ngân sách còn dư: ' + money(d.remainingBudget) : 'Cấu hình chưa đặt ngân sách nên không giới hạn giá.';
            if (mode === 'FIX')
                hint = d.errorsBefore > 0 ? 'Cấu hình hiện có ' + d.errorsBefore + ' lỗi tương thích.' : 'Cấu hình hiện chưa có lỗi tương thích.';
            if (hint)
                list.append(el('div', 'small text-muted mb-2', hint));
            if (!d.items.length) {
                list.append(el('div', 'alert alert-light border mb-0', (d.message || 'Không có linh kiện thay thế phù hợp.')));
                return;
            }
            d.items.forEach(x => {
                const row = el('div', 'd-flex justify-content-between align-items-center gap-3 border rounded-3 p-3 mb-2');
                const info = el('div', 'flex-grow-1');
                info.append(el('div', 'fw-semibold', x.name));
                const diff = x.saving > 0 ? 'Tiết kiệm ' + money(x.saving) : (x.saving < 0 ? 'Tốn thêm ' + money(-x.saving) : 'Giá bằng nhau');
                const dp = x.scoreDelta > 0 ? '+' + x.scoreDelta : String(x.scoreDelta);
                let line = 'Giá cũ ' + money(altCurrent.price) + ' → giá mới ' + money(x.price) + ' · ' + diff + ' · hiệu năng ' + Number(x.performancePercent || 0).toFixed(1) + '% (' + dp + ' điểm)';
                if (mode === 'FIX')
                    line += ' · còn ' + x.errorsAfter + ' lỗi';
                info.append(el('div', 'small ' + (x.saving > 0 ? 'text-success' : 'text-muted'), line));
                const b = el('button', 'btn btn-sm btn-gear', 'Thay thế');
                b.type = 'button';
                b.onclick = () => applyAlt(x.id);
                row.append(info, b);
                list.append(row);
            });
        } catch (e) {
            list.replaceChildren();
            nt.textContent = e.message;
            nt.classList.remove('d-none');
        }
    }
    async function applyAlt(newId) {
        try {
            const body = new URLSearchParams({buildId: buildId, oldPartId: altCurrent.id, newPartId: newId, quantity: altCurrent.quantity});
            state(await api(ctx + '/api/build/replace', {method: 'POST', headers: {'Content-Type': 'application/x-www-form-urlencoded'}, body}));
            closeAlt();
        } catch (e) {
            const nt = document.getElementById('altNotice');
            nt.textContent = e.message;
            nt.classList.remove('d-none');
        }
    }
    // UC 100 + UC 170: tổng chi phí = linh kiện - khuyến mãi - combo + phí lắp ráp (server tính lại từ DB)
    async function loadCost() {
        const box = document.getElementById('costBreakdown');
        if (!box)
            return;
        try {
            const type = document.getElementById('assemblyType').value;
            const c = await api(ctx + '/api/build/cost?buildId=' + buildId + '&assemblyType=' + encodeURIComponent(type));
            box.textContent = '';
            const row = (label, value, cls) => {
                const r = el('div', 'd-flex justify-content-between' + (cls ? ' ' + cls : ''));
                r.append(el('span', '', label), el('span', 'fw-semibold', value));
                box.append(r);
            };
            row('Tạm tính linh kiện', money(c.subtotal));
            if (c.promoDiscount > 0)
                row('Khuyến mãi sản phẩm', '- ' + money(c.promoDiscount), 'text-success');
            if (c.comboDiscount > 0)
                row('Combo' + (c.comboName ? ': ' + c.comboName : ''), '- ' + money(c.comboDiscount), 'text-success');
            if (c.promoDiscount > 0 || c.comboDiscount > 0)
                row('Sau khuyến mãi', money(c.afterDiscount));
            else if (!c.fullBuild)
                box.append(el('div', 'text-muted fst-italic', 'Chọn đủ CPU, Mainboard, RAM, Nguồn để xét combo trọn bộ PC.'));
            if (c.assemblyFee > 0)
                row('Phí lắp ráp', '+ ' + money(c.assemblyFee));
            const t = el('div', 'd-flex justify-content-between border-top mt-2 pt-2 text-danger fs-6');
            t.append(el('strong', '', 'Tổng cộng'), el('strong', '', money(c.total)));
            box.append(t);
        } catch (e) {
            box.textContent = 'Không tính được chi phí: ' + e.message;
        }
    }
    
    //=============================================================================================================================================
    async function loadState() {
        try {
            notice();
            state(await api(ctx + '/api/build/state?buildId=' + buildId))
        } catch (e) {
            render();
            notice(e.message)
        }
    }
    //=============================================================================================================================================
    
    function openPicker(s) {
        activeSlot = s;
        if (searchTimer)
            clearTimeout(searchTimer);
        document.getElementById('dialogTitle').textContent = 'Chọn ' + s.name;
        document.getElementById('search').value = '';
        if (modal)
            modal.show();
        else {
            let p = document.getElementById('picker');
            p.style.display = 'block';
            p.classList.add('show')
        }
        loadParts()
    }
    function closePicker() {
        if (modal)
            modal.hide();
        else {
            let p = document.getElementById('picker');
            p.style.display = 'none';
            p.classList.remove('show')
        }
    }
    
    //=============================================================================================================================================
    async function loadParts() {
        if (!activeSlot)
            return;
        const requestSeq = ++partsRequestSeq;
        let l = document.getElementById('partList');
        l.replaceChildren(el('div', 'text-center py-4 text-muted', 'Đang tải linh kiện…'));
        try {
            let d = await api(ctx + '/api/build/parts?categoryId=' + activeSlot.id + '&q=' + encodeURIComponent(document.getElementById('search').value));
            if (requestSeq !== partsRequestSeq)
                return;
            l.replaceChildren();
            if (!d.items.length) {
                l.append(el('div', 'text-center py-4 text-muted', 'Chưa có linh kiện phù hợp hoặc còn hàng.'));
                return
            }
            d.items.forEach(p => {
                let row = el('div', 'part-row p-3 mb-2 d-flex justify-content-between align-items-center gap-3'), info = el('div', 'overflow-hidden');
                info.append(el('div', 'fw-semibold text-truncate', p.name), el('small', 'text-danger fw-bold', money(p.price)));
                let a = el('div', 'd-flex align-items-center gap-2 flex-shrink-0'), q = {value: 1};
                if (activeSlot.id === 3) {
                    let input = document.createElement('input');
                    input.type = 'number';
                    input.min = 1;
                    input.max = 32;
                    input.value = selected[3]?.quantity || 1;
                    input.className = 'form-control form-control-sm';
                    input.style.width = '64px';
                    a.append(input);
                    q = input
                }
                let selectable = p.selectable !== false && Number(p.availableQuantity || 0) > 0;
                info.append(el('div', selectable ? 'text-success small' : 'text-danger small fw-bold', (p.stockStatus || (selectable ? 'Còn hàng' : 'Hết hàng')) + ' · khả dụng ' + Number(p.availableQuantity || 0)));
                let b = el('button', selectable ? 'btn btn-sm btn-gear' : 'btn btn-sm btn-outline-secondary', selectable ? 'Chọn' : 'Hết hàng');
                b.type = 'button'; b.disabled = !selectable;
                if (selectable) b.onclick = () => choose(p.id, q.value);
                a.append(b);
                row.append(info, a);
                l.append(row)
            })
        } catch (e) {
            if (requestSeq === partsRequestSeq)
                l.replaceChildren(el('div', 'alert alert-danger mb-0', e.message))
        }
    }
    
    //=============================================================================================================================================
    async function choose(id, q) {
        try {
            notice();
            let body = new URLSearchParams({buildId, partId: id, quantity: q});
            state(await api(ctx + '/api/build/part', {method: 'POST', headers: {'Content-Type': 'application/x-www-form-urlencoded'}, body}));
            closePicker()
        } catch (e) {
            notice(e.message)
        }
    }
    async function removePart(id) {
        try {
            notice();
            let body = new URLSearchParams({buildId, partId: id});
            state(await api(ctx + '/api/build/remove', {method: 'POST', headers: {'Content-Type': 'application/x-www-form-urlencoded'}, body}))
        } catch (e) {
            notice(e.message)
        }
    }
    //=============================================================================================================================================
    document.addEventListener('DOMContentLoaded', () => {
        render();
        loadState();
        if (window.bootstrap && window.bootstrap.Modal)
            modal = new bootstrap.Modal(document.getElementById('picker'));
        const searchInput = document.getElementById('search');
        searchInput.addEventListener('input', () => {
            if (searchTimer)
                clearTimeout(searchTimer);
            searchTimer = setTimeout(() => {
                searchTimer = null;
                loadParts();
            }, 300);
        });
        searchInput.addEventListener('keydown', e => {
            if (e.key === 'Enter') {
                e.preventDefault();
                if (searchTimer)
                    clearTimeout(searchTimer);
                searchTimer = null;
                loadParts()
            }
        })
    });
    </script></c:if><jsp:include page="/views/components/consultation_widget.jsp" /><jsp:include page="/views/components/footer.jsp" />
