<%@page pageEncoding="UTF-8"%>
<%@ taglib uri="jakarta.tags.core" prefix="c" %>
<%@ taglib uri="jakarta.tags.fmt" prefix="fmt" %>
<%@ taglib uri="jakarta.tags.functions" prefix="fn" %>
<c:if test="${tab == 'vouchers'}">
<div class="card border-0 shadow-sm rounded-4 mb-3"><div class="card-header bg-white d-flex justify-content-between align-items-center"><strong>Voucher ph&#225;t h&#224;nh qua Link / Banner / Th&#432;&#7903;ng</strong><span class="badge bg-primary">${fn:length(voucherCoupons)} voucher</span></div><div class="table-responsive"><table class="table table-hover align-middle mb-0 gz-issued-voucher-table"><thead class="table-light"><tr><th>M&#227; g&#7889;c / T&#234;n</th><th>&#431;u &#273;&#227;i</th><th>&#272;&#227; nh&#7853;n</th><th>&#272;&#227; d&#249;ng</th><th>Tr&#7841;ng th&#225;i</th><th>Thao t&#225;c</th></tr></thead><tbody><c:forEach var="vc" items="${voucherCoupons}"><tr><td><strong><c:out value="${vc.code}"/></strong><div class="small text-muted"><c:out value="${vc.name}"/></div><c:if test="${not empty vc.claimToken}"><div class="mt-1"><button type="button" class="btn btn-sm btn-outline-secondary btn-copy-voucher-link" data-claim-url="${pageContext.request.scheme}://${pageContext.request.serverName}:${pageContext.request.serverPort}${pageContext.request.contextPath}/claim-voucher?code=${fn:escapeXml(vc.claimToken)}"><i class="fas fa-copy me-1"></i>Copy Link</button></div></c:if></td><td><c:choose><c:when test="${vc.type == 'PERCENT'}"><fmt:formatNumber value="${vc.value}" maxFractionDigits="2"/>%</c:when><c:otherwise><fmt:formatNumber value="${vc.value}" maxFractionDigits="0"/> &#8363;</c:otherwise></c:choose><div class="small text-muted"><c:choose><c:when test="${vc.discountScope == 'GOODS'}">Ti&#7873;n s&#7843;n ph&#7849;m</c:when><c:when test="${vc.discountScope == 'SHIPPING'}">Ti&#7873;n v&#7853;n chuy&#7875;n</c:when><c:otherwise>C&#7843; hai</c:otherwise></c:choose></div></td><td>${vc.claimedCount}<c:if test="${vc.claimLimit > 0}"> / ${vc.claimLimit}</c:if></td><td>${vc.usedCount}<c:if test="${vc.usageLimit > 0}"> / ${vc.usageLimit}</c:if></td><td><span class="badge ${vc.status == 'ACTIVE' ? 'bg-success' : 'bg-secondary'}"><c:out value="${vc.status}"/></span></td><td class="text-nowrap"><a class="btn btn-sm btn-outline-info" href="${pageContext.request.contextPath}/admin/promotion?tab=usage&amp;type=voucher&amp;id=${vc.id}" title="L&#7883;ch s&#7917;"><i class="fas fa-clock"></i> Xem</a>
<c:if test="${canManagePromotion}"><fmt:formatDate var="voucherStartText" value="${vc.startDate}" pattern="yyyy-MM-dd"/><fmt:formatDate var="voucherEndText" value="${vc.endDate}" pattern="yyyy-MM-dd"/>
<button type="button" class="btn btn-sm btn-outline-primary btn-edit-coupon" data-id="${vc.id}" data-code="${fn:escapeXml(vc.code)}" data-name="${fn:escapeXml(vc.name)}" data-type="${vc.type}" data-value="${vc.value}" data-min="${vc.minOrder}" data-max-order="${vc.maxOrder}" data-max="${vc.maxDiscount}" data-start="${voucherStartText}" data-end="${voucherEndText}" data-limit="${vc.usageLimit}" data-per="${vc.perUserLimit}" data-cat="${vc.categoryId}" data-brand="${vc.brandId}" data-series="${vc.seriesId}" data-scope="${vc.discountScope}" data-claim="${vc.claimEnabled}" data-claim-limit="${vc.claimLimit}" data-per-claim="${vc.perUserClaimLimit}" data-secret="${vc.secretCode}" data-banner-title="${fn:escapeXml(vc.bannerTitle)}" data-banner-description="${fn:escapeXml(vc.bannerDescription)}" data-banner-image="${fn:escapeXml(vc.bannerImageUrl)}" data-show-home="${vc.showHomeBanner}" data-bs-toggle="modal" data-bs-target="#couponModal" title="S&#7917;a"><i class="fas fa-edit"></i> S&#7917;a</button>
<c:choose><c:when test="${vc.deletable}"><form action="${pageContext.request.contextPath}/admin/promotion" method="post" class="d-inline m-0" onsubmit="return confirm('Xóa voucher này?')"><input type="hidden" name="action" value="deleteCoupon"><input type="hidden" name="id" value="${vc.id}"><button class="btn btn-sm btn-outline-dark"><i class="fas fa-trash"></i> Xóa</button></form></c:when><c:otherwise><button type="button" class="btn btn-sm btn-outline-dark" disabled title="Voucher đã được nhận hoặc sử dụng"><i class="fas fa-trash"></i> Xóa</button></c:otherwise></c:choose>
<form action="${pageContext.request.contextPath}/admin/promotion" method="post" class="d-inline m-0"><input type="hidden" name="action" value="toggleCoupon"><input type="hidden" name="id" value="${vc.id}"><button class="btn btn-sm ${vc.enabled ? 'btn-outline-danger' : 'btn-outline-success'}"><i class="fas ${vc.enabled ? 'fa-eye-slash' : 'fa-eye'}"></i> ${vc.enabled ? 'Tắt' : 'Bật'}</button></form></c:if></td></tr></c:forEach><c:if test="${empty voucherCoupons}"><tr><td colspan="6" class="text-center text-muted py-3">Ch&#432;a c&#243; voucher ph&#225;t h&#224;nh.</td></tr></c:if></tbody></table></div></div>
<div class="row g-3">
  <div class="col-12">
    <div class="card border-0 shadow-sm rounded-4"><div class="card-body">
      <h5 class="fw-bold">Tặng voucher theo thành tích mua hàng</h5>
      <p class="small text-muted">Chọn voucher đã tạo ở mục Mã giảm giá. Chỉ khách sở hữu voucher mới dùng được khi thanh toán.</p>
      <c:if test="${canManageRewardRules}"><form action="${pageContext.request.contextPath}/admin/promotion" method="post" id="rewardRuleForm">
        <input type="hidden" name="action" value="saveRewardRule"><input type="hidden" name="id" id="rewardRuleId">
        <div class="row g-3"><div class="col-md-4"><label class="form-label">Voucher thưởng *</label>
          <select class="form-select" name="couponId" required><option value="">-- Chọn voucher --</option>
            <c:forEach var="vc" items="${voucherCoupons}"><option value="${vc.id}"><c:out value="${vc.code}"/> – <c:out value="${vc.name}"/></option></c:forEach>
          </select>
        </div>
        <div class="col-md-4">
          <label class="form-label fw-semibold" for="rewardMetric">Điều kiện nhận thưởng</label>
          <select class="form-select" name="metric" id="rewardMetric">
            <option value="ORDER_COUNT">Hoàn thành đủ số đơn hàng</option>
            <option value="PC_COUNT">Mua đủ số bộ PC</option>
            <option value="SPEND_TOTAL">Tổng chi tiêu đạt mức</option>
          </select>
          <div class="form-text">Chọn cách khách hàng tích lũy để nhận voucher. Chỉ tính đơn đã chuyển sang Hoàn thành.</div>
        </div>
        <section class="col-12 gz-reward-category-section" id="rewardCategorySection" hidden>
          <div class="d-flex justify-content-between align-items-center gap-2 mb-2">
            <label class="form-label fw-semibold mb-0">Một bộ PC cần có những nhóm linh kiện nào?</label>
            <span class="badge rounded-pill text-bg-primary" id="rewardCategoryCount">Mặc định</span>
          </div>
          <p class="small text-muted mb-2">Tích chọn các nhóm linh kiện bắt buộc phải có trong cùng một đơn hàng. Mặc định là 7 nhóm tiêu chuẩn Build PC; bạn có thể bỏ chọn để tạo điều kiện riêng theo số nhóm đã chọn.</p>
          <div class="gz-reward-category-grid">
            <c:forEach var="cat" items="${categories}">
              <c:if test="${cat.categoryId == 1 || cat.categoryId == 2 || cat.categoryId == 3 || cat.categoryId == 4 || cat.categoryId == 5 || cat.categoryId == 7 || cat.categoryId == 8}">
                <label class="gz-reward-category-option">
                  <input class="form-check-input" type="checkbox" name="requiredCategoryIds" value="${cat.categoryId}" checked>
                  <span class="gz-reward-category-name"><c:out value="${cat.categoryName}"/></span>
                </label>
              </c:if>
            </c:forEach>
          </div>
          <div class="form-text mt-2" id="rewardCategoryHelp">Đang áp dụng 7 nhóm linh kiện tiêu chuẩn của Build PC.</div>
        </section>
        <div class="col-md-4"><label class="form-label" id="rewardThresholdLabel">Ngưỡng đạt được *</label>
          <div class="input-group"><input class="form-control" name="threshold" type="number" min="1" step="1" required><span class="input-group-text" id="rewardThresholdUnit">đơn</span></div>
          <div class="form-text">Với tổng chi tiêu, nhập số tiền VND; với số đơn/bộ PC, nhập số nguyên.</div>
        </div>
        <div class="col-md-6"><label class="form-label">Bắt đầu *</label><input class="form-control" type="date" name="startDate" required></div><div class="col-md-6"><label class="form-label">Kết thúc *</label><input class="form-control" type="date" name="endDate" required></div>
        <div class="col-12"><button class="btn btn-primary">Tạo quy tắc tặng voucher</button></div></div>
      </form></c:if>
    </div></div>
  </div>
  <div class="col-12">
    <div class="card border-0 shadow-sm rounded-4">
      <div class="card-header bg-white"><strong>Quy tắc tặng voucher tự động</strong></div>
      <input class="form-control form-control-sm mb-2 gz-table-search" data-target="gz-reward-rules-table" placeholder="Tìm voucher, điều kiện, trạng thái..."><div class="table-responsive gz-reward-rules-wrap"><table class="table align-middle mb-0 gz-reward-rules-table ${not canManageRewardRules ? 'gz-no-action-column' : ''}">
        <thead><tr><th>Voucher</th><th>Điều kiện</th><th>Ngưỡng</th><th>Hiệu lực</th><th>Trạng thái</th><c:if test="${canManageRewardRules}"><th class="gz-action-column">Thao tác</th></c:if></tr></thead>
        <tbody>
          <c:forEach var="rr" items="${rewardRules}"><tr>
            <td><strong><c:out value="${rr.couponCode}"/></strong><div class="small text-muted"><c:out value="${rr.couponName}"/></div></td>
            <td><c:choose><c:when test="${rr.metric == 'ORDER_COUNT'}">Số đơn hoàn tất</c:when><c:when test="${rr.metric == 'PC_COUNT'}">Số bộ PC hoàn tất</c:when><c:otherwise>Tổng chi tiêu</c:otherwise></c:choose></td>
            <td><fmt:formatNumber value="${rr.threshold}" maxFractionDigits="0"/></td><td class="small text-nowrap"><c:out value="${rr.startDate}"/> – <c:out value="${rr.endDate}"/></td><td><span class="badge ${rr.status == 'ACTIVE' ? 'bg-success' : 'bg-secondary'}"><c:out value="${rr.status}"/></span></td><c:if test="${canManageRewardRules}"><td><button type="button" class="btn btn-sm btn-outline-primary mb-1 btn-edit-reward-rule" data-id="${rr.id}" data-coupon="${rr.couponId}" data-metric="${rr.metric}" data-threshold="${rr.threshold}" data-start="${rr.startDate}" data-end="${rr.endDate}" data-categories="${rr.requiredCategoryIds}">Sửa</button><form action="${pageContext.request.contextPath}/admin/promotion" method="post" class="m-0"><input type="hidden" name="action" value="toggleRewardRule"><input type="hidden" name="id" value="${rr.id}"><button class="btn btn-sm ${rr.enabled ? 'btn-outline-danger' : 'btn-outline-success'}">${rr.enabled ? 'Tắt' : 'Bật'}</button></form><form action="${pageContext.request.contextPath}/admin/promotion" method="post" class="m-0 d-inline" onsubmit="return confirm('Xóa quy tắc thưởng này?')"><input type="hidden" name="action" value="deleteRewardRule"><input type="hidden" name="id" value="${rr.id}"><button class="btn btn-sm btn-outline-dark">Xóa</button></form></td></c:if>
          </tr></c:forEach>
          <c:if test="${empty rewardRules}"><tr><td colspan="${canManageRewardRules ? 6 : 5}" class="text-center text-muted py-4">Chưa có quy tắc thưởng.</td></tr></c:if>
        </tbody>
      </table></div>
    </div>
  </div>
</div>
<div class="alert alert-info mt-3">Ngưỡng là điều kiện tính riêng cho từng khách hàng, không phải voucher dùng chung. Chỉ khách hàng có đủ số đơn/bộ PC/chi tiêu trong thời gian hiệu lực mới được cấp voucher; đơn hủy hoặc chưa hoàn thành không được tính. Voucher đã cấp mới xuất hiện trong tài khoản và có thể dùng khi thanh toán.</div>
</c:if>

<style>
.gz-promotion-page .gz-reward-category-section{border:1px solid #dbe3ef;border-radius:14px;padding:14px;background:#f8fafc}
.gz-promotion-page .gz-reward-category-section[hidden]{display:none!important}
.gz-promotion-page .gz-reward-category-grid{display:grid;grid-template-columns:repeat(2,1fr)!important;gap:8px!important}
.gz-promotion-page .gz-reward-category-option{display:flex;align-items:center;gap:9px;min-height:32px!important;height:32px!important;padding:4px 8px!important;border:1px solid #d7dee9;border-radius:10px;background:#fff;cursor:pointer;transition:border-color .15s,background .15s,box-shadow .15s}
.gz-promotion-page .gz-reward-category-option:hover{border-color:#86b7fe;background:#f5f9ff}
.gz-promotion-page .gz-reward-category-option.is-selected{border:2px solid #0d6efd;background:#eaf3ff;box-shadow:0 0 0 2px rgba(13,110,253,.08)}
.gz-promotion-page .gz-reward-category-option .form-check-input{flex:0 0 auto;margin:0;width:18px;height:18px;cursor:pointer}
.gz-promotion-page .gz-reward-category-option.is-selected .form-check-input{background-color:#0d6efd;border-color:#0d6efd}
.gz-promotion-page .gz-reward-category-name{font-size:.9rem;font-weight:500;line-height:1.35;flex:1}
.gz-promotion-page .gz-reward-category-option>i{display:none!important}

@media(max-width:575.98px){.gz-promotion-page .gz-reward-category-grid{grid-template-columns:1fr}}
.gz-reward-category-grid{display:grid!important;grid-template-columns:repeat(2,1fr)!important;gap:8px!important}.gz-reward-category-option{display:flex!important;align-items:center;gap:9px;min-height:32px!important;height:32px!important;padding:4px 8px!important;border:1px solid #d7dee9;border-radius:10px;background:#fff;cursor:pointer}.gz-reward-category-option.is-selected{border:2px solid #0d6efd;background:#eaf3ff}.gz-reward-category-option>i{display:none!important}.gz-reward-category-option .form-check-input{flex:0 0 auto;margin:0;width:18px;height:18px}.gz-reward-rules-table td:last-child{white-space:nowrap!important;overflow:visible!important}
.gz-reward-rules-table td:nth-child(2){white-space:nowrap!important;min-width:145px}
.gz-reward-rules-table td:nth-child(4){white-space:nowrap!important;min-width:150px}
.gz-reward-rules-table .gz-action-row{display:flex!important;align-items:center!important;gap:6px!important;flex-wrap:nowrap!important;white-space:nowrap!important;width:max-content;min-width:100%}
.gz-reward-rules-table .gz-action-row .btn{height:28px!important;min-height:28px!important;padding:0 10px!important;font-size:12px!important;line-height:26px!important;display:inline-flex!important;align-items:center!important;justify-content:center!important;margin:0!important;flex:0 0 auto!important;white-space:nowrap!important}
.gz-reward-rules-table .gz-action-row form{display:inline-flex!important;align-items:center!important;margin:0!important;flex:0 0 auto!important}
.gz-reward-rules-table~.gz-table-search{height:30px!important;min-height:30px!important}.gz-reward-rules-table{width:100%;min-width:900px;table-layout:fixed}.gz-reward-rules-table th:last-child,.gz-reward-rules-table td:last-child{min-width:210px!important;width:210px!important}
.gz-reward-rules-table th:nth-child(1){width:17%}.gz-reward-rules-table th:nth-child(2){width:23%}.gz-reward-rules-table th:nth-child(3){width:11%}.gz-reward-rules-table th:nth-child(4){width:18%}.gz-reward-rules-table th:nth-child(5){width:12%}.gz-reward-rules-table th:nth-child(6){width:19%}</style>
