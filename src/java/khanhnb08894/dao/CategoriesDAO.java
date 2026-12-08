package khanhnb08894.dao;
import com.google.gson.JsonObject;
import fourSome.model.Categories;
import fourSome.util.JsonTableAccess;
import java.util.*;
public class CategoriesDAO {
 public List<Categories> getAll(){try{return JsonTableAccess.list("categories",Categories.class);}catch(Exception e){return new ArrayList<>();}}
 public boolean insert(Categories c){try{JsonObject r=new JsonObject();r.addProperty("category_code",c.getCategoryCode());r.addProperty("category_name",c.getCategoryName());r.addProperty("description",c.getDescription());r.addProperty("is_required_in_build",Boolean.TRUE.equals(c.getIsRequiredInBuild()));r.addProperty("status","ACTIVE");return JsonTableAccess.insert("categories","category_id",r,"Insert category");}catch(Exception e){return false;}}
 public boolean update(Categories c){try{return JsonTableAccess.set("categories","category_id",c.getCategoryId(),new HashMap<String,Object>(){{put("category_code",c.getCategoryCode());put("category_name",c.getCategoryName());put("description",c.getDescription());put("is_required_in_build",Boolean.TRUE.equals(c.getIsRequiredInBuild()));put("status",c.getStatus());}},"Update category");}catch(Exception e){return false;}}
 public boolean softDelete(int id){try{return JsonTableAccess.set("categories","category_id",id,Map.of("status","INACTIVE"),"Deactivate category");}catch(Exception e){return false;}}
 public boolean checkCodeExist(String code,int excludeId){try{return JsonTableAccess.exists("categories","category_code",code,"category_id",excludeId);}catch(Exception e){return false;}}
}