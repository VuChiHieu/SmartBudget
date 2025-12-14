package com.smartbudget.dao;

import com.smartbudget.model.UserSettings;
import com.smartbudget.util.DateUtil;

import java.sql.*;

/**
 * DAO class cho bảng UserSettings
 */
public class UserSettingsDAO {

    /**
     * Thêm settings mặc định cho user mới
     * @param settings UserSettings
     * @return true nếu thành công
     */
    public boolean insert(UserSettings settings) {
        String sql = """
            INSERT INTO UserSettings (user_id, currency, language, theme, date_format,
                                     first_day_of_week, enable_notifications, enable_budget_alerts,
                                     enable_recurring_reminders, auto_backup, backup_frequency,
                                     created_at, updated_at)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, settings.getUserId());
            pstmt.setString(2, settings.getCurrency());
            pstmt.setString(3, settings.getLanguage());
            pstmt.setString(4, settings.getTheme());
            pstmt.setString(5, settings.getDateFormat());
            pstmt.setInt(6, settings.getFirstDayOfWeek());
            pstmt.setInt(7, settings.getEnableNotifications());
            pstmt.setInt(8, settings.getEnableBudgetAlerts());
            pstmt.setInt(9, settings.getEnableRecurringReminders());
            pstmt.setInt(10, settings.getAutoBackup());
            pstmt.setString(11, settings.getBackupFrequency());

            int affectedRows = pstmt.executeUpdate();

            if (affectedRows > 0) {
                System.out.println("✅ UserSettings created for user ID: " + settings.getUserId());
                return true;
            }

        } catch (SQLException e) {
            System.err.println("❌ Error inserting user settings: " + e.getMessage());
            e.printStackTrace();
        }

        return false;
    }

    /**
     * Cập nhật settings
     * @param settings UserSettings
     * @return true nếu thành công
     */
    public boolean update(UserSettings settings) {
        String sql = """
            UPDATE UserSettings
            SET currency = ?, language = ?, theme = ?, date_format = ?,
                first_day_of_week = ?, enable_notifications = ?, enable_budget_alerts = ?,
                enable_recurring_reminders = ?, auto_backup = ?, backup_frequency = ?,
                updated_at = CURRENT_TIMESTAMP
            WHERE user_id = ?
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, settings.getCurrency());
            pstmt.setString(2, settings.getLanguage());
            pstmt.setString(3, settings.getTheme());
            pstmt.setString(4, settings.getDateFormat());
            pstmt.setInt(5, settings.getFirstDayOfWeek());
            pstmt.setInt(6, settings.getEnableNotifications());
            pstmt.setInt(7, settings.getEnableBudgetAlerts());
            pstmt.setInt(8, settings.getEnableRecurringReminders());
            pstmt.setInt(9, settings.getAutoBackup());
            pstmt.setString(10, settings.getBackupFrequency());
            pstmt.setInt(11, settings.getUserId());

            int affectedRows = pstmt.executeUpdate();

            if (affectedRows > 0) {
                System.out.println("✅ UserSettings updated for user ID: " + settings.getUserId());
                return true;
            }

        } catch (SQLException e) {
            System.err.println("❌ Error updating user settings: " + e.getMessage());
        }

        return false;
    }

    /**
     * Tìm settings theo user_id
     * @param userId User ID
     * @return UserSettings hoặc null
     */
    public UserSettings findByUserId(int userId) {
        String sql = "SELECT * FROM UserSettings WHERE user_id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, userId);

            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return mapResultSetToSettings(rs);
                }
            }

        } catch (SQLException e) {
            System.err.println("❌ Error finding user settings: " + e.getMessage());
        }

        return null;
    }

    /**
     * Xóa settings
     * @param userId User ID
     * @return true nếu thành công
     */
    public boolean delete(int userId) {
        String sql = "DELETE FROM UserSettings WHERE user_id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, userId);
            return pstmt.executeUpdate() > 0;

        } catch (SQLException e) {
            System.err.println("❌ Error deleting user settings: " + e.getMessage());
        }

        return false;
    }

    /**
     * Map ResultSet sang UserSettings
     */
    private UserSettings mapResultSetToSettings(ResultSet rs) throws SQLException {
        UserSettings settings = new UserSettings();
        settings.setSettingId(rs.getInt("setting_id"));
        settings.setUserId(rs.getInt("user_id"));
        settings.setCurrency(rs.getString("currency"));
        settings.setLanguage(rs.getString("language"));
        settings.setTheme(rs.getString("theme"));
        settings.setDateFormat(rs.getString("date_format"));
        settings.setFirstDayOfWeek(rs.getInt("first_day_of_week"));
        settings.setEnableNotifications(rs.getInt("enable_notifications"));
        settings.setEnableBudgetAlerts(rs.getInt("enable_budget_alerts"));
        settings.setEnableRecurringReminders(rs.getInt("enable_recurring_reminders"));
        settings.setAutoBackup(rs.getInt("auto_backup"));
        settings.setBackupFrequency(rs.getString("backup_frequency"));

        String createdAtStr = rs.getString("created_at");
        if (createdAtStr != null) {
            settings.setCreatedAt(DateUtil.fromSQLTimestamp(createdAtStr));
        }

        String updatedAtStr = rs.getString("updated_at");
        if (updatedAtStr != null) {
            settings.setUpdatedAt(DateUtil.fromSQLTimestamp(updatedAtStr));
        }

        return settings;
    }
}