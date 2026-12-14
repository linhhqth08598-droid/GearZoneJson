package linhhqth08598.controller;

import fourSome.util.Constants;
import fourSome.util.PaginationUtil;
import fourSome.model.Users;
import fourSome.model.ProductReturns;
import linhhqth08598.service.ReturnService;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.util.List;

/** Admin xử lý đổi trả: approve / reject / receive (nhận hàng hoàn) / refund (hoàn tiền) - UC 290-295. */
@WebServlet(name = "AdminReturnServlet", urlPatterns = {"/admin/returns"})
public class AdminReturnServlet extends HttpServlet {

    private ReturnService returnService = new ReturnService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        List<ProductReturns> returns = returnService.getAllReturnsForAdmin();
        String keyword = val(request.getParameter("keyword")), status = val(request.getParameter("status")), resolution = val(request.getParameter("resolution")), from = val(request.getParameter("from")), to = val(request.getParameter("to"));
        returns.removeIf(r -> { String hay=("#"+r.getReturnId()+" "+safe(r.getOrderCode())+" "+safe(r.getCustomerName())+" "+safe(r.getPartName())+" "+safe(r.getReason())).toLowerCase(java.util.Locale.ROOT); if(!keyword.isEmpty()&&!hay.contains(keyword.toLowerCase(java.util.Locale.ROOT)))return true; if(!status.isEmpty()&&!status.equalsIgnoreCase(safe(r.getStatus())))return true; if(!resolution.isEmpty()&&!resolution.equalsIgnoreCase(safe(r.getRequestedResolution())))return true; String day=r.getCreatedAt()==null?"":new java.text.SimpleDateFormat("yyyy-MM-dd").format(r.getCreatedAt()); return (!from.isEmpty()&&day.compareTo(from)<0)||(!to.isEmpty()&&day.compareTo(to)>0); });
        for (ProductReturns item : returns) {
            item.setMaxRefundAmount(returnService.maxRefundAmount(item.getReturnId()));
        }
        PaginationUtil page = new PaginationUtil(request.getParameter("page"), Constants.ADMIN_PAGE_SIZE, returns.size());
        returns = page.slice(returns);
        request.setAttribute("pagination", page);
        request.setAttribute("paginationUrl", "/admin/returns?keyword="+enc(keyword)+"&status="+enc(status)+"&resolution="+enc(resolution)+"&from="+enc(from)+"&to="+enc(to));
        request.setAttribute("filterKeyword",keyword); request.setAttribute("filterStatus",status); request.setAttribute("filterResolution",resolution); request.setAttribute("filterFrom",from); request.setAttribute("filterTo",to);
        request.setAttribute("returnsList", returns);
        request.getRequestDispatcher("/views/linhhqth08598/admin/returns.jsp").forward(request, response);
    }

    private static String val(String s){return s==null?"":s.trim();}
    private static String safe(Object o){return o==null?"":String.valueOf(o);}
    private static String enc(String s){return java.net.URLEncoder.encode(s,java.nio.charset.StandardCharsets.UTF_8);}

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        HttpSession session = request.getSession();
        Users adminUser = (Users) session.getAttribute("loggedUser");
        if (adminUser == null) {
            response.sendRedirect(request.getContextPath() + "/auth?action=login");
            return;
        }

        try {
            int returnId = Integer.parseInt(request.getParameter("returnId"));
            String action = request.getParameter("action");
            String error;
            String ok;

            if ("receive".equals(action)) {
                String preset = request.getParameter("conditionPreset");
                String custom = request.getParameter("conditionCustom");
                String condition = custom == null || custom.trim().isEmpty()
                        ? preset : ("OTHER".equals(preset) ? custom.trim() : preset + " — " + custom.trim());
                if ("OTHER".equals(preset) && (custom == null || custom.trim().isEmpty()))
                    throw new IllegalArgumentException("Vui lòng nhập tình trạng hàng khi chọn Khác.");
                boolean restock = linhhqth08598.dao.ProductReturnsDAO.isSealedIntactCondition(condition);
                error = returnService.receiveReturnedItem(returnId, condition, restock, adminUser);
                ok = restock
                        ? "Đã ghi nhận hàng còn nguyên seal và tự động đưa Serial về IN_STOCK."
                        : "Đã ghi nhận hàng không còn nguyên trạng; Serial chuyển sang Hỏng/Lỗi (DAMAGED).";
            } else if ("exchange".equals(action)) {
                error = returnService.processExchange(returnId, adminUser);
                ok = "Đã xuất linh kiện thay thế cùng mã hàng thành công!";
            } else if ("refund".equals(action)) {
                double amount = Double.parseDouble(request.getParameter("amount"));
                error = returnService.processRefund(returnId, amount, request.getParameter("method"),
                        request.getParameter("txCode"), adminUser);
                ok = "Đã ghi nhận hoàn tiền thành công!";
            } else if ("approve".equals(action) || "reject".equals(action)) {
                String status = "approve".equals(action) ? "APPROVED" : "REJECTED";
                error = returnService.processReturnRequest(returnId, status, request.getParameter("reason"), adminUser);
                ok = "Xử lý yêu cầu đổi trả thành công!";
            } else {
                error = "Thao tác không hợp lệ!";
                ok = null;
            }

            if (error == null) {
                session.setAttribute("message", ok);
            } else {
                session.setAttribute("error", error);
            }
        } catch (IllegalArgumentException e) {
            session.setAttribute("error", e.getMessage() == null ? "Dữ liệu không hợp lệ!" : e.getMessage());
        }

        response.sendRedirect(request.getContextPath() + "/admin/returns");
    }
}
