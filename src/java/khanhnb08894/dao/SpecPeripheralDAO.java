package khanhnb08894.dao;

import fourSome.model.SpecPeripheral;
import fourSome.util.JsonTableAccess;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class SpecPeripheralDAO {
    public List<SpecPeripheral> getAll() {
        try { return JsonTableAccess.list("spec_peripheral",SpecPeripheral.class); }
        catch(Exception ex){System.err.println("[SpecPeripheralDAO.getAll] "+ex.getMessage());return new ArrayList<>();}
    }
    public boolean insert(int partId,String gearType,String connectivity,String switchOrDpi){return insertFull(partId,gearType,connectivity,switchOrDpi,null,null,null,null);}
    public boolean update(int partId,String gearType,String connectivity,String switchOrDpi){return updateFull(partId,gearType,connectivity,switchOrDpi,null,null,null,null);}
    public boolean insertFull(int partId,String gearType,String connectivity,String switchOrDpi,String layout,Integer dpiMax,Integer pollingRateHz,Integer weightG){
        try{JsonObject r=new JsonObject();r.addProperty("part_id",partId);r.addProperty("peripheral_type",mapPeripheralType(gearType));r.addProperty("connection_type",mapConnectionType(connectivity));
            string(r,"switch_type",switchOrDpi);string(r,"layout",layout);number(r,"dpi_max",dpiMax);number(r,"polling_rate_hz",pollingRateHz);number(r,"weight_g",weightG);r.addProperty("status","ACTIVE");
            return JsonTableAccess.insert("spec_peripheral","part_id",r,"Add peripheral specification");
        }catch(Exception e){e.printStackTrace();return false;}
    }
    public boolean updateFull(int partId,String gearType,String connectivity,String switchOrDpi,String layout,Integer dpiMax,Integer pollingRateHz,Integer weightG){
        try{return JsonTableAccess.set("spec_peripheral","part_id",partId,Map.of("peripheral_type",mapPeripheralType(gearType),"connection_type",mapConnectionType(connectivity),
            "switch_type",switchOrDpi==null?"":switchOrDpi.trim(),"layout",layout==null?"":layout.trim(),"dpi_max",dpiMax==null?0:dpiMax,
            "polling_rate_hz",pollingRateHz==null?0:pollingRateHz,"weight_g",weightG==null?0:weightG),"Update peripheral specification");
        }catch(Exception e){e.printStackTrace();return false;}
    }
    private static String mapPeripheralType(String raw){if(raw==null)return "OTHER";String u=raw.trim().toUpperCase();if(u.contains("KEYBOARD")||u.contains("PHÍM"))return "KEYBOARD";if(u.contains("MOUSEPAD")||u.contains("PAD")||u.contains("LÓT"))return "MOUSEPAD";if(u.contains("MOUSE")||u.contains("CHUỘT"))return "MOUSE";if(u.contains("HEADSET")||u.contains("TAI NGHE"))return "HEADSET";return "OTHER";}
    private static String mapConnectionType(String raw){if(raw==null)return "WIRED";String u=raw.trim().toUpperCase();if(u.contains("BOTH")||(u.contains("WIRELESS")&&u.contains("WIRED"))||u.contains("MULTI")||u.contains("3 MODE"))return "BOTH";if(u.contains("WIRELESS")||u.contains("BLUETOOTH")||u.contains("2.4G")||u.contains("KHÔNG DÂY"))return "WIRELESS";return "WIRED";}
    private static void string(JsonObject o,String k,String v){if(v==null||v.trim().isEmpty())o.add(k,null);else o.addProperty(k,v.trim());}
    private static void number(JsonObject o,String k,Number v){if(v==null)o.add(k,null);else o.addProperty(k,v);}
}