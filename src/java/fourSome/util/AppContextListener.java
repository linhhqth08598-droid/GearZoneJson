package fourSome.util;

import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;

@WebListener
public class AppContextListener implements ServletContextListener {
    private PriceAlertJob job;
    private java.util.concurrent.ScheduledExecutorService orderCleanupScheduler;

    private static final String[] JSON_TABLE_FILES = {
        "assembly_orders.json", "assembly_parts_used.json", "assembly_photos.json",
        "assembly_test_reports.json", "brands.json", "budget_tier_rules.json",
        "cart_items.json", "categories.json", "chipset_types.json", "combo_promotions.json",
        "compatibility_conflict_logs.json", "compatibility_rules.json", "contacts.json",
        "coupons.json", "e_warranties.json", "games.json", "game_fps_benchmarks.json",
        "inventory.json", "inventory_transactions.json", "notifications.json", "orders.json",
        "order_items.json", "parts.json", "part_media.json", "part_reviews.json",
        "part_review_images.json", "part_serials.json", "payments.json", "pc_builds.json",
        "pc_build_details.json", "permissions.json", "price_drop_notifications.json",
        "product_returns.json", "product_series.json", "promotions.json", "psu_power_rules.json",
        "purchase_orders.json", "purchase_order_details.json", "ram_standards.json",
        "roles.json", "role_permissions.json", "shipping_addresses.json", "shipping_methods.json",
        "site_contact_info.json", "socket_types.json", "spec_case.json", "spec_cooler.json",
        "spec_cpu.json", "spec_mainboard.json", "spec_monitor.json", "spec_peripheral.json",
        "spec_psu.json", "spec_ram.json", "spec_storage.json", "spec_vga.json",
        "staff_audit_logs.json", "storage_interfaces.json", "suppliers.json",
        "supplier_returns.json", "support_tickets.json", "support_ticket_messages.json",
        "system_settings.json", "upgrade_recommendations.json", "usage_profiles.json",
        "users.json", "user_current_pcs.json", "user_requirements.json",
        "user_requirement_games.json", "user_roles.json", "user_verifications.json",
        "user_wishlists.json", "warranty_claims.json", "warranty_claim_logs.json"
    };

    @Override
    public void contextInitialized(ServletContextEvent sce) {
        // LOCAL_QA is disk-only: never start the GitHub outbox worker.
        if (GitHubConfig.isLocalQaEnabled()) {
            GitHubJsonStore.clearReadCache();
            System.out.println("[GearZone LOCAL_QA] enabled; dataDir=" + GitHubConfig.localQaDataDirectory());
        } else {
            // Fail fast if the private repository/token is unavailable: production must never
            // fall back to a bundled or stale local JSON backup.
            try {
                GitHubJsonStore store = new GitHubJsonStore(GitHubConfig.load());
                if (!store.checkRepositoryAccess()) {
                    throw new IllegalStateException("Configured GitHub JSON repository is not private.");
                }
                GitHubJsonWriteBehind.start(store);
            } catch (Exception ex) {
                throw new IllegalStateException(
                        "Cannot connect to the private GitHub JSON repository. Verify GITHUB_OWNER, GITHUB_REPO and GITHUB_TOKEN.", ex);
            }
        }
        // Warm all known JSON tables into the process-wide RAM cache at startup.
        GitHubJsonStore.preloadAsync(JSON_TABLE_FILES);
        EmailUtil.warmUp();
        job = new PriceAlertJob();
        job.start();
        orderCleanupScheduler = java.util.concurrent.Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "gearzone-expired-orders");
            t.setDaemon(true);
            return t;
        });
        orderCleanupScheduler.scheduleAtFixedRate(() -> {
            try {
                new dungntth08581.service.OrderService().releaseExpiredOrders();
            } catch (Exception ex) {
                System.err.println("[GearZone order cleanup] " + ex.getClass().getSimpleName());
            }
        }, 30, 60, java.util.concurrent.TimeUnit.SECONDS);
    }

    @Override
    public void contextDestroyed(ServletContextEvent sce) {
        if (orderCleanupScheduler != null) orderCleanupScheduler.shutdownNow();
        if (job != null) job.stop();
        EmailUtil.shutdown();
        GitHubJsonWriteBehind.shutdown();
        // Pending outbox files remain on disk if GitHub is unavailable at shutdown.
    }
}
