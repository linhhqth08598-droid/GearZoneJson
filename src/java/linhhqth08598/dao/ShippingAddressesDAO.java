package linhhqth08598.dao;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import fourSome.model.ShippingAddresses;
import fourSome.util.JsonTableAccess;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class ShippingAddressesDAO {
    private static final ThreadLocal<String> LAST_ERROR=new ThreadLocal<>();
    public static String getLastError(){return LAST_ERROR.get();}
    private List<ShippingAddresses> readAll() throws Exception {return JsonTableAccess.list("shipping_addresses",ShippingAddresses.class);}
    public List<ShippingAddresses> findByUserId(int userId) {
        List<ShippingAddresses> out=new ArrayList<>();
        try {for(ShippingAddresses a:readAll()) if(a.getUserId()!=null&&a.getUserId()==userId&&"ACTIVE".equalsIgnoreCase(a.getStatus()))out.add(a);
            out.sort(Comparator.comparing((ShippingAddresses a)->Boolean.TRUE.equals(a.getIsDefault())).reversed()
                .thenComparing(ShippingAddresses::getAddressId,Comparator.nullsLast(Comparator.reverseOrder())));
        }catch(Exception ex){System.err.println("[ShippingAddressesDAO.findByUserId] "+ex.getMessage());}
        return out;
    }
    public boolean insert(ShippingAddresses address){return save(address,false);}
    public boolean update(ShippingAddresses address){return save(address,true);}
    private boolean save(ShippingAddresses a,boolean update){
        LAST_ERROR.remove();
        try{
            JsonArray rows=JsonTableAccess.rows("shipping_addresses");
            JsonObject target=null;
            if(update){for(JsonElement e:rows)if(e.isJsonObject()){JsonObject o=e.getAsJsonObject();
                if(o.get("address_id").getAsInt()==a.getAddressId()&&o.get("user_id").getAsInt()==a.getUserId()
                    &&"ACTIVE".equalsIgnoreCase(o.get("status").getAsString())){target=o;break;}}
                if(target==null){LAST_ERROR.set("Không tìm thấy địa chỉ cần sửa hoặc địa chỉ không thuộc tài khoản này.");return false;}
            } else {target=new JsonObject();target.addProperty("address_id",JsonTableAccess.nextId(rows,"address_id"));rows.add(target);}
            if(Boolean.TRUE.equals(a.getIsDefault()))for(JsonElement e:rows)if(e.isJsonObject()){
                JsonObject o=e.getAsJsonObject();if(o.has("user_id")&&o.get("user_id").getAsInt()==a.getUserId())o.addProperty("is_default",false);}
            target.addProperty("user_id",a.getUserId());target.addProperty("recipient_name",a.getRecipientName());
            target.addProperty("phone",a.getPhone());target.addProperty("province",a.getProvince());target.addProperty("ward",a.getWard());
            target.addProperty("detailed_address",a.getDetailedAddress());if(a.getStreetName()!=null)target.addProperty("street_name",a.getStreetName());
            else target.add("street_name",null);target.addProperty("is_default",Boolean.TRUE.equals(a.getIsDefault()));
            if(!update)target.addProperty("status","ACTIVE");
            JsonTableAccess.save("shipping_addresses",rows,update?"Update shipping address":"Create shipping address");return true;
        }catch(Exception ex){LAST_ERROR.set(ex.getMessage());System.err.println("[ShippingAddressesDAO.save] "+ex.getMessage());return false;}
    }
    public boolean delete(int addressId,int userId){
        try{JsonArray rows=JsonTableAccess.rows("shipping_addresses");for(JsonElement e:rows)if(e.isJsonObject()){
            JsonObject o=e.getAsJsonObject();if(o.get("address_id").getAsInt()==addressId&&o.get("user_id").getAsInt()==userId){
                o.addProperty("status","INACTIVE");JsonTableAccess.save("shipping_addresses",rows,"Deactivate shipping address");return true;}}
        }catch(Exception ex){System.err.println("[ShippingAddressesDAO.delete] "+ex.getMessage());}return false;
    }
    public boolean setDefault(int addressId,int userId){
        try{JsonArray rows=JsonTableAccess.rows("shipping_addresses");JsonObject target=null;
            for(JsonElement e:rows)if(e.isJsonObject()){JsonObject o=e.getAsJsonObject();if(o.get("user_id").getAsInt()==userId)o.addProperty("is_default",false);
                if(o.get("address_id").getAsInt()==addressId&&o.get("user_id").getAsInt()==userId&&"ACTIVE".equalsIgnoreCase(o.get("status").getAsString()))target=o;}
            if(target==null)return false;target.addProperty("is_default",true);
            JsonTableAccess.save("shipping_addresses",rows,"Set default shipping address");return true;
        }catch(Exception ex){System.err.println("[ShippingAddressesDAO.setDefault] "+ex.getMessage());return false;}
    }
}
