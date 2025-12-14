package com.smartbudget.util;

import com.smartbudget.model.User;
import com.smartbudget.model.UserSettings;

/**
 * Singleton class quản lý phiên đăng nhập của user
 * Lưu thông tin user hiện tại trong suốt phiên làm việc
 */
public class SessionManager {
    private static SessionManager instance;
    private User currentUser;
    private UserSettings currentSettings;

    // Private constructor cho Singleton
    private SessionManager() {}

    /**
     * Lấy instance duy nhất của SessionManager
     */
    public static SessionManager getInstance() {
        if (instance == null) {
            instance = new SessionManager();
        }
        return instance;
    }

    /**
     * Đăng nhập - lưu thông tin user
     * @param user User đã đăng nhập
     */
    public void login(User user) {
        this.currentUser = user;
        System.out.println("✅ User logged in: " + user.getUsername());
    }

    /**
     * Đăng nhập với settings
     */
    public void login(User user, UserSettings settings) {
        this.currentUser = user;
        this.currentSettings = settings;
        System.out.println("✅ User logged in: " + user.getUsername());
    }

    /**
     * Đăng xuất - xóa thông tin user
     */
    public void logout() {
        if (currentUser != null) {
            System.out.println("✅ User logged out: " + currentUser.getUsername());
        }
        this.currentUser = null;
        this.currentSettings = null;

        // Clear theme manager
        ThemeManager.getInstance().clear();
    }

    /**
     * Kiểm tra có user đang đăng nhập không
     */
    public boolean isLoggedIn() {
        return currentUser != null;
    }

    /**
     * Lấy user hiện tại
     */
    public User getCurrentUser() {
        return currentUser;
    }

    /**
     * Lấy user ID hiện tại
     * @return user_id hoặc -1 nếu chưa đăng nhập
     */
    public int getCurrentUserId() {
        return currentUser != null ? currentUser.getUserId() : -1;
    }

    /**
     * Lấy username hiện tại
     */
    public String getCurrentUsername() {
        return currentUser != null ? currentUser.getUsername() : null;
    }

    /**
     * Cập nhật thông tin user (sau khi edit profile)
     */
    public void updateCurrentUser(User user) {
        System.out.println("🔍 [SESSION] Updating user in session");
        System.out.println("🔍 [SESSION] Current user ID: " +
                (this.currentUser != null ? this.currentUser.getUserId() : "null"));
        System.out.println("🔍 [SESSION] New user ID: " + user.getUserId());
        System.out.println("🔍 [SESSION] New lastLogin: " + user.getLastLogin());

        if (this.currentUser != null && this.currentUser.getUserId() == user.getUserId()) {
            this.currentUser = user;
            System.out.println("✅ User info updated in session");
        } else {
            System.out.println("❌ User not updated - mismatch!");
        }
    }

    /**
     * Lấy settings hiện tại
     */
    public UserSettings getCurrentSettings() {
        return currentSettings;
    }

    /**
     * Cập nhật settings
     */
    public void updateSettings(UserSettings settings) {
        this.currentSettings = settings;
        System.out.println("✅ Settings updated for user: " + getCurrentUserId());
    }

    /**
     * Lấy date format hiện tại (để dùng trong toàn app)
     */
    public String getCurrentDateFormat() {
        if (currentSettings != null) {
            return currentSettings.getDateFormat();
        }
        return "DD/MM/YYYY"; // Default
    }

    /**
     * Lấy date format từ settings (alias cho getCurrentDateFormat)
     */
    public String getDateFormat() {
        return getCurrentDateFormat();
    }

    /**
     * Lấy theme hiện tại
     */
    public String getCurrentTheme() {
        if (currentSettings != null) {
            return currentSettings.getTheme();
        }
        return "light"; // Default
    }

    /**
     * Lấy theme từ settings (alias cho getCurrentTheme)
     */
    public String getTheme() {
        return getCurrentTheme();
    }

    /**
     * Kiểm tra notifications có bật không
     */
    public boolean isNotificationsEnabled() {
        return currentSettings != null && currentSettings.isNotificationsEnabled();
    }

    /**
     * Kiểm tra budget alerts có bật không
     */
    public boolean isBudgetAlertsEnabled() {
        return currentSettings != null && currentSettings.isBudgetAlertsEnabled();
    }

    /**
     * Kiểm tra recurring reminders có bật không
     */
    public boolean isRecurringRemindersEnabled() {
        return currentSettings != null && currentSettings.isRecurringRemindersEnabled();
    }

    /**
     * Reset session (dùng khi test hoặc logout)
     */
    public void clearSession() {
        System.out.println("🧹 Clearing user session...");
        this.currentUser = null;
        this.currentSettings = null;

        // Clear theme manager
        ThemeManager.getInstance().clear();

        System.out.println("✅ Session cleared");
    }

    /**
     * Kiểm tra user có active không
     */
    public boolean isUserActive() {
        return currentUser != null && currentUser.isActive();
    }

    /**
     * Kiểm tra email đã verify chưa
     */
    public boolean isEmailVerified() {
        return currentUser != null && currentUser.isEmailVerified();
    }

    @Override
    public String toString() {
        if (currentUser != null) {
            return "SessionManager{" +
                    "user=" + currentUser.getUsername() +
                    ", userId=" + currentUser.getUserId() +
                    ", active=" + currentUser.isActive() +
                    '}';
        }
        return "SessionManager{no user logged in}";
    }
}