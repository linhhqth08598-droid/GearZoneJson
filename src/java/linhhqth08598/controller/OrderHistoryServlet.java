package linhhqth08598.controller;

import fourSome.util.Constants;
import fourSome.util.PaginationUtil;
import fourSome.model.Users;
import fourSome.model.OrderHistoryItem;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import fourSome.util.JsonTableAccess;
import linhhqth08598.dao.GuestDataDAO;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@WebServlet(name = "OrderHistoryServlet", urlPatterns = {"/user/order-history"})
public class OrderHistoryServlet extends HttpServlet {

    private final GuestDataDAO orderHistoryDao = new GuestDataDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        HttpSession session = request.getSession();
        Users user = (Users) session.getAttribute("loggedUser");

        // Khách chưa đăng nhập: chỉ thấy các đơn do chính trình duyệt này đã đặt (mã đơn lưu trong cookie GZ_GUEST_ORD, có chữ ký)
        List<OrderHistoryItem> history;
        if (user == null) {
            java.util.Set<Integer> ids = new java.util.LinkedHashSet<>(fourSome.util.GuestData.signedIds(request, fourSome.util.GuestData.ORDERS));
            Object fromSession = session.getAttribute("guestOrderIds");
            if (fromSession instanceof java.util.Collection) {
                for (Object o : (java.util.Collection<?>) fromSession) if (o instanceof Integer) ids.add((Integer) o);
            }
            history = new linhhqth08598.dao.GuestDataDAO().orderHistory(new java.util.ArrayList<>(ids));
            request.setAttribute("guestMode", true);
        } else {
            java.util.List<Integer> ownedOrderIds = new java.util.ArrayList<>();
            try {
                for (JsonElement e : JsonTableAccess.rows("orders")) {
                    JsonObject order = e.getAsJsonObject();
                    if (order.has("user_id") && !order.get("user_id").isJsonNull()
                            && order.get("user_id").getAsInt() == user.getUserId()) {
                        ownedOrderIds.add(order.get("order_id").getAsInt());
                    }
                }
                history = orderHistoryDao.orderHistory(ownedOrderIds);
            } catch (Exception ex) {
                ex.printStackTrace();
                history = new ArrayList<>();
            }
        }
        String q = request.getParameter("q") == null ? "" : request.getParameter("q").trim();
        String qLower = q.toLowerCase();
        String status = request.getParameter("status") == null ? "" : request.getParameter("status").trim().toUpperCase();
        if (!status.matches("PENDING|PENDING_PAYMENT|PENDING_OTP|CONFIRMED|PROCESSING|SHIPPING|DELIVERED|COMPLETED|CANCELLED|RETURNED")) {
            status = "";
        }
        String fromDateStr = request.getParameter("fromDate") == null ? "" : request.getParameter("fromDate").trim();
        String toDateStr = request.getParameter("toDate") == null ? "" : request.getParameter("toDate").trim();
        java.sql.Timestamp fromTs = null;
        java.sql.Timestamp toTs = null;
        try {
            if (fromDateStr.matches("\\d{4}-\\d{2}-\\d{2}")) {
                fromTs = java.sql.Timestamp.valueOf(LocalDate.parse(fromDateStr).atStartOfDay());
            } else {
                fromDateStr = "";
            }
        } catch (Exception ignored) {
            fromDateStr = "";
        }
        try {
            if (toDateStr.matches("\\d{4}-\\d{2}-\\d{2}")) {
                toTs = java.sql.Timestamp.valueOf(LocalDate.parse(toDateStr).atTime(23, 59, 59, 999_000_000));
            } else {
                toDateStr = "";
            }
        } catch (Exception ignored) {
            toDateStr = "";
        }
        int categoryId = 0;
        try {
            if (request.getParameter("categoryId") != null && !request.getParameter("categoryId").trim().isEmpty()) {
                categoryId = Math.max(0, Integer.parseInt(request.getParameter("categoryId").trim()));
            }
        } catch (NumberFormatException ignored) {
            categoryId = 0;
        }
        int brandId = 0;
        try {
            if (request.getParameter("brandId") != null && !request.getParameter("brandId").trim().isEmpty()) {
                brandId = Math.max(0, Integer.parseInt(request.getParameter("brandId").trim()));
            }
        } catch (NumberFormatException ignored) {
            brandId = 0;
        }

        java.util.Map<Integer, String> categoryMap = new java.util.LinkedHashMap<>();
        java.util.Map<Integer, String> brandMap = new java.util.LinkedHashMap<>();
        for (OrderHistoryItem it : history) {
            if (it.getCategoryId() > 0 && it.getCategoryName() != null && !it.getCategoryName().trim().isEmpty()) {
                categoryMap.putIfAbsent(it.getCategoryId(), it.getCategoryName().trim());
            }
            if (it.getBrandId() > 0 && it.getBrandName() != null && !it.getBrandName().trim().isEmpty()) {
                brandMap.putIfAbsent(it.getBrandId(), it.getBrandName().trim());
            }
        }

        // Gộp các dòng sản phẩm cùng một đơn vào một nhóm (giữ thứ tự mới nhất trước)
        java.util.Map<Integer, List<OrderHistoryItem>> grouped = new java.util.LinkedHashMap<>();
        for (OrderHistoryItem it : history) {
            grouped.computeIfAbsent(it.getOrderId(), k -> new java.util.ArrayList<>()).add(it);
        }
        List<List<OrderHistoryItem>> orders = new ArrayList<>();
        for (List<OrderHistoryItem> grp : grouped.values()) {
            OrderHistoryItem first = grp.get(0);
            if (!status.isEmpty()) {
                String st = first.getOrderStatus();
                if (st == null || !status.equalsIgnoreCase(st.trim())) {
                    continue;
                }
            }
            if (fromTs != null || toTs != null) {
                java.util.Date od = first.getOrderDate();
                if (od == null) {
                    continue;
                }
                long t = od.getTime();
                if (fromTs != null && t < fromTs.getTime()) {
                    continue;
                }
                if (toTs != null && t > toTs.getTime()) {
                    continue;
                }
            }
            boolean match = true;
            if (categoryId > 0 || brandId > 0 || !qLower.isEmpty()) {
                match = false;
                for (OrderHistoryItem it : grp) {
                    if (categoryId > 0 && it.getCategoryId() != categoryId) {
                        continue;
                    }
                    if (brandId > 0 && it.getBrandId() != brandId) {
                        continue;
                    }
                    if (!qLower.isEmpty()) {
                        String hay = ((it.getOrderCode() == null ? "" : it.getOrderCode()) + " "
                                + (it.getPartName() == null ? "" : it.getPartName()) + " "
                                + (it.getCategoryName() == null ? "" : it.getCategoryName()) + " "
                                + (it.getBrandName() == null ? "" : it.getBrandName()) + " "
                                + (it.getSerialNumber() == null ? "" : it.getSerialNumber()) + " "
                                + (it.getOrderStatus() == null ? "" : it.getOrderStatus())).toLowerCase();
                        if (!hay.contains(qLower)) {
                            continue;
                        }
                    }
                    match = true;
                    break;
                }
            }
            if (match) {
                orders.add(grp);
            }
        }
        request.setAttribute("q", q);
        request.setAttribute("statusFilter", status);
        request.setAttribute("fromDate", fromDateStr);
        request.setAttribute("toDate", toDateStr);
        request.setAttribute("categoryIdFilter", categoryId);
        request.setAttribute("brandIdFilter", brandId);
        request.setAttribute("categoryOptions", categoryMap);
        request.setAttribute("brandOptions", brandMap);
        PaginationUtil page = new PaginationUtil(request.getParameter("page"), Constants.DEFAULT_PAGE_SIZE, orders.size());
        orders = page.slice(orders);
        StringBuilder pageUrl = new StringBuilder("/user/order-history?");
        if (!q.isEmpty()) {
            pageUrl.append("q=").append(java.net.URLEncoder.encode(q, java.nio.charset.StandardCharsets.UTF_8)).append('&');
        }
        if (!status.isEmpty()) {
            pageUrl.append("status=").append(java.net.URLEncoder.encode(status, java.nio.charset.StandardCharsets.UTF_8)).append('&');
        }
        if (!fromDateStr.isEmpty()) {
            pageUrl.append("fromDate=").append(java.net.URLEncoder.encode(fromDateStr, java.nio.charset.StandardCharsets.UTF_8)).append('&');
        }
        if (!toDateStr.isEmpty()) {
            pageUrl.append("toDate=").append(java.net.URLEncoder.encode(toDateStr, java.nio.charset.StandardCharsets.UTF_8)).append('&');
        }
        if (categoryId > 0) {
            pageUrl.append("categoryId=").append(categoryId).append('&');
        }
        if (brandId > 0) {
            pageUrl.append("brandId=").append(brandId).append('&');
        }
        String finalPageUrl = pageUrl.length() > 19
                ? pageUrl.substring(0, pageUrl.length() - 1)
                : "/user/order-history";
        request.setAttribute("pageUrl", finalPageUrl);
        request.setAttribute("pagination", page);
        request.setAttribute("historyList", orders);

        request.getRequestDispatcher("/views/linhhqth08598/user/order_history.jsp").forward(request, response);
    }
}