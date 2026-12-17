<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@ taglib uri="jakarta.tags.core" prefix="c" %>
<%@ taglib uri="jakarta.tags.fmt" prefix="fmt" %>
<c:choose>
    <c:when test="${payosAdminMode}">
        <jsp:include page="/views/components/admin_header.jsp" />
        <jsp:include page="/views/components/admin_sidebar.jsp" />
    </c:when>
    <c:otherwise>
        <jsp:include page="/views/components/header.jsp" />
        <jsp:include page="/views/components/sidebar.jsp" />
    </c:otherwise>
</c:choose>

<div class="gz-checkout-shell gz-payos-page mx-auto gz-page-frame${payosAdminMode ? ' gz-payos-admin' : ''}" id="gzPayOSCheckout"
     data-order-id="${order.orderId}" data-expires-at="${payosInfo.expiresAt}"
     data-status-url="<c:out value='${payosStatusUrl}'/>"
     data-cancel-url="<c:out value='${payosCancelUrl}'/>"
     data-admin-mode="${payosAdminMode}"
     data-order-url="<c:out value='${payosOrderUrl}'/>">
    <div class="gz-checkout-page-header gz-page-header">
        <h3 class="gz-checkout-heading gz-page-title"><i class="fas fa-qrcode gz-cart-title-icon me-2" aria-hidden="true"></i>Thanh toán PayOS</h3>
        <span class="gz-payos-order-label">Đơn hàng #<c:out value="${order.orderCode}"/></span>
        <c:if test="${payosAdminMode}">
            <a href="${pageContext.request.contextPath}/admin/order?id=${order.orderId}" class="btn btn-outline-secondary">
                <i class="fas fa-arrow-left me-1"></i>Quay lại quản lý đơn hàng
            </a>
        </c:if>
    </div>
    <div class="gz-payos-card">
        <div class="gz-payos-card-heading">
            <div><h4>Quét mã QR để thanh toán</h4><p>Giữ trang này mở trong lúc chờ ngân hàng xác nhận giao dịch.</p></div>
            <div class="gz-payos-countdown"><i class="fas fa-clock"></i><span>Còn lại</span><strong id="payosCountdown">15:00</strong></div>
        </div>
        <div class="gz-payos-layout">
            <section class="gz-payos-qr-panel">
                <div class="gz-payos-qr-frame"><div id="payosQrCode" role="img" aria-label="Mã QR thanh toán PayOS"></div></div>
                <div class="gz-payos-qr-caption"><i class="fas fa-shield-alt me-1"></i> Mã QR riêng cho đơn hàng này</div>
                <div class="gz-payos-amount"><span>Số tiền cần thanh toán</span><strong><fmt:formatNumber value="${payosInfo.amount}" type="number" maxFractionDigits="0"/> ₫</strong></div>
            </section>
            <section class="gz-payos-transfer-panel">
                <h5>Thông tin chuyển khoản</h5>
                <div class="gz-payos-info-row"><span>Chủ tài khoản</span><div class="gz-payos-copy-value"><strong><c:out value="${payosInfo.accountName}"/></strong><button type="button" class="gz-payos-copy" data-copy="<c:out value='${payosInfo.accountName}'/>" aria-label="Sao chép tên chủ tài khoản"><i class="far fa-copy"></i></button></div></div>
                <div class="gz-payos-info-row"><span>Số tài khoản</span><div class="gz-payos-copy-value"><strong><c:out value="${payosInfo.accountNumber}"/></strong><button type="button" class="gz-payos-copy" data-copy="<c:out value='${payosInfo.accountNumber}'/>" aria-label="Sao chép số tài khoản"><i class="far fa-copy"></i></button></div></div>
                <div class="gz-payos-info-row"><span>Nội dung chuyển khoản</span><div class="gz-payos-copy-value"><strong class="gz-payos-description"><c:out value="${payosInfo.description}"/></strong><button type="button" class="gz-payos-copy" data-copy="<c:out value='${payosInfo.description}'/>" aria-label="Sao chép nội dung chuyển khoản"><i class="far fa-copy"></i></button></div></div>
                <div class="gz-payos-info-row gz-payos-info-amount"><span>Số tiền</span><div class="gz-payos-copy-value"><strong><fmt:formatNumber value="${payosInfo.amount}" type="number" maxFractionDigits="0"/> ₫</strong><button type="button" class="gz-payos-copy" data-copy="${payosInfo.amount}" aria-label="Sao chép số tiền"><i class="far fa-copy"></i></button></div></div>
                <div class="gz-payos-instruction"><i class="fas fa-info-circle me-1"></i> Vui lòng chuyển khoản đúng số tiền và nội dung để hệ thống tự động đối soát.</div>
            </section>
        </div>
        <div class="gz-payos-waiting" id="payosWaiting"><span class="gz-payos-pulse"></span><span>Đang chờ PayOS xác nhận thanh toán...</span></div>
            <div class="gz-payos-actions">
                <button type="button" class="btn gz-payos-cancel-btn" id="payosCancelButton"><i class="fas fa-times me-1"></i> Hủy thanh toán</button>
            </div>
        <div class="gz-payos-feedback" id="payosFeedback" role="status" aria-live="polite"></div>
    </div>
</div>
<script src="https://cdnjs.cloudflare.com/ajax/libs/qrcodejs/1.0.0/qrcode.min.js"></script>
<script>
(function () {
    var root=document.getElementById('gzPayOSCheckout'); if(!root)return;
    var orderId=root.dataset.orderId,expiresAt=Number(root.dataset.expiresAt||0)*1000;
    var statusUrl=root.dataset.statusUrl,cancelUrl=root.dataset.cancelUrl,orderUrl=root.dataset.orderUrl;
    var adminMode=root.dataset.adminMode==='true';
    var countdown=document.getElementById('payosCountdown'),feedback=document.getElementById('payosFeedback');
    var cancelButton=document.getElementById('payosCancelButton'),busy=false,finished=false,pollHandle=null,pollInFlight=false;
    var qrText='<c:out value="${payosInfo.qrCode}"/>';
    if(window.QRCode&&qrText){new QRCode(document.getElementById('payosQrCode'),{text:qrText,width:232,height:232,colorDark:'#0f172a',colorLight:'#ffffff',correctLevel:QRCode.CorrectLevel.M});}
    else{document.getElementById('payosQrCode').textContent='Không tải được thư viện tạo QR. Vui lòng tải lại trang.';}
    function showMessage(message,error){feedback.textContent=message;feedback.className='gz-payos-feedback'+(error?' is-error':' is-success');}
    function goToOrder(target){if(finished)return;finished=true;if(pollHandle)window.clearInterval(pollHandle);window.location.replace(target||orderUrl);}
    function cancelPayment(auto){
        if(busy||finished)return;busy=true;cancelButton.disabled=true;
        cancelButton.innerHTML='<i class="fas fa-spinner fa-spin me-1"></i> Đang hủy...';
        if(auto)showMessage('Đã hết 15 phút. Hệ thống đang tự động hủy link thanh toán...',false);
        fetch(cancelUrl,{method:'POST',credentials:'same-origin',headers:{'Content-Type':'application/x-www-form-urlencoded;charset=UTF-8','Accept':'application/json'},body:new URLSearchParams({id:orderId,action:'cancel',autoExpiry:auto?'true':'false'}).toString()})
        .then(function(res){return res.json().then(function(data){if(!res.ok||!data.success){if(data.paid){goToOrder(data.orderUrl);return;}throw new Error(data.message||'Không thể hủy thanh toán lúc này.');}goToOrder();});})
        .catch(function(err){busy=false;cancelButton.disabled=false;cancelButton.innerHTML='<i class="fas fa-times me-1"></i> Hủy thanh toán';showMessage(err.message,true);});
    }
    function updateCountdown(){
        var remain=Math.max(0,Math.floor((expiresAt-Date.now())/1000));
        countdown.textContent=String(Math.floor(remain/60)).padStart(2,'0')+':'+String(remain%60).padStart(2,'0');
        if(remain<=0){
            cancelPayment(true);
        }
    }
    function pollStatus(){
        if(finished||busy||pollInFlight)return;pollInFlight=true;
        fetch(statusUrl,{credentials:'same-origin',headers:{'Accept':'application/json'},cache:'no-store'})
        .then(function(res){if(!res.ok)throw new Error('status');return res.json();})
        .then(function(data){
            if(data.status==='PAID'){document.getElementById('payosWaiting').innerHTML='<i class="fas fa-check-circle"></i> Thanh toán thành công! Đang mở chi tiết đơn hàng...';goToOrder(data.orderUrl);}
            else if(data.status==='CANCELLED'||data.status==='EXPIRED'||data.status==='FAILED')goToOrder(data.orderUrl);
        }).catch(function(){}).then(function(){pollInFlight=false;});
    }
    if(cancelButton)cancelButton.addEventListener('click',function(){if(window.confirm('Bạn có chắc muốn hủy thanh toán và hủy đơn hàng này không?'))cancelPayment(false);});
    document.querySelectorAll('.gz-payos-copy').forEach(function(button){
        button.addEventListener('click',function(){
            var value=button.dataset.copy||'';
            if(navigator.clipboard&&navigator.clipboard.writeText)navigator.clipboard.writeText(value).then(function(){showMessage('Đã sao chép thông tin chuyển khoản.',false);});
            else{var field=document.createElement('textarea');field.value=value;document.body.appendChild(field);field.select();document.execCommand('copy');field.remove();showMessage('Đã sao chép thông tin chuyển khoản.',false);}
        });
    });
    updateCountdown();pollStatus();window.setInterval(updateCountdown,1000);pollHandle=window.setInterval(pollStatus,5000);
})();
</script>
<jsp:include page="/views/components/footer.jsp" />