package com.smartbudget.dao;

import com.smartbudget.model.AuditLog;
import com.smartbudget.util.DateUtil;

import java.sql.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * DAO class cho bảng AuditLog
 * Xử lý các thao tác CRUD với database
 * ✅ Theo dõi hành động người dùng và hệ thống
 */
public class AuditLogDAO {

    /**
     * Thêm audit log mới
     * @param auditLog AuditLog object
     * @return log_id của record vừa tạo, hoặc -1 nếu thất bại
     */
    public int insert(AuditLog auditLog) {
        String sql = """
            INSERT INTO AuditLog (user_id, action, entity_type, entity_id, old_value, 
                                  new_value, ip_address, user_agent, created_at)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, CURRENT_TIMESTAMP)
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            pstmt.setObject(1, auditLog.getUserId()); // Có thể null nếu hành động do hệ thống
            pstmt.setString(2, auditLog.getAction());
            pstmt.setString(3, auditLog.getEntityType());
            pstmt.setObject(4, auditLog.getEntityId());
            pstmt.setString(5, auditLog.getOldValue());
            pstmt.setString(6, auditLog.getNewValue());
            pstmt.setString(7, auditLog.getIpAddress());
            pstmt.setString(8, auditLog.getUserAgent());

            int affectedRows = pstmt.executeUpdate();

            if (affectedRows > 0) {
                try (ResultSet rs = pstmt.getGeneratedKeys()) {
                    if (rs.next()) {
                        int logId = rs.getInt(1);
                        auditLog.setLogId(logId);
                        System.out.println("✅ AuditLog inserted with ID: " + logId + " | Action: " + auditLog.getAction());
                        return logId;
                    }
                }
            }

        } catch (SQLException e) {
            System.err.println("❌ Error inserting AuditLog: " + e.getMessage());
            e.printStackTrace();
        }

        return -1;
    }

    /**
     * Tìm AuditLog theo ID
     * @param logId Log ID
     * @return AuditLog object hoặc null
     */
    public AuditLog findById(int logId) {
        String sql = "SELECT * FROM AuditLog WHERE log_id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, logId);

            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return mapResultSetToAuditLog(rs);
                }
            }

        } catch (SQLException e) {
            System.err.println("❌ Error finding AuditLog by ID: " + e.getMessage());
        }

        return null;
    }

    /**
     * Lấy tất cả audit logs của user
     * @param userId User ID
     * @return List AuditLog (sắp xếp từ mới nhất)
     */
    public List<AuditLog> findByUserId(int userId) {
        List<AuditLog> logs = new ArrayList<>();
        String sql = """
            SELECT * FROM AuditLog 
            WHERE user_id = ? 
            ORDER BY created_at DESC
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, userId);

            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    logs.add(mapResultSetToAuditLog(rs));
                }
            }

        } catch (SQLException e) {
            System.err.println("❌ Error finding AuditLog by user: " + e.getMessage());
        }

        return logs;
    }

    /**
     * Lấy audit logs gần đây của user (giới hạn số lượng)
     * @param userId User ID
     * @param limit Số lượng tối đa
     * @return List AuditLog
     */
    public List<AuditLog> findRecentByUserId(int userId, int limit) {
        List<AuditLog> logs = new ArrayList<>();
        String sql = """
            SELECT * FROM AuditLog 
            WHERE user_id = ? 
            ORDER BY created_at DESC 
            LIMIT ?
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, userId);
            pstmt.setInt(2, limit);

            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    logs.add(mapResultSetToAuditLog(rs));
                }
            }

        } catch (SQLException e) {
            System.err.println("❌ Error finding recent AuditLog: " + e.getMessage());
        }

        return logs;
    }

    /**
     * Lấy audit logs theo action type
     * @param userId User ID
     * @param action Action (LOGIN, DELETE_TRANSACTION, etc.)
     * @return List AuditLog
     */
    public List<AuditLog> findByAction(int userId, String action) {
        List<AuditLog> logs = new ArrayList<>();
        String sql = """
            SELECT * FROM AuditLog 
            WHERE user_id = ? AND action = ? 
            ORDER BY created_at DESC
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, userId);
            pstmt.setString(2, action);

            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    logs.add(mapResultSetToAuditLog(rs));
                }
            }

        } catch (SQLException e) {
            System.err.println("❌ Error finding AuditLog by action: " + e.getMessage());
        }

        return logs;
    }

    /**
     * Lấy audit logs theo entity type
     * @param userId User ID
     * @param entityType Entity type (Transaction, Category, Budget, etc.)
     * @return List AuditLog
     */
    public List<AuditLog> findByEntityType(int userId, String entityType) {
        List<AuditLog> logs = new ArrayList<>();
        String sql = """
            SELECT * FROM AuditLog 
            WHERE user_id = ? AND entity_type = ? 
            ORDER BY created_at DESC
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, userId);
            pstmt.setString(2, entityType);

            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    logs.add(mapResultSetToAuditLog(rs));
                }
            }

        } catch (SQLException e) {
            System.err.println("❌ Error finding AuditLog by entity type: " + e.getMessage());
        }

        return logs;
    }

    /**
     * Lấy audit logs theo khoảng thời gian
     * @param userId User ID
     * @param startDate Ngày bắt đầu
     * @param endDate Ngày kết thúc
     * @return List AuditLog
     */
    public List<AuditLog> findByDateRange(int userId, LocalDate startDate, LocalDate endDate) {
        List<AuditLog> logs = new ArrayList<>();
        String sql = """
            SELECT * FROM AuditLog 
            WHERE user_id = ? 
            AND DATE(created_at) BETWEEN ? AND ? 
            ORDER BY created_at DESC
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, userId);
            pstmt.setString(2, startDate.toString());
            pstmt.setString(3, endDate.toString());

            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    logs.add(mapResultSetToAuditLog(rs));
                }
            }

        } catch (SQLException e) {
            System.err.println("❌ Error finding AuditLog by date range: " + e.getMessage());
        }

        return logs;
    }

    /**
     * Lấy audit logs theo entity ID (ví dụ: tất cả hành động liên quan transaction #5)
     * @param userId User ID
     * @param entityId Entity ID
     * @return List AuditLog
     */
    public List<AuditLog> findByEntityId(int userId, int entityId) {
        List<AuditLog> logs = new ArrayList<>();
        String sql = """
            SELECT * FROM AuditLog 
            WHERE user_id = ? AND entity_id = ? 
            ORDER BY created_at DESC
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, userId);
            pstmt.setInt(2, entityId);

            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    logs.add(mapResultSetToAuditLog(rs));
                }
            }

        } catch (SQLException e) {
            System.err.println("❌ Error finding AuditLog by entity ID: " + e.getMessage());
        }

        return logs;
    }

    /**
     * Lấy tất cả login/logout logs của user (theo dõi truy cập)
     * @param userId User ID
     * @return List AuditLog
     */
    public List<AuditLog> findLoginHistory(int userId) {
        List<AuditLog> logs = new ArrayList<>();
        String sql = """
            SELECT * FROM AuditLog 
            WHERE user_id = ? AND action IN ('LOGIN', 'LOGOUT') 
            ORDER BY created_at DESC
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, userId);

            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    logs.add(mapResultSetToAuditLog(rs));
                }
            }

        } catch (SQLException e) {
            System.err.println("❌ Error finding login history: " + e.getMessage());
        }

        return logs;
    }

    /**
     * Lấy audit logs có thay đổi (old_value != new_value)
     * ✅ Dùng để xem những thay đổi dữ liệu
     * @param userId User ID
     * @return List AuditLog
     */
    public List<AuditLog> findWithChanges(int userId) {
        List<AuditLog> logs = new ArrayList<>();
        String sql = """
            SELECT * FROM AuditLog 
            WHERE user_id = ? AND old_value IS NOT NULL AND new_value IS NOT NULL 
            ORDER BY created_at DESC
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, userId);

            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    logs.add(mapResultSetToAuditLog(rs));
                }
            }

        } catch (SQLException e) {
            System.err.println("❌ Error finding logs with changes: " + e.getMessage());
        }

        return logs;
    }

    /**
     * Lấy hành động gần đây nhất
     * @param userId User ID
     * @return AuditLog hoặc null
     */
    public AuditLog findLatestAction(int userId) {
        String sql = """
            SELECT * FROM AuditLog 
            WHERE user_id = ? 
            ORDER BY created_at DESC 
            LIMIT 1
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, userId);

            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return mapResultSetToAuditLog(rs);
                }
            }

        } catch (SQLException e) {
            System.err.println("❌ Error finding latest action: " + e.getMessage());
        }

        return null;
    }

    /**
     * Đếm số hành động của user
     * @param userId User ID
     * @return Số lượng
     */
    public int countByUserId(int userId) {
        String sql = "SELECT COUNT(*) FROM AuditLog WHERE user_id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, userId);

            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }

        } catch (SQLException e) {
            System.err.println("❌ Error counting audit logs: " + e.getMessage());
        }

        return 0;
    }

    /**
     * Xóa audit logs cũ (giữ lại N ngày gần nhất)
     * @param userId User ID
     * @param daysToKeep Số ngày giữ lại
     * @return Số lượng record đã xóa
     */
    public int deleteOldLogs(int userId, int daysToKeep) {
        String sql = """
            DELETE FROM AuditLog 
            WHERE user_id = ? 
            AND DATE(created_at) < DATE('now', '-' || ? || ' days')
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, userId);
            pstmt.setInt(2, daysToKeep);

            int deletedCount = pstmt.executeUpdate();
            System.out.println("✅ Deleted " + deletedCount + " old audit logs (older than " + daysToKeep + " days)");
            return deletedCount;

        } catch (SQLException e) {
            System.err.println("❌ Error deleting old logs: " + e.getMessage());
        }

        return 0;
    }

    /**
     * Xóa tất cả audit logs của user
     * @param userId User ID
     * @return true nếu thành công
     */
    public boolean deleteAllByUserId(int userId) {
        String sql = "DELETE FROM AuditLog WHERE user_id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, userId);
            int affectedRows = pstmt.executeUpdate();

            if (affectedRows > 0) {
                System.out.println("✅ All audit logs deleted for user: " + userId);
                return true;
            }

        } catch (SQLException e) {
            System.err.println("❌ Error deleting all audit logs: " + e.getMessage());
        }

        return false;
    }

    /**
     * Xóa 1 audit log theo ID
     */
    public boolean deleteById(int logId) {
        String sql = "DELETE FROM AuditLog WHERE log_id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, logId);
            return pstmt.executeUpdate() > 0;

        } catch (SQLException e) {
            System.err.println("❌ Error deleting log: " + e.getMessage());
        }

        return false;
    }

    /**
     * Map ResultSet sang AuditLog object
     * @param rs ResultSet
     * @return AuditLog object
     */
    private AuditLog mapResultSetToAuditLog(ResultSet rs) throws SQLException {
        AuditLog log = new AuditLog();
        log.setLogId(rs.getInt("log_id"));

        // userId có thể null
        Object userIdObj = rs.getObject("user_id");
        if (userIdObj != null) {
            log.setUserId((Integer) userIdObj);
        }

        log.setAction(rs.getString("action"));
        log.setEntityType(rs.getString("entity_type"));

        // entityId có thể null
        Object entityIdObj = rs.getObject("entity_id");
        if (entityIdObj != null) {
            log.setEntityId((Integer) entityIdObj);
        }

        log.setOldValue(rs.getString("old_value"));
        log.setNewValue(rs.getString("new_value"));
        log.setIpAddress(rs.getString("ip_address"));
        log.setUserAgent(rs.getString("user_agent"));

        // Parse timestamp
        String createdAtStr = rs.getString("created_at");
        if (createdAtStr != null) {
            log.setCreatedAt(DateUtil.fromSQLTimestamp(createdAtStr));
        }

        return log;
    }
}