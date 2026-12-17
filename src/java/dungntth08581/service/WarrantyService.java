package dungntth08581.service;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dungntth08581.dao.EWarrantiesDAO;
import dungntth08581.dao.WarrantyClaimLogsDAO;
import dungntth08581.dao.WarrantyClaimsDAO;
import fourSome.model.EWarranties;
import fourSome.model.WarrantyClaimLogs;
import fourSome.model.WarrantyClaims;
import fourSome.util.JsonTableAccess;
import fourSome.util.JsonUnitOfWork;
import java.text.SimpleDateFormat;
import java.util.*;

/** Warranty workflow backed by JSON tables only. */
public class WarrantyService {
    private final EWarrantiesDAO eWarrantiesDAO=new EWarrantiesDAO();
    private final WarrantyClaimsDAO claimsDAO=new WarrantyClaimsDAO();
    private final WarrantyClaimLogsDAO logsDAO=new WarrantyClaimLogsDAO();

    private static int n(JsonObject o,String k){try{return o==null||!o.has(k)||o.get(k).isJsonNull()?0:o.get(k).getAsInt();}catch(Exception e){return 0;}}
    private static String s(JsonObject o,String k){return o==null||!o.has(k)||o.get(k).isJsonNull()?null:o.get(k).getAsString();}
    private static Date date(JsonObject o,String k){try{String v=s(o,k);if(v==null)return null;try{return Date.from(java.time.Instant.parse(v));}catch(Exception e){return new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS").parse(v);}}catch(Exception e){return null;}}
    private static String iso(Date d){return d==null?null:new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS").format(d);}

    public List<HashMap<String,Object>> getBrandWarrantyPolicies() {
        List<HashMap<String,Object>> result=new ArrayList<>();
        try {
            for(JsonElement element:JsonTableAccess.rows("brands")){
                if(!element.isJsonObject())continue;
                JsonObject brand=element.getAsJsonObject();
                HashMap<String,Object> row=new HashMap<>();
                row.put("brandId",n(brand,"brand_id"));
                row.put("brandName",s(brand,"brand_name"));
                row.put("warrantyPolicy",s(brand,"warranty_policy"));
                row.put("warrantyExclusions",s(brand,"warranty_exclusions"));
                row.put("warrantyServiceCenter",s(brand,"warranty_service_center"));
                result.add(row);
            }
            result.sort(Comparator.comparing(x -> String.valueOf(x.get("brandName")),String.CASE_INSENSITIVE_ORDER));
        } catch(Exception ex){System.err.println("[WarrantyService.getBrandWarrantyPolicies] "+ex.getMessage());}
        return result;
    }

    public String setWarrantyPolicyForBrand(int staffId,int brandId,String policy,String exclusions,String serviceCenter) {
        if(brandId<=0)return "Hãng sản xuất không hợp lệ.";
        if(policy==null||policy.trim().length()<20||policy.trim().length()>3000)return "Quy định bảo hành phải từ 20 đến 3.000 ký tự.";
        if(exclusions==null||exclusions.trim().length()<10||exclusions.trim().length()>2000)return "Điều kiện từ chối bảo hành phải từ 10 đến 2.000 ký tự.";
        try(JsonUnitOfWork uow=JsonUnitOfWork.begin()){
            JsonObject brand=uow.find("brands","brand_id",brandId);
            if(brand==null)return "Không tìm thấy hãng sản xuất.";
            brand.addProperty("warranty_policy",policy.trim());
            brand.addProperty("warranty_exclusions",exclusions.trim());
            brand.addProperty("warranty_service_center",serviceCenter==null?"":serviceCenter.trim());
            brand.addProperty("warranty_policy_updated_at",java.time.LocalDateTime.now().toString());
            uow.commit("Update warranty policy for brand "+brandId);
            logStaffAudit(staffId,"UPDATE_BRAND_WARRANTY_POLICY","brands",brandId,"Cập nhật chính sách bảo hành theo hãng.");
            return null;
        }catch(Exception ex){ex.printStackTrace();return "Không lưu được chính sách bảo hành của hãng.";}
    }

    public String setWarrantyMonthsForCategory(int staffId,int categoryId,int warrantyMonths){
        if(categoryId<=0)return "Danh mục không hợp lệ."; if(warrantyMonths<0||warrantyMonths>120)return "Thời hạn bảo hành phải từ 0 đến 120 tháng.";
        try{JsonObject category=JsonTableAccess.find(JsonTableAccess.rows("categories"),"category_id",categoryId);if(category==null)return "Không tìm thấy danh mục #"+categoryId+".";int count=eWarrantiesDAO.updateWarrantyMonthsByCategory(categoryId,warrantyMonths);logStaffAudit(staffId,"UPDATE_WARRANTY_POLICY","parts",categoryId,"Cập nhật hạn bảo hành "+warrantyMonths+" tháng cho danh mục ("+count+" linh kiện)");return null;}
        catch(Exception e){e.printStackTrace();return "Lỗi khi cập nhật chính sách bảo hành.";}
    }
    public String setWarrantyMonthsForPart(int staffId,int partId,int warrantyMonths){
        if(partId<=0)return "Linh kiện không hợp lệ."; if(warrantyMonths<0||warrantyMonths>120)return "Thời hạn bảo hành phải từ 0 đến 120 tháng.";
        try{if(!eWarrantiesDAO.updateWarrantyMonthsByPart(partId,warrantyMonths))return "Không tìm thấy linh kiện #"+partId;logStaffAudit(staffId,"UPDATE_WARRANTY_POLICY","parts",partId,"Cập nhật hạn bảo hành "+warrantyMonths+" tháng");return null;}
        catch(Exception e){e.printStackTrace();return "Lỗi khi cập nhật chính sách bảo hành.";}
    }
    public List<EWarranties> issueWarrantiesForOrder(int orderId,Integer staffId)throws Exception{
        JsonObject order=JsonTableAccess.find(JsonTableAccess.rows("orders"),"order_id",orderId);
        if(order==null)throw new IllegalArgumentException("Không tìm thấy đơn hàng #"+orderId);
        String orderStatus=s(order,"order_status");
        if(!"COMPLETED".equalsIgnoreCase(orderStatus) && !"DELIVERED".equalsIgnoreCase(orderStatus))
            throw new IllegalStateException("Chỉ kích hoạt thời hạn bảo hành khi khách xác nhận nhận hàng hoặc đơn tự hoàn tất sau 5 ngày.");
        boolean paid=false;
        for(JsonElement paymentElement:JsonTableAccess.rows("payments")){
            JsonObject payment=paymentElement.getAsJsonObject();
            if(n(payment,"order_id")==orderId && "PAID".equalsIgnoreCase(s(payment,"payment_status"))){paid=true;break;}
        }
        if(!paid)throw new IllegalStateException("Đơn hàng chưa được thanh toán thành công, chưa thể kích hoạt bảo hành.");
        List<EWarranties> allForOrder=eWarrantiesDAO.findByOrderId(orderId);
        Set<String> issuedSerials=new HashSet<>();
        for(EWarranties w:allForOrder)if(w.getSerialNumber()!=null)issuedSerials.add(w.getSerialNumber().trim().toUpperCase(Locale.ROOT));
        int userId=n(order,"user_id");String orderCode=s(order,"order_code");
        Date start=date(order,"received_at");if(start==null)start=date(order,"delivered_at");if(start==null)start=new Date();
        String tag=new SimpleDateFormat("yyyyMMdd").format(start);
        List<EWarranties> issued=new ArrayList<>();int seq=allForOrder.size()+1;
        JsonArray items=JsonTableAccess.rows("order_items"),parts=JsonTableAccess.rows("parts");
        Map<String, Integer> realSoldSerialParts = new HashMap<>();
        for (JsonElement serialElement : JsonTableAccess.rows("part_serials")) {
            JsonObject serialRow = serialElement.getAsJsonObject();
            String serial = s(serialRow, "serial_number");
            if (serial != null && "SOLD".equalsIgnoreCase(s(serialRow, "status")))
                realSoldSerialParts.put(serial.trim().toUpperCase(Locale.ROOT), n(serialRow, "part_id"));
        }
        for(JsonElement e:items){
            JsonObject item=e.getAsJsonObject();if(n(item,"order_id")!=orderId)continue;
            JsonObject part=null;
            for(JsonElement pe:parts){JsonObject p=pe.getAsJsonObject();if(n(p,"part_id")==n(item,"part_id")){part=p;break;}}
            if(part==null)continue;
            int partId=n(part,"part_id"),qty=Math.max(1,n(item,"quantity")),months=n(part,"warranty_months");
            if(months<=0)months=12;
            Calendar cal=Calendar.getInstance();cal.setTime(start);cal.add(Calendar.MONTH,months);Date end=cal.getTime();
            List<String> serials=khanhnb08894.dao.PartSerialsDAO.splitSerials(s(item,"serial_number"));
            for(int i=0;i<qty;i++){
                // Chỉ phát hành phiếu cho serial thật đã được cấp trong kho; tuyệt đối không tự sinh serial giả.
                if (i >= serials.size()) continue;
                String serial = serials.get(i);
                String normalizedSerial = serial.trim().toUpperCase(Locale.ROOT);
                if (!Integer.valueOf(partId).equals(realSoldSerialParts.get(normalizedSerial))) continue;
                if(!issuedSerials.add(normalizedSerial))continue;
                EWarranties w=new EWarranties();w.setWarrantyCode("EW-"+tag+"-"+orderId+"-"+(seq++));
                w.setSerialNumber(serial);w.setPartId(partId);w.setOrderId(orderId);
                w.setStartDate(start);w.setEndDate(end);w.setStatus("ACTIVE");
                w.setDocumentUrl("/warranty-lookup?keyword="+w.getWarrantyCode());
                w.setWarrantyId(eWarrantiesDAO.insert(w));issued.add(w);
            }
        }
        if(issued.isEmpty()&&allForOrder.isEmpty())
            throw new IllegalStateException("Đơn hàng #"+orderId+" không có linh kiện để phát hành bảo hành.");
        if(!issued.isEmpty()&&userId>0)
            sendNotification(userId,"WARRANTY","Phát hành phiếu bảo hành điện tử","Đơn hàng "+orderCode+" đã kích hoạt thêm "+issued.size()+" phiếu bảo hành.","ORDER",orderId);
        if(staffId!=null&&!issued.isEmpty())
            logStaffAudit(staffId,"ISSUE_EWARRANTY","e_warranties",orderId,"Phát hành "+issued.size()+" phiếu bảo hành.");
        allForOrder.addAll(issued);
        return allForOrder;
    }
    /** Phát hành bảo hành cho serial thay thế sau khi yêu cầu đổi hàng đã được ghi nhận. */
    public List<EWarranties> issueWarrantiesForExchange(int returnId, Integer staffId) throws Exception {
        JsonObject ret = JsonTableAccess.find(JsonTableAccess.rows("product_returns"), "return_id", returnId);
        if (ret == null || !"EXCHANGED".equalsIgnoreCase(s(ret, "status")))
            throw new IllegalStateException("Yêu cầu đổi hàng chưa hoàn tất.");
        int orderId = n(ret, "order_id"), partId = n(ret, "part_id");
        JsonObject order = JsonTableAccess.find(JsonTableAccess.rows("orders"), "order_id", orderId);
        JsonObject part = JsonTableAccess.find(JsonTableAccess.rows("parts"), "part_id", partId);
        if (order == null || part == null) throw new IllegalStateException("Không tìm thấy đơn hàng hoặc linh kiện đổi.");
        if (!"COMPLETED".equalsIgnoreCase(s(order, "order_status"))
                && !"DELIVERED".equalsIgnoreCase(s(order, "order_status")))
            throw new IllegalStateException("Đơn hàng chưa được xác nhận nhận hàng.");
        boolean paid = false;
        for (JsonElement pe : JsonTableAccess.rows("payments")) {
            JsonObject payment = pe.getAsJsonObject();
            if (n(payment, "order_id") == orderId && "PAID".equalsIgnoreCase(s(payment, "payment_status"))) {
                paid = true; break;
            }
        }
        if (!paid) throw new IllegalStateException("Đơn hàng chưa thanh toán thành công.");

        List<String> newSerials = khanhnb08894.dao.PartSerialsDAO.splitSerials(s(ret, "exchange_serial_number"));
        if (newSerials.isEmpty()) return new ArrayList<>();
        EWarranties oldWarranty = null;
        for (String oldSerial : khanhnb08894.dao.PartSerialsDAO.splitSerials(s(ret, "serial_number"))) {
            oldWarranty = eWarrantiesDAO.findBySerialNumber(oldSerial);
            if (oldWarranty != null) break;
        }
        String exchangedAt = s(ret, "exchanged_at");
        Date start = null;
        try { start = Date.from(java.time.LocalDateTime.parse(exchangedAt).atZone(java.time.ZoneId.systemDefault()).toInstant()); }
        catch (Exception ignored) { start = new Date(); }
        Date end = oldWarranty == null ? null : oldWarranty.getEndDate();
        if (end == null || end.before(start)) {
            int months = n(part, "warranty_months");
            if (months <= 0) months = 12;
            Calendar calendar = Calendar.getInstance();
            calendar.setTime(start); calendar.add(Calendar.MONTH, months); end = calendar.getTime();
        }

        List<EWarranties> issued = new ArrayList<>();
        String tag = new SimpleDateFormat("yyyyMMdd").format(start);
        int sequence = eWarrantiesDAO.findByOrderId(orderId).size() + 1;
        for (String serial : newSerials) {
            if (eWarrantiesDAO.findBySerialNumber(serial) != null) continue;
            EWarranties warranty = new EWarranties();
            warranty.setWarrantyCode("EW-EX-" + tag + "-" + returnId + "-" + sequence++);
            warranty.setSerialNumber(serial); warranty.setPartId(partId); warranty.setOrderId(orderId);
            warranty.setStartDate(start); warranty.setEndDate(end); warranty.setStatus("ACTIVE");
            warranty.setDocumentUrl("/warranty-lookup?keyword=" + serial);
            warranty.setWarrantyId(eWarrantiesDAO.insert(warranty));
            issued.add(warranty);
        }
        if (staffId != null && !issued.isEmpty())
            logStaffAudit(staffId, "ISSUE_EXCHANGE_WARRANTY", "e_warranties", returnId,
                    "Phát hành " + issued.size() + " phiếu bảo hành cho serial đổi hàng.");
        return issued;
    }

    private java.time.LocalDate warrantyLocalDate(Date value) {
        return value == null ? null : value.toInstant().atZone(java.time.ZoneId.systemDefault()).toLocalDate();
    }

    private boolean isWarrantyDateRangeValid(Date start, Date end, Date now) {
        if (start == null || end == null || now == null) return false;
        java.time.LocalDate today = warrantyLocalDate(now);
        java.time.LocalDate startDay = warrantyLocalDate(start);
        java.time.LocalDate endDay = warrantyLocalDate(end);
        // Ngày kết thúc được tính trọn ngày, không hết hạn ngay từ 00:00 đầu ngày đó.
        return !today.isBefore(startDay) && !today.isAfter(endDay);
    }

    public List<HashMap<String,Object>> lookupPublicWarranty(String keyword){
        if(keyword==null||keyword.trim().isEmpty())return new ArrayList<>();
        List<HashMap<String,Object>> rows=eWarrantiesDAO.searchPublic(keyword.trim());
        Date now=new Date();
        for(HashMap<String,Object> row:rows){
            Date start=(Date)row.get("startDate");
            Date end=(Date)row.get("endDate");
            boolean active="ACTIVE".equalsIgnoreCase((String)row.get("status"));
            boolean valid=active&&isWarrantyDateRangeValid(start,end,now);
            row.put("isValid",valid);
            java.time.LocalDate today=warrantyLocalDate(now);
            row.put("warrantyState",!active?"Phiếu bảo hành không còn hiệu lực":start==null?"Thiếu ngày bắt đầu bảo hành":today.isBefore(warrantyLocalDate(start))?"Chưa đến ngày hiệu lực":end==null?"Thiếu ngày kết thúc bảo hành":today.isAfter(warrantyLocalDate(end))?"Đã hết hạn bảo hành":"Đang được bảo hành");
        }
        return rows;
    }
    /** Tự bù phiếu còn thiếu khi tra cứu serial của đơn đã giao; không phát hành trước khi giao. */
    public boolean ensureWarrantyForSoldSerial(String serial){
        if(serial==null||serial.trim().isEmpty())return false;
        try{
            int orderId=0;
            for(JsonElement e:JsonTableAccess.rows("order_items")){
                JsonObject item=e.getAsJsonObject();
                for(String sn:khanhnb08894.dao.PartSerialsDAO.splitSerials(s(item,"serial_number"))){
                    if(serial.trim().equalsIgnoreCase(sn)){orderId=n(item,"order_id");break;}
                }
                if(orderId>0)break;
            }
            if(orderId<=0)return false;
            JsonObject order=JsonTableAccess.find(JsonTableAccess.rows("orders"),"order_id",orderId);
            if(order==null)return false;
            String st=s(order,"order_status");
            if(!"DELIVERED".equalsIgnoreCase(st) && !"COMPLETED".equalsIgnoreCase(st))return false;
            issueWarrantiesForOrder(orderId,null);
            return eWarrantiesDAO.findByOrderId(orderId).stream().anyMatch(w->serial.trim().equalsIgnoreCase(w.getSerialNumber()));
        }catch(Exception e){e.printStackTrace();return false;}
    }
    public HashMap<String,Object> lookupPartPolicy(String keyword){return keyword==null||keyword.trim().isEmpty()?null:eWarrantiesDAO.findPartWarrantyPolicy(keyword.trim());}
    /** Gợi ý serial thật của các linh kiện trong đơn hàng thuộc tài khoản đang đăng nhập. */
    public List<HashMap<String,Object>> getUserSerialSuggestions(int userId) {
        List<HashMap<String,Object>> result = new ArrayList<>();
        try {
            Map<Integer,JsonObject> ownedOrders = new HashMap<>();
            for (JsonElement e : JsonTableAccess.rows("orders")) {
                if (!e.isJsonObject()) continue;
                JsonObject order = e.getAsJsonObject();
                if (n(order,"user_id") == userId && !"CANCELLED".equalsIgnoreCase(s(order,"order_status")))
                    ownedOrders.put(n(order,"order_id"), order);
            }
            Map<Integer,JsonObject> parts = new HashMap<>();
            for (JsonElement e : JsonTableAccess.rows("parts")) if (e.isJsonObject()) {
                JsonObject part=e.getAsJsonObject(); parts.put(n(part,"part_id"),part);
            }
            Map<String,Integer> soldSerials = new HashMap<>();
            for (JsonElement e : JsonTableAccess.rows("part_serials")) if (e.isJsonObject()) {
                JsonObject serial=e.getAsJsonObject();
                if ("SOLD".equalsIgnoreCase(s(serial,"status")) && s(serial,"serial_number")!=null)
                    soldSerials.put(s(serial,"serial_number").trim().toUpperCase(Locale.ROOT), n(serial,"part_id"));
            }
            Set<String> added = new HashSet<>();
            for (JsonElement e : JsonTableAccess.rows("order_items")) {
                if (!e.isJsonObject()) continue;
                JsonObject item=e.getAsJsonObject();
                if (!ownedOrders.containsKey(n(item,"order_id"))) continue;
                int partId=n(item,"part_id"); JsonObject part=parts.get(partId);
                if (part==null) continue;
                for (String serial : khanhnb08894.dao.PartSerialsDAO.splitSerials(s(item,"serial_number"))) {
                    String key=serial.trim().toUpperCase(Locale.ROOT);
                    if (!Integer.valueOf(partId).equals(soldSerials.get(key)) || !added.add(key)) continue;
                    HashMap<String,Object> row=new HashMap<>();
                    row.put("serialNumber",serial); row.put("partName",s(part,"part_name"));
                    row.put("productCode",s(part,"product_code")); result.add(row);
                }
            }
            result.sort(Comparator.comparing(x -> String.valueOf(x.get("partName"))+" "+String.valueOf(x.get("serialNumber")), String.CASE_INSENSITIVE_ORDER));
        } catch (Exception ex) {
            System.err.println("[WarrantyService.getUserSerialSuggestions] "+ex.getMessage());
        }
        return result;
    }

    public List<HashMap<String,Object>> getUserWarranties(int userId){
        List<HashMap<String,Object>> rows=eWarrantiesDAO.findByUserId(userId);
        rows.removeIf(row -> {
            Object rawId=row.get("warrantyId");
            if (!(rawId instanceof Number)) return true;
            EWarranties warranty=eWarrantiesDAO.findById(((Number)rawId).intValue());
            Date now = new Date();
            return warranty==null || !"ACTIVE".equalsIgnoreCase(warranty.getStatus())
                    || !isWarrantyDateRangeValid(warranty.getStartDate(),warranty.getEndDate(),now)
                    || !isWarrantyOwnedByUser(warranty.getWarrantyId(),userId);
        });
        return rows;
    }

    private boolean isWeakWarrantyDescription(String value) {
        if (value == null || value.trim().length() < 15) return true;
        String text = value.trim().toLowerCase(Locale.ROOT);
        if (Set.of("test test test", "không biết", "khong biet", "abc abc abc", "asdfasdfasdf").contains(text)) return true;
        boolean same = true;
        for (int i = 1; i < text.length(); i++) if (text.charAt(i) != text.charAt(0)) { same = false; break; }
        return same;
    }

    public String createClaim(int userId,int warrantyId,String faultDescription){
        return createClaim(userId,warrantyId,"Lỗi khác",faultDescription,"", "", "");
    }

    public String createClaim(int userId,int warrantyId,String faultCategory,String faultDescription,
            String appointmentMethod,String appointmentDate,String appointmentSlot){
        if(faultCategory==null||!Set.of(
                "Không lên nguồn / Mất kết nối","Lỗi hiển thị / Màn hình xanh","Quá nhiệt / Quạt kêu to","Lỗi phím bấm / Cảm biến","Lỗi khác",
                "Không nhận CPU/không boot","Quá nhiệt/sập nguồn","Lỗi chân tiếp xúc/nhân xử lý",
                "Không POST/không nhận linh kiện","Lỗi cổng/khe kết nối","Lỗi nguồn/VRM",
                "Không nhận RAM/không boot","Lỗi bộ nhớ/BSOD","Không chạy đúng xung/XMP",
                "Không lên hình/không nhận VGA","Lỗi đồ họa/artefact","Quá nhiệt/quạt VGA",
                "Không nhận ổ/không truy cập","Lỗi đọc ghi/SMART","Tốc độ lưu trữ bất thường",
                "Nguồn không ổn định/tiếng ồn","Mùi khét/quá nhiệt",
                "Lỗi nút nguồn/cổng kết nối","Lỗi quạt/đèn RGB","Móp méo/khung vỏ",
                "Quá nhiệt/không tản nhiệt","Lỗi bơm/quạt","Rò rỉ nước",
                "Không lên hình/mất tín hiệu","Sọc/điểm chết/nhấp nháy","Lỗi màu/độ sáng",
                "Không nhận phím/liệt phím","Double typing/loạn phím","Không nhận chuột/cảm biến",
                "Lỗi nút/cuộn/scroll","Lỗi âm thanh/micro","Lỗi đèn/cổng kết nối").contains(faultCategory))
            return "Vui lòng chọn nhóm lỗi hợp lệ.";
        if(isWeakWarrantyDescription(faultDescription))
            return "Ghi chú chi tiết phải có ít nhất 15 ký tự và mô tả rõ tình trạng lỗi.";
        if(appointmentMethod==null||!Set.of("STORE","COURIER").contains(appointmentMethod))
            return "Vui lòng chọn hình thức bảo hành.";
        if(appointmentDate==null||appointmentDate.isBlank()||appointmentSlot==null||appointmentSlot.isBlank())
            return "Vui lòng chọn ngày và khung giờ dự kiến.";
        try { if(java.time.LocalDate.parse(appointmentDate).isBefore(java.time.LocalDate.now())) return "Ngày hẹn không được ở quá khứ."; }
        catch(Exception invalidDate){ return "Ngày hẹn không hợp lệ."; }
        EWarranties w=eWarrantiesDAO.findById(warrantyId);if(w==null)return "Không tìm thấy phiếu bảo hành.";
        if(!isWarrantyOwnedByUser(warrantyId,userId))return "Chỉ được gửi yêu cầu cho Serial thuộc đơn hàng đã hoàn thành của chính bạn.";
        Date now = new Date();
        if(!"ACTIVE".equalsIgnoreCase(w.getStatus())
                ||!isWarrantyDateRangeValid(w.getStartDate(),w.getEndDate(),now))return "Phiếu bảo hành chưa đến ngày hiệu lực, đã hết hạn hoặc không còn hiệu lực.";
        if(claimsDAO.hasActiveClaim(warrantyId))return "Phiếu bảo hành này đang có một yêu cầu khác chưa hoàn tất.";
        try{
            WarrantyClaims c=new WarrantyClaims();c.setWarrantyId(warrantyId);c.setUserId(userId);
            c.setFaultDescription(faultCategory + ": " + faultDescription.trim());c.setStatus("PENDING");c.setCreatedAt(new Date());
            int id=claimsDAO.insert(c);
            try(JsonUnitOfWork uow=JsonUnitOfWork.begin()){
                JsonObject row=uow.find("warranty_claims","claim_id",id);
                if(row==null)throw new IllegalStateException("Không tìm thấy phiếu yêu cầu vừa tạo.");
                row.addProperty("fault_category",faultCategory);
                row.addProperty("fault_notes",faultDescription.trim());
                row.addProperty("appointment_method",appointmentMethod);
                row.addProperty("appointment_date",appointmentDate);
                row.addProperty("appointment_slot",appointmentSlot);
                row.addProperty("policy_confirmed",true);
                uow.commit("Save warranty appointment and customer confirmation for claim "+id);
            }
            addClaimLog(id,"PENDING","Khách hàng gửi yêu cầu bảo hành. Nhóm lỗi: "+faultCategory+". Lịch hẹn: "+appointmentDate+" - "+appointmentSlot,userId);
            sendNotification(userId,"WARRANTY","Đã tiếp nhận yêu cầu bảo hành #"+id,"Yêu cầu bảo hành cho phiếu "+w.getWarrantyCode()+" đã được gửi thành công.","WARRANTY_CLAIM",id);return null;
        }catch(Exception e){e.printStackTrace();return "Lỗi khi tạo yêu cầu bảo hành: "+e.getMessage();}
    }
    public String receiveAndInspectClaim(int claimId,int staffId,String receivedCondition,boolean eligible,String rejectionReason){
        WarrantyClaims c=claimsDAO.findById(claimId);if(c==null)return "Không tìm thấy yêu cầu bảo hành #"+claimId;
        if(!"PENDING".equalsIgnoreCase(c.getStatus())&&!"RECEIVED".equalsIgnoreCase(c.getStatus()))return "Trạng thái hiện tại không thể tiếp nhận/duyệt lại.";
        if(receivedCondition==null||receivedCondition.trim().isEmpty())return "Vui lòng ghi nhận tình trạng linh kiện khi tiếp nhận.";
        if(!eligible&&(rejectionReason==null||rejectionReason.trim().isEmpty()))return "Bắt buộc nhập lý do khi từ chối bảo hành.";
        c.setReceivedCondition(receivedCondition.trim());c.setHandledBy(staffId);c.setStatus(eligible?"APPROVED":"REJECTED");
        if(!eligible){c.setRejectionReason(rejectionReason.trim());c.setCompletedAt(new Date());}else c.setRejectionReason(null);
        String note=eligible?"Tiếp nhận ("+receivedCondition.trim()+") – Đủ điều kiện bảo hành.":"Từ chối bảo hành. Tình trạng: "+receivedCondition.trim()+". Lý do: "+rejectionReason.trim();
        return saveClaimTransition(c,staffId,note,"Yêu cầu bảo hành #"+claimId+(eligible?" đã được duyệt":" bị từ chối"),note);
    }
    public String sendToServiceCenter(int claimId,int staffId,String serviceCenterName,String note){
        WarrantyClaims c=claimsDAO.findById(claimId);if(c==null)return "Không tìm thấy yêu cầu bảo hành #"+claimId;
        if(!"APPROVED".equalsIgnoreCase(c.getStatus()))return "Chỉ chuyển trung tâm bảo hành khi yêu cầu đã được duyệt.";
        if(serviceCenterName==null||serviceCenterName.trim().isEmpty())return "Vui lòng nhập tên trung tâm bảo hành / hãng.";
        c.setServiceCenterName(serviceCenterName.trim());c.setHandledBy(staffId);c.setStatus("AT_SERVICE_CENTER");
        String log="Chuyển đến trung tâm bảo hành: "+serviceCenterName.trim()+(note==null||note.isBlank()?"":" – "+note.trim());
        return saveClaimTransition(c,staffId,log,"Cập nhật bảo hành #"+claimId,log);
    }
    public String updateProgress(int claimId,int staffId,String newStatus,String note){
        WarrantyClaims c=claimsDAO.findById(claimId);if(c==null)return "Không tìm thấy yêu cầu bảo hành #"+claimId;
        if("COMPLETED".equalsIgnoreCase(c.getStatus())||"REJECTED".equalsIgnoreCase(c.getStatus()))return "Yêu cầu bảo hành đã đóng, không thể cập nhật tiến độ.";
        if(note==null||note.trim().isEmpty())return "Vui lòng nhập ghi chú tiến độ.";
        if(!Set.of("AT_SERVICE_CENTER","REPAIRING","WAITING_PARTS","REPAIRED","REPLACED").contains(newStatus))return "Trạng thái tiến độ không hợp lệ.";
        c.setStatus(newStatus);c.setHandledBy(staffId);return saveClaimTransition(c,staffId,note.trim(),"Cập nhật tiến độ bảo hành #"+claimId,note.trim());
    }
    public String recordResolution(int claimId,int staffId,boolean isReplacement,String replacementSerial,String resolutionNote){
        WarrantyClaims c=claimsDAO.findById(claimId);if(c==null)return "Không tìm thấy yêu cầu bảo hành #"+claimId;
        if(Set.of("COMPLETED","REJECTED").contains(c.getStatus()))return "Yêu cầu bảo hành đã đóng.";
        if(resolutionNote==null||resolutionNote.trim().isEmpty())return "Vui lòng nhập ghi chú kết quả sửa chữa / đổi mới.";
        if(isReplacement&&(replacementSerial==null||replacementSerial.trim().isEmpty()))return "Vui lòng nhập số Serial linh kiện đổi mới.";
        if(isReplacement)return recordReplacementResolution(c,staffId,replacementSerial.trim(),resolutionNote.trim());
        c.setHandledBy(staffId);c.setResolutionNote(resolutionNote.trim());c.setStatus("REPAIRED");
        try{if(!claimsDAO.update(c))return "Không cập nhật được yêu cầu bảo hành.";
            String note="Đã sửa chữa xong. "+resolutionNote.trim();
            addClaimLog(claimId,c.getStatus(),note,staffId);sendNotification(c.getUserId(),"WARRANTY","Có kết quả bảo hành #"+claimId,note,"WARRANTY_CLAIM",claimId);
            logStaffAudit(staffId,"WARRANTY_RESOLUTION","warranty_claims",claimId,note);return null;
        }catch(Exception e){e.printStackTrace();return "Lỗi khi cập nhật kết quả bảo hành: "+e.getMessage();}
    }
    private String recordReplacementResolution(WarrantyClaims claim, int staffId, String replacementSerial, String resolutionNote) {
        int claimId = claim.getClaimId();
        String note = "Đổi mới linh kiện (Serial mới: " + replacementSerial + "). " + resolutionNote;
        try (JsonUnitOfWork uow = JsonUnitOfWork.begin()) {
            JsonObject claimRow = uow.find("warranty_claims", "claim_id", claimId);
            if (claimRow == null) return "Không tìm thấy yêu cầu bảo hành.";
            String currentStatus = s(claimRow, "status");
            if (!"APPROVED".equalsIgnoreCase(currentStatus) && !"AT_SERVICE_CENTER".equalsIgnoreCase(currentStatus))
                return "Yêu cầu không ở trạng thái được phép đổi mới.";
            JsonObject warranty = uow.find("e_warranties", "warranty_id", n(claimRow, "warranty_id"));
            if (warranty == null) return "Không tìm thấy phiếu bảo hành điện tử.";
            int partId = n(warranty, "part_id");
            String oldSerialNumber = s(warranty, "serial_number");
            if (oldSerialNumber == null || oldSerialNumber.isBlank()) return "Phiếu bảo hành chưa gắn Serial cũ.";
            JsonObject oldSerial = null, newSerial = null;
            for (JsonElement element : uow.table("part_serials")) {
                if (!element.isJsonObject()) continue;
                JsonObject serial = element.getAsJsonObject();
                if (n(serial, "part_id") != partId) continue;
                String serialNo = s(serial, "serial_number");
                if (serialNo == null) continue;
                if (serialNo.equalsIgnoreCase(oldSerialNumber)) oldSerial = serial;
                if (serialNo.equalsIgnoreCase(replacementSerial)) newSerial = serial;
            }
            if (oldSerial == null || !"SOLD".equalsIgnoreCase(s(oldSerial, "status")))
                return "Serial cũ không còn ở trạng thái Đã bán; không thể ghi nhận đổi bảo hành.";
            if (newSerial == null || !"IN_STOCK".equalsIgnoreCase(s(newSerial, "status")))
                return "Serial mới không thuộc linh kiện này hoặc không còn ở trạng thái IN_STOCK.";
            if (replacementSerial.equalsIgnoreCase(oldSerialNumber))
                return "Serial mới phải khác Serial cũ.";

            JsonObject inventory = uow.find("inventory", "part_id", partId);
            if (inventory == null) return "Không tìm thấy tồn kho của linh kiện đổi mới.";
            int stock = n(inventory, "stock_quantity");
            int reserved = n(inventory, "reserved_quantity");
            int damaged = n(inventory, "damaged_quantity");
            if (stock - reserved - damaged <= 0) return "Không còn tồn kho khả dụng để đổi mới.";

            // Hàng lỗi khách trả về trở thành tồn vật lý DAMAGED; Serial mới được xuất bán.
            oldSerial.addProperty("status", "DAMAGED");
            oldSerial.addProperty("updated_at", java.time.LocalDateTime.now().toString());
            oldSerial.addProperty("condition_note", "Thu hồi linh kiện lỗi trong quy trình đổi bảo hành.");
            newSerial.addProperty("status", "SOLD");
            newSerial.addProperty("updated_at", java.time.LocalDateTime.now().toString());
            inventory.addProperty("damaged_quantity", damaged + 1);
            inventory.addProperty("updated_at", java.time.LocalDateTime.now().toString());
            if (!claimRow.has("original_serial_number") || claimRow.get("original_serial_number").isJsonNull()
                    || s(claimRow, "original_serial_number") == null || s(claimRow, "original_serial_number").isBlank()) {
                claimRow.addProperty("original_serial_number", oldSerialNumber);
            }
            warranty.addProperty("serial_number", replacementSerial);
            claimRow.addProperty("status", "REPLACED");
            claimRow.addProperty("handled_by", staffId);
            claimRow.addProperty("resolution_note", resolutionNote);
            claimRow.addProperty("replacement_serial_number", replacementSerial);

            JsonObject tx = new JsonObject();
            tx.addProperty("part_id", partId);
            tx.addProperty("transaction_type", "WARRANTY_EXCHANGE");
            tx.addProperty("quantity_change", 0);
            tx.addProperty("quantity_before", stock);
            tx.addProperty("quantity_after", stock);
            tx.addProperty("reference_type", "WARRANTY");
            tx.addProperty("reference_id", claimId);
            tx.addProperty("reason", "Thu hồi Serial lỗi " + oldSerialNumber + " (DAMAGED), cấp Serial mới " + replacementSerial + ".");
            tx.addProperty("created_by", staffId);
            tx.addProperty("created_at", java.time.LocalDateTime.now().toString());
            tx.addProperty("status", "ACTIVE");
            uow.insert("inventory_transactions", "transaction_id", tx);

            JsonObject log = new JsonObject();
            log.addProperty("claim_id", claimId);
            log.addProperty("status", "REPLACED");
            log.addProperty("note", note);
            log.addProperty("updated_by", staffId);
            log.addProperty("created_at", java.time.LocalDateTime.now().toString());
            uow.insert("warranty_claim_logs", "log_id", log);
            uow.commit("Warranty exchange claim " + claimId + " with serial " + replacementSerial);
        } catch (Exception ex) {
            ex.printStackTrace();
            return "Không thể ghi nhận đổi bảo hành: " + ex.getMessage();
        }
        sendNotification(claim.getUserId(), "WARRANTY", "Có kết quả bảo hành #" + claimId, note, "WARRANTY_CLAIM", claimId);
        logStaffAudit(staffId, "WARRANTY_RESOLUTION", "warranty_claims", claimId, note);
        return null;
    }

    public String completeClaim(int claimId,int staffId,String finalNote){
        WarrantyClaims c=claimsDAO.findById(claimId);if(c==null)return "Không tìm thấy yêu cầu bảo hành #"+claimId;
        if(!"REPAIRED".equalsIgnoreCase(c.getStatus())&&!"REPLACED".equalsIgnoreCase(c.getStatus()))return "Cần ghi nhận kết quả sửa chữa hoặc đổi mới trước khi hoàn tất.";
        c.setHandledBy(staffId);c.setStatus("COMPLETED");c.setCompletedAt(new Date());
        String note=finalNote!=null&&!finalNote.trim().isEmpty()?finalNote.trim():"Đã bàn giao linh kiện bảo hành cho khách hàng.";
        return saveClaimTransition(c,staffId,note,"Hoàn tất bảo hành #"+claimId,note);
    }
    public List<HashMap<String,Object>> getUserClaimHistory(int userId){return claimsDAO.findWithDetails(userId,null);}
    public List<HashMap<String,Object>> getAdminClaims(String statusFilter){return claimsDAO.findWithDetails(null,statusFilter);}
    public List<HashMap<String,Object>> getClaimLogs(int claimId){return logsDAO.findByClaimIdWithUser(claimId);}

    private String saveClaimTransition(WarrantyClaims c,int staffId,String logNote,String title,String content){
        try{if(!claimsDAO.update(c))return "Không cập nhật được yêu cầu bảo hành.";addClaimLog(c.getClaimId(),c.getStatus(),logNote,staffId);
            sendNotification(c.getUserId(),"WARRANTY",title,content,"WARRANTY_CLAIM",c.getClaimId());
            logStaffAudit(staffId,"UPDATE_WARRANTY_"+c.getStatus(),"warranty_claims",c.getClaimId(),logNote);return null;
        }catch(Exception e){e.printStackTrace();return "Lỗi khi cập nhật yêu cầu bảo hành: "+e.getMessage();}
    }
    private void addClaimLog(int claimId,String status,String note,Integer userId){
        WarrantyClaimLogs log=new WarrantyClaimLogs();log.setClaimId(claimId);log.setStatus(status);log.setNote(note);log.setUpdatedBy(userId);log.setCreatedAt(new Date());logsDAO.insert(log);
    }
    private boolean isWarrantyOwnedByUser(int warrantyId,int userId){
        try{for(JsonElement e:JsonTableAccess.rows("e_warranties")){JsonObject w=e.getAsJsonObject();if(n(w,"warranty_id")!=warrantyId)continue;
            for(JsonElement oe:JsonTableAccess.rows("orders")){JsonObject o=oe.getAsJsonObject();if(n(o,"order_id")==n(w,"order_id")&&n(o,"user_id")==userId
                    && ("COMPLETED".equalsIgnoreCase(s(o,"order_status"))
                    || "DELIVERED".equalsIgnoreCase(s(o,"order_status"))))return true;}}}catch(Exception e){e.printStackTrace();}return false;
    }
    private void sendNotification(int userId,String type,String title,String content,String refType,int refId){
        try{JsonObject o=new JsonObject();o.addProperty("user_id",userId);o.addProperty("notification_type",type);o.addProperty("title",title);o.addProperty("content",content);
            o.addProperty("channel","IN_APP");o.addProperty("reference_type",refType);o.addProperty("reference_id",refId);o.addProperty("status","SENT");o.addProperty("is_read",false);
            o.addProperty("created_at",java.time.Instant.now().toString());o.addProperty("sent_at",java.time.Instant.now().toString());JsonTableAccess.insert("notifications","notification_id",o,"Warranty notification");
        }catch(Exception e){e.printStackTrace();}
    }
    private void logStaffAudit(int staffId,String action,String targetTable,int targetId,String desc){
        try{JsonObject o=new JsonObject();o.addProperty("staff_id",staffId);o.addProperty("action",action);o.addProperty("target_table",targetTable);o.addProperty("target_id",targetId);
            o.addProperty("description",desc);o.addProperty("created_at",java.time.Instant.now().toString());o.addProperty("status","ACTIVE");JsonTableAccess.insert("staff_audit_logs","audit_id",o,"Warranty audit");}
        catch(Exception e){e.printStackTrace();}
    }
}
