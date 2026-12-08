package linhhqth08598.dao;
import com.google.gson.JsonObject;
import fourSome.model.UsageProfiles;
import fourSome.util.JsonTableAccess;
import java.util.*;
public class UsageProfilesDAO {
 public List<UsageProfiles> getAll(){try{return JsonTableAccess.list("usage_profiles",UsageProfiles.class);}catch(Exception e){return new ArrayList<>();}}
 public boolean insert(String name,String games,String resolution,String fps){try{JsonObject r=new JsonObject();r.addProperty("profile_name",name);r.addProperty("target_game_list",games);r.addProperty("target_resolution",resolution);r.addProperty("target_fps",fps);r.addProperty("status","ACTIVE");return JsonTableAccess.insert("usage_profiles","profile_id",r,"Insert usage profile");}catch(Exception e){return false;}}
 public boolean update(int id,String name,String games,String resolution,String fps){try{Map<String,Object> v=new HashMap<>();v.put("profile_name",name);v.put("target_game_list",games);v.put("target_resolution",resolution);v.put("target_fps",fps);return JsonTableAccess.set("usage_profiles","profile_id",id,v,"Update usage profile");}catch(Exception e){return false;}}
 public boolean setStatus(int id,String status){try{return JsonTableAccess.set("usage_profiles","profile_id",id,Map.of("status",status),"Change usage profile status");}catch(Exception e){return false;}}
}