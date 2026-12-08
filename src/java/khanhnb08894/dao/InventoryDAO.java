package khanhnb08894.dao;

import fourSome.model.Inventory;
import fourSome.util.JsonTableAccess;
import java.util.List;
import java.util.ArrayList;

/** JSON-backed implementation; reads inventory.json from the configured private GitHub repository. */
public class InventoryDAO {
    public List<Inventory> getAll() {
        try {
            List<Inventory> result = JsonTableAccess.list("inventory", Inventory.class);
            return result;
        } catch (Exception ex) {
            System.err.println("[InventoryDAO.getAll] " + ex.getMessage());
            return new ArrayList<>();
        }
    }
}