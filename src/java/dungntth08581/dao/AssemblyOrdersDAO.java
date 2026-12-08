package dungntth08581.dao;

import fourSome.model.AssemblyOrders;
import fourSome.util.JsonTableAccess;
import java.util.List;
import java.util.ArrayList;

/** JSON-backed implementation; reads assembly_orders.json from the configured private GitHub repository. */
public class AssemblyOrdersDAO {
    public List<AssemblyOrders> getAll() {
        try {
            List<AssemblyOrders> result = JsonTableAccess.list("assembly_orders", AssemblyOrders.class);
            return result;
        } catch (Exception ex) {
            System.err.println("[AssemblyOrdersDAO.getAll] " + ex.getMessage());
            return new ArrayList<>();
        }
    }
}