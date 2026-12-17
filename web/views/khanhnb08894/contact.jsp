<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@ taglib uri="jakarta.tags.core" prefix="c" %>

<jsp:include page="/views/components/header.jsp" />
<jsp:include page="/views/components/sidebar.jsp" />
<div class="gz-page-frame gz-page-auto">

<div class="container my-5">
    <div class="row">
        <!-- Cột trái: Thông tin liên hệ -->
        <div class="col-md-5 mb-4">
<div class="gz-page-header"><h3 class="gz-page-title fw-bold mb-4">Thông tin liên hệ</h3></div>
            <p class="text-muted mb-4">Cần tư vấn nhanh? Gọi hotline hoặc gửi yêu cầu ở trên, chúng tôi sẽ phản hồi sớm nhất.</p>
            
            <div class="border-bottom py-3">
                <h6 class="fw-bold mb-2">Công ty TNHH GearZone Việt Nam</h6>
                <p class="text-secondary mb-1"><i class="fas fa-map-marker-alt me-2 text-danger"></i> Số 13 Phan Tây Nhạc, Phường Xuân Phương, TP. Hà Nội</p>
            </div>
            <div class="border-bottom py-3">
                <h6 class="fw-bold mb-2">Giờ mở cửa</h6>
                <p class="mb-1"><span class="text-muted">Tư vấn &amp; bán hàng:</span> <span class="fw-semibold">8h – 21h</span></p>
                <p class="mb-1"><span class="text-muted">Hỗ trợ kỹ thuật:</span> <span class="fw-semibold">8h – 12h, 13h – 17h</span></p>
            </div>
            <div class="border-bottom py-3">
                <h6 class="fw-bold mb-2">Hotline</h6>
                <p class="text-danger fw-bold fs-5 mb-1"><a class="text-danger text-decoration-none" href="tel:0333588329">0333 588 329</a></p>
            </div>
            <div class="border-bottom py-3">
                <h6 class="fw-bold mb-2">Email</h6>
                <p class="mb-1"><a class="text-decoration-none" href="mailto:admin@gearzone.linhhq.io.vn">admin@gearzone.linhhq.io.vn</a></p>
            </div>
            <div class="py-3">
                <h6 class="fw-bold mb-2">Mạng xã hội &amp; chăm sóc khách hàng</h6>
                <div class="d-flex gap-2 mt-2">
                    <a href="#" class="btn btn-primary btn-sm rounded-circle" aria-label="Facebook"><i class="fab fa-facebook-f"></i></a>
                    <a href="#" class="btn btn-danger btn-sm rounded-circle" aria-label="YouTube"><i class="fab fa-youtube"></i></a>
                    <a href="https://t.me/gearzone_vn_bot?start=welcome" target="_blank" rel="noopener noreferrer" class="btn btn-info btn-sm rounded-circle text-white gz-social-zalo" aria-label="Telegram chăm sóc khách hàng" title="Telegram CSKH"><img src="${pageContext.request.contextPath}/views/components/image/zalo.svg" alt="" aria-hidden="true"></a>
                </div>
            </div>
        </div>

        <!-- Cột phải: Form gửi yêu cầu -->
        <div class="col-md-7">
            <div class="bg-light p-4 rounded-4 shadow-sm">
                <h4 class="fw-bold mb-3">Gửi yêu cầu tư vấn</h4>
                <p class="text-muted mb-4">Các ô có dấu * là bắt buộc.</p>
                
                <c:if test="${not empty sessionScope.message}">
                    <div class="alert alert-success alert-dismissible fade show">
                        <i class="fas fa-check-circle me-1"></i> ${sessionScope.message}
                        <button type="button" class="btn-close" data-bs-dismiss="alert"></button>
                    </div>
                    <c:remove var="message" scope="session"/>
                </c:if>
                <c:if test="${not empty sessionScope.error}">
                    <div class="alert alert-danger alert-dismissible fade show">
                        <i class="fas fa-exclamation-circle me-1"></i> ${sessionScope.error}
                        <button type="button" class="btn-close" data-bs-dismiss="alert"></button>
                    </div>
                    <c:remove var="error" scope="session"/>
                </c:if>

                <form action="${pageContext.request.contextPath}/contact" method="POST">
                    <input type="hidden" name="action" value="contact">
                    <div class="mb-3">
                        <label class="form-label fw-semibold">Họ và tên <span class="text-danger">*</span></label>
                        <input type="text" name="fullName" class="form-control" required placeholder="Nguyễn Văn A">
                    </div>
                    <div class="mb-3">
                        <label class="form-label fw-semibold">Số điện thoại <span class="text-danger">*</span></label>
                        <input type="text" name="phone" class="form-control" required placeholder="09xx xxx xxx">
                    </div>
                    <div class="mb-3">
                        <label class="form-label fw-semibold">Email (không bắt buộc)</label>
                        <input type="email" name="email" class="form-control" placeholder="email@vidu.com">
                    </div>
                    <div class="mb-4">
                        <label class="form-label fw-semibold">Nội dung cần tư vấn <span class="text-danger">*</span></label>
                        <textarea name="content" class="form-control" rows="4" required placeholder="Ví dụ: Cần laptop đồ họa tầm 25 triệu..."></textarea>
                    </div>
                    <button type="submit" class="btn btn-primary w-100 py-3 fw-bold" style="background-color: #3b82f6;">Gửi yêu cầu</button>
                </form>
            </div>
        </div>
    </div>
</div>

</div><%-- /gz-page-frame --%>
<jsp:include page="/views/components/footer.jsp" />
