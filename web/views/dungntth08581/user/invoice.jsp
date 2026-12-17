<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@ taglib uri="jakarta.tags.core" prefix="c" %>
<%@ taglib uri="jakarta.tags.fmt" prefix="fmt" %>
<%@ taglib uri="jakarta.tags.functions" prefix="fn" %>
<!DOCTYPE html>
<html lang="vi">
<head>
 <meta charset="UTF-8">
 <meta name="viewport" content="width=device-width, initial-scale=1">
 <title>Hóa đơn <c:out value="${order.orderCode}"/> | GearZone</title>
 <link href="https://cdn.jsdelivr.net/npm/bootstrap@5.3.0/dist/css/bootstrap.min.css" rel="stylesheet">
 <link href="https://cdn.jsdelivr.net/npm/@fortawesome/fontawesome-free@6.4.0/css/all.min.css" rel="stylesheet">
 <link rel="stylesheet" href="${pageContext.request.contextPath}/views/components/css/style.css?v=51">
</head>
<body class="gz-invoice-body">
<c:set var="otherDiscount" value="${order.discount - order.memberDiscount - order.couponDiscount}"/>
<main class="gz-invoice">
 <header class="gz-invoice-header">
  <div class="gz-invoice-brand">
   <img src="${pageContext.request.contextPath}/views/components/image/GearZone.png" alt="Logo GearZone">
   <div><div class="gz-invoice-brand-name">GEAR<span>ZONE</span></div><strong><c:out value="${invoiceCompanyName}"/></strong>
    <div class="gz-invoice-meta">Mã số thuế: <b><c:out value="${invoiceTaxCode}"/></b></div>
    <div class="gz-invoice-meta"><c:out value="${invoiceCompanyAddress}"/></div>
    <div class="gz-invoice-meta">Hotline: <c:out value="${invoiceHotline}"/> · Email: <c:out value="${invoiceEmail}"/></div>
   </div>
  </div>
  <div class="gz-invoice-number">
   <div class="gz-invoice-label">HÓA ĐƠN BÁN HÀNG</div>
   <strong><c:out value="${invoiceNumber}"/></strong>
   <div>Ngày lập: <c:out value="${order.createdDateText}"/></div>
   <div>Giờ lập: <c:out value="${order.createdTimeText}"/></div>
   <div>Nhân viên lập: <c:out value="${invoiceCreatedBy}"/></div>
   <div>Kênh bán: <c:out value="${invoiceChannel}"/></div>
  </div>
 </header>

 <section class="gz-invoice-section">
  <h2>Thông tin người mua</h2>
  <div class="gz-invoice-info-grid">
   <div><span>Họ và tên</span><strong><c:out value="${order.recipient}"/></strong></div>
   <div><span>Số điện thoại</span><strong><c:out value="${order.phone}"/></strong></div>
   <div><span>Email người mua</span><strong><c:out value="${order.customerEmail}"/></strong></div>
   <c:if test="${not empty order.customerCompanyName}"><div><span>Đơn vị xuất hóa đơn</span><strong><c:out value="${order.customerCompanyName}"/></strong></div></c:if>
   <c:if test="${not empty order.customerTaxCode}"><div><span>Mã số thuế khách hàng</span><strong><c:out value="${order.customerTaxCode}"/></strong></div></c:if>
   <div><span>Hình thức nhận hàng</span><strong><c:choose><c:when test="${order.storePickup}">Nhận ngay tại cửa hàng</c:when><c:otherwise>Giao hàng tận nơi</c:otherwise></c:choose></strong></div>
   <div class="gz-invoice-address"><span>Địa chỉ giao nhận</span><strong><c:out value="${order.address}"/></strong></div>
   <c:if test="${not order.storePickup && not empty order.expectedDeliveryAt}"><div><span>Ngày dự kiến nhận</span><strong><c:out value="${order.expectedDeliveryDateText}"/></strong></div></c:if>
   <div><span>Thanh toán</span><strong><c:choose><c:when test="${payMethod == 'CASH'}">Tiền mặt</c:when><c:when test="${payMethod == 'BANK_TRANSFER' || payMethod == 'PAYOS'}">Chuyển khoản ngân hàng</c:when><c:otherwise>Thanh toán khi nhận hàng</c:otherwise></c:choose> · <c:choose><c:when test="${payStatus == 'PAID'}">Đã thanh toán</c:when><c:otherwise>Chưa thanh toán</c:otherwise></c:choose></strong></div>
  </div>
 </section>

 <section class="gz-invoice-section">
  <h2>Chi tiết hàng hóa</h2>
  <table class="gz-invoice-table">
   <colgroup><col class="gz-col-no"><col><col class="gz-col-warranty"><col class="gz-col-price"><col class="gz-col-qty"><col class="gz-col-total"></colgroup>
   <thead><tr><th>STT</th><th>Tên sản phẩm / Linh kiện</th><th>Bảo hành</th><th class="text-end">Đơn giá</th><th class="text-center">SL</th><th class="text-end">Thành tiền</th></tr></thead>
   <tbody>
    <c:forEach var="l" items="${lines}" varStatus="st">
     <tr>
      <td class="text-center">${st.count}</td>
      <td class="gz-invoice-product"><strong><c:out value="${l.partName}"/></strong>
       <c:if test="${not empty l.serialNumber}">
        <c:set var="serialList" value="${fn:split(l.serialNumber, ',')}"/>
        <c:choose>
         <c:when test="${fn:length(serialList) <= 2}">
          <div class="gz-invoice-serial-inline"><c:forEach var="sn" items="${serialList}"><span>S/N: <code><c:out value="${fn:trim(sn)}"/></code></span></c:forEach></div>
         </c:when>
         <c:otherwise>
          <details class="gz-invoice-serial-details">
           <summary><i class="fas fa-chevron-down"></i> Xem danh sách ${fn:length(serialList)} Serial</summary>
           <div class="gz-invoice-serial-list"><c:forEach var="sn" items="${serialList}"><div>S/N: <code><c:out value="${fn:trim(sn)}"/></code></div></c:forEach></div>
          </details>
         </c:otherwise>
        </c:choose>
       </c:if>
      </td>
      <td class="text-center"><c:choose><c:when test="${l.warrantyMonths > 0}">${l.warrantyMonths} tháng</c:when><c:otherwise>Không bảo hành</c:otherwise></c:choose></td>
      <td class="text-end"><fmt:formatNumber value="${l.unitPrice}" type="number" maxFractionDigits="0"/> ₫</td>
      <td class="text-center">${l.quantity}</td>
      <td class="text-end"><fmt:formatNumber value="${l.lineTotal}" type="number" maxFractionDigits="0"/> ₫</td>
     </tr>
    </c:forEach>
   </tbody>
  </table>
 </section>

 <section class="gz-invoice-totals">
  <div><span>Tạm tính</span><strong><fmt:formatNumber value="${order.total}" type="number" maxFractionDigits="0"/> ₫</strong></div>
  <c:if test="${order.memberDiscount > 0}"><div><span>Giảm giá thành viên (3%)</span><strong class="gz-invoice-discount">-<fmt:formatNumber value="${order.memberDiscount}" type="number" maxFractionDigits="0"/> ₫</strong></div></c:if>
  <c:if test="${order.couponDiscount > 0 || not empty order.couponCode}"><div><span>Mã giảm giá <c:if test="${not empty order.couponCode}">(<c:out value="${order.couponCode}"/>)</c:if></span><strong class="gz-invoice-discount">-<fmt:formatNumber value="${order.couponDiscount}" type="number" maxFractionDigits="0"/> ₫</strong></div></c:if>
  <c:if test="${otherDiscount > 0}"><div><span>Ưu đãi khác</span><strong class="gz-invoice-discount">-<fmt:formatNumber value="${otherDiscount}" type="number" maxFractionDigits="0"/> ₫</strong></div></c:if>
  <c:if test="${order.shippingDiscount > 0}"><div><span>Giảm phí vận chuyển</span><strong class="gz-invoice-discount">-<fmt:formatNumber value="${order.shippingDiscount}" type="number" maxFractionDigits="0"/> ₫</strong></div></c:if>
  <div><span>Phí vận chuyển</span><strong><fmt:formatNumber value="${order.fee}" type="number" maxFractionDigits="0"/> ₫</strong></div>
  <div class="gz-invoice-grand"><span>Tổng thanh toán</span><strong><fmt:formatNumber value="${order.finalAmount}" type="number" maxFractionDigits="0"/> ₫</strong></div>
  <div class="gz-invoice-words"><span>Số tiền viết bằng chữ:</span><strong><c:out value="${invoiceAmountWords}"/></strong></div>
 </section>

 <div class="gz-invoice-thanks">Cảm ơn Quý khách đã tin tưởng và mua sắm tại GearZone!</div>
 <c:choose>
  <c:when test="${order.salesChannel == 'STORE'}">
   <section class="gz-invoice-signatures">
    <div><strong>NGƯỜI MUA HÀNG</strong><small>(Ký, ghi rõ họ tên)</small><span></span></div>
    <div><strong>NGƯỜI BÁN HÀNG</strong><small>(Ký, ghi rõ họ tên)</small><span><c:out value="${invoiceCreatedBy}"/></span></div>
   </section>
  </c:when>
  <c:otherwise>
   <div class="gz-invoice-electronic-note">Chứng từ điện tử được tạo tự động bởi hệ thống GearZone — Có giá trị đối chiếu bảo hành theo Serial</div>
  </c:otherwise>
 </c:choose>
 <footer class="gz-invoice-terms">
  <strong>Điều khoản bảo hành:</strong> Sản phẩm được bảo hành theo thời hạn ghi tại từng dòng hàng và điều kiện của GearZone. Thời hạn bảo hành được đối chiếu theo Serial (S/N) in trên hóa đơn. Vui lòng giữ hóa đơn để tra cứu và tiếp nhận bảo hành.
 </footer>
 <div class="gz-invoice-actions"><button type="button" onclick="window.print()" class="btn btn-primary"><i class="fas fa-print me-1"></i>In hóa đơn</button></div>
</main>
<script src="${pageContext.request.contextPath}/views/components/script/ui-enhancements.js?v=3"></script>
</body>
</html>
