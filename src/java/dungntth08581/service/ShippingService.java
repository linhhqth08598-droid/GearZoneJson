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
        private int id; private String code,name,carrier,status; private double fee; private Integer days;
        public int getId(){return id;} public String getCode(){return code;} public String getName(){return name;}
        public String getCarrier(){return carrier;} public double getFee(){return fee;} public Integer getDays(){return days;}
        public String getStatus(){return status;}
    }
    public static class LineInfo {
        public int partId,quantity,weightGram; public long volumetricGram,chargeableGram;
        public String name,dims; public boolean bulky;
        public int getPartId(){return partId;} public int getQuantity(){return quantity;} public String getName(){return name;}
        public boolean isBulky(){return bulky;}
        public String getText(){String s="Khối lượng thực: "+kg((long)weightGram*quantity)+" | Kích thước hộp: "+dims+" → Quy đổi: "+kg(volumetricGram*quantity);if(quantity>1)s+=" | Tính cước: "+kg(chargeableGram);return s+(bulky?" (Hàng cồng kềnh/dễ vỡ)":"");}
    }
    public static class Quote {
        public long totalRealGram,totalChargeableGram; public boolean bulky; public BigDecimal fee=BigDecimal.ZERO;
        public long getTotalRealGram(){return totalRealGram;} public long getTotalChargeableGram(){return totalChargeableGram;}
        public boolean isBulky(){return bulky;} public BigDecimal getFee(){return fee;} public String getChargeableText(){return kg(totalChargeableGram);}
    }
    static String kg(long gram){double k=gram/1000.0;return (k==Math.floor(k)?String.format(Locale.ROOT,"%.0f",k):String.format(Locale.ROOT,"%.1f",k).replace('.',','))+" kg";}
    private static String num(double d){return d==Math.floor(d)?String.valueOf((long)d):String.valueOf(d).replace('.',',');}
    private static String str(JsonObject o,String k){return o.has(k)&&!o.get(k).isJsonNull()?o.get(k).getAsString():null;}
    private static int integer(JsonObject o,String k){try{return o.has(k)&&!o.get(k).isJsonNull()?o.get(k).getAsInt():0;}catch(Exception e){return 0;}}
    private static double number(JsonObject o,String k){try{return o.has(k)&&!o.get(k).isJsonNull()?o.get(k).getAsDouble():0;}catch(Exception e){return 0;}}
    private JsonArray rows(String table)throws Exception{return JsonTableAccess.rows(table);}

    public List<AdminShippingMethod> listAll(){
        List<AdminShippingMethod> out=new ArrayList<>();
        try{for(JsonElement e:rows("shipping_methods")){if(!e.isJsonObject())continue;JsonObject o=e.getAsJsonObject();AdminShippingMethod m=new AdminShippingMethod();m.id=integer(o,"shipping_method_id");m.code=str(o,"method_code");m.name=str(o,"method_name");m.carrier=str(o,"carrier_code");m.fee=number(o,"base_fee");m.days=o.has("estimated_days")&&!o.get("estimated_days").isJsonNull()?integer(o,"estimated_days"):null;m.status=str(o,"status");out.add(m);}out.sort((a,b)->Integer.compare(b.id,a.id));}catch(Exception e){System.err.println("[ShippingService.listAll] "+e.getMessage());}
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
    public List<LineInfo> lineInfos(List<int[]> lines){
        List<LineInfo> out=new ArrayList<>();if(lines==null)return out;
        try{JsonArray parts=rows("parts");for(int[] line:lines){if(line==null||line.length<2||line[1]<=0)continue;JsonObject p=null;for(JsonElement e:parts)if(e.isJsonObject()&&integer(e.getAsJsonObject(),"part_id")==line[0]){p=e.getAsJsonObject();break;}if(p==null)continue;
            LineInfo li=new LineInfo();li.partId=line[0];li.quantity=line[1];li.name=str(p,"part_name");li.weightGram=Math.max(0,integer(p,"weight_gram"));double len=number(p,"length_cm"),wid=number(p,"width_cm"),hei=number(p,"height_cm");li.volumetricGram=(long)Math.ceil(len*wid*hei/5.0);li.chargeableGram=Math.max(li.weightGram,li.volumetricGram)*li.quantity;li.dims=num(len)+"×"+num(wid)+"×"+num(hei)+" cm";li.bulky=p.has("is_bulky_fragile")&&!p.get("is_bulky_fragile").isJsonNull()&&p.get("is_bulky_fragile").getAsBoolean();out.add(li);}}
        catch(Exception e){System.err.println("[ShippingService.lineInfos] "+e.getMessage());}return out;
    }
    public Quote quote(List<int[]> lines,int methodId){
        Quote q=new Quote();for(LineInfo li:lineInfos(lines)){q.totalRealGram+=(long)li.weightGram*li.quantity;q.totalChargeableGram+=li.chargeableGram;q.bulky|=li.bulky;}
        try{for(JsonElement e:rows("shipping_methods")){if(!e.isJsonObject())continue;JsonObject o=e.getAsJsonObject();if(integer(o,"shipping_method_id")==methodId&&"ACTIVE".equalsIgnoreCase(str(o,"status"))){q.fee=computeFee(decimal(o,"base_fee"),integer(o,"base_weight_gram"),decimal(o,"extra_fee_per_500g"),decimal(o,"bulky_surcharge"),q.totalChargeableGram,q.bulky);break;}}}catch(Exception e){System.err.println("[ShippingService.quote] "+e.getMessage());}return q;
    }
    private static BigDecimal decimal(JsonObject o,String k){try{return o.has(k)&&!o.get(k).isJsonNull()?o.get(k).getAsBigDecimal():BigDecimal.ZERO;}catch(Exception e){return BigDecimal.ZERO;}}
    static BigDecimal computeFee(BigDecimal base,int baseWeight,BigDecimal extraPer500,BigDecimal bulkySurcharge,long grams,boolean bulky){if(base==null||base.signum()<=0)return BigDecimal.ZERO;BigDecimal fee=base;if(grams>baseWeight&&extraPer500!=null){long units=(long)Math.ceil((grams-baseWeight)/500.0);fee=fee.add(extraPer500.multiply(BigDecimal.valueOf(units)));}if(bulky&&bulkySurcharge!=null)fee=fee.add(bulkySurcharge);return fee.setScale(0,RoundingMode.HALF_UP);}
    public Map<Integer,BigDecimal> feesForAllMethods(List<int[]> lines){Map<Integer,BigDecimal> map=new LinkedHashMap<>();long grams=0;boolean bulky=false;for(LineInfo li:lineInfos(lines)){grams+=li.chargeableGram;bulky|=li.bulky;}try{for(JsonElement e:rows("shipping_methods")){if(!e.isJsonObject())continue;JsonObject o=e.getAsJsonObject();if("ACTIVE".equalsIgnoreCase(str(o,"status")))map.put(integer(o,"shipping_method_id"),computeFee(decimal(o,"base_fee"),integer(o,"base_weight_gram"),decimal(o,"extra_fee_per_500g"),decimal(o,"bulky_surcharge"),grams,bulky));}}catch(Exception e){System.err.println("[ShippingService.feesForAllMethods] "+e.getMessage());}return map;}
    public List<LineInfo> describe(List<int[]> lines){return lineInfos(lines);}
    public Quote quoteAuto(List<int[]> lines,int methodId){return quote(lines,methodId);}
}
