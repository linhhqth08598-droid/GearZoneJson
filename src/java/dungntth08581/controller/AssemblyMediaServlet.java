package dungntth08581.controller;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import fourSome.util.JsonTableAccess;
import java.io.IOException;
import java.util.Base64;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@WebServlet(name = "AssemblyMediaServlet", urlPatterns = {"/media/assembly/*"})
public class AssemblyMediaServlet extends HttpServlet {
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        if (req.getSession().getAttribute("loggedUser") == null) { res.sendError(403); return; }
        String p = req.getPathInfo();
        if (p == null || !p.substring(1).matches("\\d{1,9}")) { res.sendError(404); return; }
        String data = null;
        try {
            int id = Integer.parseInt(p.substring(1));
            for (JsonElement e : JsonTableAccess.rows("assembly_photos")) {
                JsonObject row = e.getAsJsonObject();
                if (row.has("photo_id") && row.get("photo_id").getAsInt() == id
                        && row.has("status") && "ACTIVE".equals(row.get("status").getAsString())) {
                    data = row.has("photo_url") && !row.get("photo_url").isJsonNull() ? row.get("photo_url").getAsString() : null;
                    break;
                }
            }
        } catch (Exception e) { res.sendError(500); return; }
        if (data != null && data.startsWith("/gearzone/media/upload/")) {
            String asset = data.substring("/gearzone/media/".length());
            try { byte[] bytes = fourSome.util.ImageStorageService.read(asset); String lower = asset.toLowerCase(java.util.Locale.ROOT);
                String mime = lower.endsWith(".png") ? "image/png" : lower.endsWith(".webp") ? "image/webp" : lower.endsWith(".gif") ? "image/gif" : "image/jpeg";
                res.setContentType(mime); res.setHeader("Cache-Control", "private, max-age=86400"); res.setContentLength(bytes.length); res.getOutputStream().write(bytes); return;
            } catch (IOException ex) { res.sendError(404); return; }
        }
        int comma = data == null ? -1 : data.indexOf(',');
        if (comma < 0 || !data.startsWith("data:") || !data.substring(0, comma).endsWith(";base64")) { res.sendError(404); return; }
        String mime = data.substring(5, comma - 7);
        if (!mime.matches("image/(jpeg|png|webp|gif)")) { res.sendError(404); return; }
        try { byte[] bytes = Base64.getDecoder().decode(data.substring(comma + 1)); res.setContentType(mime); res.setHeader("Cache-Control", "private, max-age=86400"); res.setContentLength(bytes.length); res.getOutputStream().write(bytes); }
        catch (IllegalArgumentException ex) { res.sendError(404); }
    }
}
