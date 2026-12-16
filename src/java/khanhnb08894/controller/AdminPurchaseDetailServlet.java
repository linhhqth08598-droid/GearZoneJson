package khanhnb08894.controller;

import khanhnb08894.dao.PurchaseOrderDetailsDAO;
import khanhnb08894.PurchaseOrderDetailDTO;
import fourSome.model.Parts;
import fourSome.model.PurchaseOrderDetails;
import fourSome.util.FormInput;
import fourSome.util.JsonTableAccess;
import fourSome.util.JsonUnitOfWork;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.List;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import khanhnb08894.dao.PartsDAO;
import khanhnb08894.dao.PartSerialsDAO;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.Set;

@WebServlet(name = "AdminPurchaseDetailServlet", urlPatterns = {"/admin/purchase-detail", "/admin/purchase-details"})
public class AdminPurchaseDetailServlet extends HttpServlet {

    private static int jsonInt(JsonObject o,String key){return o==null||!o.has(key)||o.get(key).isJsonNull()?0:o.get(key).getAsInt();}
    private PurchaseOrderDetailsDAO detailDAO;
    private PartsDAO partsDAO;
    private PartSerialsDAO serialsDAO;

    @Override
    public void init() throws ServletException {
        detailDAO = new PurchaseOrderDetailsDAO();
        partsDAO = new PartsDAO();
        serialsDAO = new PartSerialsDAO();
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        response.setContentType("text/html;charset=UTF-8");
        String poIdParam = request.getParameter("poId");
        if (poIdParam == null || poIdParam.isEmpty()) {
            response.sendRedirect(request.getContextPath() + "/admin/purchases");
            return;
        }

        int poId;
        try {
            poId = Integer.parseInt(poIdParam.trim());
        } catch (NumberFormatException ex) {
            request.getSession().setAttribute("error", "Mã đơn nhập không hợp lệ.");
            response.sendRedirect(request.getContextPath() + "/admin/purchases");
            return;
        }
        if (getPoStatus(poId) == null) {
            request.getSession().setAttribute("error", "Không tìm thấy đơn nhập #" + poId + ".");
            response.sendRedirect(request.getContextPath() + "/admin/purchases");
            return;
        }
        List<PurchaseOrderDetailDTO> details = detailDAO.getDetailsByPoId(poId);
        List<Parts> partsList = partsDAO.getAll();
        final String poStatus = getPoStatus(poId);
        final boolean locked = isLocked(poStatus);
        final boolean pending = "PENDING".equalsIgnoreCase(poStatus);
        final boolean received = "RECEIVED".equalsIgnoreCase(poStatus);

        HttpSession session = request.getSession();
        String message = (String) session.getAttribute("message");
        String error = (String) session.getAttribute("error");
        session.removeAttribute("message");
        session.removeAttribute("error");

        try (PrintWriter out = response.getWriter()) {
            request.getRequestDispatcher("/views/components/admin_header.jsp").include(request, response);
            request.getRequestDispatcher("/views/components/admin_sidebar.jsp").include(request, response);
            out.flush();

            // Header & Nút quay lại
            out.println("<div class='d-flex justify-content-between align-items-center mb-4'>");
            out.println("<h2><i class='fas fa-boxes me-2 text-primary'></i>Chi tiết Đơn Nhập Hàng (PO ID: #" + poId + ")</h2>");
            out.println("<div>");
            out.println("<a href='" + request.getContextPath() + "/admin/supplier-returns' class='btn btn-outline-danger me-2'><i class='fas fa-undo me-1'></i> Xem DS Trả Hàng</a>");
            out.println("<a href='" + request.getContextPath() + "/admin/purchases' class='btn btn-outline-secondary'><i class='fas fa-arrow-left me-1'></i> Quay lại PO</a>");
            out.println("</div>");
            out.println("</div>");

            // Thông báo
            if (message != null) {
                out.println("<div class='alert alert-success alert-dismissible fade show'><i class='fas fa-check-circle me-1'></i> " + esc(message) + "<button type='button' class='btn-close' data-bs-dismiss='alert'></button></div>");
            }
            if (error != null) {
                out.println("<div class='alert alert-danger alert-dismissible fade show'><i class='fas fa-exclamation-circle me-1'></i> " + esc(error) + "<button type='button' class='btn-close' data-bs-dismiss='alert'></button></div>");
            }

            if (pending) {
                out.println("<div class='alert alert-warning py-2 small'><i class='fas fa-hourglass-half me-1'></i> Đơn đang <b>Chờ xác nhận</b>: có thể thêm / xóa linh kiện. Muốn nhận hàng & nhập Serial, hãy chuyển đơn sang <b>Đã chốt</b> ở trang danh sách. <b>Tồn kho chỉ được cộng khi đơn chuyển sang \"Đã nhập kho\".</b></div>");
            } else if (!locked) {
                out.println("<div class='alert alert-primary py-2 small'><i class='fas fa-clipboard-check me-1'></i> Đơn đã <b>Đã chốt</b>: nhập Serial theo hàng thực nhận, ghi nhận thiếu / sai / hỏng nếu có. Khi nhận xong, chuyển đơn sang <b>Đã nhập kho</b> để cộng tồn kho.</div>");
            }
            if (locked) {
                out.println("<div class='alert alert-secondary'><i class='fas fa-lock me-1'></i> Đơn nhập này đã ở trạng thái <b>Đã nhập kho / Đã hủy</b> nên bị khóa: không thể thêm, xóa linh kiện hoặc nhập thêm Serial." + (received ? " Chỉ có thể lập phiếu trả hàng." : "") + "</div>");
            } else {
            // Form thêm linh kiện vào đơn
            out.println("<div class='card shadow-sm border-0 rounded-4 mb-4'>");
            out.println("<div class='card-body p-4'>");
            out.println("<h5 class='card-title fw-bold text-primary mb-3'><i class='fas fa-plus-circle me-2'></i>Thêm linh kiện vào đơn nhập</h5>");
            out.println("<form action='" + request.getContextPath() + "/admin/purchase-detail' method='POST' class='row g-3' id='addDetailForm'>");
            out.println("<input type='hidden' name='action' value='addDetail'>");
            out.println("<input type='hidden' name='poId' value='" + poId + "'>");

            out.println("<div class='col-md-5'>");
            out.println("<label class='form-label small fw-semibold mb-1'>Linh kiện <span class='text-danger'>*</span></label>");
            out.println("<input type='text' id='addPartText' list='partsDatalist' class='form-control' autocomplete='off' placeholder='Gõ SKU hoặc tên linh kiện để tìm...' required>");
            out.println("<input type='hidden' name='partId' id='addPartId'>");
            out.println("<datalist id='partsDatalist'>");
            for (Parts p : partsList) {
                out.println("<option value='" + esc(p.getProductCode() + " - " + p.getPartName()) + "' data-id='" + p.getPartId() + "'></option>");
            }
            out.println("</datalist>");
            out.println("</div>");

            out.println("<div class='col-md-3'>");
            out.println("<label class='form-label small fw-semibold mb-1'>Số lượng <span class='text-danger'>*</span></label>");
            out.println("<input type='number' name='importQuantity' class='form-control' required min='1' max='1000000' value='10' placeholder='Số lượng'>");
            out.println("</div>");

            out.println("<div class='col-md-3'>");
            out.println("<label class='form-label small fw-semibold mb-1'>Đơn giá nhập <span class='text-danger'>*</span></label>");
            out.println("<input type='text' name='importUnitPrice' data-money class='form-control' required placeholder='Đơn giá nhập (VD: 2.500.000)'>");
            out.println("</div>");

            out.println("<div class='col-md-1 d-flex align-items-end'>");
            out.println("<button type='submit' class='btn btn-primary w-100'><i class='fas fa-plus'></i></button>");
            out.println("</div>");
            out.println("</form>");
            out.println("</div></div>");

            }

            // Bảng danh sách chi tiết đơn nhập & Nút tạo phiếu trả hàng nhanh
            out.println("<div class='card shadow-sm border-0 rounded-4'>");
            out.println("<div class='card-body p-4'>");
            out.println("<h5 class='card-title fw-bold mb-2'>Danh sách linh kiện trong đơn</h5>");
            out.println("<div class='small text-muted mb-3'><b>SL đặt nhập</b>: số lượng đặt mua từ nhà cung cấp. <b>Đã nhận</b>: số lượng thực tế đã về kho và đã nhập Serial. <b>Còn phải nhận</b> = đặt nhập − đã nhận − thiếu − giao sai − hỏng.</div>");
            out.println("<div class='table-responsive'>");
            out.println("<table class='table table-hover align-middle gz-po-items gz-table-row-auto'>");
            out.println("<thead class='table-light'><tr><th>ID</th><th>Mã SKU</th><th>Tên Linh Kiện</th><th title='Số lượng đặt mua từ nhà cung cấp'>SL đặt nhập</th><th title='Số lượng thực tế đã nhận và đã nhập Serial'>Đã nhận (có Serial)</th><th>Còn phải nhận</th><th>Thiếu / Sai / Hỏng</th><th>Đơn Giá</th><th>Thành Tiền</th><th class='text-center'>Thao tác</th></tr></thead>");
            out.println("<tbody>");
            StringBuilder modals = new StringBuilder();

            if (details.isEmpty()) {
                out.println("<tr><td colspan='10' class='text-center text-muted py-4'>Chưa có linh kiện nào trong đơn nhập này.</td></tr>");
            } else {
                for (PurchaseOrderDetailDTO item : details) {
                    double thanhTien = item.getImportQuantity() * item.getImportUnitPrice();
                    int remaining = Math.max(item.getImportQuantity() - item.getReceivedQuantity()
                            - item.getMissingQuantity() - item.getWrongItemQuantity() - item.getDamagedQuantity(), 0);
                    out.println("<tr>");
                    out.println("<td>#" + item.getPoDetailId() + "</td>");
                    out.println("<td><code>" + esc(item.getProductCode()) + "</code></td>");
                    out.println("<td class='fw-bold'>" + esc(item.getPartName()) + "</td>");
                    out.println("<td>" + item.getImportQuantity() + "</td>");
                    out.println("<td>" + item.getReceivedQuantity() + "</td>");
                    out.println("<td>" + (remaining == 0 ? "<span class='badge bg-success'>Đủ</span>" : "<b>" + remaining + "</b>") + "</td>");
                    out.println("<td class='gz-po-lack'><span class='text-warning'>Thiếu: " + item.getMissingQuantity() + "</span><span class='text-info'>Sai: " + item.getWrongItemQuantity() + "</span><span class='text-danger'>Hỏng: " + item.getDamagedQuantity() + "</span></td>");
                    out.println("<td class='text-danger'>" + String.format("%,.0f đ", item.getImportUnitPrice()) + "</td>");
                    out.println("<td class='text-danger fw-semibold'>" + String.format("%,.0f đ", thanhTien) + "</td>");
                    out.println("<td class='text-center'><div class='gz-po-actions'>");

                    if (!locked && !pending) {
                        out.println("<button type='button' class='gz-icon-btn gz-icon-btn-primary' title='Nhập Serial' aria-label='Nhập Serial' data-bs-toggle='modal' data-bs-target='#serialModal" + item.getPoDetailId() + "'><i class='fas fa-barcode'></i></button>");
                        out.println("<button type='button' class='gz-icon-btn gz-icon-btn-warning' title='Ghi nhận lệch' aria-label='Ghi nhận lệch' data-bs-toggle='modal' data-bs-target='#discrepancyModal" + item.getPoDetailId() + "'><i class='fas fa-clipboard-check'></i></button>");
                    }
                    out.println("<a class='gz-icon-btn' title='Xem Serial' aria-label='Xem Serial' href='" + request.getContextPath() + "/admin/part-serials?partId=" + item.getPartId() + "'><i class='fas fa-list'></i></a>");
                    // Nút mở modal / form trả hàng: chỉ khi hàng đã vào kho (đơn Đã nhập kho)
                    if (received) {
                        out.println("<button type='button' class='gz-icon-btn gz-icon-btn-danger' title='Trả hàng' aria-label='Trả hàng' data-bs-toggle='modal' data-bs-target='#returnModal" + item.getPoDetailId() + "'><i class='fas fa-undo'></i></button>");
                    }

                    if (!locked) {
                    // Form xóa chi tiết
                    out.println("<form action='" + request.getContextPath() + "/admin/purchase-detail' method='POST' class='m-0 d-inline-flex'>");
                    out.println("<input type='hidden' name='action' value='deleteDetail'>");
                    out.println("<input type='hidden' name='poDetailId' value='" + item.getPoDetailId() + "'>");
                    out.println("<input type='hidden' name='poId' value='" + poId + "'>");
                    out.println("<button type='submit' class='gz-icon-btn gz-icon-btn-danger' title='Xóa linh kiện' aria-label='Xóa linh kiện' onclick=\"return confirm('Xóa linh kiện này?');\"><i class='fas fa-trash'></i></button>");
                    out.println("</form>");

                    }

                    out.println("</div></td>");
                    out.println("</tr>");

                    // Modal ghi nhận / cập nhật / đặt lại số lượng thiếu / giao sai / hư hỏng
                    if (!locked) {
                    int modalId = item.getPoDetailId();
                    modals.append("<div class='modal fade' id='discrepancyModal" + modalId + "' tabindex='-1'>").append(System.lineSeparator());
                    modals.append("<div class='modal-dialog modal-dialog-centered'><div class='modal-content border-0 shadow-lg rounded-4'>").append(System.lineSeparator());
                    modals.append("<form id='discrepancyForm" + modalId + "' action='" + request.getContextPath() + "/admin/purchase-detail' method='POST'>").append(System.lineSeparator());
                    modals.append("<input type='hidden' name='action' value='recordDiscrepancy'><input type='hidden' name='poId' value='" + poId + "'><input type='hidden' name='poDetailId' value='" + modalId + "'>").append(System.lineSeparator());
                    modals.append("<div class='modal-header'><h5 class='modal-title fw-bold text-warning'>Đối chiếu hàng thực nhận</h5><button type='button' class='btn-close' data-bs-dismiss='modal'></button></div>").append(System.lineSeparator());
                    modals.append("<div class='modal-body'><p class='small text-muted'>Đã đặt: " + item.getImportQuantity() + " · Đã nhập Serial: " + item.getReceivedQuantity() + " · Hiện tại (Thiếu/Sai/Hỏng): " + item.getMissingQuantity() + "/" + item.getWrongItemQuantity() + "/" + item.getDamagedQuantity() + ".</p>").append(System.lineSeparator());
                    modals.append("<div class='form-check mb-2'><input class='form-check-input' type='checkbox' id='replaceDisc" + modalId + "' name='replaceExisting' value='1' checked><label class='form-check-label small fw-semibold' for='replaceDisc" + modalId + "'>Ghi đè / đặt lại tổng chênh lệch (bỏ chọn để cộng thêm)</label></div>").append(System.lineSeparator());
                    modals.append("<div class='row g-2'><div class='col-md-4'><label class='form-label'>Thiếu</label><input type='number' class='form-control' id='missInp" + modalId + "' name='missingQuantity' min='0' value='" + item.getMissingQuantity() + "' required></div>").append(System.lineSeparator());
                    modals.append("<div class='col-md-4'><label class='form-label'>Giao sai</label><input type='number' class='form-control' id='wrongInp" + modalId + "' name='wrongItemQuantity' min='0' value='" + item.getWrongItemQuantity() + "' required></div>").append(System.lineSeparator());
                    modals.append("<div class='col-md-4'><label class='form-label'>Hư hỏng</label><input type='number' class='form-control' id='dmgInp" + modalId + "' name='damagedQuantity' min='0' value='" + item.getDamagedQuantity() + "' required></div></div>").append(System.lineSeparator());
                    modals.append("<div class='d-flex justify-content-between align-items-center mt-2'><div class='form-text mb-0'>Tổng đã nhận + thiếu + sai + hỏng không được vượt số lượng đặt nhập.</div><button type='button' class='btn btn-sm btn-link text-danger p-0' onclick=\"var r=document.getElementById('replaceDisc" + modalId + "');if(r)r.checked=true;document.getElementById('missInp" + modalId + "').value=0;document.getElementById('wrongInp" + modalId + "').value=0;document.getElementById('dmgInp" + modalId + "').value=0;\">Đặt lại về 0</button></div></div>").append(System.lineSeparator());
                    modals.append("<div class='modal-footer'><button type='button' class='btn btn-outline-secondary' data-bs-dismiss='modal'>Hủy</button><button type='submit' class='btn btn-warning'>Lưu đối chiếu</button></div></form></div></div></div>").append(System.lineSeparator());
                    }

                    // Modal nhập Serial khi nhận hàng
                    if (!locked) {
                    modals.append("<div class='modal fade' id='serialModal" + item.getPoDetailId() + "' tabindex='-1'>").append('\n');
                    modals.append("<div class='modal-dialog modal-dialog-centered'><div class='modal-content border-0 shadow-lg rounded-4'>").append('\n');
                    modals.append("<form action='" + request.getContextPath() + "/admin/purchase-detail' method='POST'>").append('\n');
                    modals.append("<input type='hidden' name='action' value='receiveSerials'>").append('\n');
                    modals.append("<input type='hidden' name='poId' value='" + poId + "'>").append('\n');
                    modals.append("<input type='hidden' name='poDetailId' value='" + item.getPoDetailId() + "'>").append('\n');
                    modals.append("<input type='hidden' name='partId' value='" + item.getPartId() + "'>").append('\n');
                    modals.append("<div class='modal-header'><h5 class='modal-title fw-bold text-primary'><i class='fas fa-barcode me-2'></i>Nhận hàng & nhập Serial (SKU: " + esc(item.getProductCode()) + ")</h5>").append('\n');
                    modals.append("<button type='button' class='btn-close' data-bs-dismiss='modal'></button></div>").append('\n');
                    modals.append("<div class='modal-body p-4'>").append('\n');
                    modals.append("<p class='text-muted small mb-2'>Mỗi dòng 1 mã Serial. Số lượng thực nhận tự tính bằng số Serial duy nhất hợp lệ; Serial trùng bị từ chối (tối đa " + item.getImportQuantity() + ").</p>").append('\n');
                    modals.append("<textarea name='serialList' id='serialList" + item.getPoDetailId() + "' class='d-none' aria-hidden='true' tabindex='-1'></textarea>").append('\n');
                    modals.append("<div class='gz-serial-editor mb-1' id='serialEditor" + item.getPoDetailId() + "' data-detail-id='" + item.getPoDetailId() + "' role='group' aria-label='Danh sách Serial'>").append('\n');
                    modals.append("<input type='text' class='gz-serial-chip-edit' id='serialInput" + item.getPoDetailId() + "' autocomplete='off' aria-label='Nhập mã Serial' placeholder='Nhập Serial, nhấn Enter hoặc dấu phẩy để thêm...'></div>").append('\n');
                    modals.append("<div class='gz-serial-tools mb-2'>").append('\n');
                    modals.append("<label class='btn btn-sm btn-outline-secondary mb-0' for='serialFile" + item.getPoDetailId() + "'><i class='fas fa-file-import me-1'></i>Nhập CSV/TXT</label>").append('\n');
                    modals.append("<input type='file' id='serialFile" + item.getPoDetailId() + "' accept='.csv,.txt,text/csv,text/plain' hidden onchange='importPoSerialFile(this," + item.getPoDetailId() + ")'>").append('\n');
                    modals.append("<span class='small text-muted' id='serialCount" + item.getPoDetailId() + "'>0 Serial</span></div>").append('\n');
                    modals.append("<div class='form-text mb-3'>Dán nhiều mã Serial theo từng dòng, dấu phẩy hoặc chấm phẩy. Bấm vào tag để chỉnh sửa; nhấn Enter để xác nhận. File CSV/TXT tối đa 1 MB.</div>").append('\n');
                    modals.append("<div class='form-check mb-2'><input class='form-check-input' type='checkbox' name='autoGen' value='1' id='auto" + item.getPoDetailId() + "'><label class='form-check-label' for='auto" + item.getPoDetailId() + "'>Tạo nhanh dải Serial theo khoảng số (bỏ qua ô trên)</label></div>").append('\n');
                    modals.append("<div class='row g-2'><div class='col-12'><label class='form-label small mb-1'>Tiền tố</label><input type='text' name='autoPrefix' id='autoPrefix" + item.getPoDetailId() + "' autocomplete='off' class='form-control' value='SN-2026-' placeholder='Tiền tố'></div>").append('\n');
                    modals.append("<div class='col-6'><label class='form-label small mb-1'>Từ số</label><input type='number' name='autoFrom' id='autoFrom" + item.getPoDetailId() + "' autocomplete='off' class='form-control' min='0' placeholder='VD: 3262 (trống = nối tiếp)'></div>").append('\n');
                    modals.append("<div class='col-6'><label class='form-label small mb-1'>Đến số</label><input type='number' name='autoTo' id='autoTo" + item.getPoDetailId() + "' autocomplete='off' class='form-control' min='0' placeholder='VD: 4261'></div></div>").append('\n');
                    modals.append("<div class='form-text'>Số lượng = Đến − Từ + 1, tối đa " + Math.max(item.getImportQuantity() - item.getReceivedQuantity(), 0) + " (còn phải nhận). Bỏ trống \"Đến số\" = tạo đủ số còn phải nhận.</div>").append('\n');
                    modals.append("</div><div class='modal-footer border-0 bg-light'>").append('\n');
                    modals.append("<button type='button' class='btn btn-outline-secondary' data-bs-dismiss='modal'>Hủy</button>").append('\n');
                    modals.append("<button type='submit' class='btn btn-primary'>Lưu Serial</button>").append('\n');
                    modals.append("</div></form></div></div></div>").append('\n');

                    }

                    // Modal tạo phiếu trả hàng cho từng dòng sản phẩm
                    modals.append("<div class='modal fade' id='returnModal" + item.getPoDetailId() + "' tabindex='-1'>").append('\n');
                    modals.append("<div class='modal-dialog modal-dialog-centered'><div class='modal-content border-0 shadow-lg rounded-4'>").append('\n');
                    modals.append("<form action='" + request.getContextPath() + "/admin/purchase-detail' method='POST'>").append('\n');
                    modals.append("<input type='hidden' name='action' value='createReturn'>").append('\n');
                    modals.append("<input type='hidden' name='poId' value='" + poId + "'>").append('\n');
                    modals.append("<input type='hidden' name='partId' value='" + item.getPartId() + "'>").append('\n');
                    modals.append("<div class='modal-header bg-white border-bottom border-danger border-3 py-3'>").append('\n');
                    modals.append("<h5 class='modal-title fw-bold text-danger'><i class='fas fa-undo me-2'></i>Lập Phiếu Trả Hàng (SKU: " + esc(item.getProductCode()) + ")</h5>").append('\n');
                    modals.append("<button type='button' class='btn-close' data-bs-dismiss='modal'></button></div>").append('\n');
                    modals.append("<div class='modal-body p-4'>").append('\n');
                    int maxReturnQty = Math.max(item.getReceivedQuantity(), 1);
                    modals.append("<div class='mb-3'><label class='form-label fw-semibold'>Số lượng trả *</label><input type='number' name='returnQty' class='form-control' required min='1' max='" + maxReturnQty + "' value='1'><div class='form-text'>Đã nhận: " + item.getReceivedQuantity() + " (tối đa trả: " + maxReturnQty + ").</div></div>").append('\n');

                    // FIX LỖI Ở ĐÂY: Đổi value thành tiếng Anh chuẩn (DEFECTIVE, DAMAGED, WRONG_ITEM, OTHER)
                    modals.append("<div class='mb-3'><label class='form-label fw-semibold'>Loại lỗi (Defect Type)</label><select name='defectType' class='form-select'><option value='DEFECTIVE'>Lỗi kỹ thuật</option><option value='DAMAGED'>Móp méo vỏ</option><option value='WRONG_ITEM'>Giao sai loại</option><option value='OTHER'>Lý do khác</option></select></div>").append('\n');

                    modals.append("<div class='mb-3'><label class='form-label fw-semibold'>Lý do chi tiết</label><textarea name='reason' class='form-control' rows='2' placeholder='Nhập lý do hoàn trả...'></textarea></div>").append('\n');
                    modals.append("</div><div class='modal-footer border-0 bg-light py-3'>").append('\n');
                    modals.append("<button type='button' class='btn btn-outline-secondary' data-bs-dismiss='modal'>Hủy</button>").append('\n');
                    modals.append("<button type='submit' class='btn btn-danger'>Xác nhận Trả Hàng</button>").append('\n');
                    modals.append("</div></form></div></div></div>").append('\n');
                }
            }

            out.println("</tbody></table></div><style>.gz-po-actions{min-width:250px;white-space:nowrap}.gz-po-actions .btn{margin-bottom:3px}</style></div></div>");
            out.println(modals.toString());
            if (!locked) {
                out.println("<script>"
                        + "function gzPoSerialEditor(id){var ed=document.getElementById('serialEditor'+id);if(!ed)return null;if(ed._gz)return ed._gz;var input=document.getElementById('serialInput'+id),hidden=document.getElementById('serialList'+id),count=document.getElementById('serialCount'+id),tags=[],editing=-1;"
                        + "function uniq(l){var s={};return l.map(function(x){return String(x||'').trim();}).filter(function(x){var k=x.toUpperCase();if(!k||s[k])return false;s[k]=1;return true;});}"
                        + "function sync(){hidden.value=tags.join('\\n');if(count)count.textContent=tags.length+' Serial';}"
                        + "function render(){Array.prototype.forEach.call(ed.querySelectorAll('.gz-serial-chip'),function(n){n.remove();});tags.forEach(function(v,i){var c=document.createElement('button');c.type='button';c.className='gz-serial-chip';c.textContent=v;c.title='Bấm để sửa Serial này';c.addEventListener('click',function(){if(editing>=0&&input.value.trim())commit();editing=i;input.value=tags[i];input.focus();input.select();});ed.insertBefore(c,input);});sync();}"
                        + "function commit(){var v=input.value.trim();if(!v)return;if(editing>=0){tags[editing]=v;editing=-1;}else tags.push(v);tags=uniq(tags);input.value='';render();}"
                        + "function addMany(raw){var vals=String(raw||'').split(/[\\r\\n,;\\t]+/).map(function(v){return v.trim();}).filter(Boolean);if(input.value.trim())commit();tags=uniq(tags.concat(vals));render();}"
                        + "input.addEventListener('keydown',function(e){if(e.key==='Enter'||e.key===','){e.preventDefault();e.stopPropagation();commit();}else if(e.key==='Backspace'&&!input.value&&tags.length){e.preventDefault();input.value=tags.pop();editing=-1;render();}});"
                        + "input.addEventListener('paste',function(e){var t=(e.clipboardData||window.clipboardData).getData('text');if(/[\\r\\n,;]/.test(t)){e.preventDefault();addMany(t);}});"
                        + "input.addEventListener('blur',function(){if(input.value.trim())commit();});ed.addEventListener('click',function(e){if(e.target===ed)input.focus();});"
                        + "var form=ed.closest('form');if(form)form.addEventListener('submit',function(){if(input.value.trim())commit();sync();});"
                        + "ed._gz={add:addMany};render();return ed._gz;}"
                        + "function importPoSerialFile(input,id){var f=input.files&&input.files[0];if(!f)return;if(f.size>1048576){alert('File vượt quá 1 MB.');input.value='';return;}var r=new FileReader();r.onload=function(){var e=gzPoSerialEditor(id);if(e)e.add(String(r.result||'').replace(/^\\uFEFF/,''));input.value='';};r.onerror=function(){alert('Không đọc được file Serial.');input.value='';};r.readAsText(f,'UTF-8');}"
                        + "document.addEventListener('DOMContentLoaded',function(){Array.prototype.forEach.call(document.querySelectorAll('.gz-serial-editor[data-detail-id]'),function(ed){gzPoSerialEditor(ed.getAttribute('data-detail-id'));});});"
                        + "document.addEventListener('DOMContentLoaded',function(){"
                        + "var f=document.getElementById('addDetailForm');if(!f)return;"
                        + "var t=document.getElementById('addPartText'),h=document.getElementById('addPartId'),dl=document.getElementById('partsDatalist'),m={};"
                        + "Array.prototype.forEach.call(dl.options,function(o){m[o.value]=o.getAttribute('data-id');});"
                        + "t.addEventListener('input',function(){h.value=m[t.value]||'';t.setCustomValidity('');});"
                        + "f.addEventListener('submit',function(e){"
                        + "if(!h.value){e.preventDefault();t.setCustomValidity('Hãy chọn linh kiện từ danh sách gợi ý.');t.reportValidity();return;}"
                        + "var p=(f.importUnitPrice.value||'').replace(/\\D/g,'');"
                        + "if(!p||parseInt(p,10)<1){e.preventDefault();f.importUnitPrice.setCustomValidity('Vui lòng nhập đơn giá nhập lớn hơn 0.');f.importUnitPrice.reportValidity();}"
                        + "});"
                        + "f.importUnitPrice.addEventListener('input',function(){f.importUnitPrice.setCustomValidity('');});"
                        + "});</script>");
            }
            out.flush();
            request.getRequestDispatcher("/views/components/footer.jsp").include(request, response);
        }
    }

    /** Trạng thái hiện tại của PO (null nếu không có). */
    private String getPoStatus(int poId) {
        try { for(JsonElement e:JsonTableAccess.rows("purchase_orders")){JsonObject o=e.getAsJsonObject();if(o.has("po_id")&&!o.get("po_id").isJsonNull()&&o.get("po_id").getAsInt()==poId)return o.has("status")&&!o.get("status").isJsonNull()?o.get("status").getAsString():null;} }
        catch(Exception e){e.printStackTrace();}
        return null;
    }

    /** PO đã nhập kho / đã hủy thì khóa cứng: không thêm, xóa linh kiện hay nhập thêm Serial. */
    private static boolean isLocked(String status) {
        return "RECEIVED".equalsIgnoreCase(status) || "CANCELLED".equalsIgnoreCase(status);
    }

    private static String esc(String t) {
        return t == null ? "" : t.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("'", "&#39;");
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        HttpSession session = request.getSession();
        String action = request.getParameter("action");
        String poId = request.getParameter("poId");

        try {
            int poIdInt = FormInput.parseInt(poId, "mã đơn nhập", 1, Integer.MAX_VALUE);
            String curStatus = getPoStatus(poIdInt);
            if (curStatus == null) {
                throw new IllegalStateException("Không tìm thấy đơn nhập #" + poIdInt + ".");
            }
            if (("addDetail".equals(action) || "deleteDetail".equals(action) || "receiveSerials".equals(action) || "recordDiscrepancy".equals(action))
                    && isLocked(curStatus)) {
                throw new IllegalStateException("Đơn nhập đã ở trạng thái Đã nhập kho / Đã hủy nên bị khóa, không thể thêm, xóa linh kiện, nhập Serial hay ghi nhận chênh lệch.");
            }
            if (("receiveSerials".equals(action) || "recordDiscrepancy".equals(action)) && "PENDING".equalsIgnoreCase(curStatus)) {
                throw new IllegalStateException("Đơn đang ở trạng thái \"Chờ xác nhận\". Hãy chuyển đơn sang \"Đã chốt\" ở trang danh sách trước khi nhận hàng / nhập Serial.");
            }
            if ("createReturn".equals(action) && !"RECEIVED".equalsIgnoreCase(curStatus)) {
                throw new IllegalStateException("Chỉ lập được phiếu trả hàng khi đơn đã ở trạng thái \"Đã nhập kho\".");
            }
            if ("addDetail".equals(action)) {
                int addQty = FormInput.parseInt(request.getParameter("importQuantity"), "số lượng nhập", 1, 1_000_000);
                long addPriceVal = FormInput.parseMoney(request.getParameter("importUnitPrice"), "đơn giá nhập");
                if (addPriceVal < 1) throw new IllegalArgumentException("Đơn giá nhập phải lớn hơn 0.");
                double addPrice = (double) addPriceVal;
                String partIdRaw = request.getParameter("partId");
                if (partIdRaw == null || partIdRaw.trim().isEmpty()) {
                    throw new IllegalArgumentException("Vui lòng chọn linh kiện từ danh sách gợi ý.");
                }
                int addPartId = FormInput.parseInt(partIdRaw, "linh kiện", 1, Integer.MAX_VALUE);
                for (PurchaseOrderDetailDTO existing : detailDAO.getDetailsByPoId(poIdInt)) {
                    if (existing.getPartId() == addPartId) {
                        throw new IllegalArgumentException("Linh kiện này đã có trong đơn nhập (dòng #" + existing.getPoDetailId()
                                + "). Hãy xóa dòng cũ rồi thêm lại với số lượng mới.");
                    }
                }
                PurchaseOrderDetails detail = new PurchaseOrderDetails();
                detail.setPoId(poIdInt);
                detail.setPartId(addPartId);
                detail.setImportQuantity(addQty);
                detail.setImportUnitPrice(addPrice);

                if (detailDAO.insertDetail(detail)) {
                    session.setAttribute("message", "Thêm linh kiện thành công!");
                } else {
                    session.setAttribute("error", "Lỗi khi thêm linh kiện.");
                }
            } else if ("deleteDetail".equals(action)) {
                int poDetailId = FormInput.parseInt(request.getParameter("poDetailId"), "dòng linh kiện", 1, Integer.MAX_VALUE);
                for (PurchaseOrderDetailDTO existing : detailDAO.getDetailsByPoId(poIdInt)) {
                    if (existing.getPoDetailId() == poDetailId && existing.getReceivedQuantity() > 0) {
                        throw new IllegalStateException("Dòng này đã nhập " + existing.getReceivedQuantity()
                                + " Serial nên không thể xóa. Hãy lập phiếu trả hàng nếu cần hoàn lại.");
                    }
                }
                if (detailDAO.deleteDetail(poDetailId)) {
                    session.setAttribute("message", "Đã xóa linh kiện!");
                } else {
                    session.setAttribute("error", "Lỗi khi xóa linh kiện.");
                }
            } else if ("receiveSerials".equals(action)) {
                int poDetailId = FormInput.parseInt(request.getParameter("poDetailId"), "dòng linh kiện", 1, Integer.MAX_VALUE);
                int pId = FormInput.parseInt(request.getParameter("partId"), "linh kiện", 1, Integer.MAX_VALUE);
                List<String> serials = new ArrayList<>();
                boolean autoGen = "1".equals(request.getParameter("autoGen"));
                String autoPrefix = "SN-2026-";
                Integer autoFrom = null, autoTo = null;
                if (autoGen) {
                    String pf = request.getParameter("autoPrefix");
                    if (pf != null && !pf.trim().isEmpty()) autoPrefix = pf.trim();
                    String f = request.getParameter("autoFrom"), t = request.getParameter("autoTo");
                    if (f != null && !f.trim().isEmpty()) autoFrom = FormInput.parseInt(f, "từ số", 0, Integer.MAX_VALUE);
                    if (t != null && !t.trim().isEmpty()) autoTo = FormInput.parseInt(t, "đến số", 0, Integer.MAX_VALUE);
                    if (autoFrom != null && autoTo != null && autoTo < autoFrom) throw new IllegalArgumentException("\"Đến số\" phải lớn hơn hoặc bằng \"Từ số\".");
                } else {
                    Set<String> uniq = new LinkedHashSet<>();
                    for (String line : String.valueOf(request.getParameter("serialList")).split("[,;\\t\\r\\n]+")) {
                        String sn = line.trim();
                        if (sn.isEmpty() || sn.equals("null")) continue;
                        if (!uniq.add(sn)) throw new IllegalArgumentException("Mã Serial bị lặp trong danh sách: " + sn);
                    }
                    serials.addAll(uniq);
                }
                if (!autoGen && serials.isEmpty()) throw new IllegalArgumentException("Chưa nhập Serial nào.");
                try (JsonUnitOfWork uow=JsonUnitOfWork.begin()) {
                    JsonObject detail=uow.find("purchase_order_details","po_detail_id",poDetailId);
                    if(detail==null||!detail.has("part_id")||detail.get("part_id").getAsInt()!=pId)throw new IllegalArgumentException("Không tìm thấy dòng nhập hàng.");
                    int importQty=Math.max(0,detail.get("import_quantity").getAsInt()-detail.get("received_quantity").getAsInt()
                            -jsonInt(detail,"missing_quantity")-jsonInt(detail,"wrong_item_quantity")-jsonInt(detail,"damaged_quantity"));
                    if(autoGen){
                        long start=autoFrom==null?1:autoFrom;
                        if(autoFrom==null){for(JsonElement se:uow.table("part_serials")){JsonObject so=se.getAsJsonObject();String old=so.has("serial_number")&&!so.get("serial_number").isJsonNull()?so.get("serial_number").getAsString():"";
                            if(old.startsWith(autoPrefix)){try{start=Math.max(start,Long.parseLong(old.substring(autoPrefix.length()))+1);}catch(Exception ignored){}}}}
                        long end=autoTo==null?start+Math.max(importQty,1)-1:autoTo;long count=end-start+1;
                        if(count<1)throw new IllegalArgumentException("Khoảng số không hợp lệ.");
                        if(count>importQty)throw new IllegalArgumentException("Khoảng số vượt số lượng còn phải nhận ("+importQty+").");
                        int width=Math.max(4,String.valueOf(end).length());for(long x=start;x<=end;x++)serials.add(autoPrefix+String.format("%0"+width+"d",x));
                    }
                    for(String sn:serials)if(sn.length()>100)throw new IllegalArgumentException("Serial quá 100 ký tự: "+sn);
                    List<String> dups=new ArrayList<>();for(String sn:serials)if(serialsDAO.exists(uow,sn))dups.add(sn);
                    if(!dups.isEmpty())throw new IllegalArgumentException("Serial đã tồn tại: "+String.join(", ",dups.subList(0,Math.min(dups.size(),5))));
                    if(importQty<=0)throw new IllegalArgumentException("Dòng này đã nhận đủ số lượng.");
                    if(serials.size()>importQty)throw new IllegalArgumentException("Số Serial vượt số lượng còn phải nhận ("+importQty+").");
                    serialsDAO.insertBatch(uow,pId,serials,poIdInt,poDetailId);
                    detail.addProperty("received_quantity",detail.get("received_quantity").getAsInt()+serials.size());
                    uow.commit("Receive serials for PO "+poIdInt);
                    session.setAttribute("message","Đã ghi nhận "+serials.size()+" Serial. Tồn kho sẽ được cộng khi đơn chuyển sang Đã nhập kho.");
                }
            } else if ("recordDiscrepancy".equals(action)) {
                int detailId = FormInput.parseInt(request.getParameter("poDetailId"), "dòng linh kiện", 1, Integer.MAX_VALUE);
                int missing = FormInput.parseInt(request.getParameter("missingQuantity"), "số lượng thiếu", 0, 1_000_000);
                int wrong = FormInput.parseInt(request.getParameter("wrongItemQuantity"), "số lượng giao sai", 0, 1_000_000);
                int damaged = FormInput.parseInt(request.getParameter("damagedQuantity"), "số lượng hư hỏng", 0, 1_000_000);
                boolean replaceExisting = "1".equals(request.getParameter("replaceExisting"));
                String result = detailDAO.recordDiscrepancy(poIdInt, detailId, missing, wrong, damaged, replaceExisting);
                if (result == null) {
                    session.setAttribute("message", replaceExisting
                            ? "Đã cập nhật số lượng thiếu / giao sai / hư hỏng. Tồn kho không thay đổi."
                            : "Đã cộng thêm số lượng thiếu / giao sai / hư hỏng. Tồn kho không thay đổi.");
                } else {
                    session.setAttribute("error", result);
                }
            } else if ("createReturn".equals(action)) {
                int pId = FormInput.parseInt(request.getParameter("partId"), "linh kiện", 1, Integer.MAX_VALUE);
                int qty = FormInput.parseInt(request.getParameter("returnQty"), "số lượng trả", 1, 1_000_000);
                String defect = request.getParameter("defectType");
                String reason = request.getParameter("reason");
                fourSome.model.Users loggedUser = (fourSome.model.Users) session.getAttribute("loggedUser");
                Integer userId = loggedUser != null ? loggedUser.getUserId() : null;

                String returnCode = new khanhnb08894.service.SupplierService()
                        .createSupplierReturn(poIdInt, pId, qty, defect, reason, userId);
                session.setAttribute("message", "Lập phiếu trả hàng thành công! Mã phiếu: " + returnCode);
            }
        } catch (Exception e) {
            e.printStackTrace();
            session.setAttribute("error", FormInput.friendlyError(e));
        }

        response.sendRedirect(request.getContextPath() + "/admin/purchase-detail?poId=" + poId);
    }
}
