package linhhqth08598.controller;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import fourSome.util.Constants;
import fourSome.util.PaginationUtil;
import fourSome.model.PartReviews;
import fourSome.model.Users;
import fourSome.util.JsonTableAccess;
import linhhqth08598.dao.PartReviewsDAO;
import linhhqth08598.service.AuditLogService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.util.*;

@WebServlet(name = "AdminReviewServlet", urlPatterns = {"/admin/reviews"})
public class AdminReviewServlet extends HttpServlet {
    private final PartReviewsDAO reviewDAO = new PartReviewsDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        String type = request.getParameter("type");
        if (!"assembly".equals(type) && !"build".equals(type)) type = "product";
        request.setAttribute("reviewType", type);
        if ("product".equals(type)) {
            List<PartReviews> reviews = reviewDAO.getAllForAdmin();
            PaginationUtil page = new PaginationUtil(request.getParameter("page"), Constants.ADMIN_PAGE_SIZE, reviews.size());
            request.setAttribute("pagination", page);
            request.setAttribute("reviews", page.slice(reviews));
        } else if ("assembly".equals(type)) {
            request.setAttribute("supplementaryReviews",
                    loadSupplementaryReviews("assembly_orders", "assembly_id", "customer_rating", "customer_feedback", "assembly_type"));
        } else {
            request.setAttribute("supplementaryReviews",
                    loadSupplementaryReviews("pc_builds", "build_id", "review_rating", "review_comment", "build_name"));
        }
        request.getRequestDispatcher("/views/linhhqth08598/admin/reviews.jsp").forward(request, response);
    }

    private List<Map<String, Object>> loadSupplementaryReviews(String table, String idKey,
            String ratingKey, String commentKey, String titleKey) {
        List<Map<String, Object>> out = new ArrayList<>();
        try {
            Map<Integer, String> userNames = new HashMap<>();
            for (JsonElement e : JsonTableAccess.rows("users")) {
                if (!e.isJsonObject()) continue;
                JsonObject u = e.getAsJsonObject();
                int id = number(u, "user_id");
                userNames.put(id, string(u, "full_name"));
            }
            JsonArray rows = JsonTableAccess.rows(table);
            for (JsonElement e : rows) {
                if (!e.isJsonObject()) continue;
                JsonObject o = e.getAsJsonObject();
                if (!o.has(ratingKey) || o.get(ratingKey).isJsonNull()) continue;
                int rating = number(o, ratingKey);
                if (rating <= 0) continue;
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("id", number(o, idKey));
                item.put("title", string(o, titleKey));
                item.put("userName", userNames.getOrDefault(number(o, "user_id"), "Khách hàng"));
                item.put("rating", rating);
                item.put("comment", string(o, commentKey));
                item.put("status", string(o, "status"));
                item.put("createdAt", string(o, "created_at"));
                out.add(item);
            }
            out.sort((a, b) -> Integer.compare((Integer) b.get("id"), (Integer) a.get("id")));
        } catch (Exception e) {
            getServletContext().log("Không tải được đánh giá từ " + table, e);
        }
        return out;
    }

    private static int number(JsonObject o, String key) {
        try { return o.has(key) && !o.get(key).isJsonNull() ? o.get(key).getAsInt() : 0; }
        catch (Exception e) { return 0; }
    }
    private static String string(JsonObject o, String key) {
        try { return o.has(key) && !o.get(key).isJsonNull() ? o.get(key).getAsString() : ""; }
        catch (Exception e) { return ""; }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        String action = request.getParameter("action");
        HttpSession session = request.getSession();
        Users adminUser = (Users) session.getAttribute("loggedUser");
        try {
            if ("toggleStatus".equals(action)) {
                int reviewId = Integer.parseInt(request.getParameter("reviewId"));
                String currentStatus = request.getParameter("status");
                String newStatus = "VISIBLE".equals(currentStatus) ? "HIDDEN" : "VISIBLE";
                if (reviewDAO.updateStatus(reviewId, newStatus)) {
                    session.setAttribute("message", "Đã cập nhật trạng thái đánh giá!");
                    if (adminUser != null) {
                        AuditLogService log = new AuditLogService();
                        String logAction = "VISIBLE".equals(newStatus) ? "SHOW_REVIEW" : "HIDE_REVIEW";
                        log.logAction(adminUser.getUserId(), logAction, "part_reviews", reviewId,
                                "Admin đã " + ("VISIBLE".equals(newStatus) ? "hiển thị" : "ẩn") + " đánh giá ID: " + reviewId);
                    }
                } else session.setAttribute("error", "Lỗi khi cập nhật trạng thái!");
            }
        } catch (Exception e) {
            e.printStackTrace();
            session.setAttribute("error", "Dữ liệu không hợp lệ!");
        }
        response.sendRedirect(request.getContextPath() + "/admin/reviews?type=product");
    }
}