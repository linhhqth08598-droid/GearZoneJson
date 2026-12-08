package khanhnb08894.dao;

import fourSome.model.CompatibilityConflictLogs;
import fourSome.util.JsonTableAccess;
import java.util.List;
import java.util.ArrayList;

/** JSON-backed implementation; reads compatibility_conflict_logs.json from the configured private GitHub repository. */
public class CompatibilityConflictLogsDAO {
    public List<CompatibilityConflictLogs> getAll() {
        try {
            List<CompatibilityConflictLogs> result = JsonTableAccess.list("compatibility_conflict_logs", CompatibilityConflictLogs.class);
            return result;
        } catch (Exception ex) {
            System.err.println("[CompatibilityConflictLogsDAO.getAll] " + ex.getMessage());
            return new ArrayList<>();
        }
    }
}