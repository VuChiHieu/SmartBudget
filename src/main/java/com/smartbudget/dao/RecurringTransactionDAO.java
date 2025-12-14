package com.smartbudget.dao;

import com.smartbudget.model.RecurringTransaction;
import com.smartbudget.util.DateUtil;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * DAO class cho bảng RecurringTransaction
 * Xử lý giao dịch định kỳ (lương, tiền thuê, hóa đơn, etc.)
 * ⭐ MERGED VERSION: Kết hợp tính năng từ cả 2 file
 */
public class RecurringTransactionDAO {

    /**
     * ⭐ FIXED METHOD: Tìm tất cả recurring DUE hoặc OVERDUE (next_occurrence <= today)
     * Thay vì chỉ tìm next_occurrence = today - Hỗ trợ backfill các ngày bị thiếu
     * @return List recurring transactions cần xử lý
     */
    public List<RecurringTransaction> findDueOrOverdue() {
        List<RecurringTransaction> recurrings = new ArrayList<>();
        String sql = """
            SELECT r.*, c.category_name, c.icon as category_icon
            FROM RecurringTransaction r
            LEFT JOIN Category c ON r.category_id = c.category_id
            WHERE r.is_active = 1
            AND r.next_occurrence <= ?
            AND (r.end_date IS NULL OR r.end_date >= ?)
            ORDER BY r.next_occurrence ASC
        """;

        LocalDate today = LocalDate.now();

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, DateUtil.toSQLDate(today));
            pstmt.setString(2, DateUtil.toSQLDate(today));

            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    recurrings.add(mapResultSetToRecurring(rs));
                }
            }

            System.out.println("📊 Found " + recurrings.size() +
                    " recurring transaction(s) due or overdue");

        } catch (SQLException e) {
            System.err.println("❌ Error finding due/overdue recurring transactions: " + e.getMessage());
            e.printStackTrace();
        }

        return recurrings;
    }

    /**
     * Legacy method - giữ lại để tương thích với code cũ
     * Gọi đến findDueOrOverdue() để có tính năng backfill
     * @return List recurring transactions
     */
    public List<RecurringTransaction> findDueToday() {
        return findDueOrOverdue();
    }

    /**
     * Thêm recurring transaction mới
     * @param recurring RecurringTransaction
     * @return recurring_id hoặc -1 nếu thất bại
     */
    public int insert(RecurringTransaction recurring) {
        String sql = """
            INSERT INTO RecurringTransaction (user_id, category_id, type, amount, frequency,
                                             start_date, end_date, next_occurrence, note, is_active,
                                             created_at, updated_at)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            pstmt.setInt(1, recurring.getUserId());
            pstmt.setInt(2, recurring.getCategoryId());
            pstmt.setString(3, recurring.getType());
            pstmt.setDouble(4, recurring.getAmount());
            pstmt.setString(5, recurring.getFrequency());
            pstmt.setString(6, DateUtil.toSQLDate(recurring.getStartDate()));

            // end_date có thể null
            if (recurring.getEndDate() != null) {
                pstmt.setString(7, DateUtil.toSQLDate(recurring.getEndDate()));
            } else {
                pstmt.setNull(7, Types.DATE);
            }

            pstmt.setString(8, DateUtil.toSQLDate(recurring.getNextOccurrence()));
            pstmt.setString(9, recurring.getNote());
            pstmt.setInt(10, recurring.getIsActive());

            int affectedRows = pstmt.executeUpdate();

            if (affectedRows > 0) {
                try (ResultSet rs = pstmt.getGeneratedKeys()) {
                    if (rs.next()) {
                        int recurringId = rs.getInt(1);
                        recurring.setRecurringId(recurringId);
                        System.out.println("✅ RecurringTransaction inserted: ID=" + recurringId);
                        return recurringId;
                    }
                }
            }

        } catch (SQLException e) {
            System.err.println("❌ Error inserting recurring transaction: " + e.getMessage());
            e.printStackTrace();
        }

        return -1;
    }

    /**
     * Cập nhật recurring transaction
     * @param recurring RecurringTransaction
     * @return true nếu thành công
     */
    public boolean update(RecurringTransaction recurring) {
        String sql = """
            UPDATE RecurringTransaction
            SET category_id = ?, type = ?, amount = ?, frequency = ?,
                start_date = ?, end_date = ?, next_occurrence = ?, note = ?,
                is_active = ?, updated_at = CURRENT_TIMESTAMP
            WHERE recurring_id = ?
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, recurring.getCategoryId());
            pstmt.setString(2, recurring.getType());
            pstmt.setDouble(3, recurring.getAmount());
            pstmt.setString(4, recurring.getFrequency());
            pstmt.setString(5, DateUtil.toSQLDate(recurring.getStartDate()));

            if (recurring.getEndDate() != null) {
                pstmt.setString(6, DateUtil.toSQLDate(recurring.getEndDate()));
            } else {
                pstmt.setNull(6, Types.DATE);
            }

            pstmt.setString(7, DateUtil.toSQLDate(recurring.getNextOccurrence()));
            pstmt.setString(8, recurring.getNote());
            pstmt.setInt(9, recurring.getIsActive());
            pstmt.setInt(10, recurring.getRecurringId());

            int affectedRows = pstmt.executeUpdate();

            if (affectedRows > 0) {
                System.out.println("✅ RecurringTransaction updated: ID=" + recurring.getRecurringId());
                return true;
            }

        } catch (SQLException e) {
            System.err.println("❌ Error updating recurring transaction: " + e.getMessage());
        }

        return false;
    }

    /**
     * Cập nhật next_occurrence sau khi tạo transaction
     * @param recurringId Recurring ID
     * @param newNextOccurrence Ngày tiếp theo
     * @return true nếu thành công
     */
    public boolean updateNextOccurrence(int recurringId, LocalDate newNextOccurrence) {
        String sql = """
            UPDATE RecurringTransaction
            SET next_occurrence = ?, updated_at = CURRENT_TIMESTAMP
            WHERE recurring_id = ?
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, DateUtil.toSQLDate(newNextOccurrence));
            pstmt.setInt(2, recurringId);

            return pstmt.executeUpdate() > 0;

        } catch (SQLException e) {
            System.err.println("❌ Error updating next occurrence: " + e.getMessage());
        }

        return false;
    }

    /**
     * Xóa recurring transaction
     * @param recurringId Recurring ID
     * @return true nếu thành công
     */
    public boolean delete(int recurringId) {
        String sql = "DELETE FROM RecurringTransaction WHERE recurring_id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, recurringId);
            int affectedRows = pstmt.executeUpdate();

            if (affectedRows > 0) {
                System.out.println("✅ RecurringTransaction deleted: ID=" + recurringId);
                return true;
            }

        } catch (SQLException e) {
            System.err.println("❌ Error deleting recurring transaction: " + e.getMessage());
        }

        return false;
    }

    /**
     * Deactivate recurring transaction (soft delete)
     * @param recurringId Recurring ID
     * @return true nếu thành công
     */
    public boolean deactivate(int recurringId) {
        String sql = "UPDATE RecurringTransaction SET is_active = 0 WHERE recurring_id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, recurringId);
            return pstmt.executeUpdate() > 0;

        } catch (SQLException e) {
            System.err.println("❌ Error deactivating recurring transaction: " + e.getMessage());
        }

        return false;
    }

    /**
     * Tìm recurring transaction theo ID
     * @param recurringId Recurring ID
     * @return RecurringTransaction hoặc null
     */
    public RecurringTransaction findById(int recurringId) {
        String sql = """
            SELECT r.*, c.category_name, c.icon as category_icon
            FROM RecurringTransaction r
            LEFT JOIN Category c ON r.category_id = c.category_id
            WHERE r.recurring_id = ?
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, recurringId);

            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return mapResultSetToRecurring(rs);
                }
            }

        } catch (SQLException e) {
            System.err.println("❌ Error finding recurring transaction: " + e.getMessage());
        }

        return null;
    }

    /**
     * Lấy tất cả recurring transactions của user
     * @param userId User ID
     * @return List recurring transactions
     */
    public List<RecurringTransaction> findByUserId(int userId) {
        List<RecurringTransaction> recurrings = new ArrayList<>();
        String sql = """
            SELECT r.*, c.category_name, c.icon as category_icon
            FROM RecurringTransaction r
            LEFT JOIN Category c ON r.category_id = c.category_id
            WHERE r.user_id = ?
            ORDER BY r.next_occurrence ASC
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, userId);

            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    recurrings.add(mapResultSetToRecurring(rs));
                }
            }

        } catch (SQLException e) {
            System.err.println("❌ Error finding recurring transactions: " + e.getMessage());
        }

        return recurrings;
    }

    /**
     * Lấy recurring transactions active
     * @param userId User ID
     * @return List recurring transactions
     */
    public List<RecurringTransaction> findActiveByUserId(int userId) {
        List<RecurringTransaction> recurrings = new ArrayList<>();
        String sql = """
            SELECT r.*, c.category_name, c.icon as category_icon
            FROM RecurringTransaction r
            LEFT JOIN Category c ON r.category_id = c.category_id
            WHERE r.user_id = ? AND r.is_active = 1
            ORDER BY r.next_occurrence ASC
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, userId);

            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    recurrings.add(mapResultSetToRecurring(rs));
                }
            }

        } catch (SQLException e) {
            System.err.println("❌ Error finding active recurring transactions: " + e.getMessage());
        }

        return recurrings;
    }

    /**
     * Lấy recurring transactions sắp đến hạn (trong X ngày tới)
     * @param userId User ID
     * @param daysAhead Số ngày tính từ hôm nay
     * @return List recurring transactions
     */
    public List<RecurringTransaction> findUpcoming(int userId, int daysAhead) {
        List<RecurringTransaction> recurrings = new ArrayList<>();
        String sql = """
            SELECT r.*, c.category_name, c.icon as category_icon
            FROM RecurringTransaction r
            LEFT JOIN Category c ON r.category_id = c.category_id
            WHERE r.user_id = ? AND r.is_active = 1 
            AND r.next_occurrence BETWEEN ? AND ?
            ORDER BY r.next_occurrence ASC
        """;

        LocalDate today = LocalDate.now();
        LocalDate futureDate = today.plusDays(daysAhead);

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, userId);
            pstmt.setString(2, DateUtil.toSQLDate(today));
            pstmt.setString(3, DateUtil.toSQLDate(futureDate));

            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    recurrings.add(mapResultSetToRecurring(rs));
                }
            }

        } catch (SQLException e) {
            System.err.println("❌ Error finding upcoming recurring transactions: " + e.getMessage());
        }

        return recurrings;
    }

    /**
     * Đếm số lượng recurring transactions
     * @param userId User ID
     * @return Số lượng
     */
    public int countByUserId(int userId) {
        String sql = "SELECT COUNT(*) FROM RecurringTransaction WHERE user_id = ? AND is_active = 1";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, userId);

            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }

        } catch (SQLException e) {
            System.err.println("❌ Error counting recurring transactions: " + e.getMessage());
        }

        return 0;
    }

    /**
     * Map ResultSet sang RecurringTransaction object
     * @param rs ResultSet
     * @return RecurringTransaction
     */
    private RecurringTransaction mapResultSetToRecurring(ResultSet rs) throws SQLException {
        RecurringTransaction recurring = new RecurringTransaction();

        recurring.setRecurringId(rs.getInt("recurring_id"));
        recurring.setUserId(rs.getInt("user_id"));
        recurring.setCategoryId(rs.getInt("category_id"));
        recurring.setType(rs.getString("type"));
        recurring.setAmount(rs.getDouble("amount"));
        recurring.setFrequency(rs.getString("frequency"));

        // Parse dates
        String startDateStr = rs.getString("start_date");
        if (startDateStr != null) {
            recurring.setStartDate(LocalDate.parse(startDateStr));
        }

        String endDateStr = rs.getString("end_date");
        if (endDateStr != null) {
            recurring.setEndDate(LocalDate.parse(endDateStr));
        }

        String nextOccurrenceStr = rs.getString("next_occurrence");
        if (nextOccurrenceStr != null) {
            recurring.setNextOccurrence(LocalDate.parse(nextOccurrenceStr));
        }

        recurring.setNote(rs.getString("note"));
        recurring.setIsActive(rs.getInt("is_active"));

        // Parse timestamps
        String createdAtStr = rs.getString("created_at");
        if (createdAtStr != null) {
            recurring.setCreatedAt(DateUtil.fromSQLTimestamp(createdAtStr));
        }

        String updatedAtStr = rs.getString("updated_at");
        if (updatedAtStr != null) {
            recurring.setUpdatedAt(DateUtil.fromSQLTimestamp(updatedAtStr));
        }

        // Thông tin category (nếu có JOIN)
        try {
            String categoryName = rs.getString("category_name");
            if (categoryName != null) {
                recurring.setCategoryName(categoryName);
            }

            String categoryIcon = rs.getString("category_icon");
            if (categoryIcon != null) {
                recurring.setCategoryIcon(categoryIcon);
            }
        } catch (SQLException ignored) {
            // Không có JOIN với Category
        }

        return recurring;
    }
}