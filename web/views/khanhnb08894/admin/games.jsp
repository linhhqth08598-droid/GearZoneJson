<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@ taglib uri="jakarta.tags.core" prefix="c" %>
<%@ taglib uri="jakarta.tags.functions" prefix="fn" %>

<jsp:include page="/views/components/admin_header.jsp" />
<jsp:include page="/views/components/admin_sidebar.jsp" />
<style>
    .benchmark-actions { display:inline-flex !important; flex-direction:row !important; align-items:center !important; justify-content:center !important; gap:6px !important; flex-wrap:nowrap !important; white-space:nowrap; }
    .admin-game-table th:last-child, .admin-game-table td:last-child { width:205px !important; min-width:205px !important; }
    .admin-game-table td:last-child > .d-flex { display:inline-flex !important; flex-direction:row !important; align-items:center !important; justify-content:center !important; gap:6px !important; flex-wrap:nowrap !important; width:auto !important; }
    .admin-game-table td:last-child form { display:inline-flex !important; width:auto !important; margin:0 !important; }
    .admin-game-table td:last-child button { width:auto !important; min-width:64px; white-space:nowrap; }
    .benchmark-actions details > summary { width:auto; text-align:center; list-style:none; }
    .benchmark-actions details > summary::-webkit-details-marker { display: none; }
    .benchmark-actions form { width: 100%; margin: 0 !important; }
    .benchmark-actions > form > button { width: 100%; }
    .benchmark-actions details[open] > form { min-width: 0 !important; }
</style>

<div class="gz-admin-head d-flex justify-content-between align-items-center flex-wrap gap-2 mb-4">
    <h1 class="gz-admin-title h2 mb-0"><i class="fas fa-gamepad me-2 text-primary"></i>Quản lý Game & Benchmark FPS</h1>
    <a href="${pageContext.request.contextPath}/compare" class="btn btn-outline-primary">
        <i class="fas fa-balance-scale me-1"></i> Xem trang So sánh
    </a>
</div>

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

<div class="row g-4 mb-4">
    <div class="col-lg-6">
        <div class="card shadow-sm border-0 rounded-4 h-100">
            <div class="card-body p-4">
                <h5 class="card-title fw-bold text-primary mb-3">Thêm / Cập nhật Game</h5>
                <c:if test="${canManageProduct}"><form action="${pageContext.request.contextPath}/admin/game" method="POST" class="row g-3">
                    <input type="hidden" name="action" value="saveGame">
                    <div class="col-md-7">
                        <label class="form-label fw-semibold">Tên Game *</label>
                        <input type="text" name="gameName" class="form-control" required placeholder="VD: Cyberpunk 2077">
                    </div>
                    <div class="col-md-5">
                        <label class="form-label fw-semibold">Thể loại</label>
                        <input type="text" name="genre" class="form-control" placeholder="FPS / RPG / Esports">
                    </div>
                    <div class="col-md-6">
                        <label class="form-label fw-semibold">RAM tối thiểu (GB)</label>
                        <input type="number" name="minRamGb" class="form-control" value="8" min="1">
                    </div>
                    <div class="col-md-6">
                        <label class="form-label fw-semibold">RAM khuyến nghị (GB)</label>
                        <input type="number" name="recommendedRamGb" class="form-control" value="16" min="1">
                    </div>
                    <div class="col-md-6">
                        <label class="form-label fw-semibold">Điểm CPU tối thiểu / khuyến nghị</label>
                        <div class="input-group">
                            <input type="number" name="minCpuScore" class="form-control" value="0" min="0" placeholder="Min">
                            <input type="number" name="recommendedCpuScore" class="form-control" value="0" min="0" placeholder="Rec">
                        </div>
                    </div>
                    <div class="col-md-6">
                        <label class="form-label fw-semibold">Điểm GPU tối thiểu / khuyến nghị</label>
                        <div class="input-group">
                            <input type="number" name="minGpuScore" class="form-control" value="0" min="0" placeholder="Min">
                            <input type="number" name="recommendedGpuScore" class="form-control" value="0" min="0" placeholder="Rec">
                        </div>
                    </div>
                    <div class="col-12">
                        <button type="submit" class="btn btn-primary"><i class="fas fa-save me-1"></i> Lưu Game</button>
                    </div>
                </form></c:if>
            </div>
        </div>
    </div>

    <div class="col-lg-6">
        <div class="card shadow-sm border-0 rounded-4 h-100">
            <div class="card-body p-4">
                <h5 class="card-title fw-bold text-primary mb-3">Thêm FPS Benchmark cho VGA</h5>
                <c:if test="${canManageProduct}"><form action="${pageContext.request.contextPath}/admin/game" method="POST" class="row g-3">
                    <input type="hidden" name="action" value="addBenchmark">
                    <div class="col-md-6">
                        <label class="form-label fw-semibold">Chọn Game *</label>
                        <select name="gameId" class="form-select" required>
                            <option value="">-- Chọn Game --</option>
                            <c:forEach var="g" items="${games}">
                                <option value="${g.gameId}"><c:out value="${g.gameName}"/></option>
                            </c:forEach>
                        </select>
                    </div>
                    <div class="col-md-6">
                        <label class="form-label fw-semibold">Chọn VGA *</label>
                        <select name="vgaPartId" class="form-select" required>
                            <option value="">-- Chọn VGA --</option>
                            <c:forEach var="v" items="${vgaParts}">
                                <option value="${v.partId}"><c:out value="${v.productCode}"/> - <c:out value="${v.partName}"/></option>
                            </c:forEach>
                        </select>
                    </div>
                    <div class="col-md-4">
                        <label class="form-label fw-semibold">Độ phân giải</label>
                        <input type="text" name="resolution" class="form-control" value="1080p" required>
                    </div>
                    <div class="col-md-4">
                        <label class="form-label fw-semibold">Mức đồ họa</label>
                        <select name="graphicsPreset" class="form-select">
                            <option value="LOW">LOW</option>
                            <option value="MEDIUM">MEDIUM</option>
                            <option value="HIGH" selected>HIGH</option>
                            <option value="ULTRA">ULTRA</option>
                        </select>
                    </div>
                    <div class="col-md-4">
                        <label class="form-label fw-semibold">FPS trung bình *</label>
                        <input type="number" name="avgFps" class="form-control" required min="1" placeholder="VD: 120">
                    </div>
                    <div class="col-12">
                        <button type="submit" class="btn btn-success"><i class="fas fa-plus me-1"></i> Thêm Benchmark</button>
                    </div>
                </form></c:if>
            </div>
        </div>
    </div>
</div>

<div class="card shadow-sm border-0 rounded-4 mb-4">
    <div class="card-body p-4">
        <h5 class="fw-bold mb-3">Danh sách Game</h5>
        <div class="table-responsive">
            <table class="table table-hover align-middle mb-0 admin-game-table">
                <thead class="table-light">
                    <tr>
                        <th>ID</th>
                        <th>Tên Game</th>
                        <th>Thể loại</th>
                        <th>RAM (Min/Rec)</th>
                        <th>CPU Score (Min/Rec)</th>
                        <th>GPU Score (Min/Rec)</th>
                        <th>Trạng thái</th>
                        <c:if test="${canManageProduct}"><th class="text-center gz-action-column">Thao tác</th></c:if>
                    </tr>
                </thead>
                <tbody>
                    <c:forEach var="g" items="${games}">
                        <tr>
                            <td>#${g.gameId}</td>
                            <td class="fw-semibold"><c:out value="${g.gameName}"/></td>
                            <td><c:out value="${g.genre}"/></td>
                            <td><c:out value="${g.minRamGb}"/>GB / <c:out value="${g.recommendedRamGb}"/>GB</td>
                            <td><c:out value="${g.minCpuScore}"/> / <c:out value="${g.recommendedCpuScore}"/></td>
                            <td><c:out value="${g.minGpuScore}"/> / <c:out value="${g.recommendedGpuScore}"/></td>
                            <td>
                                <span class="badge ${g.status == 'ACTIVE' ? 'bg-success' : 'bg-secondary'}">${g.status == 'ACTIVE' ? 'Đang hoạt động' : 'Đã ẩn'}</span>
                            </td>
                            <c:if test="${canManageProduct}"><td class="text-center">
                                <div class="game-actions d-inline-flex align-items-center justify-content-center flex-nowrap gap-2">
                                <c:if test="${canManageProduct}"><button type="button" class="btn btn-sm btn-outline-primary w-100" data-bs-toggle="modal" data-bs-target="#editGame-${g.gameId}">S&#7917;a Game</button></c:if>
                                <c:if test="${canManageProduct}"><form action="${pageContext.request.contextPath}/admin/game" method="POST" class="d-inline-flex m-0">
                                    <input type="hidden" name="action" value="toggleStatus">
                                    <input type="hidden" name="gameId" value="${g.gameId}">
                                    <button type="submit" class="btn btn-sm btn-outline-secondary w-100">${g.status == 'ACTIVE' ? 'Ẩn' : 'Hiện'}</button>
                                </form></c:if>
                                </div>
                            </td></c:if>
                        </tr>
                    </c:forEach>
                    <c:if test="${empty games}">
                        <tr><td colspan="${canManageProduct ? 8 : 7}" class="text-center text-muted py-3">Chưa có game nào.</td></tr>
                    </c:if>
                </tbody>
            </table>
        </div>
    </div>
</div>

<div class="card shadow-sm border-0 rounded-4">
    <div class="card-body p-4">
        <h5 class="fw-bold mb-3">Danh sách FPS Benchmark</h5>
        <div class="table-responsive">
            <table class="table table-hover align-middle mb-0 admin-game-table">
                <thead class="table-light">
                    <tr>
                        <th>ID</th>
                        <th>Game</th>
                        <th>VGA</th>
                        <th>Độ phân giải</th>
                        <th>Preset</th>
                        <th class="text-end">FPS TB</th>
                        <c:if test="${canManageProduct}"><th class="text-center gz-action-column">Thao tác</th></c:if>
                    </tr>
                </thead>
                <tbody>
                    <c:forEach var="b" items="${benchmarks}">
                        <tr>
                            <td>#<c:out value="${b['benchmarkId']}"/></td>
                            <td class="fw-semibold"><c:out value="${b['gameName']}"/></td>
                            <td><c:out value="${b['partName']}"/></td>
                            <td><c:out value="${b['resolution']}"/></td>
                            <td><span class="badge bg-info text-dark"><c:out value="${b['graphicsPreset']}"/></span></td>
                            <td class="text-end fw-bold text-primary"><c:out value="${b['avgFps']}"/> FPS</td>
                            <c:if test="${canManageProduct}"><td class="text-center align-middle" style="width:190px;min-width:180px;">
                                <div class="benchmark-actions d-inline-flex align-items-center justify-content-center flex-nowrap gap-2">
                                <c:if test="${canManageProduct}"><button type="button" class="btn btn-sm btn-outline-primary w-100" data-bs-toggle="modal" data-bs-target="#editBenchmark-${b['benchmarkId']}">S&#7917;a</button></c:if>
                                <c:if test="${canManageProduct}"><form action="${pageContext.request.contextPath}/admin/game" method="POST" class="d-inline-flex m-0">
                                    <input type="hidden" name="action" value="toggleBenchmarkStatus"><input type="hidden" name="benchmarkId" value="${b['benchmarkId']}">
                                    <button type="submit" class="btn btn-sm btn-outline-secondary">${b['status'] == 'ACTIVE' ? 'Ẩn' : 'Hiện'}</button>
                                </form></c:if>
                                </div>
                            </td></c:if>
                        </tr>
                    </c:forEach>
                    <c:if test="${empty benchmarks}">
                        <tr><td colspan="${canManageProduct ? 7 : 6}" class="text-center text-muted py-3">Chưa có dữ liệu benchmark.</td></tr>
                    </c:if>
                </tbody>
            </table>
        </div>
    </div>
</div>

<c:forEach var="g" items="${games}">
<c:if test="${canManageProduct}"><div class="modal fade" id="editGame-${g.gameId}" tabindex="-1" aria-hidden="true"><c:if test="${canManageProduct}"><div class="modal-dialog modal-lg modal-dialog-centered modal-dialog-scrollable"><c:if test="${canManageProduct}"><div class="modal-content">
<c:if test="${canManageProduct}"><div class="modal-header"><h5 class="modal-title">S&#7917;a Game #${g.gameId}</h5><button type="button" class="btn-close" data-bs-dismiss="modal"></button></div></c:if><c:if test="${canManageProduct}"><div class="modal-body"><c:if test="${canManageProduct}"><form action="${pageContext.request.contextPath}/admin/game" method="POST" class="border rounded p-2 mt-2 text-start">
                                        <input type="hidden" name="action" value="saveGame">
                                        <input type="hidden" name="gameId" value="${g.gameId}">
                                        <input type="hidden" name="coverUrl" value="<c:out value='${g.coverUrl}'/>">
                                        <label class="form-label small">Tên Game</label>
                                        <input type="text" name="gameName" class="form-control form-control-sm mb-2" value="<c:out value='${g.gameName}'/>" required maxlength="150">
                                        <label class="form-label small">Thể loại</label>
                                        <input type="text" name="genre" class="form-control form-control-sm mb-2" value="<c:out value='${g.genre}'/>" maxlength="100">
                                        <div class="row g-2">
                                            <div class="col-6"><label class="form-label small">RAM tối thiểu</label><input type="number" name="minRamGb" class="form-control form-control-sm" min="1" value="${g.minRamGb}" required></div>
                                            <div class="col-6"><label class="form-label small">RAM khuyến nghị</label><input type="number" name="recommendedRamGb" class="form-control form-control-sm" min="1" value="${g.recommendedRamGb}" required></div>
                                            <div class="col-6"><label class="form-label small">CPU tối thiểu</label><input type="number" name="minCpuScore" class="form-control form-control-sm" min="0" value="${g.minCpuScore}"></div>
                                            <div class="col-6"><label class="form-label small">CPU khuyến nghị</label><input type="number" name="recommendedCpuScore" class="form-control form-control-sm" min="0" value="${g.recommendedCpuScore}"></div>
                                            <div class="col-6"><label class="form-label small">GPU tối thiểu</label><input type="number" name="minGpuScore" class="form-control form-control-sm" min="0" value="${g.minGpuScore}"></div>
                                            <div class="col-6"><label class="form-label small">GPU khuyến nghị</label><input type="number" name="recommendedGpuScore" class="form-control form-control-sm" min="0" value="${g.recommendedGpuScore}"></div>
                                        </div>
                                        <label class="form-label small mt-2">Trạng thái</label>
                                        <select name="status" class="form-select form-select-sm mb-2">
                                            <option value="ACTIVE" ${g.status == 'ACTIVE' ? 'selected' : ''}>ACTIVE</option>
                                            <option value="INACTIVE" ${g.status == 'INACTIVE' ? 'selected' : ''}>INACTIVE</option>
                                        </select>
                                        <button type="submit" class="btn btn-sm btn-primary w-100">Lưu thay đổi</button>
                                    </form></c:if></div></c:if>
</div></c:if></div></c:if></div></c:if></c:forEach>
<c:forEach var="b" items="${benchmarks}">
<c:if test="${canManageProduct}"><div class="modal fade" id="editBenchmark-${b['benchmarkId']}" tabindex="-1" aria-hidden="true"><c:if test="${canManageProduct}"><div class="modal-dialog modal-lg modal-dialog-centered modal-dialog-scrollable"><c:if test="${canManageProduct}"><div class="modal-content">
<c:if test="${canManageProduct}"><div class="modal-header"><h5 class="modal-title">S&#7917;a FPS Benchmark #${b['benchmarkId']}</h5><button type="button" class="btn-close" data-bs-dismiss="modal"></button></div></c:if><c:if test="${canManageProduct}"><div class="modal-body"><c:if test="${canManageProduct}"><form action="${pageContext.request.contextPath}/admin/game" method="POST" class="border rounded p-2 mt-2" style="min-width:260px">
                                        <input type="hidden" name="action" value="updateBenchmark">
                                        <input type="hidden" name="benchmarkId" value="${b['benchmarkId']}">
                                        <label class="form-label small">Game</label>
                                        <select name="gameId" class="form-select form-select-sm mb-2" required>
                                            <c:forEach var="g" items="${games}">
                                                <c:choose>
                                                    <c:when test="${g.gameId == b['gameId']}"><option value="${g.gameId}" selected><c:out value="${g.gameName}"/></option></c:when>
                                                    <c:otherwise><option value="${g.gameId}"><c:out value="${g.gameName}"/></option></c:otherwise>
                                                </c:choose>
                                            </c:forEach>
                                        </select>
                                        <label class="form-label small">VGA</label>
                                        <select name="vgaPartId" class="form-select form-select-sm mb-2" required>
                                            <c:forEach var="v" items="${vgaParts}">
                                                <c:choose>
                                                    <c:when test="${v.partId == b['vgaPartId']}"><option value="${v.partId}" selected><c:out value="${v.productCode}"/> - <c:out value="${v.partName}"/></option></c:when>
                                                    <c:otherwise><option value="${v.partId}"><c:out value="${v.productCode}"/> - <c:out value="${v.partName}"/></option></c:otherwise>
                                                </c:choose>
                                            </c:forEach>
                                        </select>
                                        <label class="form-label small">Độ phân giải</label><input name="resolution" class="form-control form-control-sm mb-2" value="${fn:escapeXml(b['resolution'])}" required>
                                        <label class="form-label small">Preset</label><select name="graphicsPreset" class="form-select form-select-sm mb-2">
                                            <c:forEach var="preset" items="${['LOW','MEDIUM','HIGH','ULTRA']}">
                                                <c:choose>
                                                    <c:when test="${preset == b['graphicsPreset']}"><option value="${preset}" selected><c:out value="${preset}"/></option></c:when>
                                                    <c:otherwise><option value="${preset}"><c:out value="${preset}"/></option></c:otherwise>
                                                </c:choose>
                                            </c:forEach>
                                        </select>
                                        <label class="form-label small">FPS trung bình</label><input name="avgFps" type="number" min="1" class="form-control form-control-sm mb-2" value="${b['avgFps']}" required>
                                        <button type="submit" class="btn btn-sm btn-primary">Lưu thay đổi</button>
                                    </form></c:if></div></c:if>
</div></c:if></div></c:if></div></c:if></c:forEach>

<jsp:include page="/views/components/footer.jsp" />
