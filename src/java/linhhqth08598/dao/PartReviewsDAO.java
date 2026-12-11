package linhhqth08598.dao;
import com.google.gson.*;import fourSome.model.*;import fourSome.util.JsonTableAccess;import java.util.*;
public class PartReviewsDAO{
 private JsonArray rows(String t)throws Exception{return JsonTableAccess.rows(t);}private JsonObject byId(JsonArray a,String k,int id){for(JsonElement e:a){JsonObject o=e.getAsJsonObject();if(o.has(k)&&!o.get(k).isJsonNull()&&o.get(k).getAsInt()==id)return o;}return null;}
 private String str(JsonObject o,String k){return o.has(k)&&!o.get(k).isJsonNull()?o.get(k).getAsString():null;}
 public List<PartReviews> getAll(){try{return JsonTableAccess.listOrdered("part_reviews",PartReviews.class,"created_at",true);}catch(Exception e){return new ArrayList<>();}}
 public boolean insertReviewImage(int id,String image){try{JsonArray a=rows("part_review_images");JsonObject o=new JsonObject();o.addProperty("image_id",JsonTableAccess.nextId(a,"image_id"));o.addProperty("review_id",id);o.addProperty("image_url",image);o.addProperty("status","ACTIVE");a.add(o);JsonTableAccess.save("part_review_images",a,"Add review image");return true;}catch(Exception e){return false;}}
 public List<PartReviewImages> getImagesByReviewId(int id){List<PartReviewImages> out=new ArrayList<>();try{for(PartReviewImages x:JsonTableAccess.list("part_review_images",PartReviewImages.class))if(x.getReviewId()!=null&&x.getReviewId()==id&&"ACTIVE".equalsIgnoreCase(x.getStatus()))out.add(x);}catch(Exception e){}return out;}
 public boolean insertReview(PartReviews r){try{JsonArray a=rows("part_reviews");JsonObject o=new JsonObject();int id=JsonTableAccess.nextId(a,"review_id");o.addProperty("review_id",id);o.addProperty("user_id",r.getUserId());o.addProperty("part_id",r.getPartId());nullable(o,"order_id",r.getOrderId());o.addProperty("quality_rating",r.getQualityRating());nullable(o,"performance_rating",r.getPerformanceRating());o.addProperty("comment",r.getComment());o.addProperty("status","VISIBLE");o.addProperty("created_at",java.time.LocalDateTime.now().toString());a.add(o);JsonTableAccess.save("part_reviews",a,"Create part review");r.setReviewId(id);return true;}catch(Exception e){return false;}}
 private static void nullable(JsonObject o,String k,Object v){if(v==null)o.add(k,JsonNull.INSTANCE);else if(v instanceof Number n)o.addProperty(k,n);else o.addProperty(k,String.valueOf(v));}
 private List<PartReviews> details(Integer partId, boolean admin) {
     List<PartReviews> out = new ArrayList<>();
     try {
         JsonArray reviewRows = rows("part_reviews");
         JsonArray userRows = rows("users");
         JsonArray partRows = rows("parts");
         JsonArray imageRows = rows("part_review_images");
         Map<Integer, java.util.Date> createdAtByReview = new HashMap<>();
         for (PartReviews item : JsonTableAccess.list("part_reviews", PartReviews.class)) {
             if (item.getReviewId() != null) createdAtByReview.put(item.getReviewId(), item.getCreatedAt());
         }
         Map<Integer, JsonObject> usersById = new HashMap<>();
         for (JsonElement item : userRows) if (item.isJsonObject()) {
             JsonObject row = item.getAsJsonObject();
             int id = row.has("user_id") && !row.get("user_id").isJsonNull() ? row.get("user_id").getAsInt() : 0;
             usersById.put(id, row);
         }
         Map<Integer, JsonObject> partsById = new HashMap<>();
         for (JsonElement item : partRows) if (item.isJsonObject()) {
             JsonObject row = item.getAsJsonObject();
             int id = row.has("part_id") && !row.get("part_id").isJsonNull() ? row.get("part_id").getAsInt() : 0;
             partsById.put(id, row);
         }
         Map<Integer, String> imageByReview = new HashMap<>();
         for (JsonElement item : imageRows) if (item.isJsonObject()) {
             JsonObject row = item.getAsJsonObject();
             if (!"ACTIVE".equalsIgnoreCase(str(row, "status"))) continue;
             int id = row.has("review_id") && !row.get("review_id").isJsonNull() ? row.get("review_id").getAsInt() : 0;
             if (id > 0) imageByReview.putIfAbsent(id, str(row, "image_url"));
         }
         for (JsonElement item : reviewRows) {
             if (!item.isJsonObject()) continue;
             JsonObject row = item.getAsJsonObject();
             int rowPartId = row.has("part_id") && !row.get("part_id").isJsonNull() ? row.get("part_id").getAsInt() : 0;
             if (partId != null && rowPartId != partId) continue;
             if (!admin && !"VISIBLE".equalsIgnoreCase(str(row, "status"))) continue;
             int reviewId = row.has("review_id") && !row.get("review_id").isJsonNull() ? row.get("review_id").getAsInt() : 0;
             int userId = row.has("user_id") && !row.get("user_id").isJsonNull() ? row.get("user_id").getAsInt() : 0;
             JsonObject user = usersById.get(userId);
             JsonObject part = partsById.get(rowPartId);
             PartReviews review = new PartReviews();
             review.setReviewId(reviewId);
             review.setUserId(userId);
             review.setPartId(rowPartId);
             review.setOrderId(row.has("order_id") && !row.get("order_id").isJsonNull() ? row.get("order_id").getAsInt() : null);
             review.setQualityRating(row.has("quality_rating") && !row.get("quality_rating").isJsonNull() ? row.get("quality_rating").getAsDouble() : null);
             review.setPerformanceRating(row.has("performance_rating") && !row.get("performance_rating").isJsonNull() ? row.get("performance_rating").getAsInt() : null);
             review.setComment(str(row, "comment"));
             review.setStatus(str(row, "status"));
             review.setCreatedAt(createdAtByReview.get(reviewId));
             if (user != null) review.setUserName(str(user, "full_name"));
             if (part != null) review.setPartName(str(part, "part_name"));
             review.setImageUrl(imageByReview.get(reviewId));
             out.add(review);
         }
     } catch (Exception e) {
         System.err.println("[PartReviewsDAO.details] " + e.getMessage());
     }
     out.sort(Comparator.comparing(PartReviews::getCreatedAt, Comparator.nullsLast(Comparator.reverseOrder())));
     return out;
 }
 public List<PartReviews> getReviewsByPartId(int id){return details(id,false);}public List<PartReviews> getAllForAdmin(){return details(null,true);}
 public boolean updateStatus(int id,String status){try{JsonArray a=rows("part_reviews");JsonObject o=byId(a,"review_id",id);if(o==null)return false;o.addProperty("status",status);JsonTableAccess.save("part_reviews",a,"Update review status");return true;}catch(Exception e){return false;}}
 public boolean isReviewable(int uid,int pid,int oid){try{JsonArray orders=rows("orders"),items=rows("order_items"),reviews=rows("part_reviews");JsonObject order=byId(orders,"order_id",oid);if(order==null||order.get("user_id").getAsInt()!=uid||!("DELIVERED".equalsIgnoreCase(str(order,"order_status")) || "COMPLETED".equalsIgnoreCase(str(order,"order_status"))))return false;boolean purchased=false;for(JsonElement e:items)if(e.getAsJsonObject().get("order_id").getAsInt()==oid&&e.getAsJsonObject().get("part_id").getAsInt()==pid)purchased=true;if(!purchased)return false;for(JsonElement e:reviews){JsonObject r=e.getAsJsonObject();if(r.get("user_id").getAsInt()==uid&&r.get("part_id").getAsInt()==pid&&r.has("order_id")&&!r.get("order_id").isJsonNull()&&r.get("order_id").getAsInt()==oid)return false;}return true;}catch(Exception e){return false;}}
 public int findReviewableOrderId(int uid, int pid) {
     try {
         JsonArray orders = rows("orders");
         JsonArray items = rows("order_items");
         JsonArray reviews = rows("part_reviews");
         Set<Integer> purchasedOrderIds = new HashSet<>();
         for (JsonElement item : items) {
             if (!item.isJsonObject()) continue;
             JsonObject row = item.getAsJsonObject();
             if (row.has("part_id") && !row.get("part_id").isJsonNull()
                     && row.get("part_id").getAsInt() == pid
                     && row.has("order_id") && !row.get("order_id").isJsonNull()) {
                 purchasedOrderIds.add(row.get("order_id").getAsInt());
             }
         }
         Set<Integer> reviewedOrderIds = new HashSet<>();
         for (JsonElement item : reviews) {
             if (!item.isJsonObject()) continue;
             JsonObject row = item.getAsJsonObject();
             if (row.has("user_id") && !row.get("user_id").isJsonNull()
                     && row.get("user_id").getAsInt() == uid
                     && row.has("part_id") && !row.get("part_id").isJsonNull()
                     && row.get("part_id").getAsInt() == pid
                     && row.has("order_id") && !row.get("order_id").isJsonNull()) {
                 reviewedOrderIds.add(row.get("order_id").getAsInt());
             }
         }
         int bestOrderId = -1;
         for (JsonElement item : orders) {
             if (!item.isJsonObject()) continue;
             JsonObject order = item.getAsJsonObject();
             if (!order.has("user_id") || order.get("user_id").isJsonNull()
                     || order.get("user_id").getAsInt() != uid) continue;
             String status = str(order, "order_status");
             if (!"DELIVERED".equalsIgnoreCase(status) && !"COMPLETED".equalsIgnoreCase(status)) continue;
             if (!order.has("order_id") || order.get("order_id").isJsonNull()) continue;
             int orderId = order.get("order_id").getAsInt();
             if (purchasedOrderIds.contains(orderId) && !reviewedOrderIds.contains(orderId)) {
                 bestOrderId = Math.max(bestOrderId, orderId);
             }
         }
         return bestOrderId;
     } catch (Exception e) {
         return -1;
     }
 }
 public boolean reviewBuild(int id,int uid,int rating,String comment){try{JsonArray a=rows("pc_builds");for(JsonElement e:a){JsonObject o=e.getAsJsonObject();if(o.get("build_id").getAsInt()==id&&o.has("user_id")&&!o.get("user_id").isJsonNull()&&o.get("user_id").getAsInt()==uid&&"SAVED".equalsIgnoreCase(str(o,"status"))){o.addProperty("review_rating",rating);o.addProperty("review_comment",comment);JsonTableAccess.save("pc_builds",a,"Review saved build");return true;}}}catch(Exception e){}return false;}
 public boolean reviewAssembly(int id,int uid,int rating,String feedback){try{JsonArray a=rows("assembly_orders");for(JsonElement e:a){JsonObject o=e.getAsJsonObject();if(o.get("assembly_id").getAsInt()==id&&o.get("user_id").getAsInt()==uid&&Set.of("HANDED_OVER","COMPLETED").contains(str(o,"status"))&&(!o.has("customer_rating")||o.get("customer_rating").isJsonNull())){o.addProperty("customer_rating",rating);o.addProperty("customer_feedback",feedback);JsonTableAccess.save("assembly_orders",a,"Review assembly order");return true;}}}catch(Exception e){}return false;}
 public List<Map<String,Object>> findAssembliesOfUser(int uid){
  List<Map<String,Object>> out=new ArrayList<>();
  try{JsonArray a=rows("assembly_orders");for(JsonElement e:a){JsonObject o=e.getAsJsonObject();if(o.get("user_id").getAsInt()!=uid)continue;
   Map<String,Object> m=new LinkedHashMap<>();m.put("assemblyId",o.get("assembly_id").getAsInt());m.put("type",str(o,"assembly_type"));m.put("status",str(o,"status"));
   String scheduled=str(o,"scheduled_date");try{m.put("scheduledDate",scheduled==null?null:java.time.LocalDateTime.parse(scheduled).format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")));}catch(Exception ignored){m.put("scheduledDate",scheduled);}
   m.put("createdAt",str(o,"created_at"));m.put("scheduledDateFilter",scheduled);m.put("rating",o.has("customer_rating")&&!o.get("customer_rating").isJsonNull()?o.get("customer_rating").getAsInt():null);m.put("feedback",str(o,"customer_feedback"));out.add(m);
  }out.sort((x,y)->Integer.compare((Integer)y.get("assemblyId"),(Integer)x.get("assemblyId")));}catch(Exception e){}return out;
 }
 public boolean insertPartReport(int uid,int pid,String code,String subject,String content){try{JsonArray a=rows("support_tickets");JsonObject o=new JsonObject();o.addProperty("ticket_id",JsonTableAccess.nextId(a,"ticket_id"));o.addProperty("ticket_code",code);o.addProperty("user_id",uid);o.addProperty("ticket_type","PRODUCT_REPORT");o.addProperty("subject",subject);o.addProperty("content",content);o.addProperty("part_id",pid);o.addProperty("priority","NORMAL");o.addProperty("status","OPEN");o.addProperty("created_at",java.time.LocalDateTime.now().toString());a.add(o);JsonTableAccess.save("support_tickets",a,"Create product report ticket");return true;}catch(Exception e){return false;}}
}