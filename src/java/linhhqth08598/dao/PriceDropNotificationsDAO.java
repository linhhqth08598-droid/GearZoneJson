package linhhqth08598.dao;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import fourSome.model.PriceDropNotifications;
import fourSome.util.JsonTableAccess;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

public class PriceDropNotificationsDAO {
    private static JsonObject find(JsonArray rows, String key, int value) {
        for (JsonElement e : rows) if (e.isJsonObject()) {
            JsonObject o=e.getAsJsonObject();
            if (o.has(key) && !o.get(key).isJsonNull() && o.get(key).getAsInt()==value) return o;
        }
        return null;
    }
    private static double currentPrice(JsonObject part) {
        if (part==null) return -1;
        double sale=part.has("sale_price")&&!part.get("sale_price").isJsonNull()?part.get("sale_price").getAsDouble():0;
        return sale!=0?sale:(part.has("base_price")&&!part.get("base_price").isJsonNull()?part.get("base_price").getAsDouble():-1);
    }
    private static String imageFor(JsonArray media,int partId) {
        for(JsonElement e:media) if(e.isJsonObject()) {
            JsonObject m=e.getAsJsonObject();
            if(m.has("part_id")&&m.get("part_id").getAsInt()==partId
                    && m.has("is_primary")&&m.get("is_primary").getAsBoolean()
                    && (!m.has("status")||"ACTIVE".equalsIgnoreCase(m.get("status").getAsString())))
                return m.has("media_url")&&!m.get("media_url").isJsonNull()?m.get("media_url").getAsString():null;
        }
        return null;
    }
    public List<PriceDropNotifications> getByUserId(int userId) {
        List<PriceDropNotifications> out=new ArrayList<>();
        try {
            JsonArray notes=JsonTableAccess.rows("price_drop_notifications"), parts=JsonTableAccess.rows("parts"), media=JsonTableAccess.rows("part_media");
            for(JsonElement e:notes) if(e.isJsonObject()) {
                JsonObject n=e.getAsJsonObject();
                if(!n.has("user_id")||n.get("user_id").getAsInt()!=userId||!"ACTIVE".equalsIgnoreCase(n.get("status").getAsString())) continue;
                int pid=n.get("part_id").getAsInt(); JsonObject p=find(parts,"part_id",pid);
                if(p==null) continue;
                PriceDropNotifications x=new PriceDropNotifications();
                x.setNotificationId(n.get("notification_id").getAsInt()); x.setUserId(userId); x.setPartId(pid);
                x.setTargetPrice(n.get("target_price").getAsDouble()); x.setIsNotified(n.get("is_notified").getAsBoolean());
                x.setCreatedAt(JsonTableAccess.list("price_drop_notifications",PriceDropNotifications.class).stream()
                    .filter(v->v.getNotificationId()!=null&&v.getNotificationId().equals(x.getNotificationId())).findFirst().map(PriceDropNotifications::getCreatedAt).orElse(null));
                x.setStatus(n.get("status").getAsString()); x.setPartName(p.has("part_name")?p.get("part_name").getAsString():null);
                x.setCurrentPrice(currentPrice(p)); x.setImageUrl(imageFor(media,pid)); out.add(x);
            }
            out.sort((a,b)->{Date da=a.getCreatedAt(),db=b.getCreatedAt();return db==null?(da==null?0:1):da==null?-1:db.compareTo(da);});
        } catch(Exception ex){System.err.println("[PriceDropNotificationsDAO.getByUserId] "+ex.getMessage());}
        return out;
    }
    public double getCurrentPrice(int partId) {
        try { for(JsonElement e:JsonTableAccess.rows("parts")) if(e.isJsonObject()&&e.getAsJsonObject().get("part_id").getAsInt()==partId
                && "ACTIVE".equalsIgnoreCase(e.getAsJsonObject().get("status").getAsString())) return currentPrice(e.getAsJsonObject()); }
        catch(Exception ex){System.err.println("[PriceDropNotificationsDAO.getCurrentPrice] "+ex.getMessage());}
        return -1;
    }
    public boolean checkExist(int userId,int partId) {
        try { for(JsonElement e:JsonTableAccess.rows("price_drop_notifications")) if(e.isJsonObject()){
            JsonObject n=e.getAsJsonObject();
            if(n.get("user_id").getAsInt()==userId&&n.get("part_id").getAsInt()==partId&&"ACTIVE".equalsIgnoreCase(n.get("status").getAsString())) return true;
        }} catch(Exception ex){System.err.println("[PriceDropNotificationsDAO.checkExist] "+ex.getMessage());}
        return false;
    }
    public boolean insertOrUpdate(int userId,int partId,double targetPrice) {
        try {
            JsonArray rows=JsonTableAccess.rows("price_drop_notifications"); JsonObject found=null;
            for(JsonElement e:rows) if(e.isJsonObject()){JsonObject n=e.getAsJsonObject();
                if(n.get("user_id").getAsInt()==userId&&n.get("part_id").getAsInt()==partId&&"ACTIVE".equalsIgnoreCase(n.get("status").getAsString())){found=n;break;}}
            if(found!=null){found.addProperty("target_price",targetPrice);found.addProperty("is_notified",false);}
            else {JsonObject n=new JsonObject();n.addProperty("notification_id",JsonTableAccess.nextId(rows,"notification_id"));
                n.addProperty("user_id",userId);n.addProperty("part_id",partId);n.addProperty("target_price",targetPrice);
                n.addProperty("is_notified",false);n.addProperty("created_at",java.time.LocalDateTime.now().toString());n.addProperty("status","ACTIVE");rows.add(n);}
            JsonTableAccess.save("price_drop_notifications",rows,"Upsert price drop notification");return true;
        } catch(Exception ex){System.err.println("[PriceDropNotificationsDAO.insertOrUpdate] "+ex.getMessage());return false;}
    }
    public boolean delete(int notificationId,int userId) {
        try {JsonArray rows=JsonTableAccess.rows("price_drop_notifications");JsonObject n=find(rows,"notification_id",notificationId);
            if(n==null||n.get("user_id").getAsInt()!=userId)return false;n.addProperty("status","INACTIVE");
            JsonTableAccess.save("price_drop_notifications",rows,"Deactivate price drop notification");return true;
        }catch(Exception ex){System.err.println("[PriceDropNotificationsDAO.delete] "+ex.getMessage());return false;}
    }
    public boolean deleteByPartId(int userId,int partId) {
        try {JsonArray rows=JsonTableAccess.rows("price_drop_notifications");boolean changed=false;
            for(int i=rows.size()-1;i>=0;i--){JsonElement e=rows.get(i);if(e.isJsonObject()){
                JsonObject n=e.getAsJsonObject();if(n.get("user_id").getAsInt()==userId&&n.get("part_id").getAsInt()==partId){rows.remove(i);changed=true;}}}
            if(changed)JsonTableAccess.save("price_drop_notifications",rows,"Delete price drop notification by part");return changed;
        }catch(Exception ex){System.err.println("[PriceDropNotificationsDAO.deleteByPartId] "+ex.getMessage());return false;}
    }
}
