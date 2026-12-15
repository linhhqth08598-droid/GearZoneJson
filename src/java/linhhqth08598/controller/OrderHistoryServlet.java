package linhhqth08598.controller;

import fourSome.util.Constants;
import fourSome.util.PaginationUtil;
import fourSome.model.Users;
import fourSome.model.OrderHistoryItem;
import fourSome.model.ProductSeries;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import fourSome.util.JsonTableAccess;
import linhhqth08598.dao.GuestDataDAO;
import khanhnb08894.dao.ProductSeriesDAO;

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

    private static String normalizedId(JsonObject row, String key) {
        if (row == null || !row.has(key) || row.get(key).isJsonNull()) return "";
        try { String value=row.get(key).getAsString().trim(); return value.isEmpty()?"":String.valueOf(Long.parseLong(value)); }
        catch (Exception ignored) { return ""; }
    }
    private static String jsonText(JsonObject row, String key) {
        if (row == null || !row.has(key) || row.get(key).isJsonNull()) return "";
        try { return row.get(key).getAsString().trim(); } catch (Exception ignored) { return ""; }
    }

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

        // Use the exact catalog source used by /admin/catalog?type=brand.
        java.util.List<java.util.Map<String, Object>> seriesOptions = new java.util.ArrayList<>();
        java.util.Map<Integer, String> activeSeriesNames = new java.util.LinkedHashMap<>();
        java.util.Map<Integer, Integer> activeSeriesBrands = new java.util.LinkedHashMap<>();
        java.util.Map<Integer, String> anySeriesNames = new java.util.LinkedHashMap<>();
        java.util.Map<Integer, Integer> purchasedPartSeries = new java.util.HashMap<>();
        java.util.Set<String> seriesOptionKeys = new java.util.HashSet<>();
        try {
            for (ProductSeries item : new ProductSeriesDAO().getAll()) {
                if (item == null || item.getSeriesId() == null || item.getBrandId() == null
                        || item.getSeriesName() == null || item.getSeriesName().trim().isEmpty()) continue;
                int sid = item.getSeriesId().intValue(), bid = item.getBrandId().intValue();
                anySeriesNames.put(sid, item.getSeriesName().trim());
                if ("ACTIVE".equalsIgnoreCase(item.getStatus())) {
                    activeSeriesNames.put(sid, item.getSeriesName().trim());
                    activeSeriesBrands.put(sid, bid);
                }
            }
            for (JsonElement element : JsonTableAccess.rows("parts")) {
                if (element == null || !element.isJsonObject()) continue;
                JsonObject row = element.getAsJsonObject();
                String pid = normalizedId(row, "part_id"), sid = normalizedId(row, "series_id");
                if (!pid.isEmpty() && !sid.isEmpty()) {
                    purchasedPartSeries.put(Integer.valueOf(pid), Integer.valueOf(sid));
                }
            }
        } catch (Exception seriesError) {
            getServletContext().log("[OrderHistoryServlet] Cannot load catalog product series/parts", seriesError);
        }
        for (java.util.Map.Entry<Integer, String> entry : activeSeriesNames.entrySet()) {
            Integer sid = entry.getKey(), bid = activeSeriesBrands.get(sid);
            if (bid == null || bid.intValue() <= 0) continue;
            java.util.Map<String, Object> option = new java.util.LinkedHashMap<>();
            option.put("seriesId", String.valueOf(sid));
            option.put("brandId", String.valueOf(bid));
            option.put("seriesName", entry.getValue());
            seriesOptions.add(option);
            seriesOptionKeys.add(bid + ":" + sid);
        }
        // Fallback for products carrying a series_id when the catalog row is inactive or missing.
        for (OrderHistoryItem it : history) {
            if (it.getBrandId() <= 0) continue;
            Integer sid = purchasedPartSeries.get(it.getPartId());
            if (sid == null) continue;
            String seriesName = activeSeriesNames.get(sid);
            if (seriesName == null) seriesName = anySeriesNames.get(sid);
            if (seriesName == null || seriesName.trim().isEmpty()) continue;
            String key = it.getBrandId() + ":" + sid;
            if (!seriesOptionKeys.add(key)) continue;
            java.util.Map<String, Object> option = new java.util.LinkedHashMap<>();
            option.put("seriesId", String.valueOf(sid));
            option.put("brandId", String.valueOf(it.getBrandId()));
            option.put("seriesName", seriesName.trim());
            seriesOptions.add(option);
        }
        // Preserve the existing category fallback only for brands with no real series.
        java.util.Set<Integer> brandsWithSeries = new java.util.HashSet<>();
        for (java.util.Map<String, Object> option : seriesOptions) {
            brandsWithSeries.add(Integer.valueOf(String.valueOf(option.get("brandId"))));
        }
        java.util.Set<String> categoryFallbackKeys = new java.util.HashSet<>();
        for (OrderHistoryItem it : history) {
            if (it.getBrandId() <= 0 || brandsWithSeries.contains(it.getBrandId())
                    || it.getCategoryId() <= 0 || it.getCategoryName() == null
                    || it.getCategoryName().trim().isEmpty()) continue;
            String key = it.getBrandId() + ":category-" + it.getCategoryId();
            if (!categoryFallbackKeys.add(key)) continue;
            java.util.Map<String, Object> option = new java.util.LinkedHashMap<>();
            option.put("seriesId", "category-" + it.getCategoryId());
            option.put("brandId", String.valueOf(it.getBrandId()));
            option.put("seriesName", it.getCategoryName().trim());
            seriesOptions.add(option);
        }
        request.setAttribute("seriesList", seriesOptions);
        String seriesIdFilter = request.getParameter("seriesId") == null ? "" : request.getParameter("seriesId").trim();
        if (!seriesIdFilter.matches("\\d+|category-\\d+")) seriesIdFilter = "";
        request.setAttribute("seriesIdFilter", seriesIdFilter);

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
            if (categoryId > 0 || brandId > 0 || !seriesIdFilter.isEmpty() || !qLower.isEmpty()) {
                match = false;
                for (OrderHistoryItem it : grp) {
                    if (categoryId > 0 && it.getCategoryId() != categoryId) {
                        continue;
                    }
                    if (brandId > 0 && it.getBrandId() != brandId) {
                        continue;
                    }
                    if (!seriesIdFilter.isEmpty()) {
                        if (seriesIdFilter.startsWith("category-")) {
                            int filterCategory = Integer.parseInt(seriesIdFilter.substring(9));
                            if (it.getCategoryId() != filterCategory) continue;
                        } else {
                            Integer itemSeriesId = purchasedPartSeries.get(it.getPartId());
                            if (itemSeriesId == null || !seriesIdFilter.equals(String.valueOf(itemSeriesId))) continue;
                        }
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
        if (!seriesIdFilter.isEmpty()) {
            pageUrl.append("seriesId=").append(java.net.URLEncoder.encode(seriesIdFilter, java.nio.charset.StandardCharsets.UTF_8)).append('&');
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