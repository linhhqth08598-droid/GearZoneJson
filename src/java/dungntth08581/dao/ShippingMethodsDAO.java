package dungntth08581.dao;

import fourSome.model.ShippingMethods;
import fourSome.util.JsonTableAccess;
import java.util.List;
import java.util.ArrayList;

/** JSON-backed implementation; reads shipping_methods.json from the configured private GitHub repository. */
public class ShippingMethodsDAO {
    public List<ShippingMethods> getAll() {
        try {
            List<ShippingMethods> result = JsonTableAccess.list("shipping_methods", ShippingMethods.class);
            return result;
        } catch (Exception ex) {
            System.err.println("[ShippingMethodsDAO.getAll] " + ex.getMessage());
            return new ArrayList<>();
        }
    }
}