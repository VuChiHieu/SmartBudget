package com.smartbudget.dao;

import com.smartbudget.model.Notification;
import com.smartbudget.util.DateUtil;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * DAO class cho bảng Notification
 * Quản lý thông báo hệ thống
 */
public class NotificationDAO {

    /**
     * Thêm notification mới
     * @param notification Notification
     * @return notification_id hoặc -1 nếu thất bại
     */
    public int insert(Notification notification) {
        String sql = """
            INSERT INTO Notification (user_id, type, title, message, is_read, action_url, created_at)
            VALUES (?, ?, ?, ?, ?, ?, CURRENT_TIMESTAMP)
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            pstmt.setInt(1, notification.getUserId());
            pstmt.setString(2, notification.getType());
            pstmt.setString(3, notification.getTitle());
            pstmt.setString(4, notification.getMessage());
            pstmt.setInt(5, notification.getIsRead());
            pstmt.setString(6, notification.getActionUrl());

            int affectedRows = pstmt.executeUpdate();

            if (affectedRows > 0) {
                try (ResultSet rs = pstmt.getGeneratedKeys()) {
                    if (rs.next()) {
                        int notificationId = rs.getInt(1);
                        notification.setNotificationId(notificationId);
                        System.out.println("✅ Notification created: ID=" + notificationId);
                        return notificationId;
                    }
                }
            }

        } catch (SQLException e) {
            System.err.println("❌ Error inserting notification: " + e.getMessage());
            e.printStackTrace();
        }

        return -1;
    }

    /**
     * Đánh dấu notification đã đọc
     * @param notificationId Notification ID
     * @return true nếu thành công
     */
    public boolean markAsRead(int notificationId) {
        String sql = "UPDATE Notification SET is_read = 1 WHERE notification_id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, notificationId);
            return pstmt.executeUpdate() > 0;

        } catch (SQLException e) {
            System.err.println("❌ Error marking notification as read: " + e.getMessage());
        }

        return false;
    }

    /**
     * Đánh dấu tất cả notifications của user đã đọc
     * @param userId User ID
     * @return true nếu thành công
     */
    public boolean markAllAsRead(int userId) {
        String sql = "UPDATE Notification SET is_read = 1 WHERE user_id = ? AND is_read = 0";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, userId);
            int affected = pstmt.executeUpdate();
            System.out.println("✅ Marked " + affected + " notifications as read");
            return true;

        } catch (SQLException e) {
            System.err.println("❌ Error marking all as read: " + e.getMessage());
        }

        return false;
    }

    /**
     * Xóa notification
     * @param notificationId Notification ID
     * @return true nếu thành công
     */
    public boolean delete(int notificationId) {
        String sql = "DELETE FROM Notification WHERE notification_id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, notificationId);
            return pstmt.executeUpdate() > 0;

        } catch (SQLException e) {
            System.err.println("❌ Error deleting notification: " + e.getMessage());
        }

        return false;
    }

    /**
     * Xóa tất cả notifications của user
     * @param userId User ID
     * @return true nếu thành công
     */
    public boolean deleteAllByUserId(int userId) {
        String sql = "DELETE FROM Notification WHERE user_id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, userId);
            int affected = pstmt.executeUpdate();
            System.out.println("✅ Deleted " + affected + " notifications");
            return true;

        } catch (SQLException e) {
            System.err.println("❌ Error deleting all notifications: " + e.getMessage());
        }

        return false;
    }

    /**
     * Tìm notification theo ID
     * @param notificationId Notification ID
     * @return Notification hoặc null
     */
    public Notification findById(int notificationId) {
        String sql = "SELECT * FROM Notification WHERE notification_id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, notificationId);

            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return mapResultSetToNotification(rs);
                }
            }

        } catch (SQLException e) {
            System.err.println("❌ Error finding notification: " + e.getMessage());
        }

        return null;
    }

    /**
     * Lấy tất cả notifications của user
     * @param userId User ID
     * @return List Notification
     */
    public List<Notification> findByUserId(int userId) {
        List<Notification> notifications = new ArrayList<>();
        String sql = "SELECT * FROM Notification WHERE user_id = ? ORDER BY created_at DESC";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, userId);

            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    notifications.add(mapResultSetToNotification(rs));
                }
            }

        } catch (SQLException e) {
            System.err.println("❌ Error finding notifications: " + e.getMessage());
        }

        return notifications;
    }

    /**
     * Lấy notifications chưa đọc
     * @param userId User ID
     * @return List Notification
     */
    public List<Notification> findUnreadByUserId(int userId) {
        List<Notification> notifications = new ArrayList<>();
        String sql = "SELECT * FROM Notification WHERE user_id = ? AND is_read = 0 ORDER BY created_at DESC";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, userId);

            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    notifications.add(mapResultSetToNotification(rs));
                }
            }

        } catch (SQLException e) {
            System.err.println("❌ Error finding unread notifications: " + e.getMessage());
        }

        return notifications;
    }

    /**
     * Lấy notifications theo type
     * @param userId User ID
     * @param type Type
     * @return List Notification
     */
    public List<Notification> findByType(int userId, String type) {
        List<Notification> notifications = new ArrayList<>();
        String sql = "SELECT * FROM Notification WHERE user_id = ? AND type = ? ORDER BY created_at DESC";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, userId);
            pstmt.setString(2, type);

            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    notifications.add(mapResultSetToNotification(rs));
                }
            }

        } catch (SQLException e) {
            System.err.println("❌ Error finding notifications by type: " + e.getMessage());
        }

        return notifications;
    }

    /**
     * Đếm số lượng notifications chưa đọc
     * @param userId User ID
     * @return Số lượng
     */
    public int countUnread(int userId) {
        String sql = "SELECT COUNT(*) FROM Notification WHERE user_id = ? AND is_read = 0";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, userId);

            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }

        } catch (SQLException e) {
            System.err.println("❌ Error counting unread notifications: " + e.getMessage());
        }

        return 0;
    }

    /**
     * Lấy notifications gần đây (limit)
     * @param userId User ID
     * @param limit Số lượng
     * @return List Notification
     */
    public List<Notification> findRecent(int userId, int limit) {
        List<Notification> notifications = new ArrayList<>();
        String sql = "SELECT * FROM Notification WHERE user_id = ? ORDER BY created_at DESC LIMIT ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, userId);
            pstmt.setInt(2, limit);

            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    notifications.add(mapResultSetToNotification(rs));
                }
            }

        } catch (SQLException e) {
            System.err.println("❌ Error finding recent notifications: " + e.getMessage());
        }

        return notifications;
    }

    /**
     * Xóa notifications cũ (giữ lại số lượng nhất định)
     * @param userId User ID
     * @param keepCount Số lượng giữ lại
     * @return Số lượng đã xóa
     */
    public int deleteOldNotifications(int userId, int keepCount) {
        String sql = """
            DELETE FROM Notification 
            WHERE user_id = ? AND notification_id NOT IN (
                SELECT notification_id FROM Notification 
                WHERE user_id = ? 
                ORDER BY created_at DESC 
                LIMIT ?
            )
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, userId);
            pstmt.setInt(2, userId);
            pstmt.setInt(3, keepCount);

            int deleted = pstmt.executeUpdate();
            if (deleted > 0) {
                System.out.println("✅ Deleted " + deleted + " old notifications");
            }
            return deleted;

        } catch (SQLException e) {
            System.err.println("❌ Error deleting old notifications: " + e.getMessage());
        }

        return 0;
    }

    /**
     * Map ResultSet sang Notification
     */
    private Notification mapResultSetToNotification(ResultSet rs) throws SQLException {
        Notification notification = new Notification();
        notification.setNotificationId(rs.getInt("notification_id"));
        notification.setUserId(rs.getInt("user_id"));
        notification.setType(rs.getString("type"));
        notification.setTitle(rs.getString("title"));
        notification.setMessage(rs.getString("message"));
        notification.setIsRead(rs.getInt("is_read"));
        notification.setActionUrl(rs.getString("action_url"));

        String createdAtStr = rs.getString("created_at");
        if (createdAtStr != null) {
            notification.setCreatedAt(DateUtil.fromSQLTimestamp(createdAtStr));
        }

        return notification;
    }
}