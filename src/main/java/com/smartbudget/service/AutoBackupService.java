package com.smartbudget.service;

import com.smartbudget.dao.BackupHistoryDAO;
import com.smartbudget.dao.UserSettingsDAO;
import com.smartbudget.dao.NotificationDAO;
import com.smartbudget.model.BackupHistory;
import com.smartbudget.model.UserSettings;
import com.smartbudget.model.Notification;
import com.smartbudget.util.SessionManager;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Timer;
import java.util.TimerTask;

/**
 * Service quản lý sao lưu tự động
 * ✅ ENHANCED: Smart backfill - backup ngay nếu đã quá hạn
 */
public class AutoBackupService {

    private final BackupService backupService;
    private final SettingsService settingsService;
    private final UserSettingsDAO settingsDAO;
    private final BackupHistoryDAO backupHistoryDAO;
    private Timer backupTimer;
    private static final Object timerLock = new Object();

    public AutoBackupService() {
        this.backupService = new BackupService();
        this.settingsService = new SettingsService();
        this.settingsDAO = new UserSettingsDAO();
        this.backupHistoryDAO = new BackupHistoryDAO();
    }

    /**
     * ⭐ CHECK VÀ BACKUP NẾU CẦN (gọi từ Main.java scheduler)
     * Method này check TẤT CẢ users có bật auto backup
     * ✅ FIXED: Tự động backup ngay nếu đã quá hạn (backfill)
     */
    public void checkAndBackup() {
        System.out.println("💾 [AUTO-BACKUP-SCHEDULER] Checking if backup is needed...");

        int userId = SessionManager.getInstance().getCurrentUserId();

        // Nếu không có user login, skip
        if (userId == -1) {
            System.out.println("ℹ [AUTO-BACKUP-SCHEDULER] No user logged in, skipping");
            return;
        }

        System.out.println("💾 [AUTO-BACKUP-SCHEDULER] Checking user " + userId);

        // Lấy settings
        UserSettings settings = settingsDAO.findByUserId(userId);
        if (settings == null) {
            System.out.println("⚠️ [AUTO-BACKUP-SCHEDULER] No settings found for user " + userId);
            return;
        }

        if (!settings.isAutoBackupEnabled()) {
            System.out.println("ℹ [AUTO-BACKUP-SCHEDULER] Auto backup disabled for user " + userId);
            return;
        }

        System.out.println("💾 [AUTO-BACKUP-SCHEDULER] Auto backup enabled, checking schedule...");

        // ⭐ Kiểm tra xem có cần backup không (backfill check)
        BackfillCheckResult checkResult = shouldBackupNow(userId, settings.getBackupFrequency());

        if (checkResult.needsBackup) {
            System.out.println("✅ [AUTO-BACKUP-SCHEDULER] Backup needed, starting...");

            if (checkResult.isOverdue) {
                System.out.println("⚠️ [AUTO-BACKUP-SCHEDULER] OVERDUE! Last backup: " +
                        checkResult.hoursSinceLastBackup + " hours ago");
            }

            performAutoBackup(userId, settings.getBackupFrequency(), checkResult.isOverdue);
        } else {
            System.out.println("ℹ [AUTO-BACKUP-SCHEDULER] Backup not needed yet " +
                    "(next in " + checkResult.hoursUntilNext + " hours)");
        }
    }

    /**
     * ⭐ ENHANCED: Kiểm tra có cần backup không (với backfill detection)
     */
    private BackfillCheckResult shouldBackupNow(int userId, String frequency) {
        BackupHistory lastBackup = backupHistoryDAO.findLastSuccessfulBackup(userId);

        if (lastBackup == null) {
            System.out.println("📊 [AUTO-BACKUP] No previous backup found, backup needed");
            return new BackfillCheckResult(true, false, 0, 0);
        }

        LocalDateTime lastBackupTime = lastBackup.getCreatedAt();
        LocalDateTime now = LocalDateTime.now();

        long hoursSinceLastBackup = ChronoUnit.HOURS.between(lastBackupTime, now);

        System.out.println("📊 [AUTO-BACKUP] Last backup: " + lastBackupTime);
        System.out.println("📊 [AUTO-BACKUP] Hours since last backup: " + hoursSinceLastBackup);
        System.out.println("📊 [AUTO-BACKUP] Frequency setting: " + frequency);

        // Tính threshold theo frequency
        long thresholdHours = switch (frequency) {
            case "daily" -> 24;
            case "weekly" -> 168;
            case "monthly" -> 720;
            default -> {
                System.err.println("⚠️ [AUTO-BACKUP] Unknown frequency: " + frequency);
                yield 24; // Default to daily
            }
        };

        // 🧪 TEST MODE: Giảm threshold để test backfill (uncomment để test)
        // thresholdHours = 0; // 0 giờ = backup mỗi lần check

        boolean needsBackup = hoursSinceLastBackup >= thresholdHours;
        boolean isOverdue = hoursSinceLastBackup >= thresholdHours;
        long hoursUntilNext = Math.max(0, thresholdHours - hoursSinceLastBackup);

        return new BackfillCheckResult(needsBackup, isOverdue, hoursSinceLastBackup, hoursUntilNext);
    }

    /**
     * ⭐ ENHANCED: Thực hiện backup tự động (với overdue detection)
     */
    private void performAutoBackup(int userId, String frequency, boolean isOverdue) {
        try {
            System.out.println("💾 [AUTO-BACKUP] Starting auto backup for user " + userId);
            System.out.println("💾 [AUTO-BACKUP] Frequency: " + frequency);

            if (isOverdue) {
                System.out.println("⚠️ [AUTO-BACKUP] This is an OVERDUE backup (backfill)");
            }

            // ⭐ Sử dụng backup DB thay vì JSON cho auto backup
            BackupService.ServiceResult result = backupService.backupDatabase("auto");

            if (result.isSuccess()) {
                System.out.println("✅ [AUTO-BACKUP] Backup completed successfully!");
                System.out.println("📁 [AUTO-BACKUP] File: " + result.getFilePath());

                // ⭐ Tạo notification (khác nhau cho normal vs overdue)
                createBackupNotification(userId, frequency, isOverdue);

            } else {
                System.err.println("❌ [AUTO-BACKUP] Backup failed: " + result.getMessage());
                createBackupFailureNotification(userId, result.getMessage());
            }

        } catch (Exception e) {
            System.err.println("❌ [AUTO-BACKUP] Error during backup: " + e.getMessage());
            e.printStackTrace();
            createBackupFailureNotification(userId, e.getMessage());
        }
    }

    /**
     * ⭐ Tạo notification cho backup thành công
     */
    private void createBackupNotification(int userId, String frequency, boolean isOverdue) {
        try {
            String title;
            String message;

            if (isOverdue) {
                // Overdue backup notification
                title = "💾 Sao lưu bù đã hoàn tất";
                message = String.format(
                        "Hệ thống đã tự động sao lưu dữ liệu của bạn sau khi phát hiện bạn chưa đăng nhập trong thời gian dài.\n\n" +
                                "✅ Dữ liệu đã được bảo vệ an toàn\n" +
                                "📊 Tần suất: %s\n" +
                                "⏰ Thời gian: %s",
                        getFrequencyDisplay(frequency),
                        LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"))
                );
            } else {
                // Normal backup notification
                title = "💾 Sao lưu tự động hoàn tất";
                message = String.format(
                        "Dữ liệu của bạn đã được sao lưu an toàn\n\n" +
                                "📊 Tần suất: %s\n" +
                                "⏰ Thời gian: %s",
                        getFrequencyDisplay(frequency),
                        LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"))
                );
            }

            // Tạo notification trực tiếp vào DB (bypass settings check)
            Notification notification = new Notification();
            notification.setUserId(userId);
            notification.setType("system");  // ✅ Sửa: dùng 'system' thay vì 'backup_completed'
            notification.setTitle(title);
            notification.setMessage(message);
            notification.setActionUrl("/settings");
            notification.setIsRead(0);

            NotificationDAO notifDAO = new NotificationDAO();
            int notifId = notifDAO.insert(notification);

            if (notifId > 0) {
                System.out.println("✅ [AUTO-BACKUP] Notification created (overdue: " + isOverdue + ")");
            }

        } catch (Exception e) {
            System.err.println("⚠️ [AUTO-BACKUP] Could not create notification: " + e.getMessage());
        }
    }

    /**
     * ⭐ Tạo notification cho backup thất bại
     */
    private void createBackupFailureNotification(int userId, String errorMessage) {
        try {
            Notification notification = new Notification();
            notification.setUserId(userId);
            notification.setType("system");
            notification.setTitle("⚠️ Sao lưu tự động thất bại");
            notification.setMessage(
                    "Không thể thực hiện sao lưu tự động.\n\n" +
                            "Lỗi: " + errorMessage + "\n\n" +
                            "Vui lòng kiểm tra cài đặt hoặc thử sao lưu thủ công."
            );
            notification.setActionUrl("/settings");
            notification.setIsRead(0);

            NotificationDAO notifDAO = new NotificationDAO();
            notifDAO.insert(notification);

        } catch (Exception e) {
            System.err.println("⚠️ [AUTO-BACKUP] Could not create failure notification: " +
                    e.getMessage());
        }
    }

    /**
     * Bắt đầu lịch sao lưu tự động cho user hiện tại (Timer mode)
     * ⚠️ Chỉ dùng khi user vào Settings để update lịch
     */
    public void startAutoBackup() {
        int userId = SessionManager.getInstance().getCurrentUserId();
        if (userId == -1) {
            System.out.println("⏸️ Không có user đăng nhập, bỏ qua auto backup");
            return;
        }

        UserSettings settings = settingsService.getCurrentSettings();

        if (!settings.isAutoBackupEnabled()) {
            System.out.println("⏸️ Auto backup bị tắt trong cài đặt (user: " + userId + ")");
            stopAutoBackup();
            return;
        }

        String frequency = settings.getBackupFrequency();
        System.out.println("🕐 Khởi động auto backup cho user " + userId + " - Tần suất: " + frequency);

        synchronized (timerLock) {
            // Dừng timer cũ nếu có
            if (backupTimer != null) {
                backupTimer.cancel();
                backupTimer = null;
            }

            // Tạo timer mới
            backupTimer = new Timer("AutoBackupTimer-" + userId, true);

            long delay = 0;
            long period = 0;

            switch (frequency.toLowerCase()) {
                case "daily":
                    delay = calculateMsUntilNextMidnight();
                    period = 24 * 60 * 60 * 1000;
                    System.out.println("📅 Daily backup lên lịch - Chạy lần đầu sau: " + (delay / 1000 / 60) + " phút");
                    break;

                case "weekly":
                    delay = calculateMsUntilNextSunday();
                    period = 7 * 24 * 60 * 60 * 1000;
                    System.out.println("📅 Weekly backup lên lịch - Chạy lần đầu sau: " + (delay / 1000 / 60 / 60) + " giờ");
                    break;

                case "monthly":
                    delay = calculateMsUntilFirstOfMonth();
                    period = 30 * 24 * 60 * 60 * 1000;
                    System.out.println("📅 Monthly backup lên lịch - Chạy lần đầu sau: " + (delay / 1000 / 60 / 60 / 24) + " ngày");
                    break;

                default:
                    System.out.println("❌ Tần suất không hợp lệ: " + frequency);
                    return;
            }

            backupTimer.scheduleAtFixedRate(new AutoBackupTask(userId), delay, period);
        }
    }

    /**
     * Dừng lịch sao lưu tự động
     */
    public void stopAutoBackup() {
        synchronized (timerLock) {
            if (backupTimer != null) {
                backupTimer.cancel();
                backupTimer.purge();
                backupTimer = null;
                System.out.println("⏸️  Auto backup đã dừng");
            }
        }
    }

    /**
     * Thực hiện sao lưu ngay lập tức (thủ công)
     */
    public BackupService.ServiceResult performManualBackup() {
        int userId = SessionManager.getInstance().getCurrentUserId();
        if (userId == -1) {
            return new BackupService.ServiceResult(false, "Vui lòng đăng nhập để sao lưu");
        }

        System.out.println("💾 Thực hiện sao lưu thủ công cho user: " + userId);
        return backupService.backupToJson("manual");
    }

    /**
     * Kiểm tra và cập nhật lịch sao lưu (gọi sau khi user thay đổi cài đặt)
     */
    public void refreshAutoBackupSchedule() {
        System.out.println("🔄 Làm mới lịch sao lưu tự động");
        stopAutoBackup();
        startAutoBackup();
    }

    private String getFrequencyDisplay(String frequency) {
        return switch (frequency) {
            case "daily" -> "Hàng ngày";
            case "weekly" -> "Hàng tuần";
            case "monthly" -> "Hàng tháng";
            default -> frequency;
        };
    }

    private long calculateMsUntilNextMidnight() {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime nextMidnight = now.toLocalDate().atStartOfDay().plusDays(1);
        return ChronoUnit.MILLIS.between(now, nextMidnight);
    }

    private long calculateMsUntilNextSunday() {
        LocalDateTime now = LocalDateTime.now();
        int currentDay = now.getDayOfWeek().getValue();
        int daysUntilSunday = (7 - currentDay) % 7;
        if (daysUntilSunday == 0) daysUntilSunday = 7;
        LocalDateTime nextSunday = now.toLocalDate().atStartOfDay().plusDays(daysUntilSunday);
        return ChronoUnit.MILLIS.between(now, nextSunday);
    }

    private long calculateMsUntilFirstOfMonth() {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime firstOfNextMonth;
        if (now.getDayOfMonth() == 1 && now.getHour() == 0 && now.getMinute() == 0) {
            firstOfNextMonth = now.toLocalDate().atStartOfDay().plusMonths(2).withDayOfMonth(1);
        } else {
            firstOfNextMonth = now.toLocalDate().atStartOfDay().plusMonths(1).withDayOfMonth(1);
        }
        return ChronoUnit.MILLIS.between(now, firstOfNextMonth);
    }

    /**
     * ⭐ Inner class: Kết quả check backfill
     */
    private static class BackfillCheckResult {
        final boolean needsBackup;
        final boolean isOverdue;
        final long hoursSinceLastBackup;
        final long hoursUntilNext;

        BackfillCheckResult(boolean needsBackup, boolean isOverdue,
                            long hoursSinceLastBackup, long hoursUntilNext) {
            this.needsBackup = needsBackup;
            this.isOverdue = isOverdue;
            this.hoursSinceLastBackup = hoursSinceLastBackup;
            this.hoursUntilNext = hoursUntilNext;
        }
    }

    /**
     * Timer task cho auto backup
     */
    private class AutoBackupTask extends TimerTask {
        private final int userId;

        public AutoBackupTask(int userId) {
            this.userId = userId;
        }

        @Override
        public void run() {
            try {
                System.out.println("🔄 [TIMER] Bắt đầu auto backup cho user: " + userId);

                int currentUserId = SessionManager.getInstance().getCurrentUserId();
                if (currentUserId != userId) {
                    System.out.println("⏭️  User khác đăng nhập, bỏ qua auto backup");
                    return;
                }

                UserSettings settings = settingsService.getCurrentSettings();
                if (!settings.isAutoBackupEnabled()) {
                    System.out.println("📵 Auto backup bị tắt, dừng task");
                    stopAutoBackup();
                    return;
                }

                BackupService.ServiceResult result = backupService.backupDatabase("auto");

                if (result.isSuccess()) {
                    System.out.println("✅ Auto backup thành công: " + result.getMessage());
                    createBackupNotification(userId, settings.getBackupFrequency(), false);
                } else {
                    System.out.println("❌ Auto backup thất bại: " + result.getMessage());
                    createBackupFailureNotification(userId, result.getMessage());
                }

            } catch (Exception e) {
                System.err.println("❌ Lỗi khi chạy auto backup: " + e.getMessage());
                e.printStackTrace();
            }
        }
    }
}