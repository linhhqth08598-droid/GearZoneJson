package khanhnb08894.service;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import fourSome.model.*;
import fourSome.util.JsonTableAccess;
import fourSome.util.JsonUnitOfWork;
import java.sql.SQLException;
import java.util.*;
import khanhnb08894.PurchaseOrderDetailDTO;
import khanhnb08894.dao.*;

public class SupplierService {
    private final SuppliersDAO suppliersDAO=new SuppliersDAO();
    private final PurchaseOrdersDAO purchaseOrdersDAO=new PurchaseOrdersDAO();
    private final PurchaseOrderDetailsDAO purchaseOrderDetailsDAO=new PurchaseOrderDetailsDAO();
    private final SupplierReturnsDAO supplierReturnsDAO=new SupplierReturnsDAO();
    private static int n(JsonObject o,String k){try{return o==null||!o.has(k)||o.get(k).isJsonNull()?0:o.get(k).getAsInt();}catch(Exception e){return 0;}}
    private static double d(JsonObject o,String k){try{return o==null||!o.has(k)||o.get(k).isJsonNull()?0:o.get(k).getAsDouble();}catch(Exception e){return 0;}}
    private static String s(JsonObject o,String k){return o==null||!o.has(k)||o.get(k).isJsonNull()?null:o.get(k).getAsString();}
    private static boolean blank(String x){return x==null||x.trim().isEmpty();}
    private static String iso(Date date){return date==null?null:date.toInstant().toString();}
    private static Date parseDate(String raw){if(blank(raw))return null;try{return Date.from(java.time.Instant.parse(raw));}catch(Exception ignored){}try{return Date.from(java.time.OffsetDateTime.parse(raw).toInstant());}catch(Exception ignored){}try{return java.sql.Timestamp.valueOf(java.time.LocalDateTime.parse(raw));}catch(Exception ignored){}try{return java.sql.Date.valueOf(java.time.LocalDate.parse(raw.substring(0,10)));}catch(Exception ignored){return null;}}
    public List<Suppliers> getSuppliers(String keyword,String status)throws SQLException{return suppliersDAO.getAll(keyword,status);}
    public List<Suppliers> getAllSuppliers(){return suppliersDAO.getAll();}
    public boolean createSupplier(Suppliers s)throws SQLException{if(s==null||blank(s.getSupplierName())||blank(s.getPhone()))return false;s.setStatus("ACTIVE");return suppliersDAO.insertSupplier(s);}
    public boolean updateSupplier(Suppliers s)throws SQLException{if(s==null||s.getSupplierId()==null||s.getSupplierId()<=0||blank(s.getSupplierName())||blank(s.getPhone()))return false;if(blank(s.getStatus()))s.setStatus("ACTIVE");return suppliersDAO.updateSupplier(s);}
    public String deleteSupplierSafely(int id)throws SQLException{int refs=suppliersDAO.countReferences(id);if(refs>0)return "Không thể xóa: nhà cung cấp này đã có "+refs+" phiếu nhập/trả hàng. Hãy chuyển sang Ngừng hợp tác.";return suppliersDAO.deleteSupplier(id)?null:"Không tìm thấy nhà cung cấp!";}
    public List<PurchaseOrders> getAllPurchaseOrders(){return purchaseOrdersDAO.getAll();}
    public boolean createPurchaseOrder(String code,int supplierId,Date expected){if(blank(code)||supplierId<=0)return false;PurchaseOrders p=new PurchaseOrders();p.setPoCode(code.trim());p.setSupplierId(supplierId);p.setExpectedDeliveryDate(expected);return purchaseOrdersDAO.insert(p);}
    public String suggestPoCode(){return purchaseOrdersDAO.suggestCode();}
    public int createPurchaseOrderWithDetails(String code,int supplierId,Date expected,List<PurchaseOrderDetails> lines)throws SQLException{
        if(supplierId<=0)throw new IllegalArgumentException("Vui lòng chọn nhà cung cấp.");
        if(lines==null||lines.isEmpty())throw new IllegalArgumentException("Đơn nhập cần ít nhất một linh kiện.");
        String actual=blank(code)?purchaseOrdersDAO.suggestCode():code.trim();if(actual.length()>50)throw new IllegalArgumentException("Mã đơn nhập tối đa 50 ký tự.");
        if(expected!=null){Calendar c=Calendar.getInstance();c.set(Calendar.HOUR_OF_DAY,0);c.set(Calendar.MINUTE,0);c.set(Calendar.SECOND,0);c.set(Calendar.MILLISECOND,0);if(expected.before(c.getTime()))throw new IllegalArgumentException("Ngày giao dự kiến không được ở quá khứ.");}
        Set<Integer> seen=new HashSet<>();for(PurchaseOrderDetails x:lines){if(x.getPartId()==null||x.getPartId()<=0||!seen.add(x.getPartId()))throw new IllegalArgumentException("Linh kiện chưa hợp lệ hoặc bị chọn trùng.");if(x.getImportQuantity()==null||x.getImportQuantity()<1)throw new IllegalArgumentException("Số lượng nhập phải từ 1.");if(x.getImportUnitPrice()==null||x.getImportUnitPrice()<=0)throw new IllegalArgumentException("Đơn giá nhập phải lớn hơn 0.");}
        PurchaseOrders p=new PurchaseOrders();p.setPoCode(actual);p.setSupplierId(supplierId);p.setExpectedDeliveryDate(expected);return purchaseOrdersDAO.createWithDetails(p,lines);
    }
    public boolean updatePurchaseOrderStatus(int poId,String status)throws SQLException{if(poId<=0||blank(status))return false;String st=status.trim().toUpperCase(Locale.ROOT);boolean ok=purchaseOrdersDAO.updateStatus(poId,st);if(ok)stampOrderMilestone(poId,st);return ok;}
    private void stampOrderMilestone(int id,String status){String key="CONFIRMED".equals(status)?"confirmed_at":(("RECEIVED".equals(status)||"PARTIALLY_RECEIVED".equals(status))?"received_at":null);if(key==null)return;try(JsonUnitOfWork u=JsonUnitOfWork.begin()){JsonObject p=u.find("purchase_orders","po_id",id);if(p!=null&&( !p.has(key)||p.get(key).isJsonNull())){p.addProperty(key,java.time.Instant.now().toString());u.commit("Stamp purchase order milestone "+id);}}catch(Exception e){e.printStackTrace();}}
    public List<Map<String,Object>> getSupplierTransactionHistory(Integer supplierId){
        List<Map<String,Object>> out=new ArrayList<>();try{Map<Integer,JsonObject> suppliers=new HashMap<>();for(JsonElement e:JsonTableAccess.rows("suppliers")){JsonObject x=e.getAsJsonObject();suppliers.put(n(x,"supplier_id"),x);}
            Map<Integer,Integer> returned=new HashMap<>();for(JsonElement e:JsonTableAccess.rows("supplier_returns")){JsonObject x=e.getAsJsonObject();returned.merge(n(x,"po_id"),n(x,"quantity"),Integer::sum);}
            List<JsonObject> pos=new ArrayList<>();for(JsonElement e:JsonTableAccess.rows("purchase_orders")){JsonObject p=e.getAsJsonObject();if(supplierId==null||supplierId<=0||n(p,"supplier_id")==supplierId)pos.add(p);}
            pos.sort((a,b)->Integer.compare(n(b,"po_id"),n(a,"po_id")));
            for(JsonObject p:pos){JsonObject sup=suppliers.get(n(p,"supplier_id"));Map<String,Object> m=new LinkedHashMap<>();m.put("poId",n(p,"po_id"));m.put("poCode",s(p,"po_code"));m.put("supplierId",n(p,"supplier_id"));m.put("supplierName",s(sup,"supplier_name"));m.put("totalCost",d(p,"total_cost"));m.put("status",s(p,"status"));m.put("expectedDeliveryDate",parseDate(s(p,"expected_delivery_date")));m.put("confirmedAt",parseDate(s(p,"confirmed_at")));m.put("receivedAt",parseDate(s(p,"received_at")));m.put("createdAt",parseDate(s(p,"created_at")));m.put("returnedQty",returned.getOrDefault(n(p,"po_id"),0));out.add(m);}
        }catch(Exception e){e.printStackTrace();}return out;
    }
    public List<PurchaseOrderDetailDTO> getPurchaseOrderDetails(int id){return purchaseOrderDetailsDAO.getDetailsByPoId(id);}
    public boolean addPurchaseOrderDetail(int po,int part,int qty,double price){if(po<=0||part<=0||qty<=0||price<0)return false;PurchaseOrderDetails x=new PurchaseOrderDetails();x.setPoId(po);x.setPartId(part);x.setImportQuantity(qty);x.setImportUnitPrice(price);return purchaseOrderDetailsDAO.insertDetail(x);}
    public boolean removePurchaseOrderDetail(int id){return id>0&&purchaseOrderDetailsDAO.deleteDetail(id);}
    public List<SupplierReturns> getAllSupplierReturns(){return supplierReturnsDAO.getAll();}

    /** Tìm kiếm/lọc phiếu trả NCC theo mã phiếu, NCC, PO, SKU/tên linh kiện, lý do, trạng thái và ngày tạo. */
    public List<SupplierReturns> searchSupplierReturns(String keyword, Integer supplierId, String status,
            String defectType, String dateFrom, String dateTo) {
        List<SupplierReturns> all = supplierReturnsDAO.getAll();
        Map<Integer, String> supplierNames = new HashMap<>();
        Map<Integer, String> partNames = new HashMap<>();
        Map<Integer, String> partCodes = new HashMap<>();
        Map<Integer, String> poCodes = new HashMap<>();
        try {
            for (JsonElement e : JsonTableAccess.rows("suppliers")) {
                JsonObject o = e.getAsJsonObject();
                supplierNames.put(n(o, "supplier_id"), s(o, "supplier_name"));
            }
            for (JsonElement e : JsonTableAccess.rows("parts")) {
                JsonObject o = e.getAsJsonObject();
                partNames.put(n(o, "part_id"), s(o, "part_name"));
                partCodes.put(n(o, "part_id"), s(o, "product_code"));
            }
            for (JsonElement e : JsonTableAccess.rows("purchase_orders")) {
                JsonObject o = e.getAsJsonObject();
                poCodes.put(n(o, "po_id"), s(o, "po_code"));
            }
        } catch (Exception e) {
            throw new IllegalStateException("Không tải được dữ liệu để lọc phiếu trả NCC.", e);
        }
        String q = blank(keyword) ? "" : keyword.trim().toLowerCase(Locale.ROOT);
        java.time.LocalDate from = blank(dateFrom) ? null : java.time.LocalDate.parse(dateFrom.trim());
        java.time.LocalDate to = blank(dateTo) ? null : java.time.LocalDate.parse(dateTo.trim());
        List<SupplierReturns> out = new ArrayList<>();
        for (SupplierReturns item : all) {
            int sid = item.getSupplierId() == null ? 0 : item.getSupplierId();
            int pid = item.getPartId() == null ? 0 : item.getPartId();
            int poid = item.getPoId() == null ? 0 : item.getPoId();
            if (supplierId != null && sid != supplierId) continue;
            if (!blank(status) && !status.equalsIgnoreCase(item.getStatus())) continue;
            if (!blank(defectType) && !defectType.equalsIgnoreCase(item.getDefectType())) continue;
            java.time.LocalDate created = item.getCreatedAt() == null ? null
                    : item.getCreatedAt().toInstant().atZone(java.time.ZoneId.systemDefault()).toLocalDate();
            if (from != null && (created == null || created.isBefore(from))) continue;
            if (to != null && (created == null || created.isAfter(to))) continue;
            if (!q.isEmpty()) {
                String hay = String.join(" ",
                        safe(item.getReturnCode()), Integer.toString(item.getSupplierReturnId() == null ? 0 : item.getSupplierReturnId()),
                        Integer.toString(sid), safe(supplierNames.get(sid)), Integer.toString(poid), safe(poCodes.get(poid)),
                        Integer.toString(pid), safe(partCodes.get(pid)), safe(partNames.get(pid)),
                        safe(item.getDefectType()), safe(item.getReason()), safe(item.getStatus())).toLowerCase(Locale.ROOT);
                if (!hay.contains(q)) continue;
            }
            out.add(item);
        }
        out.sort(Comparator.comparing(SupplierReturns::getCreatedAt,
                Comparator.nullsLast(Comparator.reverseOrder())));
        return out;
    }

    private static String safe(String value) { return value == null ? "" : value; }

    public String createSupplierReturn(int poId,int partId,int qty,String defect,String reason,Integer creator)throws SQLException{
        if(poId<=0||partId<=0||qty<=0)throw new IllegalArgumentException("Thông tin phiếu trả hàng không hợp lệ.");
        String type=normalizeDefectType(defect),code="RET-"+System.currentTimeMillis();
        try(JsonUnitOfWork u=JsonUnitOfWork.begin()){
            JsonObject po=u.find("purchase_orders","po_id",poId);if(po==null)throw new IllegalArgumentException("Không tìm thấy đơn nhập #"+poId+".");
            if(!"RECEIVED".equalsIgnoreCase(s(po,"status")))throw new IllegalArgumentException("Chỉ lập phiếu trả khi đơn nhập đã nhập kho.");
            int imported=0,received=0,stocked=0,returned=0;
            for(JsonElement e:u.table("purchase_order_details")){JsonObject x=e.getAsJsonObject();if(n(x,"po_id")==poId&&n(x,"part_id")==partId){imported+=n(x,"import_quantity");received+=n(x,"received_quantity");}}
            for(JsonElement e:u.table("inventory_transactions")){JsonObject x=e.getAsJsonObject();if("PO".equalsIgnoreCase(s(x,"reference_type"))&&n(x,"reference_id")==poId&&n(x,"part_id")==partId&&"IMPORT".equalsIgnoreCase(s(x,"transaction_type")))stocked+=Math.max(0,n(x,"quantity_change"));}
            for(JsonElement e:u.table("supplier_returns")){JsonObject x=e.getAsJsonObject();if(n(x,"po_id")==poId&&n(x,"part_id")==partId&&!"REJECTED".equalsIgnoreCase(s(x,"status")))returned+=n(x,"quantity");}
            if(imported<=0)throw new IllegalArgumentException("Linh kiện không nằm trong đơn nhập.");
            int base=stocked>0?Math.min(received>0?received:stocked,stocked):received;int canReturn=base-returned;
            if(qty>canReturn)throw new IllegalArgumentException("Số lượng trả vượt số lượng có thể trả: "+Math.max(0,canReturn)+".");
            JsonObject r=new JsonObject();r.addProperty("return_code",code);r.addProperty("supplier_id",n(po,"supplier_id"));r.addProperty("po_id",poId);r.addProperty("part_id",partId);r.addProperty("quantity",qty);r.addProperty("defect_type",type);r.addProperty("reason",blank(reason)?null:reason.trim());r.addProperty("status","PENDING");r.addProperty("created_by",creator==null||creator<=0?1:creator);r.addProperty("created_at",java.time.Instant.now().toString());u.insert("supplier_returns","supplier_return_id",r);u.commit("Create supplier return "+code);return code;
        }catch(IllegalArgumentException e){throw e;}catch(Exception e){throw new SQLException("Không tạo được phiếu trả NCC: "+e.getMessage(),e);}
    }
    public boolean updateSupplierReturnStatus(int returnId,String next)throws SQLException{
        if(returnId<=0||blank(next))return false;String status=next.trim().toUpperCase(Locale.ROOT);if(!status.matches("PENDING|SENT|COMPLETED|REJECTED"))throw new IllegalArgumentException("Trạng thái phiếu trả hàng không hợp lệ.");
        try(JsonUnitOfWork u=JsonUnitOfWork.begin()){
            JsonObject r=u.find("supplier_returns","supplier_return_id",returnId);if(r==null)return false;String cur=s(r,"status");
            if(status.equalsIgnoreCase(cur))throw new IllegalStateException("Phiếu trả hàng đã ở trạng thái này rồi.");
            if("COMPLETED".equalsIgnoreCase(cur)||"REJECTED".equalsIgnoreCase(cur))throw new IllegalStateException("Phiếu trả hàng đã ở trạng thái cuối.");
            if("SENT".equalsIgnoreCase(cur)&&"PENDING".equals(status))throw new IllegalStateException("Phiếu đã gửi NCC, không thể quay lại Chờ xử lý.");
            if("COMPLETED".equals(status))deductStock(u,returnId,r);
            r.addProperty("status",status);u.commit("Update supplier return "+returnId);return true;
        }catch(IllegalStateException e){throw e;}catch(Exception e){throw new SQLException("Lỗi cập nhật phiếu trả hàng: "+e.getMessage(),e);}
    }
    private void deductStock(JsonUnitOfWork u,int returnId,JsonObject ret)throws Exception{
        int part=n(ret,"part_id"),qty=n(ret,"quantity");JsonObject inv=null;for(JsonElement e:u.table("inventory")){JsonObject x=e.getAsJsonObject();if(n(x,"part_id")==part){inv=x;break;}}
        if(inv==null)throw new IllegalStateException("Không tìm thấy tồn kho linh kiện #"+part+".");
        int before=n(inv,"stock_quantity"),reserved=n(inv,"reserved_quantity"),damaged=n(inv,"damaged_quantity");String defect=s(ret,"defect_type");int deduct;
        if("DAMAGED".equalsIgnoreCase(defect)){deduct=Math.min(qty,Math.min(damaged,Math.max(0,before-reserved)));if(deduct<=0)throw new IllegalStateException("Không đủ hàng hỏng khả dụng để trả NCC.");damaged-=deduct;}
        else{deduct=Math.min(qty,Math.max(0,before-reserved-damaged));if(deduct<=0)throw new IllegalStateException("Không đủ tồn kho khả dụng để trả NCC.");}
        inv.addProperty("stock_quantity",before-deduct);inv.addProperty("damaged_quantity",damaged);inv.addProperty("updated_at",java.time.Instant.now().toString());
        String next=("DEFECTIVE".equalsIgnoreCase(defect)||"DAMAGED".equalsIgnoreCase(defect))?"DEFECTIVE":"RETURNED";
        String sourceStatus="DAMAGED".equalsIgnoreCase(defect)?"DAMAGED":"IN_STOCK";
        int serialCount=0;
        for(JsonElement e:u.table("part_serials")){JsonObject sn=e.getAsJsonObject();if(serialCount<deduct&&n(sn,"part_id")==part&&sourceStatus.equalsIgnoreCase(s(sn,"status"))){sn.addProperty("status",next);sn.addProperty("updated_at",java.time.Instant.now().toString());serialCount++;}}
        if(serialCount!=deduct)throw new IllegalStateException("Không đủ Serial trạng thái "+sourceStatus+" để hoàn trả NCC ("+serialCount+"/"+deduct+"). Không thể cập nhật tồn kho.");
        JsonObject tx=new JsonObject();tx.addProperty("part_id",part);tx.addProperty("transaction_type","SUPPLIER_RETURN");tx.addProperty("quantity_change",-deduct);tx.addProperty("quantity_before",before);tx.addProperty("quantity_after",before-deduct);tx.addProperty("reference_type","SUPPLIER_RETURN");tx.addProperty("reference_id",returnId);tx.addProperty("reason","Trả hàng NCC theo phiếu "+s(ret,"return_code")+"; serial cập nhật "+serialCount+"/"+deduct);tx.addProperty("created_at",java.time.Instant.now().toString());tx.addProperty("status","ACTIVE");u.insert("inventory_transactions","transaction_id",tx);
    }
    private String normalizeDefectType(String x){if(x==null)return "DEFECTIVE";String v=x.trim().toUpperCase(Locale.ROOT);return v.matches("DEFECTIVE|DAMAGED|WRONG_ITEM|MISSING")?v:"DEFECTIVE";}
}
