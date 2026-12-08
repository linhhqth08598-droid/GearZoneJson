package minhtbth08199.controller;

import fourSome.model.Users;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.Set;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import minhtbth08199.service.BuildCompareService;

/** UC 127: so sánh hiệu năng giữa 2-3 cấu hình đã lưu của người dùng. */
@WebServlet(name = "BuildCompareServlet", urlPatterns = {"/user/compare-builds"})
public class BuildCompareServlet extends HttpServlet {

    private final BuildCompareService service = new BuildCompareService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        HttpSession session = request.getSession();
        String ctx = request.getContextPath();
        Users user = (Users) session.getAttribute("loggedUser");

        Set<Integer> ids = new LinkedHashSet<>();
        String[] raw = request.getParameterValues("id");
        if (raw != null) {
            for (String s : raw) {
                try { ids.add(Integer.parseInt(s.trim())); } catch (NumberFormatException ignored) { }
            }
        }

        // Với khách: chỉ chấp nhận ID cấu hình khách sở hữu qua cookie HMAC hoặc session hiện tại.
        Set<Integer> guestIds = new LinkedHashSet<>();
        if (user == null) {
            guestIds.addAll(fourSome.util.GuestData.signedIds(request, fourSome.util.GuestData.BUILDS));
            Object fromSession = session.getAttribute("guestBuildIds");
            if (fromSession instanceof java.util.Collection<?>) {
                for (Object value : (java.util.Collection<?>) fromSession) {
                    if (value instanceof Integer) guestIds.add((Integer) value);
                }
            }
            if (!guestIds.containsAll(ids)) {
                response.sendError(HttpServletResponse.SC_FORBIDDEN, "Cấu hình khách không hợp lệ.");
                return;
            }
        }

        // Truy cập trực tiếp từ menu: hiển thị danh sách để người dùng chọn 2-3 cấu hình.
        // Không gọi compare() với danh sách rỗng rồi đẩy nhầm về Saved Builds.
        if (ids.isEmpty()) {
            if (user == null) {
                request.setAttribute("buildHistoryList",
                        new linhhqth08598.dao.GuestDataDAO().buildHistory(new ArrayList<>(guestIds)));
                request.setAttribute("guestMode", true);
            } else {
                request.setAttribute("buildHistoryList",
                        new linhhqth08598.dao.UserWishlistsDAO().getPcBuildHistory(user.getUserId()));
            }
            request.setAttribute("compareMode", true);
            request.getRequestDispatcher("/views/minhtbth08199/user/saved_builds.jsp").forward(request, response);
            return;
        }

        try {
            minhtbth08199.service.BuildCompareService.Result result = user == null
                    ? service.compareGuest(new ArrayList<>(ids))
                    : service.compare(user.getUserId(), new ArrayList<>(ids));
            request.setAttribute("cmp", result);
            request.getRequestDispatcher("/views/minhtbth08199/user/compare_builds.jsp").forward(request, response);
        } catch (IllegalArgumentException e) {
            request.setAttribute("error", e.getMessage());
            if (user == null) {
                request.setAttribute("buildHistoryList",
                        new linhhqth08598.dao.GuestDataDAO().buildHistory(new ArrayList<>(guestIds)));
                request.setAttribute("guestMode", true);
            } else {
                request.setAttribute("buildHistoryList",
                        new linhhqth08598.dao.UserWishlistsDAO().getPcBuildHistory(user.getUserId()));
            }
            request.getRequestDispatcher("/views/minhtbth08199/user/saved_builds.jsp").forward(request, response);
        }
    }
}
