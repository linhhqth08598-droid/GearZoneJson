package linhhqth08598.controller;

import fourSome.util.Constants;
import fourSome.util.PaginationUtil;
import fourSome.model.SiteContactInfo;
import fourSome.model.Users;
import fourSome.model.SupportTickets;
import linhhqth08598.dao.SiteContactInfoDAO;
import linhhqth08598.service.AuditLogService;
import linhhqth08598.service.SupportService;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.util.List;

@WebServlet(name = "AdminSupportServlet", urlPatterns = {"/admin/support", "/admin/consultation"})
public class AdminSupportServlet extends HttpServlet {

    private SupportService supportService = new SupportService();

    private boolean isFullAdmin(HttpSession session) {
        Object value = session.getAttribute("userRoles");
        if (!(value instanceof java.util.Collection<?> roles)) return false;
        return roles.stream().map(String::valueOf).anyMatch(r -> "ADMIN".equalsIgnoreCase(r) || "OWNER".equalsIgnoreCase(r));
    }

    private boolean isConsultant(HttpSession session) {
        Object value = session.getAttribute("userRoles");
        return value instanceof java.util.Collection<?> roles
                && roles.stream().map(String::valueOf).anyMatch(r -> "CONSULTANT".equalsIgnoreCase(r));
    }

    private boolean canManageConsultation(HttpSession session) {
        if (isFullAdmin(session)) return true;
        Object value = session.getAttribute("userPermissions");
        return value instanceof java.util.Collection<?> permissions
                && permissions.stream().map(String::valueOf).anyMatch(p -> "SUPPORT_MANAGE".equalsIgnoreCase(p));
    }

    private boolean canAccessConsultation(HttpSession session, SupportTickets ticket) {
        if (ticket == null || ticket.getTicketType() == null
                || !java.util.Set.of("CONSULTATION", "BUILD_CONSULTING", "UPGRADE_CONSULTING", "PART_QUESTION")
                    .contains(ticket.getTicketType().trim().toUpperCase(java.util.Locale.ROOT))) return false;
        if (isFullAdmin(session)) return true;
        Object roleValue = session.getAttribute("userRoles");
        if (!(roleValue instanceof java.util.Collection<?> roleCodes)
                || roleCodes.stream().map(String::valueOf).noneMatch(r -> "CONSULTANT".equalsIgnoreCase(r))) return false;
        Users viewer = (Users) session.getAttribute("loggedUser");
        if (viewer == null) return false;
        Integer assigned = ticket.getAssignedStaffId();
        return assigned == null || assigned.intValue() == viewer.getUserId().intValue();
    }

        private static String enc(String v){return java.net.URLEncoder.encode(v,java.nio.charset.StandardCharsets.UTF_8);}
    private java.util.List<java.util.Map<String,Object>> getCskhStaff(){java.util.List<java.util.Map<String,Object>> out=new java.util.ArrayList<>();try{java.util.Map<Integer,String> roles=new java.util.HashMap<>();for(com.google.gson.JsonElement e:fourSome.util.JsonTableAccess.rows("roles")){com.google.gson.JsonObject o=e.getAsJsonObject();roles.put(o.get("role_id").getAsInt(),o.get("role_code").getAsString());}java.util.Set<Integer> ids=new java.util.HashSet<>();for(com.google.gson.JsonElement e:fourSome.util.JsonTableAccess.rows("user_roles")){com.google.gson.JsonObject o=e.getAsJsonObject();if((!o.has("status")||"ACTIVE".equalsIgnoreCase(o.get("status").getAsString()))&&"CSKH".equalsIgnoreCase(roles.get(o.get("role_id").getAsInt())))ids.add(o.get("user_id").getAsInt());}for(com.google.gson.JsonElement e:fourSome.util.JsonTableAccess.rows("users")){com.google.gson.JsonObject o=e.getAsJsonObject();int id=o.get("user_id").getAsInt();if(!ids.contains(id)||(o.has("status")&&!"ACTIVE".equalsIgnoreCase(o.get("status").getAsString())))continue;java.util.Map<String,Object> row=new java.util.LinkedHashMap<>();row.put("id",id);row.put("name",o.has("full_name")&&!o.get("full_name").isJsonNull()?o.get("full_name").getAsString():"Nhân viên");out.add(row);}out.sort(java.util.Comparator.comparing(x->String.valueOf(x.get("name")),String.CASE_INSENSITIVE_ORDER));}catch(Exception ex){getServletContext().log("Không tải được nhân viên CSKH",ex);}return out;}
    private java.util.Set<Integer> getCskhStaffIds(){java.util.Set<Integer> ids=new java.util.HashSet<>();for(java.util.Map<String,Object> row:getCskhStaff())ids.add((Integer)row.get("id"));return ids;}

@Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if ("messages".equals(request.getParameter("action"))) {
            int ticketId = 0;
            try { ticketId = Integer.parseInt(request.getParameter("ticketId")); } catch (Exception ignored) {}
            boolean consultationRequest = "/admin/consultation".equals(request.getServletPath());
            Users viewer = (Users) request.getSession().getAttribute("loggedUser");
            SupportTickets selected = ticketId > 0 ? supportService.findTicket(ticketId) : null;
            boolean validType = selected != null && (!consultationRequest || canAccessConsultation(request.getSession(), selected));
            response.setContentType("application/json;charset=UTF-8");
            if (viewer == null || !validType) { response.setStatus(HttpServletResponse.SC_FORBIDDEN); response.getWriter().write("[]"); return; }
            response.getWriter().write(supportService.messagesJson(ticketId).toString()); return;
        }
        boolean consultationMode = "/admin/consultation".equals(request.getServletPath());
        if (consultationMode && !isFullAdmin(request.getSession()) && !isConsultant(request.getSession())) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN, "Chỉ ADMIN hoặc CONSULTANT được truy cập danh sách tư vấn.");
            return;
        }
        List<SupportTickets> tickets = supportService.getAllTicketsForAdmin();
        tickets.removeIf(t -> t == null || t.getTicketType() == null
                || (consultationMode != java.util.Set.of("CONSULTATION", "BUILD_CONSULTING", "UPGRADE_CONSULTING", "PART_QUESTION")
                        .contains(t.getTicketType().trim().toUpperCase(java.util.Locale.ROOT))));
        String keyword=request.getParameter("keyword")==null?"":request.getParameter("keyword").trim().toLowerCase(java.util.Locale.ROOT), typeFilter=request.getParameter("type")==null?"":request.getParameter("type").trim(), statusFilter=request.getParameter("status")==null?"":request.getParameter("status").trim(), fromFilter=request.getParameter("from")==null?"":request.getParameter("from").trim(), toFilter=request.getParameter("to")==null?"":request.getParameter("to").trim();
        java.util.Map<Integer,String> customerNames=new java.util.HashMap<>();try{for(Users u:fourSome.util.JsonTableAccess.list("users",Users.class))if(u.getUserId()!=null)customerNames.put(u.getUserId(),u.getFullName());}catch(Exception ignored){}
        if(!consultationMode) tickets.removeIf(t->{String hay=("#"+t.getTicketCode()+" "+t.getUserId()+" "+customerNames.getOrDefault(t.getUserId(),"")+" "+t.getSubject()).toLowerCase(java.util.Locale.ROOT);if(!keyword.isEmpty()&&!hay.contains(keyword))return true;if(!typeFilter.isEmpty()&&!typeFilter.equalsIgnoreCase(String.valueOf(t.getTicketType())))return true;if(!statusFilter.isEmpty()&&!statusFilter.equalsIgnoreCase(String.valueOf(t.getStatus())))return true;String day=t.getCreatedAt()==null?"":new java.text.SimpleDateFormat("yyyy-MM-dd").format(t.getCreatedAt());return (!fromFilter.isEmpty()&&day.compareTo(fromFilter)<0)||(!toFilter.isEmpty()&&day.compareTo(toFilter)>0);});
        if (consultationMode) {
            // ADMIN/OWNER xem tat ca ticket tu van; CONSULTANT chi xem ticket dang hoat dong
            // chua ai nhan hoac do chinh tai khoan hien tai phu trach.
            if (!isFullAdmin(request.getSession())) {
                Users viewer = (Users) request.getSession().getAttribute("loggedUser");
                int viewerId = viewer == null || viewer.getUserId() == null ? -1 : viewer.getUserId();
                tickets.removeIf(t -> {
                    String status = t.getStatus() == null ? "" : t.getStatus().trim().toUpperCase(java.util.Locale.ROOT);
                    boolean active = "OPEN".equals(status) || "IN_PROGRESS".equals(status);
                    Integer assigned = t.getAssignedStaffId();
                    boolean available = assigned == null || assigned.intValue() == viewerId;
                    return !active || !available;
                });
            }
            tickets.sort(java.util.Comparator.comparing(SupportTickets::getTicketId,
                    java.util.Comparator.nullsLast(java.util.Comparator.reverseOrder())));
        }
        PaginationUtil page = new PaginationUtil(request.getParameter("page"), Constants.ADMIN_PAGE_SIZE, tickets.size());
        tickets = page.slice(tickets);
        request.setAttribute("pagination", page);
        request.setAttribute("ticketsList", tickets);
        request.setAttribute("filterKeyword",keyword);request.setAttribute("filterType",typeFilter);request.setAttribute("filterStatus",statusFilter);request.setAttribute("filterFrom",fromFilter);request.setAttribute("filterTo",toFilter);request.setAttribute("paginationUrl","/admin/support?keyword="+enc(keyword)+"&type="+enc(typeFilter)+"&status="+enc(statusFilter)+"&from="+enc(fromFilter)+"&to="+enc(toFilter));
        if (!consultationMode) request.setAttribute("activeTab", "contact".equals(request.getParameter("tab")) ? "contact" : "requests");
        java.util.Map<String,String> ticketTypeLabels = new java.util.HashMap<>();
        ticketTypeLabels.put("COMPLAINT", "Khiếu nại");
        ticketTypeLabels.put("TECH_SUPPORT", "Hỗ trợ kỹ thuật");
        ticketTypeLabels.put("PRODUCT_REPORT", "Báo cáo sản phẩm");
        ticketTypeLabels.put("PART_QUESTION", "Hỏi về linh kiện");
        ticketTypeLabels.put("BUILD_CONSULTING", "Tư vấn Build PC");
        ticketTypeLabels.put("UPGRADE_CONSULTING", "Tư vấn nâng cấp PC");
        ticketTypeLabels.put("CONSULTATION", "Tư vấn trực tiếp");
        request.setAttribute("ticketTypeLabels", ticketTypeLabels);
        java.util.Map<Integer,String> ticketCustomerNames = new java.util.HashMap<>();
        try {
            for (fourSome.model.Users customer : fourSome.util.JsonTableAccess.list("users", fourSome.model.Users.class)) {
                if (customer.getUserId() != null) ticketCustomerNames.put(customer.getUserId(), customer.getFullName());
            }
        } catch (Exception ignored) { }
        request.setAttribute("ticketCustomerNames", ticketCustomerNames);
        java.util.Map<Integer,String> initialCustomerMessages = new java.util.HashMap<>();
        for (SupportTickets ticket : tickets) {
            if (ticket != null && ticket.getTicketId() != null) {
                String initial = ticket.getContent() == null ? "" : ticket.getContent().trim().replaceAll("\\s+", " ");
                if (initial.length() > 150) initial = initial.substring(0, 147) + "...";
                initialCustomerMessages.put(ticket.getTicketId(), initial);
            }
        }
        request.setAttribute("ticketInitialCustomerMessages", initialCustomerMessages);
        request.setAttribute("ticketMessagesMap", supportService.getMessagesMapForTickets(tickets));
        request.setAttribute("cskhStaff", getCskhStaff());
        request.setAttribute("consultationMode", consultationMode);
        request.setAttribute("canManageConsultation", canManageConsultation(request.getSession()));
        if (!consultationMode) request.setAttribute("siteContactInfo", new SiteContactInfoDAO().getActiveInfo());
        request.getRequestDispatcher(consultationMode
                ? "/views/linhhqth08598/admin/consultation.jsp"
                : "/views/linhhqth08598/admin/support.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        HttpSession session = request.getSession();
        Users adminUser = (Users) session.getAttribute("loggedUser");

        String action = request.getParameter("action");
        String returnPath = "/admin/consultation".equals(request.getServletPath()) ? "/admin/consultation" : "/admin/support";
        if ("updateContactInfo".equals(action)) {
            if (adminUser == null) {
                session.setAttribute("error", "Bạn chưa đăng nhập!");
                response.sendRedirect(request.getContextPath() + "/auth?action=login");
                return;
            }
            SiteContactInfo info = new SiteContactInfo();
            info.setCompanyName(request.getParameter("companyName"));
            info.setIntroText(request.getParameter("introText"));
            String[] addrParams = request.getParameterValues("addresses");
            if (addrParams != null) {
                java.util.List<String> addrList = new java.util.ArrayList<>();
                for (String a : addrParams) {
                    if (a != null && !a.trim().isEmpty()) {
                        addrList.add(a.trim());
                    }
                }
                info.setAddresses(addrList);
                info.setAddress1(!addrList.isEmpty() ? addrList.get(0) : null);
                info.setAddress2(addrList.size() > 1 ? addrList.get(1) : null);
            } else {
                info.setAddress1(request.getParameter("address1"));
                info.setAddress2(request.getParameter("address2"));
            }
            info.setSalesHours(request.getParameter("salesHours"));
            info.setTechHours(request.getParameter("techHours"));
            info.setHotline(request.getParameter("hotline"));
            info.setFacebookUrl(request.getParameter("facebookUrl"));
            info.setYoutubeUrl(request.getParameter("youtubeUrl"));
            info.setChatUrl(request.getParameter("chatUrl"));
            info.setUpdatedBy(adminUser.getUserId());

            if (new SiteContactInfoDAO().saveInfo(info)) {
                new AuditLogService().logAction(adminUser.getUserId(), "UPDATE_CONTACT_INFO", "site_contact_info", 1, "Cập nhật thông tin liên hệ cửa hàng");
                session.setAttribute("message", "Cập nhật thông tin liên hệ thành công!");
            } else {
                session.setAttribute("error", "Không thể cập nhật thông tin liên hệ!");
            }
            response.sendRedirect(request.getContextPath() + "/admin/support?tab=contact");
            return;
        }

        try {
            int ticketId = Integer.parseInt(request.getParameter("ticketId"));
            boolean consultationRoute = "/admin/consultation".equals(request.getServletPath());
            if (consultationRoute && "claimTicket".equals(action)) {
                SupportTickets target = supportService.findTicket(ticketId);
                if (adminUser == null || !canAccessConsultation(session, target)
                        || (target.getAssignedStaffId() != null
                        && !target.getAssignedStaffId().equals(adminUser.getUserId()))) {
                    response.sendError(HttpServletResponse.SC_FORBIDDEN);
                    return;
                }
                String claimError = supportService.processTicket(ticketId, "IN_PROGRESS",
                        adminUser.getUserId(), true, adminUser);
                session.setAttribute(claimError == null ? "message" : "error",
                        claimError == null ? "Đã nhận phụ trách cuộc trò chuyện." : claimError);
                response.sendRedirect(request.getContextPath() + returnPath + "?openTicket=" + ticketId);
                return;
            }
            if (consultationRoute && "releaseAssignment".equals(action)) {
                String releaseError = supportService.releaseTicketAssignment(ticketId, adminUser);
                session.setAttribute(releaseError == null ? "message" : "error",
                        releaseError == null ? "Đã rời phụ trách; cuộc trò chuyện trở lại danh sách chung." : releaseError);
                response.sendRedirect(request.getContextPath() + returnPath + "?openTicket=" + ticketId);
                return;
            }
            if ("replyMessage".equals(action)) {
                if (adminUser == null) {
                    session.setAttribute("error", "Bạn chưa đăng nhập!");
                    response.sendRedirect(request.getContextPath() + "/auth?action=login");
                    return;
                }
                if ("/admin/consultation".equals(request.getServletPath())) {
                    SupportTickets target = supportService.findTicket(ticketId);
                    if (!canAccessConsultation(session, target)) {
                        if ("1".equals(request.getParameter("ajax"))) { response.sendError(HttpServletResponse.SC_FORBIDDEN); return; }
                        session.setAttribute("error", "Ticket này không thuộc luồng tư vấn trực tiếp.");
                        response.sendRedirect(request.getContextPath() + returnPath); return;
                    }
                }                String replyText = request.getParameter("message");
                String attachmentUrl = request.getParameter("attachmentUrl");
                String msgErr = supportService.addTicketMessage(ticketId, adminUser.getUserId(), replyText, attachmentUrl, true, adminUser.getFullName() == null ? "Nhân viên #" + adminUser.getUserId() : adminUser.getFullName());
                if (msgErr == null) {
                    session.setAttribute("message", "Đã gửi phản hồi tin nhắn ticket!");
                } else {
                    session.setAttribute("error", msgErr);
                }
                if ("1".equals(request.getParameter("ajax"))) {
                    response.setContentType("application/json;charset=UTF-8");
                    if (msgErr != null) { response.setStatus(HttpServletResponse.SC_BAD_REQUEST); com.google.gson.JsonObject payload = new com.google.gson.JsonObject(); payload.addProperty("error", msgErr); response.getWriter().write(payload.toString()); }
                    else response.getWriter().write("{\"ok\":true}");
                    return;
                }                response.sendRedirect(request.getContextPath() + returnPath + ("/admin/consultation".equals(returnPath) ? "?openTicket=" + request.getParameter("ticketId") : ""));
                return;
            }
            if ("/admin/consultation".equals(request.getServletPath())
                    && !canAccessConsultation(session, supportService.findTicket(ticketId))) {
                response.sendError(HttpServletResponse.SC_FORBIDDEN);
                return;
            }
            if ("/admin/consultation".equals(request.getServletPath())
                    && !canAccessConsultation(session, supportService.findTicket(ticketId))) {
                response.sendError(HttpServletResponse.SC_FORBIDDEN);
                return;
            }
            String status = request.getParameter("status");
            if ("/admin/consultation".equals(returnPath) && ("CLOSED".equals(status) || "RESOLVED".equals(status))) status = "IN_PROGRESS";
            String assigneeRaw = request.getParameter("assignedStaffId");
            Integer assignedStaffId = null;
            boolean updateAssignee = assigneeRaw != null;
            if (assigneeRaw != null && !assigneeRaw.trim().isEmpty()) {
                int parsed = Integer.parseInt(assigneeRaw.trim());
                if (parsed > 0) {
                    assignedStaffId = parsed;
                }
            }

            if(updateAssignee&&assignedStaffId!=null&&!getCskhStaffIds().contains(assignedStaffId))throw new IllegalArgumentException("Chỉ được gán ticket cho nhân viên đang có vai trò CSKH.");
            String error = supportService.processTicket(ticketId, status, assignedStaffId, updateAssignee, adminUser);

            if (error == null) {
                session.setAttribute("message", "Cập nhật trạng thái ticket thành công!");
            } else {
                session.setAttribute("error", error);
            }
        } catch (NumberFormatException e) {
            session.setAttribute("error", "Dữ liệu không hợp lệ!");
        }

        response.sendRedirect(request.getContextPath() + returnPath + ("/admin/consultation".equals(returnPath) ? "?openTicket=" + request.getParameter("ticketId") : ""));
    }
}
