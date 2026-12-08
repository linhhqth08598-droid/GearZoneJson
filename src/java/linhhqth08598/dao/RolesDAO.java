package linhhqth08598.dao;
import fourSome.model.Roles;
import fourSome.util.JsonTableAccess;
import java.util.*;
public class RolesDAO {
 public List<Roles> getAll(){try{List<Roles> r=JsonTableAccess.listActive("roles",Roles.class);r.sort(Comparator.comparingInt(Roles::getRoleId));return r;}catch(Exception e){return new ArrayList<>();}}
 public Roles findByCode(String code){try{for(Roles r:getAll())if(code!=null&&code.equalsIgnoreCase(r.getRoleCode()))return r;}catch(Exception ignored){}return null;}
 public Roles findById(int id){try{for(Roles r:getAll())if(r.getRoleId()==id)return r;}catch(Exception ignored){}return null;}
}