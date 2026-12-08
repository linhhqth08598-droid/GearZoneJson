package khanhnb08894.dao;

import com.google.gson.JsonObject;
import java.util.Map;
import java.util.HashMap;
import fourSome.model.SpecStorage;
import fourSome.util.JsonTableAccess;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class SpecStorageDAO {

    public List<SpecStorage> getAll() {
        try {
            return JsonTableAccess.list("spec_storage",SpecStorage.class);
        } catch (Exception ex) {
            System.err.println("[SpecStorageDAO.getAll] " + ex.getMessage());
            return new ArrayList<>();
        }
    }
    public boolean insert(int partId,String storageType,int capacityGb){String st=storageType!=null&&storageType.toUpperCase().contains("HDD")?"HDD":"SSD";String iface=storageType!=null&&!storageType.trim().isEmpty()?storageType.trim():("HDD".equals(st)?"SATA III":"NVMe PCIe");return insert(partId,st,"HDD".equals(st)?"3.5 inch":"M.2 2280",iface,capacityGb,null,null);}
    public boolean insert(int partId,String storageType,String formFactor,String iface,int capacityGb,Integer readSpeed,Integer writeSpeed){try{String st=storageType!=null&&storageType.toUpperCase().contains("HDD")?"HDD":"SSD";JsonObject r=new JsonObject();r.addProperty("part_id",partId);r.addProperty("storage_type",st);r.addProperty("form_factor",formFactor==null||formFactor.trim().isEmpty()?("HDD".equals(st)?"3.5 inch":"M.2 2280"):formFactor.trim());r.addProperty("interface",iface==null||iface.trim().isEmpty()?("HDD".equals(st)?"SATA III":"NVMe PCIe"):iface.trim());r.addProperty("capacity_gb",capacityGb);if(readSpeed!=null)r.addProperty("read_speed_mbps",readSpeed);if(writeSpeed!=null)r.addProperty("write_speed_mbps",writeSpeed);r.addProperty("status","ACTIVE");return JsonTableAccess.insert("spec_storage","part_id",r,"Insert storage spec");}catch(Exception e){return false;}}
    public boolean update(int partId,String storageType,String formFactor,String iface,int capacityGb,Integer readSpeed,Integer writeSpeed){try{String st=storageType!=null&&storageType.toUpperCase().contains("HDD")?"HDD":"SSD";Map<String,Object> v=new HashMap<>();v.put("storage_type",st);v.put("form_factor",formFactor==null||formFactor.trim().isEmpty()?("HDD".equals(st)?"3.5 inch":"M.2 2280"):formFactor.trim());v.put("interface",iface==null||iface.trim().isEmpty()?("HDD".equals(st)?"SATA III":"NVMe PCIe"):iface.trim());v.put("capacity_gb",capacityGb);v.put("read_speed_mbps",readSpeed);v.put("write_speed_mbps",writeSpeed);return JsonTableAccess.set("spec_storage","part_id",partId,v,"Update storage spec");}catch(Exception e){return false;}}
}