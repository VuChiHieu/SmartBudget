package com.smartbudget.dao;

import com.smartbudget.model.Budget;
import com.smartbudget.util.DateUtil;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * DAO class cho bảng Budget
 */
public class BudgetDAO {

    /**
     * Thêm budget mới
     */
    public int insert(Budget budget) {
        String sql = """
            INSERT INTO Budget (user_id, category_id, amount, period, start_date,
                               end_date, alert_threshold, is_active,
                               created_at, updated_at)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            pstmt.setInt(1, budget.getUserId());
            pstmt.setInt(2, budget.getCategoryId());
            pstmt.setDouble(3, budget.getAmount());
            pstmt.setString(4, budget.getPeriod());
            pstmt.setString(5, DateUtil.toSQLDate(budget.getStartDate()));

            if (budget.getEndDate() != null) {
                pstmt.setString(6, DateUtil.toSQLDate(budget.getEndDate()));
            } else {
                pstmt.setNull(6, Types.DATE);
            }

            pstmt.setDouble(7, budget.getAlertThreshold());
            pstmt.setInt(8, budget.getIsActive());

            int affectedRows = pstmt.executeUpdate();

            if (affectedRows > 0) {
                try (ResultSet rs = pstmt.getGeneratedKeys()) {
                    if (rs.next()) {
                        int budgetId = rs.getInt(1);
                        budget.setBudgetId(budgetId);
                        System.out.println("✅ Budget inserted: ID=" + budgetId);
                        return budgetId;
                    }
                }
            }

        } catch (SQLException e) {
            System.err.println("❌ Error inserting budget: " + e.getMessage());
            e.printStackTrace();
        }

        return -1;
    }

    /**
     * Cập nhật budget
     */
    public boolean update(Budget budget) {
        String sql = """
            UPDATE Budget
            SET amount = ?, period = ?, start_date = ?, end_date = ?,
                alert_threshold = ?, is_active = ?, updated_at = CURRENT_TIMESTAMP
            WHERE budget_id = ?
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setDouble(1, budget.getAmount());
            pstmt.setString(2, budget.getPeriod());
            pstmt.setString(3, DateUtil.toSQLDate(budget.getStartDate()));

            if (budget.getEndDate() != null) {
                pstmt.setString(4, DateUtil.toSQLDate(budget.getEndDate()));
            } else {
                pstmt.setNull(4, Types.DATE);
            }

            pstmt.setDouble(5, budget.getAlertThreshold());
            pstmt.setInt(6, budget.getIsActive());
            pstmt.setInt(7, budget.getBudgetId());

            int affectedRows = pstmt.executeUpdate();

            if (affectedRows > 0) {
                System.out.println("✅ Budget updated: ID=" + budget.getBudgetId());
                return true;
            }

        } catch (SQLException e) {
            System.err.println("❌ Error updating budget: " + e.getMessage());
        }

        return false;
    }

    /**
     * Xóa budget
     */
    public boolean delete(int budgetId) {
        String sql = "DELETE FROM Budget WHERE budget_id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, budgetId);
            int affectedRows = pstmt.executeUpdate();

            if (affectedRows > 0) {
                System.out.println("✅ Budget deleted: ID=" + budgetId);
                return true;
            }

        } catch (SQLException e) {
            System.err.println("❌ Error deleting budget: " + e.getMessage());
        }

        return false;
    }

    /**
     * Tìm budget theo ID
     */
    public Budget findById(int budgetId) {
        String sql = """
            SELECT b.*, c.category_name, c.icon as category_icon, c.color as category_color
            FROM Budget b
            LEFT JOIN Category c ON b.category_id = c.category_id
            WHERE b.budget_id = ?
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, budgetId);

            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return mapResultSetToBudget(rs);
                }
            }

        } catch (SQLException e) {
            System.err.println("❌ Error finding budget: " + e.getMessage());
        }

        return null;
    }

    /**
     * Lấy tất cả budgets của user
     */
    public List<Budget> findByUserId(int userId) {
        List<Budget> budgets = new ArrayList<>();
        String sql = """
            SELECT b.*, c.category_name, c.icon as category_icon, c.color as category_color
            FROM Budget b
            LEFT JOIN Category c ON b.category_id = c.category_id
            WHERE b.user_id = ?
            ORDER BY b.created_at DESC
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, userId);

            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    budgets.add(mapResultSetToBudget(rs));
                }
            }

        } catch (SQLException e) {
            System.err.println("❌ Error finding budgets: " + e.getMessage());
        }

        return budgets;
    }

    /**
     * Lấy budgets active
     */
    public List<Budget> findActiveByUserId(int userId) {
        List<Budget> budgets = new ArrayList<>();
        String sql = """
            SELECT b.*, c.category_name, c.icon as category_icon, c.color as category_color
            FROM Budget b
            LEFT JOIN Category c ON b.category_id = c.category_id
            WHERE b.user_id = ? AND b.is_active = 1
            AND (b.end_date IS NULL OR b.end_date >= date('now'))
            ORDER BY b.created_at DESC
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, userId);

            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    budgets.add(mapResultSetToBudget(rs));
                }
            }

        } catch (SQLException e) {
            System.err.println("❌ Error finding active budgets: " + e.getMessage());
        }

        return budgets;
    }

    /**
     * ⭐ Lấy budget với chi tiêu thực tế
     */
    public List<Budget> getBudgetVsActual(int userId) {
        String sql = """
            SELECT
                budget_id,
                user_id,
                category_id,
                category_name,
                icon,
                color,
                budget_amount,
                period,
                start_date,
                end_date,
                alert_threshold,
                is_active,
                actual_spent,
                remaining,
                usage_percentage
            FROM BudgetVsActual
            WHERE user_id = ?
            ORDER BY usage_percentage DESC
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, userId);
            ResultSet rs = stmt.executeQuery();

            List<Budget> budgets = new ArrayList<>();
            while (rs.next()) {
                Budget budget = new Budget();
                budget.setBudgetId(rs.getInt("budget_id"));
                budget.setUserId(rs.getInt("user_id"));
                budget.setCategoryId(rs.getInt("category_id"));
                budget.setCategoryName(rs.getString("category_name"));
                budget.setCategoryIcon(rs.getString("icon"));
                budget.setCategoryColor(rs.getString("color"));
                budget.setAmount(rs.getDouble("budget_amount"));
                budget.setPeriod(rs.getString("period"));
                budget.setStartDate(LocalDate.parse(rs.getString("start_date")));

                String endDateStr = rs.getString("end_date");
                if (endDateStr != null) {
                    budget.setEndDate(LocalDate.parse(endDateStr));
                }

                budget.setAlertThreshold(rs.getDouble("alert_threshold"));
                budget.setActive(rs.getBoolean("is_active"));
                budget.setSpentAmount(rs.getDouble("actual_spent"));

                budgets.add(budget);
            }

            return budgets;

        } catch (SQLException e) {
            System.err.println("❌ Error getting budget vs actual: " + e.getMessage());
            e.printStackTrace();
            return new ArrayList<>();
        }
    }

    /**
     * Kiểm tra user đã có budget cho category này chưa (trong cùng period)
     */
    public boolean existsBudgetForCategory(int userId, int categoryId, String period, LocalDate startDate) {
        String sql = """
            SELECT COUNT(*) 
            FROM Budget 
            WHERE user_id = ? AND category_id = ? AND period = ? AND start_date = ?
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, userId);
            pstmt.setInt(2, categoryId);
            pstmt.setString(3, period);
            pstmt.setString(4, DateUtil.toSQLDate(startDate));

            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1) > 0;
                }
            }

        } catch (SQLException e) {
            System.err.println("❌ Error checking budget existence: " + e.getMessage());
        }

        return false;
    }

    /**
     * ⭐ Tính tổng chi tiêu cho budget
     */
    public double calculateSpentAmount(int budgetId) {
        String sql = """
            SELECT COALESCE(SUM(t.amount), 0) as spent
            FROM Budget b
            LEFT JOIN 'Transaction' t ON t.category_id = b.category_id
                AND t.type = 'expense'
                AND t.user_id = b.user_id
                AND t.transaction_date >= b.start_date 
                AND (b.end_date IS NULL OR t.transaction_date <= b.end_date)
            WHERE b.budget_id = ?
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, budgetId);

            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getDouble("spent");
                }
            }

        } catch (SQLException e) {
            System.err.println("❌ Error calculating spent amount: " + e.getMessage());
        }

        return 0;
    }

    /**
     * ⭐ Lấy tất cả active budgets và tính spent amount
     */
    public List<Budget> getAllActiveBudgetsWithSpent(int userId) {
        List<Budget> budgets = findActiveByUserId(userId);

        // Tính spent amount cho mỗi budget
        for (Budget budget : budgets) {
            double spent = calculateSpentAmount(budget.getBudgetId());
            budget.setSpentAmount(spent);
        }

        return budgets;
    }

    /**
     * ⭐ Kiểm tra budget alert cho category
     */
    public Budget checkBudgetAlert(int userId, int categoryId, LocalDate transactionDate) {
        List<Budget> activeBudgets = findActiveByUserId(userId);

        for (Budget budget : activeBudgets) {
            // Kiểm tra category và date range
            if (budget.getCategoryId() == categoryId &&
                    !transactionDate.isBefore(budget.getStartDate()) &&
                    (budget.getEndDate() == null || !transactionDate.isAfter(budget.getEndDate()))) {

                // Tính spent amount
                double spent = calculateSpentAmount(budget.getBudgetId());
                budget.setSpentAmount(spent);

                // Kiểm tra nếu vượt threshold
                if (budget.isAlertTriggered()) {
                    return budget;
                }
            }
        }

        return null;
    }

    /**
     * Map ResultSet sang Budget object
     */
    private Budget mapResultSetToBudget(ResultSet rs) throws SQLException {
        Budget budget = new Budget();

        budget.setBudgetId(rs.getInt("budget_id"));
        budget.setUserId(rs.getInt("user_id"));
        budget.setCategoryId(rs.getInt("category_id"));
        try {
            budget.setAmount(rs.getDouble("budget_amount"));
        } catch (SQLException e) {
            budget.setAmount(rs.getDouble("amount"));
        }
        budget.setPeriod(rs.getString("period"));
        budget.setAlertThreshold(rs.getDouble("alert_threshold"));
        budget.setActive(rs.getBoolean("is_active"));

        // Parse dates
        String startDateStr = rs.getString("start_date");
        if (startDateStr != null) {
            budget.setStartDate(LocalDate.parse(startDateStr));
        }

        String endDateStr = rs.getString("end_date");
        if (endDateStr != null) {
            budget.setEndDate(LocalDate.parse(endDateStr));
        }

        // Parse timestamps
        String createdAtStr = rs.getString("created_at");
        if (createdAtStr != null) {
            budget.setCreatedAt(DateUtil.fromSQLTimestamp(createdAtStr));
        }

        String updatedAtStr = rs.getString("updated_at");
        if (updatedAtStr != null) {
            budget.setUpdatedAt(DateUtil.fromSQLTimestamp(updatedAtStr));
        }

        // Category info (nếu có JOIN)
        try {
            String categoryName = rs.getString("category_name");
            if (categoryName != null) {
                budget.setCategoryName(categoryName);
            }

            String categoryIcon = rs.getString("category_icon");
            if (categoryIcon != null) {
                budget.setCategoryIcon(categoryIcon);
            }

            String categoryColor = rs.getString("category_color");
            if (categoryColor != null) {
                budget.setCategoryColor(categoryColor);
            }
        } catch (SQLException ignored) {
            // Không có JOIN với Category
        }

        return budget;
    }
}