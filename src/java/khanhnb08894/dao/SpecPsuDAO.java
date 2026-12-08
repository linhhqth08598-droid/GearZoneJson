package khanhnb08894.dao;

import com.google.gson.JsonObject;
import java.util.Map;
import java.util.HashMap;
import fourSome.model.SpecPsu;
import fourSome.util.JsonTableAccess;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class SpecPsuDAO {

    public List<SpecPsu> getAll() {
        try {
            return JsonTableAccess.list("spec_psu",SpecPsu.class);
        } catch (Exception ex) {
            System.err.println("[SpecPsuDAO.getAll] " + ex.getMessage());
            return new ArrayList<>();
        }
    }
    public boolean insert(int partId,int wattage,String efficiencyRating,String modularType){return insert(partId,wattage,efficiencyRating,modularType,2,false,1,"ATX");}
    public boolean insert(int partId,int wattage,String efficiencyRating,String modularity,int pcieConnectorsCount,boolean has12vhpwr,int epsConnectorsCount,String formFactor){try{JsonObject r=new JsonObject();r.addProperty("part_id",partId);r.addProperty("wattage",wattage);r.addProperty("efficiency_rating",efficiencyRating==null||efficiencyRating.trim().isEmpty()?"80 Plus Bronze":efficiencyRating.trim());r.addProperty("modularity",modularity==null||modularity.trim().isEmpty()?"Non-Modular":modularity.trim());r.addProperty("pcie_connectors_count",Math.max(0,pcieConnectorsCount));r.addProperty("has_12vhpwr",has12vhpwr);r.addProperty("eps_connectors_count",Math.max(1,epsConnectorsCount));r.addProperty("form_factor",formFactor==null||formFactor.trim().isEmpty()?"ATX":formFactor.trim());r.addProperty("status","ACTIVE");return JsonTableAccess.insert("spec_psu","part_id",r,"Insert PSU spec");}catch(Exception e){return false;}}
    public boolean update(int partId,int wattage,String efficiencyRating,String modularity,int pcieConnectorsCount,boolean has12vhpwr,int epsConnectorsCount,String formFactor){try{Map<String,Object> v=new HashMap<>();v.put("wattage",wattage);v.put("efficiency_rating",efficiencyRating==null||efficiencyRating.trim().isEmpty()?"80 Plus Bronze":efficiencyRating.trim());v.put("modularity",modularity==null||modularity.trim().isEmpty()?"Non-Modular":modularity.trim());v.put("pcie_connectors_count",Math.max(0,pcieConnectorsCount));v.put("has_12vhpwr",has12vhpwr);v.put("eps_connectors_count",Math.max(1,epsConnectorsCount));v.put("form_factor",formFactor==null||formFactor.trim().isEmpty()?"ATX":formFactor.trim());return JsonTableAccess.set("spec_psu","part_id",partId,v,"Update PSU spec");}catch(Exception e){return false;}}
}