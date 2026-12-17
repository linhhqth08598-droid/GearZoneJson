package khanhnb08894.service;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import fourSome.model.GameFpsBenchmarks;
import fourSome.model.Games;
import fourSome.model.Parts;
import fourSome.util.JsonTableAccess;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import khanhnb08894.dao.GameFpsBenchmarksDAO;
import khanhnb08894.dao.GamesDAO;
import khanhnb08894.dao.PartsDAO;

/** Nghiệp vụ quản lý game và benchmark chỉ sử dụng JSON/RAM cache. */
public class GameService {
    private final GamesDAO gamesDAO = new GamesDAO();
    private final GameFpsBenchmarksDAO benchmarksDAO = new GameFpsBenchmarksDAO();
    private final PartsDAO partsDAO = new PartsDAO();

    private static String s(JsonObject o, String k) {
        return o.has(k) && !o.get(k).isJsonNull() ? o.get(k).getAsString() : null;
    }
    private static int i(JsonObject o, String k) {
        try { return o.has(k) && !o.get(k).isJsonNull() ? o.get(k).getAsInt() : 0; }
        catch (Exception e) { return 0; }
    }
    private static double d(JsonObject o, String k) {
        try { return o.has(k) && !o.get(k).isJsonNull() ? o.get(k).getAsDouble() : 0; }
        catch (Exception e) { return 0; }
    }
    public List<Games> getAllGames() { return gamesDAO.getAll(); }
    public List<Games> getActiveGames() {
        List<Games> a = new ArrayList<>();
        for (Games g : getAllGames()) if ("ACTIVE".equalsIgnoreCase(g.getStatus())) a.add(g);
        return a;
    }
    public Games findGameById(int id) {
        if (id <= 0) return null;
        for (Games g : getAllGames()) if (g.getGameId() != null && g.getGameId() == id) return g;
        return null;
    }
    private boolean partExists(int id) {
        if (id <= 0) return false;
        for (Parts p : partsDAO.getAllWithImages()) if (p.getPartId() != null && p.getPartId() == id) return true;
        return false;
    }
    private static boolean validResolution(String value) {
        return "1080p".equalsIgnoreCase(value) || "1440p".equalsIgnoreCase(value)
                || "4K".equalsIgnoreCase(value);
    }
    private static boolean validPreset(String value) {
        return "LOW".equalsIgnoreCase(value) || "MEDIUM".equalsIgnoreCase(value)
                || "HIGH".equalsIgnoreCase(value) || "ULTRA".equalsIgnoreCase(value);
    }

    public boolean saveGame(Games g) {
        if (g == null || g.getGameName() == null || g.getGameName().trim().isEmpty()) return false;
        if (g.getMinRamGb() == null || g.getMinRamGb() < 1
                || g.getRecommendedRamGb() == null || g.getRecommendedRamGb() < g.getMinRamGb()
                || g.getMinCpuScore() == null || g.getMinCpuScore() < 0
                || g.getRecommendedCpuScore() == null || g.getRecommendedCpuScore() < g.getMinCpuScore()
                || g.getMinGpuScore() == null || g.getMinGpuScore() < 0
                || g.getRecommendedGpuScore() == null || g.getRecommendedGpuScore() < g.getMinGpuScore()) return false;
        String status = g.getStatus() == null || g.getStatus().isBlank() ? "ACTIVE" : g.getStatus().trim().toUpperCase();
        if (!"ACTIVE".equals(status) && !"INACTIVE".equals(status)) return false;
        try {
            JsonArray a = JsonTableAccess.rows("games");
            JsonObject row = null;
            if (g.getGameId() != null && g.getGameId() > 0) {
                for (JsonElement e : a) if (e.isJsonObject() && i(e.getAsJsonObject(), "game_id") == g.getGameId()) {
                    row = e.getAsJsonObject(); break;
                }
                if (row == null) return false;
            } else {
                row = new JsonObject();
                row.addProperty("game_id", JsonTableAccess.nextId(a, "game_id"));
                a.add(row);
            }
            row.addProperty("game_name", g.getGameName().trim());
            put(row, "genre", trim(g.getGenre()));
            put(row, "cover_url", trim(g.getCoverUrl()));
            row.addProperty("min_ram_gb", g.getMinRamGb());
            row.addProperty("recommended_ram_gb", g.getRecommendedRamGb());
            row.addProperty("min_cpu_score", g.getMinCpuScore());
            row.addProperty("recommended_cpu_score", g.getRecommendedCpuScore());
            row.addProperty("min_gpu_score", g.getMinGpuScore());
            row.addProperty("recommended_gpu_score", g.getRecommendedGpuScore());
            row.addProperty("status", status);
            JsonTableAccess.save("games", a, "Save game");
            return true;
        } catch (Exception e) {
            System.err.println("[GameService.saveGame] " + e.getMessage());
            return false;
        }
    }

    public boolean toggleGameStatus(int id) {
        if (findGameById(id) == null) return false;
        try {
            JsonArray a = JsonTableAccess.rows("games");
            for (JsonElement e : a) if (e.isJsonObject() && i(e.getAsJsonObject(), "game_id") == id) {
                JsonObject o = e.getAsJsonObject();
                o.addProperty("status", "ACTIVE".equalsIgnoreCase(s(o, "status")) ? "INACTIVE" : "ACTIVE");
                JsonTableAccess.save("games", a, "Toggle game status");
                return true;
            }
        } catch (Exception e) { System.err.println("[GameService.toggle] " + e.getMessage()); }
        return false;
    }

    public List<GameFpsBenchmarks> getAllBenchmarks() { return benchmarksDAO.getAll(); }

    public boolean addBenchmark(GameFpsBenchmarks bm) {
        if (bm == null || bm.getGameId() == null || bm.getVgaPartId() == null || bm.getAvgFps() == null
                || findGameById(bm.getGameId()) == null || !partExists(bm.getVgaPartId()) || bm.getAvgFps() < 1) return false;
        String resolution = bm.getResolution() == null || bm.getResolution().isBlank() ? "1080p" : bm.getResolution().trim();
        String preset = bm.getGraphicsPreset() == null || bm.getGraphicsPreset().isBlank() ? "HIGH" : bm.getGraphicsPreset().trim().toUpperCase();
        if (!validResolution(resolution) || !validPreset(preset)) return false;
        try {
            JsonArray a = JsonTableAccess.rows("game_fps_benchmarks");
            JsonObject o = new JsonObject();
            o.addProperty("benchmark_id", JsonTableAccess.nextId(a, "benchmark_id"));
            o.addProperty("game_id", bm.getGameId());
            o.addProperty("vga_part_id", bm.getVgaPartId());
            o.addProperty("resolution", resolution);
            o.addProperty("graphics_preset", preset);
            o.addProperty("avg_fps", bm.getAvgFps());
            o.addProperty("status", bm.getStatus() == null || bm.getStatus().isBlank() ? "ACTIVE" : bm.getStatus().trim());
            a.add(o);
            JsonTableAccess.save("game_fps_benchmarks", a, "Add FPS benchmark");
            return true;
        } catch (Exception e) { System.err.println("[GameService.addBenchmark] " + e.getMessage()); return false; }
    }

    public boolean updateBenchmark(int id, GameFpsBenchmarks bm) {
        if (id <= 0 || bm == null || bm.getGameId() == null || bm.getVgaPartId() == null || bm.getAvgFps() == null
                || findGameById(bm.getGameId()) == null || !partExists(bm.getVgaPartId()) || bm.getAvgFps() < 1) return false;
        String resolution = bm.getResolution() == null || bm.getResolution().isBlank() ? "1080p" : bm.getResolution().trim();
        String preset = bm.getGraphicsPreset() == null || bm.getGraphicsPreset().isBlank() ? "HIGH" : bm.getGraphicsPreset().trim().toUpperCase(java.util.Locale.ROOT);
        if (!validResolution(resolution) || !validPreset(preset)) return false;
        try {
            JsonArray a = JsonTableAccess.rows("game_fps_benchmarks");
            for (JsonElement e : a) {
                if (!e.isJsonObject()) continue;
                JsonObject o = e.getAsJsonObject();
                if (i(o, "benchmark_id") != id) continue;
                o.addProperty("game_id", bm.getGameId());
                o.addProperty("vga_part_id", bm.getVgaPartId());
                o.addProperty("resolution", resolution);
                o.addProperty("graphics_preset", preset);
                o.addProperty("avg_fps", bm.getAvgFps());
                JsonTableAccess.save("game_fps_benchmarks", a, "Update FPS benchmark");
                return true;
            }
        } catch (Exception e) { System.err.println("[GameService.updateBenchmark] " + e.getMessage()); }
        return false;
    }

    public boolean toggleBenchmarkStatus(int id) {
        if (id <= 0) return false;
        try {
            JsonArray a = JsonTableAccess.rows("game_fps_benchmarks");
            for (JsonElement e : a) {
                if (!e.isJsonObject()) continue;
                JsonObject o = e.getAsJsonObject();
                if (i(o, "benchmark_id") == id) {
                    o.addProperty("status", "ACTIVE".equalsIgnoreCase(s(o, "status")) ? "INACTIVE" : "ACTIVE");
                    JsonTableAccess.save("game_fps_benchmarks", a, "Toggle FPS benchmark");
                    return true;
                }
            }
        } catch (Exception e) { System.err.println("[GameService.toggleBenchmarkStatus] " + e.getMessage()); }
        return false;
    }

    public List<Map<String, Object>> getBenchmarkRowsWithNames() {
        List<Map<String, Object>> out = new ArrayList<>();
        try {
            Map<Integer, JsonObject> games = new LinkedHashMap<>(), parts = new LinkedHashMap<>();
            for (JsonElement e : JsonTableAccess.rows("games")) if (e.isJsonObject()) games.put(i(e.getAsJsonObject(), "game_id"), e.getAsJsonObject());
            for (JsonElement e : JsonTableAccess.rows("parts")) if (e.isJsonObject()) parts.put(i(e.getAsJsonObject(), "part_id"), e.getAsJsonObject());
            List<JsonObject> bs = new ArrayList<>();
            for (JsonElement e : JsonTableAccess.rows("game_fps_benchmarks")) if (e.isJsonObject()) bs.add(e.getAsJsonObject());
            bs.sort((x, y) -> Integer.compare(i(y, "benchmark_id"), i(x, "benchmark_id")));
            for (JsonObject b : bs) {
                JsonObject g = games.get(i(b, "game_id")), p = parts.get(i(b, "vga_part_id"));
                Map<String, Object> r = new LinkedHashMap<>();
                r.put("benchmarkId", i(b, "benchmark_id")); r.put("gameId", i(b, "game_id")); r.put("vgaPartId", i(b, "vga_part_id"));
                r.put("gameName", g == null ? null : s(g, "game_name")); r.put("partName", p == null ? null : s(p, "part_name"));
                r.put("productCode", p == null ? null : s(p, "product_code")); r.put("resolution", s(b, "resolution"));
                r.put("graphicsPreset", s(b, "graphics_preset")); r.put("avgFps", i(b, "avg_fps")); r.put("status", s(b, "status"));
                out.add(r);
            }
        } catch (Exception e) { System.err.println("[GameService.getBenchmarkRowsWithNames] " + e.getMessage()); }
        return out;
    }

    public List<Parts> getCandidatePartsForComparison() {
        List<Parts> out = new ArrayList<>();
        for (Parts p : partsDAO.getAllWithImages()) if ("ACTIVE".equalsIgnoreCase(p.getStatus())) out.add(p);
        return out;
    }
    private static String trim(String s) { return s == null || s.trim().isEmpty() ? null : s.trim(); }
    private static void put(JsonObject o, String k, String v) { if (v == null) o.add(k, null); else o.addProperty(k, v); }
}
