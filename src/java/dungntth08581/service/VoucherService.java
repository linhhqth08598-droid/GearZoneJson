package dungntth08581.service;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import fourSome.util.JsonUnitOfWork;
import fourSome.util.JsonTableAccess;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.text.Normalizer;
import java.time.LocalDateTime;
import java.util.*;

/**
 * Quản lý voucher thuộc sở hữu khách hàng và thưởng voucher theo hành vi mua hàng.
 * Dữ liệu được lưu bằng các bảng JSON user_vouchers và voucher_reward_rules.
 */
public class VoucherService {
    public static class VoucherRow {
        public int id, couponId;
        public String code, campaignCode, name, status, source, issuedAt, expiresAt;
        public int getId(){return id;} public int getCouponId(){return couponId;}
        public String getCode(){return code;} public String getCampaignCode(){return campaignCode;} public String getName(){return name;}
        public String getStatus(){return status;} public String getSource(){return source;}
        public String getIssuedAt(){return issuedAt;} public String getExpiresAt(){return expiresAt;}
    }
    public static class CampaignRow {
        public int couponId, claimLimit, claimedCount, perUserLimit, myClaimCount; public boolean canClaim=true;
        public String code, name, type, scope, startDate, endDate;
        public double value, minOrder;
        public int getCouponId(){return couponId;} public int getClaimLimit(){return claimLimit;}
        public int getClaimedCount(){return claimedCount;} public int getPerUserLimit(){return perUserLimit;} public int getMyClaimCount(){return myClaimCount;} public boolean isCanClaim(){return canClaim;}
        public String getCode(){return code;} public String getName(){return name;}
        public String getType(){return type;} public String getScope(){return scope;}
        public String getStartDate(){return startDate;} public String getEndDate(){return endDate;}
        public double getValue(){return value;} public double getMinOrder(){return minOrder;}
    }
    public static class RewardRuleRow {
        public int id, couponId;
        public String metric, couponName, couponCode, status, startDate, endDate, requiredCategoryIds; public boolean enabled;
        public double threshold;
        public int getId(){return id;} public int getCouponId(){return couponId;}
        public String getMetric(){return metric;} public String getCouponName(){return couponName;} public boolean isEnabled(){return enabled;}
        public String getCouponCode(){return couponCode;} public String getStatus(){return status;} public String getStartDate(){return startDate;} public String getEndDate(){return endDate;}
        public double getThreshold(){return threshold;} public String getRequiredCategoryIds(){return requiredCategoryIds;}
    }

    private static String str(JsonObject o,String k){JsonElement e=o.get(k);return e==null||e.isJsonNull()?null:e.getAsString();}
    private static int num(JsonObject o,String k){try{return o.has(k)&&!o.get(k).isJsonNull()?o.get(k).getAsInt():0;}catch(Exception e){return 0;}}
    private static BigDecimal dec(JsonObject o,String k){try{return o.has(k)&&!o.get(k).isJsonNull()?o.get(k).getAsBigDecimal():BigDecimal.ZERO;}catch(Exception e){return BigDecimal.ZERO;}}
    private static boolean blank(String s){return s==null||s.trim().isEmpty();}
    private static JsonObject find(JsonArray a,String key,String value){for(JsonElement e:a){if(e.isJsonObject()&&value.equalsIgnoreCase(str(e.getAsJsonObject(),key)))return e.getAsJsonObject();}return null;}
    private static LocalDate date(String s){try{return blank(s)?null:LocalDate.parse(s.substring(0,10));}catch(Exception e){return null;}}
    private static String token(){return UUID.randomUUID().toString().replace("-","").substring(0,8).toUpperCase(Locale.ROOT);}
    private static String uniqueToken(JsonArray existing){for(int n=0;n<20;n++){String candidate="V"+token();boolean used=false;for(JsonElement e:existing){if(e.isJsonObject()&&candidate.equalsIgnoreCase(str(e.getAsJsonObject(),"voucher_code"))){used=true;break;}}if(!used)return candidate;}throw new IllegalStateException("Cannot allocate unique voucher code");}

    public List<CampaignRow> listClaimableCampaigns(int userId){
        List<CampaignRow> out=new ArrayList<>();
        try{
            Map<Integer,Integer> mine=new HashMap<>();
            for(JsonElement e:JsonTableAccess.rows("user_vouchers")){JsonObject v=e.getAsJsonObject();if(num(v,"user_id")==userId&&"CLAIM".equals(str(v,"source_type")))mine.merge(num(v,"coupon_id"),1,Integer::sum);}
            for(JsonElement e:JsonTableAccess.rows("coupons")){
                JsonObject c=e.getAsJsonObject();
                if(!"ACTIVE".equals(str(c,"status"))||!c.has("claim_enabled")||!c.get("claim_enabled").getAsBoolean()||(c.has("reward_only")&&c.get("reward_only").getAsBoolean())||(c.has("secret_code")&&!c.get("secret_code").isJsonNull()&&c.get("secret_code").getAsBoolean()))continue;
                int cap=num(c,"claim_limit"),claimed=num(c,"claimed_count");
                if(cap>0&&claimed>=cap)continue;
                LocalDate today=LocalDate.now(),start=date(str(c,"start_date")),end=date(str(c,"end_date"));
                if(start!=null&&today.isBefore(start)||end!=null&&today.isAfter(end))continue;
                CampaignRow r=new CampaignRow();r.couponId=num(c,"coupon_id");r.code=str(c,"code");r.name=str(c,"coupon_name");
                r.type=str(c,"discount_type");r.scope=blank(str(c,"discount_scope"))?"GOODS":str(c,"discount_scope");r.value=dec(c,"discount_value").doubleValue();
                r.minOrder=dec(c,"min_order_value").doubleValue();r.claimLimit=cap;r.claimedCount=claimed;
                r.perUserLimit=num(c,"per_user_claim_limit");r.myClaimCount=mine.getOrDefault(r.couponId,0);r.canClaim=r.perUserLimit<=0||r.myClaimCount<r.perUserLimit;r.startDate=str(c,"start_date");r.endDate=str(c,"end_date");out.add(r);
            }
        }catch(Exception e){e.printStackTrace();}
        return out;
    }

    private static String formatIssuedAt(String raw){
        if(blank(raw))return "";
        java.time.format.DateTimeFormatter fmt=java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
        try{return LocalDateTime.parse(raw).format(fmt);}
        catch(Exception ignored){try{return java.time.OffsetDateTime.parse(raw).toLocalDateTime().format(fmt);}
        catch(Exception ignoredOffset){try{return java.time.Instant.parse(raw).atZone(java.time.ZoneId.of("Asia/Ho_Chi_Minh")).toLocalDateTime().format(fmt);}
        catch(Exception ignoredInstant){try{return LocalDate.parse(raw.substring(0,10)).atStartOfDay().format(fmt);}catch(Exception ex){return raw;}}}}
    }

    public List<VoucherRow> listMine(int userId){
        List<VoucherRow> out=new ArrayList<>();if(userId<=0)return out;
        try{
            Map<Integer,JsonObject> coupons=new HashMap<>();
            for(JsonElement e:JsonTableAccess.rows("coupons"))coupons.put(num(e.getAsJsonObject(),"coupon_id"),e.getAsJsonObject());
            for(JsonElement e:JsonTableAccess.rows("user_vouchers")){
                JsonObject v=e.getAsJsonObject();if(num(v,"user_id")!=userId)continue;
                JsonObject c=coupons.get(num(v,"coupon_id"));VoucherRow r=new VoucherRow();
                r.id=num(v,"user_voucher_id");r.couponId=num(v,"coupon_id");r.code=str(v,"voucher_code");
                r.name=c==null?"Voucher":str(c,"coupon_name");r.campaignCode=c==null?"":str(c,"code");
                r.issuedAt=formatIssuedAt(str(v,"issued_at"));r.expiresAt=str(v,"expires_at");r.status=str(v,"status");
                LocalDate expiry=date(r.expiresAt);if("AVAILABLE".equals(r.status)&&expiry!=null&&expiry.isBefore(LocalDate.now()))r.status="EXPIRED";
                String sourceType=str(v,"source_type");r.source="CLAIM".equals(sourceType)?"Nh\u1eadn qua Link / Banner":("REWARD".equals(sourceType)?"Th\u01b0\u1edfng mua h\u00e0ng":"Voucher c\u00e1 nh\u00e2n");out.add(r);
            }
            out.sort((a,b)->String.valueOf(b.issuedAt).compareTo(String.valueOf(a.issuedAt)));
        }catch(Exception e){e.printStackTrace();}
        return out;
    }

    public String claimByToken(int userId,String token){
        if(blank(token))return "Đường dẫn nhận voucher không hợp lệ.";
        try{for(JsonElement e:JsonTableAccess.rows("coupons")){JsonObject c=e.getAsJsonObject();if(token.equalsIgnoreCase(str(c,"claim_token")))return claim(userId,str(c,"code"));}}
        catch(Exception e){e.printStackTrace();}
        return "Link nhận Voucher không tồn tại hoặc đã bị thu hồi.";
    }

    /** Returns null when claimed successfully; otherwise a customer-readable error. */
    public String claim(int userId,String campaignCode){
        if(userId<=0)return "Vui lòng đăng nhập để nhận voucher.";
        if(blank(campaignCode))return "Đường dẫn nhận voucher không hợp lệ.";
        try(JsonUnitOfWork uow=JsonUnitOfWork.begin()){
            JsonObject c=find(uow.table("coupons"),"code",campaignCode.trim());
            if(c==null||!"ACTIVE".equals(str(c,"status"))||!c.has("claim_enabled")||!c.get("claim_enabled").getAsBoolean()||(c.has("reward_only")&&c.get("reward_only").getAsBoolean()))
                return "Chiến dịch voucher không tồn tại hoặc đã ngừng nhận.";
            LocalDate today=LocalDate.now(),start=date(str(c,"start_date")),end=date(str(c,"end_date"));
            if(start!=null&&today.isBefore(start))return "Chưa đến thời gian nhận voucher.";
            if(end!=null&&today.isAfter(end))return "Chiến dịch nhận voucher đã kết thúc.";
            int id=num(c,"coupon_id"),cap=num(c,"claim_limit"),claimed=num(c,"claimed_count"),per=num(c,"per_user_claim_limit"),mine=0;
            if(cap>0&&claimed>=cap)return "Voucher đã hết lượt nhận.";
            for(JsonElement e:uow.table("user_vouchers")){JsonObject v=e.getAsJsonObject();if(num(v,"coupon_id")==id&&num(v,"user_id")==userId&&"CLAIM".equals(str(v,"source_type")))mine++;}
            if(per>0&&mine>=per)return "Bạn đã nhận đủ số voucher tối đa của chiến dịch này.";
            JsonObject v=new JsonObject();v.addProperty("coupon_id",id);v.addProperty("user_id",userId);
            v.addProperty("voucher_code",uniqueToken(uow.table("user_vouchers")));v.addProperty("status","AVAILABLE");
            v.addProperty("source_type","CLAIM");v.addProperty("issued_at",LocalDateTime.now().toString());
            v.addProperty("expires_at",str(c,"end_date"));uow.insert("user_vouchers","user_voucher_id",v);
            c.addProperty("claimed_count",claimed+1);
            uow.commit("Claim voucher campaign "+id);return null;
        }catch(Exception e){e.printStackTrace();return "Không nhận được voucher, vui lòng thử lại.";}
    }

    public void markUsed(JsonUnitOfWork uow,int userId,String code,int orderId)throws Exception{
        if(blank(code))return;
        for(JsonElement e:uow.table("user_vouchers")){
            JsonObject v=e.getAsJsonObject();
            if(code.equalsIgnoreCase(str(v,"voucher_code"))&&num(v,"user_id")==userId&&"AVAILABLE".equals(str(v,"status"))){
                v.addProperty("status","USED");v.addProperty("order_id",orderId);v.addProperty("used_at",LocalDateTime.now().toString());return;
            }
        }
    }

    public String saveRewardRule(int couponId,String metric,String thresholdText){return saveRewardRule(couponId,metric,thresholdText,"");}

    public String saveRewardRule(int couponId,String metric,String thresholdText,String requiredCategoryIds){return saveRewardRule(couponId,metric,thresholdText,requiredCategoryIds,null,null);}

    public String saveRewardRule(int couponId,String metric,String thresholdText,String requiredCategoryIds,String startText,String endText){return saveRewardRule(0,couponId,metric,thresholdText,requiredCategoryIds,startText,endText);}

    public String saveRewardRule(int ruleId,int couponId,String metric,String thresholdText,String requiredCategoryIds,String startText,String endText){
        try{
            metric=metric==null?"":metric.trim().toUpperCase(Locale.ROOT);
            if(!Arrays.asList("ORDER_COUNT","PC_COUNT","SPEND_TOTAL").contains(metric))return "Điều kiện thưởng không hợp lệ.";
            BigDecimal threshold=new BigDecimal(thresholdText.trim());
            if(threshold.signum()<=0||(!"SPEND_TOTAL".equals(metric)&&threshold.stripTrailingZeros().scale()>0))
                return "Ngưỡng phải lớn hơn 0; số đơn/số bộ PC phải là số nguyên.";
            Set<Integer> required=new LinkedHashSet<>();if("PC_COUNT".equals(metric)&&!blank(requiredCategoryIds))for(String raw:requiredCategoryIds.split(",")){int id=Integer.parseInt(raw.trim());if(id<=0)return "Danh m\u1ee5c linh ki\u1ec7n PC kh\u00f4ng h\u1ee3p l\u1ec7.";required.add(id);}
            if(blank(startText)||blank(endText))return "Vui lòng nhập ngày bắt đầu và ngày kết thúc của quy tắc.";
            LocalDate start=LocalDate.parse(startText),end=LocalDate.parse(endText),today=LocalDate.now();
            if(start.isBefore(today))return "Ngày bắt đầu quy tắc không được ở trong quá khứ.";
            if(end.isBefore(start))return "Ngày kết thúc phải sau hoặc bằng ngày bắt đầu.";
            try(JsonUnitOfWork uow=JsonUnitOfWork.begin()){
                for(Integer id:required)if(uow.find("categories","category_id",id)==null)return "Danh m\u1ee5c linh ki\u1ec7n PC kh\u00f4ng t\u1ed3n t\u1ea1i.";
                JsonObject coupon=uow.find("coupons","coupon_id",couponId);
                if(coupon==null||!"ACTIVE".equals(str(coupon,"status")))return "Voucher thưởng không tồn tại hoặc chưa hoạt động.";
                boolean claimEnabled=coupon.has("claim_enabled")&&!coupon.get("claim_enabled").isJsonNull()&&coupon.get("claim_enabled").getAsBoolean();
                if(!claimEnabled)return "Chỉ được chọn mã đã bật Phát hành dưới dạng Voucher. Hãy bật tùy chọn này trong tab Mã giảm giá trước.";
                JsonObject r;
                int previousCouponId=0;
                if(ruleId>0){r=uow.find("voucher_reward_rules","reward_rule_id",ruleId);if(r==null)return "Không tìm thấy quy tắc thưởng cần sửa.";previousCouponId=num(r,"coupon_id");}
                else {r=new JsonObject();r.addProperty("status","ACTIVE");r.addProperty("created_at",LocalDateTime.now().toString());}
                for(JsonElement other:uow.table("voucher_reward_rules")){JsonObject existing=other.getAsJsonObject();if(num(existing,"coupon_id")==couponId&&num(existing,"reward_rule_id")!=ruleId)return "Voucher này đã được gắn với một quy tắc thưởng khác.";}
                coupon.addProperty("reward_only",true);
                r.addProperty("coupon_id",couponId);r.addProperty("metric",metric);r.addProperty("threshold",threshold);
                r.addProperty("required_category_ids",required.stream().map(String::valueOf).collect(java.util.stream.Collectors.joining(",")));r.addProperty("start_date",start.toString());r.addProperty("end_date",end.toString());
                if(ruleId==0)uow.insert("voucher_reward_rules","reward_rule_id",r);
                if(previousCouponId>0&&previousCouponId!=couponId){
                    boolean stillReferenced=false,alreadyIssued=false;
                    for(JsonElement other:uow.table("voucher_reward_rules"))if(num(other.getAsJsonObject(),"coupon_id")==previousCouponId){stillReferenced=true;break;}
                    for(JsonElement issued:uow.table("user_vouchers"))if(num(issued.getAsJsonObject(),"coupon_id")==previousCouponId){alreadyIssued=true;break;}
                    JsonObject previous=uow.find("coupons","coupon_id",previousCouponId);
                    if(previous!=null&&!stillReferenced&&!alreadyIssued)previous.addProperty("reward_only",false);
                }
                // Backfill only issues to customers whose completed-order/spend/PC totals actually meet this rule.
                for(JsonElement ue:uow.table("users")){JsonObject user=ue.getAsJsonObject();if("ACTIVE".equalsIgnoreCase(str(user,"status")))issueRewards(uow,num(user,"user_id"));}
                uow.commit((ruleId==0?"Create":"Update")+" voucher reward rule "+(ruleId==0?"":ruleId));
            }
            return null;
        }catch(Exception e){return "Dữ liệu quy tắc thưởng không hợp lệ.";}
    }

    public boolean toggleRewardRule(int id){
        try(JsonUnitOfWork uow=JsonUnitOfWork.begin()){
            JsonObject row=uow.find("voucher_reward_rules","reward_rule_id",id);if(row==null)return false;
            row.addProperty("status","ACTIVE".equals(str(row,"status"))?"INACTIVE":"ACTIVE");
            uow.commit("Toggle voucher reward rule "+id);return true;
        }catch(Exception e){e.printStackTrace();return false;}
    }

    public String deleteRewardRule(int id){
        try(JsonUnitOfWork uow=JsonUnitOfWork.begin()){
            JsonObject rule=uow.find("voucher_reward_rules","reward_rule_id",id);if(rule==null)return "Không tìm thấy quy tắc thưởng.";int couponId=num(rule,"coupon_id");
            for(JsonElement e:uow.table("user_vouchers"))if(num(e.getAsJsonObject(),"source_rule_id")==id)return "Quy tắc đã cấp voucher cho khách; hãy Tắt thay vì xóa để giữ lịch sử.";
            int removed=uow.removeIf("voucher_reward_rules",o->num(o,"reward_rule_id")==id);if(removed==0)return "Không tìm thấy quy tắc thưởng.";
            boolean stillReferenced=false,alreadyIssued=false; for(JsonElement other:uow.table("voucher_reward_rules"))if(num(other.getAsJsonObject(),"coupon_id")==couponId){stillReferenced=true;break;} for(JsonElement issued:uow.table("user_vouchers"))if(num(issued.getAsJsonObject(),"coupon_id")==couponId){alreadyIssued=true;break;} JsonObject coupon=uow.find("coupons","coupon_id",couponId);if(coupon!=null&&!stillReferenced&&!alreadyIssued)coupon.addProperty("reward_only",false);
            uow.commit("Delete voucher reward rule "+id);return null;
        }catch(Exception e){e.printStackTrace();return "Không thể xóa quy tắc thưởng.";} 
    }

    public List<RewardRuleRow> listRewardRules(){
        List<RewardRuleRow> out=new ArrayList<>();
        try{
            Map<Integer,JsonObject> coupons=new HashMap<>();for(JsonElement e:JsonTableAccess.rows("coupons"))coupons.put(num(e.getAsJsonObject(),"coupon_id"),e.getAsJsonObject());
            Map<Integer,JsonObject> categories=new HashMap<>();for(JsonElement e:JsonTableAccess.rows("categories"))categories.put(num(e.getAsJsonObject(),"category_id"),e.getAsJsonObject());
            for(JsonElement e:JsonTableAccess.rows("voucher_reward_rules")){
                JsonObject o=e.getAsJsonObject(),c=coupons.get(num(o,"coupon_id"));RewardRuleRow r=new RewardRuleRow();
                r.id=num(o,"reward_rule_id");r.couponId=num(o,"coupon_id");r.metric=str(o,"metric");r.threshold=dec(o,"threshold").doubleValue();
                r.enabled="ACTIVE".equals(str(o,"status"));r.status=str(o,"status");r.startDate=str(o,"start_date");r.endDate=str(o,"end_date");if(r.enabled){LocalDate today=LocalDate.now(),start=date(r.startDate),end=date(r.endDate);if(end!=null&&today.isAfter(end))r.status="EXPIRED";else if(start!=null&&today.isBefore(start))r.status="UPCOMING";}r.requiredCategoryIds=str(o,"required_category_ids");r.couponName=c==null?"Voucher":str(c,"coupon_name");r.couponCode=c==null?"":str(c,"code");
                out.add(r);
            }
        }catch(Exception e){e.printStackTrace();}
        return out;
    }

    private static String normalizeCategory(String value){
        if(value==null)return "";
        return Normalizer.normalize(value.replace('đ','d').replace('Đ','D'),Normalizer.Form.NFD)
                .replaceAll("\\p{M}+","").toLowerCase(Locale.ROOT);
    }

    /** Bộ PC tiêu chuẩn đồng bộ Build PC: 7 nhóm bắt buộc, theo đúng category ID của PC Builder. */
    private static Set<Integer> defaultPcCategoryIds(Map<Integer,JsonObject> categories){
        int[] standard={1,2,3,4,5,7,8}; // CPU, Mainboard, RAM, VGA, SSD, PSU, Case
        Set<Integer> required=new LinkedHashSet<>();
        for(int categoryId:standard)if(categories.containsKey(categoryId))required.add(categoryId);
        return required.size()==standard.length?required:Collections.emptySet();
    }

    /** Counts complete PC sets per completed order; quantities are matched one-for-one across required categories. */
    private static int countPcBuilds(JsonUnitOfWork uow,List<JsonObject> completed,
            Map<Integer,JsonObject> parts,Map<Integer,JsonObject> categories,String requiredCategoryIds)throws Exception{
        Set<Integer> required=new LinkedHashSet<>();
        if(!blank(requiredCategoryIds)){
            for(String raw:requiredCategoryIds.split(",")){
                try{int id=Integer.parseInt(raw.trim());if(id>0&&categories.containsKey(id))required.add(id);}catch(NumberFormatException ignored){}
            }
        }else required.addAll(defaultPcCategoryIds(categories));
        if(required.isEmpty())return 0;

        Map<Integer,Map<Integer,Integer>> quantitiesByOrder=new HashMap<>();
        for(JsonElement element:uow.table("order_items")){
            if(!element.isJsonObject())continue;
            JsonObject item=element.getAsJsonObject();
            int orderId=num(item,"order_id"),partId=num(item,"part_id"),quantity=num(item,"quantity");
            JsonObject part=parts.get(partId);
            if(part==null||quantity<=0)continue;
            int categoryId=num(part,"category_id");
            if(!required.contains(categoryId))continue;
            quantitiesByOrder.computeIfAbsent(orderId,key->new HashMap<>()).merge(categoryId,quantity,Integer::sum);
        }

        int total=0;
        for(JsonObject order:completed){
            Map<Integer,Integer> quantities=quantitiesByOrder.get(num(order,"order_id"));
            if(quantities==null)continue;
            int sets=Integer.MAX_VALUE;
            for(Integer categoryId:required)sets=Math.min(sets,quantities.getOrDefault(categoryId,0));
            if(sets>0&&sets!=Integer.MAX_VALUE)total+=sets;
        }
        return total;
    }
    /** Cấp một lần cho mỗi khách/quy tắc khi đủ số đơn hoàn tất, số bộ PC hoặc tổng chi tiêu. */
    public void issueRewards(JsonUnitOfWork uow,int userId)throws Exception{
        if(userId<=0)return;
        boolean customerRole=false;Map<Integer,JsonObject> roles=new HashMap<>();for(JsonElement e:uow.table("roles"))roles.put(num(e.getAsJsonObject(),"role_id"),e.getAsJsonObject());
        for(JsonElement e:uow.table("user_roles")){JsonObject ur=e.getAsJsonObject();if(num(ur,"user_id")==userId){JsonObject role=roles.get(num(ur,"role_id"));if(role!=null&&"CUSTOMER".equalsIgnoreCase(str(role,"role_code"))){customerRole=true;break;}}}
        if(!customerRole)return;
        List<JsonObject> completed=new ArrayList<>();BigDecimal spend=BigDecimal.ZERO;
        for(JsonElement e:uow.table("orders")){JsonObject o=e.getAsJsonObject();if(num(o,"user_id")==userId&&"COMPLETED".equalsIgnoreCase(str(o,"order_status"))){completed.add(o);spend=spend.add(dec(o,"final_amount"));}}
        Map<Integer,JsonObject> parts=new HashMap<>(),cats=new HashMap<>();
        for(JsonElement e:uow.table("parts"))parts.put(num(e.getAsJsonObject(),"part_id"),e.getAsJsonObject());
        for(JsonElement e:uow.table("categories"))cats.put(num(e.getAsJsonObject(),"category_id"),e.getAsJsonObject());
        for(JsonElement re:uow.table("voucher_reward_rules")){
            JsonObject rule=re.getAsJsonObject();if(!"ACTIVE".equals(str(rule,"status")))continue;
            LocalDate today=LocalDate.now(),ruleStart=date(str(rule,"start_date")),ruleEnd=date(str(rule,"end_date"));
            if(ruleStart!=null&&today.isBefore(ruleStart)||ruleEnd!=null&&today.isAfter(ruleEnd))continue;
            int rid=num(rule,"reward_rule_id");boolean issued=false;
            for(JsonElement ve:uow.table("user_vouchers")){JsonObject v=ve.getAsJsonObject();if(num(v,"user_id")==userId&&num(v,"source_rule_id")==rid){issued=true;break;}}
            if(issued)continue;
            String metric=str(rule,"metric");BigDecimal actual="ORDER_COUNT".equals(metric)?BigDecimal.valueOf(completed.size()):"PC_COUNT".equals(metric)?BigDecimal.valueOf(countPcBuilds(uow,completed,parts,cats,str(rule,"required_category_ids"))):spend;
            if(actual.compareTo(dec(rule,"threshold"))<0)continue;
            JsonObject coupon=uow.find("coupons","coupon_id",num(rule,"coupon_id"));if(coupon==null||!"ACTIVE".equals(str(coupon,"status"))||!coupon.has("claim_enabled")||!coupon.get("claim_enabled").getAsBoolean())continue;
            LocalDate couponStart=date(str(coupon,"start_date")),couponEnd=date(str(coupon,"end_date"));if(couponStart!=null&&today.isBefore(couponStart)||couponEnd!=null&&today.isAfter(couponEnd))continue;
            int claimLimit=num(coupon,"claim_limit"),claimedCount=num(coupon,"claimed_count"),perUserClaimLimit=num(coupon,"per_user_claim_limit"),userClaimCount=0;
            for(JsonElement existing:uow.table("user_vouchers")){JsonObject ev=existing.getAsJsonObject();if(num(ev,"coupon_id")==num(rule,"coupon_id")&&num(ev,"user_id")==userId)userClaimCount++;}
            if(claimLimit>0&&claimedCount>=claimLimit)continue;
            if(perUserClaimLimit>0&&userClaimCount>=perUserClaimLimit)continue;
            JsonObject v=new JsonObject();v.addProperty("coupon_id",num(rule,"coupon_id"));v.addProperty("user_id",userId);
            v.addProperty("voucher_code",uniqueToken(uow.table("user_vouchers")));v.addProperty("status","AVAILABLE");
            v.addProperty("source_type","REWARD");v.addProperty("source_rule_id",rid);v.addProperty("issued_at",LocalDateTime.now().toString());
            v.addProperty("expires_at",str(coupon,"end_date"));uow.insert("user_vouchers","user_voucher_id",v);coupon.addProperty("claimed_count",claimedCount+1);
        }
    }
}
