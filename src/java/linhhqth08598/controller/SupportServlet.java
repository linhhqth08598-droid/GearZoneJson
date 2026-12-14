package linhhqth08598.controller;

import fourSome.model.Users;
import fourSome.model.SupportTickets;
import linhhqth08598.dao.SiteContactInfoDAO;
import linhhqth08598.service.SupportService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.util.List;
import java.util.Set;

@WebServlet(name = "SupportServlet", urlPatterns = {"/user/support", "/user/consultation"})
public class SupportServlet extends HttpServlet {
    private final SupportService supportService = new SupportService();
    private static final Set<String> CONSULT_TYPES = Set.of("CONSULTATION", "BUILD_CONSULTING", "UPGRADE_CONSULTING", "PART_QUESTION");

    private boolean isConsultation(HttpServletRequest request) {
        return "/user/consultation".equals(request.getServletPath());
    }
    private boolean isConsultType(String type) {
        return type != null && CONSULT_TYPES.contains(type.trim().toUpperCase(java.util.Locale.ROOT));
    }
    private Integer positiveId(String raw) {
        try { int n = Integer.parseInt(raw); return n > 0 ? n : null; } catch (Exception e) { return null; }
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        HttpSession session = request.getSession();
        Users user = (Users) session.getAttribute("loggedUser");
        if (user == null) { response.sendRedirect(request.getContextPath() + "/auth?action=login"); return; }

        if (isConsultation(request) && "widget".equals(request.getParameter("action"))) {
            List<SupportTickets> rooms = supportService.getUserTickets(user.getUserId());
            rooms.removeIf(t -> t == null || !isConsultType(t.getTicketType()));
            SupportTickets selected = rooms.stream().max(java.util.Comparator
                    .comparingInt((SupportTickets t) -> ("OPEN".equalsIgnoreCase(t.getStatus()) || "IN_PROGRESS".equalsIgnoreCase(t.getStatus())) ? 1 : 0)
                    .thenComparing(SupportTickets::getTicketId, java.util.Comparator.nullsFirst(Integer::compareTo))).orElse(null);
            response.setContentType("application/json;charset=UTF-8");
            com.google.gson.JsonObject payload = new com.google.gson.JsonObject();
            if (selected == null) payload.add("ticket", com.google.gson.JsonNull.INSTANCE);
            else {
                com.google.gson.JsonObject room = new com.google.gson.JsonObject();
                room.addProperty("ticketId", selected.getTicketId());
                room.addProperty("ticketCode", selected.getTicketCode());
                room.addProperty("subject", selected.getSubject());
                room.addProperty("ticketType", selected.getTicketType());
                room.addProperty("status", selected.getStatus());
                room.add("messages", supportService.messagesJson(selected.getTicketId()));
                payload.add("ticket", room);
            }
            response.getWriter().write(payload.toString());
            return;
        }

        if ("messages".equals(request.getParameter("action"))) {
            Integer ticketId = positiveId(request.getParameter("ticketId"));
            SupportTickets owned = ticketId == null ? null : supportService.findTicket(ticketId);
            response.setContentType("application/json;charset=UTF-8");
            if (owned == null || owned.getUserId() == null || owned.getUserId().intValue() != user.getUserId().intValue()
                    || (isConsultation(request) != isConsultType(owned.getTicketType()))) {
                response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                response.getWriter().write("[]"); return;
            }
            response.getWriter().write(supportService.messagesJson(ticketId).toString()); return;
        }

        boolean consultation = isConsultation(request);
        if (consultation) {
            String type = request.getParameter("type");
            String buildId = request.getParameter("buildId");
            StringBuilder target = new StringBuilder(request.getContextPath()).append("/build-pc?openConsultation=1");
            if (isConsultType(type)) target.append("&type=").append(java.net.URLEncoder.encode(type, java.nio.charset.StandardCharsets.UTF_8));
            else target.append("&type=BUILD_CONSULTING");
            if (positiveId(buildId) != null) target.append("&buildId=").append(positiveId(buildId));
            response.sendRedirect(target.toString());
            return;
        }
        List<SupportTickets> tickets = supportService.getUserTickets(user.getUserId());
        tickets.removeIf(t -> t == null || (consultation ? !isConsultType(t.getTicketType()) : isConsultType(t.getTicketType())));
        if (consultation && !tickets.isEmpty()) {
            SupportTickets selected = tickets.stream().max(java.util.Comparator
                    .comparingInt((SupportTickets t) -> ("OPEN".equalsIgnoreCase(t.getStatus()) || "IN_PROGRESS".equalsIgnoreCase(t.getStatus())) ? 1 : 0)
                    .thenComparing(SupportTickets::getTicketId, java.util.Comparator.nullsFirst(Integer::compareTo))).orElse(null);
            tickets.clear();
            if (selected != null) tickets.add(selected);
        }
        request.setAttribute("tickets", tickets);
        java.util.Map<String,String> ticketTypeLabels = new java.util.HashMap<>();
        ticketTypeLabels.put("COMPLAINT", "Khi?u n?i");
        ticketTypeLabels.put("TECH_SUPPORT", "H? tr? k? thu?t");
        ticketTypeLabels.put("PRODUCT_REPORT", "B?o c?o s?n ph?m");
        ticketTypeLabels.put("PART_QUESTION", "H?i v? linh ki?n");
        ticketTypeLabels.put("BUILD_CONSULTING", "T? v?n Build PC");
        ticketTypeLabels.put("UPGRADE_CONSULTING", "T? v?n n?ng c?p PC");
        ticketTypeLabels.put("CONSULTATION", "T? v?n tr?c ti?p");
        request.setAttribute("ticketTypeLabels", ticketTypeLabels);
        request.setAttribute("prefillType", request.getParameter("type"));
        request.setAttribute("prefillBuildId", request.getParameter("buildId"));
        request.setAttribute("buildOptions", supportService.getBuildOptions(user.getUserId()));
        request.setAttribute("currentPcOptions", supportService.getCurrentPcOptions(user.getUserId()));
        request.setAttribute("ticketMessagesMap", supportService.getMessagesMapForTickets(tickets));
        if (consultation) {
            request.getRequestDispatcher("/views/linhhqth08598/support/consultation.jsp").forward(request, response);
        } else {
            request.setAttribute("siteContactInfo", new SiteContactInfoDAO().getActiveInfo());
            request.getRequestDispatcher("/views/linhhqth08598/support/ticket.jsp").forward(request, response);
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        HttpSession session = request.getSession();
        Users user = (Users) session.getAttribute("loggedUser");
        if (user == null) {
            if ("1".equals(request.getParameter("ajax"))) { response.sendError(401); return; }
            response.sendRedirect(request.getContextPath() + "/auth?action=login"); return;
        }
        boolean consultation = isConsultation(request);
        String action = request.getParameter("action");
        String redirect = request.getContextPath() + (consultation ? "/user/consultation" : "/user/support");

        if ("startConsultation".equals(action) && consultation && "1".equals(request.getParameter("ajax"))) {
            response.setContentType("application/json;charset=UTF-8");
            com.google.gson.JsonObject payload = new com.google.gson.JsonObject();
            List<SupportTickets> existing = supportService.getUserTickets(user.getUserId());
            existing.removeIf(t -> t == null || !isConsultType(t.getTicketType()));
            SupportTickets room = existing.stream().max(java.util.Comparator
                    .comparingInt((SupportTickets t) -> ("OPEN".equalsIgnoreCase(t.getStatus()) || "IN_PROGRESS".equalsIgnoreCase(t.getStatus())) ? 1 : 0)
                    .thenComparing(SupportTickets::getTicketId, java.util.Comparator.nullsFirst(Integer::compareTo))).orElse(null);
            if (room == null) {
                String type = request.getParameter("type");
                if (!isConsultType(type)) type = "CONSULTATION";
                String error = supportService.createTicket(user.getUserId(), type, request.getParameter("subject"),
                        request.getParameter("content"), "NORMAL", null, null, null,
                        positiveId(request.getParameter("buildId")), null);
                if (error != null) {
                    response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                    payload.addProperty("error", error);
                    response.getWriter().write(payload.toString());
                    return;
                }
                existing = supportService.getUserTickets(user.getUserId());
                existing.removeIf(t -> t == null || !isConsultType(t.getTicketType()));
                room = existing.stream().max(java.util.Comparator.comparing(SupportTickets::getTicketId,
                        java.util.Comparator.nullsFirst(Integer::compareTo))).orElse(null);
            }
            if (room == null) {
                response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
                payload.addProperty("error", "Không thể mở phòng tư vấn lúc này.");
            } else {
                payload.addProperty("ok", true);
                payload.addProperty("ticketId", room.getTicketId());
            }
            response.getWriter().write(payload.toString());
            return;
        }

        if ("sendMessage".equals(action)) {
            Integer ticketId = positiveId(request.getParameter("ticketId"));
            SupportTickets ticket = ticketId == null ? null : supportService.findTicket(ticketId);
            if (ticket == null || ticket.getUserId() == null || ticket.getUserId().intValue() != user.getUserId().intValue()
                    || (consultation != isConsultType(ticket.getTicketType()))) {
                if ("1".equals(request.getParameter("ajax"))) { response.sendError(403); return; }
                session.setAttribute("error", "Bạn không có quyền trao đổi trong cuộc trò chuyện này.");
            } else {
                String name = user.getFullName() == null ? "Khách hàng #" + user.getUserId() : user.getFullName();
                String error = supportService.addTicketMessage(ticketId, user.getUserId(), request.getParameter("message"),
                        request.getParameter("attachmentUrl"), false, name);
                if ("1".equals(request.getParameter("ajax"))) {
                    response.setContentType("application/json;charset=UTF-8");
                    if (error != null) { response.setStatus(400); com.google.gson.JsonObject payload = new com.google.gson.JsonObject(); payload.addProperty("error", error); response.getWriter().write(payload.toString()); }
                    else response.getWriter().write("{\"ok\":true}");
                    return;
                }
                session.setAttribute(error == null ? "message" : "error", error == null ? "Đã gửi tin nhắn!" : error);
            }
            response.sendRedirect(redirect + "?openTicket=" + (ticketId == null ? "" : ticketId)); return;
        }

        if (consultation) {
            List<SupportTickets> existing = supportService.getUserTickets(user.getUserId());
            existing.removeIf(t -> t == null || !isConsultType(t.getTicketType()));
            if (!existing.isEmpty()) {
                SupportTickets room = existing.stream().max(java.util.Comparator
                        .comparingInt((SupportTickets t) -> ("OPEN".equalsIgnoreCase(t.getStatus()) || "IN_PROGRESS".equalsIgnoreCase(t.getStatus())) ? 1 : 0)
                        .thenComparing(SupportTickets::getTicketId, java.util.Comparator.nullsFirst(Integer::compareTo))).orElse(existing.get(0));
                session.setAttribute("message", "Bạn đã có phòng chat tư vấn. Hãy tiếp tục nhắn tin trong phòng chat hiện tại.");
                response.sendRedirect(redirect + "?openTicket=" + room.getTicketId());
                return;
            }
        }
        String type = request.getParameter("type");
        if (consultation != isConsultType(type)) {
            session.setAttribute("error", consultation ? "Vui lòng chọn đúng loại tư vấn." : "Loại yêu cầu này thuộc mục Tư vấn trực tiếp.");
            response.sendRedirect(redirect); return;
        }
        String error = supportService.createTicket(user.getUserId(), type, request.getParameter("subject"),
                request.getParameter("content"), request.getParameter("priority"),
                positiveId(request.getParameter("requirementId")), positiveId(request.getParameter("currentPcId")),
                positiveId(request.getParameter("orderId")), positiveId(request.getParameter("buildId")),
                positiveId(request.getParameter("partId")));
        session.setAttribute(error == null ? "message" : "error", error == null
                ? (consultation ? "Đã mở cuộc trò chuyện tư vấn!" : "Gửi yêu cầu hỗ trợ thành công!") : error);
        response.sendRedirect(redirect);
    }
}
