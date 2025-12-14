package com.smartbudget.dao;

import com.smartbudget.model.Transaction;
import com.smartbudget.util.DateUtil;
import com.smartbudget.util.SessionManager;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * DAO class cho bảng Transaction
 * Xử lý các thao tác CRUD với giao dịch thu/chi
 */
public class TransactionDAO {

    /**
     * Thêm transaction mới
     * @param transaction Transaction cần thêm
     * @return transaction_id hoặc -1 nếu thất bại
     */
    public int insert(Transaction transaction) {
        String sql = """
            INSERT INTO 'Transaction' (user_id, category_id, type, amount, transaction_date,
                                      note, attachment_path, is_recurring, recurring_id, location,
                                      created_at, updated_at)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            pstmt.setInt(1, transaction.getUserId());
            pstmt.setInt(2, transaction.getCategoryId());
            pstmt.setString(3, transaction.getType());
            pstmt.setDouble(4, transaction.getAmount());
            pstmt.setString(5, DateUtil.toSQLDate(transaction.getTransactionDate()));
            pstmt.setString(6, transaction.getNote());
            pstmt.setString(7, transaction.getAttachmentPath());
            pstmt.setInt(8, transaction.getIsRecurring());

            // recurring_id có thể null
            if (transaction.getRecurringId() != null) {
                pstmt.setInt(9, transaction.getRecurringId());
            } else {
                pstmt.setNull(9, Types.INTEGER);
            }

            pstmt.setString(10, transaction.getLocation());

            int affectedRows = pstmt.executeUpdate();

            if (affectedRows > 0) {
                try (ResultSet rs = pstmt.getGeneratedKeys()) {
                    if (rs.next()) {
                        int transactionId = rs.getInt(1);
                        transaction.setTransactionId(transactionId);
                        System.out.println("✅ Transaction inserted: ID=" + transactionId +
                                ", Amount=" + transaction.getAmount());
                        return transactionId;
                    }
                }
            }

        } catch (SQLException e) {
            System.err.println("❌ Error inserting transaction: " + e.getMessage());
            e.printStackTrace();
        }

        return -1;
    }

    /**
     * Cập nhật transaction
     * @param transaction Transaction cần cập nhật
     * @return true nếu thành công
     */
    public boolean update(Transaction transaction) {
        String sql = """
            UPDATE 'Transaction'
            SET category_id = ?, type = ?, amount = ?, transaction_date = ?,
                note = ?, attachment_path = ?, location = ?, updated_at = CURRENT_TIMESTAMP
            WHERE transaction_id = ?
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, transaction.getCategoryId());
            pstmt.setString(2, transaction.getType());
            pstmt.setDouble(3, transaction.getAmount());
            pstmt.setString(4, DateUtil.toSQLDate(transaction.getTransactionDate()));
            pstmt.setString(5, transaction.getNote());
            pstmt.setString(6, transaction.getAttachmentPath());
            pstmt.setString(7, transaction.getLocation());
            pstmt.setInt(8, transaction.getTransactionId());

            int affectedRows = pstmt.executeUpdate();

            if (affectedRows > 0) {
                System.out.println("✅ Transaction updated: ID=" + transaction.getTransactionId());
                return true;
            }

        } catch (SQLException e) {
            System.err.println("❌ Error updating transaction: " + e.getMessage());
        }

        return false;
    }

    /**
     * Xóa transaction
     * @param transactionId Transaction ID
     * @return true nếu thành công
     */
    public boolean delete(int transactionId) {
        String sql = "DELETE FROM 'Transaction' WHERE transaction_id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, transactionId);
            int affectedRows = pstmt.executeUpdate();

            if (affectedRows > 0) {
                System.out.println("✅ Transaction deleted: ID=" + transactionId);
                return true;
            }

        } catch (SQLException e) {
            System.err.println("❌ Error deleting transaction: " + e.getMessage());
        }

        return false;
    }

    /**
     * Tìm transaction theo ID
     * @param transactionId Transaction ID
     * @return Transaction hoặc null
     */
    public Transaction findById(int transactionId) {
        String sql = """
            SELECT t.*, c.category_name, c.icon as category_icon
            FROM 'Transaction' t
            LEFT JOIN Category c ON t.category_id = c.category_id
            WHERE t.transaction_id = ?
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, transactionId);

            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return mapResultSetToTransaction(rs);
                }
            }

        } catch (SQLException e) {
            System.err.println("❌ Error finding transaction: " + e.getMessage());
        }

        return null;
    }

    /**
     * Lấy tất cả transactions của user
     * @param userId User ID
     * @return List transactions
     */
    public List<Transaction> findByUserId(int userId) {
        List<Transaction> transactions = new ArrayList<>();
        String sql = """
            SELECT t.*, c.category_name, c.icon as category_icon
            FROM 'Transaction' t
            LEFT JOIN Category c ON t.category_id = c.category_id
            WHERE t.user_id = ?
            ORDER BY t.transaction_date DESC, t.created_at DESC
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, userId);

            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    transactions.add(mapResultSetToTransaction(rs));
                }
            }

        } catch (SQLException e) {
            System.err.println("❌ Error finding transactions: " + e.getMessage());
        }

        return transactions;
    }

    /**
     * Lấy transactions theo user và type
     * @param userId User ID
     * @param type "income" hoặc "expense"
     * @return List transactions
     */
    public List<Transaction> findByUserIdAndType(int userId, String type) {
        List<Transaction> transactions = new ArrayList<>();
        String sql = """
            SELECT t.*, c.category_name, c.icon as category_icon
            FROM 'Transaction' t
            LEFT JOIN Category c ON t.category_id = c.category_id
            WHERE t.user_id = ? AND t.type = ?
            ORDER BY t.transaction_date DESC, t.created_at DESC
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, userId);
            pstmt.setString(2, type);

            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    transactions.add(mapResultSetToTransaction(rs));
                }
            }

        } catch (SQLException e) {
            System.err.println("❌ Error finding transactions by type: " + e.getMessage());
        }

        return transactions;
    }

    /**
     * Lấy transactions theo khoảng thời gian
     * @param userId User ID
     * @param startDate Ngày bắt đầu
     * @param endDate Ngày kết thúc
     * @return List transactions
     */
    public List<Transaction> findByDateRange(int userId, LocalDate startDate, LocalDate endDate) {
        List<Transaction> transactions = new ArrayList<>();
        String sql = """
            SELECT t.*, c.category_name, c.icon as category_icon
            FROM 'Transaction' t
            LEFT JOIN Category c ON t.category_id = c.category_id
            WHERE t.user_id = ? AND t.transaction_date BETWEEN ? AND ?
            ORDER BY t.transaction_date DESC, t.created_at DESC
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, userId);
            pstmt.setString(2, DateUtil.toSQLDate(startDate));
            pstmt.setString(3, DateUtil.toSQLDate(endDate));

            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    transactions.add(mapResultSetToTransaction(rs));
                }
            }

        } catch (SQLException e) {
            System.err.println("❌ Error finding transactions by date range: " + e.getMessage());
        }

        return transactions;
    }

    /**
     * Lấy transactions gần đây (limit)
     * @param userId User ID
     * @param limit Số lượng tối đa
     * @return List transactions
     */
    public List<Transaction> findRecentTransactions(int userId, int limit) {
        List<Transaction> transactions = new ArrayList<>();
        String sql = """
            SELECT t.*, c.category_name, c.icon as category_icon
            FROM 'Transaction' t
            LEFT JOIN Category c ON t.category_id = c.category_id
            WHERE t.user_id = ?
            ORDER BY t.transaction_date DESC, t.created_at DESC
            LIMIT ?
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, userId);
            pstmt.setInt(2, limit);

            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    transactions.add(mapResultSetToTransaction(rs));
                }
            }

        } catch (SQLException e) {
            System.err.println("❌ Error finding recent transactions: " + e.getMessage());
        }

        return transactions;
    }

    /**
     * Tìm kiếm transactions theo keyword
     * @param userId User ID
     * @param keyword Từ khóa tìm trong note
     * @return List transactions
     */
    public List<Transaction> searchByNote(int userId, String keyword) {
        List<Transaction> transactions = new ArrayList<>();
        String sql = """
            SELECT t.*, c.category_name, c.icon as category_icon
            FROM 'Transaction' t
            LEFT JOIN Category c ON t.category_id = c.category_id
            WHERE t.user_id = ? AND t.note LIKE ?
            ORDER BY t.transaction_date DESC
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, userId);
            pstmt.setString(2, "%" + keyword + "%");

            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    transactions.add(mapResultSetToTransaction(rs));
                }
            }

        } catch (SQLException e) {
            System.err.println("❌ Error searching transactions: " + e.getMessage());
        }

        return transactions;
    }

    /**
     * Tính tổng thu/chi theo type
     * @param userId User ID
     * @param type "income" hoặc "expense"
     * @param startDate Ngày bắt đầu (null = tất cả)
     * @param endDate Ngày kết thúc (null = tất cả)
     * @return Tổng số tiền
     */
    public double calculateTotal(int userId, String type, LocalDate startDate, LocalDate endDate) {
        StringBuilder sql = new StringBuilder("""
            SELECT COALESCE(SUM(amount), 0) as total
            FROM 'Transaction'
            WHERE user_id = ? AND type = ?
        """);

        if (startDate != null && endDate != null) {
            sql.append(" AND transaction_date BETWEEN ? AND ?");
        }

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql.toString())) {

            pstmt.setInt(1, userId);
            pstmt.setString(2, type);

            if (startDate != null && endDate != null) {
                pstmt.setString(3, DateUtil.toSQLDate(startDate));
                pstmt.setString(4, DateUtil.toSQLDate(endDate));
            }

            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getDouble("total");
                }
            }

        } catch (SQLException e) {
            System.err.println("❌ Error calculating total: " + e.getMessage());
        }

        return 0;
    }

    /**
     * Tính tổng chi tiêu theo category
     * @param userId User ID
     * @param categoryId Category ID
     * @param startDate Ngày bắt đầu
     * @param endDate Ngày kết thúc
     * @return Tổng số tiền
     */
    public double calculateTotalByCategory(int userId, int categoryId, LocalDate startDate, LocalDate endDate) {
        String sql = """
            SELECT COALESCE(SUM(amount), 0) as total
            FROM 'Transaction'
            WHERE user_id = ? AND category_id = ? AND transaction_date BETWEEN ? AND ?
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, userId);
            pstmt.setInt(2, categoryId);
            pstmt.setString(3, DateUtil.toSQLDate(startDate));
            pstmt.setString(4, DateUtil.toSQLDate(endDate));

            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getDouble("total");
                }
            }

        } catch (SQLException e) {
            System.err.println("❌ Error calculating total by category: " + e.getMessage());
        }

        return 0;
    }

    /**
     * Đếm số lượng transactions
     * @param userId User ID
     * @return Số lượng
     */
    public int countTransactions(int userId) {
        String sql = "SELECT COUNT(*) FROM 'Transaction' WHERE user_id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, userId);

            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }

        } catch (SQLException e) {
            System.err.println("❌ Error counting transactions: " + e.getMessage());
        }

        return 0;
    }

    /**
     * Đếm số lượng transactions theo category
     * @param categoryId Category ID
     * @return Số lượng
     */
    public int countTransactionsByCategory(int categoryId) {
        String sql = "SELECT COUNT(*) FROM 'Transaction' WHERE category_id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, categoryId);

            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }

        } catch (SQLException e) {
            System.err.println("❌ Error counting transactions by category: " + e.getMessage());
        }

        return 0;
    }

    /**
     * Xóa tất cả transactions của user (dùng khi xóa account)
     * @param userId User ID
     * @return true nếu thành công
     */
    public boolean deleteAllByUserId(int userId) {
        String sql = "DELETE FROM 'Transaction' WHERE user_id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, userId);
            int affectedRows = pstmt.executeUpdate();

            System.out.println("✅ Deleted " + affectedRows + " transactions for user " + userId);
            return true;

        } catch (SQLException e) {
            System.err.println("❌ Error deleting all transactions: " + e.getMessage());
        }

        return false;
    }

    /**
     * Map ResultSet sang Transaction object
     * @param rs ResultSet
     * @return Transaction
     */
    private Transaction mapResultSetToTransaction(ResultSet rs) throws SQLException {
        Transaction transaction = new Transaction();

        transaction.setTransactionId(rs.getInt("transaction_id"));
        transaction.setUserId(rs.getInt("user_id"));
        transaction.setCategoryId(rs.getInt("category_id"));
        transaction.setType(rs.getString("type"));
        transaction.setAmount(rs.getDouble("amount"));

        // Parse date
        String dateStr = rs.getString("transaction_date");
        if (dateStr != null) {
            transaction.setTransactionDate(LocalDate.parse(dateStr));
        }

        transaction.setNote(rs.getString("note"));
        transaction.setAttachmentPath(rs.getString("attachment_path"));
        transaction.setIsRecurring(rs.getInt("is_recurring"));

        // recurring_id có thể null
        int recurringId = rs.getInt("recurring_id");
        if (!rs.wasNull()) {
            transaction.setRecurringId(recurringId);
        }

        transaction.setLocation(rs.getString("location"));

        // Parse timestamps
        String createdAtStr = rs.getString("created_at");
        if (createdAtStr != null) {
            transaction.setCreatedAt(DateUtil.fromSQLTimestamp(createdAtStr));
        }

        String updatedAtStr = rs.getString("updated_at");
        if (updatedAtStr != null) {
            transaction.setUpdatedAt(DateUtil.fromSQLTimestamp(updatedAtStr));
        }

        // Thông tin category (nếu có JOIN)
        try {
            String categoryName = rs.getString("category_name");
            if (categoryName != null) {
                transaction.setCategoryName(categoryName);
            }

            String categoryIcon = rs.getString("category_icon");
            if (categoryIcon != null) {
                transaction.setCategoryIcon(categoryIcon);
            }
        } catch (SQLException ignored) {
            // Không có JOIN với Category
        }

        return transaction;
    }
}