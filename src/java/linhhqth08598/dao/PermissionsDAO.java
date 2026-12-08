package linhhqth08598.dao;

import fourSome.model.Permissions;
import fourSome.util.JsonTableAccess;
import java.util.List;
import java.util.ArrayList;

/** JSON-backed implementation; reads permissions.json from the configured private GitHub repository. */
public class PermissionsDAO {
    public List<Permissions> getAll() {
        try {
            List<Permissions> result = JsonTableAccess.listActive("permissions", Permissions.class);
            return result;
        } catch (Exception ex) {
            System.err.println("[PermissionsDAO.getAll] " + ex.getMessage());
            return new ArrayList<>();
        }
    }
}