package fourSome.util;

import dungntth08581.service.OrderService;
import jakarta.servlet.http.HttpServletRequest;
import linhhqth08598.dao.SiteContactInfoDAO;
import fourSome.model.SiteContactInfo;

/** Chuẩn bị thông tin pháp nhân, số tiền bằng chữ và dữ liệu chung cho hóa đơn Admin/User. */
public final class InvoiceViewSupport {
    private InvoiceViewSupport() {}

    public static void populate(HttpServletRequest request, OrderService.OrderRow order) {
        request.setAttribute("invoiceTaxCode", "0109876543");
        request.setAttribute("invoiceCompanyName", "Công Ty TNHH GearZone");
        request.setAttribute("invoiceCompanyAddress", "Số 13 Phan Tây Nhạc, Phường Xuân Phương, TP. Hà Nội");
        SiteContactInfo contact = new SiteContactInfoDAO().getActiveInfo();
        request.setAttribute("invoiceHotline", contact == null || contact.getHotline() == null || contact.getHotline().isBlank() ? "0333 588 329" : contact.getHotline());
        request.setAttribute("invoiceWebsite", "");
        request.setAttribute("invoiceEmail", "admin@gearzone.linhhq.io.vn");
        request.setAttribute("invoiceAmountWords", VietnameseNumberWords.toWords(order == null ? 0 : order.getFinalAmount()));
        request.setAttribute("invoiceNumber", order == null ? "" : order.getOrderCode());
        request.setAttribute("invoiceChannel", order != null && "STORE".equalsIgnoreCase(order.getSalesChannel()) ? "Tại cửa hàng (IN_STORE)" : "Bán Online (ONLINE)");
        request.setAttribute("invoiceCreatedBy", order == null || order.getCreatedByName() == null || order.getCreatedByName().isBlank()
                ? "Hệ thống GearZone" : order.getCreatedByName());
    }
}
