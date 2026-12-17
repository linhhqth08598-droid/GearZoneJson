package dungntth08581.service;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import fourSome.util.JsonTableAccess;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Phí vận chuyển theo trọng lượng quy đổi và quản lý phương thức vận chuyển bằng JSON/RAM cache. */
public class ShippingService {
    public static class AdminShippingMethod {
        private int id; private String code,name,carrier,status; private BigDecimal fee=BigDecimal.ZERO; private Integer days;
        public int getId(){return id;} public String getCode(){return code;} public String getName(){return name;}
        public String getCarrier(){return carrier;} public BigDecimal getFee(){return fee;} public Integer getDays(){return days;}
        public String getStatus(){return status;}
    }
    public static class LineInfo {
        public int partId,quantity,weightGram; public long volumetricGram,chargeableGram;
        public String name,dims,categoryCode; public boolean bulky,pcPackage,smallAccessory;
        public int getPartId(){return partId;} public int getQuantity(){return quantity;} public String getName(){return name;}
        public boolean isBulky(){return bulky;}
        public String getText(){boolean accessory="ACCESSORY".equalsIgnoreCase(categoryCode==null?"":categoryCode.trim());String s="Kh?i l??ng th?c: "+kg((long)weightGram*quantity)+" | K?ch th??c h?p: "+dims+" ? Quy ??i: "+(accessory?"0,05 kg/m?n (theo danh m?c ACCESSORY)":(smallAccessory?"Gom theo l? ph? ki?n nh?":kg(volumetricGram*quantity)));return s+(bulky?" (H?ng c?ng k?nh/d? v?)":"");}
    }
    public static class Quote {
        public long totalRealGram,totalChargeableGram; public boolean bulky; public BigDecimal fee=BigDecimal.ZERO;
        public long getTotalRealGram(){return totalRealGram;} public long getTotalChargeableGram(){return totalChargeableGram;}
        public boolean isBulky(){return bulky;} public BigDecimal getFee(){return fee;} public String getChargeableText(){return kg(totalChargeableGram);}
        public double getTotalWeightKg(){return totalChargeableGram/1000.0;}
    }
    static String kg(long gram){double k=gram/1000.0;return (k==Math.floor(k)?String.format(Locale.ROOT,"%.0f",k):String.format(Locale.ROOT,"%.1f",k).replace('.',','))+" kg";}
    private static String num(double d){return d==Math.floor(d)?String.valueOf((long)d):String.valueOf(d).replace('.',',');}
    private static String str(JsonObject o,String k){return o.has(k)&&!o.get(k).isJsonNull()?o.get(k).getAsString():null;}
    private static int integer(JsonObject o,String k){try{return o.has(k)&&!o.get(k).isJsonNull()?o.get(k).getAsInt():0;}catch(Exception e){return 0;}}
    private static double number(JsonObject o,String k){try{return o.has(k)&&!o.get(k).isJsonNull()?o.get(k).getAsDouble():0;}catch(Exception e){return 0;}}
    private JsonArray rows(String table)throws Exception{return JsonTableAccess.rows(table);}

    public List<AdminShippingMethod> listAll(){
        List<AdminShippingMethod> out=new ArrayList<>();
        try{for(JsonElement e:rows("shipping_methods")){if(!e.isJsonObject())continue;JsonObject o=e.getAsJsonObject();AdminShippingMethod m=new AdminShippingMethod();m.id=integer(o,"shipping_method_id");m.code=str(o,"method_code");m.name=str(o,"method_name");m.carrier=str(o,"carrier_code");m.fee=decimal(o,"base_fee");m.days=o.has("estimated_days")&&!o.get("estimated_days").isJsonNull()?integer(o,"estimated_days"):null;m.status=str(o,"status");out.add(m);}out.sort((a,b)->Integer.compare(b.id,a.id));}catch(Exception e){System.err.println("[ShippingService.listAll] "+e.getMessage());}
        return out;
    }
    public boolean toggle(int id){
        if(id<=0)return false;
        try{JsonArray a=rows("shipping_methods");for(JsonElement e:a){if(!e.isJsonObject())continue;JsonObject o=e.getAsJsonObject();if(integer(o,"shipping_method_id")==id){o.addProperty("status","ACTIVE".equalsIgnoreCase(str(o,"status"))?"INACTIVE":"ACTIVE");JsonTableAccess.save("shipping_methods",a,"Toggle shipping method");return true;}}}catch(Exception e){System.err.println("[ShippingService.toggle] "+e.getMessage());}
        return false;
    }
    public String save(int id,String code,String name,String carrier,String feeStr,String daysStr){
        String c=code==null?"":code.trim().toUpperCase(Locale.ROOT),n=name==null?"":name.trim(),cr=carrier==null?"":carrier.trim();
        if(c.isEmpty()||c.length()>30)return "Mã phương thức vận chuyển không hợp lệ (1-30 ký tự)!";
        if(n.isEmpty()||n.length()>100)return "Tên phương thức vận chuyển không hợp lệ (1-100 ký tự)!";
        if(cr.length()>30)return "Đơn vị vận chuyển tối đa 30 ký tự!";
        // Phí vận chuyển là VND nguyên: chấp nhận dấu chấm/phẩy phân tách hàng nghìn (30.000 / 30,000).
        BigDecimal fee;try{String rawFee=feeStr==null?"":feeStr.trim();if(!rawFee.matches("\\d+(?:[.,]\\d{3})*"))return "Phí vận chuyển phải là số VND không âm (ví dụ: 30000 hoặc 30.000)!";String normalizedFee=rawFee.replace(".","").replace(",","");if(normalizedFee.length()>15)return "Phí vận chuyển vượt quá giới hạn cho phép!";fee=new BigDecimal(normalizedFee);}catch(Exception e){return "Phí vận chuyển không hợp lệ!";}
        Integer days=null;if(daysStr!=null&&!daysStr.trim().isEmpty())try{days=Integer.valueOf(daysStr.trim());if(days<0||days>60)return "Số ngày dự kiến phải từ 0 đến 60!";}catch(Exception e){return "Số ngày dự kiến không hợp lệ!";}
        try{JsonArray a=rows("shipping_methods");JsonObject found=null;for(JsonElement e:a){if(!e.isJsonObject())continue;JsonObject o=e.getAsJsonObject();if(c.equalsIgnoreCase(str(o,"method_code"))&&integer(o,"shipping_method_id")!=id)return "Mã phương thức \""+c+"\" đã tồn tại!";if(id>0&&integer(o,"shipping_method_id")==id)found=o;}
            if(id>0&&found==null)return "Không tìm thấy phương thức vận chuyển để cập nhật!";
            if(found==null){found=new JsonObject();found.addProperty("shipping_method_id",JsonTableAccess.nextId(a,"shipping_method_id"));found.addProperty("method_code",c);found.addProperty("status","ACTIVE");a.add(found);}
            found.addProperty("method_name",n);if(cr.isEmpty())found.add("carrier_code",null);else found.addProperty("carrier_code",cr);found.addProperty("base_fee",fee);if(days==null)found.add("estimated_days",null);else found.addProperty("estimated_days",days);
            JsonTableAccess.save("shipping_methods",a,id>0?"Update shipping method":"Create shipping method");return null;
        }catch(Exception e){System.err.println("[ShippingService.save] "+e.getMessage());return "Không lưu được phương thức vận chuyển, vui lòng thử lại!";}
    }
    private static String normalizeShippingText(String value){
        if(value==null)return "";
        return java.text.Normalizer.normalize(value,java.text.Normalizer.Form.NFD)
                .replaceAll("\\p{M}+","").toUpperCase(Locale.ROOT);
    }
    private static boolean isSmallAccessory(String identity,String categoryCode,int weightGram){
        String id=normalizeShippingText(identity);
        String cat=normalizeShippingText(categoryCode);
        // ACCESSORY la ma danh muc chinh thuc: moi mat hang mac dinh 50g/mon,
        // khong phu thuoc ten san pham hay trong luong nhap tay.
        if ("ACCESSORY".equals(cat)) return true;
        boolean accessoryCategory=cat.matches(".*(CABLE|SCREW|FASTENER|THERMAL|PHU.?KIEN).*");
        boolean tinyName=id.matches(".*(OC VIT|SCREW|BOLT|NUT|DAY CAP|CAP TYPE|CABLE|KEO TAN NHIET|THERMAL PASTE|TIE|RUT DAY|ADAPTER NHO|PHU KIEN NHO).*");
        return (tinyName && (weightGram<=150 || weightGram<=0)) || (accessoryCategory && weightGram<=150);
    }
    private static int defaultWeightGram(String categoryCode){
        String c=categoryCode==null?"":categoryCode.toUpperCase(Locale.ROOT);
        switch(c){
            case "CPU": return 500;
            case "MAINBOARD": case "MOTHERBOARD": return 1200;
            case "RAM": return 100;
            case "VGA": case "GPU": return 1500;
            case "SSD": return 100;
            case "HDD": return 600;
            case "PSU": return 1800;
            case "CASE": return 6000;
            case "COOLER": return 800;
            case "MONITOR": case "DISPLAY": return 5000;
            case "PERIPHERAL": case "GEAR": return 700;
            default: return 500;
        }
    }
    private static long totalChargeableGram(List<LineInfo> infos){
        long grams=0,smallQty=0;
        if(infos==null)return 0;
        for(LineInfo li:infos){
            if("ACCESSORY".equalsIgnoreCase(li.categoryCode==null?"":li.categoryCode.trim())){
                // Danh muc ACCESSORY co dinh 50g/m?n; khong de kich thuoc/weight nhap tay lam doi cong thuc.
                grams+=50L*li.quantity;
                continue;
            }
            if(li.smallAccessory){smallQty+=li.quantity;continue;}
            grams+=Math.max(li.weightGram,(int)Math.min(Integer.MAX_VALUE,li.volumetricGram))*li.quantity;
        }
        // Phu kien sieu nho khac gom theo lo 20 mon/500g.
        if(smallQty>0)grams+=((smallQty+19)/20)*500L;
        return grams;
    }
    public List<LineInfo> lineInfos(List<int[]> lines){
        List<LineInfo> out=new ArrayList<>();if(lines==null)return out;
        try{
            JsonArray parts=rows("parts"),categories=rows("categories");
            Map<Integer,String> categoryCodes=new LinkedHashMap<>();
            for(JsonElement ce:categories)if(ce.isJsonObject()){JsonObject c=ce.getAsJsonObject();categoryCodes.put(integer(c,"category_id"),str(c,"category_code"));}
            for(int[] line:lines){
                if(line==null||line.length<2||line[1]<=0)continue;
                JsonObject p=null;for(JsonElement e:parts)if(e.isJsonObject()&&integer(e.getAsJsonObject(),"part_id")==line[0]){p=e.getAsJsonObject();break;}
                if(p==null)continue;
                LineInfo li=new LineInfo();li.partId=line[0];li.quantity=line[1];li.name=str(p,"part_name");
                li.categoryCode=categoryCodes.get(integer(p,"category_id"));
                int enteredWeight=Math.max(0,integer(p,"weight_gram"));
                String productCode=str(p,"product_code"),partName=str(p,"part_name");
                String identity=((productCode==null?"":productCode)+" "+(partName==null?"":partName)).toUpperCase(Locale.ROOT);
                li.smallAccessory=isSmallAccessory(identity,li.categoryCode,enteredWeight);
                li.weightGram="ACCESSORY".equalsIgnoreCase(li.categoryCode==null?"":li.categoryCode.trim())?50:(enteredWeight>0?enteredWeight:(li.smallAccessory?25:defaultWeightGram(li.categoryCode)));
                double len=number(p,"length_cm"),wid=number(p,"width_cm"),hei=number(p,"height_cm");
                li.volumetricGram=(len>0&&wid>0&&hei>0)?(long)Math.ceil(len*wid*hei/5.0):0;
                li.chargeableGram=Math.max(li.weightGram,(int)Math.min(Integer.MAX_VALUE,li.volumetricGram))*li.quantity;
                li.dims=num(len)+" x "+num(wid)+" x "+num(hei)+" cm";
                li.bulky=p.has("is_bulky_fragile")&&!p.get("is_bulky_fragile").isJsonNull()&&p.get("is_bulky_fragile").getAsBoolean();
                String cat=li.categoryCode==null?"":li.categoryCode.toUpperCase(Locale.ROOT);
                String normalizedIdentity=normalizeShippingText(identity);
                li.pcPackage=normalizedIdentity.matches(".*(\\bPC[-_ ]|BO PC|PC NGUYEN THUNG|DESKTOP SET).*")||cat.equals("PC_BUILD")||cat.equals("DESKTOP");
                li.bulky=!"ACCESSORY".equals(cat)&&(li.bulky||cat.equals("CASE")||cat.equals("MONITOR")||li.pcPackage);
                out.add(li);
            }
        }catch(Exception e){System.err.println("[ShippingService.lineInfos] "+e.getMessage());}
        return out;
    }
    private static boolean isPickup(JsonObject method){String code=str(method,"method_code");return "PICKUP".equalsIgnoreCase(code)||"STORE_PICKUP".equalsIgnoreCase(code)||"STORE".equalsIgnoreCase(code);}
    private static boolean isExpress(JsonObject method){
        String value=normalizeShippingText((str(method,"method_code")==null?"":str(method,"method_code"))+" "
                +(str(method,"carrier_code")==null?"":str(method,"carrier_code"))+" "
                +(str(method,"method_name")==null?"":str(method,"method_name")));
        return value.matches(".*(GRAB|AHAMOVE|XANH\\s*SM|EXPRESS|SAME.?DAY|FAST|HOA.?TOC|SIEU.?TOC).*");
    }
    private static BigDecimal calculateConfiguredFee(JsonObject method,List<int[]> lines){
        if(isPickup(method))return BigDecimal.ZERO;
        List<LineInfo> infos=new ShippingService().lineInfos(lines);
        long grams=totalChargeableGram(infos),bulkyUnits=0;
        for(LineInfo li:infos)if(li.bulky)bulkyUnits+=li.quantity;
        boolean express=isExpress(method);
        BigDecimal fee=decimal(method,"base_fee").max(BigDecimal.ZERO);
        long extraKg=grams>2000?(grams-2000+999)/1000:0;
        fee=fee.add(BigDecimal.valueOf(express?15000L:5000L).multiply(BigDecimal.valueOf(extraKg)));
        if(bulkyUnits>0)fee=fee.add(BigDecimal.valueOf(express?100000L:50000L).multiply(BigDecimal.valueOf(bulkyUnits)));
        return fee.setScale(0,RoundingMode.HALF_UP);
    }
    public Quote quote(List<int[]> lines,int methodId){
        Quote q=new Quote();List<LineInfo> infos=lineInfos(lines);
        for(LineInfo li:infos){q.totalRealGram+=(long)li.weightGram*li.quantity;q.bulky|=li.bulky;}
        q.totalChargeableGram=totalChargeableGram(infos);
        try{for(JsonElement e:rows("shipping_methods")){if(!e.isJsonObject())continue;JsonObject o=e.getAsJsonObject();if(integer(o,"shipping_method_id")==methodId&&"ACTIVE".equalsIgnoreCase(str(o,"status"))){q.fee=calculateConfiguredFee(o,lines);break;}}}catch(Exception e){System.err.println("[ShippingService.quote] "+e.getMessage());}return q;
    }
    private static BigDecimal decimal(JsonObject o,String k){try{return o.has(k)&&!o.get(k).isJsonNull()?o.get(k).getAsBigDecimal():BigDecimal.ZERO;}catch(Exception e){return BigDecimal.ZERO;}}
    static BigDecimal computeFee(BigDecimal base,int baseWeight,BigDecimal extraPer500,BigDecimal bulkySurcharge,long grams,boolean bulky){if(base==null||base.signum()<=0)return BigDecimal.ZERO;BigDecimal fee=base;if(grams>baseWeight&&extraPer500!=null){long units=(long)Math.ceil((grams-baseWeight)/500.0);fee=fee.add(extraPer500.multiply(BigDecimal.valueOf(units)));}if(bulky&&bulkySurcharge!=null)fee=fee.add(bulkySurcharge);return fee.setScale(0,RoundingMode.HALF_UP);}
    public Map<Integer,BigDecimal> feesForAllMethods(List<int[]> lines){Map<Integer,BigDecimal> map=new LinkedHashMap<>();try{for(JsonElement e:rows("shipping_methods")){if(!e.isJsonObject())continue;JsonObject o=e.getAsJsonObject();if("ACTIVE".equalsIgnoreCase(str(o,"status")))map.put(integer(o,"shipping_method_id"),calculateConfiguredFee(o,lines));}}catch(Exception e){System.err.println("[ShippingService.feesForAllMethods] "+e.getMessage());}return map;}
    public List<LineInfo> describe(List<int[]> lines){return lineInfos(lines);}
    public Quote quoteAuto(List<int[]> lines,int methodId){return quote(lines,methodId);}
}
