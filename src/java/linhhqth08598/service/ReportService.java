package linhhqth08598.service;

import fourSome.util.JsonTableAccess;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.math.BigDecimal;
import java.sql.Timestamp;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

/** Báo cáo và KPI dashboard đọc trực tiếp từ các bảng JSON. */
public class ReportService {
    public static class Report {
        private final String key, group, title, note;
        private final String[] headers;
        private final boolean dated;
        Report(String key,String group,String title,String note,boolean dated,String[] headers){
            this.key=key;this.group=group;this.title=title;this.note=note;this.dated=dated;this.headers=headers;
        }
        public String getKey(){return key;} public String getGroup(){return group;}
        public String getTitle(){return title;} public String getNote(){return note;}
        public boolean isDated(){return dated;} public String[] getHeaders(){return headers;}
    }
    public static class ReportResult {
        private final String[] headers;
        private final List<Object[]> rows=new ArrayList<>();
        private final List<String[]> display=new ArrayList<>();
        private final boolean[] numeric;
        ReportResult(String[] headers){this.headers=headers;this.numeric=new boolean[headers.length];}
        public String[] getHeaders(){return headers;} public List<Object[]> getRows(){return rows;}
        public List<String[]> getDisplay(){return display;} public boolean[] getNumeric(){return numeric;}
    }

    private static final String G_STOCK="Linh kiện & kho",G_REVENUE="Doanh thu & lợi nhuận",
            G_BUILD="Cấu hình PC",G_ORDER="Đơn hàng & bảo hành",G_SERVICE="Khuyến mãi, tư vấn, lắp ráp";
    private static final Map<String,Report> REPORTS=new LinkedHashMap<>();
    private static void add(String k,String g,String t,String n,boolean d,String... h){REPORTS.put(k,new Report(k,g,t,n,d,h));}
    static {
        add("brand_parts",G_STOCK,"Linh kiện theo thương hiệu","Số linh kiện đang bán và tổng tồn kho.",false,"Thương hiệu","Số linh kiện","Tổng tồn kho");
        add("category_parts",G_STOCK,"Linh kiện theo danh mục","Số linh kiện đang bán và tổng tồn kho theo danh mục.",false,"Danh mục","Số linh kiện","Tổng tồn kho");
        add("in_stock",G_STOCK,"Linh kiện còn hàng","Khả dụng = tồn kho - đã giữ.",false,"Linh kiện","Tồn kho","Đã giữ","Khả dụng");
        add("out_of_stock",G_STOCK,"Linh kiện hết hàng","Khả dụng nhỏ hơn hoặc bằng 0.",false,"Linh kiện","Tồn kho","Đã giữ","Ngưỡng cảnh báo");
        add("best_seller",G_STOCK,"Linh kiện bán chạy (Top 20)","Số lượng bán trong khoảng ngày.",true,"Linh kiện","Số lượng bán");
        add("slow_seller",G_STOCK,"Linh kiện bán chậm (Top 20)","Linh kiện ACTIVE có số lượng bán thấp.",true,"Linh kiện","Số lượng bán");
        add("inventory_all",G_STOCK,"Báo cáo tồn kho (toàn bộ)","Tồn kho hiện tại.",false,"Linh kiện","Tồn kho","Đã giữ","Hỏng","Khả dụng");
        add("rev_category",G_REVENUE,"Doanh thu theo danh mục","Chỉ tính đơn đã giao (DELIVERED/COMPLETED).",true,"Danh mục","Số lượng","Doanh thu");
        add("rev_brand",G_REVENUE,"Doanh thu theo thương hiệu","Chỉ tính đơn đã giao (DELIVERED/COMPLETED).",true,"Thương hiệu","Số lượng","Doanh thu");
        add("rev_time",G_REVENUE,"Doanh thu theo thời gian","Doanh thu theo tháng.",true,"Tháng","Số đơn","Doanh thu");
        add("profit_part",G_REVENUE,"Lợi nhuận theo linh kiện","Lợi nhuận = (giá bán - giá vốn) x số lượng.",true,"Linh kiện","Số lượng","Doanh thu","Lợi nhuận");
        add("revenue_orders",G_REVENUE,"Báo cáo doanh thu (danh sách đơn)","Có trạng thái, đổi trả, sản phẩm trong từng đơn, số lượng và doanh thu thực nhận.",true,"Mã đơn","Ngày đặt","Trạng thái đơn","Tình trạng đổi trả","Sản phẩm trong đơn","Tổng số lượng","Tổng tiền","Giảm giá","Đã hoàn","Doanh thu thực nhận");
        add("build_count",G_BUILD,"Số lượng cấu hình PC theo tháng","Tổng cấu hình và cấu hình tương thích.",true,"Tháng","Số cấu hình","Tương thích");
        add("build_popular",G_BUILD,"Cấu hình được chọn nhiều","Số lần cấu hình mẫu được sao chép.",true,"Cấu hình","Số lần chọn");
        add("build_parts",G_BUILD,"Linh kiện hay được chọn trong cấu hình","Số cấu hình có chứa linh kiện.",true,"Linh kiện","Số cấu hình");
        add("build_budget",G_BUILD,"Cấu hình theo ngân sách","Nhóm theo ngân sách hoặc tổng giá.",true,"Mức ngân sách","Số cấu hình","Giá trung bình");
        add("part_replaced",G_BUILD,"Linh kiện hay được đề xuất thay thế","Theo bảng upgrade_recommendations.",false,"Linh kiện bị thay","Số lần đề xuất thay");
        add("conflicts",G_BUILD,"Số lần không tương thích","Theo nhật ký xung đột.",true,"Quy tắc","Số lần xung đột");
        add("over_budget",G_BUILD,"Tỷ lệ cấu hình vượt ngân sách","Tổng hợp cấu hình có ngân sách.",true,"Cấu hình có ngân sách","Vượt ngân sách","Tỷ lệ vượt (%)");
        add("orders_status",G_ORDER,"Đơn hàng theo trạng thái","Tổng quan đơn hàng.",true,"Trạng thái","Số đơn","Tổng tiền");
        add("orders_success",G_ORDER,"Đơn hàng thành công theo tháng","Đơn đã giao (DELIVERED/COMPLETED).",true,"Tháng","Số đơn thành công","Giá trị");
        add("orders_cancelled",G_ORDER,"Đơn hàng bị hủy theo lý do","Đơn CANCELLED.",true,"Lý do hủy","Số đơn","Giá trị");
        add("warranty_count",G_ORDER,"Số yêu cầu bảo hành","Theo trạng thái xử lý.",true,"Trạng thái","Số yêu cầu");
        add("warranty_rate",G_ORDER,"Tỷ lệ bảo hành theo linh kiện","Yêu cầu bảo hành / phiếu đã cấp.",false,"Linh kiện","Phiếu bảo hành","Yêu cầu bảo hành","Tỷ lệ (%)");
        add("promo_effect",G_SERVICE,"Hiệu quả khuyến mãi","Đơn chưa bị hủy theo chương trình.",true,"Chương trình","Số đơn","Tiền giảm","Doanh thu");
        add("consult_effect",G_SERVICE,"Hiệu quả tư vấn","Tỷ lệ phiếu đã xử lý theo loại.",true,"Loại phiếu","Tổng phiếu","Đã xử lý","Tỷ lệ (%)");
        add("assembly_effect",G_SERVICE,"Hiệu quả dịch vụ lắp ráp","Đơn, điểm đánh giá và phí theo trạng thái.",true,"Trạng thái","Số đơn","Điểm TB","Phí lắp ráp");
    }

    public static Map<String,Report> getReports(){return REPORTS;}
    public static Report getReport(String key){return key==null?null:REPORTS.get(key);}

    private static List<JsonObject> rows(String table) throws Exception {
        List<JsonObject> out=new ArrayList<>();
        for(JsonElement e:JsonTableAccess.rows(table))if(e.isJsonObject())out.add(e.getAsJsonObject());
        return out;
    }
    private static String s(JsonObject o,String k){try{return o.has(k)&&!o.get(k).isJsonNull()?o.get(k).getAsString():null;}catch(Exception e){return null;}}
    private static int i(JsonObject o,String k){try{return o.has(k)&&!o.get(k).isJsonNull()?o.get(k).getAsInt():0;}catch(Exception e){return 0;}}
    private static double n(JsonObject o,String k){try{return o.has(k)&&!o.get(k).isJsonNull()?o.get(k).getAsDouble():0d;}catch(Exception e){return 0d;}}
    private static LocalDateTime dt(JsonObject o,String k){
        String v=s(o,k);if(v==null||v.isBlank())return null;
        try{return LocalDateTime.parse(v.length()==10?v+"T00:00:00":v.length()==19?v:v.substring(0,19));}
        catch(Exception e){try{return Timestamp.valueOf(v.replace('T',' ')).toLocalDateTime();}catch(Exception ignored){return null;}}
    }
    private static boolean inRange(JsonObject o,String field,LocalDate from,LocalDate to){
        LocalDateTime d=dt(o,field);if(d==null)return from==null&&to==null;
        return (from==null||!d.toLocalDate().isBefore(from))&&(to==null||!d.toLocalDate().isAfter(to));
    }
    /** Doanh thu/bán hàng ghi nhận sau khi đơn đã giao hoặc khách xác nhận nhận hàng. */
    private static boolean isSuccessfulOrder(JsonObject order) {
        String status = s(order, "order_status");
        return "DELIVERED".equalsIgnoreCase(status) || "COMPLETED".equalsIgnoreCase(status);
    }
    private static Map<Integer,JsonObject> index(List<JsonObject> source,String id){
        Map<Integer,JsonObject> m=new HashMap<>();for(JsonObject o:source)m.put(i(o,id),o);return m;
    }
    private static void put(ReportResult r,Object... values){
        Object[] raw=values;String[] display=new String[values.length];DecimalFormat nf=new DecimalFormat("#,##0.##",DecimalFormatSymbols.getInstance(new Locale("vi","VN")));
        DateTimeFormatter df=DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
        for(int x=0;x<values.length;x++){Object v=values[x];if(v instanceof Number)r.numeric[x]=true;
            if(v instanceof LocalDateTime)display[x]=((LocalDateTime)v).format(df);
            else if(v instanceof Number)display[x]=nf.format(v);
            else display[x]=v==null?"":String.valueOf(v);}
        r.rows.add(raw);r.display.add(display);
    }
    private static String month(JsonObject o,String field){LocalDateTime d=dt(o,field);return d==null?"Không rõ":d.toLocalDate().toString().substring(0,7);}
    private static String moneyBand(double v){if(v<10000000)return "Dưới 10 triệu";if(v<20000000)return "10 - 20 triệu";if(v<30000000)return "20 - 30 triệu";if(v<50000000)return "30 - 50 triệu";return "Từ 50 triệu";}

    private static boolean matchesDiscountFilters(JsonObject order, Integer promotionId, Integer couponId, Integer comboId) {
        if (promotionId != null && promotionId > 0 && i(order, "promotion_id") != promotionId) return false;
        if (couponId != null && couponId > 0 && i(order, "coupon_id") != couponId) return false;
        if (comboId != null && comboId > 0 && i(order, "combo_id") != comboId) return false;
        return true;
    }

    private static boolean matchesOrderFilters(JsonObject order, List<JsonObject> items,
            Map<Integer,JsonObject> partBy, Integer categoryId, Integer brandId, Integer partId,
            Integer promotionId, Integer couponId, Integer comboId) {
        if (!matchesDiscountFilters(order, promotionId, couponId, comboId)) return false;
        boolean hasProductFilter = (categoryId != null && categoryId > 0)
                || (brandId != null && brandId > 0) || (partId != null && partId > 0);
        if (!hasProductFilter) return true;
        for (JsonObject item : items) {
            if (i(item,"order_id") != i(order,"order_id")) continue;
            if (partId != null && partId > 0 && i(item,"part_id") != partId) continue;
            JsonObject part = partBy.get(i(item,"part_id"));
            if (part == null) continue;
            if (categoryId != null && categoryId > 0 && i(part,"category_id") != categoryId) continue;
            if (brandId != null && brandId > 0 && i(part,"brand_id") != brandId) continue;
            return true;
        }
        return false;
    }

    public ReportResult run(String key,LocalDate from,LocalDate to) throws Exception {
        return run(key, from, to, null, null, null, null);
    }

    public ReportResult run(String key, LocalDate from, LocalDate to, Integer categoryId,
            Integer brandId, Integer partId, Integer promotionId) throws Exception {
        return run(key, from, to, categoryId, brandId, partId, promotionId, null, null);
    }

    public ReportResult run(String key, LocalDate from, LocalDate to, Integer categoryId,
            Integer brandId, Integer partId, Integer promotionId, Integer couponId, Integer comboId) throws Exception {
        Report def=REPORTS.get(key);if(def==null)throw new IllegalArgumentException("Báo cáo không tồn tại");
        ReportResult out=new ReportResult(def.headers);
        List<JsonObject> orders=rows("orders"),items=rows("order_items"),parts=rows("parts"),brands=rows("brands"),
                categories=rows("categories"),inventory=rows("inventory"),builds=rows("pc_builds"),details=rows("pc_build_details");
        Map<Integer,JsonObject> orderBy=index(orders,"order_id"),partBy=index(parts,"part_id"),brandBy=index(brands,"brand_id"),catBy=index(categories,"category_id");
        Map<String,double[]> sums=new LinkedHashMap<>();
        List<JsonObject> returnRows = rows("product_returns");
        Map<String, Integer> returnedQtyByItem = new HashMap<>();
        Map<String, Double> refundedByItem = new HashMap<>();
        Map<Integer, Double> refundedByOrder = new HashMap<>();
        for (JsonObject ret : returnRows) {
            if (!"REFUNDED".equalsIgnoreCase(s(ret, "status"))) continue;
            String itemKey = i(ret, "order_id") + ":" + i(ret, "part_id");
            returnedQtyByItem.merge(itemKey, i(ret, "quantity"), Integer::sum);
            refundedByItem.merge(itemKey, n(ret, "refund_amount"), Double::sum);
            refundedByOrder.merge(i(ret, "order_id"), n(ret, "refund_amount"), Double::sum);
        }
        switch(key){
            case "brand_parts": {
                Map<Integer,double[]> agg=new HashMap<>();for(JsonObject p:parts)if("ACTIVE".equalsIgnoreCase(s(p,"status"))){double[] a=agg.computeIfAbsent(i(p,"brand_id"),z->new double[2]);a[0]++;}
                for(JsonObject x:inventory){double[] a=agg.computeIfAbsent(i(partBy.getOrDefault(i(x,"part_id"),new JsonObject()),"brand_id"),z->new double[2]);a[1]+=i(x,"stock_quantity");}
                for(var e:agg.entrySet()){JsonObject b=brandBy.get(e.getKey());put(out,b==null?"":s(b,"brand_name"),(int)e.getValue()[0],e.getValue()[1]);}break;
            }
            case "category_parts": {
                Map<Integer,double[]> agg=new HashMap<>();
                for(JsonObject p:parts) if("ACTIVE".equalsIgnoreCase(s(p,"status")))
                    agg.computeIfAbsent(i(p,"category_id"),z->new double[2])[0]++;
                for(JsonObject x:inventory) {
                    JsonObject part=partBy.get(i(x,"part_id"));
                    if(part!=null) agg.computeIfAbsent(i(part,"category_id"),z->new double[2])[1]+=i(x,"stock_quantity");
                }
                for(var e:agg.entrySet()) {
                    JsonObject category=catBy.get(e.getKey());
                    put(out,category==null?"":s(category,"category_name"),(int)e.getValue()[0],e.getValue()[1]);
                }
                break;
            }
            case "in_stock": case "out_of_stock": case "inventory_all":
                for(JsonObject x:inventory){JsonObject p=partBy.get(i(x,"part_id"));if(p==null)continue;int stock=i(x,"stock_quantity"),reserved=i(x,"reserved_quantity"),damaged=i(x,"damaged_quantity"),available=Math.max(0,stock-reserved-damaged);
                    if("in_stock".equals(key)&&available<=0)continue;if("out_of_stock".equals(key)&&available>0)continue;
                    if("inventory_all".equals(key))put(out,s(p,"part_name"),stock,reserved,i(x,"damaged_quantity"),available);
                    else if("out_of_stock".equals(key))put(out,s(p,"part_name"),stock,reserved,i(x,"low_stock_threshold"));
                    else put(out,s(p,"part_name"),stock,reserved,available);
                }break;
            case "best_seller": case "slow_seller": case "rev_category": case "rev_brand": case "rev_time": case "profit_part": case "revenue_orders":
            case "orders_status": case "orders_success": case "orders_cancelled": case "promo_effect": {
                for(JsonObject o:orders){if(!inRange(o,"created_at",from,to))continue;
                    if("revenue_orders".equals(key) && !matchesOrderFilters(o, items, partBy, categoryId, brandId, partId, promotionId, couponId, comboId)) continue;
                    String status=s(o,"order_status");if(("best_seller".equals(key)||"slow_seller".equals(key))&&!isSuccessfulOrder(o))continue;
                    if(("rev_category".equals(key)||"rev_brand".equals(key)||"rev_time".equals(key)||"profit_part".equals(key)||"revenue_orders".equals(key)||"orders_success".equals(key))&&!"DELIVERED".equals(status)&&!"COMPLETED".equals(status))continue;
                    if("orders_status".equals(key)){String g=String.valueOf(status);double[] a=sums.computeIfAbsent(g,z->new double[2]);a[0]++;a[1]+=isSuccessfulOrder(o)?Math.max(0d,n(o,"final_amount")-refundedByOrder.getOrDefault(i(o,"order_id"),0d)):0d;}
                    else if("orders_cancelled".equals(key)&&"CANCELLED".equals(status)){String g=Optional.ofNullable(s(o,"cancel_reason")).orElse("(Không ghi lý do)");double[] a=sums.computeIfAbsent(g,z->new double[2]);a[0]++;a[1]+=n(o,"final_amount");}
                    else if("rev_time".equals(key)||"orders_success".equals(key)){String g=month(o,"created_at");double[] a=sums.computeIfAbsent(g,z->new double[2]);a[0]++;a[1]+=Math.max(0d,n(o,"final_amount")-refundedByOrder.getOrDefault(i(o,"order_id"),0d));}
                    else if("revenue_orders".equals(key)){
                        double refunded=refundedByOrder.getOrDefault(i(o,"order_id"),0d);Set<String> returnStates=new LinkedHashSet<>();
                        for(JsonObject ret:returnRows){
                            if(i(ret,"order_id")!=i(o,"order_id"))continue;
                            String rs=s(ret,"status");
                            if("PENDING".equalsIgnoreCase(rs))returnStates.add("Chờ duyệt");
                            else if("APPROVED".equalsIgnoreCase(rs))returnStates.add("Đã duyệt - chờ nhận hàng");
                            else if("RECEIVED".equalsIgnoreCase(rs))returnStates.add("Đã nhận hàng - chờ xử lý");
                            else if("REFUNDED".equalsIgnoreCase(rs))returnStates.add("Đã hoàn tiền");
                            else if("EXCHANGED".equalsIgnoreCase(rs))returnStates.add("Đã đổi hàng");
                            else if("REJECTED".equalsIgnoreCase(rs))returnStates.add("Bị từ chối");
                        }
                        String returnSummary=returnStates.isEmpty()?"Không có":String.join(", ",returnStates);
                        StringBuilder productSummary = new StringBuilder();
                        int totalQty = 0;
                        double matchedGross = 0d, matchedRefund = 0d, orderGross = 0d;
                        for (JsonObject item : items) {
                            if (i(item,"order_id") != i(o,"order_id")) continue;
                            orderGross += n(item,"unit_price") * i(item,"quantity");
                            JsonObject part = partBy.get(i(item,"part_id"));
                            if (!matchesDashboardLine(item, part, categoryId, brandId, partId)) continue;
                            if (productSummary.length() > 0) productSummary.append("; ");
                            productSummary.append(Objects.toString(s(part,"part_name"),"Linh kiện")).append(" × ").append(i(item,"quantity"));
                            totalQty += i(item,"quantity");
                            String itemKey = i(item,"order_id") + ":" + i(item,"part_id");
                            matchedGross += n(item,"unit_price") * i(item,"quantity");
                            matchedRefund += refundedByItem.getOrDefault(itemKey, 0d);
                        }
                        double matchedDiscount = orderGross > 0d ? n(o,"discount_amount") * matchedGross / orderGross : 0d;
                        put(out,s(o,"order_code"),dt(o,"created_at"),status,returnSummary,productSummary.toString(),totalQty,
                                matchedGross,matchedDiscount,matchedRefund,Math.max(0d,matchedGross-matchedDiscount-matchedRefund));
                    }
                    else if("promo_effect".equals(key)&&!"CANCELLED".equals(status)){String g=String.valueOf(s(o,"promotion_id"));double[] a=sums.computeIfAbsent(g,z->new double[3]);a[0]++;a[1]+=n(o,"discount_amount");a[2]+=n(o,"final_amount");}
                }
                if(Arrays.asList("best_seller","slow_seller","rev_category","rev_brand","profit_part").contains(key)){
                    for(JsonObject it:items){JsonObject o=orderBy.get(i(it,"order_id"));if(o==null||!inRange(o,"created_at",from,to))continue;String st=s(o,"order_status");if(("best_seller".equals(key)||"slow_seller".equals(key))&&!isSuccessfulOrder(o))continue;if(Arrays.asList("rev_category","rev_brand","profit_part").contains(key)&&!"DELIVERED".equals(st)&&!"COMPLETED".equals(st))continue;
                        JsonObject p=partBy.get(i(it,"part_id"));if(p==null)continue;String g;String itemKey=i(it,"order_id")+":"+i(it,"part_id");double qty=Math.max(0,i(it,"quantity")-returnedQtyByItem.getOrDefault(itemKey,0));double revenue=Math.max(0d,n(it,"unit_price")*i(it,"quantity")-refundedByItem.getOrDefault(itemKey,0d));double profit=(n(it,"unit_price")-n(it,"cost_price"))*qty;if(qty<=0&&!"slow_seller".equals(key))continue;
                        if("rev_category".equals(key)){JsonObject c=catBy.get(i(p,"category_id"));g=c==null?"":String.valueOf(s(c,"category_name"));}
                        else if("rev_brand".equals(key)){JsonObject b=brandBy.get(i(p,"brand_id"));g=b==null?"":String.valueOf(s(b,"brand_name"));}
                        else g=String.valueOf(s(p,"part_name"));
                        double[] a=sums.computeIfAbsent(g,z->new double[3]);a[0]+=qty;a[1]+=revenue;a[2]+=profit;
                    }
                }
                if("slow_seller".equals(key)){
                    for(JsonObject p:parts)if("ACTIVE".equalsIgnoreCase(s(p,"status")))sums.computeIfAbsent(String.valueOf(s(p,"part_name")),z->new double[3]);
                }                if("promo_effect".equals(key)){Map<Integer,JsonObject> promo=index(rows("promotions"),"promotion_id");for(var e:sums.entrySet()){JsonObject p=null;try{p=promo.get(Integer.parseInt(e.getKey()));}catch(Exception ignored){}put(out,p==null?"Không áp dụng khuyến mãi":s(p,"promotion_name"),(int)e.getValue()[0],e.getValue()[1],e.getValue()[2]);}}
                else for(var e:sums.entrySet()){double[] a=e.getValue();if("orders_status".equals(key)||"orders_cancelled".equals(key))put(out,e.getKey(),(int)a[0],a[1]);else if("rev_time".equals(key)||"orders_success".equals(key))put(out,e.getKey(),(int)a[0],a[1]);else if("rev_category".equals(key)||"rev_brand".equals(key))put(out,e.getKey(),(int)a[0],a[1]);else if("profit_part".equals(key))put(out,e.getKey(),(int)a[0],a[1],a[2]);else put(out,e.getKey(),(int)a[0]);}
                if("best_seller".equals(key)||"slow_seller".equals(key)){out.rows.sort((a,b)->Double.compare(((Number)a[1]).doubleValue(),((Number)b[1]).doubleValue())); if("best_seller".equals(key))out.rows.sort((a,b)->Integer.compare(((Number)b[1]).intValue(),((Number)a[1]).intValue()));out.display.clear();for(Object[] a:out.rows){String[] d=new String[a.length];for(int j=0;j<a.length;j++)d[j]=String.valueOf(a[j]);out.display.add(d);}if(out.rows.size()>20){out.rows.subList(20,out.rows.size()).clear();out.display.subList(20,out.display.size()).clear();}}
                break;
            }
            case "build_count": case "build_popular": case "build_budget": case "over_budget":
                for(JsonObject b:builds){if(!inRange(b,"created_at",from,to))continue;
                    if("build_count".equals(key)){String g=month(b,"created_at");double[] a=sums.computeIfAbsent(g,z->new double[2]);a[0]++;if(Boolean.TRUE.equals(bool(b,"is_compatible")))a[1]++;}
                    else if("build_popular".equals(key)){Integer copied=nullableInt(b,"copied_from_build_id");if(copied!=null){JsonObject src=null;for(JsonObject z:builds)if(i(z,"build_id")==copied)src=z;String g=src==null?"Không rõ":s(src,"build_name");sums.computeIfAbsent(g,z->new double[1])[0]++;}}
                    else if("build_budget".equals(key)){double price=n(b,"total_price"),budget=b.has("estimated_budget")&&!b.get("estimated_budget").isJsonNull()?n(b,"estimated_budget"):price;if(price>0){double[] a=sums.computeIfAbsent(moneyBand(budget),z->new double[2]);a[0]++;a[1]+=price;}}
                    else if("over_budget".equals(key)){if(b.has("estimated_budget")&&!b.get("estimated_budget").isJsonNull()){double[] a=sums.computeIfAbsent("all",z->new double[2]);a[0]++;if(n(b,"total_price")>n(b,"estimated_budget"))a[1]++;}}
                }
                if("over_budget".equals(key)){double[] a=sums.getOrDefault("all",new double[2]);put(out,(int)a[0],(int)a[1],a[0]==0?0:100*a[1]/a[0]);}
                else for(var e:sums.entrySet()){double[] a=e.getValue();if("build_count".equals(key))put(out,e.getKey(),(int)a[0],(int)a[1]);else if("build_popular".equals(key))put(out,e.getKey(),(int)a[0]);else put(out,e.getKey(),(int)a[0],a[0]==0?0:a[1]/a[0]);}break;
            case "build_parts": {
                Map<Integer,Set<Integer>> used=new HashMap<>();for(JsonObject d:details){JsonObject b=index(builds,"build_id").get(i(d,"build_id"));if(b!=null&&inRange(b,"created_at",from,to))used.computeIfAbsent(i(d,"part_id"),z->new HashSet<>()).add(i(d,"build_id"));}
                for(var e:used.entrySet()){JsonObject p=partBy.get(e.getKey());put(out,p==null?"":s(p,"part_name"),e.getValue().size());}break;
            }
            case "part_replaced": {
                Map<Integer,Integer> c=new HashMap<>();for(JsonObject u:rows("upgrade_recommendations")){Integer id=nullableInt(u,"replace_part_id");if(id!=null)c.merge(id,1,Integer::sum);}for(var e:c.entrySet()){JsonObject p=partBy.get(e.getKey());put(out,p==null?"":s(p,"part_name"),e.getValue());}break;
            }
            case "conflicts": {
                Map<Integer,JsonObject> rules=index(rows("compatibility_rules"),"rule_id");for(JsonObject l:rows("compatibility_conflict_logs"))if(inRange(l,"created_at",from,to)){JsonObject r=rules.get(i(l,"rule_id"));String g=r==null?"Quy tắc khác":s(r,"rule_name");sums.computeIfAbsent(g,z->new double[1])[0]++;}for(var e:sums.entrySet())put(out,e.getKey(),(int)e.getValue()[0]);break;
            }
            case "warranty_count": {
                for(JsonObject c:rows("warranty_claims"))if(inRange(c,"created_at",from,to))sums.computeIfAbsent(String.valueOf(s(c,"status")),z->new double[1])[0]++;for(var e:sums.entrySet())put(out,e.getKey(),(int)e.getValue()[0]);break;
            }
            case "warranty_rate": {
                Map<Integer,Integer> w=new HashMap<>(),c=new HashMap<>();Map<Integer,String> names=new HashMap<>();for(JsonObject p:parts)names.put(i(p,"part_id"),s(p,"part_name"));
                for(JsonObject x:rows("e_warranties"))w.merge(i(x,"part_id"),1,Integer::sum);Map<Integer,JsonObject> warranty=index(rows("e_warranties"),"warranty_id");
                for(JsonObject x:rows("warranty_claims")){JsonObject z=warranty.get(i(x,"warranty_id"));if(z!=null)c.merge(i(z,"part_id"),1,Integer::sum);}
                Set<Integer> ids=new HashSet<>(w.keySet());ids.addAll(c.keySet());for(int id:ids){int a=w.getOrDefault(id,0),b=c.getOrDefault(id,0);put(out,names.get(id),a,b,a==0?0:100d*b/a);}break;
            }
            case "consult_effect": {
                for(JsonObject t:rows("support_tickets"))if(inRange(t,"created_at",from,to)){String g=String.valueOf(s(t,"ticket_type"));double[] a=sums.computeIfAbsent(g,z->new double[2]);a[0]++;if(Arrays.asList("RESOLVED","CLOSED").contains(s(t,"status")))a[1]++;}
                for(var e:sums.entrySet()){double[] a=e.getValue();put(out,e.getKey(),(int)a[0],(int)a[1],a[0]==0?0:100*a[1]/a[0]);}break;
            }
            case "assembly_effect": {
                for(JsonObject a:rows("assembly_orders"))if(inRange(a,"created_at",from,to)){double[] v=sums.computeIfAbsent(String.valueOf(s(a,"status")),z->new double[4]);v[0]++;Integer rating=nullableInt(a,"customer_rating");if(rating!=null){v[1]+=rating;v[2]++;}v[3]+=n(a,"assembly_fee");}
                for(var e:sums.entrySet()){double[] v=e.getValue();put(out,e.getKey(),(int)v[0],v[2]==0?0:v[1]/v[2],v[3]);}break;
            }
            default: break;
        }
        return out;
    }
    private static Boolean bool(JsonObject o,String k){try{return o.has(k)&&!o.get(k).isJsonNull()?o.get(k).getAsBoolean():null;}catch(Exception e){return null;}}
    private static Integer nullableInt(JsonObject o,String k){try{return !o.has(k)||o.get(k).isJsonNull()?null:o.get(k).getAsInt();}catch(Exception e){return null;}}

    /** Dashboard KPI/biểu đồ dùng chung bộ lọc sản phẩm và chương trình khuyến mãi. */
    private boolean hasProductFilter(Integer categoryId, Integer brandId, Integer partId) {
        return (categoryId != null && categoryId > 0) || (brandId != null && brandId > 0)
                || (partId != null && partId > 0);
    }

    private boolean hasDiscountFilter(Integer promotionId, Integer couponId, Integer comboId) {
        return (promotionId != null && promotionId > 0) || (couponId != null && couponId > 0)
                || (comboId != null && comboId > 0);
    }

    private boolean matchesDashboardLine(JsonObject item, JsonObject part,
            Integer categoryId, Integer brandId, Integer partId) {
        if (item == null || part == null) return false;
        if (partId != null && partId > 0 && i(item, "part_id") != partId) return false;
        if (categoryId != null && categoryId > 0 && i(part, "category_id") != categoryId) return false;
        return brandId == null || brandId <= 0 || i(part, "brand_id") == brandId;
    }

    public double getTotalRevenue(LocalDate from, LocalDate to, Integer categoryId,
            Integer brandId, Integer partId, Integer promotionId) {
        return getTotalRevenue(from, to, categoryId, brandId, partId, promotionId, null, null);
    }

    public double getTotalRevenue(LocalDate from, LocalDate to, Integer categoryId,
            Integer brandId, Integer partId, Integer promotionId, Integer couponId, Integer comboId) {
        if (!hasProductFilter(categoryId, brandId, partId) && !hasDiscountFilter(promotionId, couponId, comboId))
            return getTotalRevenue(from, to);
        try {
            List<JsonObject> orders = rows("orders"), items = rows("order_items"), parts = rows("parts");
            Map<Integer, JsonObject> partBy = index(parts, "part_id");
            Map<String, Double> refunds = new HashMap<>();
            for (JsonObject ret : rows("product_returns")) if ("REFUNDED".equalsIgnoreCase(s(ret, "status")))
                refunds.merge(i(ret, "order_id") + ":" + i(ret, "part_id"), n(ret, "refund_amount"), Double::sum);
            Map<Integer, List<JsonObject>> matched = new HashMap<>();
            for (JsonObject order : orders) {
                if (!isSuccessfulOrder(order) || !inRange(order, "created_at", from, to)) continue;
                if (!matchesDiscountFilters(order, promotionId, couponId, comboId)) continue;
                for (JsonObject item : items) if (i(item, "order_id") == i(order, "order_id")
                        && matchesDashboardLine(item, partBy.get(i(item, "part_id")), categoryId, brandId, partId))
                    matched.computeIfAbsent(i(order, "order_id"), k -> new ArrayList<>()).add(item);
            }
            double total = 0d;
            for (Map.Entry<Integer, List<JsonObject>> entry : matched.entrySet()) {
                JsonObject order = null;
                for (JsonObject candidate : orders) if (i(candidate, "order_id") == entry.getKey()) { order = candidate; break; }
                double orderGross = 0d, matchedGross = 0d, matchedRefund = 0d;
                for (JsonObject item : items) if (i(item, "order_id") == entry.getKey())
                    orderGross += n(item, "unit_price") * i(item, "quantity");
                for (JsonObject item : entry.getValue()) {
                    String key = entry.getKey() + ":" + i(item, "part_id");
                    double gross = n(item, "unit_price") * i(item, "quantity");
                    matchedGross += gross;
                    matchedRefund += refunds.getOrDefault(key, 0d);
                }
                double discount = order == null ? 0d : n(order, "discount_amount");
                double allocatedDiscount = orderGross > 0d ? discount * matchedGross / orderGross : 0d;
                total += Math.max(0d, matchedGross - allocatedDiscount - matchedRefund);
            }
            return total;
        } catch (Exception e) { e.printStackTrace(); return 0d; }
    }

    public int getTotalOrders(LocalDate from, LocalDate to, Integer categoryId,
            Integer brandId, Integer partId, Integer promotionId) {
        return getTotalOrders(from, to, categoryId, brandId, partId, promotionId, null, null);
    }

    public int getTotalOrders(LocalDate from, LocalDate to, Integer categoryId,
            Integer brandId, Integer partId, Integer promotionId, Integer couponId, Integer comboId) {
        try {
            List<JsonObject> orders = rows("orders"), items = rows("order_items"), parts = rows("parts");
            Map<Integer, JsonObject> partBy = index(parts, "part_id");
            int total = 0;
            for (JsonObject order : orders) {
                if (!inRange(order, "created_at", from, to)) continue;
                if (matchesOrderFilters(order, items, partBy, categoryId, brandId, partId, promotionId, couponId, comboId)) total++;
            }
            return total;
        } catch (Exception e) { e.printStackTrace(); return 0; }
    }

    public int getTotalPartsSold(LocalDate from, LocalDate to, Integer categoryId,
            Integer brandId, Integer partId, Integer promotionId) {
        return getTotalPartsSold(from, to, categoryId, brandId, partId, promotionId, null, null);
    }

    public int getTotalPartsSold(LocalDate from, LocalDate to, Integer categoryId,
            Integer brandId, Integer partId, Integer promotionId, Integer couponId, Integer comboId) {
        try {
            List<JsonObject> orders = rows("orders"), items = rows("order_items"), parts = rows("parts");
            Map<Integer, JsonObject> orderBy = index(orders, "order_id"), partBy = index(parts, "part_id");
            Map<String, Integer> returned = new HashMap<>();
            for (JsonObject ret : rows("product_returns")) if ("REFUNDED".equalsIgnoreCase(s(ret, "status")))
                returned.merge(i(ret, "order_id") + ":" + i(ret, "part_id"), i(ret, "quantity"), Integer::sum);
            int total = 0;
            for (JsonObject item : items) {
                JsonObject order = orderBy.get(i(item, "order_id"));
                if (order == null || !isSuccessfulOrder(order) || !inRange(order, "created_at", from, to)) continue;
                if (!matchesDiscountFilters(order, promotionId, couponId, comboId)) continue;
                if (!matchesDashboardLine(item, partBy.get(i(item, "part_id")), categoryId, brandId, partId)) continue;
                total += Math.max(0, i(item, "quantity") - returned.getOrDefault(i(item, "order_id") + ":" + i(item, "part_id"), 0));
            }
            return total;
        } catch (Exception e) { e.printStackTrace(); return 0; }
    }

    public Map<String, Double> getRevenueByCategory(LocalDate from, LocalDate to,
            Integer categoryId, Integer brandId, Integer partId, Integer promotionId) {
        return getRevenueByCategory(from, to, categoryId, brandId, partId, promotionId, null, null);
    }

    public Map<String, Double> getRevenueByCategory(LocalDate from, LocalDate to,
            Integer categoryId, Integer brandId, Integer partId, Integer promotionId, Integer couponId, Integer comboId) {
        Map<String, Double> result = new LinkedHashMap<>();
        try {
            Map<Integer, JsonObject> orders = index(rows("orders"), "order_id");
            Map<Integer, JsonObject> parts = index(rows("parts"), "part_id");
            Map<Integer, JsonObject> cats = index(rows("categories"), "category_id");
            Map<String, Double> refunds = new HashMap<>();
            for (JsonObject ret : rows("product_returns")) if ("REFUNDED".equalsIgnoreCase(s(ret, "status")))
                refunds.merge(i(ret, "order_id") + ":" + i(ret, "part_id"), n(ret, "refund_amount"), Double::sum);
            for (JsonObject item : rows("order_items")) {
                JsonObject order = orders.get(i(item, "order_id")), part = parts.get(i(item, "part_id"));
                if (order == null || !isSuccessfulOrder(order) || !inRange(order, "created_at", from, to)) continue;
                if (!matchesDiscountFilters(order, promotionId, couponId, comboId)) continue;
                if (!matchesDashboardLine(item, part, categoryId, brandId, partId)) continue;
                JsonObject cat = cats.get(i(part, "category_id"));
                String name = cat == null ? "Không rõ" : Objects.toString(s(cat, "category_name"), "Không rõ");
                String key = i(item, "order_id") + ":" + i(item, "part_id");
                double revenue = Math.max(0d, n(item, "unit_price") * i(item, "quantity") - refunds.getOrDefault(key, 0d));
                result.merge(name, revenue, Double::sum);
            }
        } catch (Exception e) { e.printStackTrace(); }
        return result;
    }

    public double getTotalRevenue(){return getTotalRevenue(null,null);}
    public double getTotalRevenue(LocalDate from,LocalDate to){
        try{Map<Integer,Double> refunds=new HashMap<>();for(JsonObject r:rows("product_returns"))if("REFUNDED".equals(s(r,"status")))refunds.merge(i(r,"order_id"),n(r,"refund_amount"),Double::sum);
            double total=0;for(JsonObject o:rows("orders"))if(isSuccessfulOrder(o)&&inRange(o,"created_at",from,to))total+=Math.max(0d,n(o,"final_amount")-refunds.getOrDefault(i(o,"order_id"),0d));return total;
        }catch(Exception e){e.printStackTrace();return 0;}
    }
    public int getTotalOrders(){return getTotalOrders(null,null);}
    public int getTotalOrders(LocalDate from,LocalDate to){try{int n=0;for(JsonObject o:rows("orders"))if(inRange(o,"created_at",from,to))n++;return n;}catch(Exception e){e.printStackTrace();return 0;}}
    public int getTotalPartsSold(){return getTotalPartsSold(null,null);}
    public int getTotalPartsSold(LocalDate from,LocalDate to){
        try{Map<String,Integer> returned=new HashMap<>();for(JsonObject r:rows("product_returns"))if("REFUNDED".equals(s(r,"status")))returned.merge(i(r,"order_id")+":"+i(r,"part_id"),i(r,"quantity"),Integer::sum);
            Map<Integer,JsonObject> orders=index(rows("orders"),"order_id");int total=0;for(JsonObject it:rows("order_items")){JsonObject o=orders.get(i(it,"order_id"));if(o!=null&&isSuccessfulOrder(o)&&inRange(o,"created_at",from,to))total+=Math.max(0,i(it,"quantity")-returned.getOrDefault(i(it,"order_id")+":"+i(it,"part_id"),0));}return total;
        }catch(Exception e){e.printStackTrace();return 0;}
    }
    public Map<String,Double> getRevenueByCategory(){return getRevenueByCategory(null,null);}
    public Map<String,Double> getRevenueByCategory(LocalDate from,LocalDate to){
        Map<String,Double> result=new LinkedHashMap<>();
        try{
            Map<Integer,JsonObject> orders=index(rows("orders"),"order_id"),parts=index(rows("parts"),"part_id"),cats=index(rows("categories"),"category_id");
            Map<String,Double> refunds=new HashMap<>();for(JsonObject r:rows("product_returns"))if("REFUNDED".equals(s(r,"status")))refunds.merge(i(r,"order_id")+":"+i(r,"part_id"),n(r,"refund_amount"),Double::sum);
            for(JsonObject it:rows("order_items")){JsonObject o=orders.get(i(it,"order_id")),p=parts.get(i(it,"part_id"));if(o==null||p==null||!isSuccessfulOrder(o)||!inRange(o,"created_at",from,to))continue;JsonObject c=cats.get(i(p,"category_id"));String name=c==null?"":s(c,"category_name");double revenue=Math.max(0d,n(it,"unit_price")*i(it,"quantity")-refunds.getOrDefault(i(it,"order_id")+":"+i(it,"part_id"),0d));result.merge(name,revenue,Double::sum);}
        }catch(Exception e){e.printStackTrace();}return result;
    }
    public Map<String,Integer> getTopSellingParts(){return getTopSellingParts(null,null);}
    public Map<String,Integer> getTopSellingParts(LocalDate from,LocalDate to){
        Map<String,Integer> result=new LinkedHashMap<>();try{Map<Integer,JsonObject> orders=index(rows("orders"),"order_id"),parts=index(rows("parts"),"part_id");Map<String,Integer> returned=new HashMap<>();for(JsonObject r:rows("product_returns"))if("REFUNDED".equals(s(r,"status")))returned.merge(i(r,"order_id")+":"+i(r,"part_id"),i(r,"quantity"),Integer::sum);Map<String,Integer> sums=new HashMap<>();for(JsonObject it:rows("order_items")){JsonObject o=orders.get(i(it,"order_id")),p=parts.get(i(it,"part_id"));if(o==null||p==null||!isSuccessfulOrder(o)||!inRange(o,"created_at",from,to))continue;String name=s(p,"part_name");sums.merge(name,Math.max(0,i(it,"quantity")-returned.getOrDefault(i(it,"order_id")+":"+i(it,"part_id"),0)),Integer::sum);}sums.entrySet().stream().sorted(Map.Entry.<String,Integer>comparingByValue().reversed()).limit(5).forEach(e->result.put(e.getKey(),e.getValue()));}catch(Exception e){e.printStackTrace();}return result;
    }
    public List<Map<String,Object>> getRecentOrders(int limit){return getRecentOrders(limit,null,null);}
    public List<Map<String,Object>> getRecentOrders(int limit,LocalDate from,LocalDate to){
        return getRecentOrders(limit, from, to, null, null, null, null);
    }
    public List<Map<String,Object>> getRecentOrders(int limit, LocalDate from, LocalDate to,
            Integer categoryId, Integer brandId, Integer partId, Integer promotionId) {
        return getRecentOrders(limit, from, to, categoryId, brandId, partId, promotionId, null, null);
    }

    public List<Map<String,Object>> getRecentOrders(int limit, LocalDate from, LocalDate to,
            Integer categoryId, Integer brandId, Integer partId, Integer promotionId, Integer couponId, Integer comboId){
        List<Map<String,Object>> result=new ArrayList<>();
        try{
            List<JsonObject> os=rows("orders"), returnRows=rows("product_returns"),
                    orderItems=rows("order_items"), parts=rows("parts");
            Map<Integer,JsonObject> partBy=index(parts,"part_id");
            Map<Integer,Double> refundedByOrder=new HashMap<>();
            Map<String,Double> refundedByOrderPart=new HashMap<>();
            Map<Integer,Set<String>> returnStates=new HashMap<>();
            for(JsonObject ret:returnRows){
                int orderId=i(ret,"order_id");String status=s(ret,"status");
                if("REFUNDED".equalsIgnoreCase(status)) {
                    refundedByOrder.merge(orderId,n(ret,"refund_amount"),Double::sum);
                    refundedByOrderPart.merge(orderId + ":" + i(ret,"part_id"), n(ret,"refund_amount"), Double::sum);
                }
                String label=null;
                if("PENDING".equalsIgnoreCase(status))label="Chờ duyệt";
                else if("APPROVED".equalsIgnoreCase(status))label="Đã duyệt - chờ nhận hàng";
                else if("RECEIVED".equalsIgnoreCase(status))label="Đã nhận hàng - chờ xử lý";
                else if("REFUNDED".equalsIgnoreCase(status))label="Đã hoàn tiền";
                else if("EXCHANGED".equalsIgnoreCase(status))label="Đã đổi hàng";
                else if("REJECTED".equalsIgnoreCase(status))label="Bị từ chối";
                if(label!=null)returnStates.computeIfAbsent(orderId,k->new LinkedHashSet<>()).add(label);
            }
            os.removeIf(o->!inRange(o,"created_at",from,to)
                    || !matchesOrderFilters(o,orderItems,partBy,categoryId,brandId,partId,promotionId,couponId,comboId));
            os.sort((a,b)->{LocalDateTime x=dt(a,"created_at"),y=dt(b,"created_at");return y==null?(x==null?0:-1):x==null?1:y.compareTo(x);});
            for(JsonObject o:os.stream().limit(Math.max(0,limit)).toList()){
                int orderId=i(o,"order_id");double refunded=refundedByOrder.getOrDefault(orderId,0d);
                Map<String,Object> m=new LinkedHashMap<>();
                m.put("orderId",orderId);m.put("orderCode",s(o,"order_code"));m.put("recipientName",s(o,"recipient_name"));
                boolean productFiltered = hasProductFilter(categoryId, brandId, partId);
                double matchedGross = 0d, matchedRefund = 0d, orderGross = 0d;
                for (JsonObject item : orderItems) if (i(item,"order_id") == orderId) {
                    double gross = n(item,"unit_price") * i(item,"quantity");
                    orderGross += gross;
                    JsonObject part = partBy.get(i(item,"part_id"));
                    if (matchesDashboardLine(item, part, categoryId, brandId, partId)) {
                        matchedGross += gross;
                        matchedRefund += refundedByOrderPart.getOrDefault(orderId + ":" + i(item,"part_id"), 0d);
                    }
                }
                double matchedDiscount = orderGross > 0d ? n(o,"discount_amount") * matchedGross / orderGross : 0d;
                double displayGross = productFiltered ? matchedGross : n(o,"final_amount");
                double displayRefund = productFiltered ? matchedRefund : refunded;
                double displayNet = productFiltered
                        ? Math.max(0d, matchedGross - matchedDiscount - matchedRefund)
                        : Math.max(0d, n(o,"final_amount") - refunded);
                m.put("finalAmount",displayGross);m.put("refundedAmount",displayRefund);
                m.put("netAmount",displayNet);
                LocalDateTime t=dt(o,"created_at");m.put("createdAt",t==null?null:Timestamp.valueOf(t));
                m.put("orderStatus",s(o,"order_status"));
                Set<String> states=returnStates.get(orderId);
                m.put("returnStatus",states==null||states.isEmpty()?"Không có":String.join(", ",states));
                List<Map<String,Object>> lineDetails=new ArrayList<>();int totalQty=0;
                for(JsonObject item:orderItems){
                    if(i(item,"order_id")!=orderId)continue;
                    JsonObject part=partBy.get(i(item,"part_id"));if(part==null)continue;
                    if (!matchesDashboardLine(item, part, categoryId, brandId, partId)) continue;
                    Map<String,Object> line=new LinkedHashMap<>();
                    line.put("partName",s(part,"part_name"));line.put("quantity",i(item,"quantity"));
                    line.put("serialNumber",s(item,"serial_number"));
                    lineDetails.add(line);totalQty+=i(item,"quantity");
                }
                m.put("items",lineDetails);m.put("itemCount",lineDetails.size());m.put("totalQuantity",totalQty);
                result.add(m);
            }
        }catch(Exception e){e.printStackTrace();}
        return result;
    }
    public List<Map<String,Object>> getTopSellingPartsDetail(int limit){return getTopSellingPartsDetail(limit,null,null);}
    /** Full top-selling detail with date/category/brand/name filters for dashboard drill-down and XLSX. */
    public List<Map<String, Object>> getTopSellingPartsFiltered(LocalDate from, LocalDate to,
            Integer categoryId, Integer brandId, String keyword) {
        return getTopSellingPartsFiltered(from, to, categoryId, brandId, null, null, keyword);
    }

    public List<Map<String, Object>> getTopSellingPartsFiltered(LocalDate from, LocalDate to,
            Integer categoryId, Integer brandId, Integer partId, Integer promotionId, String keyword) {
        return getTopSellingPartsFiltered(from, to, categoryId, brandId, partId, promotionId, null, null, keyword);
    }

    public List<Map<String, Object>> getTopSellingPartsFiltered(LocalDate from, LocalDate to,
            Integer categoryId, Integer brandId, Integer partId, Integer promotionId,
            Integer couponId, Integer comboId, String keyword) {
        List<Map<String, Object>> result = new ArrayList<>();
        try {
            List<JsonObject> orders = rows("orders"), items = rows("order_items"), parts = rows("parts");
            Map<Integer, JsonObject> orderBy = index(orders, "order_id");
            Map<Integer, JsonObject> partBy = index(parts, "part_id");
            Map<Integer, JsonObject> categoryBy = index(rows("categories"), "category_id");
            Map<Integer, JsonObject> brandBy = index(rows("brands"), "brand_id");
            Map<String, int[]> returnedQty = new HashMap<>();
            Map<String, Double> refundedAmount = new HashMap<>();
            for (JsonObject r : rows("product_returns")) {
                if (!"REFUNDED".equalsIgnoreCase(s(r, "status"))) continue;
                String key = i(r, "order_id") + ":" + i(r, "part_id");
                returnedQty.computeIfAbsent(key, k -> new int[1])[0] += i(r, "quantity");
                refundedAmount.merge(key, n(r, "refund_amount"), Double::sum);
            }
            class Aggregate { int qty; double revenue; JsonObject part; }
            Map<Integer, Aggregate> totals = new HashMap<>();
            String q = keyword == null ? "" : keyword.trim().toLowerCase(Locale.ROOT);
            for (JsonObject item : items) {
                JsonObject order = orderBy.get(i(item, "order_id"));
                JsonObject part = partBy.get(i(item, "part_id"));
                if (order == null || part == null) continue;
                String status = s(order, "order_status");
                if (!"DELIVERED".equalsIgnoreCase(status) && !"COMPLETED".equalsIgnoreCase(status)) continue;
                if (!inRange(order, "created_at", from, to)) continue;
                if (!matchesDiscountFilters(order, promotionId, couponId, comboId)) continue;
                int cat = i(part, "category_id"), brand = i(part, "brand_id");
                if (categoryId != null && categoryId > 0 && cat != categoryId) continue;
                if (brandId != null && brandId > 0 && brand != brandId) continue;
                if (partId != null && partId > 0 && i(part, "part_id") != partId) continue;
                String name = Objects.toString(s(part, "part_name"), "");
                String code = Objects.toString(s(part, "product_code"), "");
                if (!q.isEmpty() && !name.toLowerCase(Locale.ROOT).contains(q)
                        && !code.toLowerCase(Locale.ROOT).contains(q)) continue;
                String key = i(item, "order_id") + ":" + i(item, "part_id");
                int sold = Math.max(0, i(item, "quantity") - returnedQty.getOrDefault(key, new int[1])[0]);
                if (sold <= 0) continue;
                Aggregate a = totals.computeIfAbsent(i(part, "part_id"), k -> new Aggregate());
                a.part = part;
                a.qty += sold;
                a.revenue += Math.max(0d, n(item, "unit_price") * i(item, "quantity")
                        - refundedAmount.getOrDefault(key, 0d));
            }
            for (Aggregate a : totals.values()) {
                JsonObject part = a.part;
                JsonObject cat = categoryBy.get(i(part, "category_id"));
                JsonObject brand = brandBy.get(i(part, "brand_id"));
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("partId", i(part, "part_id"));
                row.put("partName", s(part, "part_name"));
                row.put("productCode", s(part, "product_code"));
                row.put("categoryName", cat == null ? "" : s(cat, "category_name"));
                row.put("brandName", brand == null ? "" : s(brand, "brand_name"));
                row.put("totalSold", a.qty);
                row.put("revenue", a.revenue);
                result.add(row);
            }
            result.sort((a, b) -> {
                int byQty = Integer.compare((Integer) b.get("totalSold"), (Integer) a.get("totalSold"));
                return byQty != 0 ? byQty : Double.compare((Double) b.get("revenue"), (Double) a.get("revenue"));
            });
        } catch (Exception e) {
            e.printStackTrace();
        }
        return result;
    }

    /** Inventory rows filtered by SKU or part name; used by the matching XLSX export. */
    public List<Object[]> getInventoryRowsFiltered(String keyword) throws Exception {
        List<Object[]> out = new ArrayList<>();
        Map<Integer, JsonObject> parts = index(rows("parts"), "part_id");
        String q = keyword == null ? "" : keyword.trim().toLowerCase(Locale.ROOT);
        Map<Integer, int[]> aggregate = new LinkedHashMap<>();
        for (JsonObject stock : rows("inventory")) {
            int partId = i(stock, "part_id");
            JsonObject part = parts.get(partId);
            if (part == null) continue;
            String name = Objects.toString(s(part, "part_name"), "");
            String code = Objects.toString(s(part, "product_code"), "");
            if (!q.isEmpty() && !name.toLowerCase(Locale.ROOT).contains(q)
                    && !code.toLowerCase(Locale.ROOT).contains(q)) continue;
            int[] values = aggregate.computeIfAbsent(partId, key -> new int[3]);
            values[0] += i(stock, "stock_quantity");
            values[1] += i(stock, "reserved_quantity");
            values[2] += i(stock, "damaged_quantity");
        }
        for (Map.Entry<Integer, int[]> entry : aggregate.entrySet()) {
            JsonObject part = parts.get(entry.getKey());
            int[] values = entry.getValue();
            out.add(new Object[]{s(part, "part_name"), values[0], values[1], values[2], Math.max(0, values[0] - values[1] - values[2])});
        }
        return out;
    }

    public List<Map<String,Object>> getTopSellingPartsDetail(int limit,LocalDate from,LocalDate to){
        List<Map<String,Object>> result=new ArrayList<>();
        try{
            Map<Integer,JsonObject> orders=index(rows("orders"),"order_id"),parts=index(rows("parts"),"part_id");Map<String,Integer> qty=new HashMap<>();Map<String,Double> rev=new HashMap<>();
            Map<String,Integer> returnedQty=new HashMap<>();Map<String,Double> refunded=new HashMap<>();for(JsonObject r:rows("product_returns"))if("REFUNDED".equals(s(r,"status"))){String k=i(r,"order_id")+":"+i(r,"part_id");returnedQty.merge(k,i(r,"quantity"),Integer::sum);refunded.merge(k,n(r,"refund_amount"),Double::sum);}
            for(JsonObject it:rows("order_items")){JsonObject o=orders.get(i(it,"order_id")),p=parts.get(i(it,"part_id"));if(o==null||p==null||!isSuccessfulOrder(o)||!inRange(o,"created_at",from,to))continue;String name=s(p,"part_name"),k=i(it,"order_id")+":"+i(it,"part_id");int sold=Math.max(0,i(it,"quantity")-returnedQty.getOrDefault(k,0));qty.merge(name,sold,Integer::sum);rev.merge(name,Math.max(0d,n(it,"unit_price")*i(it,"quantity")-refunded.getOrDefault(k,0d)),Double::sum);}
            List<String> names=new ArrayList<>(qty.keySet());names.sort((a,b)->Integer.compare(qty.get(b),qty.get(a)));for(String name:names.stream().limit(Math.max(0,limit)).toList()){Map<String,Object> m=new LinkedHashMap<>();m.put("partName",name);m.put("totalSold",qty.get(name));m.put("revenue",rev.getOrDefault(name,0d));result.add(m);}
        }catch(Exception e){e.printStackTrace();}return result;
    }
}
