package dungntth08581.dao;
import com.google.gson.*;import fourSome.model.EWarranties;import fourSome.util.JsonTableAccess;import java.util.*;
public class EWarrantiesDAO{
 public List<EWarranties> getAll(){
  try{
   List<EWarranties> out=new ArrayList<>();
   for(JsonElement e:JsonTableAccess.rows("e_warranties")){
    if(e!=null&&e.isJsonObject())out.add(fromJson(e.getAsJsonObject()));
   }
   out.sort(Comparator.comparing(EWarranties::getWarrantyId,Comparator.nullsFirst(Integer::compareTo)));
   return out;
  }catch(Exception e){System.err.println("[EWarrantiesDAO.getAll] "+e.getMessage());return new ArrayList<>();}
 }
 private static EWarranties fromJson(JsonObject o){
  EWarranties w=new EWarranties();
  w.setWarrantyId(intValue(o,"warranty_id"));
  w.setWarrantyCode(stringValue(o,"warranty_code"));
  w.setSerialNumber(stringValue(o,"serial_number"));
  w.setPartId(intValue(o,"part_id"));
  w.setOrderId(intValue(o,"order_id"));
  w.setStartDate(parseDate(stringValue(o,"start_date")));
  w.setEndDate(parseDate(stringValue(o,"end_date")));
  w.setStatus(stringValue(o,"status"));
  w.setDocumentUrl(stringValue(o,"document_url"));
  return w;
 }
 private static Integer intValue(JsonObject o,String key){
  try{return o.has(key)&&!o.get(key).isJsonNull()?o.get(key).getAsInt():null;}catch(Exception e){return null;}
 }
 private static String stringValue(JsonObject o,String key){
  try{return o.has(key)&&!o.get(key).isJsonNull()?o.get(key).getAsString():null;}catch(Exception e){return null;}
 }
 private static Date parseDate(String value){
  if(value==null||value.isBlank())return null;
  try{return Date.from(java.time.Instant.parse(value));}catch(Exception ignored){}
  try{return Date.from(java.time.OffsetDateTime.parse(value).toInstant());}catch(Exception ignored){}
  try{return Date.from(java.time.LocalDateTime.parse(value).atZone(java.time.ZoneId.systemDefault()).toInstant());}catch(Exception ignored){}
  for(String pattern:new String[]{"yyyy-MM-dd'T'HH:mm:ss.SSS","yyyy-MM-dd'T'HH:mm:ss","yyyy-MM-dd"}){
   try{java.text.SimpleDateFormat f=new java.text.SimpleDateFormat(pattern,java.util.Locale.ROOT);f.setLenient(false);return f.parse(value);}catch(Exception ignored){}
  }
  return null;
 }
 private JsonObject byId(JsonArray a,int id){return byId(a,"warranty_id",id);}
 private JsonObject byId(JsonArray a,String idColumn,int id){
  for(JsonElement e:a){if(!e.isJsonObject())continue;JsonObject o=e.getAsJsonObject();if(intValue(o,idColumn)!=null&&intValue(o,idColumn)==id)return o;}
  return null;
 }
 public EWarranties findById(int id){try{for(EWarranties x:getAll())if(x.getWarrantyId()!=null&&x.getWarrantyId()==id)return x;}catch(Exception e){}return null;}
 public EWarranties findBySerialNumber(String sn){try{for(EWarranties x:getAll())if(Objects.equals(sn,x.getSerialNumber()))return x;}catch(Exception e){}return null;}
 public List<EWarranties> findByOrderId(int id){List<EWarranties> out=new ArrayList<>();for(EWarranties x:getAll())if(x.getOrderId()!=null&&x.getOrderId()==id)out.add(x);out.sort(Comparator.comparing(EWarranties::getWarrantyId));return out;}
 public List<HashMap<String,Object>> listAllDetailed(){List<HashMap<String,Object>> out=new ArrayList<>();for(EWarranties w:getAll()){HashMap<String,Object> row=detail(w);if(row!=null)out.add(row);}out.sort((a,b)->Integer.compare((Integer)b.get("warrantyId"),(Integer)a.get("warrantyId")));return out;}
 public HashMap<String,Object> findPartWarrantyPolicy(String code){try{JsonArray parts=JsonTableAccess.rows("parts"),cats=JsonTableAccess.rows("categories"),brands=JsonTableAccess.rows("brands");for(JsonElement e:parts){JsonObject p=e.getAsJsonObject();if(!Objects.equals(code,p.get("product_code").getAsString()))continue;HashMap<String,Object> m=new HashMap<>();m.put("partId",p.get("part_id").getAsInt());m.put("productCode",p.get("product_code").getAsString());m.put("partName",p.get("part_name").getAsString());m.put("warrantyMonths",p.get("warranty_months").getAsInt());JsonObject c=byId(cats,"category_id",p.get("category_id").getAsInt()),b=byId(brands,"brand_id",p.get("brand_id").getAsInt());m.put("categoryName",c==null?null:c.get("category_name").getAsString());m.put("brandName",b==null?null:b.get("brand_name").getAsString());return m;}}catch(Exception e){}return null;}
 public List<HashMap<String,Object>> searchPublic(String kw){
  List<HashMap<String,Object>> out=new ArrayList<>();
  if(kw==null||kw.isBlank())return out;
  try{
   List<EWarranties> all=getAll();
   List<EWarranties> serialMatches=new ArrayList<>();
   for(EWarranties w:all)if(kw.equalsIgnoreCase(w.getSerialNumber()))serialMatches.add(w);
   if(!serialMatches.isEmpty()){
    serialMatches.sort(Comparator.comparing(EWarranties::getStartDate,Comparator.nullsLast(Comparator.reverseOrder())));
    HashMap<String,Object> latest=detail(serialMatches.get(0));if(latest!=null)out.add(latest);
    return out;
   }
   for(EWarranties w:all)if(Objects.equals(kw,w.getWarrantyCode())){HashMap<String,Object> m=detail(w);if(m!=null)out.add(m);}
   if(!out.isEmpty())return out;
   for(EWarranties w:all){JsonObject p=byId(JsonTableAccess.rows("parts"),"part_id",w.getPartId());if(p!=null&&Objects.equals(kw,p.get("product_code").getAsString())){HashMap<String,Object> m=detail(w);if(m!=null)out.add(m);}}
  }catch(Exception e){}
  out.sort((a,b)->String.valueOf(b.get("startDate")).compareTo(String.valueOf(a.get("startDate"))));
  return out;
 }
 public List<HashMap<String,Object>> findByUserId(int uid){List<HashMap<String,Object>> out=new ArrayList<>();try{JsonArray orders=JsonTableAccess.rows("orders");for(EWarranties w:getAll()){JsonObject o=byId(orders,"order_id",w.getOrderId());if(o!=null&&o.get("user_id").getAsInt()==uid)out.add(detail(w));}}catch(Exception e){}return out;}
 private HashMap<String,Object> detail(EWarranties w){try{JsonObject p=byId(JsonTableAccess.rows("parts"),"part_id",w.getPartId()),o=byId(JsonTableAccess.rows("orders"),"order_id",w.getOrderId());if(p==null||o==null)return null;HashMap<String,Object> m=new HashMap<>();m.put("warrantyId",w.getWarrantyId());m.put("warrantyCode",w.getWarrantyCode());m.put("serialNumber",w.getSerialNumber());m.put("partId",w.getPartId());m.put("partName",p.get("part_name").getAsString());m.put("productCode",p.get("product_code").getAsString());m.put("warrantyMonths",p.get("warranty_months").getAsInt());m.put("categoryId",intValue(p,"category_id"));m.put("brandId",intValue(p,"brand_id"));JsonObject brand=byId(JsonTableAccess.rows("brands"),"brand_id",p.get("brand_id").getAsInt());m.put("brandName",brand==null?null:stringValue(brand,"brand_name"));m.put("warrantyPolicy",brand==null?null:stringValue(brand,"warranty_policy"));m.put("warrantyExclusions",brand==null?null:stringValue(brand,"warranty_exclusions"));m.put("warrantyServiceCenter",brand==null?null:stringValue(brand,"warranty_service_center"));m.put("orderId",w.getOrderId());m.put("orderCode",o.get("order_code").getAsString());m.put("userId",o.get("user_id").getAsInt());JsonObject user=null;for(JsonElement ue:JsonTableAccess.rows("users")){JsonObject candidate=ue.getAsJsonObject();if(candidate.has("user_id")&&!candidate.get("user_id").isJsonNull()&&candidate.get("user_id").getAsInt()==o.get("user_id").getAsInt()){user=candidate;break;}}m.put("customerName",user==null?null:(user.has("full_name")&&!user.get("full_name").isJsonNull()?user.get("full_name").getAsString():null));m.put("customerEmail",user==null?null:(user.has("email")&&!user.get("email").isJsonNull()?user.get("email").getAsString():null));m.put("customerPhone",user==null?null:stringValue(user,"phone_number"));m.put("purchaseDate",parseDate(stringValue(o,"created_at")));m.put("startDate",w.getStartDate());m.put("endDate",w.getEndDate());m.put("status",w.getStatus());m.put("documentUrl",w.getDocumentUrl());return m;}catch(Exception e){return null;}}
 public int insert(EWarranties w){try{JsonArray a=JsonTableAccess.rows("e_warranties");JsonObject o=new JsonObject();int id=JsonTableAccess.nextId(a,"warranty_id");o.addProperty("warranty_id",id);o.addProperty("warranty_code",w.getWarrantyCode());o.addProperty("serial_number",w.getSerialNumber());o.addProperty("part_id",w.getPartId());o.addProperty("order_id",w.getOrderId());date(o,"start_date",w.getStartDate());date(o,"end_date",w.getEndDate());o.addProperty("status",w.getStatus());nullable(o,"document_url",w.getDocumentUrl());a.add(o);JsonTableAccess.save("e_warranties",a,"Create e-warranty");return id;}catch(Exception e){throw new IllegalStateException(e);}}
 public boolean updateSerialNumber(int id,String sn){try{JsonArray a=JsonTableAccess.rows("e_warranties");JsonObject o=byId(a,id);if(o==null)return false;o.addProperty("serial_number",sn);JsonTableAccess.save("e_warranties",a,"Update warranty serial");return true;}catch(Exception e){throw new IllegalStateException(e);}}
 public boolean updateStatus(int id,String status){try{JsonArray a=JsonTableAccess.rows("e_warranties");JsonObject o=byId(a,id);if(o==null)return false;o.addProperty("status",status);JsonTableAccess.save("e_warranties",a,"Update warranty status");return true;}catch(Exception e){return false;}}
 public int updateWarrantyMonthsByCategory(int cid,int months){return updateMonths("category_id",cid,months);}
 public boolean updateWarrantyMonthsByPart(int pid,int months){return updateMonths("part_id",pid,months)>0;}
 private int updateMonths(String key,int id,int months){try{JsonArray a=JsonTableAccess.rows("parts");int n=0;for(JsonElement e:a){JsonObject o=e.getAsJsonObject();if(o.get(key).getAsInt()==id){o.addProperty("warranty_months",months);n++;}}if(n>0)JsonTableAccess.save("parts",a,"Update warranty duration");return n;}catch(Exception e){throw new IllegalStateException(e);}}
 private static void date(JsonObject o,String k,java.util.Date d){if(d==null)o.add(k,JsonNull.INSTANCE);else o.addProperty(k,new java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS").format(d));}
 private static void nullable(JsonObject o,String k,String v){if(v==null)o.add(k,JsonNull.INSTANCE);else o.addProperty(k,v);}
}