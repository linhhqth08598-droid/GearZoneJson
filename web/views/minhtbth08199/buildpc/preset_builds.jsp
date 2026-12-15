<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@taglib prefix="c" uri="jakarta.tags.core"%>
<%@taglib prefix="fmt" uri="jakarta.tags.fmt"%>
<jsp:include page="/views/components/header.jsp"/>
<jsp:include page="/views/components/sidebar.jsp"/>
<div class="gz-page-frame gz-page-auto">

<div class="container py-3">
    <div class="d-flex justify-content-between align-items-center flex-wrap gap-2 mb-3 gz-page-header">
        <div>
            <h3 class="gz-page-title fw-bold mb-0"><i class="fas fa-clipboard-list text-danger me-2"></i>Cấu hình mẫu có sẵn</h3>
            <small class="text-muted">Chọn nhanh theo nhu cầu, ngân sách, game hoặc khả năng nâng cấp. Mẫu được ghép từ hàng đang còn trong kho.</small>
        </div>
        <a href="${pageContext.request.contextPath}/recommend-pc" class="btn btn-outline-secondary btn-sm">
            <i class="fas fa-wand-magic-sparkles me-1"></i>Nhờ gợi ý theo nhu cầu riêng
        </a>
    </div>

    <c:if test="${not empty sessionScope.recommendError}">
        <div class="alert alert-warning"><c:out value="${sessionScope.recommendError}"/></div>
        <c:remove var="recommendError" scope="session"/>
    </c:if>
    <c:if test="${refreshing}">
        <div class="alert alert-info py-2 small">Hệ thống đang cập nhật cấu hình mẫu từ kho. Trang sẽ tự tải lại sau 5 giây để hiển thị các mẫu mới.</div>
        <script>window.setTimeout(function(){ window.location.reload(); }, 5000);</script>
    </c:if>

    <form method="get" action="${pageContext.request.contextPath}/build-presets" class="gz-filterbar card border-0 shadow-sm rounded-4 mb-4">
        <div class="card-body row g-3 align-items-end">
            <div class="col-lg-2 col-md-4 col-6">
                <label class="form-label small mb-1">Loại mẫu</label>
                <select name="type" class="form-select">
                    <c:forEach var="t" items="${types}">
                        <option value="${t.key}" ${fType == t.key ? 'selected' : ''}><c:out value="${t.value}"/></option>
                    </c:forEach>
                </select>
            </div>
            <div class="col-lg-2 col-md-4 col-6">
                <label class="form-label small mb-1">Nhu cầu</label>
                <select name="purpose" class="form-select">
                    <option value="">Tất cả</option>
                    <c:forEach var="p" items="${purposes}">
                        <option value="${p.key}" ${fPurpose == p.key ? 'selected' : ''}><c:out value="${p.value}"/></option>
                    </c:forEach>
                </select>
            </div>
            <div class="col-lg-3 col-md-6">
                <label class="form-label small mb-1" for="presetBudget">Ngân sách (₫)</label>
                <div class="input-group">
                    <select id="presetBudget" class="form-select" style="max-width:105px" aria-label="Chọn nhanh ngân sách">
                        <option value="">Tự nhập</option>
                        <option value="10000000">10 triệu</option>
                        <option value="20000000">20 triệu</option>
                        <option value="30000000">30 triệu</option>
                    </select>
                    <input type="text" id="presetBudgetInput" name="budget" data-money class="form-control"
                           value="<c:out value='${fBudget}'/>" placeholder="Tùy ý">
                </div>
            </div>
            <div class="col-lg-2 col-md-4 col-6">
                <label class="form-label small mb-1">Game</label>
                <select name="game" class="form-select">
                    <option value="">Tất cả</option>
                    <c:forEach var="g" items="${games}">
                        <option value="${g.gameId}" ${fGame == g.gameId.toString() ? 'selected' : ''}><c:out value="${g.gameName}"/></option>
                    </c:forEach>
                </select>
            </div>
            <div class="col-lg-3 col-md-6 d-flex gap-2 gz-filter-actions">
                <button type="submit" class="btn btn-danger"><i class="fas fa-filter me-1"></i>Lọc</button>
                <a href="${pageContext.request.contextPath}/build-presets" class="btn btn-outline-secondary" title="Làm mới bộ lọc" aria-label="Làm mới bộ lọc"><i class="fas fa-sync-alt"></i></a>
            </div>
            <div class="col-12 small text-muted">Chọn nhanh 10, 20 hoặc 30 triệu; hoặc nhập số tiền bất kỳ từ 3.000.000 đến 500.000.000 ₫. Để trống để xem tất cả.</div>
        </div>
    </form>

    <c:choose>
        <c:when test="${empty presets}">
            <div class="text-center text-muted py-5">
                <i class="fas fa-box-open fa-2x mb-2"></i>
                <div>Chưa có cấu hình mẫu phù hợp bộ lọc. Hãy đổi bộ lọc hoặc dùng "Nhờ gợi ý theo nhu cầu riêng".</div>
            </div>
        </c:when>
        <c:otherwise>
            <div class="row g-3">
                <c:forEach var="v" items="${presets}">
                    <div class="col-lg-4 col-md-6">
                        <div class="card h-100 border-0 shadow-sm rounded-4">
                            <div class="card-body d-flex flex-column">
                                <div class="d-flex justify-content-between align-items-start gap-2 mb-1">
                                    <span class="fw-bold"><c:out value="${v.row.name}"/></span>
                                    <c:if test="${v.row.type == 'UPGRADABLE'}"><span class="badge text-bg-success">Dễ nâng cấp</span></c:if>
                                </div>
                                <div class="fs-4 fw-bold text-danger"><fmt:formatNumber value="${v.row.totalPrice}" pattern="#,##0"/> ₫</div>
                                <div class="small text-muted mb-1">
                                    Ngân sách <fmt:formatNumber value="${v.row.budget / 1000000}" pattern="#,##0"/> triệu
                                    <c:if test="${not empty v.tierName}"> · <c:out value="${v.tierName}"/></c:if>
                                </div>
                                <div class="small text-muted mb-2">
                                    Điểm hiệu năng ${v.row.performanceScore}
                                    <c:if test="${v.perMillion > 0}"> · <fmt:formatNumber value="${v.perMillion}" pattern="#,##0.0"/> điểm/triệu</c:if>
                                </div>
                                <c:if test="${not empty v.headroom}">
                                    <div class="small text-success mb-2"><i class="fas fa-arrow-up-right-dots me-1"></i><c:out value="${v.headroom}"/></div>
                                </c:if>
                                <ul class="list-unstyled small flex-grow-1 mb-3">
                                    <c:forEach var="p" items="${v.parts}">
                                        <li class="d-flex justify-content-between gap-2 border-bottom py-1">
                                            <span class="text-truncate"><c:out value="${p.partName}"/></span>
                                            <span class="text-nowrap"><fmt:formatNumber value="${p.unitPrice}" pattern="#,##0"/> ₫</span>
                                        </li>
                                    </c:forEach>
                                </ul>
                                <form method="post" action="${pageContext.request.contextPath}/build-presets">
                                    <input type="hidden" name="presetId" value="${v.row.buildId}">
                                    <button class="btn btn-danger w-100"><i class="fas fa-screwdriver-wrench me-1"></i>Dùng cấu hình này</button>
                                </form>
                            </div>
                        </div>
                    </div>
                </c:forEach>
            </div>
        </c:otherwise>
    </c:choose>
</div>

<script>
(function () {
    var quick = document.getElementById('presetBudget');
    var input = document.getElementById('presetBudgetInput');
    if (!quick || !input) return;
    function digits(v) { return String(v || '').replace(/\D/g, ''); }
    function syncQuick() {
        var value = digits(input.value);
        quick.value = ['10000000','20000000','30000000'].includes(value) ? value : '';
    }
    quick.addEventListener('change', function () {
        if (this.value) input.value = window.gzFormatMoney ? window.gzFormatMoney(this.value) : this.value;
        else input.focus();
    });
    input.addEventListener('input', syncQuick);
    syncQuick();
})();
</script>
</div><%-- /gz-page-frame --%>
<jsp:include page="/views/components/footer.jsp"/>
