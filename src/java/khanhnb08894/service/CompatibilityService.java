package khanhnb08894.service;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import fourSome.model.CompatibilityResult;
import fourSome.util.JsonTableAccess;
import java.util.*;

/** Compatibility checks backed by JSON catalog/specification tables. */
public class CompatibilityService {
    private final minhtbth08199.dao.BuildPartsDAO catalog=new minhtbth08199.dao.BuildPartsDAO();
    private static int n(JsonObject o,String k){try{return o==null||!o.has(k)||o.get(k).isJsonNull()?0:o.get(k).getAsInt();}catch(Exception e){return 0;}}
    private static String s(JsonObject o,String k){return o==null||!o.has(k)||o.get(k).isJsonNull()?null:o.get(k).getAsString();}
    private JsonObject find(String table,int id){try{for(JsonElement e:JsonTableAccess.rows(table)){JsonObject o=e.getAsJsonObject();if(n(o,"part_id")==id)return o;}}catch(Exception e){}return null;}
    private String slotFor(int partId){
        try{JsonObject p=null;for(JsonElement e:JsonTableAccess.rows("parts")){JsonObject x=e.getAsJsonObject();if(n(x,"part_id")==partId){p=x;break;}}
            if(p==null)return null;int cid=n(p,"category_id");JsonObject cat=null;for(JsonElement e:JsonTableAccess.rows("categories")){JsonObject x=e.getAsJsonObject();if(n(x,"category_id")==cid){cat=x;break;}}
            String code=s(cat,"category_code");if(code!=null){switch(code.trim().toUpperCase(Locale.ROOT)){case "CPU":return "cpu";case "MAINBOARD":return "main";case "RAM":return "ram";case "VGA":return "vga";case "SSD":return "ssd";case "HDD":return "hdd";case "PSU":return "psu";case "CASE":return "case";case "COOLER":return "cooler";case "MONITOR":return "monitor";}}
            String name=(String.valueOf(code)+" "+String.valueOf(s(cat,"category_name"))).toUpperCase(Locale.ROOT);
            if(name.contains("TẢN")||name.contains("COOLER")||name.contains("FAN"))return "cooler";
            if(name.contains("CPU"))return "cpu";if(name.contains("MAIN")||name.contains("BOARD"))return "main";if(name.contains("RAM"))return "ram";
            if(name.contains("VGA")||name.contains("GPU"))return "vga";if(name.contains("SSD")||name.contains("NVME"))return "ssd";if(name.contains("HDD"))return "hdd";
            if(name.contains("PSU")||name.contains("POWER"))return "psu";if(name.contains("CASE"))return "case";if(name.contains("MONITOR")||name.contains("MÀN"))return "monitor";
        }catch(Exception e){}return null;
    }
    public CompatibilityResult checkBuild(List<Integer> ids){return checkBuild(ids,null,null);}
    public CompatibilityResult checkBuild(List<Integer> ids,Integer userId,Integer buildId){
        Map<String,Integer> map=new LinkedHashMap<>();if(ids!=null)for(Integer id:ids)if(id!=null&&id>0){String slot=slotFor(id);if(slot!=null&&!map.containsKey(slot))map.put(slot,id);}
        return checkBuild(map,userId,buildId);
    }
    public CompatibilityResult checkBuild(Map<String,Integer> parts){return checkBuild(parts,null,null);}
    public CompatibilityResult checkBuild(Map<String,Integer> parts,Integer userId,Integer buildId){
        CompatibilityResult r=new CompatibilityResult();if(parts==null||parts.isEmpty())return r;
        int cpu=parts.getOrDefault("cpu",0),main=parts.getOrDefault("main",0),ram=parts.getOrDefault("ram",0),vga=parts.getOrDefault("vga",0),
            psu=parts.getOrDefault("psu",0),pcCase=parts.getOrDefault("case",0),cooler=parts.getOrDefault("cooler",0);
        JsonObject c=find("spec_cpu",cpu),m=find("spec_mainboard",main),rm=find("spec_ram",ram),vg=find("spec_vga",vga),
            pw=find("spec_psu",psu),cs=find("spec_case",pcCase),cl=find("spec_cooler",cooler);
        if(cpu>0&&c==null)r.addWarning("Chưa có thông số CPU để xác minh đầy đủ.");
        if(main>0&&m==null)r.addWarning("Chưa có thông số Mainboard để xác minh đầy đủ.");
        if(ram>0&&rm==null)r.addWarning("Chưa có thông số RAM để xác minh đầy đủ.");
        if(vga>0&&vg==null)r.addWarning("Chưa có thông số VGA để xác minh đầy đủ.");
        if(psu>0&&pw==null)r.addWarning("Chưa có thông số PSU để xác minh đầy đủ.");
        if(pcCase>0&&cs==null)r.addWarning("Chưa có thông số Case để xác minh đầy đủ.");
        if(c!=null&&m!=null&&n(c,"socket_id")>0&&n(m,"socket_id")>0&&n(c,"socket_id")!=n(m,"socket_id"))
            r.addError("Socket CPU không khớp với Mainboard.");
        if(c!=null&&m!=null){String gen=s(c,"generation"),supported=s(m,"supported_cpu_generations");if(gen!=null&&supported!=null&&!containsToken(supported,gen))r.addError("Mainboard không hỗ trợ thế hệ CPU "+gen+".");}
        if(rm!=null&&m!=null){String ddr=s(rm,"ddr_type"),std=s(m,"ram_standard");if(ddr!=null&&std!=null&&!ddr.equalsIgnoreCase(std))r.addError("Chuẩn RAM "+ddr+" không khớp Mainboard "+std+".");
            int modules=Math.max(1,n(rm,"module_count"))*Math.max(1,parts.getOrDefault("ramQty",1));if(n(m,"ram_slots")>0&&modules>n(m,"ram_slots"))r.addError("Số thanh RAM vượt số khe Mainboard.");
            int capacity=n(rm,"capacity_gb")*Math.max(1,parts.getOrDefault("ramQty",1));if(n(m,"max_ram_capacity_gb")>0&&capacity>n(m,"max_ram_capacity_gb"))r.addError("Tổng dung lượng RAM vượt giới hạn Mainboard.");
            if(n(m,"max_ram_speed_mhz")>0&&n(rm,"bus_speed_mhz")>n(m,"max_ram_speed_mhz"))r.addWarning("RAM sẽ tự hạ xung theo giới hạn Mainboard.");}
        if(c!=null&&rm!=null){String supported=s(c,"supported_ram_type"),ddr=s(rm,"ddr_type");if(supported!=null&&ddr!=null&&!supported.toLowerCase(Locale.ROOT).contains(ddr.toLowerCase(Locale.ROOT)))r.addError("CPU không hỗ trợ chuẩn RAM "+ddr+".");}
        if(vg!=null&&cs!=null&&n(vg,"length_mm")>0&&n(cs,"max_vga_length_mm")>0&&n(vg,"length_mm")>n(cs,"max_vga_length_mm"))r.addError("VGA dài hơn giới hạn Case.");
        if(cl!=null&&cs!=null&&n(cl,"height_mm")>0&&n(cs,"max_cpu_cooler_height_mm")>0&&n(cl,"height_mm")>n(cs,"max_cpu_cooler_height_mm"))r.addError("Tản nhiệt cao hơn giới hạn Case.");
        if(cl!=null&&c!=null){String sockets=s(cl,"supported_sockets");int max=n(cl,"max_tdp_cooling_watts");if(sockets!=null&&!sockets.isBlank()&&max>0&&n(c,"tdp_watts")>max)r.addWarning("TDP CPU cao hơn mức tản nhiệt khuyến nghị.");}
        if(m!=null&&cs!=null){String ff=s(m,"form_factor"),allowed=s(cs,"supported_motherboards");if(ff!=null&&allowed!=null&&!allowed.toLowerCase(Locale.ROOT).contains(ff.toLowerCase(Locale.ROOT)))r.addError("Form Factor Mainboard không được Case hỗ trợ.");}
        int systemWatt=(c==null?0:n(c,"tdp_watts"))+(vg==null?0:n(vg,"tgp_watts"))+100;
        int recommended=(int)Math.ceil(systemWatt*1.2);r.setPowerEstimate(systemWatt,recommended);
        if(pw!=null&&n(pw,"wattage")>0&&n(pw,"wattage")<recommended)r.addError("Công suất PSU thấp hơn mức khuyến nghị khoảng "+recommended+"W.");
        if(!r.getErrors().isEmpty())saveConflictLog(userId,buildId,cpu,main,vga,psu,pcCase,String.join(" | ",r.getErrors()));
        return r;
    }
    private boolean containsToken(String values,String token){return values.toLowerCase(Locale.ROOT).contains(token.toLowerCase(Locale.ROOT));}
    private void saveConflictLog(Integer uid,Integer buildId,int cpu,int main,int vga,int psu,int pcCase,String reason){
        try{JsonObject o=new JsonObject();put(o,"user_id",uid);put(o,"build_id",buildId);put(o,"cpu_id",cpu);put(o,"mainboard_id",main);put(o,"vga_id",vga);put(o,"psu_id",psu);put(o,"case_id",pcCase);
            o.addProperty("conflict_reason",reason);o.addProperty("created_at",java.time.Instant.now().toString());o.addProperty("status","ACTIVE");JsonTableAccess.insert("compatibility_conflict_logs","log_id",o,"Save compatibility conflict");}
        catch(Exception e){e.printStackTrace();}
    }
    private void put(JsonObject o,String k,Integer v){if(v==null||v<=0)o.add(k,com.google.gson.JsonNull.INSTANCE);else o.addProperty(k,v);}
    boolean matchFormFactor(String mbForm,String caseSupported){if(mbForm==null||caseSupported==null)return true;for(String t:caseSupported.toUpperCase(Locale.ROOT).split("[,;/\\s]+"))if(t.equals(mbForm.trim().toUpperCase(Locale.ROOT)))return true;return false;}
}
