package linhhqth08598.dao;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import fourSome.model.SupportTicketMessages;
import fourSome.util.JsonTableAccess;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class SupportTicketMessagesDAO {
    public List<SupportTicketMessages> getAll(){
        try{return JsonTableAccess.listOrdered("support_ticket_messages",SupportTicketMessages.class,"created_at",false);}
        catch(Exception ex){System.err.println("[SupportTicketMessagesDAO.getAll] "+ex.getMessage());return new ArrayList<>();}
    }
    public List<SupportTicketMessages> getByTicketId(int ticketId){
        List<SupportTicketMessages> out=new ArrayList<>();for(SupportTicketMessages m:getAll())if(m.getTicketId()!=null&&m.getTicketId()==ticketId)out.add(m);
        out.sort(java.util.Comparator.comparing(SupportTicketMessages::getCreatedAt,java.util.Comparator.nullsLast(java.util.Comparator.naturalOrder()))
            .thenComparing(SupportTicketMessages::getMessageId,java.util.Comparator.nullsLast(java.util.Comparator.naturalOrder())));return out;
    }
    public Map<Integer,List<SupportTicketMessages>> getMessagesByTicketIds(List<Integer> ticketIds){
        Map<Integer,List<SupportTicketMessages>> map=new LinkedHashMap<>();if(ticketIds==null)return map;
        for(Integer id:ticketIds)if(id!=null)map.put(id,getByTicketId(id));return map;
    }
    public boolean insertMessage(int ticketId,int senderId,String message,String attachmentUrl){
        try{JsonArray rows=JsonTableAccess.rows("support_ticket_messages");JsonObject o=new JsonObject();
            o.addProperty("message_id",JsonTableAccess.nextId(rows,"message_id"));o.addProperty("ticket_id",ticketId);o.addProperty("sender_id",senderId);
            o.addProperty("message",message);String attachment=attachmentUrl==null?null:attachmentUrl.trim();
            if(attachment==null||attachment.isEmpty())o.add("attachment_url",null);else o.addProperty("attachment_url",attachment);
            o.addProperty("created_at",java.time.LocalDateTime.now().toString());o.addProperty("status","ACTIVE");
            rows.add(o);JsonTableAccess.save("support_ticket_messages",rows,"Create support ticket message");return true;
        }catch(Exception ex){System.err.println("[SupportTicketMessagesDAO.insertMessage] "+ex.getMessage());return false;}
    }
    public boolean deleteMessageById(int messageId){
        try{JsonArray rows=JsonTableAccess.rows("support_ticket_messages");for(int i=0;i<rows.size();i++){
            JsonElement e=rows.get(i);if(e.isJsonObject()&&e.getAsJsonObject().get("message_id").getAsInt()==messageId){
                rows.remove(i);JsonTableAccess.save("support_ticket_messages",rows,"Delete support ticket message");return true;}}
        }catch(Exception ex){System.err.println("[SupportTicketMessagesDAO.deleteMessageById] "+ex.getMessage());}return false;
    }
}
