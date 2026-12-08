package khanhnb08894.dao;

import fourSome.model.GameFpsBenchmarks;
import fourSome.util.JsonTableAccess;
import java.util.List;
import java.util.ArrayList;

/** JSON-backed implementation; reads game_fps_benchmarks.json from the configured private GitHub repository. */
public class GameFpsBenchmarksDAO {
    public List<GameFpsBenchmarks> getAll() {
        try {
            List<GameFpsBenchmarks> result = JsonTableAccess.list("game_fps_benchmarks", GameFpsBenchmarks.class);
            return result;
        } catch (Exception ex) {
            System.err.println("[GameFpsBenchmarksDAO.getAll] " + ex.getMessage());
            return new ArrayList<>();
        }
    }
}