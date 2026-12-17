package fourSome.util;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Serves image binaries stored in the private GearZone GitHub data repository.
 *
 * /media/* is the normal mapping when Tomcat deploys the app under /gearzone.
 * /gearzone/media/* is a compatibility alias for existing JSON image URLs when
 * Railway deploys the same WAR at the domain root.
 */
@WebServlet(
    name = "GearZoneImageServlet",
    urlPatterns = {"/media/*", "/gearzone/media/*"}
)
public class GearZoneImageServlet extends HttpServlet {

    private static final Pattern ALLOWED_ASSET = Pattern.compile(
        "^/upload/(avatar|brand|product|review|assembly|promotion)/[0-9a-f]{64}\\.(jpg|png|webp|gif)$",
        Pattern.CASE_INSENSITIVE
    );

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        String path = request.getPathInfo();
        if (path == null || !ALLOWED_ASSET.matcher(path).matches()) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }

        String asset = path.substring(1); // upload/category/hash.ext
        String lower = asset.toLowerCase(Locale.ROOT);
        String contentType;
        if (lower.endsWith(".png")) {
            contentType = "image/png";
        } else if (lower.endsWith(".webp")) {
            contentType = "image/webp";
        } else if (lower.endsWith(".gif")) {
            contentType = "image/gif";
        } else if (lower.endsWith(".jpg")) {
            contentType = "image/jpeg";
        } else {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }

        try {
            // Read from the existing GitHub binary storage; JSON records only keep the URL.
            byte[] bytes = ImageStorageService.read(asset);
            response.setContentType(contentType);
            response.setHeader("X-Content-Type-Options", "nosniff");
            response.setHeader("Cache-Control", "public, max-age=86400, immutable");
            response.setContentLengthLong(bytes.length);
            try {
                response.getOutputStream().write(bytes);
            } catch (IOException writeError) {
                // A browser closing the tab/request is not a missing or unreadable asset.
                if (isClientAbort(writeError)) {
                    return;
                }
                throw writeError;
            }
        } catch (IOException ex) {
            // Keep genuine GitHub/storage failures visible in Tomcat logs.
            getServletContext().log("Cannot read GearZone image asset: " + asset, ex);

            // sendError() after writing response bytes causes the committed-response
            // IllegalStateException seen in the server log. Only send an error before commit.
            if (!response.isCommitted()) {
                response.resetBuffer();
                response.sendError(HttpServletResponse.SC_NOT_FOUND);
            }
        }
    }

    private static boolean isClientAbort(IOException error) {
        for (Throwable current = error; current != null; current = current.getCause()) {
            if (current.getClass().getName().endsWith(".ClientAbortException")) {
                return true;
            }
        }
        return false;
    }
}