package linhhqth08598.dao;
import com.google.gson.JsonObject;
import fourSome.model.SocketTypes;
import fourSome.util.JsonTableAccess;
import java.util.*;
public class SocketTypesDAO {
 public List<SocketTypes> getAll(){try{List<SocketTypes> r=JsonTableAccess.list("socket_types",SocketTypes.class);r.sort((a,b)->Integer.compare(b.getSocketId(),a.getSocketId()));return r;}catch(Exception e){return new ArrayList<>();}}
 public boolean insert(SocketTypes s){try{JsonObject r=new JsonObject();r.addProperty("socket_name",s.getSocketName());r.addProperty("status","ACTIVE");return JsonTableAccess.insert("socket_types","socket_id",r,"Insert socket type");}catch(Exception e){return false;}}
 public boolean update(SocketTypes s){try{return JsonTableAccess.set("socket_types","socket_id",s.getSocketId(),Map.of("socket_name",s.getSocketName(),"status",s.getStatus()),"Update socket type");}catch(Exception e){return false;}}
 public boolean softDelete(int id){try{return JsonTableAccess.set("socket_types","socket_id",id,Map.of("status","INACTIVE"),"Deactivate socket type");}catch(Exception e){return false;}}
 public boolean checkNameExist(String name,int excludeId){try{return JsonTableAccess.exists("socket_types","socket_name",name,"socket_id",excludeId);}catch(Exception e){return false;}}
}