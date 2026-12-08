package minhtbth08199.controller;
import jakarta.servlet.*;import jakarta.servlet.annotation.WebServlet;import jakarta.servlet.http.*;import java.io.*;import minhtbth08199.service.BuildPCService;
@WebServlet("/shared-build")
public class PublicBuildServlet extends HttpServlet {
    private final BuildPCService service = new BuildPCService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        String token = request.getParameter("token");
        var build = service.getShared(token);
        if (build == null) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND, "Cấu hình chia sẻ không tồn tại");
            return;
        }
        request.setAttribute("build", build);
        request.setAttribute("parts", service.getSelectedParts(build.getBuildId()));
        request.getRequestDispatcher("/views/minhtbth08199/buildpc/public_view.jsp").forward(request, response);
    }
}
