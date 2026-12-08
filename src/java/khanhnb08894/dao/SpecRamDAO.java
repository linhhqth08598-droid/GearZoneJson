package khanhnb08894.dao;

import com.google.gson.JsonObject;
import java.util.Map;
import java.util.HashMap;
import fourSome.model.SpecRam;
import fourSome.util.JsonTableAccess;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class SpecRamDAO {

    public List<SpecRam> getAll() {
        try {
            return JsonTableAccess.list("spec_ram",SpecRam.class);
        } catch (Exception ex) {
            System.err.println("[SpecRamDAO.getAll] " + ex.getMessage());
            return new ArrayList<>();
        }
    }
    public boolean insert(int partId,String ddrType,int capacityGb,int busSpeedMhz){return insert(partId,ddrType,capacityGb,busSpeedMhz,1,null);}
    public boolean insert(int partId,String ddrType,int capacityGb,int busSpeedMhz,int moduleCount,String casLatency){try{JsonObject r=new JsonObject();r.addProperty("part_id",partId);r.addProperty("ddr_type","DDR5".equalsIgnoreCase(ddrType)?"DDR5":"DDR4");r.addProperty("capacity_gb",capacityGb);r.addProperty("bus_speed_mhz",busSpeedMhz);r.addProperty("module_count",moduleCount>0?moduleCount:1);if(casLatency!=null&&!casLatency.trim().isEmpty())r.addProperty("cas_latency",casLatency.trim());r.addProperty("status","ACTIVE");return JsonTableAccess.insert("spec_ram","part_id",r,"Insert RAM spec");}catch(Exception e){return false;}}
    public boolean update(int partId,String ddrType,int capacityGb,int busSpeedMhz,int moduleCount,String casLatency){try{Map<String,Object> v=new HashMap<>();v.put("ddr_type","DDR5".equalsIgnoreCase(ddrType)?"DDR5":"DDR4");v.put("capacity_gb",capacityGb);v.put("bus_speed_mhz",busSpeedMhz);v.put("module_count",moduleCount>0?moduleCount:1);v.put("cas_latency",casLatency==null||casLatency.trim().isEmpty()?null:casLatency.trim());return JsonTableAccess.set("spec_ram","part_id",partId,v,"Update RAM spec");}catch(Exception e){return false;}}
}