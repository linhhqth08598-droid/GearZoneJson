package fourSome.util;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;

@WebServlet(name="AdminImageMigrationServlet",urlPatterns={"/admin/image-migration"})
public class AdminImageMigrationServlet extends HttpServlet {
 private boolean isAdmin(HttpSession session){Object value=session==null?null:session.getAttribute("userRoles");return value instanceof java.util.Collection<?> roles&&roles.stream().map(String::valueOf).anyMatch(r->"ADMIN".equalsIgnoreCase(r)||"OWNER".equalsIgnoreCase(r));}
 @Override protected void doPost(HttpServletRequest request,HttpServletResponse response)throws ServletException,IOException{
  if(!isAdmin(request.getSession(false))){response.sendError(403);return;}
  response.setContentType("application/json;charset=UTF-8");
  try{GitHubJsonStore.clearReadCache();int changed=ImageStorageService.migrateLegacyImages();GitHubJsonStore.clearReadCache();response.getWriter().write("{"+(char)34+"status"+(char)34+":"+(char)34+"success"+(char)34+","+(char)34+"migratedImages"+(char)34+":"+changed+"}");}
  catch(Exception ex){getServletContext().log("GearZone image migration failed",ex);response.setStatus(500);response.getWriter().write("{"+(char)34+"status"+(char)34+":"+(char)34+"error"+(char)34+","+(char)34+"message"+(char)34+":"+(char)34+"Image migration failed; see server log."+(char)34+"}");}
 }
}
