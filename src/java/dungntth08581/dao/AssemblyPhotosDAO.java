package dungntth08581.dao;

import fourSome.model.AssemblyPhotos;
import fourSome.util.JsonTableAccess;
import java.util.List;
import java.util.ArrayList;

/** JSON-backed implementation; reads assembly_photos.json from the configured private GitHub repository. */
public class AssemblyPhotosDAO {
    public List<AssemblyPhotos> getAll() {
        try {
            List<AssemblyPhotos> result = JsonTableAccess.list("assembly_photos", AssemblyPhotos.class);
            return result;
        } catch (Exception ex) {
            System.err.println("[AssemblyPhotosDAO.getAll] " + ex.getMessage());
            return new ArrayList<>();
        }
    }
}