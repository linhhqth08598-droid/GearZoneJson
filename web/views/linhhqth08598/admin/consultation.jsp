<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@ taglib uri="jakarta.tags.core" prefix="c" %>
<%@ taglib uri="jakarta.tags.fmt" prefix="fmt" %>
<%@ taglib uri="jakarta.tags.functions" prefix="fn" %>
<jsp:include page="/views/components/admin_header.jsp" />
<jsp:include page="/views/components/admin_sidebar.jsp" />
<link rel="stylesheet" href="${pageContext.request.contextPath}/views/components/css/consultation-chat.css?v=20261211-layer-fix">
<div class="d-flex justify-content-between align-items-center flex-wrap gap-2 pt-3 pb-3 mb-3 border-bottom">
 <div><h1 class="h2 mb-1"><i class="fas fa-comments me-2 text-primary"></i>Tư vấn trực tiếp</h1><div class="text-muted small">Trao đổi tư vấn cấu hình, nâng cấp PC và linh kiện. Khiếu nại / hỗ trợ kỹ thuật nằm ở mục Hỗ trợ khách hàng.</div></div>
 <a href="${pageContext.request.contextPath}/admin/support" class="btn btn-outline-secondary"><i class="fas fa-headset me-1"></i>Hỗ trợ khách hàng</a>
</div>
<c:if test="${not empty sessionScope.message}"><div class="alert alert-success alert-dismissible fade show"><c:out value="${sessionScope.message}"/><button type="button" class="btn-close" data-bs-dismiss="alert"></button></div><c:remove var="message" scope="session"/></c:if>
<c:if test="${not empty sessionScope.error}"><div class="alert alert-danger alert-dismissible fade show"><c:out value="${sessionScope.error}"/><button type="button" class="btn-close" data-bs-dismiss="alert"></button></div><c:remove var="error" scope="session"/></c:if>
<div class="card border-0 shadow-sm rounded-4"><div class="card-body p-3 p-md-4">
 <div class="d-flex justify-content-between align-items-center mb-3"><h5 class="fw-bold mb-0">Cuộc trò chuyện tư vấn</h5><span class="badge bg-primary">${fn:length(ticketsList)} cuộc trò chuyện</span></div>
 <form id="consultationFilter" class="gz-filterbar gz-admin-filterbar mb-3" onsubmit="return false">
 <div class="gz-filter-field gz-filter-search"><label class="form-label small fw-semibold mb-1" for="consultationKeyword">Tìm kiếm</label><input id="consultationKeyword" type="search" class="form-control form-control-sm" placeholder="Mã ticket, khách hàng, nội dung..."></div>
 <div class="gz-filter-field"><label class="form-label small fw-semibold mb-1" for="consultationStatus">Trạng thái</label><select id="consultationStatus" class="form-select form-select-sm"><option value="">Tất cả</option><option value="OPEN">Mở</option><option value="IN_PROGRESS">Đang xử lý</option><option value="CLOSED">Đã đóng</option></select></div>
 <div class="gz-filter-actions"><button type="button" id="consultationApply" class="btn btn-sm btn-primary"><i class="fas fa-filter me-1"></i>Lọc</button><button type="reset" id="consultationReset" class="btn btn-sm btn-outline-secondary" title="Làm mới"><i class="fas fa-undo"></i></button></div>
 <span id="consultationFilterCount" class="small text-muted text-nowrap"></span>
</form><div class="table-responsive"><table class="table table-hover align-middle"><thead class="table-light"><tr><th>Mã ticket</th><th>Khách hàng</th><th>Nội dung</th><th>Trạng thái</th><th>Ngày tạo</th><th></th></tr></thead><tbody>
 <c:forEach var="t" items="${ticketsList}"><tr>
 <td class="fw-semibold">#<c:out value="${t.ticketCode}"/></td>
 <td><strong><c:out value="${ticketCustomerNames[t.userId]}" default="Khách hàng"/></strong></td>
 <td style="min-width:220px;max-width:340px"><span class="d-block text-truncate" title="<c:out value='${ticketInitialCustomerMessages[t.ticketId]}'/>"><c:out value="${ticketInitialCustomerMessages[t.ticketId]}"/></span></td>
 <td><span class="badge ${t.status eq 'OPEN' ? 'bg-warning text-dark' : (t.status eq 'IN_PROGRESS' ? 'bg-primary' : 'bg-secondary')}">${t.status}</span></td>
 <td><fmt:formatDate value="${t.createdAt}" pattern="dd/MM/yyyy HH:mm"/></td>
 <td><button class="btn btn-sm btn-primary" data-bs-toggle="modal" data-bs-target="#consultation-${t.ticketId}"><i class="fas fa-comment-dots me-1"></i>Mở chat</button></td>
 </tr></c:forEach>
 <c:if test="${empty ticketsList}"><tr><td colspan="6" class="text-center text-muted py-5">Chưa có cuộc trò chuyện tư vấn nào.</td></tr></c:if>
 </tbody></table></div>
 <jsp:include page="/views/components/pagination.jsp"><jsp:param name="url" value="/admin/consultation"/></jsp:include>
</div></div>
<c:forEach var="t" items="${ticketsList}">
<div class="modal fade gz-admin-chat-modal" id="consultation-${t.ticketId}" tabindex="-1" aria-hidden="true"><div class="modal-dialog modal-xl modal-dialog-centered"><div class="modal-content border-0 shadow rounded-4">
 <jsp:include page="/views/components/consultation_chat_header.jsp"><jsp:param name="title" value="${ticketCustomerNames[t.userId]}"/><jsp:param name="subtitle" value="Đang trao đổi tư vấn"/><jsp:param name="closeMode" value="bootstrap"/></jsp:include>
 <div class="modal-body p-0">
  <div class="gz-chat-initial-request"><strong>Yêu cầu ban đầu:</strong> <c:out value="${t.content}"/></div>
  <div class="gz-chat-log" data-chat-messages="${t.ticketId}" data-chat-endpoint="${pageContext.request.contextPath}/admin/consultation">
   <c:forEach var="m" items="${ticketMessagesMap[t.ticketId]}"><div class="gz-chat-row ${m.senderType eq 'STAFF' ? 'gz-chat-row--right' : 'gz-chat-row--left'}"><div class="gz-chat-bubble"><div class="gz-chat-meta"><strong><c:out value="${not empty m.senderName ? m.senderName : (m.senderType eq 'STAFF' ? 'Nhân viên' : 'Khách hàng')}"/></strong><span><fmt:formatDate value="${m.createdAt}" pattern="HH:mm dd/MM"/></span></div><div class="gz-chat-text"><c:out value="${m.message}"/></div><c:if test="${not empty m.attachmentUrl}"><a href="<c:out value='${m.attachmentUrl}'/>" target="_blank" rel="noopener">Mở tệp đính kèm</a></c:if></div></div></c:forEach>
  </div>
  <form class="gz-chat-compose" method="post" action="${pageContext.request.contextPath}/admin/consultation" data-chat-send>
   <input type="hidden" name="action" value="replyMessage"><input type="hidden" name="ajax" value="1"><input type="hidden" name="ticketId" value="${t.ticketId}">
   <textarea class="form-control" name="message" rows="1" maxlength="3000" required placeholder="Nhập tin nhắn... (Enter để gửi, Shift + Enter để xuống dòng)"></textarea><button type="submit" class="btn btn-primary"><i class="fas fa-paper-plane me-1"></i>Gửi</button>
  </form>
 </div>
 <div class="modal-footer gz-chat-footer">
  <div class="gz-chat-footer-main">
   <span class="gz-chat-footer-status">Trạng thái: Đang trao đổi</span>
   <c:if test="${canManageConsultation}">
    <c:choose>
     <c:when test="${empty t.assignedStaffId}">
      <form action="${pageContext.request.contextPath}/admin/consultation" method="post" class="m-0"><input type="hidden" name="action" value="claimTicket"><input type="hidden" name="ticketId" value="${t.ticketId}"><button class="btn btn-primary"><i class="fas fa-hand-paper me-1"></i>Nhận phụ trách</button></form>
     </c:when>
     <c:when test="${t.assignedStaffId == sessionScope.loggedUser.userId}">
      <form action="${pageContext.request.contextPath}/admin/consultation" method="post" class="m-0"><input type="hidden" name="action" value="releaseAssignment"><input type="hidden" name="ticketId" value="${t.ticketId}"><button class="btn btn-outline-danger"><i class="fas fa-user-minus me-1"></i>Rời phụ trách</button></form>
     </c:when>
     <c:otherwise><span class="small text-muted">Đang phụ trách: #${t.assignedStaffId}</span></c:otherwise>
    </c:choose>
   </c:if>
  </div>
  <button class="btn btn-secondary" data-bs-dismiss="modal">Đóng</button>
 </div>
</div></div></div>
</c:forEach>
<script>
(function(){
 function render(box,rows){var near=box.scrollHeight-box.scrollTop-box.clientHeight<90;box.innerHTML='';rows.forEach(function(m){var staff=m.senderType==='STAFF',row=document.createElement('div');row.className='gz-chat-row '+(staff?'gz-chat-row--right':'gz-chat-row--left');var b=document.createElement('div');b.className='gz-chat-bubble';var meta=document.createElement('div');meta.className='gz-chat-meta';var who=document.createElement('strong');who.textContent=m.senderName||(staff?'Nhân viên':'Khách hàng');var when=document.createElement('span');when.textContent=m.createdAt?new Date(m.createdAt).toLocaleString('vi-VN'):'';meta.append(who,when);var body=document.createElement('div');body.className='gz-chat-text';body.textContent=m.message||'';b.append(meta,body);if(m.attachmentUrl){var a=document.createElement('a');a.href=m.attachmentUrl;a.target='_blank';a.rel='noopener';a.textContent='Mở tệp đính kèm';b.appendChild(a);}row.appendChild(b);box.appendChild(row);});if(near)box.scrollTop=box.scrollHeight;}
 async function poll(){document.querySelectorAll('[data-chat-messages]').forEach(async function(box){try{var u=box.dataset.chatEndpoint+'?action=messages&ticketId='+encodeURIComponent(box.dataset.chatMessages),r=await fetch(u,{cache:'no-store'});if(r.ok)render(box,await r.json());}catch(e){}});}
 document.querySelectorAll('[data-chat-send]').forEach(function(form){var area=form.querySelector('textarea');area.addEventListener('keydown',function(e){if(e.key==='Enter'&&!e.shiftKey&&!e.isComposing){e.preventDefault();form.requestSubmit();}});form.addEventListener('submit',async function(e){e.preventDefault();if(!area.value.trim())return;var btn=form.querySelector('button');btn.disabled=true;try{var r=await fetch(form.getAttribute("action"),{method:'POST',headers:{'Content-Type':'application/x-www-form-urlencoded; charset=UTF-8','X-Requested-With':'XMLHttpRequest'},body:new URLSearchParams(new FormData(form)).toString()});if(!r.ok){var raw=await r.text();var problem={};try{problem=JSON.parse(raw);}catch(ignore){}throw new Error(problem.error||('HTTP '+r.status+' - '+raw.replace(/<[^>]*>/g,' ').replace(/\s+/g,' ').trim().slice(0,220))||'Gửi tin nhắn thất bại.');}area.value='';await poll();var box=form.closest('.modal-content').querySelector('[data-chat-messages]');box.scrollTop=box.scrollHeight;}catch(err){alert(err.message);}finally{btn.disabled=false;area.focus();}});});
 document.querySelectorAll('.gz-admin-chat-modal').forEach(function(modal){modal.addEventListener('shown.bs.modal',function(){var box=modal.querySelector('.gz-chat-log');if(box)box.scrollTop=box.scrollHeight;});});poll();setInterval(poll,2500);
 var id=new URLSearchParams(location.search).get('openTicket');if(id){var el=document.getElementById('consultation-'+id);if(el&&window.bootstrap)bootstrap.Modal.getOrCreateInstance(el).show();}
})();
</script>
<jsp:include page="/views/components/footer.jsp" />

<script>
(function(){
 const form=document.getElementById('consultationFilter');if(!form)return;
 const rows=Array.from(document.querySelectorAll('.table-responsive table tbody tr')).filter(row=>row.querySelector('button[data-bs-target^="#consultation-"]'));
 const keyword=document.getElementById('consultationKeyword'),status=document.getElementById('consultationStatus'),count=document.getElementById('consultationFilterCount');
 function apply(){
  const q=(keyword.value||'').trim().toLocaleLowerCase('vi');const st=status.value;let shown=0;
  rows.forEach(row=>{const text=(row.innerText||'').toLocaleLowerCase('vi');const badge=row.querySelector('td:nth-child(4) .badge');const rowStatus=badge?(badge.textContent||'').trim().toUpperCase():'';const ok=(!q||text.includes(q))&&(!st||rowStatus===st);row.hidden=!ok;if(ok)shown++;});
  if(count)count.textContent=shown+' / '+rows.length+' ticket';
 }
 form.addEventListener('submit',e=>{e.preventDefault();apply()});keyword.addEventListener('input',apply);status.addEventListener('change',apply);form.addEventListener('reset',()=>setTimeout(apply,0));document.getElementById('consultationApply').addEventListener('click',apply);apply();
})();
</script>