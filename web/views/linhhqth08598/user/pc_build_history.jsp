<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@ taglib uri="jakarta.tags.core" prefix="c" %>
<%@ taglib uri="jakarta.tags.fmt" prefix="fmt" %>

<jsp:include page="/views/components/header.jsp" />
<jsp:include page="/views/components/sidebar.jsp" />
<div class="gz-page-frame gz-page-auto">

<div>
    <div class="d-flex justify-content-between align-items-center mb-4 gz-page-header">
        <h3 class="gz-page-title fw-bold mb-0"><i class="fas fa-desktop text-primary me-2"></i>Lịch sử cấu hình PC</h3>
        <a href="${pageContext.request.contextPath}/build-pc" class="btn btn-outline-primary">
            <i class="fas fa-plus me-1"></i> Tạo cấu hình mới
        </a>
    </div>

    <c:if test="${not empty sessionScope.message}">
        <div class="alert alert-success alert-dismissible fade show">
            <i class="fas fa-check-circle me-1"></i> <c:out value="${sessionScope.message}"/>
            <button type="button" class="btn-close" data-bs-dismiss="alert"></button>
        </div>
        <c:remove var="message" scope="session"/>
    </c:if>
    <c:if test="${not empty sessionScope.error}">
        <div class="alert alert-danger alert-dismissible fade show">
            <i class="fas fa-exclamation-circle me-1"></i> <c:out value="${sessionScope.error}"/>
            <button type="button" class="btn-close" data-bs-dismiss="alert"></button>
        </div>
        <c:remove var="error" scope="session"/>
    </c:if>

    <c:if test="${not empty buildHistoryList and not guestMode}">
        <form id="bulkDeleteForm" method="POST" action="${pageContext.request.contextPath}/user/pc-build-history"
              class="card card-body border-0 shadow-sm mb-3" data-gz-confirm="Bạn có chắc chắn muốn xóa tất cả cấu hình đã chọn? Link chia sẻ của các cấu hình này cũng sẽ bị thu hồi.">
            <input type="hidden" name="action" value="bulkDelete">
            <div class="d-flex flex-wrap align-items-center gap-3">
                <button type="button" class="btn btn-outline-secondary btn-sm" id="selectAllBuilds">Chọn tất cả</button>
                <span class="small text-muted" id="selectedBuildCount">Đã chọn 0 cấu hình</span>
                <button type="submit" class="btn btn-danger btn-sm ms-auto" id="bulkDeleteButton" disabled><i class="fas fa-trash me-1"></i>Xóa các mục đã chọn</button>
            </div>
        </form>
    </c:if>

    <c:choose>
        <c:when test="${empty buildHistoryList}">
            <div class="text-center py-5 bg-white rounded-4 shadow-sm">
                <img src="https://cdn-icons-png.flaticon.com/512/1067/1067357.png" alt="Empty" style="width: 120px; opacity: 0.5;" class="mb-3">
                <h5 class="text-muted">Bạn chưa có cấu hình PC nào được lưu.</h5>
                <p class="text-muted mb-4">Hãy thử sức với công cụ Build PC để tạo cho mình một dàn máy ưng ý nhé!</p>
                <a href="${pageContext.request.contextPath}/build-pc" class="btn btn-primary px-4 py-2" style="border-radius: 8px;">Build PC ngay</a>
            </div>
        </c:when>
        <c:otherwise>
            <div class="gz-build-history-grid">
                <c:forEach var="build" items="${buildHistoryList}">
                    <div class="gz-build-history-item">
                        <div class="card shadow-sm border-0 rounded-4 h-100">
                            <div class="card-body p-3">
                                <c:if test="${not guestMode}">
                                    <label class="form-check d-inline-flex align-items-center gap-2 mb-3">
                                        <input class="form-check-input js-build-select" type="checkbox" name="buildIds" value="${build.buildId}" form="bulkDeleteForm" aria-label="Chọn cấu hình ${build.buildId}">
                                        <span class="small text-muted">Chọn cấu hình này</span>
                                    </label>
                                </c:if>
                                <div class="d-flex justify-content-between align-items-start mb-3">
                                    <h5 class="fw-bold text-dark mb-0"><c:out value="${build.buildName}"/></h5>
                                    <c:choose>
                                        <c:when test="${build.status == 'SAVED'}"><span class="badge bg-success">Đã lưu</span></c:when>
                                        <c:otherwise><span class="badge bg-warning text-dark">Bản nháp</span></c:otherwise>
                                    </c:choose>
                                </div>
                                <div class="mb-2"><span class="badge bg-light text-primary border">#Build-${build.buildId}</span></div>

                                <p class="text-muted mb-2" style="font-size: 14px;">
                                    <i class="far fa-calendar-alt me-1"></i> Ngày tạo: <fmt:formatDate value="${build.createdAt}" pattern="dd/MM/yyyy HH:mm"/>
                                </p>

                                <div class="small text-muted mb-1">Tổng giá linh kiện (chưa giảm giá)</div>
                                <h4 class="text-danger fw-bold mb-2">
                                    <fmt:formatNumber value="${build.totalPrice}" maxFractionDigits="0" type="number"/> ₫
                                </h4>
                                <c:if test="${build.promoDiscount > 0 or build.comboDiscount > 0}">
                                    <div class="small text-success mb-1">
                                        <c:if test="${build.promoDiscount > 0}">Khuyến mãi sản phẩm: -<fmt:formatNumber value="${build.promoDiscount}" maxFractionDigits="0"/> ₫<br></c:if>
                                        <c:if test="${build.comboDiscount > 0}">Giảm giá combo: -<fmt:formatNumber value="${build.comboDiscount}" maxFractionDigits="0"/> ₫<br></c:if>
                                    </div>
                                    <div class="d-flex justify-content-between align-items-center border-top pt-2 mb-3">
                                        <span class="fw-semibold">Thành tiền sau khuyến mãi</span>
                                        <span class="fw-bold text-success"><fmt:formatNumber value="${build.discountedTotalPrice}" maxFractionDigits="0" type="number"/> ₫</span>
                                    </div>
                                </c:if>

                                <button class="btn btn-outline-secondary btn-sm w-100 mb-3" type="button" data-bs-toggle="collapse" data-bs-target="#details-${build.buildId}" aria-expanded="false">
                                    <i class="fas fa-list me-1"></i> Xem chi tiết linh kiện
                                </button>

                                <div class="collapse" id="details-${build.buildId}">
                                    <c:if test="${empty build.details}"><p class="text-muted small">Cấu hình chưa có linh kiện.</p></c:if>
                                    <ul class="list-group list-group-flush mb-3">
                                        <c:forEach var="detail" items="${build.details}">
                                            <li class="list-group-item d-flex justify-content-between align-items-center px-0">
                                                <div>
                                                    <span class="fw-semibold"><c:out value="${detail.partName}"/></span>
                                                    <small class="text-muted">x${detail.quantity}</small>
                                                </div>
                                                <span class="text-danger fw-bold">
                                                    <fmt:formatNumber value="${detail.unitPrice}" maxFractionDigits="0" type="number"/> ₫
                                                </span>
                                            </li>
                                        </c:forEach>
                                    </ul>
                                </div>
                            </div>

                        <div class="card-footer bg-white border-top-0 pb-3 d-flex flex-wrap gap-2 justify-content-end">
                            <c:choose>
                                <c:when test="${build.status != 'SAVED'}">
                                    <a href="${pageContext.request.contextPath}/build-pc?buildId=${build.buildId}" class="btn btn-outline-primary btn-sm">
                                        <i class="fas fa-eye me-1"></i> Xem / sửa
                                    </a>

                                    <button type="button" class="btn btn-success btn-sm js-name-modal" data-bs-toggle="modal" data-bs-target="#nameModal"
                                            data-mode="save" data-id="${build.buildId}" data-name="<c:out value='${build.buildName}'/>">
                                        <i class="fas fa-save me-1"></i> Lưu cấu hình
                                    </button>
                                </c:when>
                                <c:otherwise>
                                    <a href="${pageContext.request.contextPath}/build-pc?buildId=${build.buildId}" class="btn btn-outline-primary btn-sm" title="Mở cấu hình đã lưu để thêm, xóa hoặc thay linh kiện">
                                        <i class="fas fa-edit me-1"></i> Sửa cấu hình
                                    </a>

                                    <button type="button" class="btn btn-outline-secondary btn-sm js-share-create" data-id="${build.buildId}" title="Tạo link mới và tự động thu hồi link cũ">
                                        <i class="fas fa-share-alt me-1"></i> Chia sẻ
                                    </button>
                                    <button type="button" class="d-none js-share-open" data-bs-toggle="modal" data-bs-target="#shareModal"
                                            data-id="${build.buildId}" data-token="${build.shareToken}" aria-hidden="true" tabindex="-1">Mở chia sẻ</button>
                                    <button type="button" class="btn btn-outline-secondary btn-sm js-name-modal" data-bs-toggle="modal" data-bs-target="#nameModal"
                                            data-mode="rename" data-id="${build.buildId}" data-name="<c:out value='${build.buildName}'/>" title="Đổi tên">
                                        <i class="fas fa-pen"></i>
                                    </button>

                                    <button type="button" class="btn btn-outline-warning btn-sm js-review-btn" data-bs-toggle="modal" data-bs-target="#reviewModal"
                                            data-id="${build.buildId}" data-rating="${build.reviewRating}" data-comment="<c:out value='${build.reviewComment}'/>">
                                        <i class="fas fa-star me-1"></i> <c:choose><c:when test="${empty build.reviewRating}">Đánh giá</c:when><c:otherwise>${build.reviewRating}/5</c:otherwise></c:choose>
                                    </button>
                                </c:otherwise>
                            </c:choose>

                                <form action="${pageContext.request.contextPath}/user/pc-build-history" method="POST" class="d-inline">
                                    <input type="hidden" name="action" value="duplicate">
                                    <input type="hidden" name="buildId" value="${build.buildId}">
                                    <button type="submit" class="btn btn-outline-secondary btn-sm" title="Sao chép cấu hình"><i class="far fa-copy"></i></button>
                                </form>
                                <form action="${pageContext.request.contextPath}/upgrade-pc" method="POST" class="d-inline">
                                    <input type="hidden" name="action" value="fromHistory">
                                    <input type="hidden" name="historyBuildId" value="${build.buildId}">
                                    <input type="hidden" name="historyUpgradeBudget" value="10000000">
                                    <button type="submit" class="btn btn-outline-success btn-sm" title="Dùng cấu hình này làm PC hiện tại để nâng cấp">
                                        <i class="fas fa-arrow-up-right-dots me-1"></i>Nâng cấp PC này
                                    </button>
                                </form>
                                <form action="${pageContext.request.contextPath}/user/pc-build-history" method="POST" class="d-inline"
                                      onsubmit="return confirm('Xóa cấu hình này? Link chia sẻ của nó cũng sẽ không còn dùng được.');">
                                    <input type="hidden" name="action" value="delete">
                                    <input type="hidden" name="buildId" value="${build.buildId}">
                                    <button type="submit" class="btn btn-outline-danger btn-sm" title="Xóa"><i class="fas fa-trash"></i></button>
                                </form>
                            </div>
                        </div>
                    </div>
                </c:forEach>
            </div>
        </c:otherwise>
    </c:choose>
</div>

<!-- ===== Modal Lưu / Đổi tên ===== -->
<div class="modal fade" id="nameModal" tabindex="-1" aria-hidden="true">
    <div class="modal-dialog modal-dialog-centered">
        <form class="modal-content" action="${pageContext.request.contextPath}/user/pc-build-history" method="POST">
            <input type="hidden" name="action" id="nm_action">
            <input type="hidden" name="buildId" id="nm_id">
            <div class="modal-header">
                <h5 class="modal-title fw-bold" id="nm_title"></h5>
                <button type="button" class="btn-close" data-bs-dismiss="modal"></button>
            </div>
            <div class="modal-body">
                <label class="form-label">Tên cấu hình</label>
                <input type="text" name="buildName" id="nm_name" class="form-control" required maxlength="150" placeholder="VD: PC Gaming 20 triệu">
            </div>
            <div class="modal-footer">
                <button type="button" class="btn btn-outline-secondary" data-bs-dismiss="modal">Hủy</button>
                <button type="submit" class="btn btn-primary">Xác nhận</button>
            </div>
        </form>
    </div>
</div>

<!-- ===== Modal Chia sẻ ===== -->

<div class="modal fade" id="reviewModal" tabindex="-1" aria-hidden="true">
    <div class="modal-dialog modal-dialog-centered">
        <form class="modal-content" action="${pageContext.request.contextPath}/review" method="POST">
            <input type="hidden" name="action" value="reviewBuild">
            <input type="hidden" name="buildId" id="rv_id">
            <div class="modal-header">
                <h5 class="modal-title fw-bold">Đánh giá cấu hình</h5>
                <button type="button" class="btn-close" data-bs-dismiss="modal"></button>
            </div>
            <div class="modal-body">
                <label class="form-label fw-semibold">Số sao</label>
                <select name="rating" id="rv_rating" class="form-select mb-3">
                    <option value="5">5 - Rất hài lòng</option><option value="4">4 - Hài lòng</option>
                    <option value="3">3 - Bình thường</option><option value="2">2 - Chưa tốt</option><option value="1">1 - Rất tệ</option>
                </select>
                <label class="form-label fw-semibold">Nhận xét</label>
                <textarea name="comment" id="rv_comment" class="form-control" rows="3" maxlength="2000"></textarea>
            </div>
            <div class="modal-footer">
                <button type="button" class="btn btn-outline-secondary" data-bs-dismiss="modal">Hủy</button>
                <button type="submit" class="btn btn-primary">Gửi đánh giá</button>
            </div>
        </form>
    </div>
</div>
<script>
    (function () {
        var boxes = Array.prototype.slice.call(document.querySelectorAll('.js-build-select'));
        var selectAll = document.getElementById('selectAllBuilds');
        var count = document.getElementById('selectedBuildCount');
        var remove = document.getElementById('bulkDeleteButton');
        function refreshSelection() {
            var selected = boxes.filter(function (box) { return box.checked; }).length;
            if (count) count.textContent = 'Đã chọn ' + selected + ' cấu hình';
            if (remove) remove.disabled = selected === 0;
            if (selectAll) selectAll.textContent = boxes.length > 0 && selected === boxes.length ? 'Bỏ chọn tất cả' : 'Chọn tất cả';
        }
        boxes.forEach(function (box) { box.addEventListener('change', refreshSelection); });
        if (selectAll) selectAll.addEventListener('click', function () {
            var shouldSelect = boxes.some(function (box) { return !box.checked; });
            boxes.forEach(function (box) { box.checked = shouldSelect; });
            refreshSelection();
        });
        refreshSelection();
    })();

    document.querySelectorAll('.js-review-btn').forEach(function (b) {
        b.addEventListener('click', function () {
            document.getElementById('rv_id').value = b.dataset.id;
            document.getElementById('rv_rating').value = b.dataset.rating || '5';
            document.getElementById('rv_comment').value = b.dataset.comment || '';
        });
    });
</script>

<div class="modal fade" id="shareModal" tabindex="-1" aria-hidden="true">
    <div class="modal-dialog modal-dialog-centered">
        <div class="modal-content">
            <div class="modal-header">
                <h5 class="modal-title fw-bold"><i class="fas fa-share-alt me-2"></i>Chia sẻ cấu hình</h5>
                <button type="button" class="btn-close" data-bs-dismiss="modal"></button>
            </div>
            <div class="modal-body">
                <p class="text-muted small">Bất kỳ ai có link đều <b>xem</b> được cấu hình này (không sửa được và không thấy thông tin liên hệ của bạn).</p>
                <div class="input-group mb-2">
                    <input type="text" id="sh_link" class="form-control" readonly>
                    <button type="button" class="btn btn-primary" id="sh_copy"><i class="far fa-copy me-1"></i> Sao chép</button>
                </div>
                <div id="sh_copied" class="text-success small d-none"><i class="fas fa-check me-1"></i>Đã sao chép link!</div>
                <div class="mt-3 pt-3 border-top text-center">
                    <div class="small fw-semibold text-muted mb-2"><i class="fas fa-qrcode me-1"></i>Mã QR chia sẻ cấu hình</div>
                    <div id="sh_qr_box" class="d-flex justify-content-center align-items-center" style="min-height: 190px;"></div>
                    <div id="sh_qr_caption" class="small text-muted mt-1 text-break"></div>
                </div>
            </div>
            <div class="modal-footer justify-content-between">
                <form action="${pageContext.request.contextPath}/user/pc-build-history" method="POST"
                      onsubmit="return confirm('Tạo link mới? Link cũ sẽ không còn dùng được.');">
                    <input type="hidden" name="action" value="regenerate">
                    <input type="hidden" name="buildId" id="sh_id">
                    <button type="submit" class="btn btn-outline-danger btn-sm"><i class="fas fa-sync-alt me-1"></i> Tạo link mới (thu hồi link cũ)</button>
                </form>
                <button type="button" class="btn btn-outline-secondary" data-bs-dismiss="modal">Đóng</button>
            </div>
        </div>
    </div>
</div>

<script>
    (function () {
        var base = window.location.origin + "${pageContext.request.contextPath}/build-share?token=";

        // Modal lưu / đổi tên
        document.getElementById('nameModal').addEventListener('show.bs.modal', function (ev) {
            var b = ev.relatedTarget; if (!b) return;
            var save = b.dataset.mode === 'save';
            document.getElementById('nm_action').value = save ? 'save' : 'rename';
            document.getElementById('nm_title').textContent = save ? 'Lưu cấu hình PC' : 'Đổi tên cấu hình';
            document.getElementById('nm_id').value = b.dataset.id;
            document.getElementById('nm_name').value = b.dataset.name;
        });

        // Mỗi lần bấm Chia sẻ đều cấp token mới và thu hồi token cũ trước khi hiện link.
        document.querySelectorAll('.js-share-create').forEach(function (button) {
            button.addEventListener('click', function () {
                var form = document.createElement('form');
                form.method = 'POST';
                form.action = '${pageContext.request.contextPath}/user/pc-build-history';
                var action = document.createElement('input'); action.type = 'hidden'; action.name = 'action'; action.value = 'regenerate';
                var buildId = document.createElement('input'); buildId.type = 'hidden'; buildId.name = 'buildId'; buildId.value = button.dataset.id;
                form.appendChild(action); form.appendChild(buildId); document.body.appendChild(form); form.submit();
            });
        });

        // Modal chia sẻ
        var shareModalEl = document.getElementById('shareModal');
        function renderShareQr(url) {
            var box = document.getElementById('sh_qr_box');
            var cap = document.getElementById('sh_qr_caption');
            if (!box) return;
            var targetUrl = String(url || '').trim();
            if (cap) cap.textContent = targetUrl;
            if (!targetUrl) {
                box.replaceChildren();
                return;
            }
            var img = document.createElement('img');
            img.alt = 'Mã QR chia sẻ cấu hình';
            img.width = 180;
            img.height = 180;
            img.setAttribute('data-qr-url', targetUrl);
            img.className = 'border rounded-3 bg-white p-1';
            var qrBase = ['https://api.qrserver.com/v1/create-qr-code/', 'https://chart.googleapis.com/chart'];
            img.src = qrBase[0] + '?size=180x180&margin=12&data=' + encodeURIComponent(targetUrl);
            img.onerror = function () {
                if (img.dataset.fallbackDone) return;
                img.dataset.fallbackDone = '1';
                img.src = qrBase[1] + '?cht=qr&chs=180x180&choe=UTF-8&chl=' + encodeURIComponent(targetUrl);
            };
            box.replaceChildren(img);
        }
        shareModalEl.addEventListener('show.bs.modal', function (ev) {
            var b = ev.relatedTarget; if (!b) return;
            var fullLink = base + b.dataset.token;
            document.getElementById('sh_id').value = b.dataset.id;
            document.getElementById('sh_link').value = fullLink;
            document.getElementById('sh_copied').classList.add('d-none');
            renderShareQr(fullLink);
        });
        document.getElementById('sh_copy').addEventListener('click', function () {
            var input = document.getElementById('sh_link');
            var done = function () { document.getElementById('sh_copied').classList.remove('d-none'); };
            if (navigator.clipboard && window.isSecureContext) {
                navigator.clipboard.writeText(input.value).then(done);
            } else { input.select(); document.execCommand('copy'); done(); }
        });

        // Sau khi tạo link mới: tự mở lại hộp chia sẻ của cấu hình đó
        var m = window.location.search.match(/[?&]share=(\d+)/);
        if (m) {
            var btn = document.querySelector('.js-share-open[data-id="' + m[1] + '"]');
            if (btn) btn.click();
            history.replaceState(null, '', window.location.pathname);
        }
    })();
</script>

<style>.gz-build-history-grid{display:grid;grid-template-columns:repeat(3,minmax(0,1fr));gap:12px}.gz-build-history-item{min-width:0}.gz-build-history-item .card-body{padding:14px!important}.gz-build-history-item .card-footer{padding:0 14px 14px!important}@media(max-width:1000px){.gz-build-history-grid{grid-template-columns:repeat(2,minmax(0,1fr))}}@media(max-width:650px){.gz-build-history-grid{grid-template-columns:1fr}}</style>
</div><%-- /gz-page-frame --%>
<jsp:include page="/views/components/footer.jsp" />
