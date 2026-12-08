package khanhnb08894.dao;

import fourSome.model.Games;
import fourSome.util.JsonTableAccess;
import java.util.List;
import java.util.ArrayList;

/** JSON-backed implementation; reads games.json from the configured private GitHub repository. */
public class GamesDAO {
    public List<Games> getAll() {
        try {
            List<Games> result = JsonTableAccess.list("games", Games.class);
            return result;
        } catch (Exception ex) {
            System.err.println("[GamesDAO.getAll] " + ex.getMessage());
            return new ArrayList<>();
        }
    }
}