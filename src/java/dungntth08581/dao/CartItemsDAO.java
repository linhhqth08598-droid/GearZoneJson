package dungntth08581.dao;

import fourSome.model.CartItems;
import fourSome.util.JsonTableAccess;
import java.util.List;
import java.util.ArrayList;

/** JSON-backed implementation; reads cart_items.json from the configured private GitHub repository. */
public class CartItemsDAO {
    public List<CartItems> getAll() {
        try {
            List<CartItems> result = JsonTableAccess.list("cart_items", CartItems.class);
            return result;
        } catch (Exception ex) {
            System.err.println("[CartItemsDAO.getAll] " + ex.getMessage());
            return new ArrayList<>();
        }
    }
}