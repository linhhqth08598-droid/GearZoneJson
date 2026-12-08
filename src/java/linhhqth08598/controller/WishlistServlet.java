package linhhqth08598.controller;

import fourSome.model.Users;
import fourSome.model.UserWishlists;
import fourSome.util.GuestData;
import linhhqth08598.dao.GuestDataDAO;
import linhhqth08598.service.WishlistService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.util.List;

/** Yêu thích. Khách chưa đăng nhập lưu tạm trong cookie GZ_GUEST_WISH, đăng nhập thì tự gộp vào tài khoản. */
@WebServlet(name = "WishlistServlet", urlPatterns = {"/user/wishlist"})
public class WishlistServlet extends HttpServlet {

    private WishlistService wishlistService = new WishlistService();
    private GuestDataDAO guestDao = new GuestDataDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        HttpSession session = request.getSession();
        Users user = (Users) session.getAttribute("loggedUser");

        List<UserWishlists> list = (user == null)
                ? guestDao.wishlist(GuestData.ids(request, GuestData.WISH))
                : wishlistService.getWishlist(user.getUserId());
        request.setAttribute("wishlist", list);
        request.setAttribute("guestMode", user == null);
        request.getRequestDispatcher("/views/linhhqth08598/user/wishlist.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        response.setContentType("application/json; charset=UTF-8"); // Trả về JSON

        HttpSession session = request.getSession();
        Users user = (Users) session.getAttribute("loggedUser");

        String action = request.getParameter("action");
        String partIdStr = request.getParameter("partId");

        if (action != null && partIdStr != null) {
            try {
                int partId = Integer.parseInt(partIdStr);
                String error = null;
                boolean isWishlisted = false;

                if (user == null) {
                    List<Integer> ids = GuestData.ids(request, GuestData.WISH);
                    boolean has = ids.contains(partId);
                    boolean wantAdd = "add".equals(action) || ("toggle".equals(action) && !has);
                    boolean wantRemove = "remove".equals(action) || ("toggle".equals(action) && has);
                    if (wantAdd) {
                        if (!guestDao.partExists(partId)) {
                            response.getWriter().write("{\"success\": false, \"message\": \"Sản phẩm không tồn tại\"}");
                            return;
                        }
                        if (!has) {
                            if (ids.size() >= GuestData.MAX_WISH) ids.remove(0);
                            ids.add(partId);
                        }
                        isWishlisted = true;
                    } else if (wantRemove) {
                        ids.remove(Integer.valueOf(partId));
                    }
                    GuestData.saveIds(request, response, GuestData.WISH, ids, GuestData.MAX_WISH);
                } else if ("add".equals(action)) {
                    error = wishlistService.addWishlist(user.getUserId(), partId);
                    isWishlisted = true;
                } else if ("remove".equals(action)) {
                    error = wishlistService.removeWishlist(user.getUserId(), partId);
                    isWishlisted = false;
                } else if ("toggle".equals(action)) {
                    // Xử lý toggle (dành cho AJAX)
                    boolean exists = wishlistService.checkExists(user.getUserId(), partId);
                    if (exists) {
                        wishlistService.removeWishlist(user.getUserId(), partId);
                        isWishlisted = false;
                    } else {
                        wishlistService.addWishlist(user.getUserId(), partId);
                        isWishlisted = true;
                    }
                }

                if (error != null) {
                    response.getWriter().write("{\"success\": false, \"message\": \"" + error + "\"}");
                } else {
                    response.getWriter().write("{\"success\": true, \"isWishlisted\": " + isWishlisted + "}");
                }
            } catch (NumberFormatException e) {
                response.getWriter().write("{\"success\": false, \"message\": \"Mã sản phẩm không hợp lệ\"}");
            }
        } else {
            response.getWriter().write("{\"success\": false, \"message\": \"Thiếu tham số\"}");
        }
    }
}
