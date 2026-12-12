package khanhnb08894.dao;

import com.google.gson.JsonObject;
import java.util.Map;
import java.util.HashMap;
import fourSome.model.SpecCase;
import fourSome.util.JsonTableAccess;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class SpecCaseDAO {

    public List<SpecCase> getAll() {
        try {
            return JsonTableAccess.list("spec_case",SpecCase.class);
        } catch (Exception ex) {
            System.err.println("[SpecCaseDAO.getAll] " + ex.getMessage());
            return new ArrayList<>();
        }
    }
    public boolean insert(int partId,String caseFormFactor){return insert(partId,caseFormFactor,320,160,null);}
    public boolean insert(int partId,String supportedMotherboards,int maxVgaLengthMm,int maxCpuCoolerHeightMm,String fanSupportInfo){try{JsonObject r=new JsonObject();r.addProperty("part_id",partId);r.addProperty("supported_motherboards",supportedMotherboards==null||supportedMotherboards.trim().isEmpty()?"ATX, mATX, Mini-ITX":supportedMotherboards.trim());r.addProperty("max_vga_length_mm",maxVgaLengthMm>0?maxVgaLengthMm:320);r.addProperty("max_cpu_cooler_height_mm",maxCpuCoolerHeightMm>0?maxCpuCoolerHeightMm:160);r.addProperty("max_cooler_height_mm",maxCpuCoolerHeightMm>0?maxCpuCoolerHeightMm:160);if(fanSupportInfo!=null&&!fanSupportInfo.trim().isEmpty())r.addProperty("fan_support_info",fanSupportInfo.trim());r.addProperty("status","ACTIVE");return JsonTableAccess.insert("spec_case","part_id",r,"Insert case spec");}catch(Exception e){return false;}}
    public boolean update(int partId,String supportedMotherboards,int maxVgaLengthMm,int maxCpuCoolerHeightMm,String fanSupportInfo){try{Map<String,Object> v=new HashMap<>();v.put("supported_motherboards",supportedMotherboards==null||supportedMotherboards.trim().isEmpty()?"ATX, mATX, Mini-ITX":supportedMotherboards.trim());v.put("max_vga_length_mm",maxVgaLengthMm>0?maxVgaLengthMm:320);v.put("max_cpu_cooler_height_mm",maxCpuCoolerHeightMm>0?maxCpuCoolerHeightMm:160);v.put("max_cooler_height_mm",maxCpuCoolerHeightMm>0?maxCpuCoolerHeightMm:160);v.put("fan_support_info",fanSupportInfo==null||fanSupportInfo.trim().isEmpty()?null:fanSupportInfo.trim());return JsonTableAccess.set("spec_case","part_id",partId,v,"Update case spec");}catch(Exception e){return false;}}
}