package com.smartbudget.model;

import java.time.LocalDateTime;

/**
 * Model class cho bảng UserSettings
 * Lưu cấu hình cá nhân của người dùng
 */
public class UserSettings {
    private int settingId;
    private int userId;                         // UNIQUE - mỗi user có 1 settings
    private String currency;                    // Cố định "VND"
    private String language;                    // Cố định "vi"
    private String theme;                       // "light", "dark", "auto"
    private String dateFormat;                  // Cố định "DD/MM/YYYY"
    private int firstDayOfWeek;                 // 0-6, mặc định 1 (Thứ Hai)
    private int enableNotifications;            // 1 = bật
    private int enableBudgetAlerts;             // 1 = bật
    private int enableRecurringReminders;       // 1 = bật
    private int autoBackup;                     // 1 = bật sao lưu tự động
    private String backupFrequency;             // "daily", "weekly", "monthly"
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    // Constructor mặc định với giá trị mặc định
    public UserSettings() {
        this.currency = "VND";
        this.language = "vi";
        this.theme = "light";
        this.dateFormat = "DD/MM/YYYY";
        this.firstDayOfWeek = 1;
        this.enableNotifications = 1;
        this.enableBudgetAlerts = 1;
        this.enableRecurringReminders = 1;
        this.autoBackup = 0;
        this.backupFrequency = "weekly";
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    // Constructor đầy đủ
    public UserSettings(int settingId, int userId, String currency, String language,
                        String theme, String dateFormat, int firstDayOfWeek,
                        int enableNotifications, int enableBudgetAlerts,
                        int enableRecurringReminders, int autoBackup,
                        String backupFrequency, LocalDateTime createdAt,
                        LocalDateTime updatedAt) {
        this.settingId = settingId;
        this.userId = userId;
        this.currency = currency;
        this.language = language;
        this.theme = theme;
        this.dateFormat = dateFormat;
        this.firstDayOfWeek = firstDayOfWeek;
        this.enableNotifications = enableNotifications;
        this.enableBudgetAlerts = enableBudgetAlerts;
        this.enableRecurringReminders = enableRecurringReminders;
        this.autoBackup = autoBackup;
        this.backupFrequency = backupFrequency;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    // Constructor cho tạo mới (chỉ cần userId)
    public UserSettings(int userId) {
        this();
        this.userId = userId;
    }

    // Getters and Setters
    public int getSettingId() {
        return settingId;
    }

    public void setSettingId(int settingId) {
        this.settingId = settingId;
    }

    public int getUserId() {
        return userId;
    }

    public void setUserId(int userId) {
        this.userId = userId;
    }

    public String getCurrency() {
        return currency;
    }

    public void setCurrency(String currency) {
        this.currency = currency;
    }

    public String getCurrencySymbol() {
        return switch (currency) {
            case "VND" -> "₫";
            case "USD" -> "$";
            case "EUR" -> "€";
            case "JPY" -> "¥";
            default -> currency;
        };
    }

    public String getLanguage() {
        return language;
    }

    public void setLanguage(String language) {
        this.language = language;
    }

    public String getTheme() {
        return theme;
    }

    public void setTheme(String theme) {
        this.theme = theme;
    }

    public String getDateFormat() {
        return dateFormat;
    }

    public void setDateFormat(String dateFormat) {
        this.dateFormat = dateFormat;
    }

    public int getFirstDayOfWeek() {
        return firstDayOfWeek;
    }

    public void setFirstDayOfWeek(int firstDayOfWeek) {
        this.firstDayOfWeek = firstDayOfWeek;
    }

    public int getEnableNotifications() {
        return enableNotifications;
    }

    public void setEnableNotifications(int enableNotifications) {
        this.enableNotifications = enableNotifications;
    }

    public boolean isNotificationsEnabled() {
        return this.enableNotifications == 1;
    }

    public int getEnableBudgetAlerts() {
        return enableBudgetAlerts;
    }

    public void setEnableBudgetAlerts(int enableBudgetAlerts) {
        this.enableBudgetAlerts = enableBudgetAlerts;
    }

    public boolean isBudgetAlertsEnabled() {
        return this.enableBudgetAlerts == 1;
    }

    public int getEnableRecurringReminders() {
        return enableRecurringReminders;
    }

    public void setEnableRecurringReminders(int enableRecurringReminders) {
        this.enableRecurringReminders = enableRecurringReminders;
    }

    public boolean isRecurringRemindersEnabled() {
        return this.enableRecurringReminders == 1;
    }

    public int getAutoBackup() {
        return autoBackup;
    }

    public void setAutoBackup(int autoBackup) {
        this.autoBackup = autoBackup;
    }

    public boolean isAutoBackupEnabled() {
        return this.autoBackup == 1;
    }

    public String getBackupFrequency() {
        return backupFrequency;
    }

    public void setBackupFrequency(String backupFrequency) {
        this.backupFrequency = backupFrequency;
    }

    public String getBackupFrequencyDisplay() {
        return switch (backupFrequency) {
            case "daily" -> "Hàng ngày";
            case "weekly" -> "Hàng tuần";
            case "monthly" -> "Hàng tháng";
            default -> backupFrequency;
        };
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    @Override
    public String toString() {
        return "UserSettings{" +
                "settingId=" + settingId +
                ", userId=" + userId +
                ", currency='" + currency + '\'' +
                ", language='" + language + '\'' +
                ", theme='" + theme + '\'' +
                ", autoBackup=" + autoBackup +
                '}';
    }
}