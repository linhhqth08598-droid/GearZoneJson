package dungntth08581.service;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import fourSome.util.JsonTableAccess;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Đọc/ghi system_settings bằng JSON và cache RAM. */
public class SettingsService {
    public static final String MAX_COD_AMOUNT="MAX_COD_AMOUNT", COD_OTP_MINUTES="COD_OTP_MINUTES",
            ONLINE_PAY_MINUTES="ONLINE_PAY_MINUTES", OTP_DEMO_MODE="OTP_DEMO_MODE";
    private static final long TTL_MS=15_000;
    private static final Map<String,String> CACHE=new ConcurrentHashMap<>();
    private static volatile long loadedAt=0;

    private static synchronized void reloadIfStale(){
        if(System.currentTimeMillis()-loadedAt<TTL_MS&&!CACHE.isEmpty())return;
        try{
            JsonArray rows=JsonTableAccess.rows("system_settings"); Map<String,String> fresh=new ConcurrentHashMap<>();
            for(JsonElement e:rows){if(!e.isJsonObject())continue;JsonObject o=e.getAsJsonObject();
                String k=str(o,"setting_key"),v=str(o,"setting_value");if(k!=null&&v!=null)fresh.put(k,v);}
            CACHE.clear();CACHE.putAll(fresh);loadedAt=System.currentTimeMillis();
        }catch(Exception e){System.err.println("[SettingsService.reload] "+e.getMessage());}
    }
    private static String str(JsonObject o,String k){return o.has(k)&&!o.get(k).isJsonNull()?o.get(k).getAsString():null;}
    public static String get(String key,String def){reloadIfStale();String v=CACHE.get(key);return v==null||v.trim().isEmpty()?def:v.trim();}
    public static long getLong(String key,long def){try{return Long.parseLong(get(key,String.valueOf(def)).replace(".","").replace(",",""));}catch(NumberFormatException e){return def;}}
    public static boolean getBool(String key,boolean def){return "true".equalsIgnoreCase(get(key,String.valueOf(def)));}
    public static long maxCodAmount(){return getLong(MAX_COD_AMOUNT,5_000_000L);}
    public static int codOtpMinutes(){return (int)Math.max(1,Math.min(60,getLong(COD_OTP_MINUTES,5)));}
    public static int onlinePayMinutes(){return (int)Math.max(1,Math.min(120,getLong(ONLINE_PAY_MINUTES,15)));}
    public static boolean otpDemoMode(){return getBool(OTP_DEMO_MODE,true);}
    public static List<String[]> listAll(){
        List<String[]> out=new ArrayList<>();try{for(JsonElement e:JsonTableAccess.rows("system_settings")){if(!e.isJsonObject())continue;JsonObject o=e.getAsJsonObject();out.add(new String[]{str(o,"setting_key"),str(o,"setting_value"),str(o,"description")==null?"":str(o,"description")});}out.sort((a,b)->String.valueOf(a[0]).compareToIgnoreCase(String.valueOf(b[0])));}catch(Exception e){System.err.println("[SettingsService.listAll] "+e.getMessage());}return out;
    }
    public static String set(String key,String value){
        if(key==null||key.trim().isEmpty()||value==null)return "Dữ liệu không hợp lệ!";key=key.trim();value=value.trim();
        switch(key){
            case MAX_COD_AMOUNT:try{long v=Long.parseLong(value.replace(".","").replace(",",""));if(v<0||v>10_000_000_000L)return "Ngưỡng COD phải từ 0 đến 10 tỷ đồng!";value=String.valueOf(v);}catch(NumberFormatException e){return "Ngưỡng COD phải là số nguyên (VNĐ)!";}break;
            case COD_OTP_MINUTES:case ONLINE_PAY_MINUTES:try{long v=Long.parseLong(value);if(v<1||v>120)return "Thời gian phải từ 1 đến 120 phút!";value=String.valueOf(v);}catch(NumberFormatException e){return "Thời gian phải là số nguyên (phút)!";}break;
            case OTP_DEMO_MODE:if(!"true".equalsIgnoreCase(value)&&!"false".equalsIgnoreCase(value))return "Chế độ OTP demo chỉ nhận true hoặc false!";value=value.toLowerCase();break;
            default:break;
        }
        try{JsonArray rows=JsonTableAccess.rows("system_settings");boolean found=false;for(JsonElement e:rows){if(!e.isJsonObject())continue;JsonObject o=e.getAsJsonObject();if(key.equals(str(o,"setting_key"))){o.addProperty("setting_value",value);found=true;break;}}
            if(!found)return "Không tìm thấy cấu hình này!";JsonTableAccess.save("system_settings",rows,"Update system setting");loadedAt=0;CACHE.clear();return null;
        }catch(Exception e){System.err.println("[SettingsService.set] "+e.getMessage());return "Không lưu được cấu hình, vui lòng thử lại!";}
    }
}