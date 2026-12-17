// File: AdminSystemCatalogServlet.java
package linhhqth08598.controller;

import fourSome.model.Users;
import fourSome.model.SystemCatalog;
import linhhqth08598.dao.SystemCatalogDAO;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.util.List;

@WebServlet(name = "AdminSystemCatalogServlet", urlPatterns = {"/admin/system-catalog"})
public class AdminSystemCatalogServlet extends HttpServlet {
    private final SystemCatalogDAO dao = new SystemCatalogDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        String type = request.getParameter("type");
        if (type == null || type.isBlank()) type = "chipset";
        String table = "", idCol = "", nameCol = "";
        if ("chipset".equals(type)) { table = "chipset_types"; idCol = "chipset_id"; nameCol = "chipset_name"; }
        else if ("ram".equals(type)) { table = "ram_standards"; idCol = "standard_id"; nameCol = "standard_name"; }
        else if ("storage".equals(type)) { table = "storage_interfaces"; idCol = "interface_id"; nameCol = "interface_name"; }

        List<SystemCatalog> list = java.util.Collections.emptyList();
        if (table.isEmpty()) {
            request.setAttribute("catalogLoadError", "Loại danh mục không hợp lệ.");
        } else {
            try {
                list = dao.getAll(table, idCol, nameCol);
            } catch (RuntimeException ex) {
                request.setAttribute("catalogLoadError", ex.getMessage());
                getServletContext().log("Không tải được danh mục hệ thống: " + type, ex);
            }
        }
        request.setAttribute("listItems", list);
        request.setAttribute("currentType", type);
        request.getRequestDispatcher("/views/linhhqth08598/admin/system_catalog.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        String action = request.getParameter("action");
        String type = request.getParameter("type");
        HttpSession session = request.getSession();
        Users adminUser = (Users) session.getAttribute("loggedUser");
        if (type == null || type.isBlank()) type = "chipset";
        if (!"chipset".equals(type) && !"ram".equals(type) && !"storage".equals(type)) {
            session.setAttribute("error", "Loại danh mục hệ thống không hợp lệ.");
            response.sendRedirect(request.getContextPath() + "/admin/system-catalog?type=chipset");
            return;
        }

        String table = "", idCol = "", nameCol = "";
        if ("chipset".equals(type)) { table = "chipset_types"; idCol = "chipset_id"; nameCol = "chipset_name"; }
        else if ("ram".equals(type)) { table = "ram_standards"; idCol = "standard_id"; nameCol = "standard_name"; }
        else { table = "storage_interfaces"; idCol = "interface_id"; nameCol = "interface_name"; }

        try {
            if ("save".equals(action)) {
                String rawId = request.getParameter("id");
                int id = rawId == null || rawId.isBlank() ? 0 : Integer.parseInt(rawId.trim());
                String name = request.getParameter("name");
                if (id < 0 || name == null || name.trim().isEmpty()) {
                    throw new IllegalArgumentException("Mã hoặc tên thuộc tính không hợp lệ.");
                }
                boolean success = id > 0
                        ? dao.update(table, idCol, nameCol, id, name.trim(), "ACTIVE")
                        : dao.insert(table, nameCol, name.trim());
                if (success) session.setAttribute("message", id > 0 ? "Cập nhật thành công!" : "Thêm mới thành công!");
                else session.setAttribute("error", "Không lưu được thuộc tính. Tên có thể đã bị trùng hoặc mã không tồn tại.");
            } else if ("delete".equals(action)) {
                int id = Integer.parseInt(request.getParameter("id"));
                if (id <= 0) throw new IllegalArgumentException("Mã thuộc tính không hợp lệ.");
                if (dao.softDelete(table, idCol, id)) session.setAttribute("message", "Đã ẩn thành công!");
                else session.setAttribute("error", "Không tìm thấy thuộc tính cần ẩn.");
            } else {
                session.setAttribute("error", "Thao tác danh mục hệ thống không hợp lệ.");
            }
        } catch (Exception e) {
            session.setAttribute("error", e.getMessage() == null ? "Dữ liệu không hợp lệ!" : e.getMessage());
        }
        response.sendRedirect(request.getContextPath() + "/admin/system-catalog?type=" + type);
    }
}
