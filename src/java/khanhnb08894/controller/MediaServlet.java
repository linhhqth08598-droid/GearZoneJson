package khanhnb08894.controller;

import java.io.IOException;
import java.nio.file.*;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;

/** Phục vụ ảnh sản phẩm đã tải lên (lưu ngoài thư mục deploy để không mất khi build lại). URL: /media/part/{tên-file} */
@WebServlet(name = "MediaServlet", urlPatterns = {"/media/part/*"})
public class MediaServlet extends HttpServlet {

    public static Path uploadDir() {
        return Paths.get(System.getProperty("user.home"), "gearzone-uploads", "parts");
    }

    public static Path videoUploadDir() {
        return Paths.get("D:\\GitHub\\GearZone", "uploads", "videos");
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        String name = req.getPathInfo();
        if (name == null || name.length() < 2 || !name.substring(1).matches("[A-Za-z0-9._-]+")) { res.sendError(404); return; }
        String fileName = name.substring(1);
        Path f = uploadDir().resolve(fileName).normalize();
        if (!f.startsWith(uploadDir()) || !Files.isRegularFile(f)) {
            Path vf = videoUploadDir().resolve(fileName).normalize();
            if (vf.startsWith(videoUploadDir()) && Files.isRegularFile(vf)) {
                f = vf;
            } else {
                res.sendError(404);
                return;
            }
        }
        String n = f.getFileName().toString().toLowerCase();
        String contentType;
        if (n.endsWith(".png")) contentType = "image/png";
        else if (n.endsWith(".webp")) contentType = "image/webp";
        else if (n.endsWith(".gif")) contentType = "image/gif";
        else if (n.endsWith(".mp4") || n.endsWith(".m4v")) contentType = "video/mp4";
        else if (n.endsWith(".webm")) contentType = "video/webm";
        else if (n.endsWith(".mov")) contentType = "video/quicktime";
        else if (n.endsWith(".avi")) contentType = "video/x-msvideo";
        else if (n.endsWith(".mkv")) contentType = "video/x-matroska";
        else contentType = "image/jpeg";
        res.setContentType(contentType);
        res.setHeader("Cache-Control", "public, max-age=86400");
        res.setContentLengthLong(Files.size(f));
        Files.copy(f, res.getOutputStream());
    }
}
