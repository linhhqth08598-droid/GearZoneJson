<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@ taglib uri="jakarta.tags.core" prefix="c" %>
<!-- Modal Tạo đơn nhập (kèm chi tiết) -->
<c:if test="${canManageInventory}">
<div class="modal fade" id="addPoModal" tabindex="-1">
    <div class="modal-dialog modal-xl modal-dialog-centered modal-dialog-scrollable">
        <div class="modal-content border-0 shadow-lg rounded-4">
            <c:if test="${canManageInventory}"><form action="${pageContext.request.contextPath}/admin/purchases" method="POST" id="addPoForm" novalidate>
                <input type="hidden" name="action" value="save">
                <div class="modal-header bg-white border-bottom border-primary border-3 py-3">
                    <h5 class="modal-title fw-bold text-primary"><i class="fas fa-plus-circle me-2"></i>Tạo Đơn Nhập Hàng</h5>
                    <button type="button" class="btn-close" data-bs-dismiss="modal"></button>
                </div>
                <div class="modal-body p-4">
                    <div id="poFormError" class="alert alert-danger py-2 d-none"></div>
                    <div class="row g-3 mb-3">
                        <div class="col-md-4">
                            <label class="form-label fw-semibold">Mã đơn (PO)</label>
                            <input type="text" name="poCode" class="form-control" maxlength="50"
                                   value="<c:out value='${suggestedPoCode}'/>" placeholder="Để trống = tự sinh mã">
                            <div class="form-text">Hệ thống gợi ý sẵn mã theo ngày, có thể sửa.</div>
                        </div>
                        <div class="col-md-5">
                            <label class="form-label fw-semibold">Nhà cung cấp *</label>
                            <select name="supplierId" id="poSupplier" class="form-select" required>
                                <option value="">-- Chọn Nhà Cung Cấp --</option>
                                <c:forEach var="sup" items="${suppliers}">
                                    <c:if test="${sup.status == 'ACTIVE'}">
                                        <option value="${sup.supplierId}"><c:out value="${sup.supplierName}"/></option>
                                    </c:if>
                                </c:forEach>
                            </select>
                            <div class="form-text">
                                Chưa có nhà cung cấp? <button type="button" class="btn btn-link btn-sm p-0 align-baseline" data-bs-target="#quickSupplierModal" onclick="event.preventDefault(); event.stopPropagation(); bootstrap.Modal.getOrCreateInstance(document.getElementById('quickSupplierModal')).show();"><i class="fas fa-plus-circle"></i> Thêm nhanh nhà cung cấp</button>
                            </div>
                        </div>
                        <div class="col-md-3">
                            <label class="form-label fw-semibold">Dự kiến giao (ETA) <span class="text-danger">*</span></label>
                            <input type="date" name="expectedDeliveryDate" id="poExpectedDeliveryDate" class="form-control" required>
                        </div>
                    </div>

                    <div class="d-flex justify-content-between align-items-center mb-2">
                        <h6 class="fw-bold mb-0"><i class="fas fa-boxes me-1 text-primary"></i>Linh kiện cần nhập *</h6>
                        <button type="button" class="btn btn-sm btn-outline-primary" id="btnAddLine"><i class="fas fa-plus me-1"></i>Thêm dòng</button>
                    </div>
                    <div class="table-responsive">
                        <table class="table table-bordered align-middle mb-2">
                            <thead class="table-light">
                                <tr>
                                    <th style="width:42%">Linh kiện (gõ SKU hoặc tên để tìm)</th>
                                    <th style="width:14%">Số lượng</th>
                                    <th style="width:20%">Đơn giá nhập (₫)</th>
                                    <th style="width:18%" class="text-end">Thành tiền</th>
                                    <th style="width:6%" class="text-center gz-action-column">Thao tác</th>
                                </tr>
                            </thead>
                            <tbody id="poLines"></tbody>
                            <tfoot>
                                <tr>
                                    <td colspan="3" class="text-end fw-bold">Tổng cộng</td>
                                    <td class="text-end fw-bold text-danger" id="poTotal">0 ₫</td>
                                    <td></td>
                                </tr>
                            </tfoot>
                        </table>
                    </div>
                    <div class="form-text">Mỗi linh kiện chỉ chọn 1 dòng. Có thể thêm / sửa dòng sau ở trang chi tiết đơn.</div>
                </div>
                <div class="modal-footer border-0 bg-light py-3">
                    <button type="button" class="btn btn-outline-secondary" data-bs-dismiss="modal">Hủy</button>
                    <button type="submit" class="btn btn-primary"><i class="fas fa-save me-1"></i>Lưu Đơn</button>
                </div>
            </form></c:if>
        </div>
    </div>
</div>



<div class="modal fade" id="quickSupplierModal" tabindex="-1"><div class="modal-dialog modal-dialog-centered"><div class="modal-content border-0 shadow-lg rounded-4"><c:if test="${canManageInventory}"><form action="${pageContext.request.contextPath}/admin/suppliers" method="POST" id="quickSupplierForm"><input type="hidden" name="action" value="save"><div class="modal-header"><h5 class="modal-title fw-bold">Thêm nhanh nhà cung cấp</h5><button type="button" class="btn-close" data-bs-dismiss="modal"></button></div><div class="modal-body"><div id="quickSupplierFeedback" class="alert alert-danger py-2 d-none" role="alert"></div><div class="mb-3"><label class="form-label fw-semibold">Tên nhà cung cấp *</label><input type="text" name="supplierName" class="form-control" maxlength="200" required></div><div class="mb-3"><label class="form-label fw-semibold">Người liên hệ</label><input type="text" name="contactName" class="form-control" maxlength="150"></div><div class="row g-2"><div class="col-md-6"><label class="form-label fw-semibold">Số điện thoại *</label><input type="text" name="phone" class="form-control" maxlength="30" required></div><div class="col-md-6"><label class="form-label fw-semibold">Email</label><input type="email" name="email" class="form-control" maxlength="150"></div></div><div class="mt-3"><label class="form-label fw-semibold">Địa chỉ</label><textarea name="address" class="form-control" rows="2" maxlength="500"></textarea></div><div class="form-text mt-2">Biểu mẫu dùng cùng các trường với trang quản lý nhà cung cấp. Sau khi lưu, danh sách nhà cung cấp sẽ mở ở tab riêng.</div></div><div class="modal-footer"><button type="button" class="btn btn-outline-secondary" data-bs-dismiss="modal">Hủy</button><button type="submit" class="btn btn-primary"><i class="fas fa-save me-1"></i>Lưu nhà cung cấp</button></div></form></c:if></div></div></div>
<!-- Modal Cập nhật trạng thái -->
<div class="modal fade" id="editStatusModal" tabindex="-1">
    <div class="modal-dialog modal-dialog-centered">
        <div class="modal-content border-0 shadow-lg rounded-4">
            <c:if test="${canManageInventory}"><form action="${pageContext.request.contextPath}/admin/purchases" method="POST">
                <input type="hidden" name="action" value="updateStatus">
                <input type="hidden" name="poId" id="editPoId">
                <div class="modal-header bg-white border-bottom border-primary border-3 py-3">
                    <h5 class="modal-title fw-bold text-primary"><i class="fas fa-edit me-2"></i>Cập nhật Trạng Thái Đơn</h5>
                    <button type="button" class="btn-close" data-bs-dismiss="modal"></button>
                </div>
                <div class="modal-body p-4">
                    <p class="mb-2">Mã đơn: <strong id="displayPoCode" class="text-danger"></strong></p>
                    <p class="mb-3">Trạng thái hiện tại: <strong id="displayPoCurrentStatus" class="text-primary"></strong></p>
                    <div class="mb-3">
                        <label class="form-label fw-semibold">Trạng thái mới</label>
                        <select name="status" id="editPoStatus" class="form-select">
                            <option value="CONFIRMED">Đã chốt</option>
                            <option value="RECEIVED">Đã nhập kho</option>
                            <option value="CANCELLED">Đã hủy</option>
                        </select>
                        <div class="form-text" id="statusHint"></div>
                    </div>
                </div>
                <div class="modal-footer border-0 bg-light py-3">
                    <button type="button" class="btn btn-outline-secondary" data-bs-dismiss="modal">Hủy</button>
                    <button type="submit" class="btn btn-primary">Cập nhật</button>
                </div>
            </form></c:if>
        </div>
    </div>
</div>

</c:if>
