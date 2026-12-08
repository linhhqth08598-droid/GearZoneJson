package khanhnb08894.dao;

import fourSome.model.InventoryTransactions;
import fourSome.util.JsonTableAccess;
import java.util.List;
import java.util.ArrayList;

/** JSON-backed implementation; reads inventory_transactions.json from the configured private GitHub repository. */
public class InventoryTransactionsDAO {
    public List<InventoryTransactions> getAll() {
        try {
            List<InventoryTransactions> result = JsonTableAccess.list("inventory_transactions", InventoryTransactions.class);
            return result;
        } catch (Exception ex) {
            System.err.println("[InventoryTransactionsDAO.getAll] " + ex.getMessage());
            return new ArrayList<>();
        }
    }
}