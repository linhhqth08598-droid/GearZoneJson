package fourSome.controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

@WebServlet(name = "RouteAliasServlet", urlPatterns = {"/login", "/register", "/user/saved-builds", "/user/current-pc"})
public class RouteAliasServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        String path = request.getServletPath();
        String ctx = request.getContextPath();
        if ("/login".equals(path)) {
            response.sendRedirect(ctx + "/auth?action=login");
            return;
        }
        if ("/register".equals(path)) {
            response.sendRedirect(ctx + "/auth?action=register");
            return;
        }
        if ("/user/saved-builds".equals(path)) {
            fourSome.model.Users user = (fourSome.model.Users) request.getSession().getAttribute("loggedUser");
            if (user != null) {
                request.setAttribute("buildHistoryList",
                        new linhhqth08598.dao.UserWishlistsDAO().getPcBuildHistory(user.getUserId()));
            } else {
                // Khách chỉ được xem các cấu hình chưa gắn tài khoản có ID nằm trong cookie HMAC đã ký.
                java.util.Set<Integer> guestIds = new java.util.LinkedHashSet<>(
                        fourSome.util.GuestData.signedIds(request, fourSome.util.GuestData.BUILDS));
                Object fromSession = request.getSession().getAttribute("guestBuildIds");
                if (fromSession instanceof java.util.Collection<?>) {
                    for (Object value : (java.util.Collection<?>) fromSession) {
                        if (value instanceof Integer) guestIds.add((Integer) value);
                    }
                }
                request.setAttribute("buildHistoryList",
                        new linhhqth08598.dao.GuestDataDAO().buildHistory(new java.util.ArrayList<>(guestIds)));
                request.setAttribute("guestMode", true);
            }
            request.getRequestDispatcher("/views/minhtbth08199/user/saved_builds.jsp").forward(request, response);
            return;
        }
        if ("/user/current-pc".equals(path)) {
            request.getRequestDispatcher("/views/minhtbth08199/user/current_pc.jsp").forward(request, response);
        }
    }
}
