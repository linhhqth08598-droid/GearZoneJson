package linhhqth08598.dao;

import fourSome.model.PartReviewImages;
import fourSome.util.JsonTableAccess;
import java.util.List;
import java.util.ArrayList;

/** JSON-backed implementation; reads part_review_images.json from the configured private GitHub repository. */
public class PartReviewImagesDAO {
    public List<PartReviewImages> getAll() {
        try {
            List<PartReviewImages> result = JsonTableAccess.list("part_review_images", PartReviewImages.class);
            return result;
        } catch (Exception ex) {
            System.err.println("[PartReviewImagesDAO.getAll] " + ex.getMessage());
            return new ArrayList<>();
        }
    }
}