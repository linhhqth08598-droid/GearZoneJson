<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@ taglib uri="jakarta.tags.core" prefix="c" %>
<%@ taglib uri="jakarta.tags.fmt" prefix="fmt" %>
<%@ taglib uri="jakarta.tags.functions" prefix="fn" %>

<jsp:include page="/views/components/header.jsp" />

<jsp:include page="/views/components/sidebar.jsp" />
<div class="gz-order-history-page gz-standard-page gz-page-frame">

<c:if test="${not empty sessionScope.message}">
    <div class="alert alert-success alert-dismissible fade show"><c:out value="${sessionScope.message}"/><button type="button" class="btn-close" data-bs-dismiss="alert"></button></div>
    <c:remove var="message" scope="session"/>
</c:if>
<c:if test="${not empty sessionScope.error}">
    <div class="alert alert-danger alert-dismissible fade show"><c:out value="${sessionScope.error}"/><button type="button" class="btn-close" data-bs-dismiss="alert"></button></div>
    <c:remove var="error" scope="session"/>
</c:if>
    <div class="gz-order-history-header">
        <div class="gz-order-history-heading-group gz-page-header">
            <h3 class="gz-order-history-heading gz-page-title"><i class="fas fa-history gz-order-history-title-icon" aria-hidden="true"></i>Lịch sử mua hàng</h3>
            <a href="${pageContext.request.contextPath}/home" class="gz-order-history-shop-link"><i class="fas fa-arrow-left me-1" aria-hidden="true"></i>Tiếp tục mua sắm</a>
        </div>
        <form method="GET" action="${pageContext.request.contextPath}/user/order-history" class="gz-filterbar gz-order-history-filter">
            <div class="gz-filter-field gz-filter-search"><label for="orderHistoryKeyword">Từ khóa</label><input id="orderHistoryKeyword" type="text" name="q" value="<c:out value='${q}'/>" class="form-control" placeholder="Mã đơn, tên SP, danh mục, hãng, Serial..."></div>
            <div class="gz-filter-field gz-order-history-status"><label for="orderHistoryStatus">Trạng thái</label><select id="orderHistoryStatus" name="status" class="form-select"><option value="">Tất cả trạng thái</option><option value="PENDING" ${statusFilter == 'PENDING' ? 'selected' : ''}>Chờ xử lý</option><option value="PENDING_PAYMENT" ${statusFilter == 'PENDING_PAYMENT' ? 'selected' : ''}>Chờ thanh toán</option><option value="PENDING_OTP" ${statusFilter == 'PENDING_OTP' ? 'selected' : ''}>Chờ xác nhận OTP</option><option value="CONFIRMED" ${statusFilter == 'CONFIRMED' ? 'selected' : ''}>Chờ xác nhận</option><option value="PROCESSING" ${statusFilter == 'PROCESSING' ? 'selected' : ''}>Đang xử lý</option><option value="SHIPPING" ${statusFilter == 'SHIPPING' ? 'selected' : ''}>Đang giao</option><option value="DELIVERED" ${statusFilter == 'DELIVERED' ? 'selected' : ''}>Đã giao - chờ xác nhận</option><option value="COMPLETED" ${statusFilter == 'COMPLETED' ? 'selected' : ''}>Đã nhận hàng</option><option value="CANCELLED" ${statusFilter == 'CANCELLED' ? 'selected' : ''}>Đã hủy</option></select></div>
            <div class="gz-filter-field gz-order-history-category"><label for="orderHistoryCategory">Danh mục / Loại</label><select id="orderHistoryCategory" name="categoryId" class="form-select"><option value="0">Tất cả danh mục</option><c:forEach items="${categoryOptions}" var="cat"><option value="${cat.key}" ${categoryIdFilter == cat.key ? 'selected' : ''}><c:out value="${cat.value}"/></option></c:forEach></select></div>
            <div class="gz-filter-field gz-order-history-brand"><label for="orderHistoryBrand">Thương hiệu</label><select id="orderHistoryBrand" name="brandId" class="form-select"><option value="0">Tất cả thương hiệu</option><c:forEach items="${brandOptions}" var="br"><option value="${br.key}" ${brandIdFilter == br.key ? 'selected' : ''}><c:out value="${br.value}"/></option></c:forEach></select></div>
            <div class="gz-filter-field gz-order-history-series"><label for="orderHistorySeries">D&#242;ng s&#7843;n ph&#7849;m</label><select id="orderHistorySeries" name="seriesId" class="form-select" disabled><option value="">Ch&#7885;n th&#432;&#417;ng hi&#7879;u tr&#432;&#7899;c</option><c:forEach items="${seriesList}" var="series"><option value="${series.seriesId}" data-brand-id="${series.brandId}" ${seriesIdFilter == series.seriesId ? 'selected' : ''}><c:out value="${series.seriesName}"/></option></c:forEach></select></div>
            <div class="gz-filter-field gz-order-history-date gz-order-history-from-date"><label for="orderHistoryFromDate">T&#7915; ng&#224;y</label><input id="orderHistoryFromDate" type="date" name="fromDate" value="<c:out value='${fromDate}'/>" class="form-control"></div>
            <div class="gz-filter-field gz-order-history-date gz-order-history-to-date"><label for="orderHistoryToDate">Đến ngày</label><input id="orderHistoryToDate" type="date" name="toDate" value="<c:out value='${toDate}'/>" class="form-control"></div>
            <div class="gz-filter-actions"><button type="submit" class="btn btn-primary"><i class="fas fa-filter me-1" aria-hidden="true"></i>Lọc</button><a href="${pageContext.request.contextPath}/user/order-history" class="btn gz-order-history-reset" title="Đặt lại bộ lọc" aria-label="Đặt lại bộ lọc"><i class="fas fa-rotate-right" aria-hidden="true"></i></a></div>
        </form>
    </div>

    <!-- Hiển thị thông báo -->
    <c:if test="${not empty sessionScope.message}">
        <div class="alert alert-success alert-dismissible fade show" role="alert">
            <i class="fas fa-check-circle me-1"></i> ${sessionScope.message}
            <button type="button" class="btn-close" data-bs-dismiss="alert" aria-label="Close"></button>
        </div>
        <c:remove var="message" scope="session"/>
    </c:if>
    <c:if test="${not empty sessionScope.error}">
        <div class="alert alert-danger alert-dismissible fade show" role="alert">
            <i class="fas fa-exclamation-circle me-1"></i> ${sessionScope.error}
            <button type="button" class="btn-close" data-bs-dismiss="alert" aria-label="Close"></button>
        </div>
        <c:remove var="error" scope="session"/>
    </c:if>

    <c:choose>
        <c:when test="${empty historyList}">
            <div class="text-center py-5 bg-white rounded-4 shadow-sm">
                <img src="https://cdn-icons-png.flaticon.com/512/11329/11329060.png" alt="Empty" style="width: 120px; opacity: 0.5;" class="mb-3">
                <h5 class="text-muted">Bạn chưa có đơn hàng nào.</h5>
                <p class="text-muted mb-4">Hãy khám phá cửa hàng và đặt mua linh kiện nhé!</p>
                <a href="${pageContext.request.contextPath}/home" class="btn btn-primary px-4 py-2" style="border-radius: 8px;">Mua sắm ngay</a>
            </div>
        </c:when>
        <c:otherwise>
            <div class="row">
                <div class="col-12">
                    <c:forEach var="group" items="${historyList}">
                        <c:set var="head" value="${group[0]}"/>
                        <div class="card shadow-sm border-0 rounded-3 mb-2 gz-order-history-card">
                            <div class="card-header bg-light d-flex justify-content-between align-items-center py-2 rounded-top-3">
                                <div>
                                    <a href="${pageContext.request.contextPath}/order?id=${head.orderId}" class="fw-bold text-dark text-decoration-none">Mã đơn: #${head.orderCode}</a>
                                    <span class="text-muted ms-3" style="font-size: 14px;">
                                        <i class="far fa-calendar-alt me-1"></i> <fmt:formatDate value="${head.orderDate}" pattern="dd/MM/yyyy HH:mm"/>
                                    </span>
                                </div>
                                <div><jsp:include page="/views/components/order_status_badge.jsp"><jsp:param name="status" value="${head.orderStatus}"/></jsp:include></div>
                            </div>
                            <div class="card-body p-2 gz-order-history-items">
                                <c:forEach var="item" items="${group}" varStatus="st">
                                    <div class="d-flex align-items-center gz-order-history-item ${st.last ? '' : 'pb-3 mb-3 border-bottom'}">
                                        <div class="me-3" style="width: 64px; height: 64px; flex-shrink: 0; border-radius: 8px; overflow: hidden; background: #f8fafc; display: flex; align-items: center; justify-content: center;">
                                            <c:choose>
                                                <c:when test="${not empty item.imageUrl}">
                                                    <img src="${item.imageUrl}" alt="<c:out value='${item.partName}'/>" style="max-width: 100%; max-height: 100%; object-fit: cover;">
                                                </c:when>
                                                <c:otherwise><i class="fas fa-image text-muted fs-3"></i></c:otherwise>
                                            </c:choose>
                                        </div>
                                        <div class="flex-grow-1">
                                            <h6 class="mb-1 fw-bold text-dark"><c:out value='${item.partName}'/></h6>
                                            <span class="text-muted" style="font-size: 14px;">Số lượng: x${item.quantity}</span>
                                            <c:if test="${not empty item.returnStatus}">
                                                <div class="small mt-1">
                                                    <span class="text-muted">Đổi trả: </span>
                                                    <c:choose>
                                                        <c:when test="${item.returnStatus == 'PENDING'}"><span class="badge bg-warning text-dark">Chờ duyệt</span></c:when>
                                                        <c:when test="${item.returnStatus == 'APPROVED'}"><span class="badge bg-info text-dark">Đã duyệt - chờ nhận hàng</span></c:when>
                                                        <c:when test="${item.returnStatus == 'RECEIVED'}"><span class="badge bg-primary">Đã nhận hàng - chờ xử lý</span></c:when>
                                                        <c:when test="${item.returnStatus == 'REFUNDED'}"><span class="badge bg-success">Đã hoàn tiền</span></c:when>
                                                        <c:when test="${item.returnStatus == 'EXCHANGED'}"><span class="badge bg-primary">Đã đổi hàng</span></c:when>
                                                        <c:when test="${item.returnStatus == 'REJECTED'}"><span class="badge bg-danger">Từ chối</span></c:when>
                                                    </c:choose>
                                                    <c:if test="${item.refundedAmount > 0}"><div class="text-success">Đã hoàn: <fmt:formatNumber value="${item.refundedAmount}" type="number" maxFractionDigits="0"/> ₫</div></c:if>
                                                </div>
                                            </c:if>
                                            <c:if test="${not empty item.serialNumber}">
                                                                                                <div class="mt-1 gz-order-serial-list">
                                                    <span class="gz-order-serial-label">S/N:</span>
                                                    <c:forTokens items="${item.serialNumber}" delims="," var="sn">
                                                        <c:set var="snTrim" value="${fn:trim(sn)}"/>
                                                        <span class="gz-order-serial-entry">
                                                            <a class="gz-order-serial-chip gz-order-serial-lookup" title="Tra cứu bảo hành"
                                                               href="${pageContext.request.contextPath}/warranty-lookup?keyword=${snTrim}"><c:out value="${snTrim}"/> <i class="fas fa-shield-alt"></i></a>
                                                            <c:if test="${item.orderStatus == 'COMPLETED' and item.refundedQty < item.quantity and item.refundedAmount < (item.unitPrice * item.quantity)}">
                                                                <a class="gz-order-serial-chip gz-order-serial-warranty"
                                                                   href="${pageContext.request.contextPath}/warranty?serial=${snTrim}" title="Gửi yêu cầu bảo hành cho serial này">
                                                                    <i class="fas fa-paper-plane"></i>Bảo hành
                                                                </a>
                                                            </c:if>
                                                        </span>
                                                    </c:forTokens>

                                                </div>
                                            </c:if>
                                        </div>
                                        <div class="text-end">
                                            <h6 class="text-danger fw-bold mb-2">
                                                <fmt:formatNumber value="${item.unitPrice}" maxFractionDigits="0" type="number"/> ₫
                                            </h6>
                                            <c:if test="${item.orderStatus == 'COMPLETED'}">
                                                <c:if test="${item.remainingReturnQty > 0}">
                                                    <button type="button" class="btn btn-sm btn-outline-danger text-nowrap" data-bs-toggle="modal" data-bs-target="#returnModal-${item.orderId}-${item.partId}">
                                                        <i class="fas fa-undo me-1"></i>Đổi trả (còn ${item.remainingReturnQty})
                                                    </button>
                                                </c:if>
                                                <c:choose>
                                                    <c:when test="${item.reviewed}">
                                                        <button type="button" class="btn btn-sm btn-outline-success text-nowrap ms-1" data-bs-toggle="modal" data-bs-target="#viewReviewModal-${item.orderId}-${item.partId}">
                                                            <i class="fas fa-eye me-1"></i>Xem đánh giá
                                                        </button>
                                                    </c:when>
                                                    <c:otherwise>
                                                        <button type="button" class="btn btn-sm btn-outline-warning text-nowrap ms-1" data-bs-toggle="modal" data-bs-target="#reviewModal-${item.orderId}-${item.partId}">
                                                            <i class="fas fa-star me-1"></i>Đánh giá
                                                        </button>
                                                    </c:otherwise>
                                                </c:choose>
                                            </c:if>
                                        </div>
                                    </div>
                                </c:forEach>
                            </div>
                            <div class="card-footer bg-white d-flex justify-content-between align-items-center py-2 rounded-bottom-4">
                                <div class="d-flex gap-2">
                                    <a href="${pageContext.request.contextPath}/order?id=${head.orderId}" class="btn btn-sm btn-outline-secondary text-nowrap">Chi tiết</a>
                                    <c:if test="${head.orderStatus == 'DELIVERED'}">
                                        <form action="${pageContext.request.contextPath}/order" method="POST" class="m-0" onsubmit="return confirm('Xác nhận bạn đã nhận được hàng?');">
                                            <input type="hidden" name="action" value="received">
                                            <input type="hidden" name="id" value="${head.orderId}">
                                            <input type="hidden" name="back" value="history">
                                            <button type="submit" class="btn btn-sm btn-success text-nowrap"><i class="fas fa-check me-1"></i>Đã nhận hàng</button>
                                        </form>
                                    </c:if>
                                    <c:if test="${head.orderStatus == 'PENDING' || head.orderStatus == 'PENDING_PAYMENT' || head.orderStatus == 'PENDING_OTP' || head.orderStatus == 'CONFIRMED'}">
                                        <form action="${pageContext.request.contextPath}/order" method="POST" class="m-0"
                                              onsubmit="return confirm('Bạn chắc chắn muốn hủy hẳn đơn hàng này? Tồn kho và mã giảm giá giữ chỗ sẽ được hoàn lại.');">
                                            <input type="hidden" name="action" value="cancel">
                                            <input type="hidden" name="id" value="${head.orderId}">
                                            <input type="hidden" name="reason" value="Khách hàng chủ động hủy đơn từ lịch sử mua hàng">
                                            <input type="hidden" name="back" value="history">
                                            <button type="submit" class="btn btn-sm btn-outline-danger text-nowrap"><i class="fas fa-times me-1"></i>Hủy đơn</button>
                                        </form>
                                    </c:if>
                                </div>
                                <div>
                                    <span class="text-muted me-2">Tổng tiền:</span>
                                    <span class="text-danger fw-bold fs-5"><fmt:formatNumber value="${head.totalAmount}" maxFractionDigits="0" type="number"/> ₫</span>
                                    <c:if test="${head.orderRefundedAmount > 0}">
                                        <div class="small text-success">Đã hoàn: -<fmt:formatNumber value="${head.orderRefundedAmount}" type="number" maxFractionDigits="0"/> ₫</div>
                                        <div class="small fw-semibold">Còn lại sau hoàn: <fmt:formatNumber value="${head.netTotalAmount}" type="number" maxFractionDigits="0"/> ₫</div>
                                    </c:if>
                                </div>
                            </div>
                        </div>

                        <c:if test="${head.orderStatus == 'COMPLETED'}">
                        <c:forEach var="item" items="${group}">
                        <c:if test="${item.reviewed}">
                        <div class="modal fade" id="viewReviewModal-${item.orderId}-${item.partId}" tabindex="-1" aria-hidden="true">
                            <div class="modal-dialog">
                                <div class="modal-content">
                                    <div class="modal-header">
                                        <h5 class="modal-title">Đánh giá của bạn: <c:out value="${item.partName}"/></h5>
                                        <button type="button" class="btn-close" data-bs-dismiss="modal"></button>
                                    </div>
                                    <div class="modal-body">
                                        <div class="mb-2"><span class="text-muted">Chất lượng:</span>
                                            <strong class="text-warning"><i class="fas fa-star"></i> <c:out value="${item.reviewQuality}"/>/5</strong></div>
                                        <c:if test="${not empty item.reviewPerformance}">
                                            <div class="mb-2"><span class="text-muted">Hiệu năng:</span>
                                                <strong class="text-warning"><i class="fas fa-star"></i> ${item.reviewPerformance}/5</strong></div>
                                        </c:if>
                                        <div class="mb-2"><span class="text-muted">Nhận xét:</span>
                                            <div class="p-2 bg-light rounded mt-1" style="white-space: pre-wrap;"><c:out value="${item.reviewComment}"/></div></div>
                                        <c:if test="${not empty item.reviewImage}">
                                            <img src="${item.reviewImage}" alt="Ảnh đánh giá" class="img-fluid rounded mt-2" style="max-height: 240px;">
                                        </c:if>
                                        <div class="text-muted small mt-3"><i class="far fa-clock me-1"></i>Gửi lúc <fmt:formatDate value="${item.reviewDate}" pattern="dd/MM/yyyy HH:mm"/></div>
                                    </div>
                                </div>
                            </div>
                        </div>
                        </c:if>
                        <c:if test="${not item.reviewed}">
                        <div class="modal fade" id="reviewModal-${item.orderId}-${item.partId}" tabindex="-1" aria-hidden="true">
                            <div class="modal-dialog">
                                <div class="modal-content">
                                    <form action="${pageContext.request.contextPath}/review" method="POST" enctype="multipart/form-data">
                                        <div class="modal-header">
                                            <h5 class="modal-title">Đánh giá: <c:out value="${item.partName}"/></h5>
                                            <button type="button" class="btn-close" data-bs-dismiss="modal"></button>
                                        </div>
                                        <div class="modal-body">
                                            <input type="hidden" name="action" value="add">
                                            <input type="hidden" name="back" value="history">
                                            <input type="hidden" name="partId" value="${item.partId}">
                                            <input type="hidden" name="orderId" value="${item.orderId}">
                                            <div class="mb-3">
                                                <label class="form-label">Chất lượng sản phẩm</label>
                                                <select name="qualityRating" class="form-select" required>
                                                    <option value="5">5 sao - Rất tốt</option><option value="4.5">4.5 sao</option><option value="4">4 sao - Tốt</option>
                                                    <option value="3.5">3.5 sao</option><option value="3">3 sao - Bình thường</option><option value="2.5">2.5 sao</option>
                                                    <option value="2">2 sao - Kém</option><option value="1.5">1.5 sao</option><option value="1">1 sao - Rất tệ</option>
                                                </select>
                                            </div>
                                            <div class="mb-3">
                                                <label class="form-label">Hiệu năng (không bắt buộc)</label>
                                                <select name="performanceRating" class="form-select">
                                                    <option value="">-- Bỏ qua --</option><option value="5">5 sao</option><option value="4">4 sao</option>
                                                    <option value="3">3 sao</option><option value="2">2 sao</option><option value="1">1 sao</option>
                                                </select>
                                            </div>
                                            <div class="mb-3">
                                                <label class="form-label">Nhận xét <span class="text-danger">*</span></label>
                                                <textarea name="comment" class="form-control" rows="3" required maxlength="2000" placeholder="Chia sẻ trải nghiệm của bạn..."></textarea>
                                            </div>
                                            <div class="mb-1">
                                                <label class="form-label">Ảnh đính kèm (không bắt buộc)</label>
                                                <input type="file" name="reviewImage" class="form-control" accept="image/*">
                                            </div>
                                        </div>
                                        <div class="modal-footer"><button type="submit" class="btn btn-warning">Gửi đánh giá</button></div>
                                    </form>
                                </div>
                            </div>
                        </div>
                        </c:if>
                        <div class="modal fade" id="returnModal-${item.orderId}-${item.partId}" tabindex="-1" aria-hidden="true">
                            <div class="modal-dialog">
                                <div class="modal-content">
                                    <form action="${pageContext.request.contextPath}/user/returns" method="POST">
                                        <div class="modal-header">
                                            <h5 class="modal-title">Yêu cầu đổi trả: <c:out value="${item.partName}"/></h5>
                                            <button type="button" class="btn-close" data-bs-dismiss="modal"></button>
                                        </div>
                                        <div class="modal-body">
                                            <input type="hidden" name="orderId" value="${item.orderId}">
                                            <input type="hidden" name="partId" value="${item.partId}">
                                            <div class="mb-3">
                                                <label class="form-label">Số lượng muốn trả <span class="text-danger">*</span></label>
                                                <input type="number" name="quantity" class="form-control" max="${item.remainingReturnQty}" value="${item.remainingReturnQty}" required min="1">
                                            </div>
                                            <div class="mb-3">
                                                <label class="form-label">Bạn mong muốn phương án nào? <span class="text-danger">*</span></label>
                                                <div class="form-check">
                                                    <input class="form-check-input" type="radio" name="requestedResolution" id="returnRefund-${item.orderId}-${item.partId}" value="REFUND" checked>
                                                    <label class="form-check-label" for="returnRefund-${item.orderId}-${item.partId}">Hoàn tiền</label>
                                                </div>
                                                <div class="form-check">
                                                    <input class="form-check-input" type="radio" name="requestedResolution" id="returnExchange-${item.orderId}-${item.partId}" value="EXCHANGE">
                                                    <label class="form-check-label" for="returnExchange-${item.orderId}-${item.partId}">Đổi hàng mới cùng mã linh kiện</label>
                                                </div>
                                                <div class="form-text">Đây là phương án bạn đề nghị; cửa hàng sẽ xác nhận phương án xử lý sau khi kiểm tra hàng.</div>
                                            </div>
                                            <div class="mb-3">
                                                <label class="form-label">Lý do đổi trả <span class="text-danger">*</span></label>
                                                <textarea name="reason" class="form-control" rows="3" required placeholder="Sản phẩm bị lỗi, giao sai hàng..."></textarea>
                                            </div>
                                        </div>
                                        <div class="modal-footer"><button type="submit" class="btn btn-danger">Gửi yêu cầu</button></div>
                                    </form>
                                </div>
                            </div>
                        </div>
                        </c:forEach>
                        </c:if>
                    </c:forEach>
                </div>
            </div>
            <jsp:include page="/views/components/pagination.jsp"><jsp:param name="url" value="${pageUrl}"/></jsp:include>
        </c:otherwise>
    </c:choose>



</div>
<script class="gz-order-history-series-controller">
(function(){
    const brand=document.getElementById("orderHistoryBrand");
    const series=document.getElementById("orderHistorySeries");
    if(brand&&series){
        function sync(reset){
            const brandId=brand.value&&brand.value!=="0"?brand.value:"";
            let count=0;
            Array.from(series.options).forEach((option,index)=>{
                if(index===0){option.hidden=false;option.disabled=false;return;}
                const available=!!brandId&&option.dataset.brandId===brandId;
                option.hidden=!available;option.disabled=!available;
                if(available)count++;
            });
            if(series.options.length)series.options[0].textContent=!brandId?"Ch\u1ECDn th\u01B0\u01A1ng hi\u1EC7u tr\u01B0\u1EDBc":
                (count?"Ch\u1ECDn d\u00F2ng s\u1EA3n ph\u1EA9m":"Kh\u00F4ng c\u00F3 d\u00F2ng s\u1EA3n ph\u1EA9m");
            series.disabled=!brandId||count===0;
            if(reset||!brandId||(series.selectedOptions[0]&&
                (series.selectedOptions[0].hidden||series.selectedOptions[0].disabled)))series.value="";
        }
        brand.addEventListener("change",()=>sync(true));
        sync(false);
    }

    document.querySelectorAll(".gz-order-serial-list").forEach(list=>{
        list.dataset.gzCompactReady="1";
        const entries=Array.from(list.querySelectorAll(".gz-order-serial-entry"));
        list.querySelectorAll(".gz-serial-toggle,.gz-order-serial-more,.gz-serial-more,[data-serial-toggle]").forEach(node=>node.remove());
        Array.from(list.querySelectorAll("button,a,[role='button']")).forEach(node=>{
            if(/xem th\u00EAm.*m\u00E3 serial|thu g\u1ECDn/i.test(node.textContent||""))node.remove();
        });
        const toggle=document.createElement("button");
        toggle.type="button"; toggle.className="gz-serial-toggle";
        toggle.setAttribute("aria-expanded","false");
        toggle.setAttribute("aria-label","M\u1EDF r\u1ED9ng danh s\u00E1ch Serial");
        list.appendChild(toggle);
        toggle.classList.add("gz-order-serial-toggle-rect");
        const hiddenCount=Math.max(0,entries.length-2);
        if(hiddenCount===0){entries.forEach(entry=>{entry.hidden=false;});toggle.hidden=true;return;}
        let expanded=false;
        function render(){
            list.classList.toggle("is-expanded",expanded);
            entries.forEach((entry,index)=>{
                entry.hidden=!expanded&&index>=2;
                if(expanded){
                    entry.removeAttribute("hidden");
                    entry.classList.remove("d-none");
                    entry.style.removeProperty("display");
                }
            });
            toggle.hidden=false;
            toggle.setAttribute("aria-expanded",String(expanded));
            toggle.textContent=expanded?"Thu g\u1ECDn":"Xem th\u00EAm ("+hiddenCount+")";
        }
        toggle.addEventListener("click",()=>{expanded=!expanded;render();});
        render();
    });
})();
</script>
<jsp:include page="/views/components/footer.jsp" />
