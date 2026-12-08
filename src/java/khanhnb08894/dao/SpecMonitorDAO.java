package khanhnb08894.dao;

import fourSome.model.SpecMonitor;
import fourSome.util.JsonTableAccess;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class SpecMonitorDAO {
    public List<SpecMonitor> getAll() {
        try { return JsonTableAccess.list("spec_monitor", SpecMonitor.class); }
        catch (Exception ex) { System.err.println("[SpecMonitorDAO.getAll] " + ex.getMessage()); return new ArrayList<>(); }
    }
    public boolean insert(int partId,String screenSize,String resolution,int refreshRate,String panelType) {
        return insert(partId,screenSize,resolution,refreshRate,panelType,null,null,1,1);
    }
    public boolean insert(int partId,String screenSize,String resolution,int refreshRate,String panelType,Double responseTimeMs,String adaptiveSync,int hdmiPorts,int displayportPorts) {
        return insertFull(partId,screenSize,resolution,refreshRate,panelType,responseTimeMs,adaptiveSync,hdmiPorts,displayportPorts,null,null);
    }
    public boolean update(int partId,String screenSize,String resolution,int refreshRate,String panelType,Double responseTimeMs,String adaptiveSync,int hdmiPorts,int displayportPorts) {
        return updateFull(partId,screenSize,resolution,refreshRate,panelType,responseTimeMs,adaptiveSync,hdmiPorts,displayportPorts,null,null);
    }
    public boolean insertFull(int partId,String screenSize,String resolution,int refreshRate,String panelType,Double responseTimeMs,String adaptiveSync,int hdmiPorts,int displayportPorts,String hdmiVersion,String displayportVersion) {
        try {
            JsonObject r = new JsonObject(); r.addProperty("part_id",partId); r.addProperty("screen_size_inch",parseScreenSizeInch(screenSize));
            r.addProperty("resolution",clean(resolution,"1920x1080")); r.addProperty("refresh_rate_hz",refreshRate>0?refreshRate:60);
            r.addProperty("panel_type",clean(panelType,"IPS")); number(r,"response_time_ms",responseTimeMs);
            string(r,"adaptive_sync",adaptiveSync); r.addProperty("hdmi_ports",Math.max(0,hdmiPorts));
            r.addProperty("displayport_ports",Math.max(0,displayportPorts)); string(r,"hdmi_version",hdmiVersion);
            string(r,"displayport_version",displayportVersion); r.addProperty("status","ACTIVE");
            return JsonTableAccess.insert("spec_monitor","part_id",r,"Add monitor specification");
        } catch(Exception ex) { ex.printStackTrace(); return false; }
    }
    public boolean updateFull(int partId,String screenSize,String resolution,int refreshRate,String panelType,Double responseTimeMs,String adaptiveSync,int hdmiPorts,int displayportPorts,String hdmiVersion,String displayportVersion) {
        try {
            return JsonTableAccess.set("spec_monitor","part_id",partId,Map.ofEntries(
                Map.entry("screen_size_inch",parseScreenSizeInch(screenSize)),Map.entry("resolution",clean(resolution,"1920x1080")),
                Map.entry("refresh_rate_hz",refreshRate>0?refreshRate:60),Map.entry("panel_type",clean(panelType,"IPS")),
                Map.entry("response_time_ms",responseTimeMs==null?0.0:responseTimeMs),Map.entry("adaptive_sync",safe(adaptiveSync)),
                Map.entry("hdmi_ports",Math.max(0,hdmiPorts)),Map.entry("displayport_ports",Math.max(0,displayportPorts)),
                Map.entry("hdmi_version",safe(hdmiVersion)),Map.entry("displayport_version",safe(displayportVersion))),"Update monitor specification");
        } catch(Exception ex) { ex.printStackTrace(); return false; }
    }
    private static double parseScreenSizeInch(String raw) { if(raw==null||raw.trim().isEmpty())return 24.0; try { double v=Double.parseDouble(raw.replaceAll("[^0-9.]","")); return v>0?v:24.0; } catch(Exception e){return 24.0;} }
    private static String clean(String s,String d){return s==null||s.trim().isEmpty()?d:s.trim();}
    private static String safe(String s){return s==null?"":s.trim();}
    private static void string(JsonObject o,String k,String v){if(v==null||v.trim().isEmpty())o.add(k,null);else o.addProperty(k,v.trim());}
    private static void number(JsonObject o,String k,Number v){if(v==null)o.add(k,null);else o.addProperty(k,v);}
}