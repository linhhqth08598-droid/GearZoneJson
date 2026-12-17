<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@ taglib uri="jakarta.tags.core" prefix="c" %>
<%@ taglib uri="jakarta.tags.fmt" prefix="fmt" %>

<jsp:include page="/views/components/admin_header.jsp" />
<jsp:include page="/views/components/admin_sidebar.jsp" />

<div class="gz-admin-head d-flex justify-content-between flex-wrap flex-md-nowrap align-items-center pt-3 pb-2 mb-3 border-bottom">
    <h1 class="gz-admin-title h2"><i class="fas fa-plus-circle me-2"></i>Thêm Chi tiết Linh kiện PC</h1>
    <a href="${pageContext.request.contextPath}/admin/products" class="btn btn-outline-secondary">
        <i class="fas fa-arrow-left me-1"></i> Quay lại danh sách
    </a>
</div>

<c:if test="${not empty requestScope.error}">
    <div class="alert alert-danger alert-dismissible fade show" role="alert">
        <i class="fas fa-exclamation-circle me-1"></i> <c:out value="${requestScope.error}"/>
        <button type="button" class="btn-close" data-bs-dismiss="alert"></button>
    </div>
</c:if>
<c:if test="${not empty sessionScope.error}">
    <div class="alert alert-danger alert-dismissible fade show" role="alert">
        <i class="fas fa-exclamation-circle me-1"></i> <c:out value="${sessionScope.error}"/>
        <button type="button" class="btn-close" data-bs-dismiss="alert"></button>
    </div>
    <c:remove var="error" scope="session"/>
</c:if>
<c:if test="${not empty sessionScope.message}">
    <div class="alert alert-success alert-dismissible fade show" role="alert">
        <i class="fas fa-check-circle me-1"></i> <c:out value="${sessionScope.message}"/>
        <button type="button" class="btn-close" data-bs-dismiss="alert"></button>
    </div>
    <c:remove var="message" scope="session"/>
</c:if>

<div class="card shadow-sm border-0 rounded-4 mb-4">
    <div class="card-body p-4">
        <c:if test="${canManageProduct}"><form id="productDetailForm" action="${pageContext.request.contextPath}/admin/product-form" method="post" enctype="multipart/form-data">
            <input type="hidden" name="action" id="detailFormAction" value="save"/>
            <input type="hidden" name="fromForm" value="1"/>

            <div class="row mb-3">
                <div class="col-md-6">
                    <label class="form-label fw-semibold">Mã sản phẩm (SKU):</label>
                    <div class="input-group">
                        <span class="input-group-text"><i class="fas fa-barcode"></i></span>
                        <input type="text" name="productCode" id="productCodeInput" maxlength="50" class="form-control" placeholder="Để trống = tự sinh theo danh mục-thương hiệu-dòng (VD: CPU-INTEL-CORE-ULTRA-0001)"/>
                        <button type="button" class="btn btn-outline-secondary" id="btnSuggestCode" title="Gợi ý mã theo danh mục">
                            <i class="fas fa-wand-magic-sparkles me-1"></i> Gợi ý mã
                        </button>
                    </div>
                    <div class="form-text">Chỉ gồm chữ, số và . _ - ; chọn danh mục rồi bấm "Gợi ý mã", hoặc để trống để hệ thống tự sinh.</div>
                </div>
                <div class="col-md-6">
                    <label class="form-label fw-semibold">Tên linh kiện: <span class="text-danger">*</span></label>
                    <input type="text" name="partName" required maxlength="255" class="form-control" placeholder="VD: Intel Core i5 13400F"/>
                </div>
            </div>

            <!-- Liên kết Danh mục và Thương hiệu động từ CSDL, có nút thêm nhanh ở cuối combobox -->
            <div class="row mb-3">
                <div class="col-md-6">
                    <label class="form-label fw-semibold">Danh mục: <span class="text-danger">*</span></label>
                    <div class="input-group">
                        <span class="input-group-text"><i class="fas fa-layer-group"></i></span>
                        <select name="categoryId" id="categorySelect" class="form-select" required>
                            <option value="">-- Chọn danh mục --</option>
                            <c:forEach var="cat" items="${categories}">
                                <option value="${cat.categoryId}"><c:out value="${cat.categoryName}"/></option>
                            </c:forEach>
                        </select>
                        <button type="button" class="btn btn-outline-primary" data-quick-add="category" title="Thêm nhanh danh mục mới">
                            <i class="fas fa-plus"></i>
                        </button>
                    </div>
                </div>
                <div class="col-md-6">
                    <label class="form-label fw-semibold">Thương hiệu: <span class="text-danger">*</span></label>
                    <div class="input-group">
                        <span class="input-group-text"><i class="fas fa-copyright"></i></span>
                        <select name="brandId" id="brandSelect" class="form-select" required>
                            <option value="">-- Chọn thương hiệu --</option>
                            <c:forEach var="brand" items="${brands}">
                                <option value="${brand.brandId}"><c:out value="${brand.brandName}"/></option>
                            </c:forEach>
                        </select>
                        <button type="button" class="btn btn-outline-primary" data-quick-add="brand" title="Thêm nhanh thương hiệu mới">
                            <i class="fas fa-plus"></i>
                        </button>
                    </div>
                </div>
            </div>

            <div class="row mb-3">
                <div class="col-md-6">
                    <label class="form-label fw-semibold">Dòng sản phẩm (không bắt buộc)</label>
                    <div class="input-group">
                    <select name="seriesId" id="seriesSelect" class="form-select">
                        <option value="">-- Không phân dòng sản phẩm --</option>
                        <c:forEach var="series" items="${seriesList}">
                            <c:if test="${series.status == 'ACTIVE'}">
                                <c:choose>
                                    <c:when test="${editPart != null && editPart.seriesId == series.seriesId}">
                                        <option value="${series.seriesId}" data-brand-id="${series.brandId}" selected><c:out value="${series.brandName}"/> — <c:out value="${series.seriesName}"/></option>
                                    </c:when>
                                    <c:otherwise>
                                        <option value="${series.seriesId}" data-brand-id="${series.brandId}"><c:out value="${series.brandName}"/> — <c:out value="${series.seriesName}"/></option>
                                    </c:otherwise>
                                </c:choose>
                            </c:if>
                        </c:forEach>
                    </select>
                    <button type="button" class="btn btn-outline-primary" id="quickAddSeriesBtn" title="Thêm nhanh dòng sản phẩm"><i class="fas fa-plus"></i></button>
                    </div>
                    <div class="form-text">Chọn dòng sản phẩm thuộc thương hiệu đã chọn.</div>
                </div>
            </div>

            <div class="row mb-3">
                <div class="col-md-6">
                    <label class="form-label fw-semibold">Giá niêm yết (VNĐ): <span class="text-danger">*</span></label>
                    <input type="text" name="basePrice" data-money required class="form-control" placeholder="VD: 2.500.000"/>
                    <div class="form-text">Bắt buộc, lớn hơn 0.</div>
                </div>
                <div class="col-md-6">
                    <label class="form-label fw-semibold">Giá khuyến mãi (VNĐ):</label>
                    <input type="text" name="salePrice" data-money class="form-control" placeholder="Để trống nếu không khuyến mãi"/>
                    <div class="form-text">Nếu nhập, phải nhỏ hơn giá niêm yết.</div>
                </div>
            </div>

            <div class="row mb-3">
                <div class="col-md-6">
                    <label class="form-label fw-semibold">Trạng thái bán:</label>
                    <select name="status" class="form-select">
                        <option value="ACTIVE">Công khai (Đang bán)</option>
                        <option value="HIDDEN">Ẩn khỏi danh sách bán</option>
                        <option value="DISCONTINUED">Ngừng kinh doanh</option>
                    </select>
                </div>
                <div class="col-md-6">
                    <label class="form-label fw-semibold">Bảo hành (Tháng):</label>
                    <input type="number" name="warrantyMonths" class="form-control" value="12" min="0" max="120" required/>
                </div>
            </div>

            <!-- ================= KHU VỰC THÔNG SỐ KỸ THUẬT ĐỘNG ================= -->
            
            <!-- 1. Thông số CPU -->
            <div id="cpuSpecs" class="spec-section card p-3 border bg-light mb-3" style="display:none;">
                <h5 class="card-title text-secondary fs-6 mb-3"><i class="fas fa-microchip me-1"></i> Thông số CPU</h5>
                <div class="row g-2">
                    <div class="col-md-4">
                        <label class="form-label small text-muted mb-1 d-block">Socket CPU <span class="text-danger">*</span></label>
                        <div class="input-group">
                            <select name="socketId" class="form-select" required>
                                <option value="">-- Chọn Socket --</option>
                                <c:forEach var="socket" items="${sockets}">
                                    <c:if test="${socket.status == 'ACTIVE'}"><option value="${socket.socketId}">#${socket.socketId} — <c:out value="${socket.socketName}"/></option></c:if>
                                </c:forEach>
                            </select>
                            <button type="button" class="btn btn-outline-primary" data-quick-add-socket title="Thêm nhanh Socket"><i class="fas fa-plus"></i></button>
                        </div>
                    </div>
                    <div class="col-md-4"><input type="number" name="cores" min="1" max="128" step="1" placeholder="Số nhân (Cores)" class="form-control"/></div>
                    <div class="col-md-4"><input type="number" name="threads" min="1" max="256" step="1" placeholder="Số luồng (Threads)" class="form-control"/></div>
                    <div class="col-md-4 mt-2"><input type="text" name="baseClock" placeholder="Xung cơ bản (GHz)" class="form-control"/></div>
                    <div class="col-md-4 mt-2"><input type="text" name="boostClock" placeholder="Xung tối đa (GHz)" class="form-control"/></div>
                    <div class="col-md-4 mt-2"><input type="number" name="tdp" min="1" max="1000" step="1" placeholder="TDP (W)" class="form-control"/></div>
                    <div class="col-md-4 mt-2"><select name="supportedRamType" class="form-select"><option value="">-- Chuẩn RAM CPU hỗ trợ --</option><option value="DDR4">DDR4</option><option value="DDR5">DDR5</option></select></div>
                    <div class="col-md-4 mt-2"><input type="number" name="benchmarkScore" min="1" max="100" placeholder="Điểm hiệu năng (1–100)" class="form-control"/></div>
                </div>
            </div>

            <!-- 2. Thông số Mainboard -->
            <div id="mainboardSpecs" class="spec-section card p-3 border bg-light mb-3" style="display:none;">
                <h5 class="card-title text-secondary fs-6 mb-3"><i class="fas fa-chess-board me-1"></i> Thông số Mainboard</h5>
                <div class="row g-2">
                    <div class="col-md-4">
                        <label class="form-label small text-muted mb-1 d-block">Socket Mainboard <span class="text-danger">*</span></label>
                        <div class="input-group">
                            <select name="socketId" class="form-select" required>
                                <option value="">-- Chọn Socket --</option>
                                <c:forEach var="socket" items="${sockets}">
                                    <c:if test="${socket.status == 'ACTIVE'}"><option value="${socket.socketId}">#${socket.socketId} — <c:out value="${socket.socketName}"/></option></c:if>
                                </c:forEach>
                            </select>
                            <button type="button" class="btn btn-outline-primary" data-quick-add-socket title="Thêm nhanh Socket"><i class="fas fa-plus"></i></button>
                        </div>
                    </div>
                    <div class="col-md-4"><input type="text" name="chipset" placeholder="Chipset (VD: B760, Z790)" class="form-control"/></div>
                    <div class="col-md-4"><select name="formFactor" data-label="Form Factor" class="form-select"><option value="">-- Form Factor --</option><option value="ATX">ATX</option><option value="M-ATX">mATX</option><option value="ITX">ITX</option><option value="E-ATX">E-ATX</option></select></div>
                    <div class="col-md-4 mt-2"><select name="ramStandard" data-label="Chuẩn RAM Mainboard" class="form-select"><option value="">-- Chuẩn RAM Mainboard --</option><option value="DDR4">DDR4</option><option value="DDR5">DDR5</option></select></div>
                    <div class="col-md-4 mt-2"><input type="number" name="ramSlots" placeholder="Số khe RAM" class="form-control"/></div>
                    <div class="col-md-4 mt-2"><input type="number" name="maxRamSpeedMhz" min="1" placeholder="RAM tối đa (MHz)" class="form-control"/></div>
                    <div class="col-md-4 mt-2"><input type="number" name="maxRamCapacityGb" min="1" placeholder="RAM tối đa (GB)" class="form-control"/></div>
                    <div class="col-md-4 mt-2"><input type="number" name="m2SlotsCount" min="0" max="20" placeholder="Số khe M.2" class="form-control"/></div>
                    <div class="col-md-4 mt-2"><select name="supportsNvme" data-label="Hỗ trợ ổ cứng NVMe" class="form-select"><option value="">-- Hỗ trợ ổ cứng NVMe --</option><option value="true">Có hỗ trợ NVMe</option><option value="false">Không hỗ trợ NVMe</option></select></div>
                    <div class="col-md-4 mt-2"><input type="number" name="sataPortsCount" min="0" max="30" placeholder="Số cổng SATA" class="form-control"/></div>
                    <div class="col-md-4 mt-2"><input type="text" name="pcieGeneration" placeholder="PCIe Gen (VD: 4.0 / 5.0)" class="form-control"/></div>
                    <div class="col-md-4 mt-2"><input type="text" name="cpuPowerConnectors" placeholder="Đầu cấp nguồn CPU (VD: 8+4 pin)" class="form-control"/></div>
                    <div class="col-md-4 mt-2"><input type="text" name="supportedCpuGenerations" placeholder="Thế hệ CPU hỗ trợ" class="form-control"/></div>
                </div>
            </div>

            <!-- 3. Thông số RAM -->
            <div id="ramSpecs" class="spec-section card p-3 border bg-light mb-3" style="display:none;">
                <h5 class="card-title text-secondary fs-6 mb-3"><i class="fas fa-memory me-1"></i> Thông số RAM</h5>
                <div class="row g-2">
                    <div class="col-md-4">
                        <label class="form-label small text-muted mb-1">Chuẩn RAM (DDR)</label>
                        <input type="text" name="ddrType" placeholder="DDR4 hoặc DDR5" class="form-control"/>
                    </div>
                    <div class="col-md-4">
                        <label class="form-label small text-muted mb-1">Dung lượng (GB)</label>
                        <input type="number" name="capacityGb" placeholder="VD: 16, 32" class="form-control"/>
                    </div>
                    <div class="col-md-4">
                        <label class="form-label small text-muted mb-1">Tốc độ Bus (MHz)</label>
                        <input type="number" name="busSpeedMhz" placeholder="VD: 3200, 6000" class="form-control"/>
                    </div>
                    <div class="col-md-6 mt-2">
                        <label class="form-label small text-muted mb-1">Số thanh (Module)</label>
                        <input type="number" name="moduleCount" placeholder="VD: 1, 2" class="form-control"/>
                    </div>
                    <div class="col-md-6 mt-2">
                        <label class="form-label small text-muted mb-1">Độ trễ CAS</label>
                        <input type="text" name="casLatency" placeholder="VD: CL16, CL32" class="form-control"/>
                    </div>
                </div>
            </div>

            <!-- 4. Thông số VGA / GPU -->
            <div id="vgaSpecs" class="spec-section card p-3 border bg-light mb-3" style="display:none;">
                <h5 class="card-title text-secondary fs-6 mb-3"><i class="fas fa-tv me-1"></i> Thông số VGA / GPU (Card đồ họa)</h5>
                <div class="row g-2">
                    <div class="col-md-4">
                        <label class="form-label small text-muted mb-1">GPU Chipset *</label>
                        <input type="text" name="gpuChipset" required maxlength="100" placeholder="VD: RTX 5090" class="form-control"/>
                    </div>
                    <div class="col-md-4">
                        <label class="form-label small text-muted mb-1">Dung lượng VRAM (GB) *</label>
                        <input type="number" name="vramCapacityGb" required min="1" max="256" placeholder="VD: 8, 12, 16, 32" class="form-control"/>
                    </div>
                    <div class="col-md-4">
                        <label class="form-label small text-muted mb-1">Loại VRAM *</label>
                        <input type="text" name="vramType" required maxlength="30" placeholder="GDDR6 / GDDR6X / GDDR7" class="form-control"/>
                    </div>
                    <div class="col-md-4">
                        <label class="form-label small text-muted mb-1">Nguồn đề xuất (W) *</label>
                        <input type="number" name="recommendedPsuWatts" required min="1" max="3000" placeholder="VD: 1000" class="form-control"/>
                    </div>
                    <div class="col-md-4">
                        <label class="form-label small text-muted mb-1">TGP (W) *</label>
                        <input type="number" name="tgpWatts" required min="1" max="3000" placeholder="VD: 575" class="form-control"/>
                    </div>
                    <div class="col-md-4">
                        <label class="form-label small text-muted mb-1">Chiều dài card (mm) *</label>
                        <input type="number" name="lengthMm" required min="1" max="1000" placeholder="VD: 304" class="form-control"/>
                    </div>
                    <div class="col-md-4">
                        <label class="form-label small text-muted mb-1">Đầu cấp nguồn *</label>
                        <input type="text" name="powerConnectors" required maxlength="100" placeholder="VD: 16-pin" class="form-control"/>
                    </div>
                    <div class="col-md-4">
                        <label class="form-label small text-muted mb-1">Giao tiếp PCIe *</label>
                        <input type="text" name="pcieInterface" required maxlength="100" placeholder="VD: PCIe 5.0 x16" class="form-control"/>
                    </div>
                    <div class="col-md-3">
                        <label class="form-label small text-muted mb-1">Cổng HDMI *</label>
                        <input type="number" name="hdmiPorts" required min="0" max="10" placeholder="2" class="form-control"/>
                    </div>
                    <div class="col-md-3">
                        <label class="form-label small text-muted mb-1">Cổng DisplayPort *</label>
                        <input type="number" name="displayportPorts" required min="0" max="10" placeholder="2" class="form-control"/>
                    </div>
                    <div class="col-md-6"><label class="form-label small text-muted mb-1">Phiên bản HDMI *</label><input type="text" name="hdmiVersion" required placeholder="2.1 / 2.1b" class="form-control"/></div>
                    <div class="col-md-6"><label class="form-label small text-muted mb-1">Phiên bản DisplayPort *</label><input type="text" name="displayportVersion" required placeholder="1.4 / 2.1" class="form-control"/></div>
                </div>
            </div>

            <!-- 5. Thông số SSD / HDD -->
            <div id="storageSpecs" class="spec-section card p-3 border bg-light mb-3" style="display:none;">
                <h5 class="card-title text-secondary fs-6 mb-3"><i class="fas fa-hdd me-1"></i> Thông số Ổ cứng (SSD / HDD)</h5>
                <div class="row g-2">
                    <div class="col-md-3">
                        <label class="form-label small text-muted mb-1">Loại ổ cứng</label>
                        <input type="text" name="storageType" placeholder="SSD hoặc HDD" class="form-control"/>
                    </div>
                    <div class="col-md-3">
                        <label class="form-label small text-muted mb-1">Form factor</label>
                        <input type="text" name="formFactor" placeholder="M.2 2280 / 2.5 inch / 3.5 inch" class="form-control"/>
                    </div>
                    <div class="col-md-3">
                        <label class="form-label small text-muted mb-1">Chuẩn giao tiếp</label>
                        <input type="text" name="interface" placeholder="NVMe PCIe Gen4 / SATA III" class="form-control"/>
                    </div>
                    <div class="col-md-3">
                        <label class="form-label small text-muted mb-1">Dung lượng (GB)</label>
                        <input type="number" name="capacityGb" placeholder="VD: 512, 1024" class="form-control"/>
                    </div>
                </div>
            </div>

            <!-- 6. Thông số PSU (Nguồn) -->
            <div id="psuSpecs" class="spec-section card p-3 border bg-light mb-3" style="display:none;">
                <h5 class="card-title text-secondary fs-6 mb-3"><i class="fas fa-bolt me-1"></i> Thông số Nguồn (PSU)</h5>
                <div class="row g-2">
                    <div class="col-md-4"><input type="number" name="wattage" placeholder="Công suất (W)" class="form-control"/></div>
                    <div class="col-md-4"><input type="text" name="efficiencyRating" placeholder="Chứng nhận (80 Plus Bronze/Gold)" class="form-control"/></div>
                    <div class="col-md-4"><input type="text" name="modularType" placeholder="Loại cáp (Full Modular...)" class="form-control"/></div>
                </div>
            </div>
            <!-- 7. Thông số Vỏ máy tính (Case) -->
            <div id="caseSpecs" class="spec-section card p-3 border bg-light mb-3" style="display:none;">
                <h5 class="card-title text-secondary fs-6 mb-3"><i class="fas fa-desktop me-1"></i> Thông số Vỏ máy tính (Case)</h5>
                <div class="row g-2">
                    <div class="col-md-4">
                        <label class="form-label small text-muted mb-1">Mainboard hỗ trợ</label>
                        <input type="text" name="caseFormFactor" placeholder="ATX / mATX / ITX" class="form-control"/>
                    </div>
                    <div class="col-md-4">
                        <label class="form-label small text-muted mb-1">VGA dài tối đa (mm)</label>
                        <input type="number" name="maxVgaLengthMm" placeholder="VD: 340" class="form-control"/>
                    </div>
                    <div class="col-md-4">
                        <label class="form-label small text-muted mb-1">Tản CPU cao tối đa (mm)</label>
                        <input type="number" name="maxCpuCoolerHeightMm" placeholder="VD: 165" class="form-control"/>
                    </div>
                </div>
            </div>

            <!-- 8. Thông số Tản nhiệt (Cooler) -->
            <div id="coolerSpecs" class="spec-section card p-3 border bg-light mb-3" style="display:none;">
                <h5 class="card-title text-secondary fs-6 mb-3"><i class="fas fa-fan me-1"></i> Thông số Tản nhiệt (Cooler)</h5>
                <div class="row g-2">
                    <div class="col-md-3">
                        <label class="form-label small text-muted mb-1">Loại tản</label>
                        <input type="text" name="coolerType" placeholder="AIO_LIQUID hoặc AIR" class="form-control"/>
                    </div>
                    <div class="col-md-3">
                        <label class="form-label small text-muted mb-1">Chiều cao (mm)</label>
                        <input type="number" name="heightMm" placeholder="VD: 155" class="form-control"/>
                    </div>
                    <div class="col-md-3">
                        <label class="form-label small text-muted mb-1">Radiator (mm)</label>
                        <input type="number" name="radiatorSizeMm" placeholder="VD: 240, 360" class="form-control"/>
                    </div>
                    <div class="col-md-3">
                        <label class="form-label small text-muted mb-1">TDP tối đa (W)</label>
                        <input type="number" name="maxTdp" placeholder="VD: 250" class="form-control"/>
                    </div>
                    <div class="col-md-12 mt-2">
                        <label class="form-label small text-muted mb-1">Socket hỗ trợ</label>
                        <input type="text" name="supportedSockets" placeholder="VD: LGA1700, AM5, AM4" class="form-control"/>
                    </div>
                </div>
            </div>
            <!-- 9. Thông số Màn hình Gaming -->
            <div id="monitorSpecs" class="spec-section card p-3 border bg-light mb-3" style="display:none;">
                <h5 class="card-title text-secondary fs-6 mb-3"><i class="fas fa-desktop me-1"></i> Thông số Màn hình Gaming</h5>
                <div class="row g-2">
                    <div class="col-md-3"><input type="text" name="screenSize" placeholder="Kích thước (VD: 27 inch)" class="form-control"/></div>
                    <div class="col-md-3"><input type="text" name="resolution" placeholder="Độ phân giải (VD: 2K 1440p)" class="form-control"/></div>
                    <div class="col-md-3"><input type="number" name="refreshRate" placeholder="Tần số quét (Hz) (VD: 165)" class="form-control"/></div>
                    <div class="col-md-3"><input type="text" name="panelType" placeholder="Tấm nền (IPS / VA / OLED)" class="form-control"/></div>
                    <div class="col-md-3"><input type="number" name="hdmiPorts" min="0" max="10" placeholder="Số cổng HDMI" class="form-control"/></div>
                    <div class="col-md-3"><input type="number" name="displayportPorts" min="0" max="10" placeholder="Số cổng DisplayPort" class="form-control"/></div>
                    <div class="col-md-3"><input type="text" name="hdmiVersion" placeholder="HDMI 2.0 / 2.1" class="form-control"/></div>
                    <div class="col-md-3"><input type="text" name="displayportVersion" placeholder="DP 1.2 / 1.4" class="form-control"/></div>
                </div>
            </div>

            <!-- 10. Thông số Gaming Gear (Phím / Chuột / Tai nghe) -->
            <div id="gearSpecs" class="spec-section card p-3 border bg-light mb-3" style="display:none;">
                <h5 class="card-title text-secondary fs-6 mb-3"><i class="fas fa-headset me-1"></i> Thông số Gaming Gear</h5>
                <div class="row g-2">
                    <div class="col-md-4">
                        <label class="form-label small text-muted mb-1">Loại thiết bị</label>
                        <input type="text" name="gearType" placeholder="KEYBOARD / MOUSE / HEADSET / MOUSEPAD / OTHER" class="form-control"/>
                    </div>
                    <div class="col-md-4">
                        <label class="form-label small text-muted mb-1">Kiểu kết nối</label>
                        <input type="text" name="connectivity" placeholder="WIRED / WIRELESS / BOTH" class="form-control"/>
                    </div>
                    <div class="col-md-4">
                        <label class="form-label small text-muted mb-1">Switch / DPI</label>
                        <input type="text" name="switchOrDpi" placeholder="Switch phím hoặc DPI chuột" class="form-control"/>
                    </div>
                </div>
            </div>
            <!-- ================= KẾT THÚC KHU VỰC THÔNG SỐ ================= -->

            <div class="row mb-3 mt-3">
                <div class="col-md-4">
                    <label class="form-label fw-semibold">Hình ảnh chính:</label>
                    <input type="file" name="productImage" class="form-control" accept="image/png,image/jpeg,image/webp,image/gif"/>
                </div>
                <div class="col-md-8">
                    <label class="form-label fw-semibold">URL video giới thiệu (YouTube / MP4, không tải file):</label>
                    <input type="url" name="videoUrl" class="form-control" maxlength="2000" value="<c:out value='${editVideoUrl}'/>" placeholder="https://www.youtube.com/watch?v=... hoặc https://.../video.mp4"/>
                </div>
            </div>

            <div class="d-flex flex-wrap gap-2">
                <button type="submit" id="btnSaveAndList" class="btn btn-primary px-4"
                        onclick="document.getElementById('detailFormAction').value='save';">
                    <i class="fas fa-save me-1"></i> Lưu &amp; Về danh sách
                </button>
                <button type="submit" id="btnSaveAndContinue" class="btn btn-success px-4"
                        onclick="document.getElementById('detailFormAction').value='saveAndContinue';">
                    <i class="fas fa-plus-circle me-1"></i> Lưu &amp; Thêm tiếp linh kiện khác
                </button>
                <a href="${pageContext.request.contextPath}/admin/products" class="btn btn-outline-secondary px-4">Hủy</a>
            </div>
        </form></c:if>
    </div>
</div>

<!-- Modal thêm nhanh Danh mục / Thương hiệu (nút "+" cạnh combobox) -->
<c:if test="${canManageProduct}">
<div class="modal fade" id="quickAddModal" tabindex="-1" aria-hidden="true">
    <div class="modal-dialog modal-dialog-centered">
        <div class="modal-content border-0 shadow-lg rounded-4">
            <div class="modal-header">
                <h5 class="modal-title fw-bold text-primary" id="quickAddTitle">Thêm nhanh</h5>
                <button type="button" class="btn-close" data-bs-dismiss="modal"></button>
            </div>
            <div class="modal-body">
                <label class="form-label fw-semibold" id="quickAddLabel" for="quickAddName">Tên</label>
                <input type="text" id="quickAddName" class="form-control no-icon" maxlength="100" autocomplete="off"/>
                <div id="quickAddCountryWrap" class="mt-3">
                    <label class="form-label fw-semibold" for="quickAddCountry">Quốc gia (không bắt buộc)</label>
                    <input type="text" id="quickAddCountry" class="form-control no-icon" maxlength="100" autocomplete="off"/>
                </div>
                <div id="quickAddError" class="text-danger small mt-2 d-none"></div>
            </div>
            <div class="modal-footer border-0">
                <button type="button" class="btn btn-outline-secondary" data-bs-dismiss="modal">Hủy</button>
                <button type="button" class="btn btn-primary" id="quickAddSave"><i class="fas fa-plus me-1"></i> Thêm &amp; chọn</button>
            </div>
        </div>
    </div>
</div>

</c:if>
<script>
(function(){
 document.querySelectorAll('.spec-section input, .spec-section select, .spec-section textarea').forEach(function(field){
  if(field.type==='checkbox'||field.type==='hidden')return;
  var wrapper=field.closest('[class*="col-"]')||field.parentElement;if(!wrapper||wrapper.querySelector(':scope > label'))return;
  var label=document.createElement('label');label.className='form-label small text-muted mb-1';
  label.textContent=field.name==='socketId'?(field.closest('#mainboardSpecs')?'Socket Mainboard':'Socket CPU'):(field.getAttribute('data-label')||field.getAttribute('placeholder')||({cores:'Số nhân (Cores)',threads:'Số luồng (Threads)',wattage:'Công suất (W)',efficiencyRating:'Chứng nhận hiệu suất',modularType:'Loại cáp nguồn'}[field.name]||field.name));
  if(['socketId','cores','threads','baseClock','boostClock','tdp','supportedRamType','benchmarkScore','chipset','formFactor','ramStandard','ramSlots'].indexOf(field.name)>=0){label.innerHTML=label.textContent+' <span class="text-danger">*</span>';}
  var anchor=field.parentElement&&field.parentElement.classList.contains('input-group')?field.parentElement:field;wrapper.insertBefore(label,anchor);
 });
})();
</script>
<style>
#vgaSpecs .row{display:grid;grid-template-columns:repeat(4,minmax(0,1fr));gap:10px!important}
#vgaSpecs .row>[class*="col-"]{width:auto;max-width:none;padding:0}
@media(max-width:1100px){#vgaSpecs .row{grid-template-columns:repeat(3,minmax(0,1fr))}}
@media(max-width:700px){#vgaSpecs .row{grid-template-columns:repeat(2,minmax(0,1fr))}}
@media(max-width:480px){#vgaSpecs .row{grid-template-columns:1fr}}
</style>
<script>
(function () {
    document.querySelectorAll('form').forEach(function (form) {
    var base = form.querySelector('input[name="basePrice"]'), sale = form.querySelector('input[name="salePrice"]');
    if (!base || !sale) return;
    function amount(input) { var digits = String(input && input.value || '').replace(/\D/g, ''); return digits ? Number(digits) : 0; }
    function validateSale() { var raw=sale.value.trim(), b=amount(base), v=amount(sale); var msg=raw&&(!b||v<=0||v>=b)?'Giá khuyến mãi phải lớn hơn 0 và nhỏ hơn giá niêm yết.':''; sale.setCustomValidity(msg); return !msg; }
    ['input','change','blur'].forEach(function(e){sale.addEventListener(e,validateSale);base.addEventListener(e,validateSale);});
    form.addEventListener('submit',function(e){if(!validateSale()){e.preventDefault();sale.reportValidity();}});
    });
})();
</script>
<jsp:include page="/views/components/footer.jsp" />
<script>
    // Chỉ gửi field của section đang hiển thị (input disabled không nằm trong request).
    // Tránh vượt maxPartCount (mặc định 50) của Tomcat với multipart và tránh trùng tên giữa các section.
    var SPEC_REQUIRED_BY_SECTION = {
        cpuSpecs: ['socketId','cores','threads','baseClock','boostClock','tdp','supportedRamType','benchmarkScore'],
        mainboardSpecs: ['socketId','chipset','formFactor','ramStandard','ramSlots'],
        ramSpecs: ['ddrType','capacityGb'],
        vgaSpecs: ['gpuChipset','vramCapacityGb','vramType','recommendedPsuWatts','tgpWatts','lengthMm','powerConnectors','pcieInterface','hdmiPorts','displayportPorts','hdmiVersion','displayportVersion'],
        storageSpecs: ['capacityGb'], psuSpecs: ['wattage'], caseSpecs: ['caseFormFactor','maxVgaLengthMm','maxCpuCoolerHeightMm'],
        coolerSpecs: ['coolerType','heightMm','supportedSockets'], monitorSpecs: ['screenSize','hdmiPorts','displayportPorts','hdmiVersion','displayportVersion'], gearSpecs: ['gearType']
    };
    function syncSpecDisabled() {
        document.querySelectorAll('.spec-section').forEach(function (sec) {
            var hidden = window.getComputedStyle(sec).display === 'none';
            var requiredNames = SPEC_REQUIRED_BY_SECTION[sec.id] || [];
            sec.querySelectorAll('input, select, textarea').forEach(function (f) {
                f.disabled = hidden;
                f.required = !hidden && requiredNames.indexOf(f.name) >= 0;
            });
        });
    }
    // Đăng ký TRƯỚC listener hiện/ẩn bên dưới nên dùng setTimeout để chạy sau khi section đã đổi trạng thái.
    document.getElementById('categorySelect').addEventListener('change', function() {
        setTimeout(syncSpecDisabled, 0);
    });
    syncSpecDisabled();

    document.getElementById('categorySelect').addEventListener('change', function() {
        var selectElement = this;
        var selectedText = selectElement.options[selectElement.selectedIndex].text.toLowerCase();
        
        // Ẩn toàn bộ các khung thông số có class spec-section
        document.querySelectorAll('.spec-section').forEach(function(el) {
            el.style.display = 'none';
        });
        
        // Hiển thị khung tương ứng dựa vào tên danh mục
        if (selectedText.includes('cooler') || selectedText.includes('tản nhiệt')) {
            document.getElementById('coolerSpecs').style.display = 'block';
        } else if (selectedText.includes('mainboard') || selectedText.includes('bo mạch')) {
            document.getElementById('mainboardSpecs').style.display = 'block';
        } else if (selectedText.includes('ram')) {
            document.getElementById('ramSpecs').style.display = 'block';
        } else if (selectedText.includes('vga') || selectedText.includes('đồ họa')) {
            document.getElementById('vgaSpecs').style.display = 'block';
        } else if (selectedText.includes('ssd') || selectedText.includes('hdd') || selectedText.includes('ổ cứng')) {
            document.getElementById('storageSpecs').style.display = 'block';
        } else if (selectedText.includes('psu') || selectedText.includes('nguồn')) {
            document.getElementById('psuSpecs').style.display = 'block';
        } else if (selectedText.includes('case') || selectedText.includes('vỏ')) {
            document.getElementById('caseSpecs').style.display = 'block';
        } else if (selectedText.includes('màn hình') || selectedText.includes('monitor')) {
            document.getElementById('monitorSpecs').style.display = 'block';
        } else if (selectedText.includes('gear') || selectedText.includes('phím') || selectedText.includes('chuột') || selectedText.includes('tai nghe')) {
            document.getElementById('gearSpecs').style.display = 'block';
        } else if (selectedText.includes('cpu')) {
            document.getElementById('cpuSpecs').style.display = 'block';
        }
    });
</script>
<script>
    (function () {
        var CTX = '${pageContext.request.contextPath}';
        var FORM_URL = CTX + '/admin/product-form';
        var form = document.getElementById('productDetailForm');
        var catSel = document.getElementById('categorySelect');
        var brandSel = document.getElementById('brandSelect');
        var seriesSel = document.getElementById('seriesSelect');
        var codeInput = document.getElementById('productCodeInput');
        codeInput.dataset.auto = '1';
        codeInput.addEventListener('input', function () { codeInput.dataset.auto = codeInput.value ? '0' : '1'; });

        /* ---------- Gợi ý mã SKU theo danh mục ---------- */
        function suggestCode(force) {
            if (!catSel.value) {
                if (force) alert('Vui lòng chọn danh mục trước để gợi ý mã.');
                return;
            }
            var query = '?suggestCode=1&categoryId=' + encodeURIComponent(catSel.value)
                    + '&brandId=' + encodeURIComponent(brandSel.value || '')
                    + '&seriesId=' + encodeURIComponent(seriesSel.value || '');
            fetch(FORM_URL + query, {credentials: 'same-origin'})
                .then(function (r) { return r.text(); })
                .then(function (t) {
                    t = (t || '').trim();
                    if (t && (force || !codeInput.value || codeInput.dataset.auto === '1')) {
                        codeInput.value = t;
                        codeInput.dataset.auto = '1';
                    }
                })
                .catch(function () { /* bỏ qua: server vẫn tự sinh mã nếu để trống */ });
        }
        function filterSeriesByBrand() {
            var brandId = brandSel.value;
            Array.prototype.forEach.call(seriesSel.options, function (option) {
                if (!option.value) { option.hidden = false; return; }
                option.hidden = !!brandId && option.getAttribute('data-brand-id') !== brandId;
            });
            var selected = seriesSel.options[seriesSel.selectedIndex];
            if (selected && selected.value && selected.hidden) seriesSel.value = '';
        }
        document.getElementById('btnSuggestCode').addEventListener('click', function () { suggestCode(true); });
        catSel.addEventListener('change', function () { suggestCode(false); });
        brandSel.addEventListener('change', function () { filterSeriesByBrand(); suggestCode(false); });
        seriesSel.addEventListener('change', function () { suggestCode(false); });
        filterSeriesByBrand();

        var quickSeriesBtn = document.getElementById('quickAddSeriesBtn');
        if (quickSeriesBtn) quickSeriesBtn.addEventListener('click', function () {
            if (!brandSel.value) { alert('Vui lòng chọn thương hiệu trước khi thêm dòng sản phẩm.'); brandSel.focus(); return; }
            var name = window.prompt('Nhập tên dòng sản phẩm mới cho thương hiệu đang chọn:');
            if (name === null || !name.trim()) return;
            quickSeriesBtn.disabled = true;
            fetch(FORM_URL, { method: 'POST', credentials: 'same-origin',
                headers: {'Content-Type': 'application/x-www-form-urlencoded;charset=UTF-8'},
                body: new URLSearchParams({action:'quickAddSeries', brandId:brandSel.value, name:name.trim()}).toString()
            }).then(function (r) { return r.json(); }).then(function (res) {
                if (!res.ok) { alert(res.message || 'Không thêm được dòng sản phẩm.'); return; }
                var option = document.createElement('option');
                option.value = String(res.id); option.setAttribute('data-brand-id', String(res.brandId));
                option.textContent = name.trim(); seriesSel.appendChild(option); seriesSel.value = String(res.id);
                seriesSel.dispatchEvent(new Event('change', {bubbles:true}));
            }).catch(function () { alert('Không kết nối được máy chủ khi thêm dòng sản phẩm.'); })
              .finally(function () { quickSeriesBtn.disabled = false; });
        });

        /* ---------- Thêm nhanh Socket ngay trong thông số CPU/Mainboard ---------- */
        document.querySelectorAll('[data-quick-add-socket]').forEach(function (btn) {
            btn.addEventListener('click', function () {
                var name = window.prompt('Nhập tên Socket mới (ví dụ: AM5, LGA 1851):');
                if (name === null || !name.trim()) return;
                var body = new URLSearchParams({action: 'quickAddSocket', name: name.trim()});
                btn.disabled = true;
                fetch(FORM_URL, {
                    method: 'POST', credentials: 'same-origin',
                    headers: {'Content-Type': 'application/x-www-form-urlencoded;charset=UTF-8'},
                    body: body.toString()
                }).then(function (r) { return r.json(); }).then(function (res) {
                    if (!res.ok) { alert(res.message || 'Không thêm được Socket.'); return; }
                    document.querySelectorAll('.spec-section select[name="socketId"]').forEach(function (select) {
                        var option = Array.prototype.find.call(select.options, function (o) { return o.value === String(res.id); });
                        if (!option) {
                            option = document.createElement('option');
                            option.value = res.id;
                            option.textContent = '#' + res.id + ' — ' + res.name;
                            select.appendChild(option);
                        }
                    });
                    var select = btn.closest('.input-group').querySelector('select[name="socketId"]');
                    if (select) select.value = String(res.id);
                }).catch(function () { alert('Không kết nối được máy chủ khi thêm Socket.'); })
                  .finally(function () { btn.disabled = false; });
            });
        });

        /* ---------- Thêm nhanh danh mục / thương hiệu ---------- */
        var modalEl = document.getElementById('quickAddModal');
        var modal = new bootstrap.Modal(modalEl);
        var nameEl = document.getElementById('quickAddName');
        var countryEl = document.getElementById('quickAddCountry');
        var errEl = document.getElementById('quickAddError');
        var saveBtn = document.getElementById('quickAddSave');
        var mode = null;

        document.querySelectorAll('[data-quick-add]').forEach(function (btn) {
            btn.addEventListener('click', function () {
                mode = btn.getAttribute('data-quick-add');
                var isBrand = mode === 'brand';
                document.getElementById('quickAddTitle').textContent = isBrand ? 'Thêm nhanh thương hiệu' : 'Thêm nhanh danh mục';
                document.getElementById('quickAddLabel').textContent = isBrand ? 'Tên thương hiệu' : 'Tên danh mục';
                document.getElementById('quickAddCountryWrap').style.display = isBrand ? '' : 'none';
                nameEl.value = ''; countryEl.value = '';
                errEl.classList.add('d-none');
                modal.show();
            });
        });
        modalEl.addEventListener('shown.bs.modal', function () { nameEl.focus(); });
        nameEl.addEventListener('keydown', function (e) { if (e.key === 'Enter') { e.preventDefault(); saveBtn.click(); } });

        saveBtn.addEventListener('click', function () {
            var name = nameEl.value.trim();
            if (!name) {
                errEl.textContent = 'Vui lòng nhập tên.';
                errEl.classList.remove('d-none');
                nameEl.focus();
                return;
            }
            saveBtn.disabled = true;
            var body = new URLSearchParams();
            body.set('action', mode === 'brand' ? 'quickAddBrand' : 'quickAddCategory');
            body.set('name', name);
            if (mode === 'brand') body.set('country', countryEl.value.trim());
            fetch(FORM_URL, {
                method: 'POST',
                credentials: 'same-origin',
                headers: {'Content-Type': 'application/x-www-form-urlencoded;charset=UTF-8'},
                body: body.toString()
            }).then(function (r) { return r.json(); }).then(function (res) {
                if (!res.ok) {
                    errEl.textContent = res.message || 'Không thêm được. Vui lòng thử lại.';
                    errEl.classList.remove('d-none');
                    return;
                }
                var sel = mode === 'brand' ? brandSel : catSel;
                var opt = document.createElement('option');
                opt.value = res.id;
                opt.textContent = res.name;
                sel.appendChild(opt);          // thêm vào CUỐI combobox và chọn luôn
                sel.value = String(res.id);
                sel.dispatchEvent(new Event('change', {bubbles: true}));
                modal.hide();
            }).catch(function () {
                errEl.textContent = 'Không kết nối được máy chủ. Vui lòng thử lại.';
                errEl.classList.remove('d-none');
            }).finally(function () { saveBtn.disabled = false; });
        });

        /* ---------- Giữ lại dữ liệu đã nhập khi lưu lỗi ---------- */
        var saved = ${empty requestScope.formValues ? 'null' : requestScope.formValues};
        if (saved) {
            ['categoryId', 'brandId'].forEach(function (k) {
                var el = form.querySelector('[name="' + k + '"]');
                if (el && saved[k] != null) el.value = saved[k];
            });
            catSel.dispatchEvent(new Event('change', {bubbles: true}));
            setTimeout(function () {
                Object.keys(saved).forEach(function (k) {
                    if (k === 'categoryId' || k === 'brandId') return;
                    form.querySelectorAll('[name="' + k + '"]').forEach(function (el) {
                        if (el.type === 'file' || el.type === 'hidden' || el.disabled) return;
                        var v = saved[k];
                        el.value = (el.hasAttribute('data-money') && window.gzFormatMoney) ? window.gzFormatMoney(v) : v;
                    });
                });
                brandSel.dispatchEvent(new Event('change', {bubbles: true}));
                if (saved.productCode) codeInput.dataset.auto = '0';
                var alertEl = document.querySelector('.alert-danger');
                if (alertEl) {
                    var note = document.createElement('div');
                    note.className = 'small mt-1';
                    note.textContent = 'Dữ liệu bạn đã nhập được giữ lại (riêng ảnh/video cần chọn lại).';
                    alertEl.insertBefore(note, alertEl.querySelector('.btn-close'));
                }
            }, 30);
        }
    })();
</script>

<script>
(function () {
    var brandSelect = document.getElementById('brandSelect');
    var seriesSelect = document.getElementById('seriesSelect');
    if (!brandSelect || !seriesSelect) return;

    function filterSeriesByBrand() {
        var brandId = brandSelect.value;
        Array.prototype.forEach.call(seriesSelect.options, function (option) {
            if (!option.value) {
                option.hidden = false;
                return;
            }
            option.hidden = !brandId || option.getAttribute('data-brand-id') !== brandId;
        });
        var selected = seriesSelect.options[seriesSelect.selectedIndex];
        if (selected && selected.value && selected.hidden) seriesSelect.value = '';
    }

    brandSelect.addEventListener('change', filterSeriesByBrand);
    filterSeriesByBrand();
})();
</script>
<script>
(function () {
    function amount(input) {
        var digits = String(input && input.value || '').replace(/\D/g, '');
        return digits ? Number(digits) : 0;
    }
    function validateSale(form) {
        if (!form || !form.querySelector) return true;
        var base = form.querySelector('input[name="basePrice"]');
        var sale = form.querySelector('input[name="salePrice"]');
        if (!base || !sale) return true;
        var raw = String(sale.value || '').trim(), baseValue = amount(base), saleValue = amount(sale);
        var message = raw && (!baseValue || saleValue <= 0 || saleValue >= baseValue)
            ? 'Giá khuyến mãi phải lớn hơn 0 và nhỏ hơn giá niêm yết.' : '';
        sale.setCustomValidity(message);
        sale.classList.toggle('is-invalid', !!message);
        var feedback = sale.parentElement && sale.parentElement.querySelector('[data-sale-price-error]');
        if (message && !feedback) {
            feedback = document.createElement('div');
            feedback.className = 'invalid-feedback d-block';
            feedback.setAttribute('data-sale-price-error', '1');
            sale.insertAdjacentElement('afterend', feedback);
        }
        if (feedback) { feedback.textContent = message; feedback.hidden = !message; }
        return !message;
    }
    document.addEventListener('input', function (event) {
        if (event.target.matches('input[name="basePrice"],input[name="salePrice"]')) validateSale(event.target.form);
    }, true);
    document.addEventListener('change', function (event) {
        if (event.target.matches('input[name="basePrice"],input[name="salePrice"]')) validateSale(event.target.form);
    }, true);
    document.addEventListener('submit', function (event) {
        if (!validateSale(event.target)) {
            event.preventDefault();
            event.stopImmediatePropagation();
            var sale = event.target.querySelector('input[name="salePrice"]');
            if (sale) sale.reportValidity();
        }
    }, true);
    document.querySelectorAll('form').forEach(validateSale);
})();
</script>
