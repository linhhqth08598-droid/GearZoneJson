package khanhnb08894.dao;

import fourSome.model.SupplierReturns;
import fourSome.util.JsonTableAccess;
import java.util.List;
import java.util.ArrayList;

/** JSON-backed implementation; reads supplier_returns.json from the configured private GitHub repository. */
public class SupplierReturnsDAO {
    public List<SupplierReturns> getAll() {
        try {
            List<SupplierReturns> result = JsonTableAccess.list("supplier_returns", SupplierReturns.class);
        result.sort((a,b) -> Integer.compare(b.getSupplierReturnId(), a.getSupplierReturnId()));
            return result;
        } catch (Exception ex) {
            System.err.println("[SupplierReturnsDAO.getAll] " + ex.getMessage());
            return new ArrayList<>();
        }
    }
}