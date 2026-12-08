package linhhqth08598.controller;

import fourSome.model.Users;
import fourSome.model.SupportTickets;
import linhhqth08598.dao.SiteContactInfoDAO;
import linhhqth08598.service.SupportService;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.util.List;

@WebServlet(name = "SupportServlet", urlPatterns = {"/user/support"})
public class SupportServlet extends HttpServlet {

    private SupportService supportService = new SupportService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        HttpSession session = request.getSession();
        Users user = (Users) session.getAttribute("loggedUser");
        if (user == null) {
            response.sendRedirect(request.getContextPath() + "/auth?action=login");
            return;
        }

        List<SupportTickets> tickets = supportService.getUserTickets(user.getUserId());
        request.setAttribute("tickets", tickets);
        request.setAttribute("ticketMessagesMap", supportService.getMessagesMapForTickets(tickets));
        request.setAttribute("siteContactInfo", new SiteContactInfoDAO().getActiveInfo());
        request.getRequestDispatcher("/views/linhhqth08598/support/ticket.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        HttpSession session = request.getSession();
        Users user = (Users) session.getAttribute("loggedUser");
        if (user == null) {
            response.sendRedirect(request.getContextPath() + "/auth?action=login");
            return;
        }

        String action = request.getParameter("action");
        if ("sendMessage".equals(action)) {
            try {
                int ticketId = Integer.parseInt(request.getParameter("ticketId"));
                String message = request.getParameter("message");
                String attachmentUrl = request.getParameter("attachmentUrl");
                String error = supportService.addTicketMessage(ticketId, user.getUserId(), message, attachmentUrl, false);
                if (error == null) {
                    session.setAttribute("message", "Đã gửi tin nhắn hỗ trợ!");
                } else {
                    session.setAttribute("error", error);
                }
            } catch (NumberFormatException e) {
                session.setAttribute("error", "Ticket không hợp lệ!");
            }
            response.sendRedirect(request.getContextPath() + "/user/support");
            return;
        }

        String type = request.getParameter("type");
        String priority = request.getParameter("priority");
        String subject = request.getParameter("subject");
        String content = request.getParameter("content");
        Integer requirementId = parseOptionalPositiveInt(request.getParameter("requirementId"));
        Integer currentPcId = parseOptionalPositiveInt(request.getParameter("currentPcId"));
        Integer orderId = parseOptionalPositiveInt(request.getParameter("orderId"));
        Integer buildId = parseOptionalPositiveInt(request.getParameter("buildId"));
        Integer partId = parseOptionalPositiveInt(request.getParameter("partId"));

        String error = supportService.createTicket(user.getUserId(), type, subject, content,
                priority, requirementId, currentPcId, orderId, buildId, partId);
        
        if (error == null) {
            session.setAttribute("message", "Gửi yêu cầu hỗ trợ thành công! Chúng tôi sẽ phản hồi sớm nhất.");
        } else {
            session.setAttribute("error", error);
        }
        
        response.sendRedirect(request.getContextPath() + "/user/support");
    }

    private Integer parseOptionalPositiveInt(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            return null;
        }
        try {
            int v = Integer.parseInt(raw.trim());
            return v > 0 ? v : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }
}