package dungntth08581.controller;

import dungntth08581.service.CartService;
import fourSome.model.Users;

import java.io.IOException;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

/** Giỏ hàng (bản gọn): xem, đổi số lượng, xóa dòng. Thanh toán (checkout) do Dũng làm tiếp. */
@WebServlet(name = "CartServlet", urlPatterns = {"/cart"})
public class CartServlet extends HttpServlet {

    private final CartService service = new CartService();

    private Users requireLogin(HttpServletRequest req, HttpServletResponse res) throws IOException {
        HttpSession session = req.getSession();
        Users user = (Users) session.getAttribute("loggedUser");
        if (user == null) {
            session.setAttribute("redirectAfterLogin", req.getRequestURI());
            res.sendRedirect(req.getContextPath() + "/auth?action=login");
        }
        return user;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        HttpSession session = request.getSession();
        Users user = (Users) session.getAttribute("loggedUser");
        if (user == null) {
            service.getGuestCartMap(request, session, false);
        }
        java.util.List<CartService.CartLine> lines = (user != null)
                ? service.getCart(user.getUserId())
                : service.getGuestCart(session);

        java.util.List<Integer> selectedIds = CartService.parsePartIdSelection(request.getParameter("selectedPartIds"));
        if (selectedIds == null) {
            Object saved = session.getAttribute("cartSelectedPartIds");
            if (saved instanceof java.util.List) {
                @SuppressWarnings("unchecked")
                java.util.List<Integer> list = (java.util.List<Integer>) saved;
                selectedIds = list;
            }
        }
        java.util.Set<Integer> validPartIds = new java.util.HashSet<>();
        for (CartService.CartLine l : lines) {
            validPartIds.add(l.getPartId());
        }
        java.util.List<Integer> effectiveSelected = new java.util.ArrayList<>();
        if (selectedIds == null) {
            for (CartService.CartLine l : lines) {
                effectiveSelected.add(l.getPartId());
            }
        } else {
            for (Integer id : selectedIds) {
                if (validPartIds.contains(id)) {
                    effectiveSelected.add(id);
                }
            }
        }
        session.setAttribute("cartSelectedPartIds", effectiveSelected);

        java.util.List<CartService.CartLine> selectedLines = service.filterLinesByPartIds(lines, effectiveSelected);
        double total = 0;
        for (CartService.CartLine l : selectedLines) total += l.getLineTotal();
        session.setAttribute("cartCount", lines.size());
        request.setAttribute("cartLines", lines);
        request.setAttribute("selectedPartIds", effectiveSelected);
        request.setAttribute("selectedCount", selectedLines.size());
        request.setAttribute("cartTotal", total);
        request.setAttribute("compat", service.checkCompatibilityForLines(selectedLines));   // UC 219
        request.getRequestDispatcher("/views/dungntth08581/checkout/cart.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        Users user = (Users) request.getSession().getAttribute("loggedUser");
        HttpSession session = request.getSession();
        if ("add".equals(request.getParameter("action"))) {
            try {
                int partId = Integer.parseInt(request.getParameter("partId"));
                String q = request.getParameter("quantity");
                int qty = (q == null || q.isEmpty()) ? 1 : Integer.parseInt(q);
                boolean isBuyNow = "1".equals(request.getParameter("buyNow"));
                if (isBuyNow) {
                    String err = (user != null)
                            ? service.prepareBuyNow(user.getUserId(), partId, qty)
                            : service.prepareGuestBuyNow(partId, qty);
                    if (err == null) {
                        session.setAttribute("buyNowPartId", partId);
                        session.setAttribute("buyNowQty", qty);
                        response.sendRedirect(request.getContextPath() + "/checkout?buyNow=1");
                    } else {
                        session.setAttribute("error", err);
                        String back = request.getHeader("Referer");
                        String target = request.getContextPath() + "/product";
                        if (back != null) {
                            int i = back.indexOf(request.getContextPath() + "/");
                            if (i >= 0 && back.startsWith("http") && !back.contains("/cart")) target = back.substring(i);
                        }
                        response.sendRedirect(target);
                    }
                    return;
                }
                String err = (user != null)
                        ? service.addPart(user.getUserId(), partId, qty)
                        : service.addGuestPart(session, partId, qty);
                if (err == null) {
                    if (user == null) {
                        service.writeGuestCartToCookie(request, response, service.getGuestCartMap(session, false));
                    }
                    int cnt = (user != null) ? service.countLines(user.getUserId()) : service.getGuestCart(session).size();
                    session.setAttribute("cartCount", cnt);
                    session.setAttribute("message", "Đã thêm vào giỏ hàng.");
                    session.setAttribute("cartToastMessage", "Đã thêm sản phẩm vào giỏ hàng.");
                    session.setAttribute("cartToastType", "success");
                } else {
                    session.setAttribute("error", err);
                    session.setAttribute("cartToastMessage", err);
                    session.setAttribute("cartToastType", "danger");
                }
            } catch (NumberFormatException e) {
                session.setAttribute("error", "Dữ liệu không hợp lệ!");
                session.setAttribute("cartToastMessage", "Dữ liệu sản phẩm không hợp lệ.");
                session.setAttribute("cartToastType", "danger");
            }
            // Ở lại trang đang xem (danh sách / chi tiết / trang chủ) khi thêm vào giỏ
            String ctx = request.getContextPath();
            String back = request.getHeader("Referer");
            String target = ctx + "/product";
            if (back != null) {
                int i = back.indexOf(ctx + "/");
                if (i >= 0 && back.startsWith("http") && !back.contains("/cart")) target = back.substring(i);
            }
            response.sendRedirect(target);
            return;
        }
        try {
            if ("select".equals(request.getParameter("action"))) {
                java.util.List<Integer> parsed = CartService.parsePartIdSelection(request.getParameter("selectedPartIds"));
                java.util.List<CartService.CartLine> currentLines = (user != null)
                        ? service.getCart(user.getUserId())
                        : service.getGuestCart(session);
                java.util.Set<Integer> validIds = new java.util.HashSet<>();
                for (CartService.CartLine l : currentLines) validIds.add(l.getPartId());
                java.util.List<Integer> validSelected = new java.util.ArrayList<>();
                if (parsed != null) {
                    for (Integer id : parsed) {
                        if (validIds.contains(id)) validSelected.add(id);
                    }
                }
                session.setAttribute("cartSelectedPartIds", validSelected);
                java.util.List<CartService.CartLine> chosenLines = service.filterLinesByPartIds(currentLines, validSelected);
                double selTotal = 0;
                for (CartService.CartLine l : chosenLines) selTotal += l.getLineTotal();
                if ("1".equals(request.getParameter("ajax"))) {
                    fourSome.model.CompatibilityResult compat = service.checkCompatibilityForLines(chosenLines);
                    response.setContentType("application/json;charset=UTF-8");
                    response.getWriter().write("{\"success\":true,\"selectedCount\":" + chosenLines.size()
                            + ",\"total\":" + (long) selTotal
                            + ",\"errors\":" + jsonStringArray(compat.getErrors())
                            + ",\"warnings\":" + jsonStringArray(compat.getWarnings()) + "}");
                    return;
                }
            } else if ("checkoutSelected".equals(request.getParameter("action"))) {
                java.util.List<Integer> parsed = CartService.parsePartIdSelection(request.getParameter("selectedPartIds"));
                java.util.List<CartService.CartLine> currentLines = (user != null)
                        ? service.getCart(user.getUserId())
                        : service.getGuestCart(session);
                java.util.Set<Integer> validIds = new java.util.HashSet<>();
                for (CartService.CartLine l : currentLines) validIds.add(l.getPartId());
                java.util.List<Integer> validSelected = new java.util.ArrayList<>();
                if (parsed != null) {
                    for (Integer id : parsed) {
                        if (validIds.contains(id)) validSelected.add(id);
                    }
                }
                if (validSelected.isEmpty()) {
                    session.setAttribute("cartSelectedPartIds", validSelected);
                    session.setAttribute("error", "Vui lòng chọn ít nhất một sản phẩm trong giỏ hàng để đặt hàng!");
                    response.sendRedirect(request.getContextPath() + "/cart");
                    return;
                }
                session.setAttribute("cartSelectedPartIds", validSelected);
                StringBuilder joined = new StringBuilder();
                for (int i = 0; i < validSelected.size(); i++) {
                    if (i > 0) joined.append(",");
                    joined.append(validSelected.get(i));
                }
                response.sendRedirect(request.getContextPath() + "/checkout?selectedPartIds=" + joined);
                return;
            } else if ("remove".equals(request.getParameter("action"))) {
                if (user != null) {
                    int cartId = Integer.parseInt(request.getParameter("cartId"));
                    service.remove(user.getUserId(), cartId);
                } else {
                    int partId = Integer.parseInt(request.getParameter("partId"));
                    service.removeGuestPart(session, partId);
                    service.writeGuestCartToCookie(request, response, service.getGuestCartMap(session, false));
                }
                session.setAttribute("message", "Đã xóa khỏi giỏ hàng.");
            } else if ("update".equals(request.getParameter("action"))) {
                int reqQty = Integer.parseInt(request.getParameter("quantity"));
                int itemId = Integer.parseInt(request.getParameter(user != null ? "cartId" : "partId"));
                boolean ok = (user != null)
                        ? service.updateQuantity(user.getUserId(), itemId, reqQty)
                        : service.updateGuestQuantity(session, itemId, reqQty);
                if (user == null && ok) {
                    service.writeGuestCartToCookie(request, response, service.getGuestCartMap(session, false));
                }
                if ("1".equals(request.getParameter("ajax"))) {
                    double total = 0, selectedTotal = 0, lineTotal = 0; boolean shortage = false; int available = 0; boolean removed = false;
                    java.util.List<CartService.CartLine> currentLines = (user != null)
                            ? service.getCart(user.getUserId())
                            : service.getGuestCart(session);
                    java.util.Set<Integer> selectedSet = new java.util.HashSet<>();
                    Object savedSel = session.getAttribute("cartSelectedPartIds");
                    if (savedSel instanceof java.util.List) {
                        @SuppressWarnings("unchecked")
                        java.util.List<Integer> list = (java.util.List<Integer>) savedSel;
                        selectedSet.addAll(list);
                    } else {
                        for (CartService.CartLine l : currentLines) selectedSet.add(l.getPartId());
                    }
                    for (CartService.CartLine l : currentLines) {
                        total += l.getLineTotal();
                        if (selectedSet.contains(l.getPartId())) {
                            selectedTotal += l.getLineTotal();
                        }
                        int matchId = (user != null) ? l.getCartId() : l.getPartId();
                        if (matchId == itemId) { lineTotal = l.getLineTotal(); shortage = l.isShortage(); available = l.getAvailable(); }
                    }
                    if (ok && reqQty == 0) {
                        removed = true;
                    }
                    session.setAttribute("cartCount", currentLines.size());
                    response.setContentType("application/json;charset=UTF-8");
                    response.getWriter().write("{\"success\":" + ok + ",\"removed\":" + removed
                            + ",\"cartCount\":" + currentLines.size() + ",\"lineTotal\":" + (long) lineTotal
                            + ",\"total\":" + (long) selectedTotal + ",\"allTotal\":" + (long) total
                            + ",\"shortage\":" + shortage + ",\"available\":" + available + "}");
                    return;
                }
                if (!ok && reqQty < 0) {
                    session.setAttribute("error", "Số lượng không được nhỏ hơn 0!");
                }
            }
        } catch (NumberFormatException e) {
            session.setAttribute("error", "Dữ liệu không hợp lệ!");
        }
        response.sendRedirect(request.getContextPath() + "/cart");
    }

    private static String jsonStringArray(java.util.List<String> items) {
        if (items == null || items.isEmpty()) return "[]";
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < items.size(); i++) {
            if (i > 0) sb.append(",");
            String s = items.get(i) == null ? "" : items.get(i);
            sb.append("\"").append(s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\r", "").replace("\n", " ")).append("\"");
        }
        sb.append("]");
        return sb.toString();
    }
}
