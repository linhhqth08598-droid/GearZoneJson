package linhhqth08598.dao;
import com.google.gson.*;import fourSome.model.ProductReturns;import fourSome.util.JsonTableAccess;import fourSome.util.JsonUnitOfWork;import java.util.*;import java.math.BigDecimal;import java.math.RoundingMode;
public class ProductReturnsDAO{
 public static final int RETURN_WINDOW_DAYS=7;
 private JsonObject find(JsonArray a,String k,int id){for(JsonElement e:a){JsonObject o=e.getAsJsonObject();if(o.has(k)&&!o.get(k).isJsonNull()&&o.get(k).getAsInt()==id)return o;}return null;}
 private String s(JsonObject o,String k){return o.has(k)&&!o.get(k).isJsonNull()?o.get(k).getAsString():null;}private double n(JsonObject o,String k){return o.has(k)&&!o.get(k).isJsonNull()?o.get(k).getAsDouble():0;}
 private List<ProductReturns> query(Integer uid,Integer oid,Integer rid){List<ProductReturns> out=new ArrayList<>();try{JsonArray a=JsonTableAccess.rows("product_returns"),orders=JsonTableAccess.rows("orders"),parts=JsonTableAccess.rows("parts"),users=JsonTableAccess.rows("users");for(JsonElement e:a){JsonObject o=e.getAsJsonObject();if(oid!=null&&o.get("order_id").getAsInt()!=oid||rid!=null&&o.get("return_id").getAsInt()!=rid)continue;JsonObject order=find(orders,"order_id",o.get("order_id").getAsInt());if(order==null||uid!=null&&order.get("user_id").getAsInt()!=uid)continue;JsonObject p=find(parts,o.get("part_id").getAsInt()==0?"part_id":"part_id",o.get("part_id").getAsInt()),u=find(users,"user_id",order.get("user_id").getAsInt());ProductReturns r=JsonTableAccess.list("product_returns",ProductReturns.class).stream().filter(x->x.getReturnId()==o.get("return_id").getAsInt()).findFirst().orElse(new ProductReturns());r.setPartName(p==null?null:s(p,"part_name"));r.setOrderCode(s(order,"order_code"));r.setCustomerName(u==null?null:s(u,"full_name"));r.setCustomerEmail(u==null?null:s(u,"email"));out.add(r);}}catch(Exception e){}out.sort(Comparator.comparing(ProductReturns::getCreatedAt,Comparator.nullsLast(Comparator.reverseOrder())));return out;}
 public List<ProductReturns> getAll(){return query(null,null,null);}public List<ProductReturns> getAllReturnsForAdmin(){return getAll();}public List<ProductReturns> getByUserId(int id){return query(id,null,null);}public List<ProductReturns> getByOrderId(int id){return query(null,id,null);}public ProductReturns findById(int id){List<ProductReturns> x=query(null,null,id);return x.isEmpty()?null:x.get(0);}
 public int findOwnerUserId(int id){try{JsonObject r=find(JsonTableAccess.rows("product_returns"),"return_id",id);JsonObject o=r==null?null:find(JsonTableAccess.rows("orders"),"order_id",r.get("order_id").getAsInt());return o==null?-1:o.get("user_id").getAsInt();}catch(Exception e){return -1;}}
 public String checkEligibility(int uid,int oid,int pid,int qty){try{JsonObject o=find(JsonTableAccess.rows("orders"),"order_id",oid);if(o==null)return "Không tìm thấy sản phẩm này trong đơn hàng!";if(o.get("user_id").getAsInt()!=uid)return "Đơn hàng này không thuộc tài khoản của bạn!";String orderStatus=s(o,"order_status");if(!"DELIVERED".equalsIgnoreCase(orderStatus)&&!"COMPLETED".equalsIgnoreCase(orderStatus))return "Bạn chỉ có thể đổi trả sau khi đã xác nhận nhận hàng!";String receivedAt=s(o,"received_at");if(receivedAt==null||receivedAt.isBlank())receivedAt=s(o,"delivered_at");if(receivedAt==null||receivedAt.isBlank())return "Đơn hàng chưa có ngày nhận hàng, chưa thể đổi trả!";java.time.LocalDate received;try{received=java.time.LocalDate.parse(receivedAt.substring(0,10));}catch(Exception invalidReceivedDate){return "Ngày nhận hàng không hợp lệ, chưa thể đổi trả!";}long days=java.time.temporal.ChronoUnit.DAYS.between(received,java.time.LocalDate.now());if(days<0||days>RETURN_WINDOW_DAYS)return days>RETURN_WINDOW_DAYS?"Đã quá 7 ngày kể từ khi nhận hàng, không thể đổi trả!":"Ngày nhận hàng không hợp lệ, chưa thể đổi trả!";int bought=0;for(JsonElement e:JsonTableAccess.rows("order_items")){JsonObject i=e.getAsJsonObject();if(i.get("order_id").getAsInt()==oid&&i.get("part_id").getAsInt()==pid)bought+=i.get("quantity").getAsInt();}if(bought==0)return "Không tìm thấy sản phẩm này trong đơn hàng!";int used=0;for(JsonElement e:JsonTableAccess.rows("product_returns")){JsonObject r=e.getAsJsonObject();if(r.get("order_id").getAsInt()==oid&&r.get("part_id").getAsInt()==pid&&!"REJECTED".equalsIgnoreCase(s(r,"status")))used+=r.get("quantity").getAsInt();}int remain=bought-used;if(remain<=0)return "Sản phẩm này đã được yêu cầu đổi trả hết số lượng!";if(qty>remain)return "Chỉ còn có thể đổi trả tối đa "+remain+" sản phẩm!";return null;}catch(Exception e){return "Lỗi hệ thống khi kiểm tra điều kiện đổi trả!";}}
 private String resolveReturnSerials(JsonArray returns,JsonObject current)throws Exception{
  int orderId=(int)n(current,"order_id"),partId=(int)n(current,"part_id"),returnId=(int)n(current,"return_id"),qty=Math.max(0,(int)n(current,"quantity"));
  Set<String> used=new HashSet<>();int legacyOffset=0;
  for(JsonElement e:returns){JsonObject r=e.getAsJsonObject();if(n(r,"order_id")!=orderId||n(r,"part_id")!=partId||n(r,"return_id")>=returnId||"REJECTED".equalsIgnoreCase(s(r,"status")))continue;
   String csv=s(r,"serial_number");if(csv==null||csv.isBlank())legacyOffset+=(int)n(r,"quantity");
   else for(String sn:khanhnb08894.dao.PartSerialsDAO.splitSerials(csv))used.add(sn.toUpperCase(Locale.ROOT));
  }
  List<String> all=new ArrayList<>();
  for(JsonElement e:JsonTableAccess.rows("order_items")){JsonObject item=e.getAsJsonObject();if(n(item,"order_id")==orderId&&n(item,"part_id")==partId){all=khanhnb08894.dao.PartSerialsDAO.splitSerials(s(item,"serial_number"));break;}}
  List<String> selected=new ArrayList<>();int skipped=0;
  for(String sn:all){String key=sn.toUpperCase(Locale.ROOT);if(used.contains(key))continue;if(skipped<legacyOffset){skipped++;continue;}if(selected.size()>=qty)break;selected.add(sn);}
  return selected.isEmpty()?null:String.join(",",selected);
 }
 public boolean insertReturnRequest(ProductReturns x){try{
  JsonArray a=JsonTableAccess.rows("product_returns");JsonObject o=new JsonObject();o.addProperty("return_id",JsonTableAccess.nextId(a,"return_id"));
  o.addProperty("order_id",x.getOrderId());o.addProperty("part_id",x.getPartId());o.addProperty("quantity",x.getQuantity());
  String serials=x.getSerialNumber();if(serials==null||serials.isBlank())serials=resolveReturnSerials(a,o);nullable(o,"serial_number",serials);
  o.addProperty("reason",x.getReason());o.addProperty("requested_resolution",x.getRequestedResolution()==null?"REFUND":x.getRequestedResolution());o.addProperty("status","PENDING");o.addProperty("created_at",java.time.LocalDateTime.now().toString());
  a.add(o);JsonTableAccess.save("product_returns",a,"Create product return request");return true;
 }catch(Exception e){e.printStackTrace();return false;}}
 public boolean updateReturnStatus(int id,String status,String reason,int staff){try{JsonArray a=JsonTableAccess.rows("product_returns");JsonObject o=find(a,"return_id",id);if(o==null||!"PENDING".equalsIgnoreCase(s(o,"status")))return false;o.addProperty("status",status);nullable(o,"rejection_reason","REJECTED".equals(status)?reason:null);o.addProperty("processed_by",staff);JsonTableAccess.save("product_returns",a,"Update product return status");return true;}catch(Exception e){return false;}}
 public static boolean isSealedIntactCondition(String condition){
  String normalized=condition==null?"":condition.toLowerCase(Locale.ROOT);
  return normalized.contains("nguyên seal")&&normalized.contains("đầy đủ phụ kiện")
      &&!normalized.contains("trầy")&&!normalized.contains("hỏng")
      &&!normalized.contains("bóc seal")&&!normalized.contains("móp")
      &&!normalized.contains("thiếu phụ kiện")&&!normalized.contains("vào nước");
 }

 public String receiveReturn(int id,String condition,boolean restock,int staff){
  try(JsonUnitOfWork uow=JsonUnitOfWork.begin()){
   JsonArray a=uow.table("product_returns"),inv=uow.table("inventory"),tx=uow.table("inventory_transactions");
   JsonArray serialRows=uow.table("part_serials"),warrantyRows=uow.table("e_warranties");
   JsonObject r=find(a,"return_id",id);
   if(r==null||!"APPROVED".equalsIgnoreCase(s(r,"status")))return "Chỉ nhận hàng cho yêu cầu đã được duyệt!";
   int pid=r.get("part_id").getAsInt(),qty=r.get("quantity").getAsInt();
   if(qty<=0)return "Số lượng hàng hoàn trả không hợp lệ!";
   restock=isSealedIntactCondition(condition);
   JsonObject stock=find(inv,"part_id",pid);if(stock==null)return "Linh kiện chưa có bản ghi tồn kho!";
   int before=(int)n(stock,"stock_quantity"),damagedBefore=(int)n(stock,"damaged_quantity");
   String serialCsv=s(r,"serial_number");
   if(serialCsv==null||serialCsv.isBlank())serialCsv=resolveReturnSerials(a,r);
   if(serialCsv==null||serialCsv.isBlank())return "Không xác định được Serial đã bán để ghi nhận hàng hoàn trả.";
   List<String> returnSerials=khanhnb08894.dao.PartSerialsDAO.splitSerials(serialCsv);
   if(returnSerials.size()!=qty)return "Số Serial hoàn trả không khớp số lượng yêu cầu ("+returnSerials.size()+"/"+qty+").";
   Set<String> uniqueReturnSerials=new HashSet<>();
   for(String sn:returnSerials){
    if(!uniqueReturnSerials.add(sn.toUpperCase(Locale.ROOT)))return "Danh sách Serial hoàn trả có mã trùng.";
    boolean found=false;
    for(JsonElement se:serialRows){JsonObject sr=se.getAsJsonObject();if(sn.equalsIgnoreCase(s(sr,"serial_number"))&&pid==sr.get("part_id").getAsInt()&&"SOLD".equalsIgnoreCase(s(sr,"status"))){found=true;break;}}
    if(!found)return "Serial "+sn+" không thuộc linh kiện hoặc không còn ở trạng thái SOLD.";
   }
   // Chỉ cập nhật kho sau khi đã xác minh đầy đủ Serial SOLD của đơn hàng.
   stock.addProperty("stock_quantity",before+qty);
   if(!restock)stock.addProperty("damaged_quantity",damagedBefore+qty);
   stock.addProperty("updated_at",java.time.LocalDateTime.now().toString());
   if(s(r,"serial_number")==null||s(r,"serial_number").isBlank())r.addProperty("serial_number",serialCsv);
   for(String sn:returnSerials){
    for(JsonElement se:serialRows){JsonObject sr=se.getAsJsonObject();if(sn.equalsIgnoreCase(s(sr,"serial_number"))&&pid==sr.get("part_id").getAsInt()&&"SOLD".equalsIgnoreCase(s(sr,"status")))sr.addProperty("status",restock?"IN_STOCK":"DAMAGED");}
    for(JsonElement we:warrantyRows){JsonObject w=we.getAsJsonObject();if(sn.equalsIgnoreCase(s(w,"serial_number"))&&r.get("order_id").getAsInt()==n(w,"order_id")&&"ACTIVE".equalsIgnoreCase(s(w,"status")))w.addProperty("status","RETURNED");}
   }
   JsonObject t=new JsonObject();t.addProperty("part_id",pid);
   t.addProperty("transaction_type","CUSTOMER_RETURN");t.addProperty("quantity_change",qty);t.addProperty("quantity_before",before);t.addProperty("quantity_after",before+qty);
   t.addProperty("reference_type","RETURN");t.addProperty("reference_id",id);t.addProperty("reason",(restock?"Nhập lại kho nguyên seal: ":"Tiếp nhận hàng lỗi: ")+condition);
   t.addProperty("created_by",staff);t.addProperty("created_at",java.time.LocalDateTime.now().toString());t.addProperty("status","ACTIVE");uow.insert("inventory_transactions","transaction_id",t);
   r.addProperty("status","RECEIVED");r.addProperty("received_at",java.time.LocalDateTime.now().toString());r.addProperty("returned_condition",condition);r.addProperty("processed_by",staff);
   uow.commit("Receive customer return #"+id+" and restore returned Serial state");
   return null;
  }catch(Exception e){e.printStackTrace();return "Lỗi hệ thống khi ghi nhận hàng hoàn trả!";}
 }
 /** Xuất linh kiện thay thế cùng mã hàng; ghi kho, serial và yêu cầu đổi trả trong một commit JSON. */
 public String exchange(int id,int staff){
  try(JsonUnitOfWork uow=JsonUnitOfWork.begin()){
   JsonArray returns=uow.table("product_returns"),inventory=uow.table("inventory"),serialRows=uow.table("part_serials"),transactions=uow.table("inventory_transactions");
   JsonObject r=find(returns,"return_id",id);
   if(r==null||!"RECEIVED".equalsIgnoreCase(s(r,"status")))return "Chỉ đổi hàng cho yêu cầu đã nhận hàng hoàn trả!";
   int partId=(int)n(r,"part_id"),qty=(int)n(r,"quantity");
   JsonObject stock=find(inventory,"part_id",partId);
   if(stock==null)return "Không tìm thấy tồn kho của linh kiện cần đổi!";
   int before=(int)n(stock,"stock_quantity"),reserved=(int)n(stock,"reserved_quantity"),damaged=(int)n(stock,"damaged_quantity");
   int availableBefore=Math.max(0,before-reserved-damaged);
   if(availableBefore<qty)return "Không đủ hàng khả dụng để đổi mới "+qty+" sản phẩm!";
   Set<String> returnedSerials=new HashSet<>();
   String returnedCsv=s(r,"serial_number");
   if(returnedCsv!=null)for(String sn:returnedCsv.split(","))if(!sn.isBlank())returnedSerials.add(sn.trim().toUpperCase(Locale.ROOT));
   List<JsonObject> candidates=new ArrayList<>();boolean serialTracked=false;
   for(JsonElement e:serialRows){if(!e.isJsonObject())continue;JsonObject sr=e.getAsJsonObject();if((int)n(sr,"part_id")!=partId)continue;serialTracked=true;String sn=s(sr,"serial_number");if("IN_STOCK".equalsIgnoreCase(s(sr,"status"))&&sn!=null&&!returnedSerials.contains(sn.toUpperCase(Locale.ROOT)))candidates.add(sr);}
   candidates.sort((left,right)->{
    int cmp=khanhnb08894.dao.PartSerialsDAO.compareSerialNumbers(s(left,"serial_number"),s(right,"serial_number"));
    if(cmp!=0)return cmp;
    String lt=s(left,"imported_at"),rt=s(right,"imported_at");
    if(lt==null&&rt!=null)return 1;if(lt!=null&&rt==null)return -1;
    if(lt!=null&&(cmp=lt.compareTo(rt))!=0)return cmp;
    return Integer.compare((int)n(left,"serial_id"),(int)n(right,"serial_id"));
   });
   if(serialTracked&&candidates.size()<qty)return "Không đủ serial IN_STOCK khác serial hàng khách vừa trả để cấp đổi!";
   List<String> issued=new ArrayList<>();
   for(int x=0;x<Math.min(qty,candidates.size());x++){JsonObject sr=candidates.get(x);sr.addProperty("status","SOLD");issued.add(s(sr,"serial_number"));}
   stock.addProperty("stock_quantity",before-qty);stock.addProperty("updated_at",java.time.LocalDateTime.now().toString());
   JsonObject tx=new JsonObject();tx.addProperty("transaction_id",JsonTableAccess.nextId(transactions,"transaction_id"));tx.addProperty("part_id",partId);
   tx.addProperty("transaction_type","CUSTOMER_EXCHANGE");tx.addProperty("quantity_change",-qty);tx.addProperty("quantity_before",availableBefore);tx.addProperty("quantity_after",availableBefore-qty);
   tx.addProperty("reference_type","RETURN");tx.addProperty("reference_id",id);tx.addProperty("reason","Xuất "+qty+" linh kiện thay thế cho yêu cầu đổi trả #"+id);
   tx.addProperty("created_by",staff);tx.addProperty("created_at",java.time.LocalDateTime.now().toString());tx.addProperty("status","ACTIVE");transactions.add(tx);
   r.addProperty("status","EXCHANGED");r.addProperty("exchange_serial_number",issued.isEmpty()?null:String.join(",",issued));r.addProperty("exchanged_at",java.time.LocalDateTime.now().toString());r.addProperty("exchange_processed_by",staff);
   uow.commit("Exchange returned item #"+id);
   return null;
  }catch(Exception e){e.printStackTrace();return "Không thể xuất hàng đổi: "+e.getMessage();}
 }
 public double maxRefundAmount(int id){
  try{
   JsonArray returns=JsonTableAccess.rows("product_returns");
   JsonObject current=find(returns,"return_id",id);
   return calculateMaxRefundAmount(current,returns,JsonTableAccess.rows("orders"),JsonTableAccess.rows("order_items"));
  }catch(Exception e){return 0d;}
 }
 double calculateMaxRefundAmount(JsonObject current,JsonArray returns,JsonArray orders,JsonArray orderItems){
  try{
   if(current==null)return 0d;
   int orderId=(int)n(current,"order_id"),partId=(int)n(current,"part_id"),qty=(int)n(current,"quantity");
   JsonObject order=find(orders,"order_id",orderId);if(order==null||qty<=0)return 0d;
   BigDecimal lineGross=BigDecimal.ZERO;int boughtQty=0;
   for(JsonElement e:orderItems){
    JsonObject item=e.getAsJsonObject();
    if((int)n(item,"order_id")==orderId&&(int)n(item,"part_id")==partId){
     int itemQty=(int)n(item,"quantity");
     lineGross=lineGross.add(BigDecimal.valueOf(n(item,"unit_price")).multiply(BigDecimal.valueOf(itemQty)));
     boughtQty+=itemQty;
    }
   }
   if(lineGross.signum()<=0||boughtQty<=0||qty>boughtQty)return 0d;
   BigDecimal subtotal=BigDecimal.valueOf(n(order,"total_amount"));
   BigDecimal discount=BigDecimal.valueOf(n(order,"discount_amount"));
   BigDecimal allocatedDiscount=subtotal.signum()>0?discount.multiply(lineGross).divide(subtotal,8,RoundingMode.HALF_UP):BigDecimal.ZERO;
   BigDecimal netLine=lineGross.subtract(allocatedDiscount).max(BigDecimal.ZERO);
   BigDecimal maxForQty=netLine.multiply(BigDecimal.valueOf(qty)).divide(BigDecimal.valueOf(boughtQty),0,RoundingMode.HALF_UP);
   BigDecimal alreadyRefunded=BigDecimal.ZERO;
   for(JsonElement e:returns){
    JsonObject prior=e.getAsJsonObject();if((int)n(prior,"return_id")== (int)n(current,"return_id"))continue;
    if((int)n(prior,"order_id")==orderId&&(int)n(prior,"part_id")==partId&&"REFUNDED".equalsIgnoreCase(s(prior,"status")))
     alreadyRefunded=alreadyRefunded.add(BigDecimal.valueOf(n(prior,"refund_amount")));
   }
   return maxForQty.min(netLine.subtract(alreadyRefunded).max(BigDecimal.ZERO)).setScale(0,RoundingMode.HALF_UP).doubleValue();
  }catch(Exception e){return 0d;}
 }
 public boolean refund(int id,double amount,String method,String tx,int staff){try{BigDecimal requested=BigDecimal.valueOf(amount).setScale(0,RoundingMode.HALF_UP),maximum=BigDecimal.valueOf(maxRefundAmount(id)).setScale(0,RoundingMode.HALF_UP);if(requested.signum()<=0||requested.compareTo(maximum)>0)return false;JsonArray a=JsonTableAccess.rows("product_returns");JsonObject r=find(a,"return_id",id);if(r==null||!"RECEIVED".equalsIgnoreCase(s(r,"status")))return false;r.addProperty("status","REFUNDED");r.addProperty("refund_amount",requested.doubleValue());r.addProperty("refund_method",method);nullable(r,"refund_transaction_code",tx);r.addProperty("refunded_at",java.time.LocalDateTime.now().toString());r.addProperty("processed_by",staff);JsonTableAccess.save("product_returns",a,"Refund customer return");return true;}catch(Exception e){e.printStackTrace();return false;}}
 private static void nullable(JsonObject o,String k,String v){if(v==null||v.isBlank())o.add(k,JsonNull.INSTANCE);else o.addProperty(k,v);}
}