<%@page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib uri="jakarta.tags.core" prefix="c" %>
<%@ taglib uri="jakarta.tags.fmt" prefix="fmt" %>

<jsp:include page="/views/components/header.jsp" />
<jsp:include page="/views/components/sidebar.jsp" />
<div class="gz-page-frame gz-page-auto">

<div class="container py-3">
    <div class="mb-4">
<div class="gz-page-header"><h3 class="gz-page-title fw-bold"><i class="fas fa-shield-halved text-danger me-2"></i>Tra cứu bảo hành điện tử</h3></div>
        <p class="text-muted mb-0">Nhập <strong>Số Serial (S/N)</strong> hoặc <strong>Mã sản phẩm (SKU)</strong> để kiểm tra thời hạn bảo hành.</p>
    </div>

    <div class="card border-0 shadow-sm rounded-4 mb-4">
        <div class="card-body p-4">
            <form id="warrantyLookupForm" method="GET" action="${pageContext.request.contextPath}/warranty-lookup" class="gz-flatsearch gz-flat-red row g-2 align-items-end">
            <c:if test="${not empty ownedSerialSuggestions}">
                <div class="mb-3">
                    <label for="ownedWarrantySerial" class="form-label fw-semibold">Chọn linh kiện bạn đã mua</label>
                    <select id="ownedWarrantySerial" class="form-select">
                        <option value="">-- Chọn tên linh kiện và S/N --</option>
                        <c:forEach var="owned" items="${ownedSerialSuggestions}">
                            <c:if test="${not empty owned.serialNumber}">
                                <option value="<c:out value='${owned.serialNumber}'/>"><c:out value="${owned.partName}"/> — S/N: <c:out value="${owned.serialNumber}"/></option>
                            </c:if>
                        </c:forEach>
                    </select>
                </div>
            </c:if>
                <div class="col-md-9">
                    <label class="form-label" for="warrantyLookupKeyword">S&#7889; Serial ho&#7863;c SKU</label>
<input id="warrantyLookupKeyword" type="text" name="keyword" class="form-control"
                           value="<c:out value='${keyword}'/>"
                           placeholder="Nhập S/N hoặc mã sản phẩm (SKU)..." required>
                </div>
                <div class="col-md-3">
                    <button type="submit" class="btn btn-danger fw-semibold">
                        <i class="fas fa-magnifying-glass me-1"></i> Tra cứu
                    </button>
                </div>
            </form>
        </div>
    </div>

    <c:if test="${not empty lookupError}">
        <div class="alert alert-warning rounded-4 shadow-sm"><i class="fas fa-circle-info me-2"></i><c:out value="${lookupError}"/></div>
    </c:if>
    <c:if test="${searched}">
        <c:choose>
            <c:when test="${empty results and not empty serialInfo}">
                <div class="card border-0 shadow-sm rounded-4 border-start border-4 border-info">
                    <div class="card-body p-4">
                        <h5 class="fw-bold mb-1"><c:out value="${serialInfo[0]}"/></h5>
                        <div class="small text-muted mb-2">Mã SP: <strong><c:out value="${serialInfo[2]}"/></strong> &bull; S/N: <strong><c:out value="${keyword}"/></strong></div>
                        <c:choose>
                            <c:when test="${serialInfo[1] == 'IN_STOCK'}"><span class="badge bg-secondary">Serial hợp lệ - hàng còn trong kho, chưa bán</span></c:when>
                            <c:when test="${serialInfo[1] == 'SOLD'}"><span class="badge bg-warning text-dark">Đã bán - đang chờ phiếu bảo hành điện tử</span></c:when>
                            <c:otherwise><span class="badge bg-dark"><c:choose><c:when test="${serialInfo[1] == 'RESERVED'}">Đang được giữ</c:when><c:when test="${serialInfo[1] == 'DAMAGED'}">Hàng hỏng / không đủ điều kiện</c:when><c:when test="${serialInfo[1] == 'LOST'}">Thất lạc</c:when><c:otherwise>Không xác định trạng thái</c:otherwise></c:choose></span></c:otherwise>
                        </c:choose>
                        <p class="small text-muted mt-2 mb-0">Nếu đơn hàng chưa giao, phiếu sẽ được phát hành khi cửa hàng xác nhận giao thành công. Nếu đơn đã giao mà vẫn chưa có phiếu, hãy tra cứu lại hoặc liên hệ cửa hàng để được kiểm tra.</p>
                    </div>
                </div>
            </c:when>
            <c:when test="${empty results and not empty partPolicy}">
                <div class="card border-0 shadow-sm rounded-4 border-start border-4 border-primary">
                    <div class="card-body p-4">
                        <div class="d-flex justify-content-between align-items-start flex-wrap gap-2 mb-2">
                            <div>
                                <h5 class="fw-bold mb-1"><c:out value="${partPolicy.partName}"/></h5>
                                <div class="small text-muted">
                                    Mã SP: <strong><c:out value="${partPolicy.productCode}"/></strong> &bull;
                                    Danh mục: <c:out value="${partPolicy.categoryName}"/> &bull;
                                    Hãng: <c:out value="${partPolicy.brandName}"/>
                                </div>
                            </div>
                            <span class="badge bg-primary fs-6">Bảo hành ${partPolicy.warrantyMonths} tháng</span>
                        </div>
                        <p class="small text-muted mb-0">
                            <i class="fas fa-circle-info me-1"></i>Đây là thông tin chính sách bảo hành tiêu chuẩn của sản phẩm. Để kiểm tra hạn bảo hành cụ thể cho sản phẩm bạn đã mua, vui lòng nhập <strong>Số Serial (S/N)</strong> hoặc <strong>Mã phiếu bảo hành</strong>.
                        </p>
                    </div>
                </div>
            </c:when>
            <c:when test="${empty results}">
                <div class="alert alert-warning rounded-4 shadow-sm">
                    <i class="fas fa-circle-exclamation me-2"></i>Không tìm thấy thông tin bảo hành nào khớp với <strong><c:out value="${keyword}"/></strong>.
                </div>
            </c:when>
            <c:otherwise>
                <div class="row g-3">
                    <c:forEach var="w" items="${results}">
                        <div class="col-12">
                            <div class="card border-0 shadow-sm rounded-4">
                                <div class="card-body p-4">
                                    <div class="d-flex justify-content-between align-items-start flex-wrap gap-2 mb-3">
                                        <div>
                                            <h5 class="fw-bold mb-1"><c:out value="${w.partName}"/></h5>
                                            <div class="small text-muted">
                                                Mã SP: <strong><c:out value="${w.productCode}"/></strong> &bull;
                                                Mã phiếu BH: <strong><c:out value="${w.warrantyCode}"/></strong> &bull;
                                                Đơn hàng: <strong><c:out value="${w.orderCode}"/></strong>
                                            </div>
                                        </div>
                                        <span class="badge fs-6 ${w.isValid ? 'bg-success' : (w.status == 'RETURNED' ? 'bg-warning text-dark' : (w.warrantyState == 'Chưa đến ngày hiệu lực' ? 'bg-info text-dark' : 'bg-secondary'))}">
                                            <c:out value="${w.warrantyState}"/>
                                        </span>
                                    </div>
                                    <div class="row g-2 small">
                                        <div class="col-md-4"><span class="text-muted">Số Serial:</span> <strong><c:out value="${w.serialNumber}"/></strong></div>
                                        <div class="col-md-4"><span class="text-muted">Ngày bắt đầu hiệu lực:</span> <strong><c:choose><c:when test="${not empty w.startDate}"><fmt:formatDate value="${w.startDate}" pattern="dd/MM/yyyy"/></c:when><c:otherwise>Chưa có dữ liệu</c:otherwise></c:choose></strong></div>
                                        <div class="col-md-4"><span class="text-muted">Hạn bảo hành đến:</span> <strong class="text-danger"><c:choose><c:when test="${not empty w.endDate}"><fmt:formatDate value="${w.endDate}" pattern="dd/MM/yyyy"/></c:when><c:otherwise>Chưa có dữ liệu</c:otherwise></c:choose></strong> (<c:out value="${w.warrantyMonths}"/> tháng)</div>
                                        <div class="col-md-6"><span class="text-muted">Thương hiệu:</span> <strong><c:out value="${w.brandName}" default="Chưa cập nhật"/></strong></div>
                                        <div class="col-md-6"><span class="text-muted">Chính sách bảo hành:</span> <strong><c:out value="${w.warrantyPolicy}" default="Theo chính sách tiêu chuẩn của hãng"/></strong></div>
                                    </div>
                                </div>
                            </div>
                        </div>
                    </c:forEach>
                </div>
            </c:otherwise>
        </c:choose>
    </c:if>
<jsp:include page="/views/components/warranty_policy.jsp"><jsp:param name="ctx" value="lookup"/></jsp:include>
</div>

<script>
(function(){
    var select=document.getElementById('ownedWarrantySerial');
    var input=document.getElementById('warrantyLookupKeyword');
    var form=document.getElementById('warrantyLookupForm');
    if(select&&input)select.addEventListener('change',function(){if(this.value)input.value=this.value;});
    if(form&&input)form.addEventListener('submit',function(e){
        if(/^EW-/i.test(input.value.trim())){
            e.preventDefault();
            alert('Vui lòng nhập Số Serial (S/N) hoặc Mã sản phẩm (SKU).');
            input.focus();
        }
    });
})();
</script>
</div><%-- /gz-page-frame --%>
<jsp:include page="/views/components/footer.jsp" />
