<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@ taglib uri="jakarta.tags.core" prefix="c" %>
<%@ taglib uri="jakarta.tags.fmt" prefix="fmt" %>
<fmt:setTimeZone value="Asia/Ho_Chi_Minh"/>

<jsp:include page="/views/components/header.jsp" />
<jsp:include page="/views/components/sidebar.jsp" />
<div class="gz-page-frame gz-page-auto">

<div class="container-fluid">
    <div class="d-flex justify-content-between align-items-center mb-3 flex-wrap gap-2 gz-page-header">
        <h3 class="gz-page-title fw-bold mb-0"><i class="fas fa-shield-halved text-danger me-2"></i>Bảo hành của tôi</h3>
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


    <section class="gz-rp gz-rp-green mb-4" aria-labelledby="gzWpTitle">
        <div class="gz-rp-hero">
            <span class="gz-rp-hero-icon"><i class="fas fa-shield-alt"></i></span>
            <div class="gz-rp-hero-text">
                <h2 id="gzWpTitle" class="gz-rp-title">Bảo hành chính hãng – xử lý rõ ràng</h2>
                <p class="gz-rp-sub">Mỗi linh kiện được bảo hành theo Serial. Chọn phiếu còn hạn, mô tả lỗi và đặt lịch ngay trên trang này; GearZone sẽ phản hồi sớm.</p>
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
                                        <option value="${w.warrantyId}" data-category-id="${w.categoryId}" data-brand="<c:out value='${w.brandName}'/>"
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
                            <select name="faultCategory" id="warrantyFaultCategory" class="form-select" required>
                                <option value="">-- Chọn linh kiện trước --</option>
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
                            var faultSelect = form ? form.querySelector('[name="faultCategory"]') : null;
                            var brandName = document.getElementById('brandPolicyName');
                            var policyText = document.getElementById('brandPolicyText');
                            var exclusionsText = document.getElementById('brandExclusionsText');
                            var centerText = document.getElementById('brandServiceCenterText');
                            if (!form || !check || !submit) return;
                            var faultOptionsByCategory = {
                                1: ['Không nhận CPU/không boot', 'Quá nhiệt/sập nguồn', 'Lỗi chân tiếp xúc/nhân xử lý', 'Lỗi khác'],
                                2: ['Không POST/không nhận linh kiện', 'Lỗi cổng/khe kết nối', 'Lỗi nguồn/VRM', 'Lỗi khác'],
                                3: ['Không nhận RAM/không boot', 'Lỗi bộ nhớ/BSOD', 'Không chạy đúng xung/XMP', 'Lỗi khác'],
                                4: ['Không lên hình/không nhận VGA', 'Lỗi đồ họa/artefact', 'Quá nhiệt/quạt VGA', 'Lỗi khác'],
                                5: ['Không nhận ổ/không truy cập', 'Lỗi đọc ghi/SMART', 'Tốc độ lưu trữ bất thường', 'Lỗi khác'],
                                6: ['Không nhận ổ/không truy cập', 'Lỗi đọc ghi/SMART', 'Tốc độ lưu trữ bất thường', 'Lỗi khác'],
                                7: ['Không lên nguồn / Mất kết nối', 'Nguồn không ổn định/tiếng ồn', 'Mùi khét/quá nhiệt', 'Lỗi khác'],
                                8: ['Lỗi nút nguồn/cổng kết nối', 'Lỗi quạt/đèn RGB', 'Móp méo/khung vỏ', 'Lỗi khác'],
                                9: ['Quá nhiệt/không tản nhiệt', 'Lỗi bơm/quạt', 'Rò rỉ nước', 'Lỗi khác'],
                                10: ['Không lên hình/mất tín hiệu', 'Sọc/điểm chết/nhấp nháy', 'Lỗi màu/độ sáng', 'Lỗi khác'],
                                11: ['Không nhận phím/liệt phím', 'Double typing/loạn phím', 'Không nhận chuột/cảm biến', 'Lỗi nút/cuộn/scroll', 'Lỗi âm thanh/micro', 'Lỗi đèn/cổng kết nối', 'Lỗi khác']
                            };
                            var generalFaultOptions = ['Không lên nguồn / Mất kết nối', 'Lỗi hiển thị / Màn hình xanh', 'Quá nhiệt / Quạt kêu to', 'Lỗi phím bấm / Cảm biến', 'Lỗi khác'];
                            function updateFaultOptions(option) {
                                if (!faultSelect) return;
                                var categoryId = option && option.value ? parseInt(option.dataset.categoryId || '0', 10) : 0;
                                var choices = faultOptionsByCategory[categoryId] || generalFaultOptions;
                                faultSelect.replaceChildren(new Option('-- Chọn nhóm lỗi --', ''));
                                choices.forEach(function (label) { faultSelect.add(new Option(label, label)); });
                                faultSelect.disabled = !categoryId;
                            }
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
                                updateFaultOptions(option);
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


    <div class="card border-0 shadow-sm rounded-4">
        <div class="card-header bg-white border-bottom py-3 fw-bold">
            <i class="fas fa-clock-rotate-left text-primary me-2"></i>Lịch sử yêu cầu bảo hành
        </div>
        <div class="card-body p-3">
            <div class="table-responsive">
                <table class="table table-hover align-middle gz-user-warranty-table">
                    <thead class="table-light">
                        <tr>
                            <th>#</th>
                            <th>Linh kiện & Serial</th>
                            <th>Mô tả lỗi</th>
                            <th>Trạng thái</th>
                            <th>Thao tác</th>
                        </tr>
                    </thead>
                    <tbody>
                        <c:forEach var="c" items="${claims}">
                            <tr>
                                <td class="fw-bold">#${c.claimId}</td>
                                <td>
                                    <div class="fw-semibold"><c:out value="${c.partName}"/></div>
                                    <div class="small text-muted"><c:choose><c:when test="${not empty c.replacementSerialNumber and c.replacementSerialNumber != c.serialNumber}">Serial tiếp nhận (lỗi): <c:out value="${c.serialNumber}"/></c:when><c:otherwise>Serial: <c:out value="${c.serialNumber}"/></c:otherwise></c:choose></div>
                                    <c:if test="${not empty c.replacementSerialNumber and c.replacementSerialNumber != c.serialNumber}"><div class="small text-success fw-semibold">Serial đổi mới: <c:out value="${c.replacementSerialNumber}"/></div></c:if>
                                    <div class="small text-muted">Phiếu: <c:out value="${c.warrantyCode}"/></div>
                                </td>
                                <td><c:out value="${c.faultDescription}"/></td>
                                <td>
                                    <span class="badge ${c.status == 'COMPLETED' ? 'bg-success' : (c.status == 'REJECTED' ? 'bg-danger' : 'bg-info text-dark')}">
                                        <c:choose>
                                            <c:when test="${c.status == 'APPROVED'}">Đã duyệt tiếp nhận</c:when>
                                            <c:when test="${c.status == 'AT_SERVICE_CENTER'}">Đang gửi bảo hành hãng</c:when>
                                            <c:when test="${c.status == 'REPLACED'}">Đã đổi mới</c:when>
                                            <c:when test="${c.status == 'REJECTED'}">Từ chối bảo hành</c:when>
                                            <c:when test="${c.status == 'PENDING'}">Chờ tiếp nhận</c:when>
                                            <c:when test="${c.status == 'REPAIRED'}">Đã sửa chữa</c:when>
                                            <c:when test="${c.status == 'COMPLETED'}">Hoàn tất</c:when>
                                            <c:otherwise><c:out value="${c.status}"/></c:otherwise>
                                        </c:choose>
                                    </span>
                                </td>
                                <td><button type="button" class="btn btn-sm btn-outline-primary" data-bs-toggle="modal" data-bs-target="#claimDetail-${c.claimId}">Xem chi tiết</button></td>
                            </tr>
                        </c:forEach>
                        <c:if test="${empty claims}">
                            <tr><td colspan="5" class="text-center text-muted py-4">Bạn chưa có yêu cầu bảo hành nào.</td></tr>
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
                            <div class="col-md-6"><div class="small text-muted"><c:choose><c:when test="${not empty c.replacementSerialNumber and c.replacementSerialNumber != c.serialNumber}">Serial tiếp nhận (lỗi)</c:when><c:otherwise>Số Serial</c:otherwise></c:choose></div><strong><c:out value="${c.serialNumber}"/></strong></div>
                            <c:if test="${not empty c.replacementSerialNumber and c.replacementSerialNumber != c.serialNumber}"><div class="col-md-6"><div class="small text-muted">Serial đổi mới</div><strong class="text-success"><c:out value="${c.replacementSerialNumber}"/></strong></div></c:if>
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
                                            <div class="fw-semibold">
                                                <c:choose>
                                                    <c:when test="${log.status == 'APPROVED'}">Đã duyệt tiếp nhận</c:when>
                                                    <c:when test="${log.status == 'AT_SERVICE_CENTER'}">Đang gửi bảo hành hãng</c:when>
                                                    <c:when test="${log.status == 'REPLACED'}">Đã đổi mới</c:when>
                                                    <c:when test="${log.status == 'REJECTED'}">Từ chối bảo hành</c:when>
                                                    <c:when test="${log.status == 'PENDING'}">Chờ tiếp nhận</c:when>
                                                    <c:when test="${log.status == 'REPAIRED'}">Đã sửa chữa</c:when>
                                                    <c:when test="${log.status == 'COMPLETED'}">Hoàn tất</c:when>
                                                    <c:otherwise><c:out value="${log.status}"/></c:otherwise>
                                                </c:choose>
                                            </div>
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

<style>.gz-warranty-policy{border:1px solid #dbeafe!important;background:#fff}.gz-warranty-policy .card-body{line-height:1.5}.gz-warranty-policy .alert{border-radius:10px}.gz-user-warranty-table{width:100%;table-layout:fixed;font-size:.88rem}.gz-user-warranty-table th,.gz-user-warranty-table td{padding:.55rem;overflow-wrap:anywhere}.gz-user-warranty-table th:nth-child(1){width:7%}.gz-user-warranty-table th:nth-child(2){width:27%}.gz-user-warranty-table th:nth-child(3){width:25%}.gz-user-warranty-table th:nth-child(4){width:21%}.gz-user-warranty-table th:nth-child(5){width:20%}#brandWarrantyPolicyBox{border:1px solid #f0d58a;border-left:4px solid #e0a800;border-radius:10px;background:#fff9e8;padding:14px!important;line-height:1.5}#brandWarrantyPolicyBox strong{color:#7a5600}#brandWarrantyPolicyBox .small{font-size:.88rem}</style>
</div><%-- /gz-page-frame --%>
<jsp:include page="/views/components/footer.jsp" />
