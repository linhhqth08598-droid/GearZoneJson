<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@ taglib uri="jakarta.tags.core" prefix="c" %>
<%@ taglib uri="jakarta.tags.fmt" prefix="fmt" %>

<jsp:include page="/views/components/admin_header.jsp" />
<jsp:include page="/views/components/admin_sidebar.jsp" />

<div class="gz-admin-head d-flex justify-content-between flex-wrap flex-md-nowrap align-items-center pt-3 pb-2 mb-3 border-bottom">
    <h1 class="gz-admin-title h2"><i class="fas fa-undo-alt me-2"></i>Quản lý Yêu cầu Đổi trả &amp; Hoàn tiền</h1>
</div>

<c:if test="${not empty sessionScope.message}">
    <div class="alert alert-success alert-dismissible fade show" role="alert">
        <i class="fas fa-check-circle me-1"></i> <c:out value="${sessionScope.message}"/>
        <button type="button" class="btn-close" data-bs-dismiss="alert"></button>
    </div>
    <c:remove var="message" scope="session"/>
</c:if>
<c:if test="${not empty sessionScope.error}">
    <div class="alert alert-danger alert-dismissible fade show" role="alert">
        <i class="fas fa-exclamation-circle me-1"></i> <c:out value="${sessionScope.error}"/>
        <button type="button" class="btn-close" data-bs-dismiss="alert"></button>
    </div>
    <c:remove var="error" scope="session"/>
</c:if>

<%-- Thanh tìm kiếm & lọc: cùng kiểu với trang Linh kiện PC (khối riêng, nền trong suốt) --%>
<div class="card shadow-sm border-0 rounded-4 mb-4">
    <div class="card-body p-3">
        <form method="GET" action="${pageContext.request.contextPath}/admin/returns" class="gz-flatsearch gz-filterbar gz-admin-filterbar"><div class="gz-filter-field gz-filter-search"><label class="form-label small fw-semibold mb-1">Tìm kiếm</label><input class="form-control" type="search" name="keyword" value="<c:out value='${filterKeyword}'/>" placeholder="Mã yêu cầu, đơn hàng, khách, linh kiện..."></div><div class="gz-filter-field"><label class="form-label small fw-semibold mb-1">Trạng thái</label><select class="form-select" name="status"><option value="">Tất cả</option><option value="PENDING" ${filterStatus == 'PENDING' ? 'selected' : ''}>Chờ duyệt</option><option value="APPROVED" ${filterStatus == 'APPROVED' ? 'selected' : ''}>Đã duyệt</option><option value="RECEIVED" ${filterStatus == 'RECEIVED' ? 'selected' : ''}>Đã nhận hàng</option><option value="REFUNDED" ${filterStatus == 'REFUNDED' ? 'selected' : ''}>Đã hoàn tiền</option><option value="EXCHANGED" ${filterStatus == 'EXCHANGED' ? 'selected' : ''}>Đã đổi hàng</option><option value="REJECTED" ${filterStatus == 'REJECTED' ? 'selected' : ''}>Từ chối</option></select></div><div class="gz-filter-field"><label class="form-label small fw-semibold mb-1">Phương án</label><select class="form-select" name="resolution"><option value="">Tất cả</option><option value="EXCHANGE" ${filterResolution == 'EXCHANGE' ? 'selected' : ''}>Đổi hàng</option><option value="REFUND" ${filterResolution == 'REFUND' ? 'selected' : ''}>Hoàn tiền</option></select></div><div class="gz-filter-field"><label class="form-label small fw-semibold mb-1">Từ ngày</label><input class="form-control" type="date" name="from" value="${filterFrom}"></div><div class="gz-filter-field"><label class="form-label small fw-semibold mb-1">Đến ngày</label><input class="form-control" type="date" name="to" value="${filterTo}"></div><div class="gz-filter-actions"><button class="btn btn-primary" type="submit"><i class="fas fa-filter me-1"></i>Lọc</button><a class="btn btn-outline-secondary" href="${pageContext.request.contextPath}/admin/returns" title="Làm mới"><i class="fas fa-rotate"></i></a></div></form>
    </div>
</div>

<div class="card shadow-sm border-0 rounded-4">
    <div class="card-body p-4">
        <div class="table-responsive">
            <table class="gz-datatable table table-hover align-middle">
                <thead class="table-light">
                    <tr>
                        <th>Mã YC</th>
                        <th>Đơn / Khách</th>
                        <th>Linh kiện</th>
                        <th class="text-center">SL</th>
                        <th>Trạng thái</th>
                        <th>Ngày gửi</th>
                        <th class="gz-col-act gz-action-column">Thao tác</th>
                    </tr>
                </thead>
                <tbody>
                    <c:forEach var="r" items="${returnsList}">
                        <tr>
                            <td>#${r.returnId}</td>
                            <td>
                                <div class="fw-semibold"><c:out value="${r.orderCode}"/></div>
                                <small class="text-muted"><c:out value="${r.customerName}"/></small>
                            </td>
                            <td>
                                <div><c:out value="${r.partName}"/></div>
                                <c:if test="${not empty r.serialNumber}"><small class="text-muted">S/N: <c:out value="${r.serialNumber}"/></small></c:if>
                            </td>
                            <td class="text-center">${r.quantity}</td>
                            <td>
                                <c:choose>
                                    <c:when test="${r.status == 'PENDING'}"><span class="badge bg-warning text-dark">Chờ duyệt</span></c:when>
                                    <c:when test="${r.status == 'APPROVED'}"><span class="badge bg-primary">Đã duyệt</span></c:when>
                                    <c:when test="${r.status == 'RECEIVED'}"><span class="badge bg-info text-dark">Đã nhận hàng</span></c:when>
                                    <c:when test="${r.status == 'REFUNDED'}"><span class="badge bg-success">Đã hoàn tiền</span></c:when>
                                    <c:when test="${r.status == 'EXCHANGED'}"><span class="badge bg-primary">Đã đổi hàng</span></c:when>
                                    <c:when test="${r.status == 'REJECTED'}"><span class="badge bg-danger">Từ chối</span></c:when>
                                    <c:otherwise><span class="badge bg-secondary"><c:out value="${r.status}"/></span></c:otherwise>
                                </c:choose>
                            </td>
                            <td><fmt:formatDate value="${r.createdAt}" pattern="dd/MM/yyyy HH:mm"/></td>
                            <td class="gz-col-act">
                                <div class="gz-act">
                                    <button type="button" class="btn btn-sm btn-outline-secondary" data-bs-toggle="modal" data-bs-target="#detailModal-${r.returnId}">
                                        <i class="fas fa-eye"></i> Chi tiết
                                    </button>
                                    <c:if test="${r.status == 'PENDING'}">
                                        <form action="${pageContext.request.contextPath}/admin/returns" method="POST">
                                            <input type="hidden" name="returnId" value="${r.returnId}">
                                            <input type="hidden" name="action" value="approve">
                                            <button type="submit" class="btn btn-sm btn-outline-success" onclick="return confirm('Duyệt yêu cầu này?');">
                                                <i class="fas fa-check"></i> Duyệt
                                            </button>
                                        </form>
                                        <button type="button" class="btn btn-sm btn-outline-danger" data-bs-toggle="modal" data-bs-target="#rejectModal-${r.returnId}">
                                            <i class="fas fa-times"></i> Từ chối
                                        </button>
                                    </c:if>
                                    <c:if test="${r.status == 'APPROVED'}">
                                        <button type="button" class="btn btn-sm btn-outline-primary" data-bs-toggle="modal" data-bs-target="#receiveModal-${r.returnId}">
                                            <i class="fas fa-box"></i> Nhận hàng
                                        </button>
                                    </c:if>
                                </div>
                            </td>
                        </tr>
                    </c:forEach>
                    <c:if test="${empty returnsList}"><tr><td colspan="7" class="text-center text-muted py-4">Chưa có yêu cầu đổi trả nào.</td></tr></c:if>
                </tbody>
            </table>
        </div>
        <jsp:include page="/views/components/pagination.jsp"><jsp:param name="url" value="${paginationUrl}"/></jsp:include>
    </div>
</div>

<%-- Các modal đặt ngoài bảng --%>
<c:forEach var="r" items="${returnsList}">
    <%-- Chi tiết đầy đủ của yêu cầu --%>
    <div class="modal fade" id="detailModal-${r.returnId}" tabindex="-1" aria-hidden="true">
        <div class="modal-dialog modal-dialog-centered modal-lg modal-dialog-scrollable"><div class="modal-content">
            <div class="modal-header">
                <h5 class="modal-title"><i class="fas fa-undo-alt me-2 text-primary"></i>Chi tiết yêu cầu #${r.returnId}</h5>
                <button type="button" class="btn-close" data-bs-dismiss="modal"></button>
            </div>
            <div class="modal-body">
                <div class="gz-detail-grid">
                    <div class="gz-detail-item"><span class="gz-detail-k">Mã yêu cầu</span><span class="gz-detail-v">#${r.returnId}</span></div>
                    <div class="gz-detail-item"><span class="gz-detail-k">Ngày gửi</span><span class="gz-detail-v"><fmt:formatDate value="${r.createdAt}" pattern="dd/MM/yyyy HH:mm"/></span></div>
                    <div class="gz-detail-item"><span class="gz-detail-k">Đơn hàng</span><span class="gz-detail-v"><c:out value="${r.orderCode}"/></span></div>
                    <div class="gz-detail-item"><span class="gz-detail-k">Khách hàng</span><span class="gz-detail-v"><c:out value="${r.customerName}"/></span></div>
                    <div class="gz-detail-item"><span class="gz-detail-k">Linh kiện</span><span class="gz-detail-v"><c:out value="${r.partName}"/></span></div>
                    <div class="gz-detail-item"><span class="gz-detail-k">Số lượng</span><span class="gz-detail-v">${r.quantity}</span></div>
                    <c:if test="${not empty r.serialNumber}">
                        <div class="gz-detail-item gz-detail-full"><span class="gz-detail-k">Serial</span><span class="gz-detail-v"><c:out value="${r.serialNumber}"/></span></div>
                    </c:if>
                    <div class="gz-detail-item"><span class="gz-detail-k">Khách mong muốn</span>
                        <span class="gz-detail-v">
                            <c:choose><c:when test="${r.requestedResolution == 'EXCHANGE'}"><span class="text-primary fw-semibold">Đổi hàng mới</span></c:when><c:otherwise><span class="text-success fw-semibold">Hoàn tiền</span></c:otherwise></c:choose>
                        </span>
                    </div>
                    <div class="gz-detail-item"><span class="gz-detail-k">Trạng thái</span>
                        <span class="gz-detail-v">
                            <c:choose>
                                <c:when test="${r.status == 'PENDING'}"><span class="badge bg-warning text-dark">Chờ duyệt</span></c:when>
                                <c:when test="${r.status == 'APPROVED'}"><span class="badge bg-primary">Đã duyệt - chờ nhận hàng</span></c:when>
                                <c:when test="${r.status == 'RECEIVED'}"><span class="badge bg-info text-dark">Đã nhận hàng - chờ chọn phương án xử lý</span></c:when>
                                <c:when test="${r.status == 'REFUNDED'}"><span class="badge bg-success">Đã hoàn tiền</span></c:when>
                                <c:when test="${r.status == 'EXCHANGED'}"><span class="badge bg-primary">Đã đổi hàng</span></c:when>
                                <c:when test="${r.status == 'REJECTED'}"><span class="badge bg-danger">Từ chối</span></c:when>
                                <c:otherwise><span class="badge bg-secondary"><c:out value="${r.status}"/></span></c:otherwise>
                            </c:choose>
                        </span>
                    </div>
                    <div class="gz-detail-item gz-detail-full"><span class="gz-detail-k">Lý do của khách</span><span class="gz-detail-v"><c:out value="${r.reason}"/></span></div>

                    <c:if test="${r.status == 'REJECTED'}">
                        <div class="gz-detail-item gz-detail-full"><span class="gz-detail-k">Lý do từ chối</span><span class="gz-detail-v text-danger"><c:out value="${r.rejectionReason}"/></span></div>
                    </c:if>

                    <c:if test="${not empty r.returnedCondition}">
                        <div class="gz-detail-sec"><i class="fas fa-box-open me-1"></i>Tình trạng hàng nhận về</div>
                        <div class="gz-detail-item"><span class="gz-detail-k">Tình trạng</span><span class="gz-detail-v"><c:out value="${r.returnedCondition}"/></span></div>
                        <div class="gz-detail-item"><span class="gz-detail-k">Ngày nhận hàng</span><span class="gz-detail-v"><fmt:formatDate value="${r.receivedAt}" pattern="dd/MM/yyyy HH:mm"/></span></div>
                    </c:if>

                    <c:if test="${r.status == 'EXCHANGED'}">
                        <div class="gz-detail-sec"><i class="fas fa-exchange-alt me-1"></i>Thông tin đổi hàng</div>
                        <div class="gz-detail-item"><span class="gz-detail-k">Xử lý</span><span class="gz-detail-v text-primary fw-semibold">Đã xuất hàng thay thế cùng mã</span></div>
                        <div class="gz-detail-item"><span class="gz-detail-k">Ngày đổi</span><span class="gz-detail-v"><fmt:formatDate value="${r.exchangedAt}" pattern="dd/MM/yyyy HH:mm"/></span></div>
                        <c:if test="${not empty r.exchangeSerialNumber}">
                            <div class="gz-detail-item gz-detail-full"><span class="gz-detail-k">Serial mới</span><span class="gz-detail-v"><c:out value="${r.exchangeSerialNumber}"/></span></div>
                        </c:if>
                    </c:if>

                    <c:if test="${r.status == 'REFUNDED'}">
                        <div class="gz-detail-sec"><i class="fas fa-money-bill-wave me-1"></i>Thông tin hoàn tiền</div>
                        <div class="gz-detail-item"><span class="gz-detail-k">Số tiền hoàn</span><span class="gz-detail-v text-success fw-semibold"><fmt:formatNumber value="${r.refundAmount}" pattern="#,##0"/> ₫</span></div>
                        <div class="gz-detail-item"><span class="gz-detail-k">Phương thức</span>
                            <span class="gz-detail-v">
                                <c:choose>
                                    <c:when test="${r.refundMethod == 'ORIGINAL_PAYMENT'}">Hoàn về phương thức thanh toán gốc</c:when>
                                    <c:when test="${r.refundMethod == 'BANK_TRANSFER'}">Chuyển khoản ngân hàng</c:when>
                                    <c:when test="${r.refundMethod == 'CASH'}">Tiền mặt tại cửa hàng</c:when>
                                    <c:otherwise><c:out value="${r.refundMethod}"/></c:otherwise>
                                </c:choose>
                            </span>
                        </div>
                        <c:if test="${not empty r.refundTransactionCode}">
                            <div class="gz-detail-item"><span class="gz-detail-k">Mã giao dịch</span><span class="gz-detail-v"><c:out value="${r.refundTransactionCode}"/></span></div>
                        </c:if>
                        <div class="gz-detail-item"><span class="gz-detail-k">Ngày hoàn tiền</span><span class="gz-detail-v"><fmt:formatDate value="${r.refundedAt}" pattern="dd/MM/yyyy HH:mm"/></span></div>
                    </c:if>
                </div>
            </div>
            <div class="modal-footer">
                <c:if test="${r.status == 'RECEIVED'}">
                    <span class="me-auto small text-muted">Chọn phương án xử lý cho yêu cầu này:</span>
                    <button type="button" class="btn btn-outline-primary" data-gz-switch="#exchangeModal-${r.returnId}"><i class="fas fa-exchange-alt me-1"></i>Đổi hàng</button>
                    <button type="button" class="btn btn-outline-success" data-gz-switch="#refundModal-${r.returnId}"><i class="fas fa-money-bill-wave me-1"></i>Hoàn tiền</button>
                </c:if>
                <button type="button" class="btn btn-outline-secondary" data-bs-dismiss="modal">Đóng</button>
            </div>
        </div></div>
    </div>

    <c:if test="${r.status == 'PENDING'}">
    <div class="modal fade" id="rejectModal-${r.returnId}" tabindex="-1" aria-hidden="true">
        <div class="modal-dialog"><div class="modal-content">
            <form action="${pageContext.request.contextPath}/admin/returns" method="POST">
                <div class="modal-header">
                    <h5 class="modal-title">Từ chối yêu cầu #${r.returnId}</h5>
                    <button type="button" class="btn-close" data-bs-dismiss="modal"></button>
                </div>
                <div class="modal-body">
                    <input type="hidden" name="returnId" value="${r.returnId}">
                    <input type="hidden" name="action" value="reject">
                    <label class="form-label">Lý do từ chối</label>
                    <textarea name="reason" class="form-control" rows="3" required placeholder="Nhập lý do từ chối..."></textarea>
                </div>
                <div class="modal-footer"><button type="submit" class="btn btn-danger">Xác nhận từ chối</button></div>
            </form>
        </div></div>
    </div>
    </c:if>

    <c:if test="${r.status == 'APPROVED'}">
    <div class="modal fade" id="receiveModal-${r.returnId}" tabindex="-1" aria-hidden="true">
        <div class="modal-dialog"><div class="modal-content">
            <form action="${pageContext.request.contextPath}/admin/returns" method="POST">
                <div class="modal-header">
                    <h5 class="modal-title">Nhận hàng hoàn trả - yêu cầu #${r.returnId}</h5>
                    <button type="button" class="btn-close" data-bs-dismiss="modal"></button>
                </div>
                <div class="modal-body">
                    <input type="hidden" name="returnId" value="${r.returnId}">
                    <input type="hidden" name="action" value="receive">
                    <p class="mb-2">Linh kiện: <strong><c:out value="${r.partName}"/></strong> × ${r.quantity}</p>
                    <label class="form-label">Chọn nhanh tình trạng linh kiện</label>
                    <select name="conditionPreset" class="form-select mb-2 return-condition-preset">
                        <option value="Hàng còn nguyên seal, đầy đủ phụ kiện">Hàng còn nguyên seal, đầy đủ phụ kiện</option>
                        <option value="Hàng đã mở hộp, còn đầy đủ phụ kiện">Hàng đã mở hộp, còn đầy đủ phụ kiện</option>
                        <option value="Hàng có dấu hiệu đã sử dụng nhưng còn hoạt động">Đã sử dụng nhưng còn hoạt động</option>
                        <option value="Hàng trầy xước / thiếu phụ kiện">Trầy xước / thiếu phụ kiện</option>
                        <option value="Hàng lỗi, không hoạt động">Hàng lỗi, không hoạt động</option>
                        <option value="OTHER">Khác - tự nhập tình trạng</option>
                    </select>
                    <label class="form-label">Ghi chú tình trạng (không bắt buộc)</label>
                    <textarea name="conditionCustom" class="form-control return-condition-custom" rows="2" maxlength="450"
                              placeholder="Nhập mô tả chi tiết nếu cần..."></textarea>
                    <div class="form-text">Có thể chọn tình trạng có sẵn và bổ sung ghi chú; nếu chọn “Khác” cần nhập mô tả.</div>
                    <div class="alert alert-info small mt-3 mb-0">
                        Chỉ hàng còn nguyên seal, đầy đủ phụ kiện mới tự động được đưa Serial về IN_STOCK. Hàng đã bóc seal, trầy xước, thiếu phụ kiện hoặc hỏng lỗi sẽ chuyển Serial sang DAMAGED, không được bán như hàng mới.
                    </div>
                </div>
                <div class="modal-footer"><button type="submit" class="btn btn-primary">Xác nhận đã nhận hàng</button></div>
            </form>
        </div></div>
    </div>
    </c:if>

    <c:if test="${r.status == 'RECEIVED'}">
    <div class="modal fade" id="exchangeModal-${r.returnId}" tabindex="-1" aria-hidden="true">
        <div class="modal-dialog modal-dialog-centered"><div class="modal-content">
            <form action="${pageContext.request.contextPath}/admin/returns" method="POST">
                <div class="modal-header">
                    <h5 class="modal-title">Xác nhận đổi hàng - yêu cầu #${r.returnId}</h5>
                    <button type="button" class="btn-close" data-bs-dismiss="modal"></button>
                </div>
                <div class="modal-body">
                    <input type="hidden" name="returnId" value="${r.returnId}">
                    <input type="hidden" name="action" value="exchange">
                    <p>Bạn sẽ xuất <strong>${r.quantity} sản phẩm thay thế cùng mã linh kiện</strong> từ kho.</p>
                    <p class="small text-muted mb-0">Hệ thống kiểm tra tồn kho khả dụng và cấp serial mới (nếu sản phẩm có quản lý serial). Serial hàng khách trả sẽ không được cấp lại làm hàng đổi.</p>
                </div>
                <div class="modal-footer">
                    <button type="button" class="btn btn-outline-secondary" data-bs-dismiss="modal">Hủy</button>
                    <button type="submit" class="btn btn-primary"><i class="fas fa-exchange-alt me-1"></i>Xác nhận đổi hàng</button>
                </div>
            </form>
        </div></div>
    </div>
    <div class="modal fade" id="refundModal-${r.returnId}" tabindex="-1" aria-hidden="true">
        <div class="modal-dialog"><div class="modal-content">
            <form action="${pageContext.request.contextPath}/admin/returns" method="POST">
                <div class="modal-header">
                    <h5 class="modal-title">Hoàn tiền - yêu cầu #${r.returnId}</h5>
                    <button type="button" class="btn-close" data-bs-dismiss="modal"></button>
                </div>
                <div class="modal-body">
                    <input type="hidden" name="returnId" value="${r.returnId}">
                    <input type="hidden" name="action" value="refund">
                    <div class="mb-3">
                        <label class="form-label">Chọn số tiền hoàn (₫)</label>
                        <select class="form-select refund-amount-mode mb-2" data-target="refundAmount-${r.returnId}">
                            <option value="full">Hoàn toàn bộ giá trị hàng trả (<fmt:formatNumber value="${r.maxRefundAmount}" maxFractionDigits="0"/> ₫)</option>
                            <option value="custom">Tự nhập số tiền khác</option>
                        </select>
                        <input type="text" id="refundAmount-${r.returnId}" name="amount" data-money
                               data-max-amount="<fmt:formatNumber value='${r.maxRefundAmount}' maxFractionDigits='0' groupingUsed='false'/>" value="<fmt:formatNumber value='${r.maxRefundAmount}' maxFractionDigits='0'/>"
                               class="form-control refund-amount-input" inputmode="numeric" readonly required>
                        <div class="form-text">Tối đa <fmt:formatNumber value="${r.maxRefundAmount}" maxFractionDigits="0"/> ₫. Có thể chọn tự nhập để hoàn một phần; hệ thống sẽ từ chối nếu vượt giá trị hàng trả.</div>
                    </div>
                    <div class="mb-3">
                        <label class="form-label">Phương thức hoàn tiền</label>
                        <select name="method" class="form-select" required>
                            <option value="ORIGINAL_PAYMENT">Hoàn về phương thức thanh toán gốc</option>
                            <option value="BANK_TRANSFER">Chuyển khoản ngân hàng</option>
                            <option value="CASH">Tiền mặt tại cửa hàng</option>
                        </select>
                    </div>
                    <div class="mb-3">
                        <label class="form-label">Mã giao dịch hoàn tiền (bắt buộc nếu không phải tiền mặt)</label>
                        <input type="text" name="txCode" class="form-control" maxlength="100">
                    </div>
                </div>
                <div class="modal-footer"><button type="submit" class="btn btn-success">Xác nhận hoàn tiền</button></div>
            </form>
        </div></div>
    </div>
    </c:if>
</c:forEach>

<script>
document.querySelectorAll('.refund-amount-mode').forEach(function (select) {
    select.addEventListener('change', function () {
        var input = document.getElementById(this.dataset.target);
        if (!input) return;
        var max = input.dataset.maxAmount || '0';
        if (this.value === 'full') {
            input.value = window.gzFormatMoney ? window.gzFormatMoney(max) : max;
            input.readOnly = true;
        } else {
            input.readOnly = false;
            input.focus();
            input.select();
        }
    });
});
</script>
<script>
(function(){
  document.querySelectorAll(".return-condition-preset").forEach(function(select){
    var form=select.closest("form"); if(!form)return;
    var custom=form.querySelector(".return-condition-custom");
    function sync(){ if(!custom)return; custom.required=select.value==="OTHER"; custom.placeholder=select.value==="OTHER"?"Nhập tình trạng cụ thể (bắt buộc)...":"Nhập mô tả bổ sung nếu cần..."; }
    select.addEventListener("change",sync); sync();
    form.addEventListener("submit",function(e){ if(select.value==="OTHER"&&!custom.value.trim()){e.preventDefault();custom.focus();} });
  });
})();
</script>
<script>
/* Từ cửa sổ Chi tiết chuyển sang cửa sổ Đổi hàng / Hoàn tiền */
document.addEventListener('click', function (e) {
    var btn = e.target.closest('[data-gz-switch]');
    if (!btn) return;
    var cur = btn.closest('.modal');
    var next = document.querySelector(btn.getAttribute('data-gz-switch'));
    if (!cur || !next) return;
    cur.addEventListener('hidden.bs.modal', function once() {
        cur.removeEventListener('hidden.bs.modal', once);
        bootstrap.Modal.getOrCreateInstance(next).show();
    });
    bootstrap.Modal.getOrCreateInstance(cur).hide();
});
</script>
<jsp:include page="/views/components/footer.jsp" />
