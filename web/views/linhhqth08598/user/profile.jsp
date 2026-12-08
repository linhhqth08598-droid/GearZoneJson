<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@ taglib uri="jakarta.tags.core" prefix="c" %>

<jsp:include page="/views/components/header.jsp" />

<style>
    .avatar-wrapper {
        position: relative;
        display: inline-block;
        cursor: pointer;
        border-radius: 50%;
        overflow: hidden;      /* cắt lớp "Thay đổi" theo hình tròn */
        line-height: 0;
    }
    .avatar-wrapper img { display: block; }
    .avatar-wrapper:hover::after {
        content: "Thay đổi";
        position: absolute;
        bottom: 0;
        left: 0;
        width: 100%;
        background: rgba(0, 0, 0, 0.6);
        color: white;
        font-size: 12px;
        padding: 4px 0;
        line-height: normal;
        padding-bottom: 12px;
        text-align: center;
    }
</style>

<jsp:include page="/views/components/sidebar.jsp" />
            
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

            <div class="row">
                <!-- Cột Đổi Ảnh Đại Diện -->
                <div class="col-md-4 mb-4">
                    <div class="card shadow-sm border-0 rounded-4 p-4 text-center h-100">
                        <h5 class="fw-bold mb-3">Ảnh đại diện</h5>
                        
                        <form action="${pageContext.request.contextPath}/user" method="POST" enctype="multipart/form-data" id="avatarForm">
                            <input type="hidden" name="action" value="updateAvatar">
                            
                            <label for="avatarInput" class="avatar-wrapper mb-3">
                                <c:choose>
                                    <c:when test="${not empty sessionScope.loggedUser.avatarUrl}">
                                        <img src="${sessionScope.loggedUser.avatarUrl}" alt="Avatar" class="rounded-circle" style="width: 150px; height: 150px; object-fit: cover; border: 3px solid #ff4757;">
                                    </c:when>
                                    <c:otherwise>
                                        <c:set var="initialSource" value="${not empty sessionScope.loggedUser.fullName ? sessionScope.loggedUser.fullName : sessionScope.loggedUser.email}" />
                                        <div class="rounded-circle bg-secondary text-white d-flex align-items-center justify-content-center mx-auto" style="width: 150px; height: 150px; font-size: 60px;">
                                            <c:out value="${initialSource.substring(0, 1).toUpperCase()}"/>
                                        </div>
                                    </c:otherwise>
                                </c:choose>
                            </label>
                            
                            <input type="file" id="avatarInput" name="avatar" class="d-none" accept=".jpg,.jpeg,.png,.webp,.gif,image/jpeg,image/png,image/webp,image/gif" onchange="document.getElementById('avatarForm').submit();">
                        </form>
                        <small class="text-muted d-block">Ấn vào ảnh để thay đổi (JPG, PNG, WEBP, GIF · tối đa 10MB)</small>
                        <c:if test="${not empty sessionScope.loggedUser.avatarUrl}">
                            <form action="${pageContext.request.contextPath}/user" method="POST" class="mt-2" onsubmit="return confirm('Xóa ảnh đại diện hiện tại?');">
                                <input type="hidden" name="action" value="removeAvatar">
                                <button type="submit" class="btn btn-sm btn-outline-secondary">Xóa ảnh đại diện</button>
                            </form>
                        </c:if>
                    </div>
                </div>

                <!-- Cột Cập Nhật Thông Tin -->
                <div class="col-md-8">
                    <div class="card shadow-sm border-0 rounded-4 h-100">
                        <div class="card-header bg-white py-3 border-bottom">
                            <h5 class="mb-0 fw-bold text-dark"><i class="fas fa-user-edit text-danger me-2"></i>Thông tin cá nhân</h5>
                        </div>
                        <div class="card-body p-4">
                            <form action="${pageContext.request.contextPath}/user" method="POST">
                                <input type="hidden" name="action" value="updateProfile">
                                <div class="row">
                                    <div class="col-md-6 mb-3">
                                        <label class="form-label">Họ và tên</label>
                                        <input type="text" name="fullName" class="form-control" value="<c:out value='${sessionScope.loggedUser.fullName}'/>" required>
                                    </div>
                                    <div class="col-md-6 mb-3">
                                        <label class="form-label">Số điện thoại</label>
                                        <input type="text" name="phone" class="form-control" value="${sessionScope.loggedUser.phoneNumber}" pattern="0[0-9]{9}" maxlength="10" oninput="this.value = this.value.replace(/[^0-9]/g, '')">
                                    </div>
                                </div>
                                <div class="mb-4">
                                    <label class="form-label">Email (Không thể thay đổi)</label>
                                    <input type="email" class="form-control bg-light" value="<c:out value='${sessionScope.loggedUser.email}'/>" readonly>
                                </div>
                                
                                <button type="submit" class="btn btn-danger px-4 py-2">Lưu thay đổi</button>
                            </form>

                            <hr class="my-4">
                            <h6 class="fw-bold mb-3"><i class="fas fa-key text-danger me-2"></i>Đổi mật khẩu</h6>
                            <form action="${pageContext.request.contextPath}/user/profile" method="POST" class="row g-3" autocomplete="off">
                                <input type="hidden" name="action" value="changePassword">
                                <div class="col-12">
                                    <label class="form-label">Mật khẩu hiện tại</label>
                                    <input type="password" name="currentPassword" class="form-control" autocomplete="current-password" required>
                                </div>
                                <div class="col-md-6">
                                    <label class="form-label">Mật khẩu mới</label>
                                    <input type="password" name="newPassword" class="form-control" minlength="8" autocomplete="new-password" required>
                                    <div class="form-text">Ít nhất 8 ký tự, gồm chữ hoa, chữ thường và số.</div>
                                </div>
                                <div class="col-md-6">
                                    <label class="form-label">Xác nhận mật khẩu mới</label>
                                    <input type="password" name="confirmPassword" class="form-control" minlength="8" autocomplete="new-password" required>
                                </div>
                                <div class="col-12">
                                    <button type="submit" class="btn btn-outline-danger px-4">Cập nhật mật khẩu</button>
                                </div>
                            </form>

                            <%-- UC 5: xác thực số điện thoại bằng OTP gửi qua Gmail --%>
                            <hr class="my-4">
                            <h6 class="fw-bold mb-3"><i class="fas fa-mobile-alt text-danger me-2"></i>Xác thực số điện thoại</h6>
                <p class="small text-muted mb-2">Mã OTP được gửi về email đăng ký của tài khoản (không gửi SMS) để xác nhận bạn là chủ tài khoản đang liên kết số này.</p>
                            <c:choose>
                                <c:when test="${empty sessionScope.loggedUser.phoneNumber}">
                                    <p class="text-muted mb-0">Hãy nhập số điện thoại ở trên rồi lưu để xác thực.</p>
                                </c:when>
                                <c:when test="${sessionScope.loggedUser.isPhoneVerified}">
                                    <span class="badge bg-success"><i class="fas fa-check-circle me-1"></i>Số <c:out value="${sessionScope.loggedUser.phoneNumber}"/> đã được xác thực</span>
                                </c:when>
                                <c:otherwise>
                                    <p class="mb-2">Số <strong><c:out value="${sessionScope.loggedUser.phoneNumber}"/></strong>
                                        <span class="badge bg-warning text-dark">Chưa xác thực</span></p>
                                    <small class="text-muted d-block mb-2">Mã OTP sẽ được gửi về email <c:out value="${sessionScope.loggedUser.email}"/>.</small>
                                    <form action="${pageContext.request.contextPath}/user" method="POST" class="d-inline">
                                        <input type="hidden" name="action" value="sendPhoneOtp">
                                        <button type="submit" class="btn btn-outline-danger btn-sm">
                                            <c:out value="${sessionScope.phoneOtpSent ? 'Gửi lại mã OTP' : 'Gửi mã OTP'}"/>
                                        </button>
                                    </form>
                                    <c:if test="${sessionScope.phoneOtpSent}">
                                        <form action="${pageContext.request.contextPath}/user" method="POST" class="d-flex gap-2 mt-3" style="max-width:360px;">
                                            <input type="hidden" name="action" value="verifyPhone">
                                            <input type="text" name="otp" class="form-control" maxlength="6" inputmode="numeric"
                                                   pattern="[0-9]{6}" placeholder="Nhập mã OTP 6 số" required>
                                            <button type="submit" class="btn btn-danger text-nowrap">Xác nhận</button>
                                        </form>
                                    </c:if>
                                </c:otherwise>
                            </c:choose>
                        </div>
                    </div>
                </div>
            </div>
            


<jsp:include page="/views/components/footer.jsp" />