package dungntth08581.dao;

import fourSome.model.Payments;
import fourSome.util.JsonTableAccess;
import java.util.List;
import java.util.ArrayList;

/** JSON-backed implementation; reads payments.json from the configured private GitHub repository. */
public class PaymentsDAO {
    public List<Payments> getAll() {
        try {
            List<Payments> result = JsonTableAccess.list("payments", Payments.class);
            return result;
        } catch (Exception ex) {
            System.err.println("[PaymentsDAO.getAll] " + ex.getMessage());
            return new ArrayList<>();
        }
    }
}