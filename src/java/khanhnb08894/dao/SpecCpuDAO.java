package khanhnb08894.dao;

import com.google.gson.JsonObject;
import java.util.Map;
import java.util.HashMap;
import fourSome.model.SpecCpu;
import fourSome.util.JsonTableAccess;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class SpecCpuDAO {

    public List<SpecCpu> getAll() {
        try {
            return JsonTableAccess.list("spec_cpu",SpecCpu.class);
        } catch (Exception ex) {
            System.err.println("[SpecCpuDAO.getAll] " + ex.getMessage());
            return new ArrayList<>();
        }
    }
    public boolean insert(int partId,int socketId,int cores,int threads,double baseClock,double boostClock,int tdp){return insert(partId,socketId,cores,threads,baseClock,boostClock,tdp,"DDR4");}
    public boolean insert(int partId,int socketId,int cores,int threads,double baseClock,double boostClock,int tdp,String supportedRamType){
        try{JsonObject r=new JsonObject();r.addProperty("part_id",partId);r.addProperty("socket_id",socketId);r.addProperty("cores",cores);r.addProperty("threads",threads);r.addProperty("base_clock_ghz",baseClock);r.addProperty("boost_clock_ghz",boostClock);r.addProperty("tdp_watts",tdp);r.addProperty("has_integrated_gpu",false);r.addProperty("supported_ram_type",normalizeRam(supportedRamType));r.addProperty("status","ACTIVE");return JsonTableAccess.insert("spec_cpu","part_id",r,"Insert CPU spec");}
        catch(Exception e){System.err.println("[SpecCpuDAO.insert] "+e.getMessage());return false;}
    }
    public boolean update(int partId,int socketId,int cores,int threads,double baseClock,double boostClock,int tdp){return update(partId,socketId,cores,threads,baseClock,boostClock,tdp,"DDR4");}
    public boolean update(int partId,int socketId,int cores,int threads,double baseClock,double boostClock,int tdp,String supportedRamType){
        try{Map<String,Object> v=new HashMap<>();v.put("socket_id",socketId);v.put("cores",cores);v.put("threads",threads);v.put("base_clock_ghz",baseClock);v.put("boost_clock_ghz",boostClock);v.put("tdp_watts",tdp);v.put("supported_ram_type",normalizeRam(supportedRamType));return JsonTableAccess.set("spec_cpu","part_id",partId,v,"Update CPU spec");}
        catch(Exception e){System.err.println("[SpecCpuDAO.update] "+e.getMessage());return false;}
    }
    private static String normalizeRam(String value){return "DDR5".equalsIgnoreCase(value)?"DDR5":"DDR4";}
}