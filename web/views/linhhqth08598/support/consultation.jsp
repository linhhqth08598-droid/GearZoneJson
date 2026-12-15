<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@ taglib uri="jakarta.tags.core" prefix="c" %>
<%@ taglib uri="jakarta.tags.fmt" prefix="fmt" %>
<%@ taglib uri="jakarta.tags.functions" prefix="fn" %>
<jsp:include page="/views/components/header.jsp" />
<jsp:include page="/views/components/sidebar.jsp" />
<div class="gz-page-frame gz-page-auto">
<style>
.gz-consult-wrap{max-width:1180px;margin:24px auto}.gz-chat-card{border:1px solid #e2e8f0;border-radius:18px;overflow:hidden;background:#fff;box-shadow:0 8px 28px rgba(15,23,42,.06);margin-bottom:22px}
.gz-chat-head{padding:16px 20px;background:#f8fafc;border-bottom:1px solid #e2e8f0;display:flex;justify-content:space-between;gap:12px;align-items:center}
.gz-chat-log{height:360px;overflow-y:auto;padding:20px;background:#f1f5f9;display:flex;flex-direction:column;gap:12px}
.gz-chat-row{display:flex}.gz-chat-row.mine{justify-content:flex-end}.gz-chat-bubble{max-width:min(78%,680px);padding:10px 14px;border-radius:16px;background:#fff;border:1px solid #e2e8f0;box-shadow:0 1px 2px #00000008}.gz-chat-row.mine .gz-chat-bubble{background:#dbeafe;border-color:#bfdbfe;border-bottom-right-radius:5px}.gz-chat-row.theirs .gz-chat-bubble{border-bottom-left-radius:5px}
.gz-chat-meta{font-size:12px;color:#64748b;margin-bottom:5px;display:flex;gap:12px;justify-content:space-between}.gz-chat-text{white-space:pre-wrap;overflow-wrap:anywhere;font-size:14px;color:#1e293b}
.gz-chat-compose{padding:14px 16px;background:#fff;border-top:1px solid #e2e8f0;display:flex;align-items:flex-end;gap:10px}.gz-chat-compose textarea{resize:none;min-height:46px;max-height:140px;border-radius:14px;padding:11px 14px}.gz-chat-compose button{height:46px;border-radius:13px;white-space:nowrap}
.gz-chat-empty{padding:40px;text-align:center;color:#64748b}
</style>
<div class="container-fluid gz-consult-wrap">
    <div class="d-flex justify-content-between align-items-center flex-wrap gap-2 mb-3 gz-page-header">
        <div><h2 class="gz-page-title fw-bold mb-1"><i class="fas fa-comments text-primary me-2"></i>Tư vấn trực tiếp</h2><div class="text-muted">Trò chuyện trực tiếp với nhân viên về cấu hình PC, nâng cấp và linh kiện.</div></div>
        <c:if test="${empty tickets}"><button class="btn btn-primary" type="button" data-bs-toggle="collapse" data-bs-target="#newConsultation"><i class="fas fa-plus me-1"></i> Bắt đầu tư vấn</button></c:if>
    </div>
    <c:if test="${not empty sessionScope.message}"><div class="alert alert-success alert-dismissible fade show"><c:out value="${sessionScope.message}"/><button type="button" class="btn-close" data-bs-dismiss="alert"></button></div><c:remove var="message" scope="session"/></c:if>
    <c:if test="${not empty sessionScope.error}"><div class="alert alert-danger alert-dismissible fade show"><c:out value="${sessionScope.error}"/><button type="button" class="btn-close" data-bs-dismiss="alert"></button></div><c:remove var="error" scope="session"/></c:if>

    <c:if test="${empty tickets}"><div class="collapse show mb-3" id="newConsultation">
        <div class="card border-0 shadow-sm rounded-4"><div class="card-body p-4">
            <h5 class="fw-bold mb-3">Mở cuộc trò chuyện mới</h5>
            <form method="post" action="${pageContext.request.contextPath}/user/consultation">
                <div class="row g-3">
                    <div class="col-md-4"><label class="form-label fw-semibold">Nội dung tư vấn</label>
                        <select name="type" class="form-select">
                            <option value="BUILD_CONSULTING" ${prefillType eq 'BUILD_CONSULTING' ? 'selected' : ''}>Tư vấn cấu hình Build PC</option>
                            <option value="UPGRADE_CONSULTING" ${prefillType eq 'UPGRADE_CONSULTING' ? 'selected' : ''}>Tư vấn nâng cấp PC</option>
                            <option value="PART_QUESTION" ${prefillType eq 'PART_QUESTION' ? 'selected' : ''}>Tư vấn linh kiện</option>
                            <option value="CONSULTATION" ${prefillType eq 'CONSULTATION' ? 'selected' : ''}>Tư vấn khác</option>
                        </select>
                    </div>
                    <div class="col-md-8"><label class="form-label fw-semibold">Tiêu đề</label><input name="subject" class="form-control" required maxlength="200" placeholder="Ví dụ: Tư vấn cấu hình PC chơi game"></div>
                    <div class="col-12"><label class="form-label fw-semibold">Tin nhắn đầu tiên</label><textarea name="content" class="form-control" rows="3" required placeholder="Bạn đang cần tư vấn điều gì?"></textarea></div>
                    <input type="hidden" name="priority" value="NORMAL">
                    <input type="hidden" name="buildId" value="${prefillBuildId}">
                    <div class="col-12"><button class="btn btn-primary"><i class="fas fa-paper-plane me-1"></i> Mở cuộc trò chuyện</button></div>
                </div>
            </form>
        </div></div>
    </div></c:if>

    <h5 class="fw-bold mb-3">Cuộc trò chuyện của bạn <span class="badge bg-primary">${fn:length(tickets)}</span></h5>
    <c:choose>
        <c:when test="${empty tickets}"><div class="gz-chat-card gz-chat-empty"><i class="far fa-comments fa-3x mb-3"></i><div>Bạn chưa có cuộc trò chuyện tư vấn nào.</div><div class="small mt-1">Nhấn “Bắt đầu tư vấn” để nhắn tin với nhân viên.</div></div></c:when>
        <c:otherwise>
            <c:forEach var="t" items="${tickets}">
                <section class="gz-chat-card" id="consult-${t.ticketId}">
                    <div class="gz-chat-head">
                        <div><div class="fw-bold"><c:out value="${t.subject}"/></div><div class="small text-muted">#<c:out value="${t.ticketCode}"/> · <c:out value="${t.ticketType}"/> · <fmt:formatDate value="${t.createdAt}" pattern="dd/MM/yyyy HH:mm"/></div></div>
                        <span class="badge ${t.status eq 'IN_PROGRESS' ? 'bg-primary' : (t.status eq 'OPEN' ? 'bg-warning text-dark' : 'bg-secondary')}">${t.status}</span>
                    </div>
                    
                    <div class="gz-chat-log" data-chat-messages="${t.ticketId}" data-chat-endpoint="${pageContext.request.contextPath}/user/consultation">
                        <c:forEach var="m" items="${ticketMessagesMap[t.ticketId]}">
                            <div class="gz-chat-row ${m.senderType eq 'CUSTOMER' ? 'mine' : 'theirs'}"><div class="gz-chat-bubble">
                                <div class="gz-chat-meta"><strong><c:out value="${not empty m.senderName ? m.senderName : (m.senderType eq 'STAFF' ? 'Nhân viên' : 'Bạn')}"/></strong><span><fmt:formatDate value="${m.createdAt}" pattern="HH:mm dd/MM"/></span></div>
                                <div class="gz-chat-text"><c:out value="${m.message}"/></div>
                                <c:if test="${not empty m.attachmentUrl}"><a href="<c:out value='${m.attachmentUrl}'/>" target="_blank" rel="noopener">Mở tệp đính kèm</a></c:if>
                            </div></div>
                        </c:forEach>
                    </div>
                    <form class="gz-chat-compose" method="post" action="${pageContext.request.contextPath}/user/consultation" data-chat-send>
                        <input type="hidden" name="action" value="sendMessage"><input type="hidden" name="ajax" value="1"><input type="hidden" name="ticketId" value="${t.ticketId}">
                        <textarea name="message" class="form-control" rows="1" required maxlength="3000" placeholder="Nhập tin nhắn... (Enter để gửi, Shift + Enter để xuống dòng)"></textarea>
                        <button class="btn btn-primary" type="submit"><i class="fas fa-paper-plane me-1"></i> Gửi</button>
                    </form>
                </section>
            </c:forEach>
        </c:otherwise>
    </c:choose>
</div>
<script>
(function(){
 function escTime(ms){return ms?new Date(ms).toLocaleTimeString('vi-VN',{hour:'2-digit',minute:'2-digit'})+' '+new Date(ms).toLocaleDateString('vi-VN'):'';}
 function render(box,rows){var nearBottom=box.scrollHeight-box.scrollTop-box.clientHeight<70;box.innerHTML='';rows.forEach(function(m){var mine=m.senderType==='CUSTOMER',row=document.createElement('div');row.className='gz-chat-row '+(mine?'mine':'theirs');var b=document.createElement('div');b.className='gz-chat-bubble';var meta=document.createElement('div');meta.className='gz-chat-meta';var who=document.createElement('strong');who.textContent=m.senderName||(mine?'Bạn':'Nhân viên');var time=document.createElement('span');time.textContent=escTime(m.createdAt);meta.append(who,time);var body=document.createElement('div');body.className='gz-chat-text';body.textContent=m.message||'';b.append(meta,body);if(m.attachmentUrl){var a=document.createElement('a');a.href=m.attachmentUrl;a.target='_blank';a.rel='noopener';a.textContent='Mở tệp đính kèm';b.appendChild(a);}row.appendChild(b);box.appendChild(row);});if(nearBottom)box.scrollTop=box.scrollHeight;}
 async function poll(){document.querySelectorAll('[data-chat-messages]').forEach(async function(box){try{var id=box.getAttribute('data-chat-messages'),base=box.getAttribute('data-chat-endpoint'),r=await fetch(base+'?action=messages&ticketId='+encodeURIComponent(id),{cache:'no-store'});if(r.ok)render(box,await r.json());}catch(e){}});}
 document.querySelectorAll('[data-chat-send]').forEach(function(form){var area=form.querySelector('textarea');area.addEventListener('keydown',function(e){if(e.key==='Enter'&&!e.shiftKey&&!e.isComposing){e.preventDefault();form.requestSubmit();}});form.addEventListener('submit',async function(e){e.preventDefault();if(!area.value.trim())return;var btn=form.querySelector('button');btn.disabled=true;try{var r=await fetch(form.getAttribute("action"),{method:'POST',headers:{'Content-Type':'application/x-www-form-urlencoded; charset=UTF-8','X-Requested-With':'XMLHttpRequest'},body:new URLSearchParams(new FormData(form)).toString()});if(!r.ok){var raw=await r.text();var problem={};try{problem=JSON.parse(raw);}catch(ignore){}throw new Error(problem.error||('HTTP '+r.status+' - '+raw.replace(/<[^>]*>/g,' ').replace(/\s+/g,' ').trim().slice(0,220))||'Không gửi được tin nhắn.');}area.value='';await poll();var box=form.closest('.gz-chat-card').querySelector('[data-chat-messages]');box.scrollTop=box.scrollHeight;}catch(err){alert(err.message);}finally{btn.disabled=false;area.focus();}});});
 poll();setInterval(poll,2500);document.querySelectorAll('.gz-chat-log').forEach(function(b){b.scrollTop=b.scrollHeight;});
})();
</script>
</div><%-- /gz-page-frame --%>
<jsp:include page="/views/components/footer.jsp" />
