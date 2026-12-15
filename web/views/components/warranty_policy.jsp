<%@page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib uri="jakarta.tags.core" prefix="c" %>
<section class="gz-rp gz-rp-green mb-4" aria-labelledby="gzWpTitle">
        <div class="gz-rp-hero">
            <span class="gz-rp-hero-icon"><i class="fas fa-shield-alt"></i></span>
            <div class="gz-rp-hero-text">
                <h2 id="gzWpTitle" class="gz-rp-title">Bảo hành chính hãng – xử lý rõ ràng</h2>
                <c:choose><c:when test="${param.ctx == 'lookup'}"><p class="gz-rp-sub">M&#7895;i linh ki&#7879;n &#273;&#432;&#7907;c b&#7843;o h&#224;nh theo Serial. Tra c&#7913;u th&#7901;i h&#7841;n &#7903; &#244; ph&#237;a tr&#234;n, sau &#273;&#243; v&#224;o m&#7909;c <a href="${pageContext.request.contextPath}/warranty">B&#7843;o h&#224;nh</a> &#273;&#7875; g&#7917;i y&#234;u c&#7847;u.</p></c:when><c:otherwise><p class="gz-rp-sub">Mỗi linh kiện được bảo hành theo Serial. Chọn phiếu còn hạn, mô tả lỗi và đặt lịch ngay trên trang này; GearZone sẽ phản hồi sớm.</p></c:otherwise></c:choose>
            </div>
            <ul class="gz-rp-chips">
                <li><i class="fas fa-barcode"></i>Bảo hành theo Serial</li>
                <li><i class="fas fa-bolt"></i>Phản hồi trong 01 ngày làm việc</li>
                <li><i class="fas fa-calendar-check"></i>Đặt lịch trực tuyến</li>
            </ul>
        </div>

        <ol class="gz-rp-steps">
            <li class="gz-rp-step gz-rp-step-1">
                <span class="gz-rp-num"><i class="fas fa-clock"></i></span>
                <h3>Thời hạn</h3>
                <p>Áp dụng theo từng linh kiện/Serial, căn cứ ngày bắt đầu và ngày hết hạn trên phiếu bảo hành điện tử hoặc chính sách riêng của hãng. Chỉ phiếu còn hiệu lực và trạng thái Đang hoạt động mới gửi yêu cầu trực tuyến được.</p>
            </li>
            <li class="gz-rp-step gz-rp-step-2">
                <span class="gz-rp-num"><i class="fas fa-clipboard-check"></i></span>
                <h3>Điều kiện tiếp nhận</h3>
                <p>Sản phẩm thuộc đơn hàng của tài khoản, Serial trùng khớp và còn trong thời hạn; tem/nhãn Serial còn nguyên, thông tin nhận diện đọc được. Cung cấp mô tả lỗi và lịch hẹn/địa chỉ tiếp nhận chính xác.</p>
            </li>
            <li class="gz-rp-step gz-rp-step-3">
                <span class="gz-rp-num"><i class="fas fa-box-open"></i></span>
                <h3>Tình trạng linh kiện</h3>
                <p>Giữ sản phẩm, tem/Serial, phụ kiện và hộp (nếu có) để đối chiếu; không tự tháo sửa hoặc làm thay đổi dấu hiệu hư hỏng trước khi kỹ thuật viên kiểm tra.</p>
            </li>
            <li class="gz-rp-step gz-rp-step-5">
                <span class="gz-rp-num"><i class="fas fa-exclamation"></i></span>
                <h3>Có thể bị từ chối khi</h3>
                <p>Hết hạn/không kích hoạt, không xác minh được Serial hoặc nguồn gốc; tem/Serial bị bóc, sửa, tẩy xóa; hư hỏng do rơi vỡ, móp méo, cháy nổ, chất lỏng/ẩm mốc, côn trùng, thiên tai, sử dụng sai hướng dẫn hoặc tự ý sửa chữa. Quy định cụ thể của hãng được ưu tiên theo phiếu sản phẩm.</p>
            </li>
        </ol>

        <div class="gz-rp-more">
            <p class="gz-rp-note gz-rp-note-info mt-0"><i class="fas fa-bolt"></i><span><strong>Thời gian phản hồi dự kiến sớm nhất:</strong> trong 01 ngày làm việc kể từ khi GearZone nhận đủ thông tin yêu cầu. Đây là mốc phản hồi tiếp nhận ban đầu, không phải thời gian hoàn tất sửa chữa; thời gian xử lý phụ thuộc kiểm tra kỹ thuật và hãng.</span></p>
        </div>
    </section>
