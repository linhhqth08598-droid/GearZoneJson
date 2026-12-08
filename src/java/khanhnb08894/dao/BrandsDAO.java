package khanhnb08894.dao;
import com.google.gson.JsonObject;
import fourSome.model.Brands;
import fourSome.util.JsonTableAccess;
import java.util.*;
public class BrandsDAO {
 public List<Brands> getAll(){try{List<Brands> r=JsonTableAccess.list("brands",Brands.class);r.sort((a,b)->Integer.compare(b.getBrandId(),a.getBrandId()));return r;}catch(Exception e){return new ArrayList<>();}}
 public boolean insert(Brands b){try{JsonObject r=new JsonObject();r.addProperty("brand_name",b.getBrandName());r.addProperty("country",b.getCountry());r.addProperty("logo_url",b.getLogoUrl());r.addProperty("status","ACTIVE");return JsonTableAccess.insert("brands","brand_id",r,"Insert brand");}catch(Exception e){return false;}}
 public boolean update(Brands b){try{Map<String,Object> v=new HashMap<>();v.put("brand_name",b.getBrandName());v.put("country",b.getCountry());v.put("logo_url",b.getLogoUrl());v.put("status",b.getStatus());return JsonTableAccess.set("brands","brand_id",b.getBrandId(),v,"Update brand");}catch(Exception e){return false;}}
 public boolean softDelete(int id){try{return JsonTableAccess.set("brands","brand_id",id,Map.of("status","INACTIVE"),"Deactivate brand");}catch(Exception e){return false;}}
 public boolean checkNameExist(String name,int excludeId){try{return JsonTableAccess.exists("brands","brand_name",name,"brand_id",excludeId);}catch(Exception e){return false;}}
}