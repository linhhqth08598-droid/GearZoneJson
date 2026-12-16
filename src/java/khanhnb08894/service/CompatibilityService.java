package khanhnb08894.service;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import fourSome.model.CompatibilityResult;
import fourSome.util.JsonTableAccess;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Kiểm tra tương thích theo quy tắc động trong compatibility_rules.json.
 * rule_type = REQUIREMENT: điều kiện bắt buộc phải đạt, không đạt thì báo.
 * rule_type = CONFLICT: điều kiện xung đột, đạt thì báo.
 * Chỉ phần cộng dồn công suất nguồn còn tính trong Java.
 */
public class CompatibilityService {
    public static final String REQUIREMENT = "REQUIREMENT";
    public static final String CONFLICT = "CONFLICT";

    /** Một linh kiện đang chọn. */
    private static final class Item {
        int id, categoryId, quantity;
        String slot;
        JsonObject spec;
    }

    /** Đọc mỗi bảng đúng một lần cho một lượt kiểm tra. */
    private static final class Tables {
        private final Map<String, JsonArray> cache = new HashMap<>();
        JsonArray get(String name) throws Exception {
            JsonArray rows = cache.get(name);
            if (rows == null) { rows = JsonTableAccess.rows(name); cache.put(name, rows); }
            return rows;
        }
        JsonObject find(String table, String key, int id) {
            try {
                for (JsonElement e : get(table)) {
                    JsonObject o = e.getAsJsonObject();
                    if (n(o, key) == id) return o;
                }
            } catch (Exception ignored) {}
            return null;
        }
    }

    private static int n(JsonObject o,String k){try{return o==null||!o.has(k)||o.get(k).isJsonNull()?0:o.get(k).getAsInt();}catch(Exception e){return 0;}}
    private static String s(JsonObject o,String k){return o==null||!o.has(k)||o.get(k).isJsonNull()?null:o.get(k).getAsString();}

    public CompatibilityResult checkBuild(List<Integer> ids){return checkBuild(ids,null,null);}
    public CompatibilityResult checkBuild(List<Integer> ids,Integer userId,Integer buildId){
        Tables tables=new Tables();
        Map<String,Integer> map=new LinkedHashMap<>();
        if(ids!=null)for(Integer id:ids)if(id!=null&&id>0){String slot=slotFor(tables,id);if(slot!=null&&!map.containsKey(slot))map.put(slot,id);}
        return checkBuild(map,userId,buildId);
    }
    public CompatibilityResult checkBuild(Map<String,Integer> parts){return checkBuild(parts,null,null);}
    public CompatibilityResult checkBuild(Map<String,Integer> parts,Integer userId,Integer buildId){
        return checkBuildInternal(parts,userId,buildId,true);
    }
    public CompatibilityResult checkBuildForAvailability(Map<String,Integer> parts){
        return checkBuildInternal(parts,null,null,false);
    }

    private CompatibilityResult checkBuildInternal(Map<String,Integer> parts,Integer userId,Integer buildId,boolean logConflicts){
        CompatibilityResult r=new CompatibilityResult();
        if(parts==null||parts.isEmpty())return r;
        Tables tables=new Tables();
        List<Item> items=selectedItems(tables,parts);
        warnMissingSpecs(r,items);
        int systemWatt=Math.max(0,n(spec(items,"cpu"),"tdp_watts"))+Math.max(0,n(spec(items,"vga"),"tgp_watts"))+100;
        int recommended=(int)Math.ceil(systemWatt*1.25);
        r.setPowerEstimate(systemWatt,recommended);
        JsonObject psu=spec(items,"psu");
        if(psu!=null&&n(psu,"wattage")>0&&n(psu,"wattage")<recommended)
            r.addError("Công suất PSU thấp hơn mức khuyến nghị khoảng "+recommended+"W.");
        applyRules(r,tables,items);
        if(logConflicts&&!r.getErrors().isEmpty())
            saveConflictLog(userId,buildId,parts.getOrDefault("cpu",0),parts.getOrDefault("main",0),parts.getOrDefault("vga",0),
                    parts.getOrDefault("psu",0),parts.getOrDefault("case",0),String.join(" | ",r.getErrors()));
        return r;
    }

    private List<Item> selectedItems(Tables tables,Map<String,Integer> parts){
        List<Item> items=new ArrayList<>();
        Set<Integer> seen=new HashSet<>();
        for(Map.Entry<String,Integer> entry:parts.entrySet()){
            String key=entry.getKey();
            Integer id=entry.getValue();
            // ramQty, ssdQty, m2Count... là số lượng, không phải mã linh kiện.
            if(key.endsWith("Qty")||key.endsWith("Count")||id==null||id<=0||!seen.add(id))continue;
            Item item=new Item();
            item.id=id;
            item.quantity=Math.max(1,parts.getOrDefault(key+"Qty",1));
            item.categoryId=n(tables.find("parts","part_id",id),"category_id");
            item.slot=slotFor(tables,id);
            if(item.slot==null)item.slot=key.replaceAll("\\d+$","");
            String table=specTable(item.slot);
            item.spec=table==null?null:tables.find(table,"part_id",id);
            items.add(item);
        }
        return items;
    }

    private static JsonObject spec(List<Item> items,String slot){
        for(Item item:items)if(slot.equals(item.slot))return item.spec;
        return null;
    }

    private void warnMissingSpecs(CompatibilityResult r,List<Item> items){
        Map<String,String> messages=new LinkedHashMap<>();
        messages.put("cpu","Chưa có thông số CPU để xác minh đầy đủ.");
        messages.put("main","Chưa có thông số Mainboard để xác minh đầy đủ.");
        messages.put("ram","Chưa có thông số RAM để xác minh đầy đủ.");
        messages.put("vga","Chưa có thông số VGA để xác minh đầy đủ.");
        messages.put("psu","Chưa có thông số PSU để xác minh đầy đủ.");
        messages.put("case","Chưa có thông số Case để xác minh đầy đủ.");
        messages.put("cooler","Chưa có thông số tản nhiệt để xác minh socket và chiều cao.");
        messages.put("monitor","Chưa có thông số màn hình để xác minh cổng kết nối.");
        for(Item item:items){
            if(item.spec!=null)continue;
            if("ssd".equals(item.slot)||"hdd".equals(item.slot))
                r.addWarning("Thiếu thông số ổ lưu trữ ID "+item.id+"; chưa thể xác minh chuẩn kết nối.");
            else if(messages.containsKey(item.slot))r.addWarning(messages.get(item.slot));
        }
    }

    private void applyRules(CompatibilityResult result,Tables tables,List<Item> items){
        JsonArray rules;
        try{rules=tables.get("compatibility_rules");}
        catch(Exception ex){
            result.addError("Không tải được quy tắc tương thích; chưa thể xác minh cấu hình.");
            System.err.println("[CompatibilityService] "+ex.getMessage());
            return;
        }
        for(JsonElement element:rules){
            if(!element.isJsonObject())continue;
            JsonObject rule=element.getAsJsonObject();
            if(!"ACTIVE".equalsIgnoreCase(s(rule,"status")))continue;
            try{applyRule(result,tables,items,rule);}
            catch(Exception ex){
                result.addWarning("Không áp dụng được quy tắc: "+s(rule,"rule_name"));
                System.err.println("[CompatibilityService] Quy tắc #"+n(rule,"rule_id")+": "+ex.getMessage());
            }
        }
    }

    private void applyRule(CompatibilityResult result,Tables tables,List<Item> items,JsonObject rule)throws Exception{
        String raw=s(rule,"matrix_json");
        if(raw==null||raw.isBlank())return;
        JsonObject config=JsonParser.parseString(raw).getAsJsonObject();
        int primary=n(rule,"primary_category_id"),targetCategory=n(rule,"target_category_id");
        Set<Integer> sourceCategories=new HashSet<>();
        if(config.has("sourceCategoryIds"))
            for(JsonElement e:config.getAsJsonArray("sourceCategoryIds"))sourceCategories.add(e.getAsInt());
        if(!sourceCategories.contains(primary)){sourceCategories.clear();sourceCategories.add(primary);}

        List<Item> sources=new ArrayList<>(),targets=new ArrayList<>();
        for(Item item:items){
            if(item.spec==null)continue;
            if(sourceCategories.contains(item.categoryId))sources.add(item);
            if(item.categoryId==targetCategory)targets.add(item);
        }
        for(Item target:targets){
            if("SUM_QTY".equals(s(config,"aggregate"))){
                int total=0;
                for(Item source:sources)if(conditionsMatch(config,source.spec,target.spec))total+=source.quantity;
                if(total>0)evaluate(result,tables,rule,config,new JsonPrimitive(total),
                        read(config,target.spec,"target",tables));
            }else{
                for(Item source:sources){
                    if(!conditionsMatch(config,source.spec,target.spec))continue;
                    if("SHARED_PORT".equals(s(config,"operator"))){
                        if(isViolation(rule,sharesPort(config,source.spec,target.spec)))report(result,rule,"","");
                        continue;
                    }
                    JsonElement a=read(config,source.spec,"source",tables);
                    if(a!=null&&config.has("sourceMultiplyByQty"))a=new JsonPrimitive(a.getAsInt()*source.quantity);
                    evaluate(result,tables,rule,config,a,read(config,target.spec,"target",tables));
                }
            }
        }
    }

    private void evaluate(CompatibilityResult result,Tables tables,JsonObject rule,JsonObject config,JsonElement a,JsonElement b){
        if(a==null||b==null){
            if(!"SKIP".equals(s(config,"onMissing"))){
                String message=s(config,"missingMessage");
                result.addWarning(message!=null?message:"Thiếu thông số để áp dụng quy tắc: "+s(rule,"rule_name"));
            }
            return;
        }
        String operator=s(config,"operator")==null?"EQUALS":s(config,"operator").toUpperCase(Locale.ROOT);
        Boolean matched=test(operator,a,b,config);
        if(matched==null){
            result.addWarning("Không đọc được thông số để đối chiếu ("+text(a)+" / "+text(b)+"): "+s(rule,"rule_name"));
            return;
        }
        if(isViolation(rule,matched))report(result,rule,text(a),text(b));
    }

    private static boolean isViolation(JsonObject rule,boolean matched){
        return CONFLICT.equalsIgnoreCase(s(rule,"rule_type"))?matched:!matched;
    }

    private static void report(CompatibilityResult result,JsonObject rule,String source,String target){
        String message=s(rule,"error_message");
        if(message==null||message.isBlank())message="Linh kiện không đáp ứng quy tắc: "+s(rule,"rule_name");
        message=message.replace("{source}",source).replace("{target}",target);
        if("WARNING".equalsIgnoreCase(s(rule,"severity"))){
            if(!result.getWarnings().contains(message))result.addWarning(message);
        }else if(!result.getErrors().contains(message))result.addError(message);
    }

    /** Lấy giá trị một phía: hằng số, danh sách trường dự phòng, tra bảng, đếm đầu cấp nguồn. */
    private JsonElement read(JsonObject config,JsonObject spec,String side,Tables tables){
        if(config.has(side+"Value"))return config.get(side+"Value");
        List<String> fields=new ArrayList<>();
        if(config.has(side+"Fields"))for(JsonElement e:config.getAsJsonArray(side+"Fields"))fields.add(e.getAsString());
        else if(s(config,side+"Field")!=null)fields.add(s(config,side+"Field"));
        boolean ignoreZero=config.has("ignoreZero")&&config.get("ignoreZero").getAsBoolean();
        JsonElement value=null;
        for(String field:fields){
            JsonElement candidate=spec.get(field);
            if(candidate==null||candidate.isJsonNull())continue;
            if(candidate.getAsString().isBlank())continue;
            if(ignoreZero&&isZero(candidate))continue;
            value=candidate;
            break;
        }
        if(value==null&&config.has(side+"Default"))value=config.get(side+"Default");
        if(value==null)return null;
        if(config.has(side+"Lookup")){
            JsonObject lookup=config.getAsJsonObject(side+"Lookup");
            JsonObject row=tables.find(s(lookup,"table"),s(lookup,"key"),value.getAsInt());
            String found=s(row,s(lookup,"value"));
            return found==null?null:new JsonPrimitive(found);
        }
        if("CONNECTOR_COUNT".equals(s(config,side+"Transform")))
            return new JsonPrimitive(countConnectorGroups(value.getAsString()));
        return value;
    }

    private static boolean isZero(JsonElement e){
        try{return e.getAsDouble()==0d;}catch(Exception ex){return false;}
    }
    private static String text(JsonElement e){return e==null||e instanceof JsonNull?"":e.getAsString();}

    /** Mọi điều kiện lọc trong "when" đều phải đúng thì quy tắc mới được xét. */
    private boolean conditionsMatch(JsonObject config,JsonObject source,JsonObject target){
        if(!config.has("when"))return true;
        for(JsonElement element:config.getAsJsonArray("when")){
            JsonObject condition=element.getAsJsonObject();
            JsonObject spec="target".equals(s(condition,"side"))?target:source;
            List<String> fields=new ArrayList<>();
            if(condition.has("fields"))for(JsonElement f:condition.getAsJsonArray("fields"))fields.add(f.getAsString());
            else fields.add(s(condition,"field"));
            boolean any=false;
            for(String field:fields){
                JsonElement actual=spec.get(field);
                if(actual==null||actual.isJsonNull())continue;
                Boolean matched=test(s(condition,"operator"),actual,condition.get("value"),condition);
                if(Boolean.TRUE.equals(matched)){any=true;break;}
            }
            boolean negate=condition.has("negate")&&condition.get("negate").getAsBoolean();
            if(any==negate)return false;
        }
        return true;
    }

    /** Trả về null khi giá trị không đọc được để so sánh. */
    private Boolean test(String operator,JsonElement source,JsonElement target,JsonObject config){
        String a=source.getAsString().trim(),b=target.getAsString().trim();
        String la=a.toLowerCase(Locale.ROOT),lb=b.toLowerCase(Locale.ROOT);
        try{
            switch(operator){
                case "EQUALS":return a.equalsIgnoreCase(b);
                case "NOT_EQUALS":return !a.equalsIgnoreCase(b);
                case "CONTAINS":return lb.contains(la);
                case "IN_LIST":return inList(b,a);
                case "LIST_ACCEPTS":{
                    JsonObject accepts=config.getAsJsonObject("accepts");
                    for(String token:b.split("[,;/]")){
                        JsonElement allowed=accepts.get(token.trim().toUpperCase(Locale.ROOT));
                        if(allowed==null){if(token.trim().equalsIgnoreCase(a))return true;continue;}
                        for(JsonElement item:allowed.getAsJsonArray())if(item.getAsString().equalsIgnoreCase(a))return true;
                    }
                    return false;
                }
                case "MATCHES":return Pattern.compile(b,Pattern.CASE_INSENSITIVE).matcher(a).find();
                case "LESS_OR_EQUAL":{double limit=Double.parseDouble(b);return limit<=0||Double.parseDouble(a)<=limit;}
                case "GREATER_OR_EQUAL":return Double.parseDouble(a)>=Double.parseDouble(b);
                case "GREATER_THAN":return Double.parseDouble(a)>Double.parseDouble(b);
                case "VERSION_LESS":
                case "VERSION_NOT_EQUAL":{
                    int[] x=parseVersion(a),y=parseVersion(b);
                    if(x==null||y==null)return null;
                    if("VERSION_NOT_EQUAL".equals(operator))return x[0]!=y[0]||x[1]!=y[1];
                    return x[0]<y[0]||(x[0]==y[0]&&x[1]<y[1]);
                }
                case "MATRIX":{
                    JsonElement allowed=config.getAsJsonObject("matrix").get(a);
                    if(allowed==null||allowed.isJsonNull())return false;
                    JsonArray list=new JsonArray();
                    if(allowed.isJsonArray())list=allowed.getAsJsonArray();else list.add(allowed);
                    for(JsonElement item:list)if(lb.contains(item.getAsString().toLowerCase(Locale.ROOT)))return true;
                    return false;
                }
                default:return null;
            }
        }catch(Exception ex){return null;}
    }

    private static boolean sharesPort(JsonObject config,JsonObject source,JsonObject target){
        for(JsonElement field:config.getAsJsonArray("ports"))
            if(n(source,field.getAsString())>0&&n(target,field.getAsString())>0)return true;
        return false;
    }
    private static boolean inList(String values,String token){
        for(String item:values.split("[,;/]"))if(item.trim().equalsIgnoreCase(token.trim()))return true;
        return false;
    }
    private static int[] parseVersion(String raw){
        Matcher m=Pattern.compile("(\\d+)\\s*\\.\\s*(\\d+)").matcher(raw);
        if(!m.find())return null;
        return new int[]{Integer.parseInt(m.group(1)),Integer.parseInt(m.group(2))};
    }
    private static int countConnectorGroups(String raw){
        if(raw==null||raw.isBlank())return 0;
        Matcher mult=Pattern.compile("([1-9])\\s*x\\s*(?:8|4)\\s*[- ]?pin",Pattern.CASE_INSENSITIVE).matcher(raw);
        if(mult.find())return Integer.parseInt(mult.group(1));
        if(Pattern.compile("(8|4)\\s*\\+\\s*(8|4)").matcher(raw).find())return 2;
        Matcher one=Pattern.compile("(?:^|[^0-9])(?:8|4)\\s*[- ]?pin",Pattern.CASE_INSENSITIVE).matcher(raw);
        int count=0;while(one.find())count++;return count;
    }

    private static String specTable(String slot){
        if(slot==null)return null;
        switch(slot){case "cpu":return "spec_cpu";case "main":return "spec_mainboard";case "ram":return "spec_ram";
            case "vga":return "spec_vga";case "ssd":case "hdd":return "spec_storage";case "psu":return "spec_psu";
            case "case":return "spec_case";case "cooler":return "spec_cooler";case "monitor":return "spec_monitor";default:return null;}
    }
    private String slotFor(Tables tables,int partId){
        JsonObject p=tables.find("parts","part_id",partId);
        if(p==null)return null;
        JsonObject cat=tables.find("categories","category_id",n(p,"category_id"));
        String code=s(cat,"category_code");
        if(code!=null){switch(code.trim().toUpperCase(Locale.ROOT)){case "CPU":return "cpu";case "MAINBOARD":return "main";case "RAM":return "ram";case "VGA":return "vga";case "SSD":return "ssd";case "HDD":return "hdd";case "PSU":return "psu";case "CASE":return "case";case "COOLER":return "cooler";case "MONITOR":return "monitor";}}
        String name=(String.valueOf(code)+" "+String.valueOf(s(cat,"category_name"))).toUpperCase(Locale.ROOT);
        if(name.contains("TẢN")||name.contains("COOLER")||name.contains("FAN"))return "cooler";
        if(name.contains("CPU"))return "cpu";if(name.contains("MAIN")||name.contains("BOARD"))return "main";if(name.contains("RAM"))return "ram";
        if(name.contains("VGA")||name.contains("GPU"))return "vga";if(name.contains("SSD")||name.contains("NVME"))return "ssd";if(name.contains("HDD"))return "hdd";
        if(name.contains("PSU")||name.contains("POWER"))return "psu";if(name.contains("CASE"))return "case";if(name.contains("MONITOR")||name.contains("MÀN"))return "monitor";
        return null;
    }

    private void saveConflictLog(Integer uid,Integer buildId,int cpu,int main,int vga,int psu,int pcCase,String reason){
        try{JsonObject o=new JsonObject();put(o,"user_id",uid);put(o,"build_id",buildId);put(o,"cpu_id",cpu);put(o,"mainboard_id",main);put(o,"vga_id",vga);put(o,"psu_id",psu);put(o,"case_id",pcCase);
            o.addProperty("conflict_reason",reason);o.addProperty("created_at",java.time.Instant.now().toString());o.addProperty("status","ACTIVE");JsonTableAccess.insert("compatibility_conflict_logs","log_id",o,"Save compatibility conflict");}
        catch(Exception e){e.printStackTrace();}
    }
    private void put(JsonObject o,String k,Integer v){if(v==null||v<=0)o.add(k,JsonNull.INSTANCE);else o.addProperty(k,v);}
}
