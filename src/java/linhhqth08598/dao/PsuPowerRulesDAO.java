package linhhqth08598.dao;
import com.google.gson.JsonObject;
import fourSome.model.PsuPowerRules;
import fourSome.util.JsonTableAccess;
import java.util.*;
public class PsuPowerRulesDAO {
 public List<PsuPowerRules> getAll(){try{List<PsuPowerRules> r=JsonTableAccess.list("psu_power_rules",PsuPowerRules.class);r.sort(Comparator.comparingInt(PsuPowerRules::getMinSystemWattage));return r;}catch(Exception e){return new ArrayList<>();}}
 public boolean insert(int watt,double headroom,String description){try{JsonObject r=new JsonObject();r.addProperty("min_system_wattage",watt);r.addProperty("recommended_psu_headroom_percent",headroom);r.addProperty("description",description);r.addProperty("status","ACTIVE");return JsonTableAccess.insert("psu_power_rules","rule_id",r,"Insert PSU power rule");}catch(Exception e){return false;}}
 public boolean update(int id,int watt,double headroom,String description){try{Map<String,Object> v=new HashMap<>();v.put("min_system_wattage",watt);v.put("recommended_psu_headroom_percent",headroom);v.put("description",description);return JsonTableAccess.set("psu_power_rules","rule_id",id,v,"Update PSU power rule");}catch(Exception e){return false;}}
 public boolean setStatus(int id,String status){try{return JsonTableAccess.set("psu_power_rules","rule_id",id,Map.of("status",status),"Change PSU power rule status");}catch(Exception e){return false;}}
}