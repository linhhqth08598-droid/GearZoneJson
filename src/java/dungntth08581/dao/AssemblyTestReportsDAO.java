package dungntth08581.dao;

import fourSome.model.AssemblyTestReports;
import fourSome.util.JsonTableAccess;
import java.util.List;
import java.util.ArrayList;

/** JSON-backed implementation; reads assembly_test_reports.json from the configured private GitHub repository. */
public class AssemblyTestReportsDAO {
    public List<AssemblyTestReports> getAll() {
        try {
            List<AssemblyTestReports> result = JsonTableAccess.list("assembly_test_reports", AssemblyTestReports.class);
            return result;
        } catch (Exception ex) {
            System.err.println("[AssemblyTestReportsDAO.getAll] " + ex.getMessage());
            return new ArrayList<>();
        }
    }
}