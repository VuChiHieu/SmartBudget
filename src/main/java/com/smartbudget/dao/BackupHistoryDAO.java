package com.smartbudget.dao;

import com.smartbudget.model.BackupHistory;
import com.smartbudget.util.DateUtil;

import java.time.LocalDateTime;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * DAO class cho bảng BackupHistory
 * Quản lý lịch sử sao lưu dữ liệu
 */
public class BackupHistoryDAO {

    /**
     * Thêm backup history mới
     * @param backup BackupHistory
     * @return backup_id hoặc -1 nếu thất bại
     */
    public int insert(BackupHistory backup) {
        String sql = """
    INSERT INTO BackupHistory (user_id, backup_path, backup_size, backup_type, status, created_at)
    VALUES (?, ?, ?, ?, ?, ?)
""";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            pstmt.setInt(1, backup.getUserId());
            pstmt.setString(2, backup.getBackupPath());
            pstmt.setLong(3, backup.getBackupSize());
            pstmt.setString(4, backup.getBackupType());
            pstmt.setString(5, backup.getStatus());
            pstmt.setString(6, DateUtil.toSQLTimestamp(LocalDateTime.now())); 

            int affectedRows = pstmt.executeUpdate();

            if (affectedRows > 0) {
                try (ResultSet rs = pstmt.getGeneratedKeys()) {
                    if (rs.next()) {
                        int backupId = rs.getInt(1);
                        backup.setBackupId(backupId);
                        System.out.println("BackupHistory inserted: ID=" + backupId);
                        return backupId;
                    }
                }
            }

        } catch (SQLException e) {
            System.err.println("❌ Error inserting backup history: " + e.getMessage());
            e.printStackTrace();
        }

        return -1;
    }

    /**
     * Cập nhật trạng thái backup
     * @param backupId Backup ID
     * @param status Trạng thái mới
     * @param backupSize Kích thước file (nếu cần update)
     * @return true nếu thành công
     */
    public boolean updateStatus(int backupId, String status, long backupSize) {
        String sql = "UPDATE BackupHistory SET status = ?, backup_size = ? WHERE backup_id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, status);
            pstmt.setLong(2, backupSize);
            pstmt.setInt(3, backupId);

            return pstmt.executeUpdate() > 0;

        } catch (SQLException e) {
            System.err.println("❌ Error updating backup status: " + e.getMessage());
        }

        return false;
    }

    /**
     * Xóa backup history
     * @param backupId Backup ID
     * @return true nếu thành công
     */
    public boolean delete(int backupId) {
        String sql = "DELETE FROM BackupHistory WHERE backup_id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, backupId);
            return pstmt.executeUpdate() > 0;

        } catch (SQLException e) {
            System.err.println("❌ Error deleting backup history: " + e.getMessage());
        }

        return false;
    }

    /**
     * Tìm backup theo ID
     * @param backupId Backup ID
     * @return BackupHistory hoặc null
     */
    public BackupHistory findById(int backupId) {
        String sql = "SELECT * FROM BackupHistory WHERE backup_id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, backupId);

            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return mapResultSetToBackupHistory(rs);
                }
            }

        } catch (SQLException e) {
            System.err.println("❌ Error finding backup: " + e.getMessage());
        }

        return null;
    }

    /**
     * Lấy tất cả backup history của user
     * @param userId User ID
     * @return List BackupHistory
     */
    public List<BackupHistory> findByUserId(int userId) {
        List<BackupHistory> backups = new ArrayList<>();
        String sql = "SELECT * FROM BackupHistory WHERE user_id = ? ORDER BY created_at DESC";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, userId);

            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    backups.add(mapResultSetToBackupHistory(rs));
                }
            }

        } catch (SQLException e) {
            System.err.println("❌ Error finding backups: " + e.getMessage());
        }

        return backups;
    }

    /**
     * Lấy backup history gần đây (limit)
     * @param userId User ID
     * @param limit Số lượng tối đa
     * @return List BackupHistory
     */
    public List<BackupHistory> findRecentBackups(int userId, int limit) {
        List<BackupHistory> backups = new ArrayList<>();
        String sql = "SELECT * FROM BackupHistory WHERE user_id = ? ORDER BY created_at DESC LIMIT ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, userId);
            pstmt.setInt(2, limit);

            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    backups.add(mapResultSetToBackupHistory(rs));
                }
            }

        } catch (SQLException e) {
            System.err.println("❌ Error finding recent backups: " + e.getMessage());
        }

        return backups;
    }

    /**
     * Lấy backup thành công gần nhất
     * @param userId User ID
     * @return BackupHistory hoặc null
     */
    public BackupHistory findLastSuccessfulBackup(int userId) {
        String sql = """
            SELECT * FROM BackupHistory 
            WHERE user_id = ? AND status = 'completed' 
            ORDER BY created_at DESC LIMIT 1
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, userId);

            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return mapResultSetToBackupHistory(rs);
                }
            }

        } catch (SQLException e) {
            System.err.println("❌ Error finding last backup: " + e.getMessage());
        }

        return null;
    }

    /**
     * Đếm số lượng backup của user
     * @param userId User ID
     * @return Số lượng
     */
    public int countBackups(int userId) {
        String sql = "SELECT COUNT(*) FROM BackupHistory WHERE user_id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, userId);

            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }

        } catch (SQLException e) {
            System.err.println("❌ Error counting backups: " + e.getMessage());
        }

        return 0;
    }

    /**
     * Xóa các backup cũ (giữ lại số lượng nhất định)
     * @param userId User ID
     * @param keepCount Số lượng giữ lại
     * @return Số lượng đã xóa
     */
    public int deleteOldBackups(int userId, int keepCount) {
        String sql = """
            DELETE FROM BackupHistory 
            WHERE user_id = ? AND backup_id NOT IN (
                SELECT backup_id FROM BackupHistory 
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
            System.out.println("✅ Deleted " + deleted + " old backup records");
            return deleted;

        } catch (SQLException e) {
            System.err.println("❌ Error deleting old backups: " + e.getMessage());
        }

        return 0;
    }

    /**
     * Map ResultSet sang BackupHistory
     */
    private BackupHistory mapResultSetToBackupHistory(ResultSet rs) throws SQLException {
        BackupHistory backup = new BackupHistory();
        backup.setBackupId(rs.getInt("backup_id"));
        backup.setUserId(rs.getInt("user_id"));
        backup.setBackupPath(rs.getString("backup_path"));
        backup.setBackupSize(rs.getLong("backup_size"));
        backup.setBackupType(rs.getString("backup_type"));
        backup.setStatus(rs.getString("status"));

        String createdAtStr = rs.getString("created_at");
        if (createdAtStr != null) {
            backup.setCreatedAt(DateUtil.fromSQLTimestamp(createdAtStr));
        }

        return backup;
    }
}