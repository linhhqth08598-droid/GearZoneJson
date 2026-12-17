package linhhqth08598.dao;
import com.google.gson.*;import fourSome.model.*;import fourSome.util.JsonTableAccess;import java.util.*;
public class GuestDataDAO{
 private JsonObject find(JsonArray a,String k,int id){for(JsonElement e:a){JsonObject o=e.getAsJsonObject();if(o.has(k)&&!o.get(k).isJsonNull()&&o.get(k).getAsInt()==id)return o;}return null;}
 public boolean partExists(int id){try{JsonObject p=find(JsonTableAccess.rows("parts"),"part_id",id);return p!=null&&"ACTIVE".equalsIgnoreCase(p.get("status").getAsString());}catch(Exception e){return false;}}
 public double currentPrice(int id){try{JsonObject p=find(JsonTableAccess.rows("parts"),"part_id",id);if(p!=null&&"ACTIVE".equalsIgnoreCase(p.get("status").getAsString())){double s=p.has("sale_price")&&!p.get("sale_price").isJsonNull()?p.get("sale_price").getAsDouble():0;return s>0?s:p.get("base_price").getAsDouble();}}catch(Exception e){}return -1;}
 private String image(int pid,JsonArray media){
  for(JsonElement e:media){
   try{
    JsonObject o=e.getAsJsonObject();
    if(valueInt(o,"part_id")==pid&&o.has("is_primary")&&!o.get("is_primary").isJsonNull()
      &&o.get("is_primary").getAsBoolean()&&"ACTIVE".equalsIgnoreCase(valueString(o,"status"))){
     return valueString(o,"media_url");
    }
   }catch(Exception ignored){}
  }
  return null;
 }
 public List<UserWishlists> wishlist(List<Integer> ids){List<UserWishlists> out=new ArrayList<>();if(ids==null)return out;try{JsonArray parts=JsonTableAccess.rows("parts"),media=JsonTableAccess.rows("part_media");List<Integer> rev=new ArrayList<>(ids);Collections.reverse(rev);for(Integer id:rev){JsonObject p=find(parts,"part_id",id);if(p==null||!"ACTIVE".equalsIgnoreCase(p.get("status").getAsString()))continue;UserWishlists w=new UserWishlists();w.setWishlistId(id);w.setPartId(id);w.setCreatedAt(new Date());w.setStatus("ACTIVE");w.setPartName(p.get("part_name").getAsString());w.setProductCode(p.get("product_code").getAsString());w.setSalePrice(currentPrice(id));w.setPrimaryImageUrl(image(id,media));out.add(w);}}catch(Exception e){}return out;}
 public List<PriceDropNotifications> alerts(Map<Integer,Double> targets){List<PriceDropNotifications> out=new ArrayList<>();if(targets==null)return out;try{JsonArray parts=JsonTableAccess.rows("parts"),media=JsonTableAccess.rows("part_media");List<Integer> ids=new ArrayList<>(targets.keySet());Collections.reverse(ids);for(Integer id:ids){JsonObject p=find(parts,"part_id",id);if(p==null||!"ACTIVE".equalsIgnoreCase(p.get("status").getAsString()))continue;PriceDropNotifications n=new PriceDropNotifications();n.setNotificationId(id);n.setPartId(id);n.setTargetPrice(targets.get(id));n.setCurrentPrice(currentPrice(id));n.setIsNotified(n.getCurrentPrice()<n.getTargetPrice());n.setCreatedAt(new Date());n.setStatus("ACTIVE");n.setPartName(p.get("part_name").getAsString());n.setImageUrl(image(id,media));out.add(n);}}catch(Exception e){}return out;}
 public List<OrderHistoryItem> orderHistory(List<Integer> ids){
  List<OrderHistoryItem> out=new ArrayList<>();
  if(ids==null||ids.isEmpty())return out;
  try{
   JsonArray orders=JsonTableAccess.rows("orders"),items=JsonTableAccess.rows("order_items"),
    parts=JsonTableAccess.rows("parts"),cats=JsonTableAccess.rows("categories"),
    brands=JsonTableAccess.rows("brands"),media=JsonTableAccess.rows("part_media"),
    returns=JsonTableAccess.rows("product_returns");
   List<Integer> newestFirst=new ArrayList<>(ids);
   newestFirst.sort(Collections.reverseOrder());
   for(Integer id:newestFirst){
    try{
     JsonObject o=find(orders,"order_id",id);
     if(o==null)continue;
     for(JsonElement e:items){
      try{
       JsonObject i=e.getAsJsonObject();
       if(valueInt(i,"order_id")!=id)continue;
       JsonObject p=find(parts,"part_id",valueInt(i,"part_id"));
       if(p==null)continue;
       OrderHistoryItem x=new OrderHistoryItem();
       x.setOrderId(id);
       x.setOrderCode(valueString(o,"order_code"));
       x.setOrderStatus(valueString(o,"order_status"));
       x.setTotalAmount(valueDouble(o,"final_amount"));
       String created=valueString(o,"created_at");
       if(created!=null){
        try{
         String normalized=created.trim();
         if(!normalized.contains("T") && normalized.contains(" ")) normalized=normalized.replaceFirst(" ","T");
         try{
          java.time.LocalDateTime local=java.time.LocalDateTime.parse(normalized);
          x.setOrderDate(java.util.Date.from(local.atZone(java.time.ZoneId.of("Asia/Ho_Chi_Minh")).toInstant()));
         }catch(java.time.format.DateTimeParseException localParse){
          x.setOrderDate(java.util.Date.from(java.time.OffsetDateTime.parse(normalized).toInstant()));
         }
        }catch(Exception ignored){}
       }
       x.setPartId(valueInt(p,"part_id"));
       x.setPartName(valueString(p,"part_name"));
       x.setQuantity(valueInt(i,"quantity"));
       x.setUnitPrice(valueDouble(i,"unit_price"));
       x.setSerialNumber(valueString(i,"serial_number"));

       // Tính số lượng đổi trả đã được giữ chỗ hoặc hoàn tiền theo đúng từng dòng đơn.
       // REFUNDED vẫn phải được tính là đã sử dụng quyền đổi trả, không được mở lại nút.
       int reservedReturnQty=0, refundedQty=0;
       double itemRefundedAmount=0d, orderRefundedAmount=0d;
       String latestReturnStatus=null;
       String latestReturnCreatedAt=null;
       for(JsonElement re:returns){
        try{
         JsonObject rr=re.getAsJsonObject();
         if(valueInt(rr,"order_id")!=id)continue;
         String returnStatus=valueString(rr,"status");
         if(!"REJECTED".equalsIgnoreCase(returnStatus)){
          if(valueInt(rr,"part_id")==x.getPartId())reservedReturnQty+=valueInt(rr,"quantity");
         }
         if("REFUNDED".equalsIgnoreCase(returnStatus)){
          double refund=valueDouble(rr,"refund_amount");
          orderRefundedAmount+=refund;
          if(valueInt(rr,"part_id")==x.getPartId()){
           refundedQty+=valueInt(rr,"quantity");
           itemRefundedAmount+=refund;
          }
         }
         if(valueInt(rr,"part_id")==x.getPartId() && returnStatus!=null){
          String createdAt=valueString(rr,"created_at");
          if(latestReturnCreatedAt==null || (createdAt!=null && createdAt.compareTo(latestReturnCreatedAt)>0)){
           latestReturnCreatedAt=createdAt;
           latestReturnStatus=returnStatus;
          }
         }
        }catch(Exception returnRowError){
         System.err.println("[OrderHistory] Bỏ qua dòng đổi trả lỗi của đơn "+id);
        }
       }
       x.setReturnReservedQty(reservedReturnQty);
       x.setRefundedQty(refundedQty);
       x.setRefundedAmount(itemRefundedAmount);
       x.setReturnStatus(latestReturnStatus);
       x.setOrderRefundedAmount(orderRefundedAmount);
       int categoryId=valueInt(p,"category_id"),brandId=valueInt(p,"brand_id");
       JsonObject c=categoryId>0?find(cats,"category_id",categoryId):null;
       JsonObject b=brandId>0?find(brands,"brand_id",brandId):null;
       if(c!=null){x.setCategoryId(valueInt(c,"category_id"));x.setCategoryName(valueString(c,"category_name"));}
       if(b!=null){x.setBrandId(valueInt(b,"brand_id"));x.setBrandName(valueString(b,"brand_name"));}
       x.setImageUrl(image(x.getPartId(),media));
       out.add(x);
      }catch(Exception itemError){
       System.err.println("[OrderHistory] Bỏ qua dòng sản phẩm lỗi của đơn "+id+": "+itemError.getClass().getSimpleName());
      }
     }
    }catch(Exception orderError){
     System.err.println("[OrderHistory] Bỏ qua đơn "+id+": "+orderError.getClass().getSimpleName());
    }
   }
  }catch(Exception e){e.printStackTrace();}
  return out;
 }
 private int valueInt(JsonObject o,String key){
  try{return o==null||!o.has(key)||o.get(key).isJsonNull()?0:o.get(key).getAsInt();}
  catch(Exception ex){return 0;}
 }
 private double valueDouble(JsonObject o,String key){
  try{return o==null||!o.has(key)||o.get(key).isJsonNull()?0d:o.get(key).getAsDouble();}
  catch(Exception ex){return 0d;}
 }
 private String valueString(JsonObject o,String key){
  try{return o==null||!o.has(key)||o.get(key).isJsonNull()?null:o.get(key).getAsString();}
  catch(Exception ex){return null;}
 }
 public List<PcBuildHistoryItem> buildHistory(List<Integer> ids){List<PcBuildHistoryItem> out=new ArrayList<>();if(ids==null)return out;try{JsonArray builds=JsonTableAccess.rows("pc_builds");UserWishlistsDAO d=new UserWishlistsDAO();for(Integer id:ids){JsonObject b=find(builds,"build_id",id);if(b==null||!b.get("user_id").isJsonNull()||!Set.of("SAVED","DRAFT").contains(b.get("status").getAsString()))continue;PcBuildHistoryItem x=new PcBuildHistoryItem();x.setBuildId(id);x.setBuildName(b.get("build_name").getAsString());x.setTotalPrice(b.get("total_price").getAsDouble());x.setStatus(b.get("status").getAsString());x.setShareToken(b.get("share_token").getAsString());x.setDetails(d.getPcBuildDetails(id));out.add(x);}}catch(Exception e){}return out;}
}