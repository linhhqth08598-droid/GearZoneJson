package dungntth08581.dao;

import fourSome.model.Promotions;
import fourSome.util.JsonTableAccess;
import java.util.List;
import java.util.ArrayList;

/** JSON-backed implementation; reads promotions.json from the configured private GitHub repository. */
public class PromotionsDAO {
    public List<Promotions> getAll() {
        try {
            List<Promotions> result = JsonTableAccess.list("promotions", Promotions.class);
            return result;
        } catch (Exception ex) {
            System.err.println("[PromotionsDAO.getAll] " + ex.getMessage());
            return new ArrayList<>();
        }
    }
}