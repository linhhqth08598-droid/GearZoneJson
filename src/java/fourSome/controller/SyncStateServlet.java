package fourSome.controller;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import fourSome.model.Users;
import fourSome.util.JsonTableAccess;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;

@WebServlet("/api/sync-state")
public class SyncStateServlet extends HttpServlet {
    private static int number(JsonObject o,String k){try{return o.has(k)&&!o.get(k).isJsonNull()?o.get(k).getAsInt():0;}catch(Exception e){return 0;}}
    @Override protected void doGet(HttpServletRequest req,HttpServletResponse resp)throws IOException{
        resp.setContentType("application/json; charset=UTF-8");resp.setHeader("Cache-Control","no-store");
        HttpSession session=req.getSession(false);int userId=0,cartCount=0,unread=0,maxOrder=0,maxPart=0;
        if(session!=null){Users u=(Users)session.getAttribute("loggedUser");if(u!=null)userId=u.getUserId();Object c=session.getAttribute("cartCount");if(c instanceof Integer)cartCount=(Integer)c;}
        try{
            if(userId>0)for(JsonElement e:JsonTableAccess.rows("notifications"))if(e.isJsonObject()){JsonObject o=e.getAsJsonObject();if(number(o,"user_id")==userId&&!o.has("is_read")||number(o,"user_id")==userId&& !o.get("is_read").getAsBoolean())unread++;}
            for(JsonElement e:JsonTableAccess.rows("orders"))if(e.isJsonObject())maxOrder=Math.max(maxOrder,number(e.getAsJsonObject(),"order_id"));
            for(JsonElement e:JsonTableAccess.rows("parts"))if(e.isJsonObject())maxPart=Math.max(maxPart,number(e.getAsJsonObject(),"part_id"));
            if(session!=null&&userId>0)session.setAttribute("unreadCount",unread);
        }catch(Exception e){getServletContext().log("[SyncStateServlet] JSON read failed",e);}
        resp.getWriter().write("{\"unreadCount\":"+unread+",\"cartCount\":"+cartCount+",\"latestOrderId\":"+maxOrder+",\"latestPartId\":"+maxPart+"}");
    }
}