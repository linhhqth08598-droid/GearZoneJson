package linhhqth08598.dao;
import com.google.gson.*;import fourSome.model.*;import fourSome.util.JsonTableAccess;import java.util.*;
public class UserWishlistsDAO{
 private JsonArray rows(String t)throws Exception{return JsonTableAccess.rows(t);}
 private JsonObject find(JsonArray a,String k,int v){for(JsonElement e:a){JsonObject o=e.getAsJsonObject();if(o.has(k)&&o.get(k).getAsInt()==v)return o;}return null;}
 public List<UserWishlists> getWishlistByUserId(int uid){List<UserWishlists> out=new ArrayList<>();try{JsonArray w=rows("user_wishlists"),p=rows("parts"),m=rows("part_media");for(JsonElement e:w){JsonObject o=e.getAsJsonObject();if(o.get("user_id").getAsInt()!=uid||!"ACTIVE".equalsIgnoreCase(o.get("status").getAsString()))continue;JsonObject part=find(p,"part_id",o.get("part_id").getAsInt());if(part==null)continue;UserWishlists x=new UserWishlists();x.setWishlistId(o.get("wishlist_id").getAsInt());x.setUserId(uid);x.setPartId(o.get("part_id").getAsInt());x.setStatus(o.get("status").getAsString());x.setCreatedAt(JsonTableAccess.list("user_wishlists",UserWishlists.class).stream().filter(z->z.getWishlistId().equals(x.getWishlistId())).findFirst().map(UserWishlists::getCreatedAt).orElse(null));x.setPartName(str(part,"part_name"));x.setProductCode(str(part,"product_code"));x.setSalePrice(num(part,"sale_price",num(part,"base_price",0)));x.setPrimaryImageUrl(primary(m,x.getPartId()));out.add(x);}out.sort(Comparator.comparing(UserWishlists::getCreatedAt,Comparator.nullsLast(Comparator.reverseOrder())));}catch(Exception e){}return out;}
 private String primary(JsonArray a,int pid){JsonObject best=null;for(JsonElement e:a){JsonObject o=e.getAsJsonObject();if(o.get("part_id").getAsInt()==pid&&"ACTIVE".equalsIgnoreCase(str(o,"status"))&&o.has("is_primary")&&o.get("is_primary").getAsBoolean()&&(best==null||o.get("media_id").getAsInt()>best.get("media_id").getAsInt()))best=o;}return best==null?null:str(best,"media_url");}
 private static String str(JsonObject o,String k){return o.has(k)&&!o.get(k).isJsonNull()?o.get(k).getAsString():null;}private static double num(JsonObject o,String k,double d){return o.has(k)&&!o.get(k).isJsonNull()?o.get(k).getAsDouble():d;}
 public boolean addToWishlist(int uid,int pid){try{JsonArray a=rows("user_wishlists");for(JsonElement e:a){JsonObject o=e.getAsJsonObject();if(o.get("user_id").getAsInt()==uid&&o.get("part_id").getAsInt()==pid){if("ACTIVE".equalsIgnoreCase(str(o,"status")))return true;o.addProperty("status","ACTIVE");o.addProperty("created_at",java.time.LocalDateTime.now().toString());JsonTableAccess.save("user_wishlists",a,"Restore wishlist item");return true;}}JsonObject o=new JsonObject();o.addProperty("wishlist_id",JsonTableAccess.nextId(a,"wishlist_id"));o.addProperty("user_id",uid);o.addProperty("part_id",pid);o.addProperty("created_at",java.time.LocalDateTime.now().toString());o.addProperty("status","ACTIVE");a.add(o);JsonTableAccess.save("user_wishlists",a,"Add wishlist item");return true;}catch(Exception e){return false;}}
 public boolean removeFromWishlist(int uid,int pid){try{JsonArray a=rows("user_wishlists");for(JsonElement e:a){JsonObject o=e.getAsJsonObject();if(o.get("user_id").getAsInt()==uid&&o.get("part_id").getAsInt()==pid&&"ACTIVE".equalsIgnoreCase(str(o,"status"))){o.addProperty("status","INACTIVE");JsonTableAccess.save("user_wishlists",a,"Remove wishlist item");return true;}}}catch(Exception e){}return false;}
 public boolean checkExist(int uid,int pid){try{for(JsonElement e:rows("user_wishlists")){JsonObject o=e.getAsJsonObject();if(o.get("user_id").getAsInt()==uid&&o.get("part_id").getAsInt()==pid&&"ACTIVE".equalsIgnoreCase(str(o,"status")))return true;}}catch(Exception e){}return false;}public boolean checkExists(int u,int p){return checkExist(u,p);}
 public List<OrderHistoryItem> getOrderHistory(int uid){List<OrderHistoryItem> out=new ArrayList<>();try{JsonArray orders=rows("orders"),items=rows("order_items"),parts=rows("parts"),cats=rows("categories"),brands=rows("brands"),media=rows("part_media"),returns=rows("product_returns"),reviews=rows("part_reviews");for(JsonElement oe:orders){JsonObject o=oe.getAsJsonObject();if(o.get("user_id").getAsInt()!=uid)continue;for(JsonElement ie:items){JsonObject i=ie.getAsJsonObject();if(i.get("order_id").getAsInt()!=o.get("order_id").getAsInt())continue;JsonObject p=find(parts,"part_id",i.get("part_id").getAsInt());if(p==null)continue;OrderHistoryItem x=new OrderHistoryItem();x.setOrderId(o.get("order_id").getAsInt());x.setOrderCode(str(o,"order_code"));x.setOrderStatus(str(o,"order_status"));x.setTotalAmount(num(o,"final_amount",0));x.setPartId(i.get("part_id").getAsInt());x.setPartName(str(p,"part_name"));x.setQuantity(i.get("quantity").getAsInt());x.setUnitPrice(num(i,"unit_price",0));x.setSerialNumber(str(i,"serial_number"));x.setReviewed(false);JsonObject c=find(cats,"category_id",p.get("category_id").getAsInt());JsonObject b=find(brands,"brand_id",p.get("brand_id").getAsInt());if(c!=null){x.setCategoryId(c.get("category_id").getAsInt());x.setCategoryName(str(c,"category_name"));}if(b!=null){x.setBrandId(b.get("brand_id").getAsInt());x.setBrandName(str(b,"brand_name"));}x.setImageUrl(primary(media,x.getPartId()));for(JsonElement re:reviews){JsonObject r=re.getAsJsonObject();if(r.get("user_id").getAsInt()==uid&&r.get("part_id").getAsInt()==x.getPartId()&&r.has("order_id")&&!r.get("order_id").isJsonNull()&&r.get("order_id").getAsInt()==x.getOrderId()){x.setReviewed(true);x.setReviewQuality(num(r,"quality_rating",0));x.setReviewPerformance(r.has("performance_rating")&&!r.get("performance_rating").isJsonNull()?r.get("performance_rating").getAsInt():null);x.setReviewComment(str(r,"comment"));break;}}out.add(x);}}out.sort(Comparator.comparing(OrderHistoryItem::getOrderDate,Comparator.nullsLast(Comparator.reverseOrder())));}catch(Exception e){System.err.println("[UserWishlistsDAO.getOrderHistory] "+e.getMessage());}return out;}
 public List<PcBuildDetailItem> getPcBuildDetails(int id){List<PcBuildDetailItem> out=new ArrayList<>();try{JsonArray d=rows("pc_build_details"),p=rows("parts");for(JsonElement e:d){JsonObject o=e.getAsJsonObject();if(o.get("build_id").getAsInt()!=id||!"ACTIVE".equalsIgnoreCase(str(o,"status")))continue;JsonObject part=find(p,"part_id",o.get("part_id").getAsInt());if(part==null)continue;PcBuildDetailItem x=new PcBuildDetailItem();x.setPartName(str(part,"part_name"));x.setQuantity(o.get("quantity").getAsInt());double stored=num(o,"unit_price",0);if(stored<=0){double sale=num(part,"sale_price",0);stored=sale>0?sale:num(part,"base_price",0);}x.setUnitPrice(stored);out.add(x);}}catch(Exception e){}return out;}
 private String buildSlot(int categoryId) {
     switch (categoryId) {
         case 1: return "cpu";
         case 2: return "main";
         case 3: return "ram";
         case 4: return "vga";
         case 7: return "psu";
         default: return null;
     }
 }
 public List<PcBuildHistoryItem> getPcBuildHistory(int uid) {
     List<PcBuildHistoryItem> out = new ArrayList<>();
     try {
         JsonArray details = rows("pc_build_details"), parts = rows("parts");
         dungntth08581.service.PromotionService promotionService = new dungntth08581.service.PromotionService();
         for (PcBuilds build : JsonTableAccess.listOrdered("pc_builds", PcBuilds.class, "created_at", true)) {
             if (build.getUserId() == null || build.getUserId() != uid
                     || !("SAVED".equalsIgnoreCase(build.getStatus()) || "DRAFT".equalsIgnoreCase(build.getStatus()))) continue;
             PcBuildHistoryItem item = new PcBuildHistoryItem();
             item.setBuildId(build.getBuildId());
             item.setBuildName(build.getBuildName());
             item.setCreatedAt(build.getCreatedAt());
             item.setStatus(build.getStatus());
             item.setShareToken(build.getShareToken());
             item.setDetails(getPcBuildDetails(build.getBuildId()));

             List<dungntth08581.service.PromotionService.Item> promoItems = new ArrayList<>();
             double subtotal = 0d;
             for (JsonElement detailElement : details) {
                 if (!detailElement.isJsonObject()) continue;
                 JsonObject detail = detailElement.getAsJsonObject();
                 if (detail.get("build_id").getAsInt() != build.getBuildId()
                         || !"ACTIVE".equalsIgnoreCase(str(detail, "status"))) continue;
                 int partId = detail.get("part_id").getAsInt();
                 JsonObject part = find(parts, "part_id", partId);
                 if (part == null) continue;
                 int quantity = Math.max(1, detail.get("quantity").getAsInt());
                 double unitPrice = num(detail, "unit_price", 0);
                 if (unitPrice <= 0) {
                     double sale = num(part, "sale_price", 0);
                     unitPrice = sale > 0 ? sale : num(part, "base_price", 0);
                 }
                 subtotal += unitPrice * quantity;
                 dungntth08581.service.PromotionService.Item promoItem = new dungntth08581.service.PromotionService.Item();
                 promoItem.partId = partId;
                 promoItem.categoryId = (int) num(part, "category_id", 0);
                 promoItem.brandId = part.has("brand_id") && !part.get("brand_id").isJsonNull()
                         ? (int) num(part, "brand_id", 0) : null;
                 promoItem.qty = quantity;
                 promoItem.unitPrice = java.math.BigDecimal.valueOf(unitPrice);
                 promoItem.slot = buildSlot(promoItem.categoryId);
                 promoItems.add(promoItem);
             }
             double promo = 0d, combo = 0d;
             try {
                 dungntth08581.service.PromotionService.Result discount =
                         promotionService.previewItems(promoItems, null, 0d, uid);
                 promo = discount.promoDiscount.doubleValue();
                 combo = discount.comboDiscount.doubleValue();
             } catch (Exception discountError) {
                 System.err.println("[UserWishlistsDAO] Không tính được khuyến mãi cấu hình #" + build.getBuildId()
                         + ": " + discountError.getMessage());
             }
             item.setTotalPrice(subtotal); // khớp tổng giá linh kiện trong công cụ gợi ý/build
             item.setPromoDiscount(promo);
             item.setComboDiscount(combo);
             item.setDiscountedTotalPrice(Math.max(0d, subtotal - promo - combo));
             out.add(item);
         }
     } catch (Exception e) {
         System.err.println("[UserWishlistsDAO.getPcBuildHistory] " + e.getMessage());
     }
     return out;
 }
}