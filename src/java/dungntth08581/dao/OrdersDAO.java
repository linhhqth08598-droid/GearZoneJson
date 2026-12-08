package dungntth08581.dao;

import fourSome.model.Orders;
import fourSome.util.JsonTableAccess;
import java.util.List;
import java.util.ArrayList;

/** JSON-backed implementation; reads orders.json from the configured private GitHub repository. */
public class OrdersDAO {
    public List<Orders> getAll() {
        try {
            List<Orders> result = JsonTableAccess.list("orders", Orders.class);
            return result;
        } catch (Exception ex) {
            System.err.println("[OrdersDAO.getAll] " + ex.getMessage());
            return new ArrayList<>();
        }
    }
}