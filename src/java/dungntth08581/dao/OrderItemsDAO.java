package dungntth08581.dao;

import fourSome.model.OrderItems;
import fourSome.util.JsonTableAccess;
import java.util.List;
import java.util.ArrayList;

/** JSON-backed implementation; reads order_items.json from the configured private GitHub repository. */
public class OrderItemsDAO {
    public List<OrderItems> getAll() {
        try {
            List<OrderItems> result = JsonTableAccess.list("order_items", OrderItems.class);
            return result;
        } catch (Exception ex) {
            System.err.println("[OrderItemsDAO.getAll] " + ex.getMessage());
            return new ArrayList<>();
        }
    }
}