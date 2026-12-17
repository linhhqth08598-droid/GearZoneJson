<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@ taglib uri="jakarta.tags.core" prefix="c" %>
<%@ taglib uri="jakarta.tags.fmt" prefix="fmt" %>

<jsp:include page="/views/components/header.jsp" />

<jsp:include page="/views/components/sidebar.jsp" />
<div class="gz-page-frame gz-page-auto">
    <div class="d-flex justify-content-between align-items-center mb-4 gz-page-header">
        <h3 class="gz-page-title fw-bold mb-0"><i class="fas fa-headset text-primary me-2"></i>Hỗ trợ khách hàng</h3>
        <a href="${pageContext.request.contextPath}/home" class="btn btn-outline-secondary">
            <i class="fas fa-arrow-left me-1"></i> Về trang chủ
        </a>
    </div>

    <c:if test="${not empty sessionScope.message}">
        <div class="alert alert-success alert-dismissible fade show" role="alert">
            <i class="fas fa-check-circle me-1"></i> ${sessionScope.message}
            <button type="button" class="btn-close" data-bs-dismiss="alert"></button>
        </div>
        <c:remove var="message" scope="session"/>
    </c:if>
    <c:if test="${not empty sessionScope.error}">
        <div class="alert alert-danger alert-dismissible fade show" role="alert">
            <i class="fas fa-exclamation-circle me-1"></i> ${sessionScope.error}
            <button type="button" class="btn-close" data-bs-dismiss="alert"></button>
        </div>
        <c:remove var="error" scope="session"/>
    </c:if>

    <div class="row g-3 gz-support-layout">
        <!-- Cột trái: Thông tin liên hệ -->
        <div class="col-lg-4 mb-3">
            <div class="card shadow-sm border-0 rounded-4">
                <div class="card-body p-3">
                    <h5 class="fw-bold mb-3"><i class="fas fa-address-book text-danger me-2"></i>Thông tin liên hệ</h5>
                    <p class="text-muted mb-3" style="font-size: 13px;">
                        <c:out value="${siteContactInfo.introText}"/>
                        <c:if test="${not empty siteContactInfo.hotline}">
                            Hotline: <span class="fw-bold text-danger"><c:out value="${siteContactInfo.hotline}"/></span>
                        </c:if>
                    </p>

                    <div class="contact-block">
                        <h6><c:out value="${siteContactInfo.companyName}"/></h6>
                        <c:choose>
                            <c:when test="${not empty siteContactInfo.addresses}">
                                <c:forEach var="addr" items="${siteContactInfo.addresses}">
                                    <p class="text-secondary"><i class="fas fa-map-marker-alt me-2 text-danger"></i><c:out value="${addr}"/></p>
                                </c:forEach>
                            </c:when>
                            <c:otherwise>
                                <c:if test="${not empty siteContactInfo.address1}">
                                    <p class="text-secondary"><i class="fas fa-map-marker-alt me-2 text-danger"></i><c:out value="${siteContactInfo.address1}"/></p>
                                </c:if>
                                <c:if test="${not empty siteContactInfo.address2}">
                                    <p class="text-secondary"><i class="fas fa-map-marker-alt me-2 text-danger"></i><c:out value="${siteContactInfo.address2}"/></p>
                                </c:if>
                            </c:otherwise>
                        </c:choose>
                    </div>
                    <div class="contact-block">
                        <h6>Giờ mở cửa</h6>
                        <p><span class="text-muted">Tư vấn &amp; bán hàng:</span> <span class="fw-semibold"><c:out value="${siteContactInfo.salesHours}"/></span></p>
                        <p><span class="text-muted">Hỗ trợ kỹ thuật:</span> <span class="fw-semibold"><c:out value="${siteContactInfo.techHours}"/></span></p>
                    </div>
                    <div class="contact-block">
                        <h6>Hotline</h6>
                        <p class="text-danger fw-bold fs-5 mb-0"><i class="fas fa-phone-alt me-2"></i><c:out value="${siteContactInfo.hotline}"/></p>
                    </div>
                    <div class="contact-block">
                        <h6>Mạng xã hội &amp; chăm sóc khách hàng</h6>
                        <div class="d-flex gap-2">
                            <a href="<c:out value='${siteContactInfo.facebookUrl}'/>" class="btn btn-primary btn-sm rounded-circle p-0" style="width: 32px;" aria-label="Facebook"><i class="fab fa-facebook-f"></i></a>
                            <a href="<c:out value='${siteContactInfo.youtubeUrl}'/>" class="btn btn-danger btn-sm rounded-circle p-0" style="width: 32px;" aria-label="YouTube"><i class="fab fa-youtube"></i></a>
                            <a href="<c:out value='${siteContactInfo.chatUrl}'/>" class="btn btn-info btn-sm rounded-circle p-0 text-white" style="width: 32px;" aria-label="Telegram chăm sóc khách hàng" title="Telegram CSKH"><i class="fas fa-comment-dots"></i></a>
                        </div>
                    </div>
                </div>
            </div>
        </div>

        <!-- Cột phải: Form gửi yêu cầu + Lịch sử yêu cầu -->
        <div class="col-lg-8">
            <div class="card shadow-sm border-0 rounded-4 mb-4">
                <div class="card-body p-3">
                    <h5 class="fw-bold mb-3"><i class="fas fa-paper-plane text-primary me-2"></i>Tạo yêu cầu mới</h5>
                    <form action="${pageContext.request.contextPath}/user/support" method="POST">
                        <div class="row g-3 mb-3">
                            <div class="col-md-7">
                                <label class="form-label fw-semibold">Loại yêu cầu</label>
                                <select name="type" class="form-select" required>
                                    <option value="TECH_SUPPORT">Hỗ trợ kỹ thuật</option>
                                    <option value="COMPLAINT">Khiếu nại</option>
                                    <option value="PRODUCT_REPORT">Báo cáo sản phẩm lỗi</option>
                                </select>
                            </div>
                            <div class="col-md-5">
                                <label class="form-label fw-semibold">Mức ưu tiên</label>
                                <select name="priority" class="form-select">
                                    <option value="LOW">Thấp (LOW)</option>
                                    <option value="NORMAL" selected>Bình thường (NORMAL)</option>
                                    <option value="HIGH">Cao (HIGH)</option>
                                </select>
                            </div>
                        </div>
                        <div class="row g-3 mb-3">
                            <div class="col-md-6">
                                <label class="form-label fw-semibold">Mã nhu cầu (tùy chọn)</label>
                                <input type="number" name="requirementId" class="form-control" min="1" placeholder="VD: 12">
                            </div>
                            <div class="col-md-6">
                                <label class="form-label fw-semibold">Mã PC hiện tại (tùy chọn)</label>
                                <input type="text" id="currentPcSearch" class="form-control" list="currentPcOptionsList" autocomplete="off" placeholder="Chọn hoặc nhập ID PC...">
                                <input type="hidden" id="currentPcIdValue" name="currentPcId">
                                <datalist id="currentPcOptionsList">
                                    <c:forEach var="pc" items="${currentPcOptions}">
                                        <option value="#PC-${pc.id} - <c:out value='${pc.label}'/> (${pc.status})" data-id="${pc.id}"></option>
                                    </c:forEach>
                                </datalist>
                                <div id="currentPcValidation" class="form-text text-muted">Chọn PC trong danh sách hoặc nhập trực tiếp mã số.</div>
                            </div>
                        </div>
                        <div class="mb-3">
<label class="form-label fw-semibold">Build ID (t&#249;y ch&#7885;n)</label>
<input type="text" id="buildSearch" class="form-control" list="buildOptionsList" autocomplete="off" value="${prefillBuildId}" placeholder="Chọn hoặc nhập ID / tên cấu hình...">
<input type="hidden" id="buildIdValue" name="buildId" value="${prefillBuildId}">
<datalist id="buildOptionsList">
    <c:forEach var="b" items="${buildOptions}">
        <option value="#Build-${b.id} - <c:out value='${b.name}'/> (<fmt:formatNumber value="${b.totalPrice}" maxFractionDigits="0"/> đ)" data-id="${b.id}"></option>
    </c:forEach>
</datalist>
<div id="buildValidation" class="form-text text-muted">Gõ tên cấu hình, giá hoặc mã ID để lọc danh sách; có thể nhập thẳng mã số.</div>
</div>
<div class="mb-3">
                            <label class="form-label fw-semibold">Tiêu đề</label>
                            <input type="text" name="subject" class="form-control" required placeholder="VD: Máy không lên nguồn...">
                        </div>
                        <div class="mb-4">
                            <label class="form-label fw-semibold">Nội dung chi tiết</label>
                            <textarea name="content" class="form-control" rows="4" required placeholder="Mô tả chi tiết vấn đề bạn gặp phải..."></textarea>
                        </div>
                        <button type="submit" class="btn btn-primary w-100">Gửi yêu cầu</button>
                    </form>
                </div>
            </div>

            <div class="card shadow-sm border-0 rounded-4">
                <div class="card-body p-4">
                    <h5 class="fw-bold mb-4">Lịch sử yêu cầu</h5>

                    <c:choose>
                        <c:when test="${empty tickets}">
                            <p class="text-muted fst-italic text-center py-4">Bạn chưa gửi yêu cầu hỗ trợ nào.</p>
                        </c:when>
                        <c:otherwise>
                            <div class="accordion" id="ticketAccordion">
                                <c:forEach var="t" items="${tickets}" varStatus="status">
                                    <div class="accordion-item mb-2 border rounded-3 overflow-hidden">
                                        <h2 class="accordion-header" id="heading-${t.ticketId}">
                                            <button class="accordion-button collapsed fw-bold text-dark" type="button" data-bs-toggle="collapse" data-bs-target="#collapse-${t.ticketId}">
                                                <div class="d-flex justify-content-between w-100 me-3">
                                                    <span><c:out value='${t.subject}'/></span>
                                                    <span class="badge
                                                        <c:choose>
                                                            <c:when test="${t.status == 'OPEN'}">bg-warning text-dark</c:when>
                                                            <c:when test="${t.status == 'RESOLVED'}">bg-success</c:when>
                                                            <c:otherwise>bg-secondary</c:otherwise>
                                                        </c:choose>
                                                    ">${t.status}</span>
                                                </div>
                                            </button>
                                        </h2>
                                        <div id="collapse-${t.ticketId}" class="accordion-collapse collapse" data-bs-parent="#ticketAccordion">
                                            <div class="accordion-body bg-light">
                                                <p class="mb-2"><strong>Mã Ticket:</strong> #${t.ticketCode}</p>
                                                <p class="mb-2"><strong>Loại:</strong> <c:out value="${not empty ticketTypeLabels[t.ticketType] ? ticketTypeLabels[t.ticketType] : t.ticketType}"/></p>
                                                <p class="mb-3"><strong>Nội dung:</strong> <c:out value='${t.content}'/></p>
                                                <small class="text-muted fst-italic d-block mb-3">
                                                    <i class="far fa-clock me-1"></i> Ngày gửi: <fmt:formatDate value="${t.createdAt}" pattern="dd/MM/yyyy HH:mm"/>
                                                </small>
                                                <div class="border-top pt-3">
                                                    <div class="fw-semibold small mb-2">Trao đổi trong ticket:</div>
                                                    <c:set var="msgs" value="${ticketMessagesMap[t.ticketId]}"/>
                                                    <c:choose>
                                                        <c:when test="${empty msgs}">
                                                            <div class="text-muted small mb-2">Chưa có tin nhắn phản hồi.</div>
                                                        </c:when>
                                                        <c:otherwise>
                                                            <div class="d-flex flex-column gap-2 mb-3" data-user-chat-messages="${t.ticketId}" data-chat-endpoint="${pageContext.request.contextPath}/user/support">
                                                                <c:forEach var="m" items="${msgs}">
                                                                    <div class="p-2 bg-white border rounded-3 small">
                                                                        <div class="d-flex justify-content-between text-muted mb-1">
                                                                            <span><c:out value="${not empty m.senderType ? (m.senderType == 'STAFF' ? 'Nhân viên' : 'Bạn') : 'Người gửi'}"/>: <c:out value="${not empty m.senderName ? m.senderName : m.senderId}"/></span>
                                                                            <span><fmt:formatDate value="${m.createdAt}" pattern="dd/MM/yyyy HH:mm"/></span>
                                                                        </div>
                                                                        <div><c:out value='${m.message}'/></div>
                                                                    </div>
                                                                </c:forEach>
                                                            </div>
                                                        </c:otherwise>
                                                    </c:choose>
                                                    <form action="${pageContext.request.contextPath}/user/support" method="post" class="d-flex gap-2">
                                                        <input type="hidden" name="action" value="sendMessage">
                                                        <input type="hidden" name="ticketId" value="${t.ticketId}">
                                                        <input type="text" name="message" class="form-control form-control-sm" required placeholder="Nhập tin nhắn bổ sung...">
                                                        <button type="submit" class="btn btn-sm btn-primary text-nowrap">Gửi</button>
                                                    </form>
                                                </div>
                                            </div>
                                        </div>
                                    </div>
                                </c:forEach>
                            </div>
                        </c:otherwise>
                    </c:choose>
                </div>
            </div>
        </div>
    </div>
<script>
(function () {
    function wirePicker(inputId, hiddenId, listId, helpId, prefix) {
        var input = document.getElementById(inputId);
        var hidden = document.getElementById(hiddenId);
        var list = document.getElementById(listId);
        var help = document.getElementById(helpId);
        if (!input || !hidden || !list) return;
        var options = Array.prototype.slice.call(list.querySelectorAll('option'));
        function findById(id) {
            return options.find(function (option) { return option.dataset.id === String(id); });
        }
        function sync() {
            var raw = input.value.trim();
            var match = options.find(function (option) { return option.value === raw; });
            if (match) {
                hidden.value = match.dataset.id || '';
                if (help) help.textContent = 'Đã chọn mã ' + prefix + hidden.value + '.';
                return true;
            }
            if (/^\d+$/.test(raw)) {
                hidden.value = raw;
                if (help) help.textContent = 'Đã nhập mã ' + prefix + raw + '; hệ thống sẽ kiểm tra quyền sở hữu khi gửi.';
                return true;
            }
            hidden.value = '';
            if (help) help.textContent = raw
                ? 'Hãy chọn một kết quả trong danh sách hoặc nhập chính xác mã số.'
                : 'Có thể bỏ trống hoặc gõ để tìm trong danh sách.';
            return !raw;
        }
        input.addEventListener('input', sync);
        input.addEventListener('change', sync);
        if (/^\d+$/.test(input.value.trim())) {
            var initial = findById(input.value.trim());
            if (initial) input.value = initial.value;
            sync();
        }
        var form = input.closest('form');
        if (form) form.addEventListener('submit', function (event) {
            if (!sync()) { event.preventDefault(); input.focus(); }
        });
    }
    wirePicker('buildSearch', 'buildIdValue', 'buildOptionsList', 'buildValidation', 'Build-');
    wirePicker('currentPcSearch', 'currentPcIdValue', 'currentPcOptionsList', 'currentPcValidation', 'PC-');
})();
</script>

<script>document.addEventListener("DOMContentLoaded",function(){var id=new URLSearchParams(location.search).get("openTicket");if(id){var el=document.getElementById("collapse-"+id);if(el&&window.bootstrap){bootstrap.Collapse.getOrCreateInstance(el,{toggle:false}).show();setTimeout(function(){el.scrollIntoView({behavior:"smooth",block:"center"});},150);}}});</script>
<script>
(function(){
 function render(box,rows){
  box.innerHTML='';
  rows.forEach(function(m){
   var item=document.createElement('div');item.className='p-2 bg-white border rounded-3 small';
   var meta=document.createElement('div');meta.className='d-flex justify-content-between text-muted mb-1';
   var who=document.createElement('span');who.textContent=(m.senderType==='STAFF'?'Nhân viên - ':'Bạn - ')+(m.senderName||('#'+m.senderId));
   var when=document.createElement('span');when.textContent=m.createdAt?new Date(m.createdAt).toLocaleString('vi-VN'):'';
   meta.appendChild(who);meta.appendChild(when);
   var body=document.createElement('div');body.style.whiteSpace='pre-wrap';body.textContent=m.message||'';
   item.appendChild(meta);item.appendChild(body);
   if(m.attachmentUrl){var a=document.createElement('a');a.href=m.attachmentUrl;a.target='_blank';a.rel='noopener';a.textContent='Mở tệp đính kèm';item.appendChild(a);}
   box.appendChild(item);
  });
 }
 async function poll(){
  document.querySelectorAll('[data-user-chat-messages]').forEach(async function(box){
   var id=box.getAttribute('data-user-chat-messages'),base=box.getAttribute('data-chat-endpoint');
   try{var r=await fetch(base+'?action=messages&ticketId='+encodeURIComponent(id),{cache:'no-store'});if(r.ok)render(box,await r.json());}catch(e){}
  });
 }
 poll();setInterval(poll,3000);
})();
</script>
<style>.gz-support-layout .card{height:auto}.gz-support-layout .card-body{padding:1rem!important}.gz-support-layout .form-label{margin-bottom:.35rem}</style>
</div><%-- /gz-page-frame --%>
<jsp:include page="/views/components/footer.jsp" />
