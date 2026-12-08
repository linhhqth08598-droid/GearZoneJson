package khanhnb08894.controller;

import fourSome.model.Users;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import khanhnb08894.dao.ContactDAO;

@WebServlet(name = "ContactServlet", urlPatterns = {"/contact"})
public class ContactServlet extends HttpServlet {

    private final ContactDAO contactDAO = new ContactDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) 
            throws ServletException, IOException {
        if (request.getSession().getAttribute("loggedUser") != null) {
            response.sendRedirect(request.getContextPath() + "/user/support");
            return;
        }
        request.getRequestDispatcher("/views/khanhnb08894/contact.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) 
            throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        HttpSession session = request.getSession();
        
        String fullName = request.getParameter("fullName");
        String phone = request.getParameter("phone");
        String email = request.getParameter("email");
        String content = request.getParameter("content");

        if (fullName == null || fullName.trim().isEmpty()
                || phone == null || phone.trim().isEmpty()
                || content == null || content.trim().isEmpty()) {
            session.setAttribute("error", "Vui lòng nhập đầy đủ họ tên, số điện thoại và nội dung!");
            response.sendRedirect(request.getContextPath() + "/contact");
            return;
        }

        if (contactDAO.insertContact(fullName.trim(), phone.trim(), email, content.trim())) {
            session.setAttribute("message", "Cảm ơn bạn đã gửi yêu cầu! Chúng tôi sẽ liên hệ lại sớm nhất.");
        } else {
            session.setAttribute("error", "Có lỗi xảy ra, vui lòng thử lại sau!");
        }
        response.sendRedirect(request.getContextPath() + "/contact");
    }
}