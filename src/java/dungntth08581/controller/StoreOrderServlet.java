package dungntth08581.controller;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dungntth08581.service.OrderService;
import fourSome.model.Users;
import fourSome.util.JsonTableAccess;
import fourSome.util.JsonUnitOfWork;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import khanhnb08894.dao.PartSerialsDAO;

/** Ghi nhận đơn bán tại quầy; quyền giới hạn ADMIN, OWNER, STAFF, SALES. */
@WebServlet(name="StoreOrderServlet", urlPatterns={"/admin/store-order"})
public class StoreOrderServlet extends HttpServlet {
    private final OrderService orders = new OrderService();

    private boolean authorized(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        Object value = req.getSession().getAttribute("userRoles");
        if (!(value instanceof java.util.Collection<?>)) { resp.sendError(403); return false; }
        java.util.Collection<?> roles = (java.util.Collection<?>) value;
        boolean ok = roles.contains("ADMIN") || roles.contains("OWNER") || roles.contains("STAFF") || roles.contains("SALES");
        if (!ok) { resp.sendError(HttpServletResponse.SC_FORBIDDEN); return false; }
        return true;
    }

    @Override protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        if (!authorized(req, resp)) return;
        if ("preview".equals(req.getParameter("action"))) {
            resp.setCharacterEncoding("UTF-8");
            resp.setContentType("application/json;charset=UTF-8");
            JsonObject payload = new JsonObject();
            try {
                List<Integer> ids = integers(req.getParameterValues("partIds"));
                List<Integer> qtys = integers(req.getParameterValues("quantities"));
                if (ids.size() != qtys.size()) throw new IllegalArgumentException("Dữ liệu sản phẩm không đồng nhất.");
                List<dungntth08581.service.PromotionService.Item> items = new ArrayList<>();
                List<int[]> shipLines = new ArrayList<>();
                BigDecimal fee = BigDecimal.ZERO;
                for (int i = 0; i < ids.size(); i++) {
                    if (qtys.get(i) <= 0) throw new IllegalArgumentException("Số lượng sản phẩm không hợp lệ.");
                    JsonObject part = JsonTableAccess.find(JsonTableAccess.rows("parts"), "part_id", ids.get(i));
                    if (part == null || !"ACTIVE".equalsIgnoreCase(str(part, "status")))
                        throw new IllegalArgumentException("Có sản phẩm không còn kinh doanh.");
                    BigDecimal unit = part.has("sale_price") && !part.get("sale_price").isJsonNull()
                            ? part.get("sale_price").getAsBigDecimal() : BigDecimal.ZERO;
                    if (unit.signum() <= 0) unit = part.has("base_price") && !part.get("base_price").isJsonNull()
                            ? part.get("base_price").getAsBigDecimal() : BigDecimal.ZERO;
                    dungntth08581.service.PromotionService.Item item = new dungntth08581.service.PromotionService.Item();
                    item.partId = ids.get(i); item.qty = qtys.get(i); item.unitPrice = unit;
                    item.categoryId = part.has("category_id") && !part.get("category_id").isJsonNull() ? part.get("category_id").getAsInt() : null;
                    item.brandId = part.has("brand_id") && !part.get("brand_id").isJsonNull() ? part.get("brand_id").getAsInt() : null;
                    item.seriesId = part.has("series_id") && !part.get("series_id").isJsonNull() ? part.get("series_id").getAsInt() : null;
                    items.add(item); shipLines.add(new int[]{ids.get(i), qtys.get(i)});
                }
                boolean delivery = "DELIVERY".equalsIgnoreCase(req.getParameter("fulfillmentType"));
                if (delivery) {
                    int methodId = Integer.parseInt(req.getParameter("shippingMethodId"));
                    fee = new dungntth08581.service.ShippingService().quote(shipLines, methodId).fee;
                }
                int userId = integer(req.getParameter("userId"), 0);
                String code = req.getParameter("code");
                dungntth08581.service.PromotionService promotion = new dungntth08581.service.PromotionService();
                boolean applyPromotions = !"false".equalsIgnoreCase(req.getParameter("applyPromotions"));
                boolean applyCombos = !"false".equalsIgnoreCase(req.getParameter("applyCombos"));
                dungntth08581.service.PromotionService.Result result = promotion.previewItems(items, code, fee.doubleValue(), userId, applyPromotions, applyCombos);
                List<dungntth08581.service.PromotionService.AvailableCoupon> coupons =
                        promotion.listAvailableCoupons(items, fee, userId, applyPromotions, applyCombos);
                java.math.BigDecimal memberDiscount = userId > 0
                        ? result.subtotal.multiply(new java.math.BigDecimal("0.03")).setScale(0, java.math.RoundingMode.HALF_UP)
                        : java.math.BigDecimal.ZERO;
                dungntth08581.service.PromotionService.StackedDiscount stacked =
                        dungntth08581.service.PromotionService.calculateStackedGoodsDiscount(
                                result.subtotal, result.promoDiscount, result.comboDiscount, memberDiscount, result.couponDiscount);
                java.math.BigDecimal shippingDiscount = result.shippingDiscount.max(java.math.BigDecimal.ZERO).min(fee.max(java.math.BigDecimal.ZERO));
                java.math.BigDecimal finalAmount = result.subtotal.subtract(stacked.total).add(fee.subtract(shippingDiscount)).max(java.math.BigDecimal.ZERO);
                payload.addProperty("subtotal", result.subtotal);
                payload.addProperty("promo", stacked.promotion.add(stacked.combo));
                payload.addProperty("promoOnly", stacked.promotion);
                payload.addProperty("combo", stacked.combo);
                payload.addProperty("memberDiscount", stacked.member);
                payload.addProperty("coupon", stacked.coupon);
                payload.addProperty("goodsDiscount", stacked.total);
                payload.addProperty("shipDiscount", shippingDiscount);
                payload.addProperty("finalAmount", finalAmount);
                payload.addProperty("fee", fee);
                if (result.error != null) payload.addProperty("error", result.error);
                else payload.add("error", com.google.gson.JsonNull.INSTANCE);
                JsonArray available = new JsonArray();
                for (dungntth08581.service.PromotionService.AvailableCoupon c : coupons) {
                    JsonObject v = new JsonObject();
                    v.addProperty("code", c.code); v.addProperty("name", c.name);
                    v.addProperty("conditionNote", c.conditionNote); v.addProperty("reason", c.reason);
                    v.addProperty("estimatedDiscount", c.estimatedDiscount);
                    v.addProperty("eligible", c.eligible); v.addProperty("recommended", c.recommended);
                    available.add(v);
                }
                payload.add("coupons", available);
                payload.add("lines", new com.google.gson.Gson().toJsonTree(result.lines));
            } catch (Exception ex) {
                resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                payload.addProperty("error", ex.getMessage() == null ? "Không tính được ưu đãi." : ex.getMessage());
            }
            resp.getWriter().write(payload.toString());
            return;
        }
        if ("quote".equals(req.getParameter("action"))) {
            resp.setCharacterEncoding("UTF-8");
            resp.setContentType("application/json;charset=UTF-8");
            com.google.gson.JsonObject payload = new com.google.gson.JsonObject();
            try {
                int methodId = Integer.parseInt(req.getParameter("shippingMethodId"));
                List<Integer> ids = integers(req.getParameterValues("partIds"));
                List<Integer> qtys = integers(req.getParameterValues("quantities"));
                if (ids.isEmpty() || ids.size() != qtys.size()) throw new IllegalArgumentException("Chưa có sản phẩm để tính phí.");
                List<int[]> quoteLines = new ArrayList<>();
                for (int i = 0; i < ids.size(); i++) quoteLines.add(new int[]{ids.get(i), qtys.get(i)});
                dungntth08581.service.ShippingService.Quote quote = new dungntth08581.service.ShippingService().quote(quoteLines, methodId);
                JsonObject method = JsonTableAccess.find(JsonTableAccess.rows("shipping_methods"), "shipping_method_id", methodId);
                if (method == null || !"ACTIVE".equalsIgnoreCase(str(method, "status"))) throw new IllegalArgumentException("Đơn vị vận chuyển không hoạt động.");
                payload.addProperty("fee", quote.fee.doubleValue());
                payload.addProperty("totalWeightKg", quote.getTotalWeightKg());
                payload.addProperty("days", method.has("estimated_days") && !method.get("estimated_days").isJsonNull() ? method.get("estimated_days").getAsInt() : 3);
            } catch (Exception ex) {
                resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                payload.addProperty("error", ex.getMessage() == null ? "Không tính được phí vận chuyển." : ex.getMessage());
            }
            resp.getWriter().write(payload.toString());
            return;
        }
        loadForm(req);
        req.getRequestDispatcher("/views/dungntth08581/admin/store_order.jsp").forward(req, resp);
    }

    @Override protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setCharacterEncoding("UTF-8");
        if (!authorized(req, resp)) return;
        Users staff = (Users) req.getSession().getAttribute("loggedUser");
        try {
            String type = value(req.getParameter("customerType"), "WALK_IN");
            Integer userId = null;
            if ("MEMBER".equals(type)) {
                userId = integer(req.getParameter("userId"), 0);
                if (userId <= 0) throw new IllegalArgumentException("Vui lòng tìm và chọn tài khoản khách hàng GearZone.");
            }
            List<Integer> partIds = integers(req.getParameterValues("partIds"));
            List<Integer> quantities = integers(req.getParameterValues("quantities"));
            List<String> serialGroups = strings(req.getParameterValues("serialCsvs"));
            OrderService.PlaceResult result = orders.createStoreOrder(
                    userId, req.getParameter("guestName"), req.getParameter("guestPhone"), req.getParameter("guestEmail"),
                    value(req.getParameter("fulfillmentType"), "IN_STORE"), req.getParameter("deliveryAddress"),
                    integer(req.getParameter("shippingMethodId"), 0), value(req.getParameter("paymentMethod"), "CASH"),
                    req.getParameter("couponCode"), partIds, quantities, serialGroups,
                    staff.getUserId() == null ? 0 : staff.getUserId(), staff.getFullName(),
                    req.getParameter("companyName"), req.getParameter("customerTaxCode"),
                    req.getParameter("note"), !"false".equalsIgnoreCase(req.getParameter("applyPromotions")),
                    !"false".equalsIgnoreCase(req.getParameter("applyCombos")));
            if (result.error != null) {
                req.setAttribute("formError", result.error);
                attachPosted(req);
                loadForm(req);
                req.setAttribute("postedCustomerType", type);
                req.setAttribute("postedUserId", userId);
                req.setAttribute("postedGuestName", req.getParameter("guestName"));
                req.setAttribute("postedGuestPhone", req.getParameter("guestPhone"));
                req.setAttribute("postedGuestEmail", req.getParameter("guestEmail"));
                req.setAttribute("postedFulfillment", req.getParameter("fulfillmentType"));
                req.setAttribute("postedDeliveryAddress", req.getParameter("deliveryAddress"));
                req.setAttribute("postedPaymentMethod", req.getParameter("paymentMethod"));
                req.setAttribute("postedCouponCode", req.getParameter("couponCode"));
                req.getRequestDispatcher("/views/dungntth08581/admin/store_order.jsp").forward(req, resp);
                return;
            }
            if ("BANK_TRANSFER".equalsIgnoreCase(req.getParameter("paymentMethod"))
                    || "PAYOS".equalsIgnoreCase(req.getParameter("paymentMethod"))) {
                dungntth08581.service.PaymentService.LinkResult link = new dungntth08581.service.PaymentService()
                        .createAdminLink(userId == null ? 0 : userId, result.orderId,
                                PaymentCallbackServlet.baseUrl(req), PaymentCallbackServlet.browserOriginBaseUrl(req));
                if (link.url == null) {
                    req.getSession().setAttribute("error", "Đơn " + result.orderCode
                            + " đã được giữ tồn kho ở trạng thái chờ thanh toán nhưng chưa tạo được QR PayOS: " + link.error
                            + ". Vui lòng mở chi tiết đơn để thử tạo link thanh toán lại.");
                    resp.sendRedirect(req.getContextPath() + "/admin/order?id=" + result.orderId);
                    return;
                }
                req.getSession().setAttribute("message", "Đơn " + result.orderCode + " đã tạo. Vui lòng quét QR PayOS để hoàn tất thanh toán.");
                resp.sendRedirect(req.getContextPath() + "/admin/payos-payment?id=" + result.orderId + "&admin=1");
                return;
            }
            req.getSession().setAttribute("message", "Đã ghi nhận đơn bán tại cửa hàng " + result.orderCode + ".");
            resp.sendRedirect(req.getContextPath() + "/admin/order?id=" + result.orderId + "&action=invoice");
        } catch (Exception ex) {
            req.setAttribute("formError", ex.getMessage() == null ? "Dữ liệu đơn bán không hợp lệ." : ex.getMessage());
            attachPosted(req);
            loadForm(req);
            req.getRequestDispatcher("/views/dungntth08581/admin/store_order.jsp").forward(req, resp);
        }
    }

    private void attachPosted(HttpServletRequest req) {
        req.setAttribute("postedCustomerType", req.getParameter("customerType"));
        req.setAttribute("postedUserId", integer(req.getParameter("userId"), 0));
        req.setAttribute("postedGuestName", req.getParameter("guestName"));
        req.setAttribute("postedGuestPhone", req.getParameter("guestPhone"));
        req.setAttribute("postedGuestEmail", req.getParameter("guestEmail"));
        req.setAttribute("postedCompanyName", req.getParameter("companyName"));
        req.setAttribute("postedCustomerTaxCode", req.getParameter("customerTaxCode"));
        req.setAttribute("postedFulfillment", req.getParameter("fulfillmentType"));
        req.setAttribute("postedDeliveryAddress", req.getParameter("deliveryAddress"));
        req.setAttribute("postedShippingMethodId", integer(req.getParameter("shippingMethodId"), 0));
        req.setAttribute("postedPaymentMethod", req.getParameter("paymentMethod"));
        req.setAttribute("postedCouponCode", req.getParameter("couponCode"));
        req.setAttribute("postedNote", req.getParameter("note"));
        req.setAttribute("postedApplyPromotions", !"false".equalsIgnoreCase(req.getParameter("applyPromotions")));
        req.setAttribute("postedApplyCombos", !"false".equalsIgnoreCase(req.getParameter("applyCombos")));
        String[] ids = req.getParameterValues("partIds");
        String[] qtys = req.getParameterValues("quantities");
        String[] serials = req.getParameterValues("serialCsvs");
        List<Map<String,Object>> lines = new ArrayList<>();
        if (ids != null && qtys != null && serials != null && ids.length == qtys.length && ids.length == serials.length) {
            for (int i = 0; i < ids.length; i++) {
                try {
                    Map<String,Object> line = new HashMap<>();
                    line.put("partId", Integer.valueOf(ids[i]));
                    line.put("quantity", Integer.valueOf(qtys[i]));
                    line.put("serials", PartSerialsDAO.parseInput(serials[i]));
                    lines.add(line);
                } catch (Exception ignored) { }
            }
        }
        req.setAttribute("postedLinesJson", new com.google.gson.Gson().toJson(lines));
    }

    private void loadForm(HttpServletRequest req) {
        try {
            List<Map<String,Object>> customers = new ArrayList<>();
            JsonArray users = JsonTableAccess.rows("users");
            JsonArray addresses = JsonTableAccess.rows("shipping_addresses");
            JsonArray userRoles = JsonTableAccess.rows("user_roles");
            JsonArray roleRows = JsonTableAccess.rows("roles");
            Set<Integer> customerRoleIds = new HashSet<>();
            for (JsonElement roleElement : roleRows) if (roleElement.isJsonObject()) {
                JsonObject role = roleElement.getAsJsonObject();
                if ("CUSTOMER".equalsIgnoreCase(str(role, "role_code"))) customerRoleIds.add(num(role, "role_id"));
            }
            if (customerRoleIds.isEmpty()) customerRoleIds.add(4);
            for (JsonElement e : users) {
                if (!e.isJsonObject()) continue;
                JsonObject u = e.getAsJsonObject();
                if (!"ACTIVE".equalsIgnoreCase(str(u,"status")) || str(u,"full_name") == null || str(u,"full_name").isBlank()
                        || str(u,"phone_number") == null || str(u,"phone_number").isBlank()
                        || str(u,"email") == null || str(u,"email").isBlank()) continue;
                int id = num(u,"user_id");
                boolean customerAccount = false;
                for (JsonElement roleElement : userRoles) if (roleElement.isJsonObject()) {
                    JsonObject assignment = roleElement.getAsJsonObject();
                    if (num(assignment, "user_id") == id && customerRoleIds.contains(num(assignment, "role_id"))
                            && !"INACTIVE".equalsIgnoreCase(str(assignment, "status"))) { customerAccount = true; break; }
                }
                if (!customerAccount) continue;
                JsonArray owned = new JsonArray();
                for (JsonElement ae : addresses) {
                    if (!ae.isJsonObject()) continue;
                    JsonObject a = ae.getAsJsonObject();
                    if (num(a,"user_id") == id && "ACTIVE".equalsIgnoreCase(str(a,"status"))) {
                        JsonObject item = new JsonObject();
                        item.addProperty("recipient", str(a,"recipient_name"));
                        item.addProperty("phone", str(a,"phone"));
                        item.addProperty("address", joinAddress(str(a,"detailed_address"),str(a,"ward"),str(a,"province")));
                        item.addProperty("default", bool(a,"is_default"));
                        owned.add(item);
                    }
                }
                Map<String,Object> m = new HashMap<>();
                m.put("id", id); m.put("name", str(u,"full_name")); m.put("phone", str(u,"phone_number"));
                m.put("email", str(u,"email")); m.put("addressesJson", owned.toString());
                customers.add(m);
            }
            req.setAttribute("customers", customers);

            List<Map<String,Object>> products = new ArrayList<>();
            Map<Integer,Integer> availableByPart = new HashMap<>();
            Map<Integer,Integer> serialLimitByPart = new HashMap<>();
            JsonArray parts = JsonTableAccess.rows("parts");
            JsonArray inventory = JsonTableAccess.rows("inventory");
            JsonArray serials = JsonTableAccess.rows("part_serials");
            Map<Integer,JsonObject> inventoryByPart = new HashMap<>();
            for (JsonElement ie : inventory) if (ie.isJsonObject()) inventoryByPart.put(num(ie.getAsJsonObject(), "part_id"), ie.getAsJsonObject());
            Map<Integer,List<String>> serialsByPart = new HashMap<>();
            Map<Integer,Integer> serialCountByPart = new HashMap<>();
            for (JsonElement se : serials) if (se.isJsonObject()) {
                JsonObject sn = se.getAsJsonObject();
                if (!"IN_STOCK".equalsIgnoreCase(str(sn, "status"))) continue;
                int serialPartId = num(sn, "part_id");
                if (serialPartId <= 0 || str(sn, "serial_number") == null) continue;
                serialCountByPart.merge(serialPartId, 1, Integer::sum);
                List<String> sample = serialsByPart.computeIfAbsent(serialPartId, k -> new ArrayList<>());
                sample.add(str(sn, "serial_number"));
            }
            for (JsonElement e : parts) {
                if (!e.isJsonObject()) continue;
                JsonObject p = e.getAsJsonObject();
                if (!"ACTIVE".equalsIgnoreCase(str(p,"status"))) continue;
                int id = num(p,"part_id"), stock = 0, reserved = 0, damaged = 0;
                JsonObject inv = inventoryByPart.get(id);
                if (inv != null) { stock=num(inv,"stock_quantity"); reserved=num(inv,"reserved_quantity"); damaged=num(inv,"damaged_quantity"); }
                List<String> availableSerials = serialsByPart.getOrDefault(id, new ArrayList<>());
                int serialCount = serialCountByPart.getOrDefault(id, 0);
                int available = Math.min(Math.max(0, stock-reserved-damaged), serialCount);
                if (available <= 0 || availableSerials.isEmpty()) continue;
                availableSerials.sort(PartSerialsDAO::compareSerialNumbers);
                int serialLimit = Math.min(available, availableSerials.size());
                double sale = decimal(p,"sale_price"), base = decimal(p,"base_price");
                double price = sale > 0 ? sale : base;
                if (price <= 0) continue;
                availableByPart.put(id, available); serialLimitByPart.put(id, serialLimit);
                Map<String,Object> m = new HashMap<>();
                m.put("id",id); m.put("name",str(p,"part_name")); m.put("code",str(p,"product_code"));
                m.put("price",price); m.put("priceText",String.format(Locale.US,"%,.0f",price));
                m.put("warranty",num(p,"warranty_months")); m.put("available",available); m.put("serialLimit",serialLimit);
                m.put("serialsJson",new com.google.gson.Gson().toJson(availableSerials));
                products.add(m);
            }
            products.sort((a,b)->String.valueOf(a.get("name")).compareToIgnoreCase(String.valueOf(b.get("name"))));
            req.setAttribute("products",products);

            new minhtbth08199.service.PresetBuildService().refreshAsyncIfStale();
            req.setAttribute("presetRefreshing", minhtbth08199.service.PresetBuildService.isRefreshing());
            List<Map<String,Object>> presets = new ArrayList<>();
            JsonArray builds = JsonTableAccess.rows("pc_builds");
            JsonArray details = JsonTableAccess.rows("pc_build_details");
            for (JsonElement e : builds) {
                if (!e.isJsonObject()) continue;
                JsonObject b = e.getAsJsonObject();
                String presetStatus = str(b,"status");
                if (!bool(b,"is_preset_recommendation") || (!"SAVED".equalsIgnoreCase(presetStatus) && !"ACTIVE".equalsIgnoreCase(presetStatus))) continue;
                JsonArray presetParts = new JsonArray();
                boolean validPreset = true;
                for (JsonElement de : details) if (de.isJsonObject()) {
                    JsonObject row = de.getAsJsonObject();
                    if (num(row,"build_id") == num(b,"build_id") && "ACTIVE".equalsIgnoreCase(str(row,"status"))) {
                        int presetPartId = num(row,"part_id"), presetQty = Math.max(1,num(row,"quantity"));
                        if (availableByPart.getOrDefault(presetPartId, 0) < presetQty || serialLimitByPart.getOrDefault(presetPartId, 0) < presetQty) validPreset = false;
                        JsonObject part = new JsonObject();
                        part.addProperty("partId",presetPartId); part.addProperty("quantity",presetQty);
                        presetParts.add(part);
                    }
                }
                if (presetParts.size() == 0 || !validPreset) continue;
                Map<String,Object> m = new HashMap<>();
                m.put("id",num(b,"build_id")); m.put("name",str(b,"build_name")); m.put("partsJson",presetParts.toString());
                presets.add(m);
            }
            req.setAttribute("presets",presets);
            List<Map<String,Object>> couponOptions = new ArrayList<>();
            for (JsonElement ce : JsonTableAccess.rows("coupons")) if (ce.isJsonObject()) {
                JsonObject c = ce.getAsJsonObject();
                if (!"ACTIVE".equalsIgnoreCase(str(c, "status"))) continue;
                Map<String,Object> option = new HashMap<>();
                option.put("code", str(c, "code"));
                option.put("name", str(c, "coupon_name"));
                couponOptions.add(option);
            }
            req.setAttribute("couponOptions", couponOptions);
            req.setAttribute("shippingMethods",orders.getShippingMethods());
        } catch (Exception ex) {
            req.setAttribute("loadError","Không tải được dữ liệu khách hàng/sản phẩm: "+ex.getMessage());
        }
    }

    private static List<Integer> integers(String[] values) {
        List<Integer> out=new ArrayList<>(); if(values!=null) for(String v:values) out.add(Integer.valueOf(v)); return out;
    }
    private static List<String> strings(String[] values) {
        List<String> out=new ArrayList<>(); if(values!=null) for(String v:values) out.add(v==null?"":v); return out;
    }
    private static int integer(String s,int fallback){try{return Integer.parseInt(s);}catch(Exception e){return fallback;}}
    private static String value(String s,String fallback){return s==null||s.isBlank()?fallback:s.trim();}
    private static int num(JsonObject o,String k){try{return o.has(k)&&!o.get(k).isJsonNull()?o.get(k).getAsInt():0;}catch(Exception e){return 0;}}
    private static double decimal(JsonObject o,String k){try{return o.has(k)&&!o.get(k).isJsonNull()?o.get(k).getAsDouble():0d;}catch(Exception e){return 0d;}}
    private static String str(JsonObject o,String k){return o.has(k)&&!o.get(k).isJsonNull()?o.get(k).getAsString():null;}
    private static boolean bool(JsonObject o,String k){try{return o.has(k)&&!o.get(k).isJsonNull()&&o.get(k).getAsBoolean();}catch(Exception e){return false;}}
    private static String joinAddress(String detail,String ward,String province){
        List<String> a=new ArrayList<>(); if(detail!=null&&!detail.isBlank())a.add(detail);
        if(ward!=null&&!ward.isBlank())a.add(ward); if(province!=null&&!province.isBlank())a.add(province);
        return String.join(", ",a);
    }
}
