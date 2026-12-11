package dungntth08581.controller;

import dungntth08581.service.WarrantyService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.HashMap;
import java.util.List;

@WebServlet(name = "PublicWarrantyServlet", urlPatterns = {"/warranty-lookup"})
public class PublicWarrantyServlet extends HttpServlet {

    private final WarrantyService warrantyService = new WarrantyService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        fourSome.model.Users loggedUser = (fourSome.model.Users) req.getSession().getAttribute("loggedUser");
        if (loggedUser != null && loggedUser.getUserId() != null) {
            req.setAttribute("ownedSerialSuggestions", warrantyService.getUserSerialSuggestions(loggedUser.getUserId()));
        }
        String keyword = req.getParameter("keyword");
        if (keyword != null && !keyword.trim().isEmpty()) {
            if (keyword.trim().toUpperCase(java.util.Locale.ROOT).startsWith("EW-")) {
                req.setAttribute("lookupError", "Vui lòng nhập Số Serial (S/N) hoặc Mã sản phẩm (SKU), không nhập mã phiếu bảo hành.");
                req.setAttribute("keyword", keyword.trim());
                req.setAttribute("searched", false);
            } else {
            List<HashMap<String, Object>> results = warrantyService.lookupPublicWarranty(keyword.trim());
            req.setAttribute("keyword", keyword.trim());
            if (results.isEmpty()) {
                String[] serialInfo = new khanhnb08894.dao.PartSerialsDAO().findInfo(keyword.trim());
                if (serialInfo != null && "SOLD".equalsIgnoreCase(serialInfo[1])
                        && warrantyService.ensureWarrantyForSoldSerial(keyword.trim())) {
                    results = warrantyService.lookupPublicWarranty(keyword.trim());
                }
                if (results.isEmpty()) {
                    req.setAttribute("serialInfo", serialInfo);
                    req.setAttribute("partPolicy", warrantyService.lookupPartPolicy(keyword.trim()));
                }
            }
            req.setAttribute("results", results);
            req.setAttribute("searched", true);
            }
        }
        req.getRequestDispatcher("/views/dungntth08581/support/warranty.jsp").forward(req, resp);
    }
}
