package fourSome.util;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

@WebServlet(name="GearZoneImageServlet",urlPatterns={"/media/*"})
public class GearZoneImageServlet extends HttpServlet {
 @Override protected void doGet(HttpServletRequest request,HttpServletResponse response)throws ServletException,IOException{
  String path=request.getPathInfo();if(path==null||!path.startsWith("/upload/")||path.contains("..")){response.sendError(404);return;}
  String asset=path.substring(1),lower=asset.toLowerCase(java.util.Locale.ROOT);String type=lower.endsWith(".png")?"image/png":lower.endsWith(".webp")?"image/webp":lower.endsWith(".gif")?"image/gif":"image/jpeg";
  try{byte[] bytes=ImageStorageService.read(asset);response.setContentType(type);response.setHeader("X-Content-Type-Options","nosniff");response.setHeader("Cache-Control","public,max-age=86400");response.setContentLength(bytes.length);response.getOutputStream().write(bytes);}catch(IOException ex){response.sendError(404);}
 }
}
