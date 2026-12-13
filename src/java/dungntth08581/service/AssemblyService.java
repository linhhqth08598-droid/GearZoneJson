package dungntth08581.service;

import fourSome.util.Constants;
import javax.imageio.*;
import javax.imageio.stream.MemoryCacheImageOutputStream;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import jakarta.servlet.http.Part;
import linhhqth08598.service.NotificationService;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * Module D – Dịch vụ lắp ráp PC (Đợt D1: UC 251–255).
 * 251 đăng ký dịch vụ · 252 tại cửa hàng · 253 giao PC đã lắp · 254 đặt lịch · 255 xác nhận lịch.
 * Trạng thái (CHECK trong DB): SCHEDULED → CONFIRMED → IN_PROGRESS → TESTING → COMPLETED → HANDED_OVER, hoặc CANCELLED.
 */
public class AssemblyService {

    public static final String AT_STORE = "AT_STORE", DELIVER = "DELIVER_ASSEMBLED",
            CLEANING = "PC_CLEANING", PASTE = "THERMAL_PASTE_REPLACEMENT";

    /** Phí dịch vụ (giả định, đổi ở đây nếu cửa hàng có bảng giá khác). */
    public static double feeOf(String type) {
        if (AT_STORE.equals(type)) return 150000;
        if (DELIVER.equals(type)) return 250000;
        if (CLEANING.equals(type)) return 100000;
        if (PASTE.equals(type)) return 120000;
        return -1;
    }

    /** Từ ngữ hiển thị theo loại dịch vụ: lắp ráp / vệ sinh PC / thay keo tản nhiệt. */
    public static String orderName(String type) {
        if (CLEANING.equals(type)) return "Vệ sinh PC";
        if (PASTE.equals(type)) return "Thay keo tản nhiệt";
        return "Lắp ráp";
    }
    public static String actionVerb(String type) {
        if (CLEANING.equals(type)) return "vệ sinh";
        if (PASTE.equals(type)) return "thay keo";
        return "lắp";
    }

    public static String typeLabel(String type) {
        if (AT_STORE.equals(type)) return "Lắp tại cửa hàng";
        if (DELIVER.equals(type)) return "Lắp xong, giao PC tận nơi";
        if (CLEANING.equals(type)) return "Vệ sinh PC";
        if (PASTE.equals(type)) return "Thay keo tản nhiệt";
        return type;
    }

    private final NotificationService notify = new NotificationService();
    private static final DateTimeFormatter FORM = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm");
    private static final DateTimeFormatter SHOW = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    // ---------------- Dữ liệu cho form đăng ký ----------------
    public static class Option {
        public int id; public String label;
        public int getId() { return id; } public String getLabel() { return label; }
    }

    /** Đơn hàng của khách (không tính đơn đã hủy) để chọn "PC cần lắp". */
    public List<Option> ordersOf(int userId) {
        List<Option> result = new ArrayList<>();
        try {
            com.google.gson.JsonArray rows = fourSome.util.JsonTableAccess.rows("orders");
            List<com.google.gson.JsonObject> owned = new ArrayList<>();
            for (com.google.gson.JsonElement e : rows) {
                if (!e.isJsonObject()) continue;
                com.google.gson.JsonObject r=e.getAsJsonObject();
                if (jsonInt(r,"user_id")==userId && !"CANCELLED".equalsIgnoreCase(jsonString(r,"order_status")) && !isFullyRefundedOrder(jsonInt(r,"order_id"))) owned.add(r);
            }
            owned.sort((a,b)->Integer.compare(jsonInt(b,"order_id"),jsonInt(a,"order_id")));
            for(com.google.gson.JsonObject r:owned){Option o=new Option();o.id=jsonInt(r,"order_id");o.label="Đơn "+jsonString(r,"order_code");result.add(o);}
        } catch(Exception e){e.printStackTrace();}
        return result;
    }

    private boolean isFullyRefundedOrder(int orderId) {
        try {
            Map<Integer, Integer> bought = new HashMap<>();
            for (com.google.gson.JsonElement e : fourSome.util.JsonTableAccess.rows("order_items")) {
                if (!e.isJsonObject()) continue;
                com.google.gson.JsonObject item = e.getAsJsonObject();
                if (jsonInt(item, "order_id") == orderId) {
                    int partId = jsonInt(item, "part_id");
                    bought.merge(partId, Math.max(0, jsonInt(item, "quantity")), Integer::sum);
                }
            }
            if (bought.isEmpty()) return false;
            Map<Integer, Integer> refunded = new HashMap<>();
            for (com.google.gson.JsonElement e : fourSome.util.JsonTableAccess.rows("product_returns")) {
                if (!e.isJsonObject()) continue;
                com.google.gson.JsonObject r = e.getAsJsonObject();
                if (jsonInt(r, "order_id") == orderId && "REFUNDED".equalsIgnoreCase(jsonString(r, "status"))) {
                    refunded.merge(jsonInt(r, "part_id"), Math.max(0, jsonInt(r, "quantity")), Integer::sum);
                }
            }
            for (Map.Entry<Integer, Integer> line : bought.entrySet()) {
                if (refunded.getOrDefault(line.getKey(), 0) < line.getValue()) return false;
            }
            return true;
        } catch (Exception ignored) { return false; }
    }
    /** Cấu hình PC đã lưu của khách. */
    public List<Option> buildsOf(int userId) {
        List<Option> result = new ArrayList<>();
        try {
            com.google.gson.JsonArray rows=fourSome.util.JsonTableAccess.rows("pc_builds");
            List<com.google.gson.JsonObject> owned=new ArrayList<>();
            for(com.google.gson.JsonElement e:rows){if(!e.isJsonObject())continue;com.google.gson.JsonObject r=e.getAsJsonObject();if(jsonInt(r,"user_id")==userId && "SAVED".equalsIgnoreCase(jsonString(r,"status")))owned.add(r);}
            owned.sort((a,b)->Integer.compare(jsonInt(b,"build_id"),jsonInt(a,"build_id")));
            for(com.google.gson.JsonObject r:owned){Option o=new Option();o.id=jsonInt(r,"build_id");o.label=jsonString(r,"build_name");result.add(o);}
        }catch(Exception e){e.printStackTrace();}
        return result;
    }

    // ---------------- UC 251–254: đăng ký + đặt lịch ----------------
    /** Trả null nếu thành công, ngược lại là thông báo lỗi. */
    public String register(int userId, String type, Integer orderId, Integer buildId, String when, String note) {
        if(feeOf(type)<0)return "Hình thức lắp ráp không hợp lệ!";
        if(!isServiceType(type)&&orderId==null&&buildId==null)return "Vui lòng chọn đơn hàng hoặc cấu hình PC cần lắp!";
        if (!isServiceType(type) && !hasCompletePcSource(userId, orderId, buildId)) {
            String sourceName = orderId != null ? "Đơn hàng #" + orderId : "Cấu hình PC #" + buildId;
            return sourceName + " không đủ linh kiện để lắp thành một bộ PC hoàn chỉnh. Cần tối thiểu CPU, bo mạch chủ, RAM, ổ lưu trữ, nguồn PSU và vỏ case.";
        }
        LocalDateTime t;try{t=LocalDateTime.parse(when,FORM);}catch(Exception e){return "Vui lòng chọn ngày giờ hẹn!";}
        LocalDateTime now=LocalDateTime.now();if(t.isBefore(now.plusHours(2)))return "Lịch hẹn phải sau hiện tại ít nhất 2 giờ!";if(t.isAfter(now.plusDays(60)))return "Chỉ nhận đặt lịch trong 60 ngày!";
        if(t.getHour()<8||t.getHour()>19||(t.getHour()==19&&t.getMinute()>0))return "Cửa hàng làm việc 08:00–19:00!";if(note!=null&&note.length()>500)return "Ghi chú tối đa 500 ký tự!";
        try(fourSome.util.JsonUnitOfWork uow=fourSome.util.JsonUnitOfWork.begin()){
            if(orderId!=null){com.google.gson.JsonObject o=fourSome.util.JsonTableAccess.find(uow.table("orders"),"order_id",orderId);if(o==null||jsonInt(o,"user_id")!=userId||"CANCELLED".equalsIgnoreCase(jsonString(o,"order_status")))return "Đơn hàng không hợp lệ!";}
            if(buildId!=null){com.google.gson.JsonObject b=fourSome.util.JsonTableAccess.find(uow.table("pc_builds"),"build_id",buildId);if(b==null||jsonInt(b,"user_id")!=userId||!"SAVED".equalsIgnoreCase(jsonString(b,"status")))return "Cấu hình PC không hợp lệ!";}
            for(com.google.gson.JsonElement e:uow.table("assembly_orders"))if(e.isJsonObject()){com.google.gson.JsonObject a=e.getAsJsonObject();String st=jsonString(a,"status");boolean active=st!=null&&!Arrays.asList("CANCELLED","HANDED_OVER","COMPLETED").contains(st);if(active&&jsonInt(a,"user_id")==userId&&type.equals(jsonString(a,"assembly_type"))&&(isServiceType(type)||(orderId!=null&&jsonNullableInt(a,"order_id")!=null&&jsonNullableInt(a,"order_id").equals(orderId))||(buildId!=null&&jsonNullableInt(a,"build_id")!=null&&jsonNullableInt(a,"build_id").equals(buildId))))return "Bạn đã đăng ký dịch vụ này rồi, đang chờ xử lý!";}
            com.google.gson.JsonObject row=new com.google.gson.JsonObject();row.addProperty("user_id",userId);if(orderId==null)row.add("order_id",com.google.gson.JsonNull.INSTANCE);else row.addProperty("order_id",orderId);if(buildId==null)row.add("build_id",com.google.gson.JsonNull.INSTANCE);else row.addProperty("build_id",buildId);
            row.addProperty("assembly_type",type);row.addProperty("assembly_fee",feeOf(type));row.addProperty("status","SCHEDULED");row.addProperty("scheduled_date",t.toString());if(note==null||note.trim().isEmpty())row.add("note",com.google.gson.JsonNull.INSTANCE);else row.addProperty("note",note.trim());row.addProperty("created_at",LocalDateTime.now().toString());
            int id=uow.insert("assembly_orders","assembly_id",row);uow.commit("Register assembly #"+id);
            notify.send(userId,"SYSTEM","Đăng ký lắp ráp #"+id,"Đã nhận đăng ký \""+typeLabel(type)+"\" hẹn "+t.format(SHOW)+". Cửa hàng sẽ xác nhận lịch sớm.","ASSEMBLY",id);return null;
        }catch(Exception e){e.printStackTrace();return "Không đăng ký được, vui lòng thử lại!";}
    }


    // ---------------- Khách hủy lịch ----------------
    public String cancelByUser(int userId, int assemblyId) {
        return changeStatus(assemblyId, userId, "CANCELLED", null, null, "Bạn đã hủy lịch lắp ráp.", true);
    }

    // ---------------- UC 255: admin xác nhận / đổi lịch / từ chối ----------------
    public static class Row {
        public int assemblyId, userId; public String customerName, phone, type, status, note, feedback; public Integer customerRating;
        public Integer orderId, buildId, technicianId; public String technicianName; public double fee; public Timestamp scheduledDate, createdAt;
        public int getAssemblyId() { return assemblyId; } public int getUserId() { return userId; }
        public String getCustomerName() { return customerName; } public String getPhone() { return phone; }
        public String getType() { return type; } public String getTypeLabel() { return typeLabel(type); }
        public String getStatus() { return status; } public String getNote() { return note; } public Integer getCustomerRating() { return customerRating; }
        public Integer getOrderId() { return orderId; } public Integer getBuildId() { return buildId; }
        public double getFee() { return fee; } public Timestamp getScheduledDate() { return scheduledDate; }
        public Timestamp getCreatedAt() { return createdAt; }
        public Integer getTechnicianId() { return technicianId; } public String getTechnicianName() { return technicianName; }
    }

    public List<Row> listForAdmin(String status) { return query(status, null); }

    public Row getRow(int id) { List<Row> l = query(null, id); return l.isEmpty() ? null : l.get(0); }
    /** Customer history uses the same canonical assembly_orders query as Admin. */
    public List<Row> listForUser(int userId) {
        List<Row> rows = query(null, null);
        rows.removeIf(row -> row.userId != userId);
        return rows;
    }


    private List<Row> query(String status, Integer id) {
        List<Row> result=new ArrayList<>();
        try {
            Map<Integer,com.google.gson.JsonObject> users=new HashMap<>();
            for(com.google.gson.JsonElement e:fourSome.util.JsonTableAccess.rows("users"))if(e.isJsonObject()){com.google.gson.JsonObject u=e.getAsJsonObject();users.put(jsonInt(u,"user_id"),u);}
            for(com.google.gson.JsonElement e:fourSome.util.JsonTableAccess.rows("assembly_orders")){
                if(!e.isJsonObject())continue;com.google.gson.JsonObject a=e.getAsJsonObject();int aid=jsonInt(a,"assembly_id");
                if(id!=null&&aid!=id)continue;if(status!=null&&!status.isEmpty()&&!status.equalsIgnoreCase(jsonString(a,"status")))continue;
                com.google.gson.JsonObject u=users.get(jsonInt(a,"user_id"));if(u==null)continue;com.google.gson.JsonObject tech=users.get(jsonInt(a,"technician_id"));
                Row row=new Row();row.assemblyId=aid;row.userId=jsonInt(a,"user_id");row.customerName=jsonString(u,"full_name");row.phone=jsonString(u,"phone_number");
                row.type=jsonString(a,"assembly_type");row.status=jsonString(a,"status");row.note=jsonString(a,"note");row.feedback=jsonString(a,"customer_feedback");row.orderId=jsonNullableInt(a,"order_id");row.buildId=jsonNullableInt(a,"build_id");
                row.fee=jsonDouble(a,"assembly_fee");row.scheduledDate=jsonTimestamp(a,"scheduled_date");row.createdAt=jsonTimestamp(a,"created_at");row.customerRating=jsonNullableInt(a,"customer_rating");row.technicianId=jsonNullableInt(a,"technician_id");row.technicianName=tech==null?null:jsonString(tech,"full_name");result.add(row);
            }
            result.sort((a,b)->Integer.compare(b.assemblyId,a.assemblyId));
        }catch(Exception e){e.printStackTrace();}
        return result;
    }

    /** action: confirm (SCHEDULED→CONFIRMED, có thể kèm giờ mới) | reject (→CANCELLED, kèm lý do). */
    public String adminAction(int assemblyId, String action, String newWhen, String reason) {
        if ("confirm".equals(action)) {
            Timestamp ts = null;
            if (newWhen != null && !newWhen.trim().isEmpty()) {
                try { ts = Timestamp.valueOf(LocalDateTime.parse(newWhen, FORM)); } catch (Exception e) { return "Giờ hẹn không hợp lệ!"; }
            }
            return changeStatus(assemblyId, null, "CONFIRMED", ts, null, "Cửa hàng đã xác nhận lịch lắp ráp của bạn.", false);
        }
        if ("reject".equals(action)) {
            if (reason == null || reason.trim().length() < 5) return "Vui lòng nhập lý do từ chối (ít nhất 5 ký tự)!";
            return changeStatus(assemblyId, null, "CANCELLED", null, reason.trim(), "Cửa hàng không nhận được lịch này. Lý do: " + reason.trim(), false);
        }
        return "Thao tác không hợp lệ!";
    }

    /** Đổi trạng thái có kiểm tra: chỉ SCHEDULED/CONFIRMED mới đổi được ở đợt D1. ownerId != null = khách tự thao tác. */
    private String changeStatus(int id, Integer ownerId, String next, Timestamp newDate, String reason, String msg, boolean byUser) {
        try(fourSome.util.JsonUnitOfWork uow=fourSome.util.JsonUnitOfWork.begin()){
            com.google.gson.JsonObject row=fourSome.util.JsonTableAccess.find(uow.table("assembly_orders"),"assembly_id",id);
            if(row==null)return "Không tìm thấy đơn lắp ráp!";String cur=jsonString(row,"status");int uid=jsonInt(row,"user_id");
            if(ownerId!=null&&uid!=ownerId)return "Không tìm thấy đơn lắp ráp!";
            boolean ok=byUser?("SCHEDULED".equals(cur)||"CONFIRMED".equals(cur)): ("CONFIRMED".equals(next)?"SCHEDULED".equals(cur):("SCHEDULED".equals(cur)||"CONFIRMED".equals(cur)));
            if(!ok)return "Đơn đang ở trạng thái "+cur+", không thể thực hiện thao tác này!";
            row.addProperty("status",next);if(newDate!=null)row.addProperty("scheduled_date",newDate.toLocalDateTime().toString());if(reason!=null)row.addProperty("note","Từ chối: "+reason);
            uow.commit("Update assembly status #"+id);
            notify.send(uid,"SYSTEM","Lắp ráp #"+id,msg,"ASSEMBLY",id);return null;
        }catch(Exception e){e.printStackTrace();return "Lỗi hệ thống, vui lòng thử lại!";}
    }

    // =====================================================================
    // ĐỢT D2: UC 256 phân công kỹ thuật viên · 257 ghi linh kiện sử dụng · 258 cập nhật tiến độ
    // =====================================================================

    /** Người có thể làm kỹ thuật viên: tài khoản vai trò STAFF (và ADMIN/OWNER để dễ test). */
    public List<Option> technicians() {
        List<Option> result=new ArrayList<>();
        try {
            Set<Integer> allowedRoles=new HashSet<>();for(com.google.gson.JsonElement e:fourSome.util.JsonTableAccess.rows("roles"))if(e.isJsonObject()){com.google.gson.JsonObject r=e.getAsJsonObject();String code=jsonString(r,"role_code");if("ACTIVE".equalsIgnoreCase(jsonString(r,"status"))&&"TECHNICIAN".equals(code))allowedRoles.add(jsonInt(r,"role_id"));}
            Set<Integer> ids=new HashSet<>();for(com.google.gson.JsonElement e:fourSome.util.JsonTableAccess.rows("user_roles"))if(e.isJsonObject()){com.google.gson.JsonObject r=e.getAsJsonObject();if("ACTIVE".equalsIgnoreCase(jsonString(r,"status"))&&allowedRoles.contains(jsonInt(r,"role_id")))ids.add(jsonInt(r,"user_id"));}
            for(com.google.gson.JsonElement e:fourSome.util.JsonTableAccess.rows("users"))if(e.isJsonObject()){com.google.gson.JsonObject u=e.getAsJsonObject();int uid=jsonInt(u,"user_id");if(ids.contains(uid)&&"ACTIVE".equalsIgnoreCase(jsonString(u,"status"))){Option o=new Option();o.id=uid;o.label=jsonString(u,"full_name");result.add(o);}}
            result.sort(Comparator.comparing(o->o.label==null?"":o.label,String.CASE_INSENSITIVE_ORDER));
        }catch(Exception e){e.printStackTrace();}return result;
    }

    /** UC 256. Chỉ phân công khi đơn đã được xác nhận lịch và chưa bàn giao. */
    public String assign(int assemblyId,int technicianId){
        try(fourSome.util.JsonUnitOfWork uow=fourSome.util.JsonUnitOfWork.begin()){
            boolean valid=false;for(Option o:technicians())if(o.id==technicianId)valid=true;if(!valid)return "Kỹ thuật viên không hợp lệ!";
            com.google.gson.JsonObject a=fourSome.util.JsonTableAccess.find(uow.table("assembly_orders"),"assembly_id",assemblyId);if(a==null||!Arrays.asList("CONFIRMED","IN_PROGRESS","TESTING").contains(jsonString(a,"status")))return "Chỉ phân công khi đơn đã xác nhận và chưa hoàn tất!";
            int uid=jsonInt(a,"user_id");a.addProperty("technician_id",technicianId);uow.commit("Assign technician for assembly #"+assemblyId);
            notify.send(technicianId,"SYSTEM","Được phân công lắp ráp #"+assemblyId,"Bạn được phân công đơn lắp ráp #"+assemblyId+".","ASSEMBLY",assemblyId);if(uid>0)notify.send(uid,"SYSTEM","Lắp ráp #"+assemblyId,"Đơn lắp ráp đã được phân công kỹ thuật viên.","ASSEMBLY",assemblyId);return null;
        }catch(Exception e){e.printStackTrace();return "Lỗi hệ thống, vui lòng thử lại!";}
    }

    public static class PartLine {
        public int usedId, partId, quantity; public String partName, serial;
        /** UC 257 – serial của đơn hàng cho linh kiện này: toàn bộ, đã ghi, còn lại chưa ghi. */
        public List<String> pool = new ArrayList<>(), remaining = new ArrayList<>();
        public int usedQty;
        public int getUsedId() { return usedId; } public int getPartId() { return partId; } public int getQuantity() { return quantity; }
        public String getPartName() { return partName; } public String getSerial() { return serial; }
        public int getUsedQty() { return usedQty; }
        public int getRemainingQty() { return Math.max(0, quantity - usedQty); }
        public boolean isHasPool() { return !pool.isEmpty(); }
        public List<String> getRemaining() { return remaining; }
        /** Chuỗi gợi ý "SN1, SN2" cho số chiếc còn phải ghi (rỗng nếu không có gợi ý). */
        public String getSuggest() {
            int n = Math.min(getRemainingQty(), remaining.size());
            return n <= 0 ? "" : String.join(", ", remaining.subList(0, n));
        }
        public int getSuggestQty() { int n = Math.min(getRemainingQty(), remaining.size()); return Math.max(n, 0); }
    }

    /**
     * UC 257 – danh sách linh kiện cần lắp kèm GỢI Ý serial: lấy serial đã gán cho đơn hàng (order_items.serial_number)
     * của đơn lắp ráp, trừ những serial kỹ thuật viên đã ghi. Đơn không gắn đơn hàng (chỉ có cấu hình) thì không có gợi ý.
     */
    public List<PartLine> sourceWithSerials(int assemblyId) {
        List<PartLine> src = sourceParts(assemblyId);
        Map<Integer, List<String>> pool = new HashMap<>();
        try {
            com.google.gson.JsonObject a=fourSome.util.JsonTableAccess.find(fourSome.util.JsonTableAccess.rows("assembly_orders"),"assembly_id",assemblyId);
            Integer orderId=a==null?null:jsonNullableInt(a,"order_id");
            if(orderId!=null)for(com.google.gson.JsonElement e:fourSome.util.JsonTableAccess.rows("order_items"))if(e.isJsonObject()){
                com.google.gson.JsonObject oi=e.getAsJsonObject();String serials=jsonString(oi,"serial_number");
                if(jsonInt(oi,"order_id")==orderId&&serials!=null&&!serials.isEmpty())pool.computeIfAbsent(jsonInt(oi,"part_id"),k->new ArrayList<>()).addAll(splitSerials(serials));
            }
        } catch(Exception e){e.printStackTrace();}
        Map<Integer, Set<String>> usedSn = new HashMap<>();
        Map<Integer, Integer> usedQty = new HashMap<>();
        for (PartLine u : usedParts(assemblyId)) {
            usedQty.merge(u.partId, u.quantity, Integer::sum);
            for (String sn : splitSerials(u.serial)) usedSn.computeIfAbsent(u.partId, k -> new HashSet<>()).add(sn.toUpperCase());
        }
        for (PartLine p : src) {
            p.usedQty = usedQty.getOrDefault(p.partId, 0);
            List<String> all = pool.getOrDefault(p.partId, new ArrayList<>());
            Set<String> done = usedSn.getOrDefault(p.partId, new HashSet<>());
            p.pool = all;
            for (String sn : all) if (!done.contains(sn.toUpperCase())) p.remaining.add(sn);
        }
        return src;
    }

    private static List<String> splitSerials(String csv) {
        List<String> r = new ArrayList<>();
        if (csv == null) return r;
        for (String x : csv.split("[,;\\r\\n]+")) { if (!x.trim().isEmpty()) r.add(x.trim()); }
        return r;
    }

    /** Linh kiện cần lắp (từ đơn hàng và/hoặc cấu hình PC của đơn lắp ráp), gộp theo linh kiện. */
    public List<PartLine> sourceParts(int assemblyId) {
        Map<Integer,PartLine> grouped=new LinkedHashMap<>();
        try {
            com.google.gson.JsonObject assembly=fourSome.util.JsonTableAccess.find(fourSome.util.JsonTableAccess.rows("assembly_orders"),"assembly_id",assemblyId);
            if(assembly==null)return new ArrayList<>();
            Integer orderId=jsonNullableInt(assembly,"order_id"),buildId=jsonNullableInt(assembly,"build_id");
            if(orderId!=null)for(com.google.gson.JsonElement e:fourSome.util.JsonTableAccess.rows("order_items")){
                if(!e.isJsonObject())continue;com.google.gson.JsonObject x=e.getAsJsonObject();if(jsonInt(x,"order_id")==orderId){
                    int pid=jsonInt(x,"part_id");PartLine p=grouped.computeIfAbsent(pid,k->new PartLine());p.partId=pid;p.quantity+=jsonInt(x,"quantity");
                }}
            if(buildId!=null)for(com.google.gson.JsonElement e:fourSome.util.JsonTableAccess.rows("pc_build_details")){
                if(!e.isJsonObject())continue;com.google.gson.JsonObject x=e.getAsJsonObject();if(jsonInt(x,"build_id")==buildId){
                    int pid=jsonInt(x,"part_id");PartLine p=grouped.computeIfAbsent(pid,k->new PartLine());p.partId=pid;p.quantity+=jsonInt(x,"quantity");
                }}
            Map<Integer,String> names=new HashMap<>();for(com.google.gson.JsonElement e:fourSome.util.JsonTableAccess.rows("parts"))if(e.isJsonObject()){com.google.gson.JsonObject x=e.getAsJsonObject();names.put(jsonInt(x,"part_id"),jsonString(x,"part_name"));}
            for(PartLine p:grouped.values())p.partName=names.get(p.partId);
        }catch(Exception e){e.printStackTrace();}
        List<PartLine> result=new ArrayList<>(grouped.values());result.sort(Comparator.comparing(p->p.partName==null?"":p.partName,String.CASE_INSENSITIVE_ORDER));return result;
    }

    public List<PartLine> usedParts(int assemblyId) {
        List<PartLine> result=new ArrayList<>();
        try {
            Map<Integer,String> names=new HashMap<>();
            for(com.google.gson.JsonElement e:fourSome.util.JsonTableAccess.rows("parts"))if(e.isJsonObject()){com.google.gson.JsonObject x=e.getAsJsonObject();names.put(jsonInt(x,"part_id"),jsonString(x,"part_name"));}
            for(com.google.gson.JsonElement e:fourSome.util.JsonTableAccess.rows("assembly_parts_used")){
                if(!e.isJsonObject())continue;com.google.gson.JsonObject x=e.getAsJsonObject();if(jsonInt(x,"assembly_id")!=assemblyId)continue;
                PartLine p=new PartLine();p.usedId=jsonInt(x,"used_id");p.partId=jsonInt(x,"part_id");p.partName=names.get(p.partId);p.quantity=jsonInt(x,"quantity");p.serial=jsonString(x,"serial_number");result.add(p);
            }
            result.sort(Comparator.comparingInt(p->p.usedId));
        }catch(Exception e){e.printStackTrace();}
        return result;
    }

    private String currentStatus(int assemblyId) throws Exception {
        com.google.gson.JsonObject row=fourSome.util.JsonTableAccess.find(fourSome.util.JsonTableAccess.rows("assembly_orders"),"assembly_id",assemblyId);
        return row==null?null:jsonString(row,"status");
    }

    /** UC 257. Chỉ ghi khi đang lắp/kiểm tra; linh kiện phải nằm trong danh sách cần lắp, tổng số lượng không vượt quá số cần. */
    public String addUsedPart(int assemblyId,int partId,int qty,String serial){
        if(qty<=0)return "Số lượng phải lớn hơn 0!";if(serial!=null&&serial.length()>500)return "Danh sách serial tối đa 500 ký tự!";
        try(fourSome.util.JsonUnitOfWork uow=fourSome.util.JsonUnitOfWork.begin()){
            com.google.gson.JsonObject assembly=fourSome.util.JsonTableAccess.find(uow.table("assembly_orders"),"assembly_id",assemblyId);if(assembly==null)return "Không tìm thấy đơn lắp ráp!";
            String st=jsonString(assembly,"status");if(!"IN_PROGRESS".equals(st)&&!"TESTING".equals(st))return "Chỉ ghi linh kiện khi đơn đang lắp hoặc đang kiểm tra!";
            PartLine line=null;for(PartLine x:sourceWithSerials(assemblyId))if(x.partId==partId)line=x;if(line==null)return "Linh kiện này không thuộc đơn lắp ráp!";
            int used=0;Set<String> already=new HashSet<>();for(com.google.gson.JsonElement e:uow.table("assembly_parts_used"))if(e.isJsonObject()){com.google.gson.JsonObject x=e.getAsJsonObject();if(jsonInt(x,"assembly_id")==assemblyId){if(jsonInt(x,"part_id")==partId)used+=jsonInt(x,"quantity");for(String sn:splitSerials(jsonString(x,"serial_number")))already.add(sn.toUpperCase(Locale.ROOT));}}
            if(used+qty>line.quantity)return "Vượt số lượng cần lắp (cần "+line.quantity+", đã ghi "+used+")!";
            List<String> sns=splitSerials(serial);if(!sns.isEmpty()&&sns.size()!=qty)return "Phải nhập đúng "+qty+" serial!";Set<String> seen=new HashSet<>();Set<String> allowed=new HashSet<>();for(String sn:line.pool)allowed.add(sn.toUpperCase(Locale.ROOT));
            for(String sn:sns){String key=sn.toUpperCase(Locale.ROOT);if(!seen.add(key))return "Serial bị nhập trùng!";if(already.contains(key))return "Serial đã được ghi trong đơn lắp ráp này!";if(!allowed.isEmpty()&&!allowed.contains(key))return "Serial không thuộc đơn hàng này!";
                for(com.google.gson.JsonElement se:uow.table("part_serials"))if(se.isJsonObject()){com.google.gson.JsonObject sr=se.getAsJsonObject();if(key.equalsIgnoreCase(jsonString(sr,"serial_number"))&&jsonInt(sr,"part_id")!=partId)return "Serial thuộc linh kiện khác!";}}
            if(sns.isEmpty()&&!line.remaining.isEmpty())sns=new ArrayList<>(line.remaining.subList(0,Math.min(qty,line.remaining.size())));
            com.google.gson.JsonObject row=new com.google.gson.JsonObject();row.addProperty("assembly_id",assemblyId);row.addProperty("part_id",partId);row.addProperty("quantity",qty);if(sns.isEmpty())row.add("serial_number",com.google.gson.JsonNull.INSTANCE);else row.addProperty("serial_number",String.join(", ",sns));uow.insert("assembly_parts_used","used_id",row);uow.commit("Add used assembly part #"+assemblyId);return null;
        }catch(Exception e){e.printStackTrace();return "Không ghi được, vui lòng thử lại!";}
    }

    public String removeUsedPart(int assemblyId,int usedId){
        try(fourSome.util.JsonUnitOfWork uow=fourSome.util.JsonUnitOfWork.begin()){
            com.google.gson.JsonObject a=fourSome.util.JsonTableAccess.find(uow.table("assembly_orders"),"assembly_id",assemblyId);String st=a==null?null:jsonString(a,"status");if(!"IN_PROGRESS".equals(st)&&!"TESTING".equals(st))return "Chỉ sửa được khi đơn đang lắp hoặc đang kiểm tra!";
            int removed=uow.removeIf("assembly_parts_used",r->jsonInt(r,"assembly_id")==assemblyId&&jsonInt(r,"used_id")==usedId);if(removed==0)return "Không tìm thấy dòng linh kiện!";uow.commit("Remove used assembly part #"+usedId);return null;
        }catch(Exception e){e.printStackTrace();return "Lỗi hệ thống, vui lòng thử lại!";}
    }

    /** UC 258: CONFIRMED→IN_PROGRESS (cần đã có kỹ thuật viên) · IN_PROGRESS→TESTING (cần đã ghi ít nhất 1 linh kiện). */
    public String advance(int assemblyId,String next){
        try(fourSome.util.JsonUnitOfWork uow=fourSome.util.JsonUnitOfWork.begin()){
            com.google.gson.JsonObject a=fourSome.util.JsonTableAccess.find(uow.table("assembly_orders"),"assembly_id",assemblyId);if(a==null)return "Không tìm thấy đơn lắp ráp!";String cur=jsonString(a,"status"),type=jsonString(a,"assembly_type");Integer tech=jsonNullableInt(a,"technician_id");int uid=jsonInt(a,"user_id");String msg;
            if("IN_PROGRESS".equals(next)&&"CONFIRMED".equals(cur)){if(tech==null)return "Hãy phân công kỹ thuật viên trước khi bắt đầu!";msg="Kỹ thuật viên đã bắt đầu "+actionVerb(type)+" PC của bạn.";}
            else if("TESTING".equals(next)&&"IN_PROGRESS".equals(cur)){if(isServiceType(type))return "Dịch vụ vệ sinh/thay keo không cần kiểm tra, hãy bấm Hoàn tất!";if(usedParts(assemblyId).isEmpty())return "Hãy ghi linh kiện đã dùng trước khi chuyển sang kiểm tra!";msg="PC của bạn đã lắp xong và đang được kiểm tra.";}
            else return "Không thể chuyển từ "+cur+" sang "+next+"!";
            a.addProperty("status",next);uow.commit("Advance assembly #"+assemblyId+" to "+next);notify.send(uid,"SYSTEM",orderName(type)+" #"+assemblyId,msg,"ASSEMBLY",assemblyId);return null;
        }catch(Exception e){e.printStackTrace();return "Lỗi hệ thống, vui lòng thử lại!";}
    }

    // =====================================================================
    // ĐỢT D3: UC 259–266 báo cáo kiểm tra · 267 ảnh PC · 268 hoàn tất & bàn giao · 269–270 vệ sinh / thay keo
    // =====================================================================

    public static final int MAX_PHOTOS = 10;

    /**
     * Lắp ráp PC chỉ nhận nguồn có đủ bộ linh kiện tối thiểu.
     * Dịch vụ vệ sinh/thay keo được miễn điều kiện này.
     */
    private boolean hasCompletePcSource(int userId, Integer orderId, Integer buildId) {
        try {
            com.google.gson.JsonArray parts = fourSome.util.JsonTableAccess.rows("parts");
            com.google.gson.JsonArray categories = fourSome.util.JsonTableAccess.rows("categories");
            Map<Integer, String> categoryById = new HashMap<>();
            for (com.google.gson.JsonElement element : categories) {
                if (!element.isJsonObject()) continue;
                com.google.gson.JsonObject category = element.getAsJsonObject();
                categoryById.put(jsonInt(category, "category_id"), jsonString(category, "category_name"));
            }
            Map<Integer, String> partCategory = new HashMap<>();
            for (com.google.gson.JsonElement element : parts) {
                if (!element.isJsonObject()) continue;
                com.google.gson.JsonObject part = element.getAsJsonObject();
                partCategory.put(jsonInt(part, "part_id"), categoryById.get(jsonInt(part, "category_id")));
            }

            Set<String> found = new HashSet<>();
            if (orderId != null) {
                com.google.gson.JsonObject order = fourSome.util.JsonTableAccess.find(
                        fourSome.util.JsonTableAccess.rows("orders"), "order_id", orderId);
                if (order == null || jsonInt(order, "user_id") != userId) return false;
                for (com.google.gson.JsonElement element : fourSome.util.JsonTableAccess.rows("order_items")) {
                    if (!element.isJsonObject()) continue;
                    com.google.gson.JsonObject line = element.getAsJsonObject();
                    if (jsonInt(line, "order_id") == orderId && jsonInt(line, "quantity") > 0) {
                        addRequiredCategory(found, partCategory.get(jsonInt(line, "part_id")));
                    }
                }
            } else if (buildId != null) {
                com.google.gson.JsonObject build = fourSome.util.JsonTableAccess.find(
                        fourSome.util.JsonTableAccess.rows("pc_builds"), "build_id", buildId);
                if (build == null || jsonInt(build, "user_id") != userId
                        || "DELETED".equalsIgnoreCase(jsonString(build, "status"))) return false;
                for (com.google.gson.JsonElement element : fourSome.util.JsonTableAccess.rows("pc_build_details")) {
                    if (!element.isJsonObject()) continue;
                    com.google.gson.JsonObject line = element.getAsJsonObject();
                    if (jsonInt(line, "build_id") == buildId
                            && !"DELETED".equalsIgnoreCase(jsonString(line, "status"))
                            && jsonInt(line, "quantity") > 0) {
                        addRequiredCategory(found, partCategory.get(jsonInt(line, "part_id")));
                    }
                }
            } else {
                return false;
            }
            return found.containsAll(Set.of("CPU", "MAINBOARD", "RAM", "STORAGE", "PSU", "CASE"));
        } catch (Exception e) {
            System.err.println("[AssemblyService.hasCompletePcSource] " + e.getMessage());
            return false;
        }
    }

    private static void addRequiredCategory(Set<String> found, String rawCategory) {
        if (rawCategory == null) return;
        String value = java.text.Normalizer.normalize(rawCategory, java.text.Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "").toLowerCase(Locale.ROOT);
        if (value.contains("cpu") || value.contains("processor") || value.contains("vi xu ly")) found.add("CPU");
        if (value.contains("mainboard") || value.contains("motherboard") || value.contains("bo mach chu")) found.add("MAINBOARD");
        if (value.equals("ram") || value.contains("memory") || value.contains("bo nho")) found.add("RAM");
        if (value.contains("storage") || value.contains("ssd") || value.contains("hdd")
                || value.contains("luu tru") || value.contains("o cung")) found.add("STORAGE");
        if (value.contains("psu") || value.contains("power supply") || value.contains("nguon")) found.add("PSU");
        if (value.contains("case") || value.contains("chassis") || value.contains("vo may")) found.add("CASE");
    }

    public static boolean isServiceType(String type) { return CLEANING.equals(type) || PASTE.equals(type); }

    private boolean isServiceOnly(int assemblyId) throws Exception {
        com.google.gson.JsonObject row=fourSome.util.JsonTableAccess.find(fourSome.util.JsonTableAccess.rows("assembly_orders"),"assembly_id",assemblyId);
        return row!=null && isServiceType(jsonString(row,"assembly_type"));
    }

    /** Báo cáo kiểm tra (đọc từ assembly_test_reports). Tên getter khớp user/assembly_detail.jsp. */
    public static class Report {
        public Boolean bootPassed, stabilityPassed;
        public Integer cpuIdle, cpuLoad, gpuIdle, gpuLoad, cinebench, dmark, stabilityMinutes;
        public String note, finalResult; public Timestamp completedAt;
        public Boolean getBootPassed() { return bootPassed; } public Boolean getStabilityPassed() { return stabilityPassed; }
        public Integer getCpuIdle() { return cpuIdle; } public Integer getCpuLoad() { return cpuLoad; }
        public Integer getGpuIdle() { return gpuIdle; } public Integer getGpuLoad() { return gpuLoad; }
        public Integer getCinebench() { return cinebench; } public Integer getDmark() { return dmark; }
        public Integer getStabilityMinutes() { return stabilityMinutes; }
        public String getNote() { return note; } public String getFinalResult() { return finalResult; }
        public Timestamp getCompletedAt() { return completedAt; }
    }

    public static class Photo {
        public int photoId; public String url;
        public int getPhotoId() { return photoId; } public String getUrl() { return url; }
    }

    public Report getReport(int assemblyId) {
        try {
            com.google.gson.JsonObject latest=null;
            for(com.google.gson.JsonElement e:fourSome.util.JsonTableAccess.rows("assembly_test_reports")){
                if(!e.isJsonObject())continue;com.google.gson.JsonObject r=e.getAsJsonObject();
                if(jsonInt(r,"assembly_id")==assemblyId && "ACTIVE".equalsIgnoreCase(jsonString(r,"status"))
                        && (latest==null || jsonInt(r,"report_id")>jsonInt(latest,"report_id")))latest=r;
            }
            if(latest==null)return null;
            Report r=new Report();
            r.bootPassed=jsonNullableBoolean(latest,"boot_test_passed");
            r.cpuIdle=jsonNullableInt(latest,"cpu_idle_temp_c");r.cpuLoad=jsonNullableInt(latest,"cpu_load_temp_c");
            r.gpuIdle=jsonNullableInt(latest,"gpu_idle_temp_c");r.gpuLoad=jsonNullableInt(latest,"gpu_load_temp_c");
            r.cinebench=jsonNullableInt(latest,"cinebench_score");r.dmark=jsonNullableInt(latest,"3dmark_score");
            r.stabilityPassed=jsonNullableBoolean(latest,"stability_test_passed");
            r.stabilityMinutes=jsonNullableInt(latest,"stability_test_minutes");r.note=jsonString(latest,"note");
            r.finalResult=jsonString(latest,"final_result");r.completedAt=jsonTimestamp(latest,"completed_at");return r;
        }catch(Exception e){e.printStackTrace();return null;}
    }

    /** Danh sách ảnh: chỉ lấy id (không kéo base64 về); url = "assembly/{id}" → trang hiển thị qua /media/assembly/{id}. */
    public List<Photo> photos(int assemblyId) {
        List<Photo> result=new ArrayList<>();
        try {
            for(com.google.gson.JsonElement e:fourSome.util.JsonTableAccess.rows("assembly_photos")){
                if(!e.isJsonObject())continue;com.google.gson.JsonObject r=e.getAsJsonObject();
                if(jsonInt(r,"assembly_id")==assemblyId && "ACTIVE".equalsIgnoreCase(jsonString(r,"status"))){
                    Photo p=new Photo();p.photoId=jsonInt(r,"photo_id");p.url="assembly/"+p.photoId;result.add(p);
                }
            }
            result.sort(Comparator.comparingInt(p->p.photoId));
        }catch(Exception e){e.printStackTrace();}
        return result;
    }

    /** Khách xem chi tiết đơn của chính mình (null nếu không phải chủ đơn). */
    public Row getRowOfUser(int userId, int assemblyId) {
        Row r = getRow(assemblyId);
        return r != null && r.userId == userId ? r : null;
    }

    private static Boolean parsePass(String value, String label, StringBuilder err) {
        if (value == null || value.trim().isEmpty() || "NA".equalsIgnoreCase(value.trim()) || "N/A".equalsIgnoreCase(value.trim())) return null;
        if ("1".equals(value.trim()) || "PASS".equalsIgnoreCase(value.trim())) return Boolean.TRUE;
        if ("0".equals(value.trim()) || "FAIL".equalsIgnoreCase(value.trim())) return Boolean.FALSE;
        err.append(label).append(" không hợp lệ! ");
        return null;
    }

    /** Nền tảng đủ CPU + mainboard + RAM + PSU + VGA mới bắt buộc chạy đầy đủ kiểm tra. */
    public boolean hasCompleteTestPlatform(int assemblyId) {
        try {
            com.google.gson.JsonObject assembly=fourSome.util.JsonTableAccess.find(
                    fourSome.util.JsonTableAccess.rows("assembly_orders"),"assembly_id",assemblyId);
            if(assembly==null)return false;
            Set<Integer> categories=new HashSet<>();
            com.google.gson.JsonArray parts=fourSome.util.JsonTableAccess.rows("parts");
            Integer orderId=jsonNullableInt(assembly,"order_id"),buildId=jsonNullableInt(assembly,"build_id");
            if(orderId!=null)for(com.google.gson.JsonElement e:fourSome.util.JsonTableAccess.rows("order_items")){
                if(e.isJsonObject()&&jsonInt(e.getAsJsonObject(),"order_id")==orderId)
                    addPartCategory(categories,parts,jsonInt(e.getAsJsonObject(),"part_id"));
            }
            if(buildId!=null)for(com.google.gson.JsonElement e:fourSome.util.JsonTableAccess.rows("pc_build_details")){
                if(e.isJsonObject()&&jsonInt(e.getAsJsonObject(),"build_id")==buildId)
                    addPartCategory(categories,parts,jsonInt(e.getAsJsonObject(),"part_id"));
            }
            for(com.google.gson.JsonElement e:fourSome.util.JsonTableAccess.rows("assembly_parts_used")){
                if(e.isJsonObject()&&jsonInt(e.getAsJsonObject(),"assembly_id")==assemblyId)
                    addPartCategory(categories,parts,jsonInt(e.getAsJsonObject(),"part_id"));
            }
            return categories.containsAll(Set.of(1,2,3,4,7));
        }catch(Exception e){System.err.println("[ASSEMBLY] Cannot determine test platform: "+e.getMessage());return false;}
    }

    private static void addPartCategory(Set<Integer> categories,com.google.gson.JsonArray parts,int partId){
        for(com.google.gson.JsonElement e:parts)if(e.isJsonObject()){
            com.google.gson.JsonObject p=e.getAsJsonObject();
            if(jsonInt(p,"part_id")==partId){categories.add(jsonInt(p,"category_id"));return;}
        }
    }

    private static Integer parseTemp(String s, String label, StringBuilder err) {
        if (s == null || s.trim().isEmpty() || "NA".equalsIgnoreCase(s.trim()) || "N/A".equalsIgnoreCase(s.trim())) return null;
        try {
            int v = Integer.parseInt(s.trim());
            if (v < 10 || v > 120) { err.append(label).append(" phải từ 10 đến 120°C! "); return null; }
            return v;
        } catch (NumberFormatException e) { err.append(label).append(" không hợp lệ! "); return null; }
    }

    private static Integer parseScore(String s, String label, StringBuilder err) {
        if (s == null || s.trim().isEmpty()) return null;
        try {
            int v = Integer.parseInt(s.trim());
            if (v <= 0 || v > 1000000) { err.append(label).append(" phải là số dương lớn hơn 0! "); return null; }
            return v;
        } catch (NumberFormatException e) { err.append(label).append(" không hợp lệ! "); return null; }
    }

    /**
     * UC 259–266: ghi kết quả lắp ráp + 7 hạng mục kiểm tra. Chỉ khi đơn đang TESTING (và không phải dịch vụ vệ sinh/thay keo).
     * Lưu lại nhiều lần thì ghi đè báo cáo cũ. Kết luận Đạt bị chặn nếu khởi động hoặc ổn định chưa đạt.
     */
    public String saveReport(int assemblyId, String bootValue, String cpuIdle, String cpuLoad, String gpuIdle, String gpuLoad,
                             String stableValue, String stableMin, String cinebench, String dmark, String note, String finalResult) {
        boolean fullTest = hasCompleteTestPlatform(assemblyId);
        if (!"PASSED".equals(finalResult) && !"FAILED".equals(finalResult) && !"NOT_APPLICABLE".equals(finalResult))
            return "Vui lòng chọn kết luận Đạt / Không đạt / N/A!";
        if (fullTest && "NOT_APPLICABLE".equals(finalResult))
            return "Cấu hình đã đủ CPU, mainboard, RAM, PSU và VGA nên không thể chọn kết luận N/A.";
        if (!fullTest && !"NOT_APPLICABLE".equals(finalResult))
            return "Cấu hình chưa đủ bộ linh kiện kiểm tra; hãy chọn kết luận N/A.";
        if (note != null && note.trim().length() > 500) return "Ghi chú tối đa 500 ký tự!";
        StringBuilder err = new StringBuilder();
        Boolean boot = parsePass(bootValue, "Kiểm tra khởi động", err);
        Boolean stable = parsePass(stableValue, "Kiểm tra ổn định", err);
        Integer ci = parseTemp(cpuIdle, "Nhiệt độ CPU lúc nghỉ", err), cl = parseTemp(cpuLoad, "Nhiệt độ CPU khi tải", err);
        Integer gi = parseTemp(gpuIdle, "Nhiệt độ GPU lúc nghỉ", err), gl = parseTemp(gpuLoad, "Nhiệt độ GPU khi tải", err);
        Integer cb = parseScore(cinebench, "Điểm Cinebench", err), dm = parseScore(dmark, "Điểm 3DMark", err);
        Integer sm = null;
        boolean hasStableMinutes = stableMin != null && !stableMin.trim().isEmpty();
        if (fullTest || Boolean.TRUE.equals(stable) || hasStableMinutes) {
            try {
                sm = Integer.parseInt(stableMin == null ? "" : stableMin.trim());
                if (sm < 1 || sm > 1440) err.append("S\u1ed1 ph\u00fat test \u1ed5n \u0111\u1ecbnh ph\u1ea3i t\u1eeb 1 \u0111\u1ebfn 1440! ");
            } catch (NumberFormatException e) {
                err.append(Boolean.TRUE.equals(stable)
                        ? "Khi test \u1ed5n \u0111\u1ecbnh \u0110\u1ea1t, vui l\u00f2ng nh\u1eadp s\u1ed1 ph\u00fat test (t\u1eeb 1 \u0111\u1ebfn 1440)! "
                        : "S\u1ed1 ph\u00fat test \u1ed5n \u0111\u1ecbnh kh\u00f4ng h\u1ee3p l\u1ec7! ");
            }
        }
        if (fullTest && (boot == null || stable == null || ci == null || cl == null || gi == null || gl == null
                || sm == null || cb == null || dm == null))
            err.append("C\u1ea5u h\u00ecnh \u0111\u1ee7 linh ki\u1ec7n ph\u1ea3i c\u00f3 k\u1ebft qu\u1ea3 kh\u1edfi \u0111\u1ed9ng, \u0111\u1ee7 4 m\u1ee9c nhi\u1ec7t \u0111\u1ed9 CPU/GPU v\u00e0 s\u1ed1 ph\u00fat n\u1ebfu test \u1ed5n \u0111\u1ecbnh \u0110\u1ea1t; kh\u00f4ng \u0111\u01b0\u1ee3c ch\u1ecdn N/A. ");
        if (err.length() > 0) return err.toString().trim();
        if ("PASSED".equals(finalResult) && (!Boolean.TRUE.equals(boot) || !Boolean.TRUE.equals(stable) || ci == null || cl == null || gi == null || gl == null || cb == null || dm == null))
            return "Không thể kết luận Đạt khi khởi động hoặc test ổn định chưa đạt!";
        if (ci != null && cl != null && cl < ci) return "Nhiệt độ CPU khi tải không thể thấp hơn lúc nghỉ!";
        if (gi != null && gl != null && gl < gi) return "Nhiệt độ GPU khi tải không thể thấp hơn lúc nghỉ!";

        try(fourSome.util.JsonUnitOfWork uow=fourSome.util.JsonUnitOfWork.begin()){
            com.google.gson.JsonObject assembly=fourSome.util.JsonTableAccess.find(uow.table("assembly_orders"),"assembly_id",assemblyId);if(assembly==null)return "Không tìm thấy đơn lắp ráp!";
            if(isServiceType(jsonString(assembly,"assembly_type")))return "Dịch vụ vệ sinh/thay keo không cần báo cáo kiểm tra!";if(!"TESTING".equals(jsonString(assembly,"status")))return "Chỉ ghi báo cáo khi đơn đang ở bước kiểm tra!";
            String n=note==null||note.trim().isEmpty()?null:note.trim();
            com.google.gson.JsonArray rows=uow.table("assembly_test_reports");com.google.gson.JsonObject target=null;for(com.google.gson.JsonElement e:rows)if(e.isJsonObject()){com.google.gson.JsonObject x=e.getAsJsonObject();if(jsonInt(x,"assembly_id")==assemblyId&&(target==null||jsonInt(x,"report_id")>jsonInt(target,"report_id")))target=x;}
            if(target==null){target=new com.google.gson.JsonObject();target.addProperty("assembly_id",assemblyId);target.addProperty("status","ACTIVE");uow.insert("assembly_test_reports","report_id",target);}
            putJsonBoolean(target,"boot_test_passed",boot);putJsonInt(target,"cpu_idle_temp_c",ci);putJsonInt(target,"cpu_load_temp_c",cl);putJsonInt(target,"gpu_idle_temp_c",gi);putJsonInt(target,"gpu_load_temp_c",gl);putJsonInt(target,"cinebench_score",cb);putJsonInt(target,"3dmark_score",dm);putJsonBoolean(target,"stability_test_passed",stable);putJsonInt(target,"stability_test_minutes",sm);if(n==null)target.add("note",com.google.gson.JsonNull.INSTANCE);else target.addProperty("note",n);target.addProperty("final_result",finalResult);target.addProperty("completed_at",LocalDateTime.now().toString());target.addProperty("status","ACTIVE");uow.commit("Save assembly test report #"+assemblyId);return null;
        }catch(Exception e){e.printStackTrace();return "Không lưu được báo cáo, vui lòng thử lại!";}
    }

    /** Nén ảnh: thu nhỏ cạnh dài ≤ 1280px, xuất JPEG chất lượng 0.8. Trả null nếu ImageIO không đọc được định dạng (vd webp). */
    private static byte[] compress(byte[] raw) throws java.io.IOException {
        BufferedImage src = ImageIO.read(new ByteArrayInputStream(raw));
        if (src == null) return null;
        int w = src.getWidth(), h = src.getHeight(), max = 1280;
        double k = Math.min(1.0, (double) max / Math.max(w, h));
        int nw = Math.max(1, (int) Math.round(w * k)), nh = Math.max(1, (int) Math.round(h * k));
        BufferedImage out = new BufferedImage(nw, nh, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = out.createGraphics();
        g.setColor(Color.WHITE); g.fillRect(0, 0, nw, nh);
        g.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION, java.awt.RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(src, 0, 0, nw, nh, null);
        g.dispose();
        ImageWriter wr = ImageIO.getImageWritersByFormatName("jpeg").next();
        ImageWriteParam prm = wr.getDefaultWriteParam();
        prm.setCompressionMode(ImageWriteParam.MODE_EXPLICIT); prm.setCompressionQuality(0.8f);
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        try (MemoryCacheImageOutputStream ios = new MemoryCacheImageOutputStream(bos)) {
            wr.setOutput(ios); wr.write(null, new IIOImage(out, null, null), prm);
        } finally { wr.dispose(); }
        return bos.toByteArray();
    }

    /**
     * UC 267: tải 1 ảnh PC hoàn thiện, nén rồi mã hóa base64 lưu thẳng vào assembly_photos.photo_url
     * (dạng data URI, cột NVARCHAR(MAX) – xem file sql/assembly_photos_base64.sql). ≤ 10 ảnh/đơn, ≤ 10 MB/ảnh gốc.
     */
    public String addPhoto(int assemblyId,Part part){
        if(part==null||part.getSize()==0)return "Vui lòng chọn ảnh!";if(part.getSize()>Constants.MAX_IMAGE_SIZE)return "Ảnh vượt quá "+(Constants.MAX_IMAGE_SIZE/1024/1024)+"MB!";
        String name=part.getSubmittedFileName()==null?"":part.getSubmittedFileName().toLowerCase(Locale.ROOT);String ext=name.contains(".")?name.substring(name.lastIndexOf('.')+1):"";if(!Arrays.asList(Constants.IMAGE_EXTENSIONS).contains(ext))return "Định dạng ảnh không được hỗ trợ: ."+ext;
        try{
            com.google.gson.JsonObject a=fourSome.util.JsonTableAccess.find(fourSome.util.JsonTableAccess.rows("assembly_orders"),"assembly_id",assemblyId);if(a==null)return "Không tìm thấy đơn lắp ráp!";if(isServiceType(jsonString(a,"assembly_type")))return "Dịch vụ vệ sinh/thay keo không cần ảnh PC hoàn thiện!";String st=jsonString(a,"status");if(!"TESTING".equals(st)&&!"COMPLETED".equals(st))return "Chỉ thêm ảnh khi đơn đang kiểm tra hoặc đã hoàn tất!";if(photos(assemblyId).size()>=MAX_PHOTOS)return "Mỗi đơn tối đa "+MAX_PHOTOS+" ảnh!";
            byte[] raw;try(java.io.InputStream in=part.getInputStream()){raw=in.readAllBytes();}byte[] jpg=compress(raw);String mime="image/jpeg";if(jpg==null){if(raw.length>1536*1024)return "Không xử lý được định dạng ảnh này, hãy dùng jpg/png (hoặc ảnh ≤ 1,5 MB)!";jpg=raw;mime="webp".equals(ext)?"image/webp":("gif".equals(ext)?"image/gif":"image/"+ext);}
            String data="data:"+mime+";base64,"+Base64.getEncoder().encodeToString(jpg);try(fourSome.util.JsonUnitOfWork uow=fourSome.util.JsonUnitOfWork.begin()){
                com.google.gson.JsonObject row=new com.google.gson.JsonObject();row.addProperty("assembly_id",assemblyId);row.addProperty("photo_url",data);row.addProperty("status","ACTIVE");uow.insert("assembly_photos","photo_id",row);uow.commit("Add assembly photo #"+assemblyId);
            }return null;
        }catch(Exception e){e.printStackTrace();String m=e.getMessage()==null?e.getClass().getSimpleName():e.getMessage().replaceAll("\\s+"," ");return "Không tải được ảnh: "+(m.length()>160?m.substring(0,160)+"…":m);}
    }

    public String removePhoto(int assemblyId,int photoId){
        try(fourSome.util.JsonUnitOfWork uow=fourSome.util.JsonUnitOfWork.begin()){
            com.google.gson.JsonObject a=fourSome.util.JsonTableAccess.find(uow.table("assembly_orders"),"assembly_id",assemblyId);String st=a==null?null:jsonString(a,"status");if(!"TESTING".equals(st)&&!"COMPLETED".equals(st))return "Chỉ xóa ảnh khi đơn đang kiểm tra hoặc đã hoàn tất!";
            int n=uow.removeIf("assembly_photos",r->jsonInt(r,"photo_id")==photoId&&jsonInt(r,"assembly_id")==assemblyId);if(n==0)return "Không tìm thấy ảnh!";uow.commit("Remove assembly photo #"+photoId);return null;
        }catch(Exception e){e.printStackTrace();return "Lỗi hệ thống, vui lòng thử lại!";}
    }

    /**
     * Hoàn tất: TESTING → COMPLETED (cần báo cáo kết luận Đạt) · với vệ sinh/thay keo: IN_PROGRESS → COMPLETED (đi tắt, UC 269–270).
     */
    private boolean hasCompleteTestReport(int assemblyId) {
        Report r = getReport(assemblyId);
        return r != null && r.bootPassed != null && r.stabilityPassed != null
                && r.cpuIdle != null && r.cpuLoad != null && r.gpuIdle != null && r.gpuLoad != null
                && r.cpuIdle >= 10 && r.cpuIdle <= 120 && r.cpuLoad >= 10 && r.cpuLoad <= 120
                && r.gpuIdle >= 10 && r.gpuIdle <= 120 && r.gpuLoad >= 10 && r.gpuLoad <= 120
                && r.cpuIdle <= r.cpuLoad && r.gpuIdle <= r.gpuLoad
                && r.cinebench != null && r.cinebench > 0 && r.dmark != null && r.dmark > 0
                && r.stabilityMinutes != null && r.stabilityMinutes > 0 && r.stabilityMinutes <= 1440;
    }
    public String complete(int assemblyId){
        boolean fullTest = hasCompleteTestPlatform(assemblyId);
        try(fourSome.util.JsonUnitOfWork uow=fourSome.util.JsonUnitOfWork.begin()){
            com.google.gson.JsonObject a=fourSome.util.JsonTableAccess.find(uow.table("assembly_orders"),"assembly_id",assemblyId);
            if(a==null)return "Không tìm thấy đơn lắp ráp!";
            String cur=jsonString(a,"status"),type=jsonString(a,"assembly_type");int uid=jsonInt(a,"user_id");
            boolean notApplicable = false;
            if(isServiceType(type)){
                if(!"IN_PROGRESS".equals(cur))return "Đơn phải đang thực hiện mới hoàn tất được!";
            }else{
                if(!"TESTING".equals(cur))return "Chỉ hoàn tất khi đơn đang kiểm tra!";
                Report report=getReport(assemblyId);
                if(report==null)return "Hãy lưu báo cáo kiểm tra trước khi hoàn tất!";
                if(fullTest && !hasCompleteTestReport(assemblyId)) return "Không thể hoàn tất: cần đủ kết quả khởi động, 4 mức nhiệt CPU/GPU, ổn định và benchmark Cinebench/3DMark.";
                notApplicable = "NOT_APPLICABLE".equals(report.finalResult) && !fullTest;
                if(!"PASSED".equals(report.finalResult) && !notApplicable)
                    return "Chỉ hoàn tất khi báo cáo đã Đạt; cấu hình thiếu bộ linh kiện cơ bản thì có thể lưu N/A.";
            }
            a.addProperty("status","COMPLETED");
            uow.commit("Complete assembly #"+assemblyId);
            String message=isServiceType(type)?"Dịch vụ đã hoàn tất, cửa hàng sẽ bàn giao PC cho bạn."
                    :(notApplicable?"Đã hoàn tất lắp ráp; bộ linh kiện chưa đủ để chạy bài kiểm tra toàn hệ thống (N/A).":"PC đã lắp xong và kiểm tra đạt. Cửa hàng sẽ bàn giao cho bạn.");
            notify.send(uid,"SYSTEM","Lắp ráp #"+assemblyId,message,"ASSEMBLY",assemblyId);
            return null;
        }catch(Exception e){e.printStackTrace();return "Lỗi hệ thống, vui lòng thử lại!";}
    }

    /** UC 268: COMPLETED → HANDED_OVER, ghi handed_over_at. Lắp PC cần ≥ 1 ảnh; vệ sinh/thay keo không cần. */
    public String handOver(int assemblyId){
        try(fourSome.util.JsonUnitOfWork uow=fourSome.util.JsonUnitOfWork.begin()){
            com.google.gson.JsonObject a=fourSome.util.JsonTableAccess.find(uow.table("assembly_orders"),"assembly_id",assemblyId);if(a==null)return "Không tìm thấy đơn lắp ráp!";String cur=jsonString(a,"status"),type=jsonString(a,"assembly_type");int uid=jsonInt(a,"user_id");
            if(!"COMPLETED".equals(cur))return "Chỉ bàn giao khi đơn đã hoàn tất!";
            if(!isServiceType(type) && hasCompleteTestPlatform(assemblyId) && !hasCompleteTestReport(assemblyId))
                return "Không thể bàn giao: PC đủ linh kiện phải có đủ kết quả khởi động, 4 mức nhiệt CPU/GPU, ổn định và Cinebench/3DMark.";if(!isServiceType(type)&&!hasCompletePcSource(uid,jsonNullableInt(a,"order_id"),jsonNullableInt(a,"build_id")))return "Đơn nguồn không có đủ linh kiện để tạo thành một PC hoàn chỉnh. Không thể bàn giao dưới dạng PC lắp ráp; vui lòng kiểm tra lại đơn hàng/cấu hình với cửa hàng.";if(!isServiceType(type)&&photos(assemblyId).isEmpty())return "Hãy tải ít nhất 1 ảnh PC hoàn thiện trước khi bàn giao!";
            a.addProperty("status","HANDED_OVER");a.addProperty("handed_over_at",LocalDateTime.now().toString());uow.commit("Hand over assembly #"+assemblyId);
            notify.send(uid,"SYSTEM","Lắp ráp #"+assemblyId,"Cửa hàng đã bàn giao PC cho bạn. Cảm ơn bạn đã sử dụng dịch vụ – hãy để lại đánh giá nhé!","ASSEMBLY",assemblyId);return null;
        }catch(Exception e){e.printStackTrace();return "Lỗi hệ thống, vui lòng thử lại!";}
    }
    private static Integer jsonNullableInt(com.google.gson.JsonObject row, String key) { try { return !row.has(key) || row.get(key).isJsonNull() ? null : row.get(key).getAsInt(); } catch(Exception e){ return null; } }
    private static Boolean jsonNullableBoolean(com.google.gson.JsonObject row, String key) { try { return !row.has(key) || row.get(key).isJsonNull() ? null : row.get(key).getAsBoolean(); } catch(Exception e){ return null; } }
    private static int jsonInt(com.google.gson.JsonObject row, String key) { try { return row.has(key) && !row.get(key).isJsonNull() ? row.get(key).getAsInt() : 0; } catch(Exception e){ return 0; } }
    private static String jsonString(com.google.gson.JsonObject row, String key) { try { return row.has(key) && !row.get(key).isJsonNull() ? row.get(key).getAsString() : null; } catch(Exception e){ return null; } }
    private static double jsonDouble(com.google.gson.JsonObject row, String key) { try { return row.has(key) && !row.get(key).isJsonNull() ? row.get(key).getAsDouble() : 0d; } catch(Exception e){ return 0d; } }
    private static java.sql.Timestamp jsonTimestamp(com.google.gson.JsonObject row, String key) { String v=jsonString(row,key); if(v==null||v.isBlank())return null; try{return java.sql.Timestamp.valueOf(java.time.LocalDateTime.parse(v));}catch(Exception ignored){} try{String normalized=v.replace('T',' ');if(normalized.length()==16)normalized += ":00";return java.sql.Timestamp.valueOf(normalized.substring(0,Math.min(19,normalized.length())));}catch(Exception ignored){} try{return java.sql.Timestamp.from(java.time.Instant.parse(v));}catch(Exception ignored){return null;} }
    private static void putJsonInt(com.google.gson.JsonObject row,String key,Integer value){if(value==null)row.add(key,com.google.gson.JsonNull.INSTANCE);else row.addProperty(key,value);}
    private static void putJsonBoolean(com.google.gson.JsonObject row,String key,Boolean value){if(value==null)row.add(key,com.google.gson.JsonNull.INSTANCE);else row.addProperty(key,value);}
}