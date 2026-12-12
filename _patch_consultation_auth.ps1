$ErrorActionPreference = 'Stop'
Set-Location -LiteralPath 'D:\GitHub\GearZoneJson'
$p='D:\GitHub\GearZoneJson\src\java\linhhqth08598\controller\AdminSupportServlet.java'
$s=[IO.File]::ReadAllText($p)
$needle='    private SupportService supportService = new SupportService();'
$insert=@'
    private SupportService supportService = new SupportService();

    private boolean isFullAdmin(HttpSession session) {
        Object value = session.getAttribute("userRoles");
        if (!(value instanceof java.util.Collection<?> roles)) return false;
        return roles.stream().map(String::valueOf).anyMatch(r -> "ADMIN".equalsIgnoreCase(r) || "OWNER".equalsIgnoreCase(r));
    }

    private boolean canAccessConsultation(HttpSession session, SupportTickets ticket) {
        if (ticket == null || ticket.getTicketType() == null
                || !java.util.Set.of("CONSULTATION", "BUILD_CONSULTING", "UPGRADE_CONSULTING", "PART_QUESTION")
                    .contains(ticket.getTicketType().trim().toUpperCase(java.util.Locale.ROOT))) return false;
        if (isFullAdmin(session)) return true;
        Users viewer = (Users) session.getAttribute("loggedUser");
        if (viewer == null) return false;
        Integer assigned = ticket.getAssignedStaffId();
        return assigned == null || assigned.intValue() == viewer.getUserId().intValue();
    }
'@
if(-not $s.Contains($needle)){throw 'SupportService field anchor not found'}
$s=$s.Replace($needle,$insert)
$old=@'
            boolean validType = selected != null && (!consultationRequest || java.util.Set.of("CONSULTATION", "BUILD_CONSULTING", "UPGRADE_CONSULTING", "PART_QUESTION").contains(selected.getTicketType()));
            response.setContentType("application/json;charset=UTF-8");
            if (viewer == null || !validType) { response.setStatus(HttpServletResponse.SC_FORBIDDEN); response.getWriter().write("[]"); return; }
'@
$new=@'
            boolean validType = selected != null && (!consultationRequest || canAccessConsultation(request.getSession(), selected));
            response.setContentType("application/json;charset=UTF-8");
            if (viewer == null || !validType) { response.setStatus(HttpServletResponse.SC_FORBIDDEN); response.getWriter().write("[]"); return; }
'@
if(-not $s.Contains($old)){throw 'messages authorization anchor not found'}
$s=$s.Replace($old,$new)
$old=@'
        if (consultationMode) {
            java.util.Map<Integer, SupportTickets> oneRoomPerCustomer
'@
$new=@'
        if (consultationMode) {
            // ADMIN/OWNER giÃ¡m sÃ¡t toÃ n bá»™; CONSULTANT chá»‰ tháº¥y phÃ²ng chÆ°a nháº­n hoáº·c do mÃ¬nh nháº­n.
            if (!isFullAdmin(request.getSession())) {
                Users viewer = (Users) request.getSession().getAttribute("loggedUser");
                int viewerId = viewer == null ? -1 : viewer.getUserId();
                tickets.removeIf(t -> t.getAssignedStaffId() != null && t.getAssignedStaffId().intValue() != viewerId);
            }
            java.util.Map<Integer, SupportTickets> oneRoomPerCustomer
'@
if(-not $s.Contains($old)){throw 'consultation filter anchor not found'}
$s=$s.Replace($old,$new)
$old=@'
                    SupportTickets target = supportService.findTicket(ticketId);
                    if (target == null || target.getTicketType() == null || !java.util.Set.of("CONSULTATION", "BUILD_CONSULTING", "UPGRADE_CONSULTING", "PART_QUESTION").contains(target.getTicketType())) {
'@
$new=@'
                    SupportTickets target = supportService.findTicket(ticketId);
                    if (!canAccessConsultation(session, target)) {
'@
if(-not $s.Contains($old)){throw 'reply authorization anchor not found'}
$s=$s.Replace($old,$new)
$old='            String status = request.getParameter("status");'
$new=@'
            if ("/admin/consultation".equals(request.getServletPath())
                    && !canAccessConsultation(session, supportService.findTicket(ticketId))) {
                response.sendError(HttpServletResponse.SC_FORBIDDEN);
                return;
            }
            String status = request.getParameter("status");
'@
if(-not $s.Contains($old)){throw 'status authorization anchor not found'}
$s=$s.Replace($old,$new)
[IO.File]::WriteAllText($p,$s,[Text.UTF8Encoding]::new($false))
'PATCH_ADMIN_CONSULTATION_AUTH_OK'

