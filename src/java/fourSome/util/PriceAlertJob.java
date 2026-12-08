package fourSome.util;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import linhhqth08598.dao.NotificationsDAO;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/** Theo dõi giá đăng ký từ cache JSON; chỉ thông báo khi giá giảm. */
public class PriceAlertJob {
    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread t = new Thread(r, "PriceAlertJob-Thread");
        t.setDaemon(true);
        return t;
    });

    public void start() {
        scheduler.scheduleAtFixedRate(this::scanAndNotify, 0, 1, TimeUnit.MINUTES);
        System.out.println(">>> [PRICE ALERT JOB] Started price watcher.");
    }

    public void stop() {
        if (!scheduler.isShutdown()) {
            scheduler.shutdownNow();
            try {
                if (!scheduler.awaitTermination(5, TimeUnit.SECONDS))
                    System.err.println(">>> [PRICE ALERT JOB] Thread did not stop within 5 seconds.");
            } catch (InterruptedException e) {
                scheduler.shutdownNow();
                Thread.currentThread().interrupt();
            }
        }
    }

    private void scanAndNotify() {
        if (scheduler.isShutdown() || Thread.currentThread().isInterrupted()) return;
        try {
            JsonArray alerts = JsonTableAccess.rows("price_drop_notifications");
            JsonArray parts = JsonTableAccess.rows("parts");
            for (JsonElement element : alerts) {
                if (scheduler.isShutdown() || Thread.currentThread().isInterrupted()) break;
                if (!element.isJsonObject()) continue;
                JsonObject alert = element.getAsJsonObject();
                if (!"ACTIVE".equalsIgnoreCase(value(alert, "status"))) continue;
                int partId = integer(alert, "part_id");
                JsonObject part = JsonTableAccess.find(parts, "part_id", partId);
                if (part == null) continue;
                double sale = number(part, "sale_price");
                double base = number(part, "base_price");
                double current = sale > 0 ? sale : base;
                if (current <= 0) continue;
                double previous = number(alert, "target_price");
                if (Double.compare(current, previous) == 0) continue;

                if (current < previous) {
                    String title = "Sản phẩm bạn quan tâm vừa giảm giá!";
                    String name = value(part, "part_name");
                    String body = "Sản phẩm '" + (name == null ? "" : name)
                            + "' bạn quan tâm vừa giảm từ " + String.format("%,.0f", previous)
                            + "đ xuống " + String.format("%,.0f", current) + "đ.";
                    if (!new NotificationsDAO().insert(integer(alert, "user_id"), "PRICE_DROP",
                            title, body, "PART", partId)) continue;
                }
                alert.addProperty("target_price", current);
                alert.addProperty("is_notified", false);
                alert.addProperty("updated_at", java.time.LocalDateTime.now().toString());
                JsonTableAccess.save("price_drop_notifications", alerts, "Update price alert last observed price");
            }
        } catch (Exception e) {
            if (!scheduler.isShutdown()) e.printStackTrace();
        }
    }

    private static String value(JsonObject o, String key) {
        return o.has(key) && !o.get(key).isJsonNull() ? o.get(key).getAsString() : null;
    }
    private static int integer(JsonObject o, String key) {
        try { return o.has(key) && !o.get(key).isJsonNull() ? o.get(key).getAsInt() : 0; }
        catch (Exception e) { return 0; }
    }
    private static double number(JsonObject o, String key) {
        try { return o.has(key) && !o.get(key).isJsonNull() ? o.get(key).getAsDouble() : 0; }
        catch (Exception e) { return 0; }
    }
}
