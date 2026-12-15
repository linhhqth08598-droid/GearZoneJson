<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@taglib prefix="c" uri="jakarta.tags.core"%>
<%@taglib prefix="fmt" uri="jakarta.tags.fmt"%>
<jsp:include page="/views/components/header.jsp"/>
<jsp:include page="/views/components/sidebar.jsp"/>
<div class="gz-page-frame gz-page-auto">

<div class="container py-4">
    <div class="d-flex justify-content-between align-items-center flex-wrap gap-2 mb-4 gz-page-header">
        <div>
            <h3 class="gz-page-title fw-bold mb-0"><i class="fas fa-scale-balanced text-danger me-2"></i>So sánh hiệu năng cấu hình</h3>
            <small class="text-muted">Điểm hiệu năng, giá, số điểm trên mỗi triệu đồng, linh kiện và FPS theo card đồ họa.</small>
        </div>
        <a href="${pageContext.request.contextPath}/user/saved-builds" class="btn btn-outline-secondary btn-sm">
            <i class="fas fa-arrow-left me-1"></i>Quay lại danh sách
        </a>
    </div>

    <%-- Kết luận nhanh --%>
    <div class="row g-3 mb-4">
        <div class="col-md-4">
            <div class="card border-0 shadow-sm rounded-4 h-100"><div class="card-body">
                <div class="text-muted small">Hiệu năng cao nhất</div>
                <div class="fw-bold fs-5 text-success"><i class="fas fa-trophy me-1"></i><c:out value="${cmp.bestPerformanceName}"/></div>
            </div></div>
        </div>
        <div class="col-md-4">
            <div class="card border-0 shadow-sm rounded-4 h-100"><div class="card-body">
                <div class="text-muted small">Hiệu năng / giá tốt nhất</div>
                <div class="fw-bold fs-5 text-primary"><i class="fas fa-coins me-1"></i><c:out value="${cmp.bestValueName}"/></div>
            </div></div>
        </div>
        <div class="col-md-4">
            <div class="card border-0 shadow-sm rounded-4 h-100"><div class="card-body">
                <div class="text-muted small">"<c:out value="${cmp.columns[0].name}"/>" so với "<c:out value="${cmp.columns[1].name}"/>"</div>
                <div class="fw-semibold">
                    Giá
                    <c:choose>
                        <c:when test="${cmp.priceGap > 0}"><span class="text-danger">đắt hơn <fmt:formatNumber value="${cmp.priceGap}" pattern="#,##0"/> ₫</span></c:when>
                        <c:when test="${cmp.priceGap < 0}"><span class="text-success">rẻ hơn <fmt:formatNumber value="${-cmp.priceGap}" pattern="#,##0"/> ₫</span></c:when>
                        <c:otherwise>bằng nhau</c:otherwise>
                    </c:choose>
                </div>
                <div class="fw-semibold">
                    Hiệu năng
                    <c:choose>
                        <c:when test="${cmp.scoreGap > 0}"><span class="text-success">cao hơn ${cmp.scoreGap} điểm</span></c:when>
                        <c:when test="${cmp.scoreGap < 0}"><span class="text-danger">thấp hơn ${-cmp.scoreGap} điểm</span></c:when>
                        <c:otherwise>bằng nhau</c:otherwise>
                    </c:choose>
                </div>
            </div></div>
        </div>
    </div>

    <div class="card border-0 shadow-sm rounded-4 mb-4">
        <div class="card-body p-0">
            <div class="table-responsive">
                <table class="table align-middle mb-0">
                    <thead class="table-light">
                        <tr>
                            <th style="min-width:170px;">Tiêu chí</th>
                            <c:forEach var="col" items="${cmp.columns}">
                                <th style="min-width:230px;">
                                    <a href="${pageContext.request.contextPath}/build-pc?buildId=${col.buildId}" class="text-decoration-none text-dark">
                                        <c:out value="${col.name}"/>
                                    </a>
                                    <c:choose><c:when test="${col.status == 'SAVED'}"><span class="badge bg-success ms-1">Đã lưu</span></c:when><c:otherwise><span class="badge bg-warning text-dark ms-1">Bản nháp</span></c:otherwise></c:choose>
                                </th>
                            </c:forEach>
                        </tr>
                    </thead>
                    <tbody>
                        <tr>
                            <th class="text-muted">Tổng giá</th>
                            <c:forEach var="col" items="${cmp.columns}">
                                <td class="fw-bold text-danger"><fmt:formatNumber value="${col.totalPrice}" pattern="#,##0"/> ₫</td>
                            </c:forEach>
                        </tr>
                        <tr>
                            <th class="text-muted">Điểm hiệu năng</th>
                            <c:forEach var="col" items="${cmp.columns}">
                                <td>
                                    <span class="fw-bold fs-5">${col.perfScore}</span>
                                    <c:if test="${col.buildId == cmp.bestPerformanceId}"><span class="badge bg-success ms-1">Cao nhất</span></c:if>
                                    <div class="progress mt-1" style="height:6px;">
                                        <div class="progress-bar bg-danger" style="width:${col.perfScore > 100 ? 100 : col.perfScore}%"></div>
                                    </div>
                                </td>
                            </c:forEach>
                        </tr>
                        <tr>
                            <th class="text-muted">Điểm CPU / GPU</th>
                            <c:forEach var="col" items="${cmp.columns}">
                                <td>${col.cpuScore} / ${col.gpuScore}</td>
                            </c:forEach>
                        </tr>
                        <tr>
                            <th class="text-muted">Điểm / triệu đồng</th>
                            <c:forEach var="col" items="${cmp.columns}">
                                <td>
                                    <fmt:formatNumber value="${col.perfPerMillion}" pattern="#,##0.0"/>
                                    <c:if test="${col.buildId == cmp.bestValueId}"><span class="badge bg-primary ms-1">Đáng tiền nhất</span></c:if>
                                </td>
                            </c:forEach>
                        </tr>
                        <tr>
                            <th class="text-muted">Công suất ước tính</th>
                            <c:forEach var="col" items="${cmp.columns}">
                                <td><c:choose><c:when test="${not empty col.watts}">${col.watts} W</c:when><c:otherwise>—</c:otherwise></c:choose></td>
                            </c:forEach>
                        </tr>
                        <tr>
                            <th class="text-muted">Tương thích</th>
                            <c:forEach var="col" items="${cmp.columns}">
                                <td>
                                    <c:choose>
                                        <c:when test="${col.compatible == true}"><span class="badge bg-success">Tương thích</span></c:when>
                                        <c:when test="${col.compatible == false}"><span class="badge bg-danger">Có xung đột</span></c:when>
                                        <c:otherwise><span class="badge bg-secondary">Chưa kiểm tra</span></c:otherwise>
                                    </c:choose>
                                </td>
                            </c:forEach>
                        </tr>
                        <c:forEach var="cat" items="${cmp.categoryNames}">
                            <tr>
                                <th class="text-muted"><c:out value="${cat.value}"/></th>
                                <c:forEach var="col" items="${cmp.columns}">
                                    <td class="small">
                                        <c:set var="txt" value="${col.partText[cat.key]}"/>
                                        <c:choose>
                                            <c:when test="${not empty txt}"><c:out value="${txt}"/></c:when>
                                            <c:otherwise><span class="text-muted">—</span></c:otherwise>
                                        </c:choose>
                                    </td>
                                </c:forEach>
                            </tr>
                        </c:forEach>
                    </tbody>
                </table>
            </div>
        </div>
    </div>

    <div class="card border-0 shadow-sm rounded-4">
        <div class="card-body p-4">
            <h5 class="fw-bold mb-3"><i class="fas fa-gamepad text-danger me-2"></i>FPS trung bình theo card đồ họa</h5>
            <c:choose>
                <c:when test="${empty cmp.fpsRows}">
                    <p class="text-muted mb-0">Chưa có dữ liệu FPS cho card đồ họa của các cấu hình này.</p>
                </c:when>
                <c:otherwise>
                    <div class="table-responsive">
                        <table class="table table-sm align-middle mb-0">
                            <thead class="table-light">
                                <tr>
                                    <th>Game · Độ phân giải · Mức đồ họa</th>
                                    <c:forEach var="col" items="${cmp.columns}"><th><c:out value="${col.name}"/></th></c:forEach>
                                </tr>
                            </thead>
                            <tbody>
                                <c:forEach var="row" items="${cmp.fpsRows}">
                                    <tr>
                                        <td><c:out value="${row[0]}"/></td>
                                        <c:forEach var="i" begin="1" end="${cmp.columns.size()}">
                                            <td><c:out value="${row[i]}"/></td>
                                        </c:forEach>
                                    </tr>
                                </c:forEach>
                            </tbody>
                        </table>
                    </div>
                </c:otherwise>
            </c:choose>
        </div>
    </div>
</div>

</div><%-- /gz-page-frame --%>
<jsp:include page="/views/components/footer.jsp"/>
