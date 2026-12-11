package linhhqth08598.service;

import com.google.gson.*;
import fourSome.util.JsonTableAccess;
import fourSome.model.SupportTicketMessages;
import fourSome.model.SupportTickets;
import fourSome.model.Users;
import linhhqth08598.dao.SupportTicketMessagesDAO;
import linhhqth08598.dao.SupportTicketsDAO;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class SupportService {

    private final SupportTicketsDAO dao = new SupportTicketsDAO();
    private final SupportTicketMessagesDAO messagesDAO = new SupportTicketMessagesDAO();

    public List<Map<String, Object>> getBuildOptions(int userId) {
        List<Map<String, Object>> result = new ArrayList<>();
        try {
            List<JsonObject> owned = new ArrayList<>();
            for (JsonElement element : JsonTableAccess.rows("pc_builds")) {
                if (!element.isJsonObject()) continue;
                JsonObject row = element.getAsJsonObject();
                if (intValue(row, "user_id") == userId
                        && !"DELETED".equalsIgnoreCase(stringValue(row, "status"))) owned.add(row);
            }
            owned.sort((a, b) -> Integer.compare(intValue(b, "build_id"), intValue(a, "build_id")));
            for (JsonObject row : owned) {
                Map<String, Object> option = new LinkedHashMap<>();
                option.put("id", intValue(row, "build_id"));
                option.put("name", stringValue(row, "build_name"));
                option.put("totalPrice", numberValue(row, "total_price"));
                option.put("status", stringValue(row, "status"));
                result.add(option);
            }
        } catch (Exception e) {
            System.err.println("[SupportService.getBuildOptions] " + e.getMessage());
        }
        return result;
    }

    public List<Map<String, Object>> getCurrentPcOptions(int userId) {
        List<Map<String, Object>> result = new ArrayList<>();
        try {
            Map<Integer, String> partNames = new LinkedHashMap<>();
            for (JsonElement partElement : JsonTableAccess.rows("parts")) {
                if (!partElement.isJsonObject()) continue;
                JsonObject part = partElement.getAsJsonObject();
                partNames.put(intValue(part, "part_id"), stringValue(part, "part_name"));
            }
            List<JsonObject> owned = new ArrayList<>();
            for (JsonElement element : JsonTableAccess.rows("user_current_pcs")) {
                if (!element.isJsonObject()) continue;
                JsonObject row = element.getAsJsonObject();
                if (intValue(row, "user_id") == userId
                        && !"DELETED".equalsIgnoreCase(stringValue(row, "status"))) owned.add(row);
            }
            owned.sort((a, b) -> Integer.compare(intValue(b, "current_pc_id"), intValue(a, "current_pc_id")));
            String[] keys = {"current_cpu_id", "current_mainboard_id", "current_ram_id",
                "current_vga_id", "current_storage_id", "current_psu_id", "current_case_id"};
            for (JsonObject row : owned) {
                List<String> names = new ArrayList<>();
                for (String key : keys) {
                    int partId = intValue(row, key);
                    String partName = partNames.get(partId);
                    if (partName != null && !partName.isBlank()) names.add(partName);
                }
                Map<String, Object> option = new LinkedHashMap<>();
                option.put("id", intValue(row, "current_pc_id"));
                option.put("status", stringValue(row, "status"));
                option.put("createdAt", stringValue(row, "created_at"));
                option.put("label", names.isEmpty() ? "PC đã lưu" : String.join(" / ", names));
                option.put("upgradeBudget", numberValue(row, "upgrade_budget"));
                result.add(option);
            }
        } catch (Exception e) {
            System.err.println("[SupportService.getCurrentPcOptions] " + e.getMessage());
        }
        return result;
    }

    public boolean ownsBuild(int userId, int buildId) {
        try {
            JsonObject row = JsonTableAccess.find(JsonTableAccess.rows("pc_builds"), "build_id", buildId);
            return row != null && intValue(row, "user_id") == userId
                    && !"DELETED".equalsIgnoreCase(stringValue(row, "status"));
        } catch (Exception e) {
            System.err.println("[SupportService.ownsBuild] " + e.getMessage());
            return false;
        }
    }

    public boolean ownsCurrentPc(int userId, int currentPcId) {
        try {
            JsonObject row = JsonTableAccess.find(JsonTableAccess.rows("user_current_pcs"), "current_pc_id", currentPcId);
            return row != null && intValue(row, "user_id") == userId
                    && !"DELETED".equalsIgnoreCase(stringValue(row, "status"));
        } catch (Exception e) {
            System.err.println("[SupportService.ownsCurrentPc] " + e.getMessage());
            return false;
        }
    }

    private static int intValue(JsonObject row, String key) {
        try { return row != null && row.has(key) && !row.get(key).isJsonNull() ? row.get(key).getAsInt() : 0; }
        catch (Exception ignored) { return 0; }
    }

    private static double numberValue(JsonObject row, String key) {
        try { return row != null && row.has(key) && !row.get(key).isJsonNull() ? row.get(key).getAsDouble() : 0d; }
        catch (Exception ignored) { return 0d; }
    }

    private static String stringValue(JsonObject row, String key) {
        try { return row != null && row.has(key) && !row.get(key).isJsonNull() ? row.get(key).getAsString() : ""; }
        catch (Exception ignored) { return ""; }
    }

    private List<String> getUserRoleCodes(int userId) {
        List<String> codes = new ArrayList<>();
        try {
            Map<Integer, String> roleById = new LinkedHashMap<>();
            for (JsonElement e : JsonTableAccess.rows("roles")) {
                if (e != null && e.isJsonObject()) {
                    JsonObject role = e.getAsJsonObject();
                    roleById.put(intValue(role, "role_id"), stringValue(role, "role_code"));
                }
            }
            for (JsonElement e : JsonTableAccess.rows("user_roles")) {
                if (e == null || !e.isJsonObject()) continue;
                JsonObject link = e.getAsJsonObject();
                if (intValue(link, "user_id") != userId || !"ACTIVE".equalsIgnoreCase(stringValue(link, "status"))) continue;
                String code = roleById.get(intValue(link, "role_id"));
                if (code != null && !code.isBlank() && !codes.contains(code)) codes.add(code.toUpperCase(java.util.Locale.ROOT));
            }
        } catch (Exception ex) {
            System.err.println("[SupportService.getUserRoleCodes] " + ex.getMessage());
        }
        return codes;
    }

    private String getUserDisplayName(int userId) {
        try {
            for (JsonElement e : JsonTableAccess.rows("users")) {
                if (e != null && e.isJsonObject()) {
                    JsonObject user = e.getAsJsonObject();
                    if (intValue(user, "user_id") == userId) {
                        String name = stringValue(user, "full_name");
                        if (!name.isBlank()) return name;
                    }
                }
            }
        } catch (Exception ex) {
            System.err.println("[SupportService.getUserDisplayName] " + ex.getMessage());
        }
        return "Người dùng";
    }

    private int getConsultantNumber(int userId) {
        try {
            Map<Integer, String> roleById = new LinkedHashMap<>();
            for (JsonElement e : JsonTableAccess.rows("roles")) {
                if (e != null && e.isJsonObject()) {
                    JsonObject role = e.getAsJsonObject();
                    roleById.put(intValue(role, "role_id"), stringValue(role, "role_code"));
                }
            }
            java.util.TreeSet<Integer> staffIds = new java.util.TreeSet<>();
            for (JsonElement e : JsonTableAccess.rows("user_roles")) {
                if (e == null || !e.isJsonObject()) continue;
                JsonObject link = e.getAsJsonObject();
                String code = roleById.get(intValue(link, "role_id"));
                if ("ACTIVE".equalsIgnoreCase(stringValue(link, "status"))
                        && code != null && List.of("ADMIN", "OWNER", "CONSULTANT").contains(code.toUpperCase(java.util.Locale.ROOT))) {
                    staffIds.add(intValue(link, "user_id"));
                }
            }
            int number = 0;
            for (Integer id : staffIds) {
                number++;
                if (id != null && id == userId) return number;
            }
        } catch (Exception ex) {
            System.err.println("[SupportService.getConsultantNumber] " + ex.getMessage());
        }
        return 1;
    }

    private String formatSenderName(Integer senderId, String senderType, String storedName) {
        int id = senderId == null ? 0 : senderId;
        String name = storedName == null || storedName.isBlank()
                ? (id > 0 ? getUserDisplayName(id) : "Người dùng") : storedName.trim();
        if ("STAFF".equalsIgnoreCase(senderType)) {
            return "#" + (id > 0 ? id : "?") + " - Nhân viên tư vấn số " + getConsultantNumber(id);
        }
        if (id <= 0) return name;
        List<String> roles = getUserRoleCodes(id);
        String role = null;
        for (String candidate : List.of("ADMIN", "OWNER", "CONSULTANT", "STAFF", "SALES", "WAREHOUSE", "TECHNICIAN", "CSKH")) {
            if (roles.contains(candidate)) { role = candidate; break; }
        }
        return (role == null ? "" : "[" + role + "] ") + "#" + id + " - " + name;
    }

    public String createTicket(int userId, String type, String subject, String content) {
        return createTicket(userId, type, subject, content, "NORMAL", null, null, null, null, null);
    }

    public String createTicket(int userId, String type, String subject, String content,
                               String priority, Integer requirementId, Integer currentPcId,
                               Integer orderId, Integer buildId, Integer partId) {
        if (subject == null || subject.trim().isEmpty()) {
            return "Vui lòng nhập tiêu đề!";
        }
        if (content == null || content.trim().isEmpty()) {
            return "Vui lòng nhập nội dung!";
        }
        if (buildId != null && !ownsBuild(userId, buildId)) {
            return "Build ID không tồn tại trong lịch sử cấu hình của bạn.";
        }
        if (currentPcId != null && !ownsCurrentPc(userId, currentPcId)) {
            return "Mã PC hiện tại không tồn tại trong lịch sử của bạn.";
        }

        String cleanPriority = (priority == null) ? "NORMAL" : priority.trim().toUpperCase();
        if (!"LOW".equals(cleanPriority) && !"NORMAL".equals(cleanPriority) && !"HIGH".equals(cleanPriority)) {
            cleanPriority = "NORMAL";
        }

        SupportTickets ticket = new SupportTickets();
        String ticketCode = "TK-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        ticket.setTicketCode(ticketCode);
        ticket.setUserId(userId);
        ticket.setTicketType(type);
        ticket.setSubject(subject.trim());
        ticket.setContent(content.trim());
        ticket.setPriority(cleanPriority);
        ticket.setRequirementId(requirementId);
        ticket.setCurrentPcId(currentPcId);
        ticket.setOrderId(orderId);
        ticket.setBuildId(buildId);
        ticket.setPartId(partId);

        if (dao.insertTicket(ticket)) {
            return null;
        }
        return "Lỗi hệ thống khi gửi yêu cầu!";
    }

    public SupportTickets findTicket(int ticketId) {
        return dao.findById(ticketId);
    }

    public com.google.gson.JsonArray messagesJson(int ticketId) {
        com.google.gson.JsonArray out = new com.google.gson.JsonArray();
        SupportTickets ticket = dao.findById(ticketId);
        if (ticket != null && ticket.getContent() != null && !ticket.getContent().isBlank()) {
            com.google.gson.JsonObject first = new com.google.gson.JsonObject();
            first.addProperty("messageId", 0); first.addProperty("senderId", ticket.getUserId());
            first.addProperty("senderType", "CUSTOMER"); first.addProperty("senderName", formatSenderName(ticket.getUserId(), "CUSTOMER", ""));
            first.addProperty("message", ticket.getContent()); first.add("attachmentUrl", com.google.gson.JsonNull.INSTANCE);
            first.addProperty("createdAt", ticket.getCreatedAt() == null ? 0L : ticket.getCreatedAt().getTime());
            out.add(first);
        }
        for (SupportTicketMessages m : getMessagesByTicketId(ticketId)) {
            com.google.gson.JsonObject row = new com.google.gson.JsonObject();
            row.addProperty("messageId", m.getMessageId());
            row.addProperty("senderId", m.getSenderId());
            row.addProperty("senderType", m.getSenderType());
            row.addProperty("senderName", formatSenderName(m.getSenderId(), m.getSenderType(), m.getSenderName()));
            row.addProperty("message", m.getMessage());
            row.addProperty("attachmentUrl", m.getAttachmentUrl());
            row.addProperty("createdAt", m.getCreatedAt() == null ? 0L : m.getCreatedAt().getTime());
            out.add(row);
        }
        return out;
    }
    public List<SupportTickets> getUserTickets(int userId) {
        return dao.getByUserId(userId);
    }

    public List<SupportTickets> getAllTicketsForAdmin() {
        return dao.getAllTicketsForAdmin();
    }

    public List<SupportTicketMessages> getMessagesByTicketId(int ticketId) {
        return messagesDAO.getByTicketId(ticketId);
    }

    public String getLatestCustomerMessage(SupportTickets ticket) {
        if (ticket == null || ticket.getTicketId() == null) return "";
        String latest = ticket.getContent() == null ? "" : ticket.getContent().trim();
        java.util.Date latestAt = ticket.getCreatedAt();
        for (SupportTicketMessages message : messagesDAO.getByTicketId(ticket.getTicketId())) {
            if (message == null || "STAFF".equalsIgnoreCase(message.getSenderType())
                    || message.getMessage() == null || message.getMessage().isBlank()) continue;
            java.util.Date created = message.getCreatedAt();
            if (latestAt == null || (created != null && !created.before(latestAt))) {
                latest = message.getMessage().trim();
                if (created != null) latestAt = created;
            }
        }
        latest = latest.replaceAll("\\s+", " ");
        return latest.length() > 150 ? latest.substring(0, 147) + "..." : latest;
    }

    public Map<Integer, List<SupportTicketMessages>> getMessagesMapForTickets(List<SupportTickets> tickets) {
        Map<Integer, List<SupportTicketMessages>> result = new LinkedHashMap<>();
        if (tickets == null || tickets.isEmpty()) {
            return result;
        }
        List<Integer> ids = new ArrayList<>();
        for (SupportTickets t : tickets) {
            if (t != null && t.getTicketId() != null) {
                ids.add(t.getTicketId());
                result.putIfAbsent(t.getTicketId(), new ArrayList<>());
            }
        }
        Map<Integer, List<SupportTicketMessages>> loaded = messagesDAO.getMessagesByTicketIds(ids);
        for (Map.Entry<Integer, List<SupportTicketMessages>> entry : loaded.entrySet()) {
            for (SupportTicketMessages message : entry.getValue()) {
                message.setSenderName(formatSenderName(message.getSenderId(), message.getSenderType(), message.getSenderName()));
            }
        }
        result.putAll(loaded);
        return result;
    }

    public String addTicketMessage(int ticketId, int senderId, String message, String attachmentUrl, boolean isAdmin) {
        return addTicketMessage(ticketId, senderId, message, attachmentUrl, isAdmin, (isAdmin ? "Nhân viên #" : "Khách hàng #") + senderId);
    }

    public String addTicketMessage(int ticketId, int senderId, String message, String attachmentUrl, boolean isAdmin, String senderName) {
        if (ticketId <= 0) {
            return "Ticket không hợp lệ!";
        }
        if (message == null || message.trim().isEmpty()) {
            return "Vui lòng nhập nội dung tin nhắn!";
        }
        SupportTickets ticket = dao.findById(ticketId);
        if (ticket == null) {
            return "Ticket không tồn tại!";
        }
        if (!isAdmin && ticket.getUserId() != null && ticket.getUserId() != senderId) {
            return "Bạn không có quyền gửi tin nhắn vào ticket này!";
        }
        if (!messagesDAO.insertMessage(ticketId, senderId, message.trim(), attachmentUrl, isAdmin ? "STAFF" : "CUSTOMER", senderName)) {
            String detail = messagesDAO.getLastError();
            return "Không thể gửi tin nhắn hỗ trợ!" + (detail == null || detail.isBlank() ? "" : " (" + detail + ")");
        }
        if (isAdmin) {
            Integer assignee = ticket.getAssignedStaffId() != null ? ticket.getAssignedStaffId() : senderId;
            dao.updateTicketProcessing(ticketId, "IN_PROGRESS", assignee, true);
        } else if ("CLOSED".equalsIgnoreCase(ticket.getStatus()) || "RESOLVED".equalsIgnoreCase(ticket.getStatus())) {
            dao.updateTicketProcessing(ticketId, "IN_PROGRESS", ticket.getAssignedStaffId(), ticket.getAssignedStaffId() != null);
        }
        return null;
    }

    public String releaseTicketAssignment(int ticketId, Users actor) {
        if (actor == null || actor.getUserId() == null) return "Bạn chưa đăng nhập!";
        SupportTickets ticket = dao.findById(ticketId);
        if (ticket == null) return "Ticket không tồn tại!";
        if (ticket.getAssignedStaffId() == null || !ticket.getAssignedStaffId().equals(actor.getUserId())) {
            return "Chỉ nhân viên đang phụ trách mới có thể rời phụ trách ticket này.";
        }
        if (!dao.updateTicketProcessing(ticketId, "IN_PROGRESS", null, true)) {
            return "Không thể trả ticket về danh sách chung.";
        }
        new AuditLogService().logAction(actor.getUserId(), "RELEASE_SUPPORT_TICKET", "support_tickets", ticketId,
                "Nhân viên #" + actor.getUserId() + " đã rời phụ trách ticket; ticket trở lại danh sách chung.");
        return null;
    }

    public String processTicket(int ticketId, String status, Users adminUser) {
        return processTicket(ticketId, status, null, false, adminUser);
    }

    public String processTicket(int ticketId, String status, Integer assignedStaffId, boolean updateAssignee, Users adminUser) {
        if (adminUser == null) {
            return "Bạn chưa đăng nhập!";
        }
        if (!"OPEN".equals(status) && !"IN_PROGRESS".equals(status) && !"RESOLVED".equals(status) && !"CLOSED".equals(status)) {
            return "Trạng thái không hợp lệ!";
        }

        Integer effectiveStaffId = assignedStaffId;
        boolean effectiveUpdateAssignee = updateAssignee;
        if (!effectiveUpdateAssignee && ("IN_PROGRESS".equals(status) || "RESOLVED".equals(status))) {
            SupportTickets existing = dao.findById(ticketId);
            if (existing != null && existing.getAssignedStaffId() == null) {
                effectiveStaffId = adminUser.getUserId();
                effectiveUpdateAssignee = true;
            }
        }

        if (dao.updateTicketProcessing(ticketId, status, effectiveStaffId, effectiveUpdateAssignee)) {
            AuditLogService auditLogService = new AuditLogService();
            auditLogService.logAction(adminUser.getUserId(), "UPDATE_TICKET_STATUS", "support_tickets", ticketId,
                "Admin " + adminUser.getEmail() + " đã chuyển trạng thái ticket thành: " + status
                + (effectiveUpdateAssignee ? (", nhân viên tiếp nhận #" + (effectiveStaffId != null ? effectiveStaffId : "bỏ gán")) : ""));
            return null;
        }
        return "Lỗi cập nhật trạng thái!";
    }
}
