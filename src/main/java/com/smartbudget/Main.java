package com.smartbudget;

import com.smartbudget.dao.DatabaseConnection;
import com.smartbudget.service.RecurringTransactionService;
import com.smartbudget.service.AutoBackupService;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;
import javafx.scene.image.Image;


import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Main Application Class
 * ⭐ ENHANCED: Background schedulers cho recurring transactions và auto backup
 */
public class Main extends Application {

    // ⭐ Background schedulers
    private ScheduledExecutorService recurringScheduler;
    private ScheduledExecutorService backupScheduler;
    private RecurringTransactionService recurringService;
    private AutoBackupService autoBackupService;

    @Override
    public void start(Stage primaryStage) throws Exception {
        // Load login view
        FXMLLoader loader = new FXMLLoader(
                getClass().getResource("/com/smartbudget/view/login.fxml")
        );
        Parent root = loader.load();

        primaryStage.getIcons().add(new Image(getClass().getResourceAsStream("/com/smartbudget/images/app_icon.jpg")));
        // Setup stage
        primaryStage.setTitle("SmartBudget - Quản lý tài chính cá nhân");
        primaryStage.setScene(new Scene(root));
        primaryStage.setResizable(false);
        primaryStage.show();

        // ⭐ START BACKGROUND SCHEDULERS
        startRecurringTransactionScheduler();
        startAutoBackupScheduler();

        System.out.println("✅ Application started successfully!");
    }

    /**
     * ⭐ START RECURRING TRANSACTION SCHEDULER
     * Tự động check và tạo recurring transactions đúng giờ
     */
    private void startRecurringTransactionScheduler() {
        recurringService = new RecurringTransactionService();

        recurringScheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread thread = new Thread(r);
            thread.setDaemon(true);
            thread.setName("RecurringTransactionScheduler");
            return thread;
        });

        // Check mỗi 1 giờ
        long initialDelay = 0;
        long period = 60;
        TimeUnit unit = TimeUnit.MINUTES;

        recurringScheduler.scheduleAtFixedRate(() -> {
            try {
                System.out.println("⏰ [RECURRING] Checking recurring transactions at " +
                        java.time.LocalDateTime.now());

                RecurringTransactionService.AutoGenerateResult result =
                        recurringService.autoGenerateTransactions();

                if (result.getSuccessCount() > 0) {
                    System.out.println("✅ [RECURRING] Generated " +
                            result.getSuccessCount() + " transaction(s)!");
                } else {
                    System.out.println("ℹ️ [RECURRING] No transactions due today");
                }

                if (result.hasFailures()) {
                    System.err.println("⚠️ [RECURRING] Failed to generate " +
                            result.getFailCount() + " transaction(s)");
                }

            } catch (Exception e) {
                System.err.println("❌ [RECURRING] Error: " + e.getMessage());
                e.printStackTrace();
            }
        }, initialDelay, period, unit);

        System.out.println("✅ Recurring transaction scheduler started!");
        System.out.println("   → Checking every " + period + " " +
                unit.toString().toLowerCase());
    }

    /**
     * ⭐ START AUTO BACKUP SCHEDULER
     * Tự động check và backup cho users có bật auto backup
     */
    private void startAutoBackupScheduler() {
        autoBackupService = new AutoBackupService();

        backupScheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread thread = new Thread(r);
            thread.setDaemon(true);
            thread.setName("AutoBackupScheduler");
            return thread;
        });

        // 🎯 PRODUCTION MODE: Check mỗi 6 giờ
        long initialDelay = 5;  // Đợi 5 phút sau khi start app
        long period = 360;      // 360 phút = 6 giờ
        TimeUnit unit = TimeUnit.MINUTES;

        // 🧪 TEST MODE: Check mỗi 1 phút (comment khi deploy)
         //long initialDelay = 1;
         //long period = 1;
        // TimeUnit unit = TimeUnit.MINUTES;

        backupScheduler.scheduleAtFixedRate(() -> {
            try {
                System.out.println("💾 [BACKUP-SCHEDULER] Running check at " +
                        java.time.LocalDateTime.now());

                autoBackupService.checkAndBackup();

            } catch (Exception e) {
                System.err.println("❌ [BACKUP-SCHEDULER] Error: " + e.getMessage());
                e.printStackTrace();
            }
        }, initialDelay, period, unit);

        System.out.println("✅ Auto backup scheduler started!");
        System.out.println("   → Checking every " + period + " " +
                unit.toString().toLowerCase());
        System.out.println("   → First check in " + initialDelay + " " +
                unit.toString().toLowerCase());
    }

    @Override
    public void stop() {
        System.out.println("👋 Application closing...");

        // Dừng recurring scheduler
        if (recurringScheduler != null && !recurringScheduler.isShutdown()) {
            System.out.println("🛑 Stopping recurring transaction scheduler...");
            recurringScheduler.shutdown();

            try {
                if (!recurringScheduler.awaitTermination(5, TimeUnit.SECONDS)) {
                    recurringScheduler.shutdownNow();
                }
                System.out.println("✅ Recurring scheduler stopped");
            } catch (InterruptedException e) {
                recurringScheduler.shutdownNow();
                Thread.currentThread().interrupt();
            }
        }

        // Dừng backup scheduler
        if (backupScheduler != null && !backupScheduler.isShutdown()) {
            System.out.println("🛑 Stopping auto backup scheduler...");
            backupScheduler.shutdown();

            try {
                if (!backupScheduler.awaitTermination(5, TimeUnit.SECONDS)) {
                    backupScheduler.shutdownNow();
                }
                System.out.println("✅ Backup scheduler stopped");
            } catch (InterruptedException e) {
                backupScheduler.shutdownNow();
                Thread.currentThread().interrupt();
            }
        }

        System.out.println("👋 Goodbye!");
    }

    public static void main(String[] args) {
        try {
            System.out.println("🚀 Starting SmartBudget Application...");
            System.out.println("═══════════════════════════════════════════");

            // STEP 1: Initialize database
            System.out.println("📊 Step 1/3: Initializing database...");
            DatabaseConnection.initializeDatabase();
            System.out.println("   ✅ Database initialized");

            // STEP 2: Recreate views
            System.out.println("🔄 Step 2/3: Recreating database views...");
            DatabaseConnection.recreateViews();
            System.out.println("   ✅ Views recreated");

            System.out.println("✅ Database ready!");
            System.out.println("═══════════════════════════════════════════");

            // STEP 3: Launch JavaFX application
            System.out.println("🎨 Step 3/3: Launching UI...");
            launch(args);

        } catch (Exception e) {
            System.err.println("═══════════════════════════════════════════");
            System.err.println("❌ APPLICATION STARTUP FAILED!");
            System.err.println("═══════════════════════════════════════════");
            System.err.println("Error: " + e.getMessage());
            System.err.println("Stack trace:");
            e.printStackTrace();
            System.err.println("═══════════════════════════════════════════");
            System.exit(1);
        }
    }
}