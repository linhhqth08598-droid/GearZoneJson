<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@ taglib uri="jakarta.tags.core" prefix="c" %>

<jsp:include page="/views/components/admin_header.jsp" />
<jsp:include page="/views/components/admin_sidebar.jsp" />

<div class="gz-admin-head d-flex justify-content-between flex-wrap flex-md-nowrap align-items-center pt-3 pb-2 mb-3 border-bottom">
    <h1 class="gz-admin-title h2"><i class="fas fa-project-diagram me-2"></i>Quy tắc Tương thích</h1>
    <c:if test="${canManageCompatibility}"><button type="button" class="btn btn-success" id="btnAddRule" data-bs-toggle="modal" data-bs-target="#ruleModal">
        <i class="fas fa-plus me-1"></i> <span id="btnAddRuleText">Thêm điều kiện</span>
    </button></c:if>
</div>

<c:if test="${not empty sessionScope.message}">
    <div class="alert alert-success alert-dismissible fade show"><i class="fas fa-check-circle me-1"></i> <c:out value="${sessionScope.message}"/><button type="button" class="btn-close" data-bs-dismiss="alert"></button></div>
    <c:remove var="message" scope="session"/>
</c:if>
<c:if test="${not empty sessionScope.error}">
    <div class="alert alert-danger alert-dismissible fade show"><i class="fas fa-exclamation-circle me-1"></i> <c:out value="${sessionScope.error}"/><button type="button" class="btn-close" data-bs-dismiss="alert"></button></div>
    <c:remove var="error" scope="session"/>
</c:if>

<div class="card shadow-sm border-0 rounded-4">
    <div class="card-body p-4">
        <div class="gz-compat-tabs nav mb-2">
            <button type="button" class="nav-link gz-tab-req active" data-compat-tab="REQUIREMENT"><i class="fas fa-check-circle me-1"></i>Điều kiện tương thích</button>
            <button type="button" class="nav-link gz-tab-con" data-compat-tab="CONFLICT"><i class="fas fa-ban me-1"></i>Quy tắc không tương thích</button>
        </div>
        <p class="small text-muted mb-3" id="compatHint"></p>

        <c:forEach var="group" items="REQUIREMENT,CONFLICT">
            <div class="table-responsive gz-compat-pane" data-compat-pane="${group}">
                <table class="table table-hover align-middle gz-compat-table ${group == 'REQUIREMENT' ? 'gz-req' : 'gz-con'}">
                    <thead>
                        <tr>
                            <th class="c-id">ID</th>
                            <th class="c-name">Tên quy tắc</th>
                            <th>${group == 'REQUIREMENT' ? 'Điều kiện khớp chuẩn' : 'Điều kiện xung đột'}</th>
                            <th class="c-scope">Phạm vi áp dụng</th>
                            <c:if test="${group == 'CONFLICT'}"><th class="c-sev gz-action-column">Mức độ xử lý</th><th>Thông báo khi vi phạm</th></c:if>
                            <th class="c-status">Trạng thái</th>
                            <th class="c-act text-center gz-action-column">Thao tác</th>
                        </tr>
                    </thead>
                    <tbody>
                        <c:forEach var="r" items="${rules}">
                            <c:if test="${r.ruleType == group}">
                                <tr>
                                    <td>#${r.ruleId}</td>
                                    <td class="fw-semibold"><c:out value="${r.ruleName}"/></td>
                                    <td class="small gz-condition" data-matrix="<c:out value='${r.matrixJson}'/>"></td>
                                    <td class="small gz-scope" data-primary="${r.primaryCategoryId}" data-target="${r.targetCategoryId}" data-matrix="<c:out value='${r.matrixJson}'/>"></td>
                                    <c:if test="${group == 'CONFLICT'}">
                                        <td><span class="badge ${r.severity == 'ERROR' ? 'bg-danger' : 'bg-warning text-dark'}">${r.severity == 'ERROR' ? 'Chặn cấu hình' : 'Cảnh báo'}</span></td>
                                        <td class="small gz-msg"><span class="gz-compat-clamp"><c:out value="${r.errorMessage}"/></span></td>
                                    </c:if>
                                    <td><span class="badge ${r.status == 'ACTIVE' ? 'bg-success' : 'bg-secondary'}">${r.status == 'ACTIVE' ? 'Hoạt động' : 'Đã ẩn'}</span></td>
                                    <td class="text-center">
                                        <div class="d-flex justify-content-center gap-1 flex-wrap">
                                                                                        <button type="button" class="btn btn-sm btn-outline-secondary btn-view-rule" data-id="${r.ruleId}" data-name="<c:out value='${r.ruleName}'/>" data-type="<c:out value='${r.checkType}'/>" data-group="${r.ruleType}" data-primary="${r.primaryCategoryId}" data-target="${r.targetCategoryId}" data-message="<c:out value='${r.errorMessage}'/>" data-severity="${r.severity}" data-status="${r.status}" data-matrix="<c:out value='${r.matrixJson}'/>"><i class="fas fa-eye"></i> Xem</button>
                                            <c:if test="${canManageCompatibility}"><button type="button" class="btn btn-sm btn-outline-primary btn-edit-rule"
                                                    data-bs-toggle="modal" data-bs-target="#ruleModal"
                                                    data-id="${r.ruleId}" data-name="<c:out value='${r.ruleName}'/>"
                                                    data-primary="${r.primaryCategoryId}" data-target="${r.targetCategoryId}"
                                                    data-type="<c:out value='${r.checkType}'/>" data-group="${r.ruleType}"
                                                    data-message="<c:out value='${r.errorMessage}'/>"
                                                    data-severity="${r.severity}" data-matrix="<c:out value='${r.matrixJson}'/>">
                                                <i class="fas fa-edit"></i> Sửa
                                            </button></c:if>
                                            <c:if test="${canManageCompatibility}"><form action="${pageContext.request.contextPath}/admin/compatibility" method="POST" class="m-0">
                                                <input type="hidden" name="ruleId" value="${r.ruleId}">
                                                <c:choose>
                                                    <c:when test="${r.status == 'ACTIVE'}">
                                                        <input type="hidden" name="action" value="delete">
                                                        <button type="submit" class="btn btn-sm btn-outline-danger" onclick="return confirm('Bạn có chắc muốn ẩn quy tắc này?');"><i class="fas fa-eye-slash"></i> Ẩn</button>
                                                    </c:when>
                                                    <c:otherwise>
                                                        <input type="hidden" name="action" value="restore">
                                                        <button type="submit" class="btn btn-sm btn-outline-success"><i class="fas fa-eye"></i> Hiện</button>
                                                    </c:otherwise>
                                                </c:choose>
                                            </form></c:if>
                                        </div>
                                    </td>
                                </tr>
                            </c:if>
                        </c:forEach>
                    </tbody>
                </table>
            </div>
        </c:forEach>
    </div>
</div>

<div class="modal fade" id="ruleDetailModal" tabindex="-1" aria-labelledby="ruleDetailTitle" aria-hidden="true">
    <div class="modal-dialog modal-dialog-centered modal-lg modal-dialog-scrollable">
        <div class="modal-content border-0 shadow-lg">
            <div class="modal-header">
                <h5 class="modal-title fw-bold" id="ruleDetailTitle"><i class="fas fa-eye text-primary me-2"></i>Chi tiết quy tắc</h5>
                <button type="button" class="btn-close" data-bs-dismiss="modal" aria-label="Đóng"></button>
            </div>
            <div class="modal-body">
                <div class="gz-rule-detail-grid">
                    <div><span>Mã ID</span><strong id="detailRuleId"></strong></div>
                    <div><span>Loại quy tắc</span><strong id="detailRuleGroup"></strong></div>
                    <div><span>Mã / loại kiểm tra</span><strong id="detailRuleCheckType"></strong></div>
                    <div class="gz-rule-detail-full"><span>Tên quy tắc</span><strong id="detailRuleName"></strong></div>
                    <div><span>Phạm vi áp dụng</span><strong id="detailRuleScope"></strong></div>
                    <div><span>Mức độ xử lý</span><strong id="detailRuleSeverity"></strong></div>
                    <div class="gz-rule-detail-full"><span>Điều kiện chi tiết</span><strong id="detailRuleCondition"></strong><pre id="detailRuleMatrix"></pre></div>
                    <div class="gz-rule-detail-full"><span>Thông báo khi vi phạm</span><strong id="detailRuleMessage"></strong></div>
                    <div><span>Trạng thái</span><strong id="detailRuleStatus"></strong></div>
                </div>
            </div>
            <div class="modal-footer"><button type="button" class="btn btn-primary" data-bs-dismiss="modal">Đóng</button></div>
        </div>
    </div>
</div>
<c:if test="${canManageCompatibility}"><div class="modal fade" id="ruleModal" tabindex="-1" aria-hidden="true">
    <div class="modal-dialog modal-dialog-centered modal-lg modal-dialog-scrollable">
        <div class="modal-content border-0 shadow-lg rounded-4">
            <c:if test="${canManageCompatibility}"><form id="ruleForm" action="${pageContext.request.contextPath}/admin/compatibility" method="POST" accept-charset="UTF-8" class="d-flex flex-column overflow-hidden">
                <input type="hidden" name="action" id="ruleAction" value="save">
                <input type="hidden" name="ruleId" id="ruleId">
                <input type="hidden" name="matrixJson" id="ruleMatrix">
                <div class="modal-header">
                    <h5 class="modal-title fw-bold" id="ruleModalTitle"></h5>
                    <button type="button" class="btn-close" data-bs-dismiss="modal"></button>
                </div>
                <div class="modal-body p-4">
                    <div class="row g-3">
                        <div class="col-md-6">
                            <label class="form-label fw-semibold" for="ruleGroup">Loại quy tắc</label>
                            <select name="ruleType" id="ruleGroup" class="form-select">
                                <option value="REQUIREMENT">Điều kiện tương thích</option>
                                <option value="CONFLICT">Quy tắc không tương thích</option>
                            </select>
                        </div>
                        <div class="col-md-6">
                            <label class="form-label fw-semibold" for="ruleType">Mã quy tắc</label>
                            <input type="text" name="checkType" id="ruleType" class="form-control" required maxlength="100" placeholder="VD: SOCKET_MATCH">
                        </div>
                        <div class="col-12">
                            <label class="form-label fw-semibold" for="ruleName">Tên quy tắc</label>
                            <input type="text" name="ruleName" id="ruleName" class="form-control" required maxlength="200">
                        </div>
                        <div class="col-md-6">
                            <label class="form-label fw-semibold" for="rulePrimary">Linh kiện A</label>
                            <select name="primaryCategoryId" id="rulePrimary" class="form-select" required>
                                <option value="">-- Chọn danh mục --</option>
                                <c:forEach var="cat" items="${categories}"><option value="${cat.categoryId}"><c:out value="${cat.categoryName}"/></option></c:forEach>
                            </select>
                        </div>
                        <div class="col-md-6">
                            <label class="form-label fw-semibold" for="ruleTarget">Linh kiện B</label>
                            <select name="targetCategoryId" id="ruleTarget" class="form-select" required>
                                <option value="">-- Chọn danh mục --</option>
                                <c:forEach var="cat" items="${categories}"><option value="${cat.categoryId}"><c:out value="${cat.categoryName}"/></option></c:forEach>
                            </select>
                        </div>
                        <div class="col-md-4">
                            <label class="form-label fw-semibold" for="ruleSourceField">Thông số của A</label>
                            <select id="ruleSourceField" class="form-select gz-field"></select>
                        </div>
                        <div class="col-md-4">
                            <label class="form-label fw-semibold" for="ruleOperator">Phép so sánh</label>
                            <select id="ruleOperator" class="form-select" required></select>
                        </div>
                        <div class="col-md-4">
                            <label class="form-label fw-semibold" for="ruleTargetField">Thông số của B</label>
                            <select id="ruleTargetField" class="form-select gz-field"></select>
                        </div>
                        <div class="col-12 d-none" id="ruleMapBox">
                            <label class="form-label fw-semibold" for="ruleMap">Bảng đối chiếu</label>
                            <textarea id="ruleMap" class="form-control" rows="4" placeholder="ATX: ATX, M-ATX, ITX"></textarea>
                            <div class="form-text">Mỗi dòng: giá trị: các giá trị được chấp nhận, cách nhau bằng dấu phẩy.</div>
                        </div>
                        <div class="col-md-4 gz-conflict-only">
                            <label class="form-label fw-semibold" for="ruleSeverity">Mức độ xử lý</label>
                            <select name="severity" id="ruleSeverity" class="form-select">
                                <option value="ERROR">Chặn cấu hình</option>
                                <option value="WARNING">Cảnh báo</option>
                            </select>
                        </div>
                        <div class="col-12">
                            <label class="form-label fw-semibold" for="ruleMessage" id="ruleMessageLabel"></label>
                            <textarea name="errorMessage" id="ruleMessage" class="form-control" rows="2" required maxlength="500"></textarea>
                        </div>
                    </div>
                </div>
                <div class="modal-footer bg-light">
                    <button type="button" class="btn btn-outline-secondary px-4" data-bs-dismiss="modal">Hủy</button>
                    <button type="submit" class="btn btn-primary px-4" id="ruleSubmit">Lưu quy tắc</button>
                </div>
            </form></c:if>
        </div>
    </div>
</div></c:if>

<style>
.gz-compat-tabs{gap:6px;flex-wrap:wrap}
.gz-compat-tabs .nav-link{border:1px solid #dee2e6;background:#fff;color:#334155}
.gz-compat-tabs .gz-tab-req.active{background:#198754;border-color:#198754;color:#fff}
.gz-compat-tabs .gz-tab-con.active{background:#dc3545;border-color:#dc3545;color:#fff}
.gz-compat-table{width:100%;min-width:860px;table-layout:fixed}
.gz-compat-table td{overflow-wrap:anywhere}
.gz-compat-table.gz-req thead th{background:#e8f5ee;color:#146c43}
.gz-compat-table.gz-con thead th{background:#fdecee;color:#b02a37}
.gz-compat-table .c-id{width:52px}.gz-compat-table .c-name{width:18%}.gz-compat-table .c-scope{width:14%}
.gz-compat-table .c-sev{width:110px}.gz-compat-table .c-status{width:105px}.gz-compat-table .c-act{width:150px}
</style>

<script>
document.addEventListener('DOMContentLoaded', function () {
    var $ = function (id) { return document.getElementById(id); };
    var FIELDS = {socket_id:'Socket', generation:'Thế hệ CPU', supported_cpu_generations:'Thế hệ CPU được hỗ trợ',
        tdp_watts:'TDP (W)', supported_ram_type:'Chuẩn RAM CPU hỗ trợ', ddr_type:'Chuẩn RAM', ram_standard:'Chuẩn RAM Mainboard',
        capacity_gb:'Dung lượng (GB)', bus_speed_mhz:'Bus RAM (MHz)', module_count:'Số thanh RAM', ram_slots:'Số khe RAM',
        max_ram_speed_mhz:'Bus RAM tối đa (MHz)', max_ram_capacity_gb:'Dung lượng RAM tối đa (GB)', form_factor:'Kích thước / form factor',
        supported_motherboards:'Mainboard Case hỗ trợ', length_mm:'Chiều dài VGA (mm)', max_vga_length_mm:'Chiều dài VGA tối đa (mm)',
        height_mm:'Chiều cao tản nhiệt (mm)', max_cpu_cooler_height_mm:'Chiều cao tản nhiệt tối đa (mm)',
        supported_sockets:'Socket tản nhiệt hỗ trợ', max_tdp_cooling_watts:'Công suất tản nhiệt (W)',
        supported_psu_form_factors:'Chuẩn nguồn Case hỗ trợ', pcie_interface:'Chuẩn PCIe VGA', pcie_generation:'Chuẩn PCIe Mainboard',
        power_connectors:'Đầu nguồn VGA cần', has_12vhpwr:'Có đầu 16-pin', pcie_connectors_count:'Số đầu PCIe 8-pin',
        cpu_power_connectors:'Đầu nguồn CPU cần', eps_connectors_count:'Số đầu EPS', supports_nvme:'Hỗ trợ NVMe',
        m2_slots_count:'Số khe M.2', sata_ports_count:'Số cổng SATA', interface:'Chuẩn kết nối ổ',
        hdmi_ports:'Số cổng HDMI', displayport_ports:'Số cổng DisplayPort', hdmi_version:'Phiên bản HDMI',
        displayport_version:'Phiên bản DisplayPort', wattage:'Công suất nguồn (W)'};
    var OPS = {EQUALS:'phải giống', NOT_EQUALS:'khác', CONTAINS:'nằm trong chuỗi', IN_LIST:'có trong danh sách',
        LIST_ACCEPTS:'lắp vừa theo bảng', MATRIX:'khớp theo bảng', LESS_OR_EQUAL:'không vượt quá',
        GREATER_OR_EQUAL:'tối thiểu bằng', GREATER_THAN:'vượt quá', VERSION_LESS:'phiên bản thấp hơn',
        VERSION_NOT_EQUAL:'khác phiên bản', SHARED_PORT:'có cổng xuất hình chung'};
    var categories = {};
    Array.prototype.forEach.call($('rulePrimary').options, function (o) { if (o.value) categories[o.value] = o.text; });

    function parse(raw) { try { return JSON.parse(raw || '{}'); } catch (e) { return {}; } }
    function label(f) { return FIELDS[f] || f; }
    function describe(m, group) {
        if (!m.operator) return 'Chưa cấu hình điều kiện';
        if (m.operator === 'SHARED_PORT') return 'Hai linh kiện có ít nhất một cổng xuất hình chung';
        var a, b = label(m.targetField || (m.targetFields || [])[0] || '');
        if (m.aggregate === 'SUM_QTY') a = 'Tổng số ổ đang chọn';
        else if (m.sourceValue !== undefined) return b + (String(m.sourceValue) === 'true' ? ': phải có' : ': không có');
        else a = label(m.sourceField || '') + (m.sourceMultiplyByQty ? ' × số lượng' : '');
        return a + ' ' + (OPS[m.operator] || m.operator) + ' ' + b;
    }
    document.querySelectorAll('.gz-condition').forEach(function (td) { var span=document.createElement('span'); span.className='gz-compat-clamp'; span.textContent=describe(parse(td.dataset.matrix)); td.replaceChildren(span); });
    document.querySelectorAll('.gz-scope').forEach(function (td) {
        var m = parse(td.dataset.matrix), ids = m.sourceCategoryIds || [];
        if (ids.map(String).indexOf(td.dataset.primary) < 0) ids = [td.dataset.primary];
        var span=document.createElement('span'); span.className='gz-compat-clamp'; span.textContent=ids.map(function (i) { return categories[i] || i; }).join(', ') + ' ↔ ' + (categories[td.dataset.target] || td.dataset.target); td.replaceChildren(span);
    });

    document.querySelectorAll('.gz-field').forEach(function (sel) {
        sel.add(new Option('-- Giữ cấu hình hiện có --', ''));
        Object.keys(FIELDS).forEach(function (f) { sel.add(new Option(FIELDS[f], f)); });
    });
    $('ruleOperator').add(new Option('-- Chọn --', ''));
    Object.keys(OPS).forEach(function (op) { $('ruleOperator').add(new Option(OPS[op], op)); });

    var activeGroup = 'REQUIREMENT', config = {};
    function show(group) {
        activeGroup = group;
        document.querySelectorAll('[data-compat-tab]').forEach(function (t) { t.classList.toggle('active', t.dataset.compatTab === group); });
        document.querySelectorAll('[data-compat-pane]').forEach(function (p) { p.classList.toggle('d-none', p.dataset.compatPane !== group); });
        var req = group === 'REQUIREMENT';
        $('compatHint').textContent = req ? 'Linh kiện đạt điều kiện thì được ghép; không đạt thì cấu hình không hợp lệ.'
                : 'Cấu hình rơi vào điều kiện xung đột thì bị cảnh báo hoặc bị chặn.';
        $('btnAddRule').className = 'btn ' + ('btn-primary');
        $('btnAddRuleText').textContent = req ? 'Thêm điều kiện' : 'Thêm quy tắc xung đột';
    }
    function syncForm() {
        var req = $('ruleGroup').value === 'REQUIREMENT';
        document.querySelectorAll('.gz-conflict-only').forEach(function (el) { el.classList.toggle('d-none', req); });
        if (req) $('ruleSeverity').value = 'ERROR';
        $('ruleMessageLabel').textContent = req ? 'Lời giải thích cho khách khi chưa đạt điều kiện' : 'Nội dung thông báo khi vi phạm';
        var op = $('ruleOperator').value;
        $('ruleMapBox').classList.toggle('d-none', op !== 'MATRIX' && op !== 'LIST_ACCEPTS');
    }
    function fill(d) {
        config = d ? parse(d.matrix) : {};
        $('ruleAction').value = d ? 'update' : 'save';
        $('ruleId').value = d ? d.id : '';
        $('ruleName').value = d ? d.name : '';
        $('rulePrimary').value = d ? d.primary : '';
        $('ruleTarget').value = d ? d.target : '';
        $('ruleType').value = d ? d.type : '';
        $('ruleGroup').value = d ? d.group : activeGroup;
        $('ruleMessage').value = d ? d.message : '';
        $('ruleSeverity').value = d ? d.severity : 'ERROR';
        $('ruleSourceField').value = config.sourceField || '';
        $('ruleTargetField').value = config.targetField || '';
        $('ruleOperator').value = config.operator || '';
        var map = config.matrix || config.accepts || {};
        $('ruleMap').value = Object.keys(map).map(function (k) { return k + ': ' + [].concat(map[k]).join(', '); }).join('\n');
        $('ruleModalTitle').textContent = d ? 'Sửa quy tắc #' + d.id : 'Thêm quy tắc';
        syncForm();
    }
    $('ruleGroup').addEventListener('change', syncForm);
    $('ruleOperator').addEventListener('change', syncForm);
    $('ruleForm').addEventListener('submit', function () {
        var out = Object.assign({}, config), a = $('ruleSourceField').value, b = $('ruleTargetField').value;
        if (a) { out.sourceField = a; delete out.sourceValue; delete out.aggregate; }
        if (b) { out.targetField = b; delete out.targetFields; }
        out.operator = $('ruleOperator').value;
        var map = {};
        $('ruleMap').value.split('\n').forEach(function (line) {
            var i = line.indexOf(':');
            if (i > 0) map[line.slice(0, i).trim()] = line.slice(i + 1).split(',').map(function (x) { return x.trim(); }).filter(Boolean);
        });
        if (out.operator === 'MATRIX') out.matrix = map;
        if (out.operator === 'LIST_ACCEPTS') out.accepts = map;
        if (out.operator === 'SHARED_PORT' && !out.ports) out.ports = ['hdmi_ports', 'displayport_ports', 'dvi_ports', 'vga_ports'];
        $('ruleMatrix').value = JSON.stringify(out);
    });
    $('btnAddRule').addEventListener('click', function () { fill(null); });
    document.querySelectorAll('.btn-edit-rule').forEach(function (b) { b.addEventListener('click', function () { fill(b.dataset); }); });
    document.querySelectorAll('.btn-view-rule').forEach(function (button) {
        button.addEventListener('click', function () {
            var matrix=parse(button.dataset.matrix), row=button.closest('tr');
            var scope=row.querySelector('.gz-scope');
            var group=button.dataset.group==='CONFLICT'?'Quy tắc không tương thích':'Điều kiện tương thích';
            var severity=button.dataset.severity==='ERROR'?'Chặn cấu hình':(button.dataset.severity==='WARNING'?'Cảnh báo':'Không áp dụng');
            var detail={
                detailRuleId:'#'+button.dataset.id,
                detailRuleGroup:group,
                detailRuleCheckType:button.dataset.type||'',
                detailRuleName:button.dataset.name||'',
                detailRuleScope:scope?scope.textContent.trim():'',
                detailRuleSeverity:severity,
                detailRuleCondition:describe(matrix,button.dataset.group),
                detailRuleMatrix:JSON.stringify(matrix,null,2),
                detailRuleMessage:button.dataset.message||'Không có thông báo riêng.',
                detailRuleStatus:button.dataset.status==='ACTIVE'?'Hoạt động':'Đã ẩn'
            };
            Object.keys(detail).forEach(function(id){
                var el=document.getElementById(id);
                if(el)el.textContent=detail[id];
            });
            bootstrap.Modal.getOrCreateInstance(document.getElementById('ruleDetailModal')).show();
        });
    });
    document.querySelectorAll('[data-compat-tab]').forEach(function (t) { t.addEventListener('click', function () { show(t.dataset.compatTab); }); });
    show('REQUIREMENT');
});
</script>
<jsp:include page="/views/components/footer.jsp" />
