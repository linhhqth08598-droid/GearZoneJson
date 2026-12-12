package dungntth08581.dao;

import com.google.gson.*;
import fourSome.model.WarrantyClaims;
import fourSome.util.JsonTableAccess;
import java.util.*;

public class WarrantyClaimsDAO {

    public List<WarrantyClaims> getAll() {
        List<WarrantyClaims> result = new ArrayList<>();
        try {
            for (JsonElement element : JsonTableAccess.rows("warranty_claims")) {
                if (!element.isJsonObject()) continue;
                JsonObject row = element.getAsJsonObject();
                try {
                    WarrantyClaims claim = new WarrantyClaims();
                    claim.setClaimId(intValue(row, "claim_id"));
                    claim.setWarrantyId(intValue(row, "warranty_id"));
                    claim.setUserId(intValue(row, "user_id"));
                    claim.setFaultDescription(stringValue(row, "fault_description"));
                    claim.setStatus(stringValue(row, "status"));
                    claim.setRejectionReason(stringValue(row, "rejection_reason"));
                    claim.setReceivedCondition(stringValue(row, "received_condition"));
                    claim.setServiceCenterName(stringValue(row, "service_center_name"));
                    claim.setHandledBy(intValue(row, "handled_by"));
                    claim.setResolutionNote(stringValue(row, "resolution_note"));
                    claim.setReplacementSerialNumber(stringValue(row, "replacement_serial_number"));
                    claim.setCompletedAt(parseDate(stringValue(row, "completed_at")));
                    claim.setCreatedAt(parseDate(stringValue(row, "created_at")));
                    result.add(claim);
                } catch (Exception rowError) {
                    System.err.println("[WarrantyClaimsDAO.getAll] Skip malformed row: " + rowError.getMessage());
                }
            }
            result.sort(Comparator.comparing(WarrantyClaims::getCreatedAt,
                    Comparator.nullsLast(Comparator.reverseOrder())));
        } catch (Exception e) {
            System.err.println("[WarrantyClaimsDAO.getAll] " + e.getMessage());
        }
        return result;
    }

    private static Date parseDate(String value) {
        if (value == null || value.isBlank()) return null;
        try { return Date.from(java.time.Instant.parse(value)); } catch (Exception ignored) { }
        try { return Date.from(java.time.OffsetDateTime.parse(value).toInstant()); } catch (Exception ignored) { }
        try { return Date.from(java.time.LocalDateTime.parse(value).atZone(java.time.ZoneId.systemDefault()).toInstant()); } catch (Exception ignored) { }
        for (String pattern : new String[]{"yyyy-MM-dd'T'HH:mm:ss.SSS", "yyyy-MM-dd'T'HH:mm:ss", "yyyy-MM-dd"}) {
            try {
                java.text.SimpleDateFormat format = new java.text.SimpleDateFormat(pattern, Locale.ROOT);
                format.setLenient(false);
                return format.parse(value);
            } catch (Exception ignored) { }
        }
        return null;
    }

    private JsonObject byId(JsonArray rows, String idColumn, Integer id) {
        if (rows == null || id == null) return null;
        for (JsonElement element : rows) {
            if (element == null || !element.isJsonObject()) continue;
            JsonObject row = element.getAsJsonObject();
            Integer value = intValue(row, idColumn);
            if (id.equals(value)) return row;
        }
        return null;
    }

    private static Integer intValue(JsonObject row, String key) {
        try {
            return row != null && row.has(key) && !row.get(key).isJsonNull()
                    ? row.get(key).getAsInt() : null;
        } catch (Exception ignored) {
            return null;
        }
    }

    private static String stringValue(JsonObject row, String key) {
        try {
            return row != null && row.has(key) && !row.get(key).isJsonNull()
                    ? row.get(key).getAsString() : null;
        } catch (Exception ignored) {
            return null;
        }
    }

    public WarrantyClaims findById(int id) {
        for (WarrantyClaims claim : getAll()) {
            if (claim.getClaimId() != null && claim.getClaimId() == id) return claim;
        }
        return null;
    }

    public boolean hasActiveClaim(int warrantyId) {
        try {
            for (JsonElement element : JsonTableAccess.rows("warranty_claims")) {
                if (!element.isJsonObject()) continue;
                JsonObject row = element.getAsJsonObject();
                if (!Objects.equals(intValue(row, "warranty_id"), warrantyId)) continue;
                String status = stringValue(row, "status");
                if (status == null || !Set.of("COMPLETED", "REJECTED", "CANCELLED").contains(status.toUpperCase(Locale.ROOT))) {
                    return true;
                }
            }
        } catch (Exception e) {
            System.err.println("[WarrantyClaimsDAO.hasActiveClaim] " + e.getMessage());
        }
        return false;
    }

    /**
     * Ghép đúng khóa chính của từng bảng:
     * warranty_id, part_id, user_id. Không dùng nhầm claim_id cho các bảng liên quan.
     */
    public List<HashMap<String, Object>> findWithDetails(Integer userId, String status) {
        List<HashMap<String, Object>> result = new ArrayList<>();
        JsonArray warranties;
        JsonArray parts;
        JsonArray users;
        JsonArray brands;
        JsonArray categories;
        JsonArray orders;
        try {
            warranties = JsonTableAccess.rows("e_warranties");
            parts = JsonTableAccess.rows("parts");
            users = JsonTableAccess.rows("users");
            brands = JsonTableAccess.rows("brands");
            categories = JsonTableAccess.rows("categories");
            orders = JsonTableAccess.rows("orders");
        } catch (Exception loadError) {
            System.err.println("[WarrantyClaimsDAO.findWithDetails] Cannot load related JSON tables: " + loadError.getMessage());
            return result;
        }

        for (WarrantyClaims claim : getAll()) {
            try {
                if (userId != null && !userId.equals(claim.getUserId())) continue;
                if (status != null && !status.isBlank()
                        && !status.equalsIgnoreCase(claim.getStatus())) continue;

                JsonObject warranty = byId(warranties, "warranty_id", claim.getWarrantyId());
                if (warranty == null) {
                    System.err.println("[WarrantyClaimsDAO] Missing e_warranties row for claim #" + claim.getClaimId());
                    continue;
                }

                JsonObject part = byId(parts, "part_id", intValue(warranty, "part_id"));
                JsonObject brand = part == null ? null : byId(brands, "brand_id", intValue(part, "brand_id"));
                JsonObject category = part == null ? null : byId(categories, "category_id", intValue(part, "category_id"));
                JsonObject order = byId(orders, "order_id", intValue(warranty, "order_id"));
                JsonObject customer = byId(users, "user_id", claim.getUserId());
                JsonObject handler = byId(users, "user_id", claim.getHandledBy());

                HashMap<String, Object> row = new HashMap<>();
                row.put("claimId", claim.getClaimId());
                row.put("warrantyId", claim.getWarrantyId());
                row.put("orderId", intValue(warranty, "order_id"));
                row.put("warrantyCode", stringValue(warranty, "warranty_code"));
                row.put("serialNumber", stringValue(warranty, "serial_number"));
                row.put("startDate", parseDate(stringValue(warranty, "start_date")));
                row.put("endDate", parseDate(stringValue(warranty, "end_date")));
                row.put("partName", stringValue(part, "part_name"));
                row.put("productCode", stringValue(part, "product_code"));
                row.put("categoryId", intValue(part, "category_id"));
                row.put("categoryName", stringValue(category, "category_name"));
                row.put("brandId", intValue(part, "brand_id"));
                row.put("brandName", stringValue(brand, "brand_name"));
                row.put("warrantyPolicy", stringValue(brand, "warranty_policy"));
                row.put("warrantyExclusions", stringValue(brand, "warranty_exclusions"));
                row.put("warrantyServiceCenter", stringValue(brand, "warranty_service_center"));
                row.put("orderCode", stringValue(order, "order_code"));
                row.put("purchaseDate", parseDate(stringValue(order, "created_at")));
                row.put("userId", claim.getUserId());
                row.put("customerName", stringValue(customer, "full_name"));
                row.put("customerPhone", stringValue(customer, "phone_number"));
                row.put("faultDescription", claim.getFaultDescription());
                row.put("status", claim.getStatus());
                row.put("rejectionReason", claim.getRejectionReason());
                row.put("receivedCondition", claim.getReceivedCondition());
                row.put("serviceCenterName", claim.getServiceCenterName());
                row.put("handledBy", claim.getHandledBy());
                row.put("handlerName", stringValue(handler, "full_name"));
                row.put("resolutionNote", claim.getResolutionNote());
                row.put("replacementSerialNumber", claim.getReplacementSerialNumber());
                row.put("completedAt", claim.getCompletedAt());
                row.put("createdAt", claim.getCreatedAt());
                for (JsonElement rawElement : JsonTableAccess.rows("warranty_claims")) {
                    if (!rawElement.isJsonObject()) continue;
                    JsonObject raw = rawElement.getAsJsonObject();
                    if (!Objects.equals(intValue(raw, "claim_id"), claim.getClaimId())) continue;
                    row.put("faultCategory", stringValue(raw, "fault_category"));
                    row.put("faultNotes", stringValue(raw, "fault_notes"));
                    row.put("appointmentMethod", stringValue(raw, "appointment_method"));
                    row.put("appointmentDate", stringValue(raw, "appointment_date"));
                    row.put("appointmentSlot", stringValue(raw, "appointment_slot"));
                    row.put("policyConfirmed", Boolean.TRUE.equals(raw.has("policy_confirmed") ? raw.get("policy_confirmed").getAsBoolean() : Boolean.FALSE));
                    break;
                }
                String originalSerial = null;
                for (JsonElement rawElement : JsonTableAccess.rows("warranty_claims")) {
                    if (!rawElement.isJsonObject()) continue;
                    JsonObject raw = rawElement.getAsJsonObject();
                    if (Objects.equals(intValue(raw, "claim_id"), claim.getClaimId())) {
                        originalSerial = stringValue(raw, "original_serial_number");
                        break;
                    }
                }
                if ((originalSerial == null || originalSerial.isBlank())
                        && claim.getReplacementSerialNumber() != null && !claim.getReplacementSerialNumber().isBlank()) {
                    java.util.regex.Pattern oldSerialPattern = java.util.regex.Pattern.compile("Thu hồi Serial lỗi (.+?) [(]DAMAGED[)]");
                    for (JsonElement txElement : JsonTableAccess.rows("inventory_transactions")) {
                        if (!txElement.isJsonObject()) continue;
                        JsonObject tx = txElement.getAsJsonObject();
                        if (!"WARRANTY".equalsIgnoreCase(stringValue(tx, "reference_type"))
                                || !Objects.equals(intValue(tx, "reference_id"), claim.getClaimId())) continue;
                        java.util.regex.Matcher matcher = oldSerialPattern.matcher(String.valueOf(stringValue(tx, "reason")));
                        if (matcher.find()) { originalSerial = matcher.group(1).trim(); break; }
                    }
                }
                if (originalSerial != null && !originalSerial.isBlank()) {
                    row.put("originalSerialNumber", originalSerial);
                    row.put("serialNumber", originalSerial);
                }
                result.add(row);
            } catch (Exception rowError) {
                System.err.println("[WarrantyClaimsDAO.findWithDetails] Claim #"
                        + claim.getClaimId() + ": " + rowError.getMessage());
            }
        }
        return result;
    }

    public int insert(WarrantyClaims claim) {
        try {
            JsonArray rows = JsonTableAccess.rows("warranty_claims");
            JsonObject row = new JsonObject();
            int id = JsonTableAccess.nextId(rows, "claim_id");
            row.addProperty("claim_id", id);
            row.addProperty("warranty_id", claim.getWarrantyId());
            row.addProperty("user_id", claim.getUserId());
            row.addProperty("fault_description", claim.getFaultDescription());
            row.addProperty("status", claim.getStatus());
            nullable(row, "created_at", claim.getCreatedAt());
            rows.add(row);
            JsonTableAccess.save("warranty_claims", rows, "Create warranty claim");
            return id;
        } catch (Exception e) {
            throw new IllegalStateException("Không thể lưu yêu cầu bảo hành vào JSON.", e);
        }
    }

    public boolean update(WarrantyClaims claim) {
        try {
            JsonArray rows = JsonTableAccess.rows("warranty_claims");
            JsonObject row = byId(rows, "claim_id", claim.getClaimId());
            if (row == null) return false;
            row.addProperty("status", claim.getStatus());
            nullable(row, "rejection_reason", claim.getRejectionReason());
            nullable(row, "received_condition", claim.getReceivedCondition());
            nullable(row, "service_center_name", claim.getServiceCenterName());
            nullable(row, "handled_by", claim.getHandledBy());
            nullable(row, "resolution_note", claim.getResolutionNote());
            nullable(row, "replacement_serial_number", claim.getReplacementSerialNumber());
            nullable(row, "completed_at", claim.getCompletedAt());
            JsonTableAccess.save("warranty_claims", rows, "Update warranty claim");
            return true;
        } catch (Exception e) {
            throw new IllegalStateException("Không thể cập nhật yêu cầu bảo hành trong JSON.", e);
        }
    }

    private static void nullable(JsonObject row, String key, Object value) {
        if (value == null) {
            row.add(key, JsonNull.INSTANCE);
        } else if (value instanceof Date date) {
            row.addProperty(key, new java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS").format(date));
        } else if (value instanceof Number number) {
            row.addProperty(key, number);
        } else {
            row.addProperty(key, String.valueOf(value));
        }
    }
}
