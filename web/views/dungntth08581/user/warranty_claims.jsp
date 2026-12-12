<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@ taglib uri="jakarta.tags.core" prefix="c" %>
<%@ taglib uri="jakarta.tags.fmt" prefix="fmt" %>

<jsp:include page="/views/components/header.jsp" />
<jsp:include page="/views/components/sidebar.jsp" />

<div class="container-fluid">
    <div class="d-flex justify-content-between align-items-center mb-3 flex-wrap gap-2">
        <h3 class="fw-bold mb-0"><i class="fas fa-shield-halved text-danger me-2"></i>Bảo hành của tôi</h3>
        <a href="${pageContext.request.contextPath}/warranty-lookup" class="btn btn-outline-secondary btn-sm">
            <i class="fas fa-magnifying-glass me-1"></i>Tra cứu nhanh theo Serial
        </a>
    </div>

    <c:if test="${not empty sessionScope.message}">
        <div class="alert alert-success alert-dismissible fade show"><c:out value="${sessionScope.message}"/><button type="button" class="btn-close" data-bs-dismiss="alert"></button></div>
        <c:remove var="message" scope="session"/>
    </c:if>
    <c:if test="${not empty sessionScope.error}">
        <div class="alert alert-danger alert-dismissible fade show"><c:out value="${sessionScope.error}"/><button type="button" class="btn-close" data-bs-dismiss="alert"></button></div>
        <c:remove var="error" scope="session"/>
    </c:if>

    <!-- Form gửi yêu cầu bảo hành (UC 275) -->
    <div class="card border-0 shadow-sm rounded-4 mb-4">
        <div class="card-header bg-white border-bottom py-3 fw-bold">
            <i class="fas fa-paper-plane text-primary me-2"></i>Gửi yêu cầu bảo hành mới
        </div>
        <div class="card-body p-4">
            <c:choose>
                <c:when test="${empty warranties}">
                    <p class="text-muted mb-0">Bạn chưa có phiếu bảo hành điện tử nào được kích hoạt.</p>
                </c:when>
                <c:otherwise>
                    <form method="POST" action="${pageContext.request.contextPath}/warranty" id="warrantyClaimForm" class="row g-3 align-items-stretch">
                        <div class="col-12">
                            <label class="form-label fw-semibold">Chọn linh kiện / Serial <span class="text-danger">*</span></label>
                            <select name="warrantyId" class="form-select" required>
                                <option value="">-- Chọn phiếu bảo hành còn hạn --</option>
                                <c:forEach var="w" items="${warranties}">
                                    <c:if test="${w.status == 'ACTIVE'}">
                                        <option value="${w.warrantyId}" data-brand="<c:out value='${w.brandName}'/>"
                                                data-policy="<c:out value='${w.warrantyPolicy}'/>"
                                                data-exclusions="<c:out value='${w.warrantyExclusions}'/>"
                                                data-center="<c:out value='${w.warrantyServiceCenter}'/>"
                                                ${w.serialNumber == selectedSerial ? 'selected' : ''}>
                                            <c:out value="${w.partName}"/> | S/N: <c:out value="${w.serialNumber}"/> (Hạn: <fmt:formatDate value="${w.endDate}" pattern="dd/MM/yyyy"/>)
                                        </option>
                                    </c:if>
                                </c:forEach>
                            </select>
                        </div>
                        <div class="col-md-6">
                            <label class="form-label fw-semibold">Nhóm lỗi <span class="text-danger">*</span></label>
                            <select name="faultCategory" class="form-select" required>
                                <option value="">-- Chọn nhóm lỗi --</option>
                                <option>Không lên nguồn / Mất kết nối</option>
                                <option>Lỗi hiển thị / Màn hình xanh</option>
                                <option>Quá nhiệt / Quạt kêu to</option>
                                <option>Lỗi phím bấm / Cảm biến</option>
                                <option>Lỗi khác</option>
                            </select>
                        </div>
                        <div class="col-md-6">
                            <label class="form-label fw-semibold">Hình thức bảo hành <span class="text-danger">*</span></label>
                            <select name="appointmentMethod" class="form-select" required>
                                <option value="">-- Chọn hình thức --</option>
                                <option value="STORE">Mang trực tiếp ra cửa hàng</option>
                                <option value="COURIER">Gửi chuyển phát nhanh</option>
                            </select>
                        </div>
                        <div class="col-md-6">
                            <label class="form-label fw-semibold">Ngày dự kiến <span class="text-danger">*</span></label>
                            <input type="date" name="appointmentDate" class="form-control" min="<%= java.time.LocalDate.now() %>" required>
                        </div>
                        <div class="col-md-6">
                            <label class="form-label fw-semibold">Khung giờ dự kiến <span class="text-danger">*</span></label>
                            <select name="appointmentSlot" class="form-select" required>
                                <option value="">-- Chọn khung giờ --</option>
                                <option value="08:00-12:00">08:00 - 12:00</option>
                                <option value="13:00-17:00">13:00 - 17:00</option>
                                <option value="17:00-20:00">17:00 - 20:00</option>
                            </select>
                        </div>
                        <div class="col-12">
                            <label class="form-label fw-semibold">Ghi chú mô tả chi tiết (tối thiểu 15 ký tự) <span class="text-danger">*</span></label>
                            <textarea name="faultDescription" class="form-control" rows="3" minlength="15" maxlength="1500"
                                      placeholder="Mô tả hiện tượng, thời điểm xảy ra và cách tái hiện lỗi..." required></textarea>
                        </div>
                        <div class="col-12">
                            <div class="alert alert-warning mb-0" id="brandWarrantyPolicyBox">
                                <strong>Chính sách bảo hành hãng <span id="brandPolicyName">đang chọn</span>:</strong>
                                <div class="small mt-1" id="brandPolicyText">Vui lòng chọn linh kiện để xem chính sách của hãng.</div>
                                <div class="small mt-1" id="brandExclusionsText"></div>
                                <div class="small mt-1" id="brandServiceCenterText"></div>
                                <div class="form-check mt-2">
                                    <input class="form-check-input" type="checkbox" name="policyConfirmed" value="true" id="policyConfirmed" required>
                                    <label class="form-check-label fw-semibold" for="policyConfirmed">Tôi xác nhận sản phẩm đủ điều kiện bảo hành của hãng</label>
                                </div>
                            </div>
                        </div>
                        <div class="col-12 text-end">
                            <button type="submit" id="submitWarrantyClaim" class="btn btn-danger px-4" disabled>
                                <i class="fas fa-paper-plane me-1"></i>Gửi yêu cầu
                            </button>
                        </div>
                    </form>
                    <script>
                        (function () {
                            var form = document.getElementById('warrantyClaimForm');
                            var check = document.getElementById('policyConfirmed');
                            var submit = document.getElementById('submitWarrantyClaim');
                            var warrantySelect = form ? form.querySelector('[name="warrantyId"]') : null;
                            var brandName = document.getElementById('brandPolicyName');
                            var policyText = document.getElementById('brandPolicyText');
                            var exclusionsText = document.getElementById('brandExclusionsText');
                            var centerText = document.getElementById('brandServiceCenterText');
                            if (!form || !check || !submit) return;
                            function updateBrandPolicy() {
                                var option = warrantySelect && warrantySelect.selectedOptions.length ? warrantySelect.selectedOptions[0] : null;
                                if (!option || !option.value) {
                                    brandName.textContent = 'đang chọn';
                                    policyText.textContent = 'Vui lòng chọn linh kiện để xem chính sách của hãng.';
                                    exclusionsText.textContent = '';
                                    centerText.textContent = '';
                                } else {
                                    brandName.textContent = option.dataset.brand || 'hãng sản xuất';
                                    policyText.textContent = option.dataset.policy || 'Chưa cấu hình chính sách riêng cho hãng. Mặc định yêu cầu sản phẩm còn nguyên tem, không móp méo, cháy nổ hoặc vào nước.';
                                    exclusionsText.textContent = option.dataset.exclusions ? 'Điều kiện loại trừ: ' + option.dataset.exclusions : '';
                                    centerText.textContent = option.dataset.center ? 'Trung tâm tiếp nhận: ' + option.dataset.center : '';
                                }
                            }
                            if (warrantySelect) warrantySelect.addEventListener('change', updateBrandPolicy);
                            updateBrandPolicy();
                            function updateSubmit() { submit.disabled = !check.checked || !form.checkValidity(); }
                            form.addEventListener('input', updateSubmit);
                            form.addEventListener('change', updateSubmit);
                            form.addEventListener('submit', function (event) {
                                if (!check.checked || !form.checkValidity()) { event.preventDefault(); form.reportValidity(); }
                            });
                            updateSubmit();
                        })();
                    </script>
                </c:otherwise>
            </c:choose>
        </div>
    </div>

    <!-- Lịch sử yêu cầu bảo hành (UC 287) -->
    <div class="card border-0 shadow-sm rounded-4">
        <div class="card-header bg-white border-bottom py-3 fw-bold">
            <i class="fas fa-clock-rotate-left text-primary me-2"></i>Lịch sử yêu cầu bảo hành
        </div>
        <div class="card-body p-3">
            <div class="table-responsive">
                <table class="table table-hover align-middle">
                    <thead class="table-light">
                        <tr>
                            <th>#</th>
                            <th>Linh kiện & Serial</th>
                            <th>Mô tả lỗi</th>
                            <th>Trạng thái</th>
                            <th>Kết quả / Ghi chú</th>
                            <th>Thao tác</th>
                        </tr>
                    </thead>
                    <tbody>
                        <c:forEach var="c" items="${claims}">
                            <tr>
                                <td class="fw-bold">#${c.claimId}</td>
                                <td>
                                    <div class="fw-semibold"><c:out value="${c.partName}"/></div>
                                    <div class="small text-muted">S/N: <c:out value="${c.serialNumber}"/> &bull; Phiếu: <c:out value="${c.warrantyCode}"/></div>
                                </td>
                                <td><c:out value="${c.faultDescription}"/></td>
                                <td>
                                    <span class="badge ${c.status == 'COMPLETED' ? 'bg-success' : (c.status == 'REJECTED' ? 'bg-danger' : 'bg-info text-dark')}">
                                        <c:out value="${c.status}"/>
                                    </span>
                                </td>
                                <td class="small">
                                    <c:if test="${not empty c.rejectionReason}"><div class="text-danger">Lý do từ chối: <c:out value="${c.rejectionReason}"/></div></c:if>
                                    <c:if test="${not empty c.serviceCenterName}"><div>Trung tâm: <c:out value="${c.serviceCenterName}"/></div></c:if>
                                    <c:if test="${not empty c.resolutionNote}"><div>Kết quả: <c:out value="${c.resolutionNote}"/></div></c:if>
                                    <c:if test="${not empty c.replacementSerialNumber}"><div class="text-success fw-semibold">Serial đổi mới: <c:out value="${c.replacementSerialNumber}"/></div></c:if>
                                </td>
                                <td><button type="button" class="btn btn-sm btn-outline-primary" data-bs-toggle="modal" data-bs-target="#claimDetail-${c.claimId}">Xem chi tiết</button></td>
                            </tr>
                        </c:forEach>
                        <c:if test="${empty claims}">
                            <tr><td colspan="6" class="text-center text-muted py-4">Bạn chưa có yêu cầu bảo hành nào.</td></tr>
                        </c:if>
                    </tbody>
                </table>
            </div>
        </div>
    </div>

    <c:forEach var="c" items="${claims}">
        <div class="modal fade" id="claimDetail-${c.claimId}" tabindex="-1" aria-hidden="true">
            <div class="modal-dialog modal-lg modal-dialog-scrollable">
                <div class="modal-content">
                    <div class="modal-header">
                        <h5 class="modal-title fw-bold">Chi tiết yêu cầu bảo hành #${c.claimId}</h5>
                        <button type="button" class="btn-close" data-bs-dismiss="modal" aria-label="Đóng"></button>
                    </div>
                    <div class="modal-body">
                        <div class="row g-3 mb-3">
                            <div class="col-md-6"><div class="small text-muted">Linh kiện</div><strong><c:out value="${c.partName}"/></strong></div>
                            <div class="col-md-6"><div class="small text-muted">Số Serial</div><strong><c:out value="${c.serialNumber}"/></strong></div>
                            <div class="col-md-6"><div class="small text-muted">Lịch hẹn</div><strong><c:out value="${c.appointmentDate}"/> · <c:out value="${c.appointmentSlot}"/></strong></div>
                            <div class="col-md-6"><div class="small text-muted">Hình thức</div><strong><c:choose><c:when test="${c.appointmentMethod == 'STORE'}">Mang trực tiếp ra cửa hàng</c:when><c:when test="${c.appointmentMethod == 'COURIER'}">Gửi chuyển phát nhanh</c:when><c:otherwise>Chưa ghi nhận</c:otherwise></c:choose></strong></div>
                            <div class="col-12"><div class="small text-muted">Nhóm lỗi</div><c:out value="${c.faultCategory}"/></div>
                            <div class="col-12"><div class="small text-muted">Mô tả chi tiết</div><c:out value="${c.faultNotes}"/></div>
                            <div class="col-12"><div class="small text-muted">Tình trạng tiếp nhận</div><c:out value="${c.receivedCondition}"/></div>
                            <div class="col-12"><div class="small text-muted">Kết quả kiểm tra / xử lý kỹ thuật</div><c:out value="${c.resolutionNote}"/><c:if test="${not empty c.rejectionReason}"><div class="text-danger"><c:out value="${c.rejectionReason}"/></div></c:if></div>
                        </div>
                        <h6 class="fw-bold border-top pt-3">Timeline tiến trình xử lý</h6>
                        <c:choose>
                            <c:when test="${empty c.logs}"><div class="text-muted small">Chưa có cập nhật tiến trình.</div></c:when>
                            <c:otherwise>
                                <div class="border-start ps-3 ms-2">
                                    <c:forEach var="log" items="${c.logs}">
                                        <div class="pb-3">
                                            <div class="small text-muted"><fmt:formatDate value="${log.createdAt}" pattern="HH:mm - dd/MM/yyyy"/></div>
                                            <div class="fw-semibold"><c:out value="${log.status}"/></div>
                                            <div class="small"><c:out value="${log.note}"/></div>
                                        </div>
                                    </c:forEach>
                                </div>
                            </c:otherwise>
                        </c:choose>
                    </div>
                    <div class="modal-footer"><button type="button" class="btn btn-outline-secondary" data-bs-dismiss="modal">Đóng</button></div>
                </div>
            </div>
        </div>
    </c:forEach>
</div>

<jsp:include page="/views/components/footer.jsp" />