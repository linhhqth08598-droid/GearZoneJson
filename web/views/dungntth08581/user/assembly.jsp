<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@ taglib uri="jakarta.tags.core" prefix="c" %>
<%@ taglib uri="jakarta.tags.fmt" prefix="fmt" %>

<jsp:include page="/views/components/header.jsp" />
<jsp:include page="/views/components/sidebar.jsp" />
<div class="gz-page-frame gz-page-auto">

<div class="d-flex justify-content-between align-items-center mb-4 gz-page-header">
    <h4 class="gz-page-title fw-bold mb-0"><i class="fas fa-tools text-danger me-2"></i>Dịch vụ lắp ráp & bảo dưỡng của tôi</h4>
    <a href="${pageContext.request.contextPath}/assembly/order" class="btn btn-danger"><i class="fas fa-plus me-1"></i>Đăng ký dịch vụ</a>
</div>

<c:if test="${not empty sessionScope.message}">
    <div class="alert alert-success alert-dismissible fade show assembly-flash" style="position:relative;padding-right:3rem;"><c:out value='${sessionScope.message}'/>
        <button type="button" class="btn-close" data-bs-dismiss="alert" style="position:absolute;top:.75rem;right:.75rem;"></button></div>
    <c:remove var="message" scope="session"/>
</c:if>
<c:if test="${not empty sessionScope.error}">
    <div class="alert alert-danger alert-dismissible fade show assembly-flash" style="position:relative;padding-right:3rem;"><c:out value='${sessionScope.error}'/>
        <button type="button" class="btn-close" data-bs-dismiss="alert" style="position:absolute;top:.75rem;right:.75rem;"></button></div>
    <c:remove var="error" scope="session"/>
</c:if>
<div class="card border-0 shadow-sm rounded-4 mb-3">
    <div class="card-body p-3">
        <form method="get" action="${pageContext.request.contextPath}/assembly" class="gz-flatsearch gz-flat-red gz-filterbar row g-2 align-items-end">
            <div class="col-12 col-md-4 col-xl-5">
                <label class="form-label small fw-semibold" for="assemblyKeyword">Tìm kiếm đơn lắp ráp</label>
                <input id="assemblyKeyword" type="search" name="keyword" class="form-control"
                       value="${keyword}" placeholder="Nhập mã đơn, loại dịch vụ hoặc trạng thái...">
            </div>
            <div class="col-6 col-md-3 col-xl-2">
                <label class="form-label small fw-semibold" for="assemblyFrom">Từ ngày hẹn</label>
                <input id="assemblyFrom" type="date" name="from" class="form-control" value="${from}">
            </div>
            <div class="col-6 col-md-3 col-xl-2">
                <label class="form-label small fw-semibold" for="assemblyTo">Đến ngày hẹn</label>
                <input id="assemblyTo" type="date" name="to" class="form-control" value="${to}">
            </div>
            <div class="col-8 col-md-2 col-xl-2">
                <label class="form-label small fw-semibold" for="assemblyRating">Đánh giá</label>
                <select id="assemblyRating" name="rating" class="form-select">
                    <option value="">Tất cả</option>
                    <option value="unrated" ${rating == 'unrated' ? 'selected' : ''}>Chưa đánh giá</option>
                    <c:forEach var="star" begin="1" end="5">
                        <option value="${star}" ${rating == star ? 'selected' : ''}>${star} sao</option>
                    </c:forEach>
                </select>
            </div>
            <div class="col-4 col-md-12 col-xl-1 d-flex gap-2">
                <button type="submit" class="btn btn-primary flex-grow-1" title="Lọc"><i class="fas fa-search"></i></button>
                <a href="${pageContext.request.contextPath}/assembly" class="btn btn-outline-secondary" title="Xóa lọc"><i class="fas fa-rotate-left"></i></a>
            </div>
        </form>
    </div>
</div>

<c:choose>
    <c:when test="${empty assemblies}">
        <div class="text-center py-5 bg-white rounded-4 shadow-sm text-muted">Bạn chưa đăng ký dịch vụ nào.</div>
    </c:when>
    <c:otherwise>
        <div class="row g-3">
            <c:forEach var="a" items="${assemblies}">
                <div class="col-12">
                    <div class="card border-0 shadow-sm rounded-4">
                        <div class="card-body p-4">
                            <div class="row g-3 align-items-start">
                                <div class="col">
                                    <h6 class="fw-bold mb-1">${a.type == 'PC_CLEANING' ? 'Đơn vệ sinh PC' : (a.type == 'THERMAL_PASTE_REPLACEMENT' ? 'Đơn thay keo tản nhiệt' : 'Đơn lắp ráp')} #${a.assemblyId}
                                        <span class="badge bg-secondary ms-2"><c:out value="${a.status == 'SCHEDULED' ? 'Chờ xác nhận lịch' : (a.status == 'CONFIRMED' ? 'Đã xác nhận lịch' : (a.status == 'IN_PROGRESS' ? 'Đang thực hiện' : (a.status == 'TESTING' ? 'Đang kiểm tra' : (a.status == 'COMPLETED' ? 'Đã hoàn tất' : (a.status == 'HANDED_OVER' ? 'Đã bàn giao' : (a.status == 'CANCELLED' ? 'Đã hủy' : a.status))))))}"/></span></h6>
                                    <div class="text-muted small">Loại: <c:out value="${a.type == 'AT_STORE' ? 'Lắp tại cửa hàng' : (a.type == 'DELIVER_ASSEMBLED' ? 'Lắp xong, giao PC tận nơi' : (a.type == 'PC_CLEANING' ? 'Vệ sinh PC' : (a.type == 'THERMAL_PASTE_REPLACEMENT' ? 'Thay keo tản nhiệt' : a.type)))}"/> ·
                                        Ngày hẹn: <c:out value="${a.scheduledDate}" default="Chưa xếp lịch"/></div>
                                    <c:if test="${not empty a.rating}">
                                        <div class="text-warning fw-bold mt-2">Bạn đã đánh giá: ${a.rating}/5 <i class="fas fa-star"></i></div>
                                    </c:if>
                                    <c:if test="${not empty a.feedback}"><p class="mt-2 mb-0 text-secondary"><c:out value="${a.feedback}"/></p></c:if>
                                </div>
                                <div class="col-12 col-sm-auto d-flex flex-column gap-2" style="min-width: 150px;">
                                    <a href="${pageContext.request.contextPath}/assembly?id=${a.assemblyId}" class="btn btn-sm btn-outline-primary w-100">Xem chi tiết</a>
                                    <c:if test="${a.status == 'SCHEDULED' or a.status == 'CONFIRMED'}">
                                        <form action="${pageContext.request.contextPath}/assembly" method="POST" class="m-0" onsubmit="return confirm('Hủy lịch dịch vụ này?');">
                                            <input type="hidden" name="action" value="cancel"><input type="hidden" name="id" value="${a.assemblyId}">
                                            <button type="submit" class="btn btn-sm btn-outline-danger w-100">Hủy lịch</button>
                                        </form>
                                    </c:if>
                                </div>
                            </div>

                            <c:if test="${empty a.rating and (a.status == 'HANDED_OVER' or a.status == 'COMPLETED')}">

                                <form action="${pageContext.request.contextPath}/review" method="POST" class="row g-2 mt-3">
                                    <input type="hidden" name="action" value="reviewAssembly">
                                    <input type="hidden" name="assemblyId" value="${a.assemblyId}">
                                    <div class="col-md-3">
                                        <select name="rating" class="form-select">
                                            <option value="5">5 sao</option><option value="4">4 sao</option><option value="3">3 sao</option>
                                            <option value="2">2 sao</option><option value="1">1 sao</option>
                                        </select>
                                    </div>
                                    <div class="col-md-7"><input type="text" name="comment" maxlength="2000" class="form-control" placeholder="Nhận xét về dịch vụ"></div>
                                    <div class="col-md-2"><button type="submit" class="btn btn-primary w-100">Gửi đánh giá</button></div>
                                </form>
                            </c:if>
                        </div>
                    </div>
                </div>
            </c:forEach>
        </div>
    </c:otherwise>
</c:choose>

</div><%-- /gz-page-frame --%>
<jsp:include page="/views/components/footer.jsp" />
