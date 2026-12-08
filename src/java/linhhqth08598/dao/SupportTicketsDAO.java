package linhhqth08598.dao;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import fourSome.model.SupportTickets;
import fourSome.util.JsonTableAccess;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class SupportTicketsDAO {
    public SupportTickets findById(int ticketId) {
        try{for(SupportTickets t:JsonTableAccess.list("support_tickets",SupportTickets.class))
            if(t.getTicketId()!=null&&t.getTicketId()==ticketId)return t;
        }catch(Exception ex){System.err.println("[SupportTicketsDAO.findById] "+ex.getMessage());}return null;
    }
    public List<SupportTickets> getAll(){
        try{return JsonTableAccess.listOrdered("support_tickets",SupportTickets.class,"created_at",true);}
        catch(Exception ex){System.err.println("[SupportTicketsDAO.getAll] "+ex.getMessage());return new ArrayList<>();}
    }
    public boolean insertTicket(SupportTickets ticket){
        try{JsonArray rows=JsonTableAccess.rows("support_tickets");JsonObject o=new JsonObject();
            o.addProperty("ticket_id",JsonTableAccess.nextId(rows,"ticket_id"));o.addProperty("ticket_code",ticket.getTicketCode());
            o.addProperty("user_id",ticket.getUserId());o.addProperty("ticket_type",ticket.getTicketType());
            o.addProperty("subject",ticket.getSubject());o.addProperty("content",ticket.getContent());
            addNullable(o,"part_id",ticket.getPartId());addNullable(o,"order_id",ticket.getOrderId());
            addNullable(o,"build_id",ticket.getBuildId());addNullable(o,"current_pc_id",ticket.getCurrentPcId());
            addNullable(o,"requirement_id",ticket.getRequirementId());addNullable(o,"assigned_staff_id",ticket.getAssignedStaffId());
            String priority=ticket.getPriority();if(!"LOW".equals(priority)&&!"NORMAL".equals(priority)&&!"HIGH".equals(priority))priority="NORMAL";
            o.addProperty("priority",priority);o.addProperty("status","OPEN");o.addProperty("created_at",java.time.LocalDateTime.now().toString());o.add("resolved_at",null);
            rows.add(o);JsonTableAccess.save("support_tickets",rows,"Create support ticket");return true;
        }catch(Exception ex){System.err.println("[SupportTicketsDAO.insertTicket] "+ex.getMessage());return false;}
    }
    private static void addNullable(JsonObject o,String key,Integer v){if(v==null||v<=0)o.add(key,null);else o.addProperty(key,v);}
    public List<SupportTickets> getByUserId(int userId){
        List<SupportTickets> out=new ArrayList<>();for(SupportTickets t:getAll())if(t.getUserId()!=null&&t.getUserId()==userId)out.add(t);return out;
    }
    public List<SupportTickets> getAllTicketsForAdmin(){return getAll();}
    public boolean updateTicketStatus(int ticketId,String status){return updateTicketProcessing(ticketId,status,null,false);}
    public boolean updateTicketProcessing(int ticketId,String status,Integer assignedStaffId,boolean updateAssignee){
        try{JsonArray rows=JsonTableAccess.rows("support_tickets");for(JsonElement e:rows)if(e.isJsonObject()){
            JsonObject o=e.getAsJsonObject();if(o.get("ticket_id").getAsInt()!=ticketId)continue;
            o.addProperty("status",status);
            if(updateAssignee)addNullable(o,"assigned_staff_id",assignedStaffId);
            if("RESOLVED".equalsIgnoreCase(status)||"CLOSED".equalsIgnoreCase(status)){
                if(!o.has("resolved_at")||o.get("resolved_at").isJsonNull())o.addProperty("resolved_at",java.time.LocalDateTime.now().toString());
            }else o.add("resolved_at",null);
            JsonTableAccess.save("support_tickets",rows,"Update support ticket processing");return true;
        }}catch(Exception ex){System.err.println("[SupportTicketsDAO.updateTicketProcessing] "+ex.getMessage());}return false;
    }
}
