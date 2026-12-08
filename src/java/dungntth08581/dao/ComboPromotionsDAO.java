package dungntth08581.dao;

import fourSome.model.ComboPromotions;
import fourSome.util.JsonTableAccess;
import java.util.List;
import java.util.ArrayList;

/** JSON-backed implementation; reads combo_promotions.json from the configured private GitHub repository. */
public class ComboPromotionsDAO {
    public List<ComboPromotions> getAll() {
        try {
            List<ComboPromotions> result = JsonTableAccess.list("combo_promotions", ComboPromotions.class);
            return result;
        } catch (Exception ex) {
            System.err.println("[ComboPromotionsDAO.getAll] " + ex.getMessage());
            return new ArrayList<>();
        }
    }
}