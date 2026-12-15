<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@taglib prefix="c" uri="jakarta.tags.core"%>
<%@taglib prefix="fmt" uri="jakarta.tags.fmt"%>
<jsp:include page="/views/components/header.jsp" />
<jsp:include page="/views/components/sidebar.jsp" />
<div class="gz-page-frame gz-page-auto">
<div class="container py-4 py-lg-5">
  <div class="build-hero gz-build-hero gz-page-banner p-4 p-md-5 rounded-4 text-white mb-4" style="background:linear-gradient(125deg,#151d2e,#29446c)">
   <div class="gz-build-hero-copy position-relative"><span class="badge text-bg-danger mb-2">GEARZONE PC BUILDER</span><h1 class="gz-page-title fw-bold mb-2">Tìm cấu hình phù hợp</h1><p class="mb-0 text-white-50">Cho GearZone biết mục đích sử dụng và ngân sách để được gợi ý cấu hình.</p></div>
   <div class="gz-build-consult"><a href="${pageContext.request.contextPath}/build-presets" class="btn btn-outline-light btn-sm"><i class="fas fa-clipboard-list me-1"></i>Xem cấu hình mẫu có sẵn</a></div>
  </div>
  <c:if test="${not empty error}"><div class="alert alert-danger"><c:out value="${error}"/></div></c:if>
  <div class="card border-0 shadow-sm rounded-4"><div class="card-body p-4 p-md-5">
   <h3 class="fw-bold mb-1">Nhu cầu sử dụng</h3><p class="text-muted mb-4">Dành cho mọi nhu cầu. Chọn game nếu muốn ưu tiên benchmark FPS theo game.</p>
   <form id="recommendWizard" method="post" action="${pageContext.request.contextPath}/recommend-pc"><div class="d-flex align-items-center gap-2 mb-3" id="wizardProgress"><span class="badge text-bg-danger" id="wizardStepLabel">B&#432;&#7899;c 1/3</span><div class="progress flex-grow-1" style="height:7px"><div id="wizardProgressBar" class="progress-bar bg-danger" style="width:33.33%"></div></div></div><div class="row g-3">
    <div class="col-md-6" data-wizard-step="1"><label class="form-label fw-semibold">Mục đích chính *</label><select class="form-select" name="purpose" required>
     <option value="gaming" ${param.purpose == 'gaming' ? 'selected' : ''}>Gaming</option><option value="design" ${param.purpose == 'design' ? 'selected' : ''}>Đồ họa / thiết kế</option><option value="office" ${param.purpose == 'office' ? 'selected' : ''}>Văn phòng</option><option value="streaming" ${param.purpose == 'streaming' ? 'selected' : ''}>Livestream</option><option value="video" ${param.purpose == 'video' ? 'selected' : ''}>Dựng phim / video</option>
    </select></div>
    <div class="col-md-6" data-wizard-step="1"><label class="form-label fw-semibold">Ngân sách (₫) *</label><input class="form-control" type="text" inputmode="numeric" data-money id="budgetInput" name="budget" value="${param.budget}" placeholder="VD: 20.000.000" required><div class="form-text">Từ 3.000.000 đến 500.000.000 đồng.</div>
        <div class="small mt-2 ${budgetRange.available ? 'text-success' : 'text-warning'}" aria-live="polite">
            <c:choose>
                <c:when test="${budgetRange.available}">Ngân sách khả dụng từ <strong><fmt:formatNumber value="${budgetRange.min}" type="number" groupingUsed="true"/> đ</strong> đến <strong><fmt:formatNumber value="${budgetRange.max}" type="number" groupingUsed="true"/> đ</strong> (giá gốc, đủ 8 nhóm, còn Serial và tương thích).</c:when>
                <c:otherwise><c:out value="${budgetRange.message}"/></c:otherwise>
            </c:choose>
        </div>
    </div>
   <div class="col-md-6" data-wizard-step="1"><label class="form-label fw-semibold">Game muốn chơi <span class="text-muted fw-normal">(tùy chọn, tối đa 5)</span></label>
    <div class="recommend-game-list" id="recommendGameList">
     <c:choose>
      <c:when test="${not empty games}">
       <c:forEach var="g" items="${games}">
        <label class="recommend-game-option"><input class="form-check-input recommend-game-checkbox" type="checkbox" name="gameProfiles" value="${g.gameName}"><c:out value="${g.gameName}"/></label>
       </c:forEach>
      </c:when>
      <c:otherwise>
       <div class="small text-muted py-2 px-1">Chưa có game nào trong /admin/game.</div>
      </c:otherwise>
     </c:choose>
    </div>
    <div class="form-text">Đánh dấu game muốn chơi. Game có trong kho benchmark sẽ giúp xếp hạng VGA theo FPS; game chưa có dữ liệu vẫn dùng làm tiêu chí tư vấn.</div><div class="small text-danger mt-1 d-none" id="recommendGameLimit">Bạn chỉ có thể chọn tối đa 5 game.</div></div>
   <div class="col-md-6" data-wizard-step="2"><label class="form-label fw-semibold">Độ phân giải mục tiêu</label><select class="form-select" name="resolution"><option value="1080p" ${param.resolution == '1440p' || param.resolution == '2K' || param.resolution == '4K' ? '' : 'selected'}>1080p</option><option value="1440p" ${param.resolution == '1440p' ? 'selected' : ''}>1440p</option><option value="2K" ${param.resolution == '2K' ? 'selected' : ''}>2K</option><option value="4K" ${param.resolution == '4K' ? 'selected' : ''}>4K</option></select></div>
    <div class="col-md-6" data-wizard-step="2"><label class="form-label fw-semibold">Tần số quét màn hình mong muốn</label><select class="form-select" name="fps" required><c:forEach var="hz" items="${fpsOptions}"><option value="${hz}" ${param.fps == hz ? 'selected' : ''}><c:out value="${hz}"/> Hz</option></c:forEach></select><div class="form-text">Chọn Hz của màn hình. Cấu hình sẽ kèm màn hình còn hàng đạt ít nhất mức Hz này. FPS là số khung hình/giây do CPU và VGA tạo ra, được hiển thị riêng theo benchmark.</div></div>
   <div class="col-md-6" data-wizard-step="2"><label class="form-label fw-semibold">RAM mong muốn</label><select class="form-select" name="ram" required><c:forEach var="ramSize" items="${ramOptions}"><option value="${ramSize}" ${param.ram == ramSize ? 'selected' : ''}><c:out value="${ramSize}"/> GB</option></c:forEach></select><div class="form-text">Cấu hình sẽ chọn đúng dung lượng RAM này.</div></div>
   <div class="col-md-6" data-wizard-step="2"><label class="form-label fw-semibold">Dung lượng SSD tối thiểu</label><select class="form-select" name="storageGb"><option value="0">Không ưu tiên</option><c:forEach var="capacity" items="${ssdStorageOptions}"><option value="${capacity}" ${param.storageGb == capacity ? 'selected' : ''}><c:out value="${capacity}"/> GB trở lên</option></c:forEach></select><div class="form-text">Chỉ đề xuất SSD còn hàng có dung lượng đạt mức đã chọn.</div></div>
   <div class="col-md-6" data-wizard-step="3"><label class="form-label fw-semibold">Mức đồ họa tham khảo</label><select class="form-select" name="graphicsPreset"><option value="LOW" ${param.graphicsPreset == 'LOW' ? 'selected' : ''}>Thấp</option><option value="MEDIUM" ${param.graphicsPreset == 'MEDIUM' ? 'selected' : ''}>Trung bình</option><option value="HIGH" ${empty param.graphicsPreset || param.graphicsPreset == 'HIGH' ? 'selected' : ''}>Cao</option><option value="ULTRA" ${param.graphicsPreset == 'ULTRA' ? 'selected' : ''}>Ultra</option></select></div>
   <div class="col-md-6" data-wizard-step="3"><label class="form-label fw-semibold">Phong cách thiết kế</label><select class="form-select" name="designStyle"><option value="ANY" ${empty param.designStyle || param.designStyle == 'ANY' ? 'selected' : ''}>Không ưu tiên</option><option value="MINIMAL" ${param.designStyle == 'MINIMAL' ? 'selected' : ''}>Tối giản</option><option value="BLACK" ${param.designStyle == 'BLACK' ? 'selected' : ''}>Tông đen</option><option value="WHITE" ${param.designStyle == 'WHITE' ? 'selected' : ''}>Tông trắng</option><option value="RGB" ${param.designStyle == 'RGB' ? 'selected' : ''}>RGB</option></select></div>
    <div class="col-md-6" data-wizard-step="3"><label class="form-label fw-semibold">Ưu tiên</label><select class="form-select" name="priority"><option value="balanced" ${param.priority == 'gpu' || param.priority == 'cpu' || param.priority == 'cost' ? '' : 'selected'}>Cân bằng</option><option value="gpu" ${param.priority == 'gpu' ? 'selected' : ''}>Hiệu năng đồ họa</option><option value="cpu" ${param.priority == 'cpu' ? 'selected' : ''}>Hiệu năng CPU</option><option value="cost" ${param.priority == 'cost' ? 'selected' : ''}>Tối ưu chi phí</option></select></div>
    <div class="col-12" data-wizard-step="3"><div class="form-check"><input class="form-check-input" type="checkbox" name="rgb" value="true" id="rgb" ${param.rgb == 'true' ? 'checked' : ''}><label class="form-check-label" for="rgb">Ưu tiên linh kiện có RGB</label></div></div>
    <div class="col-12 d-flex justify-content-between align-items-center mt-4"><button class="btn btn-outline-secondary" type="button" id="wizardPrev" disabled>Quay l&#7841;i</button><button class="btn btn-gear" type="button" id="wizardNext">Ti&#7871;p theo</button><button class="btn btn-danger btn-lg px-4 d-none" type="submit" id="wizardSubmit"><i class="fas fa-wand-magic-sparkles me-2"></i>Nhận gợi ý cấu hình</button></div>
   </div></form>
  </div></div>
  <c:if test="${not empty recommendationOptions}">
   <c:if test="${not empty optimizedMessage}"><div class="alert alert-success"><c:out value="${optimizedMessage}"/></div></c:if>
   <div class="mt-4"><div class="d-flex justify-content-between align-items-end flex-wrap gap-2 mb-3"><div><h2 class="h4 fw-bold mb-1">Chọn phương án cấu hình</h2><p class="text-muted mb-0">So sánh các cách phân bổ cùng ngân sách. Build chỉ được lưu khi bạn chọn.</p></div><span class="badge text-bg-light border">${recommendationOptions.size()} phương án</span></div>
    <div class="row g-3"><c:forEach var="option" items="${recommendationOptions}" varStatus="loop"><div class="col-lg-4"><div class="card h-100 border-0 shadow-sm rounded-4"><div class="card-body d-flex flex-column"><span class="badge text-bg-danger align-self-start mb-2"><c:out value="${option.label}"/></span><div class="fs-4 fw-bold text-danger"><fmt:formatNumber value="${option.totalPrice}" type="number" groupingUsed="true"/> ₫</div><div class="small text-muted mb-1"><c:out value="${option.partsSummaryText}"/></div><div class="small text-muted mb-1">Tiêu chí: <c:out value="${option.specsSummary}"/> · ${option.partCount} món · <c:out value="${option.categoryCountSummary}"/> · <c:out value="${option.stockStatusSummary}"/> · <c:out value="${option.averagePartPriceText}"/> · <c:out value="${option.discountedCountSummary}"/> · <c:out value="${option.originalTotalSummary}"/></div><div class="small text-muted mb-1"><c:out value="${option.priorityBadgeText}"/> · <c:out value="${option.purposeSummary}"/> · <c:out value="${option.purposeSummaryText}"/> · <c:out value="${option.graphicsPresetText}"/> · <c:out value="${option.resolutionSummary}"/> · <c:out value="${option.resolutionPresetSummary}"/> · <c:out value="${option.ramTargetSummary}"/> · <c:out value="${option.storageTargetSummary}"/></div><div class="small text-muted mb-1"><c:out value="${option.benchmarkSummary}"/></div><div class="small fw-semibold text-primary mb-1"><c:out value="${option.performanceSummary}"/></div><div class="small text-muted mb-1"><c:out value="${option.styleSummary}"/> · <c:out value="${option.stylePreferenceSummary}"/> · <c:out value="${option.rgbCountSummary}"/> · <c:out value="${option.rgbPreferenceSummary}"/></div><div class="small text-muted mb-1"><c:out value="${option.totalPriceSummaryText}"/> · <c:out value="${option.budgetCapSummaryText}"/> · Phân khúc: <c:out value="${option.tierLabel}"/></div><div class="small text-muted mb-1">Tỷ trọng lớn nhất: <c:out value="${option.dominantCategory}"/> · <c:out value="${option.budgetUtilizationText}"/> · <c:out value="${option.budgetUtilizationRatioSummary}"/> · <c:out value="${option.budgetRemainingRatioSummary}"/></div>
<div class="small fw-semibold mt-2 mb-1">Phân bổ ngân sách theo nhóm linh kiện</div><c:forEach var="allocation" items="${option.budgetAllocationPercentages}"><div class="d-flex align-items-center gap-2 small mb-1"><span class="text-muted" style="width:82px"><c:out value="${allocation.key}"/></span><div class="progress flex-grow-1" role="progressbar" aria-label="Tỷ trọng ${allocation.key}" aria-valuemin="0" aria-valuemax="100" aria-valuenow="${allocation.value}" style="height:8px"><div class="progress-bar" style="width:${allocation.value}%"></div></div><span class="text-muted text-end" style="width:36px"><c:out value="${allocation.value}"/>%</span></div></c:forEach><div class="small text-muted mb-1"><c:out value="${option.highestPricePartSummary}"/> · <c:out value="${option.cheapestPartSummary}"/> · <c:out value="${option.priceSpreadSummary}"/></div><div class="small mb-1 ${option.overBudget ? 'text-danger fw-semibold' : 'text-success'}"><c:out value="${option.budgetSummaryLine}"/> · <c:out value="${option.budgetMatchStatusText}"/></div><div class="small text-secondary mb-2">Gợi ý: <c:out value="${option.upgradeAdvice}"/> · <c:out value="${option.upgradePlanNote}"/></div><c:if test="${option.overBudget}"><div class="alert alert-warning py-1 px-2 small mb-2">Vượt ngân sách <fmt:formatNumber value="${option.totalPrice - option.budget}" type="number" groupingUsed="true"/> ₫</div></c:if><ul class="list-unstyled small flex-grow-1 mb-3"><c:forEach var="part" items="${option.parts}"><li class="d-flex justify-content-between gap-2 border-bottom py-2"><span class="text-truncate"><c:out value="${part.partName}"/></span><span class="text-nowrap"><fmt:formatNumber value="${part.salePrice != null ? part.salePrice : part.basePrice}" type="number" groupingUsed="true"/> ₫</span></li></c:forEach></ul><form method="post" action="${pageContext.request.contextPath}/recommend-pc" class="mb-2"><input type="hidden" name="action" value="optimizeBudgetOption"><input type="hidden" name="optionIndex" value="${loop.index}"><label class="form-label small text-muted mb-1">Ngân sách mục tiêu để tối ưu lại</label><div class="input-group"><input type="number" class="form-control form-control-sm" name="targetBudget" min="3000000" max="500000000" step="100000" value="${option.budget}" required><button class="btn btn-outline-primary btn-sm" type="submit">Tối ưu về mức này</button></div></form><form method="post" action="${pageContext.request.contextPath}/recommend-pc"><input type="hidden" name="action" value="chooseOption"><input type="hidden" name="optionIndex" value="${loop.index}"><button class="btn btn-danger w-100"><c:out value="${option.buildActionLabel}"/></button></form></div></div></div></c:forEach></div>
   </div>
  </c:if>
</div>
<style>
.btn-gear{background:#ff4757;border-color:#ff4757;color:#fff}
.btn-gear:hover,.btn-gear:focus{background:#e53b4d;border-color:#e53b4d;color:#fff}
.recommend-game-list{border:1px solid #dce3ec;border-radius:.65rem;background:#f8fafc;padding:.35rem .55rem}
.recommend-game-list.is-scrollable{max-height:240px;overflow-y:auto}
.recommend-game-option{display:flex;align-items:center;gap:.55rem;padding:.45rem .35rem;border-radius:.4rem;cursor:pointer}
.recommend-game-option:hover{background:#eef2f7}
.recommend-game-option .form-check-input{margin:0;flex:0 0 auto}
</style>
<script>
(function () {
    const wizard = document.getElementById('recommendWizard');
    if (wizard) {
        let currentStep = 1;
        const stepItems = Array.from(wizard.querySelectorAll('[data-wizard-step]'));
        const prev = document.getElementById('wizardPrev');
        const next = document.getElementById('wizardNext');
        const submit = document.getElementById('wizardSubmit');
        const label = document.getElementById('wizardStepLabel');
        const bar = document.getElementById('wizardProgressBar');
        function renderWizardStep() {
            stepItems.forEach(item => { item.hidden = Number(item.dataset.wizardStep) !== currentStep; });
            prev.disabled = currentStep === 1;
            next.classList.toggle('d-none', currentStep === 3);
            submit.classList.toggle('d-none', currentStep !== 3);
            label.textContent = String.fromCharCode(66,432,7899,99) + ' ' + currentStep + '/3';
            bar.style.width = (currentStep / 3 * 100) + '%';
        }
        function validateWizardStep() {
            if (currentStep === 1) {
                const budget = document.getElementById('budgetInput');
                const digits = budget ? budget.value.replace(/\D/g, '') : '';
                const amount = digits ? Number(digits) : 0;
                let message = '';
                if (!digits) message = 'Vui lòng nhập ngân sách.';
                else if (!Number.isSafeInteger(amount) || amount < 3000000 || amount > 500000000) {
                    message = 'Ngân sách phải từ 3.000.000 đến 500.000.000 đồng.';
                }
                if (budget) {
                    budget.setCustomValidity(message);
                    if (message) { budget.reportValidity(); return false; }
                }
            }
            const visible = stepItems.filter(item => Number(item.dataset.wizardStep) === currentStep);
            for (const item of visible) {
                const fields = Array.from(item.querySelectorAll('input,select,textarea')).filter(field => field.required);
                for (const field of fields) {
                    if (!field.checkValidity()) { field.reportValidity(); return false; }
                }
            }
            return true;
        }
        next.addEventListener('click', () => {
            if (!validateWizardStep()) return;
            currentStep = Math.min(3, currentStep + 1);
            renderWizardStep();
        });
        prev.addEventListener('click', () => {
            currentStep = Math.max(1, currentStep - 1);
            renderWizardStep();
        });
        wizard.addEventListener('submit', event => {
            if (currentStep !== 3) { event.preventDefault(); return; }
            if (!wizard.checkValidity()) { event.preventDefault(); wizard.reportValidity(); }
        });
        renderWizardStep();
    }
    const gameList = document.getElementById('recommendGameList');
    if (gameList) {
        const gameBoxes = Array.from(gameList.querySelectorAll('.recommend-game-checkbox'));
        const limitMessage = document.getElementById('recommendGameLimit');
        gameList.classList.toggle('is-scrollable', gameBoxes.length >= 6);
        gameBoxes.forEach(function (box) {
            box.addEventListener('change', function () {
                if (gameBoxes.filter(function (item) { return item.checked; }).length > 5) {
                    box.checked = false;
                    limitMessage.classList.remove('d-none');
                } else {
                    limitMessage.classList.add('d-none');
                }
            });
        });
    }
    const budgetInput = document.getElementById('budgetInput');
    if (!budgetInput) return;
    function formatDots(raw) {
        const digits = (raw || '').replace(/\D+/g, '');
        if (!digits) return '';
        return digits.replace(/\B(?=(\d{3})+(?!\d))/g, '.');
    }
    budgetInput.value = formatDots(budgetInput.value);
    budgetInput.addEventListener('input', function () {
        this.value = formatDots(this.value);
        this.setCustomValidity('');
    });
    if (budgetInput.form) {
        budgetInput.form.addEventListener('submit', function () {
            budgetInput.value = (budgetInput.value || '').replace(/\D+/g, '');
        });
    }
})();
</script>
</div><%-- /gz-page-frame --%>
<jsp:include page="/views/components/footer.jsp" />
