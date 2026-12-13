package khanhnb08894.service;

import com.google.gson.JsonElement;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import fourSome.model.CompatibilityResult;
import fourSome.util.JsonTableAccess;
import java.util.*;

/** Compatibility checks backed by JSON catalog/specification tables. */
public class CompatibilityService {
    private final minhtbth08199.dao.BuildPartsDAO catalog=new minhtbth08199.dao.BuildPartsDAO();
    private static int n(JsonObject o,String k){try{return o==null||!o.has(k)||o.get(k).isJsonNull()?0:o.get(k).getAsInt();}catch(Exception e){return 0;}}
    private static String s(JsonObject o,String k){return o==null||!o.has(k)||o.get(k).isJsonNull()?null:o.get(k).getAsString();}
    private JsonObject find(String table,int id){try{for(JsonElement e:JsonTableAccess.rows(table)){JsonObject o=e.getAsJsonObject();if(n(o,"part_id")==id)return o;}}catch(Exception e){}return null;}
    private String specTableForPart(int partId){
        String slot=slotFor(partId);
        if(slot==null)return null;
        switch(slot){case "cpu":return "spec_cpu";case "main":return "spec_mainboard";case "ram":return "spec_ram";
            case "vga":return "spec_vga";case "ssd":case "hdd":return "spec_storage";case "psu":return "spec_psu";
            case "case":return "spec_case";case "cooler":return "spec_cooler";case "monitor":return "spec_monitor";default:return null;}
    }
    private boolean matrixCompatible(String operator,JsonElement source,JsonElement target,JsonObject config){
        if(source==null||source.isJsonNull()||target==null||target.isJsonNull())return true;
        String a=source.getAsString().trim(),b=target.getAsString().trim();
        switch(operator){
            case "EQUALS":return a.equalsIgnoreCase(b);
            case "CONTAINS":return b.toLowerCase(Locale.ROOT).contains(a.toLowerCase(Locale.ROOT));
            case "LESS_OR_EQUAL":try{return Double.parseDouble(a)<=Double.parseDouble(b);}catch(Exception ex){return false;}
            case "GREATER_OR_EQUAL":try{return Double.parseDouble(a)>=Double.parseDouble(b);}catch(Exception ex){return false;}
            case "MATRIX":
                if(!config.has("matrix")||!config.get("matrix").isJsonObject())return false;
                JsonElement allowed=config.getAsJsonObject("matrix").get(a);
                if(allowed==null||allowed.isJsonNull())return false;
                if(allowed.isJsonArray()){
                    for(JsonElement item:allowed.getAsJsonArray()){
                        String token=item.getAsString();
                        if(b.equalsIgnoreCase(token)||b.toLowerCase(Locale.ROOT).contains(token.toLowerCase(Locale.ROOT)))return true;
                    }
                    return false;
                }
                return b.equalsIgnoreCase(allowed.getAsString())||b.toLowerCase(Locale.ROOT).contains(allowed.getAsString().toLowerCase(Locale.ROOT));
            default:return true;
        }
    }
    private void applyConfiguredRules(CompatibilityResult result,Map<String,Integer> selectedParts){
        try{
            Map<Integer,Integer> selectedByCategory=new HashMap<>();
            JsonArray catalogParts=JsonTableAccess.rows("parts");
            for(Integer id:selectedParts.values()){
                JsonObject part=JsonTableAccess.find(catalogParts,"part_id",id);
                if(part!=null)selectedByCategory.put(n(part,"category_id"),id);
            }
            for(JsonElement element:JsonTableAccess.rows("compatibility_rules")){
                if(!element.isJsonObject())continue;
                JsonObject rule=element.getAsJsonObject();
                if(!"ACTIVE".equalsIgnoreCase(s(rule,"status")))continue;
                String raw=s(rule,"matrix_json");if(raw==null||raw.isBlank())continue;
                JsonObject config=JsonParser.parseString(raw).getAsJsonObject();
                int sourceCategory=n(rule,"primary_category_id"),targetCategory=n(rule,"target_category_id");
                Integer sourceId=selectedByCategory.get(sourceCategory),targetId=selectedByCategory.get(targetCategory);
                if(sourceId==null||targetId==null)continue;
                String sourceTable=specTableForPart(sourceId),targetTable=specTableForPart(targetId);
                if(sourceTable==null||targetTable==null)continue;
                JsonObject sourceSpec=find(sourceTable,sourceId),targetSpec=find(targetTable,targetId);
                String sourceField=s(config,"sourceField"),targetField=s(config,"targetField");
                if(sourceSpec==null||targetSpec==null||sourceField==null||targetField==null)continue;
                JsonElement sourceValue=sourceSpec.get(sourceField),targetValue=targetSpec.get(targetField);
                if(sourceValue==null||sourceValue.isJsonNull()||targetValue==null||targetValue.isJsonNull()){
                    result.addWarning("Thiếu thông số để áp dụng quy tắc ma trận: "+s(rule,"rule_name"));
                    continue;
                }
                String operator=s(config,"operator");if(operator==null)operator="EQUALS";
                if(matrixCompatible(operator.toUpperCase(Locale.ROOT),sourceValue,targetValue,config))continue;
                String message=s(rule,"error_message");if(message==null||message.isBlank())message="Linh kiện không đáp ứng ma trận tương thích: "+s(rule,"rule_name");
                if("WARNING".equalsIgnoreCase(s(rule,"severity")))result.addWarning(message);else result.addError(message);
            }
        }catch(Exception ex){System.err.println("[CompatibilityService] Không áp dụng được ma trận tương thích: "+ex.getMessage());}
    }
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
        return checkBuildInternal(parts,userId,buildId,true);
    }
    public CompatibilityResult checkBuildForAvailability(Map<String,Integer> parts){
        return checkBuildInternal(parts,null,null,false);
    }
    private CompatibilityResult checkBuildInternal(Map<String,Integer> parts,Integer userId,Integer buildId,boolean logConflicts){
        CompatibilityResult r=new CompatibilityResult();if(parts==null||parts.isEmpty())return r;
        int cpu=parts.getOrDefault("cpu",0),main=parts.getOrDefault("main",0),ram=parts.getOrDefault("ram",0),vga=parts.getOrDefault("vga",0),
            psu=parts.getOrDefault("psu",0),pcCase=parts.getOrDefault("case",0),cooler=parts.getOrDefault("cooler",0),monitor=parts.getOrDefault("monitor",0);
        JsonObject c=find("spec_cpu",cpu),m=find("spec_mainboard",main),rm=find("spec_ram",ram),vg=find("spec_vga",vga),
            pw=find("spec_psu",psu),cs=find("spec_case",pcCase),cl=find("spec_cooler",cooler),mn=find("spec_monitor",monitor);
        if(cpu>0&&c==null)r.addWarning("Chưa có thông số CPU để xác minh đầy đủ.");
        if(main>0&&m==null)r.addWarning("Chưa có thông số Mainboard để xác minh đầy đủ.");
        if(ram>0&&rm==null)r.addWarning("Chưa có thông số RAM để xác minh đầy đủ.");
        if(vga>0&&vg==null)r.addWarning("Chưa có thông số VGA để xác minh đầy đủ.");
        if(psu>0&&pw==null)r.addWarning("Chưa có thông số PSU để xác minh đầy đủ.");
        if(pcCase>0&&cs==null)r.addWarning("Chưa có thông số Case để xác minh đầy đủ.");
        if(monitor>0&&mn==null)r.addWarning("Chưa có thông số màn hình để xác minh cổng kết nối.");
        if(c!=null&&m!=null&&n(c,"socket_id")>0&&n(m,"socket_id")>0&&n(c,"socket_id")!=n(m,"socket_id"))
            r.addError("Socket CPU không khớp với Mainboard.");
        if(c!=null&&m!=null){
            String gen=s(c,"generation"),supported=s(m,"supported_cpu_generations");
            if(gen==null||gen.isBlank()||supported==null||supported.isBlank()){
                r.addWarning("Thiếu thông tin thế hệ CPU hoặc danh sách thế hệ CPU được Mainboard hỗ trợ; chưa thể xác minh đầy đủ.");
            }else if(!containsToken(supported,gen)){
                r.addError("Mainboard không hỗ trợ thế hệ CPU "+gen+".");
            }
        }
        if(rm!=null&&m!=null){String ddr=s(rm,"ddr_type"),std=s(m,"ram_standard");if(ddr!=null&&std!=null&&!ddr.equalsIgnoreCase(std))r.addError("Chuẩn RAM "+ddr+" không khớp Mainboard "+std+".");
            int modules=Math.max(1,n(rm,"module_count"))*Math.max(1,parts.getOrDefault("ramQty",1));if(n(m,"ram_slots")>0&&modules>n(m,"ram_slots"))r.addError("Số thanh RAM vượt số khe Mainboard.");
            int capacity=n(rm,"capacity_gb")*Math.max(1,parts.getOrDefault("ramQty",1));if(n(m,"max_ram_capacity_gb")>0&&capacity>n(m,"max_ram_capacity_gb"))r.addError("Tổng dung lượng RAM vượt giới hạn Mainboard.");
            if(n(m,"max_ram_speed_mhz")>0&&n(rm,"bus_speed_mhz")>n(m,"max_ram_speed_mhz"))r.addWarning("RAM sẽ tự hạ xung theo giới hạn Mainboard.");}
        if(c!=null&&rm!=null){String supported=s(c,"supported_ram_type"),ddr=s(rm,"ddr_type");if(supported!=null&&ddr!=null&&!supported.toLowerCase(Locale.ROOT).contains(ddr.toLowerCase(Locale.ROOT)))r.addError("CPU không hỗ trợ chuẩn RAM "+ddr+".");}
        if(vg!=null&&cs!=null&&n(vg,"length_mm")>0&&n(cs,"max_vga_length_mm")>0&&n(vg,"length_mm")>n(cs,"max_vga_length_mm"))r.addError("VGA dài hơn giới hạn Case.");
        int maxCoolerHeight=cs==null?0:(n(cs,"max_cpu_cooler_height_mm")>0?n(cs,"max_cpu_cooler_height_mm"):n(cs,"max_cooler_height_mm"));
        String coolerType=cl==null?null:s(cl,"cooler_type");
        // Case CPU-clearance applies to tower/air coolers. AIO pump-block height is not the radiator clearance.
        if(cl!=null&&cs!=null&&"AIR".equalsIgnoreCase(coolerType)&&n(cl,"height_mm")>0&&maxCoolerHeight>0&&n(cl,"height_mm")>maxCoolerHeight)
            r.addError("Tản nhiệt khí cao hơn giới hạn Case ("+n(cl,"height_mm")+"mm / "+maxCoolerHeight+"mm).");
        // AIO radiator clearance is not the same measurement as tower-cooler height;
        // only compare radiator fit when a separately verified case/radiator profile is available.
        if(cl!=null&&c!=null){
            String sockets=s(cl,"supported_sockets");
            int socketId=n(c,"socket_id"),max=n(cl,"max_tdp_cooling_watts");
            String cpuSocket=socketName(socketId);
            if(sockets==null||sockets.isBlank()||cpuSocket==null){
                r.addWarning("Thiếu thông tin socket CPU hoặc socket hỗ trợ của tản nhiệt; chưa thể xác minh đầy đủ.");
            }else if(!containsDelimitedToken(sockets,cpuSocket)){
                r.addError("Tản nhiệt không hỗ trợ socket CPU "+cpuSocket+".");
            }
            if(max>0&&n(c,"tdp_watts")>max)r.addWarning("TDP CPU cao hơn mức tản nhiệt khuyến nghị.");
        }
        if(m!=null&&cs!=null){
            String ff=s(m,"form_factor"),allowed=s(cs,"supported_motherboards");
            if(ff!=null&&allowed!=null&&!caseSupportsFormFactor(allowed,ff)) r.addError("Form Factor Mainboard "+ff+" không được Case hỗ trợ (Case hỗ trợ: "+allowed+").");
        }
        if(pw!=null&&cs!=null){
            String psuForm=s(pw,"form_factor"),casePsu=s(cs,"supported_psu_form_factors");
            if(psuForm!=null&&casePsu!=null&&!containsDelimitedToken(casePsu,psuForm)) r.addError("Chuẩn nguồn "+psuForm+" không được Case hỗ trợ (Case hỗ trợ: "+casePsu+").");
        }
        if(vg!=null&&m!=null){
            String gpuPcie=s(vg,"pcie_interface"),boardPcie=s(m,"pcie_generation");
            int[] gv=parsePortVersion(gpuPcie), bv=parsePortVersion(boardPcie);
            if(gv!=null&&bv!=null&&(gv[0]!=bv[0]||gv[1]!=bv[1])) r.addWarning("Chuẩn PCIe VGA ("+gpuPcie+") khác Mainboard ("+boardPcie+"); thiết bị hoạt động theo chuẩn thấp hơn và có thể bị giới hạn băng thông.");
        }
        if(vg!=null&&pw!=null){
            String connectors=s(vg,"power_connectors");
            boolean needs16=connectors!=null&&(connectors.toLowerCase(Locale.ROOT).contains("16-pin")||connectors.toLowerCase(Locale.ROOT).contains("12vhpwr")||connectors.toLowerCase(Locale.ROOT).contains("12v-2x6"));
            int needs8=countConnectorGroups(connectors);
            if(needs16&&!bool(pw,"has_12vhpwr")) r.addError("PSU thiếu đầu cấp nguồn 16-pin 12VHPWR/12V-2x6 cho VGA.");
            if(!needs16&&needs8>n(pw,"pcie_connectors_count")) r.addError("PSU chỉ có "+n(pw,"pcie_connectors_count")+" đầu PCIe 8-pin, VGA cần "+needs8+" đầu.");
        }
        if(m!=null&&pw!=null){
            int epsRequired=countConnectorGroups(s(m,"cpu_power_connectors"));
            if(epsRequired>n(pw,"eps_connectors_count")) r.addError("PSU chỉ có "+n(pw,"eps_connectors_count")+" đầu EPS CPU, Mainboard yêu cầu "+epsRequired+" đầu.");
        }
        if(m!=null){
            int m2Count=0,sataCount=0;
            boolean nvmeSupported=m.has("supports_nvme")&&!m.get("supports_nvme").isJsonNull()
                    ? m.get("supports_nvme").getAsBoolean()
                    : (!m.has("nvme_supported")||m.get("nvme_supported").getAsBoolean());
            Set<Integer> checkedStorage=new HashSet<>();
            for(Map.Entry<String,Integer> entry:parts.entrySet()){
                String key=entry.getKey();
                if(!(key.matches("ssd\\d*")||key.matches("hdd\\d*")))continue;
                Integer storageId=entry.getValue();
                if(storageId==null||storageId<=0||!checkedStorage.add(storageId))continue;
                JsonObject storage=find("spec_storage",storageId);
                if(storage==null){r.addWarning("Thiếu thông số ổ lưu trữ ID "+storageId+"; chưa thể xác minh chuẩn kết nối.");continue;}
                String iface=s(storage,"interface"),form=s(storage,"form_factor");
                String upperIface=iface==null?"":iface.toUpperCase(Locale.ROOT);
                String upperForm=form==null?"":form.toUpperCase(Locale.ROOT);
                int quantity=Math.max(1,parts.getOrDefault(key+"Qty",1));
                boolean m2=upperForm.contains("M.2")||upperIface.contains("NVME");
                if(m2)m2Count+=quantity;
                else if(upperIface.contains("SATA"))sataCount+=quantity;
                if(upperIface.contains("NVME")&&!nvmeSupported)
                    r.addError("Mainboard không hỗ trợ ổ lưu trữ NVMe đã chọn: "+s(storage,"storage_type")+".");
            }
            if(n(m,"m2_slots_count")>0&&m2Count>n(m,"m2_slots_count"))
                r.addError("Số khe M.2 cần dùng vượt quá số khe của Mainboard ("+m2Count+"/"+n(m,"m2_slots_count")+").");
            if(n(m,"sata_ports_count")>0&&sataCount>n(m,"sata_ports_count"))
                r.addError("Số ổ SATA cần dùng vượt quá số cổng SATA của Mainboard ("+sataCount+"/"+n(m,"sata_ports_count")+").");
        }
        validateDisplayOutputs(r,vg,mn);
        int systemWatt=Math.max(0,c==null?0:n(c,"tdp_watts"))+Math.max(0,vg==null?0:n(vg,"tgp_watts"))+100;
        int recommended=(int)Math.ceil(systemWatt*1.25);r.setPowerEstimate(systemWatt,recommended);
        if(pw!=null&&n(pw,"wattage")>0&&n(pw,"wattage")<recommended)r.addError("Công suất PSU thấp hơn mức khuyến nghị khoảng "+recommended+"W.");
        applyConfiguredRules(r,parts);
        if(logConflicts&&!r.getErrors().isEmpty())saveConflictLog(userId,buildId,cpu,main,vga,psu,pcCase,String.join(" | ",r.getErrors()));
        return r;
    }
    private void validateDisplayOutputs(CompatibilityResult result,JsonObject vga,JsonObject monitor){
        if(vga==null||monitor==null)return;
        boolean hdmi=n(vga,"hdmi_ports")>0&&n(monitor,"hdmi_ports")>0;
        boolean dp=n(vga,"displayport_ports")>0&&n(monitor,"displayport_ports")>0;
        boolean dvi=n(vga,"dvi_ports")>0&&n(monitor,"dvi_ports")>0;
        boolean vgaPort=n(vga,"vga_ports")>0&&n(monitor,"vga_ports")>0;
        if(!hdmi&&!dp&&!dvi&&!vgaPort){result.addError("VGA và màn hình không có cổng xuất hình chung (HDMI/DisplayPort/DVI/VGA).");return;}
        if(hdmi)comparePortVersion(result,"HDMI",s(vga,"hdmi_version"),s(monitor,"hdmi_version"));
        if(dp)comparePortVersion(result,"DisplayPort",s(vga,"displayport_version"),s(monitor,"displayport_version"));
    }
    private void comparePortVersion(CompatibilityResult result,String port,String gpuVersion,String monitorVersion){
        if(gpuVersion==null||gpuVersion.isBlank()||monitorVersion==null||monitorVersion.isBlank()){
            result.addWarning("Thiếu phiên bản "+port+" của VGA hoặc màn hình; chưa thể đối chiếu đầy đủ.");return;
        }
        int[] gpu=parsePortVersion(gpuVersion),display=parsePortVersion(monitorVersion);
        if(gpu==null||display==null){result.addWarning("Không đọc được phiên bản "+port+" để đối chiếu ("+gpuVersion+" / "+monitorVersion+").");return;}
        if(gpu[0]<display[0]||(gpu[0]==display[0]&&gpu[1]<display[1]))
            result.addWarning("Chuẩn "+port+" của VGA ("+gpuVersion+") thấp hơn chuẩn màn hình ("+monitorVersion+"); kết nối có thể bị giới hạn theo chuẩn thấp hơn.");
    }
    private int[] parsePortVersion(String raw){
        if(raw==null)return null;
        java.util.regex.Matcher m=java.util.regex.Pattern.compile("(\\d+)\\s*\\.\\s*(\\d+)").matcher(raw);
        if(!m.find())return null;
        try{return new int[]{Integer.parseInt(m.group(1)),Integer.parseInt(m.group(2))};}catch(Exception e){return null;}
    }
    private boolean bool(JsonObject o,String key){try{return o!=null&&o.has(key)&&!o.get(key).isJsonNull()&&o.get(key).getAsBoolean();}catch(Exception e){return false;}}
    private int countConnectorGroups(String raw){
        if(raw==null||raw.isBlank())return 0;
        java.util.regex.Matcher mult=java.util.regex.Pattern.compile("([1-9])\\s*x\\s*(?:8|4)\\s*[- ]?pin",java.util.regex.Pattern.CASE_INSENSITIVE).matcher(raw);
        if(mult.find())try{return Integer.parseInt(mult.group(1));}catch(Exception ignored){}
        java.util.regex.Matcher pair=java.util.regex.Pattern.compile("(8|4)\\s*\\+\\s*(8|4)").matcher(raw);
        if(pair.find())return 2;
        java.util.regex.Matcher one=java.util.regex.Pattern.compile("(?:^|[^0-9])(?:8|4)\\s*[- ]?pin",java.util.regex.Pattern.CASE_INSENSITIVE).matcher(raw);
        int count=0;while(one.find())count++;return count;
    }
    private boolean caseSupportsFormFactor(String supported,String form){
        if(supported==null||form==null)return true;
        String ff=form.trim().toUpperCase(Locale.ROOT);
        boolean atx=false,matx=false,itx=false;
        for(String token:supported.toUpperCase(Locale.ROOT).split("[,;/\\\\s]+")){
            if(token.equals("ATX")||token.equals("E-ATX"))atx=true;
            else if(token.equals("M-ATX")||token.equals("MATX"))matx=true;
            else if(token.equals("ITX")||token.equals("MINI-ITX"))itx=true;
        }
        if(atx)return true;
        if(matx&&(ff.equals("M-ATX")||ff.equals("MATX")||ff.equals("ITX")||ff.equals("MINI-ITX")))return true;
        return itx&&(ff.equals("ITX")||ff.equals("MINI-ITX"));
    }    private boolean containsToken(String values,String token){return values.toLowerCase(Locale.ROOT).contains(token.toLowerCase(Locale.ROOT));}
    private boolean containsDelimitedToken(String values,String token){
        if(values==null||token==null)return false;
        for(String item:values.split("[,;/]")){
            if(item.trim().equalsIgnoreCase(token.trim()))return true;
        }
        return false;
    }
    private String socketName(int socketId){
        if(socketId<=0)return null;
        try{
            for(JsonElement element:JsonTableAccess.rows("socket_types")){
                if(!element.isJsonObject())continue;
                JsonObject socket=element.getAsJsonObject();
                if(n(socket,"socket_id")==socketId)return s(socket,"socket_name");
            }
        }catch(Exception ignored){}
        return null;
    }
    private void saveConflictLog(Integer uid,Integer buildId,int cpu,int main,int vga,int psu,int pcCase,String reason){
        try{JsonObject o=new JsonObject();put(o,"user_id",uid);put(o,"build_id",buildId);put(o,"cpu_id",cpu);put(o,"mainboard_id",main);put(o,"vga_id",vga);put(o,"psu_id",psu);put(o,"case_id",pcCase);
            o.addProperty("conflict_reason",reason);o.addProperty("created_at",java.time.Instant.now().toString());o.addProperty("status","ACTIVE");JsonTableAccess.insert("compatibility_conflict_logs","log_id",o,"Save compatibility conflict");}
        catch(Exception e){e.printStackTrace();}
    }
    private void put(JsonObject o,String k,Integer v){if(v==null||v<=0)o.add(k,com.google.gson.JsonNull.INSTANCE);else o.addProperty(k,v);}
    boolean matchFormFactor(String mbForm,String caseSupported){if(mbForm==null||caseSupported==null)return true;for(String t:caseSupported.toUpperCase(Locale.ROOT).split("[,;/\\s]+"))if(t.equals(mbForm.trim().toUpperCase(Locale.ROOT)))return true;return false;}
}
