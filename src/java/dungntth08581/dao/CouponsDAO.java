package dungntth08581.dao;

import fourSome.model.Coupons;
import fourSome.util.JsonTableAccess;
import java.util.List;
import java.util.ArrayList;

/** JSON-backed implementation; reads coupons.json from the configured private GitHub repository. */
public class CouponsDAO {
    public List<Coupons> getAll() {
        try {
            List<Coupons> result = JsonTableAccess.list("coupons", Coupons.class);
            return result;
        } catch (Exception ex) {
            System.err.println("[CouponsDAO.getAll] " + ex.getMessage());
            return new ArrayList<>();
        }
    }
}