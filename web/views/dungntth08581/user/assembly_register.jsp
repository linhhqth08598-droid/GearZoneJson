<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@ taglib uri="jakarta.tags.core" prefix="c" %>

<jsp:include page="/views/components/header.jsp" />
<jsp:include page="/views/components/sidebar.jsp" />
<div class="gz-page-frame gz-page-auto">

<div>
    <div class="d-flex justify-content-between align-items-center mb-3 gz-page-header">
        <h4 class="gz-page-title fw-bold mb-0"><i class="fas fa-tools text-danger me-2"></i>Đăng ký dịch vụ lắp ráp</h4>
        <a href="${pageContext.request.contextPath}/assembly" class="btn btn-outline-secondary">Đơn lắp ráp của tôi</a>
    </div>

    <c:if test="${not empty sessionScope.error}">
        <div class="alert alert-danger alert-dismissible fade show" style="position:relative;padding-right:3rem;"><c:out value="${sessionScope.error}"/><button type="button" class="btn-close" data-bs-dismiss="alert" style="position:absolute;top:.5rem;right:.5rem;bottom:auto;transform:none;"></button></div>
        <c:remove var="error" scope="session"/>
    </c:if>

    <div class="card border-0 shadow-sm rounded-4"><div class="card-body p-4">
        <form action="${pageContext.request.contextPath}/assembly" method="POST">
            <input type="hidden" name="action" value="register">

            <h6 class="fw-bold">1. Chọn hình thức</h6>
            <div class="row g-2 mb-4">
                <div class="col-md-6"><label class="border rounded-3 p-3 d-block h-100">
                    <input type="radio" name="type" value="AT_STORE" ${empty type || type == 'AT_STORE' ? 'checked' : ''}> <strong>Lắp tại cửa hàng</strong> – 150.000 ₫
                    <div class="small text-muted">Bạn mang/đặt linh kiện, kỹ thuật viên lắp tại GearZone, hẹn ngày đến lấy.</div></label></div>
                <div class="col-md-6"><label class="border rounded-3 p-3 d-block h-100">
                    <input type="radio" name="type" value="DELIVER_ASSEMBLED" ${type == 'DELIVER_ASSEMBLED' ? 'checked' : ''}> <strong>Lắp xong, giao PC tận nơi</strong> – 250.000 ₫
                    <div class="small text-muted">Lắp, kiểm tra xong rồi giao PC về địa chỉ của bạn.</div></label></div>
                <div class="col-md-6"><label class="border rounded-3 p-3 d-block h-100">
                    <input type="radio" name="type" value="PC_CLEANING" ${type == 'PC_CLEANING' ? 'checked' : ''}> <strong>Vệ sinh PC</strong> – 100.000 ₫
                    <div class="small text-muted">Vệ sinh bụi, quạt, tản nhiệt cho PC đang dùng. Không cần chọn đơn/cấu hình ở bước 2.</div></label></div>
                <div class="col-md-6"><label class="border rounded-3 p-3 d-block h-100">
                    <input type="radio" name="type" value="THERMAL_PASTE_REPLACEMENT" ${type == 'THERMAL_PASTE_REPLACEMENT' ? 'checked' : ''}> <strong>Thay keo tản nhiệt</strong> – 120.000 ₫
                    <div class="small text-muted">Thay keo tản nhiệt CPU/GPU để giảm nhiệt. Không cần chọn đơn/cấu hình ở bước 2.</div></label></div>
            </div>

            <h6 class="fw-bold">2. Chọn PC cần lắp <span class="text-muted fw-normal small">(chọn ít nhất 1 khi lắp PC; vệ sinh/thay keo thì bỏ qua)</span></h6>
            <div class="row g-3 mb-4">
                <div class="col-md-6">
                    <label class="form-label small text-muted">Từ đơn hàng đã đặt</label>
                    <input type="text" id="assemblyOrderSearch" class="form-control" list="assemblyOrderOptions" autocomplete="off" placeholder="Gõ mã đơn hoặc chọn trong danh sách...">
                    <input type="hidden" name="orderId" id="assemblyOrderId">
                    <datalist id="assemblyOrderOptions">
                        <c:forEach var="o" items="${orders}"><option value="${o.label} (#${o.id})"></option></c:forEach>
                    </datalist>
                </div>
                <div class="col-md-6">
                    <label class="form-label small text-muted">Hoặc từ cấu hình PC đã lưu</label>
                    <input type="text" id="assemblyBuildSearch" class="form-control" list="assemblyBuildOptions" autocomplete="off" placeholder="Gõ tên hoặc chọn cấu hình đã lưu...">
                    <input type="hidden" name="buildId" id="assemblyBuildId">
                    <datalist id="assemblyBuildOptions">
                        <c:forEach var="b" items="${builds}"><option value="${b.label} (#${b.id})"></option></c:forEach>
                    </datalist>
                </div>
            </div>

            <h6 class="fw-bold">3. Đặt lịch</h6>
            <div class="row g-3 mb-4">
                <div class="col-md-6">
                    <label class="form-label small text-muted">Ngày giờ hẹn (08:00–19:00, sau hiện tại ít nhất 2 giờ) <span class="text-danger">*</span></label>
                    <input type="datetime-local" name="when" class="form-control" required>
                </div>
                <div class="col-md-6">
                    <label class="form-label small text-muted">Ghi chú (không bắt buộc)</label>
                    <input type="text" name="note" maxlength="500" class="form-control" placeholder="Yêu cầu riêng, tên người liên hệ...">
                </div>
            </div>
            <button type="submit" class="btn btn-danger"><i class="fas fa-calendar-check me-1"></i>Đăng ký &amp; đặt lịch</button>
        </form>
    </div></div>
</div>

<script>
(function(){
    function bindSearch(inputId, hiddenId) {
        var input=document.getElementById(inputId), hidden=document.getElementById(hiddenId);
        if(!input||!hidden)return;
        function sync(){
            var value=input.value.trim(), match=value.match(/\(#?(\d+)\)\s*$|#(\d+)\s*$|^(\d+)$/);
            hidden.value=match?(match[1]||match[2]||match[3]):'';
            if(hidden.value){
                var otherId=hiddenId==='assemblyOrderId'?'assemblyBuildId':'assemblyOrderId';
                var otherInputId=hiddenId==='assemblyOrderId'?'assemblyBuildSearch':'assemblyOrderSearch';
                document.getElementById(otherId).value='';
                document.getElementById(otherInputId).value='';
            }
        }
        input.addEventListener('input',sync); input.addEventListener('change',sync); input.addEventListener('blur',sync); sync();
    }
    bindSearch('assemblyOrderSearch','assemblyOrderId');
    bindSearch('assemblyBuildSearch','assemblyBuildId');
    document.querySelectorAll('input[name="type"]').forEach(function(r){
        r.addEventListener('change',function(){
            var isService=this.value==='PC_CLEANING'||this.value==='THERMAL_PASTE_REPLACEMENT';
            ['assemblyOrderSearch','assemblyBuildSearch'].forEach(function(id){var el=document.getElementById(id);if(el){el.disabled=isService;if(isService)el.value='';}});
            ['assemblyOrderId','assemblyBuildId'].forEach(function(id){var el=document.getElementById(id);if(el&&isService)el.value='';});
        });
    });
})();
</script>
</div><%-- /gz-page-frame --%>
<jsp:include page="/views/components/footer.jsp" />
