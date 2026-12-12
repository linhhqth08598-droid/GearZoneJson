package dungntth08581.dao;

import com.google.gson.*;
import fourSome.model.WarrantyClaimLogs;
import fourSome.util.JsonTableAccess;
import java.time.*;
import java.util.*;

public class WarrantyClaimLogsDAO {
    public List<WarrantyClaimLogs> getAll() {
        try { return JsonTableAccess.listOrdered("warranty_claim_logs", WarrantyClaimLogs.class, "created_at", true); }
        catch (Exception e) { return new ArrayList<>(); }
    }
    public List<HashMap<String,Object>> findByClaimIdWithUser(int claimId) {
        List<HashMap<String,Object>> out=new ArrayList<>();
        try {
            Map<Integer,String> users=new HashMap<>();
            for(JsonElement e:JsonTableAccess.rows("users")) {
                JsonObject u=e.getAsJsonObject();
                users.put(u.get("user_id").getAsInt(), str(u,"full_name"));
            }
            for(JsonElement e:JsonTableAccess.rows("warranty_claim_logs")) {
                JsonObject o=e.getAsJsonObject();
                if(o.get("claim_id").getAsInt()!=claimId) continue;
                HashMap<String,Object> r=new HashMap<>();
                r.put("logId",o.get("log_id").getAsInt()); r.put("claimId",claimId);
                r.put("status",str(o,"status")); r.put("note",str(o,"note"));
                Integer uid=o.has("updated_by")&&!o.get("updated_by").isJsonNull()?o.get("updated_by").getAsInt():null;
                r.put("updatedBy",uid); r.put("updaterName",uid==null?null:users.get(uid)); r.put("createdAt",date(o,"created_at")); out.add(r);
            }
            out.sort((a,b)->{Date x=(Date)a.get("createdAt"),y=(Date)b.get("createdAt");if(x==null)return 1;if(y==null)return -1;return x.compareTo(y);});
        } catch(Exception ignored) {}
        return out;
    }
    public int insert(WarrantyClaimLogs l) {
        try {
            JsonArray a=JsonTableAccess.rows("warranty_claim_logs"); JsonObject o=new JsonObject();
            int id=JsonTableAccess.nextId(a,"log_id"); o.addProperty("log_id",id); o.addProperty("claim_id",l.getClaimId());
            o.addProperty("status",l.getStatus()); o.addProperty("note",l.getNote());
            if(l.getUpdatedBy()==null)o.add("updated_by",JsonNull.INSTANCE);else o.addProperty("updated_by",l.getUpdatedBy());
            o.addProperty("created_at",l.getCreatedAt()==null?Instant.now().toString():l.getCreatedAt().toInstant().toString());
            return JsonTableAccess.insert("warranty_claim_logs","log_id",o,"Insert warranty claim log")?id:-1;
        } catch(Exception e) { return -1; }
    }
    private String str(JsonObject o,String k){return o.has(k)&&!o.get(k).isJsonNull()?o.get(k).getAsString():null;}
    private Date date(JsonObject o,String k) {
        try { if(!o.has(k)||o.get(k).isJsonNull())return null; String v=o.get(k).getAsString();
            try{return Date.from(Instant.parse(v));}catch(Exception x){return Date.from(LocalDateTime.parse(v.replace(" ","T")).atZone(ZoneId.systemDefault()).toInstant());}
        } catch(Exception e){return null;}
    }
}