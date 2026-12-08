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
    public boolean insert(int partId,int socketId,int cores,int threads,double baseClock,double boostClock,int tdp){try{JsonObject r=new JsonObject();r.addProperty("part_id",partId);r.addProperty("socket_id",socketId);r.addProperty("cores",cores);r.addProperty("threads",threads);r.addProperty("base_clock_ghz",baseClock);r.addProperty("boost_clock_ghz",boostClock);r.addProperty("tdp_watts",tdp);r.addProperty("has_integrated_gpu",false);r.addProperty("supported_ram_type","DDR4");r.addProperty("status","ACTIVE");return JsonTableAccess.insert("spec_cpu","part_id",r,"Insert CPU spec");}catch(Exception e){return false;}}
    public boolean update(int partId,int socketId,int cores,int threads,double baseClock,double boostClock,int tdp){try{Map<String,Object> v=new HashMap<>();v.put("socket_id",socketId);v.put("cores",cores);v.put("threads",threads);v.put("base_clock_ghz",baseClock);v.put("boost_clock_ghz",boostClock);v.put("tdp_watts",tdp);return JsonTableAccess.set("spec_cpu","part_id",partId,v,"Update CPU spec");}catch(Exception e){return false;}}
}