package linhhqth08598.dao;
import com.google.gson.JsonObject;
import fourSome.model.CompatibilityRules;
import fourSome.util.JsonTableAccess;
import java.util.*;
public class CompatibilityRulesDAO {
 public List<CompatibilityRules> getAll(){try{List<CompatibilityRules> r=JsonTableAccess.list("compatibility_rules",CompatibilityRules.class);r.sort((a,b)->Integer.compare(b.getRuleId(),a.getRuleId()));return r;}catch(Exception e){return new ArrayList<>();}}
 public boolean insert(CompatibilityRules x){try{JsonObject r=new JsonObject();r.addProperty("rule_name",x.getRuleName());r.addProperty("primary_category_id",x.getPrimaryCategoryId());r.addProperty("target_category_id",x.getTargetCategoryId());r.addProperty("check_type",x.getCheckType());r.addProperty("error_message",x.getErrorMessage());r.addProperty("severity",x.getSeverity());r.addProperty("matrix_json",x.getMatrixJson());r.addProperty("rule_type",x.getRuleType());r.addProperty("status","ACTIVE");return JsonTableAccess.insert("compatibility_rules","rule_id",r,"Insert compatibility rule");}catch(Exception e){return false;}}
 public boolean update(CompatibilityRules x){try{Map<String,Object> v=new HashMap<>();v.put("rule_name",x.getRuleName());v.put("primary_category_id",x.getPrimaryCategoryId());v.put("target_category_id",x.getTargetCategoryId());v.put("check_type",x.getCheckType());v.put("error_message",x.getErrorMessage());v.put("severity",x.getSeverity());v.put("matrix_json",x.getMatrixJson());v.put("rule_type",x.getRuleType());return JsonTableAccess.set("compatibility_rules","rule_id",x.getRuleId(),v,"Update compatibility rule");}catch(Exception e){return false;}}
 public boolean setStatus(int id,String status){try{return JsonTableAccess.set("compatibility_rules","rule_id",id,Map.of("status",status),"Change compatibility rule status");}catch(Exception e){return false;}}
 public boolean softDelete(int id){return setStatus(id,"INACTIVE");}
}