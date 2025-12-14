package com.smartbudget.service;

import com.smartbudget.dao.UserSettingsDAO;
import com.smartbudget.model.UserSettings;
import com.smartbudget.util.SessionManager;

/**
 * Service xử lý cài đặt người dùng
 */
public class SettingsService {

    private final UserSettingsDAO settingsDAO;

    public SettingsService() {
        this.settingsDAO = new UserSettingsDAO();
    }

    /**
     * Lấy settings của user hiện tại
     * @return UserSettings
     */
    public UserSettings getCurrentSettings() {
        int userId = SessionManager.getInstance().getCurrentUserId();
        if (userId == -1) {
            return new UserSettings(); // Default settings
        }

        UserSettings settings = settingsDAO.findByUserId(userId);
        if (settings == null) {
            // Tạo settings mặc định nếu chưa có
            settings = new UserSettings(userId);
            // Cố định giá trị mặc định
            settings.setCurrency("VND");
            settings.setLanguage("vi");
            settings.setDateFormat("DD/MM/YYYY");
            settings.setTheme("light"); // ✅ THEME MẶC ĐỊNH: SÁNG
            settingsDAO.insert(settings);
        }

        return settings;
    }

    /**
     * Lưu settings
     * @param settings UserSettings
     * @return ServiceResult
     */
    public ServiceResult saveSettings(UserSettings settings) {
        int userId = SessionManager.getInstance().getCurrentUserId();
        if (userId == -1) {
            return new ServiceResult(false, "Vui lòng đăng nhập");
        }

        settings.setUserId(userId);

        // CỐ ĐỊNH giá trị không cho đổi
        settings.setCurrency("VND");
        settings.setLanguage("vi");
        settings.setDateFormat("DD/MM/YYYY");

        // Kiểm tra xem đã có settings chưa
        UserSettings existing = settingsDAO.findByUserId(userId);

        boolean success;
        if (existing == null) {
            success = settingsDAO.insert(settings);
        } else {
            success = settingsDAO.update(settings);
        }

        if (success) {
            // Cập nhật SessionManager
            SessionManager.getInstance().updateSettings(settings);
            return new ServiceResult(true, "Đã lưu cài đặt thành công!");
        }

        return new ServiceResult(false, "Không thể lưu cài đặt");
    }

    /**
     * Cập nhật theme
     * @param theme "light", "dark", hoặc "auto"
     * @return ServiceResult
     */
    public ServiceResult updateTheme(String theme) {
        UserSettings settings = getCurrentSettings();
        settings.setTheme(theme);
        return saveSettings(settings);
    }

    /**
     * Bật/tắt thông báo
     * @param enabled true/false
     * @return ServiceResult
     */
    public ServiceResult toggleNotifications(boolean enabled) {
        UserSettings settings = getCurrentSettings();
        settings.setEnableNotifications(enabled ? 1 : 0);
        return saveSettings(settings);
    }

    /**
     * Bật/tắt cảnh báo ngân sách
     * @param enabled true/false
     * @return ServiceResult
     */
    public ServiceResult toggleBudgetAlerts(boolean enabled) {
        UserSettings settings = getCurrentSettings();
        settings.setEnableBudgetAlerts(enabled ? 1 : 0);
        return saveSettings(settings);
    }

    /**
     * Bật/tắt nhắc nhở giao dịch định kỳ
     * @param enabled true/false
     * @return ServiceResult
     */
    public ServiceResult toggleRecurringReminders(boolean enabled) {
        UserSettings settings = getCurrentSettings();
        settings.setEnableRecurringReminders(enabled ? 1 : 0);
        return saveSettings(settings);
    }

    /**
     * Cập nhật cài đặt backup tự động
     * @param enabled Bật/tắt
     * @param frequency daily, weekly, monthly
     * @return ServiceResult
     */
    public ServiceResult updateAutoBackup(boolean enabled, String frequency) {
        UserSettings settings = getCurrentSettings();
        settings.setAutoBackup(enabled ? 1 : 0);
        settings.setBackupFrequency(frequency);
        return saveSettings(settings);
    }

    /**
     * Reset về cài đặt mặc định
     * @return ServiceResult
     */
    public ServiceResult resetToDefault() {
        int userId = SessionManager.getInstance().getCurrentUserId();
        if (userId == -1) {
            return new ServiceResult(false, "Vui lòng đăng nhập");
        }

        UserSettings defaultSettings = new UserSettings(userId);
        // Đảm bảo giá trị mặc định
        defaultSettings.setCurrency("VND");
        defaultSettings.setLanguage("vi");
        defaultSettings.setDateFormat("DD/MM/YYYY");
        defaultSettings.setTheme("light"); // ✅ RESET VỀ THEME SÁNG

        return saveSettings(defaultSettings);
    }

    /**
     * Lấy danh sách themes
     */
    public static String[][] getSupportedThemes() {
        return new String[][] {
                {"light", "Sáng"},
                {"dark", "Tối"}
        };
    }

    /**
     * Lấy danh sách backup frequencies
     */
    public static String[][] getBackupFrequencies() {
        return new String[][] {
                {"daily", "Hàng ngày"},
                {"weekly", "Hàng tuần"},
                {"monthly", "Hàng tháng"}
        };
    }

    /**
     * Lấy currency symbol (CỐ ĐỊNH)
     */
    public static String getCurrencySymbol() {
        return "₫";
    }

    /**
     * Lấy currency code (CỐ ĐỊNH)
     */
    public static String getCurrencyCode() {
        return "VND";
    }

    /**
     * Lấy date format (CỐ ĐỊNH)
     */
    public static String getDateFormat() {
        return "DD/MM/YYYY";
    }

    /**
     * Kết quả service
     */
    public static class ServiceResult {
        private final boolean success;
        private final String message;

        public ServiceResult(boolean success, String message) {
            this.success = success;
            this.message = message;
        }

        public boolean isSuccess() { return success; }
        public String getMessage() { return message; }
    }
}