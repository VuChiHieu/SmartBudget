package com.smartbudget.dao;

import com.smartbudget.model.Category;
import com.smartbudget.util.DateUtil;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * DAO class cho bảng Category
 */
public class CategoryDAO {

    /**
     * Thêm category mới
     * @param category Category
     * @return category_id hoặc -1 nếu thất bại
     */
    public int insert(Category category) {
        String sql = """
            INSERT INTO Category (user_id, category_name, type, icon, color,
                                 is_default, is_active, display_order,
                                 created_at, updated_at)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            pstmt.setInt(1, category.getUserId());
            pstmt.setString(2, category.getCategoryName());
            pstmt.setString(3, category.getType());
            pstmt.setString(4, category.getIcon());
            pstmt.setString(5, category.getColor());
            pstmt.setInt(6, category.getIsDefault());
            pstmt.setInt(7, category.getIsActive());
            pstmt.setInt(8, category.getDisplayOrder());

            int affectedRows = pstmt.executeUpdate();

            if (affectedRows > 0) {
                try (ResultSet rs = pstmt.getGeneratedKeys()) {
                    if (rs.next()) {
                        int categoryId = rs.getInt(1);
                        category.setCategoryId(categoryId);
                        System.out.println("✅ Category inserted: " + category.getCategoryName());
                        return categoryId;
                    }
                }
            }

        } catch (SQLException e) {
            System.err.println("❌ Error inserting category: " + e.getMessage());
        }

        return -1;
    }

    /**
     * Tạo các danh mục mặc định cho user mới
     * @param userId User ID
     * @return true nếu thành công
     */
    public boolean createDefaultCategories(int userId) {
        List<Category> defaultCategories = new ArrayList<>();

        // Danh mục chi tiêu (expense)
        defaultCategories.add(new Category(userId, "Ăn uống", "expense", "🍔", "#EF4444"));
        defaultCategories.add(new Category(userId, "Di chuyển", "expense", "🚗", "#F59E0B"));
        defaultCategories.add(new Category(userId, "Mua sắm", "expense", "🛍", "#EC4899"));
        defaultCategories.add(new Category(userId, "Giải trí", "expense", "🎮", "#8B5CF6"));
        defaultCategories.add(new Category(userId, "Học tập", "expense", "📚", "#3B82F6"));
        defaultCategories.add(new Category(userId, "Y tế", "expense", "💊", "#10B981"));
        defaultCategories.add(new Category(userId, "Hóa đơn", "expense", "📄", "#6366F1"));
        defaultCategories.add(new Category(userId, "Khác", "expense", "📦", "#6B7280"));

        // Danh mục thu nhập (income)
        defaultCategories.add(new Category(userId, "Lương", "income", "💰", "#10B981"));
        defaultCategories.add(new Category(userId, "Thưởng", "income", "🎁", "#F59E0B"));
        defaultCategories.add(new Category(userId, "Đầu tư", "income", "📈", "#3B82F6"));
        defaultCategories.add(new Category(userId, "Thu nhập khác", "income", "💵", "#6B7280"));

        int displayOrder = 1;
        for (Category category : defaultCategories) {
            category.setIsDefault(1); // Đánh dấu là danh mục mặc định
            category.setDisplayOrder(displayOrder++);

            if (insert(category) == -1) {
                return false;
            }
        }

        System.out.println("✅ Created " + defaultCategories.size() + " default categories for user " + userId);
        return true;
    }

    /**
     * Cập nhật category
     * @param category Category
     * @return true nếu thành công
     */
    public boolean update(Category category) {
        String sql = """
            UPDATE Category
            SET category_name = ?, icon = ?, color = ?, is_active = ?,
                display_order = ?, updated_at = CURRENT_TIMESTAMP
            WHERE category_id = ?
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, category.getCategoryName());
            pstmt.setString(2, category.getIcon());
            pstmt.setString(3, category.getColor());
            pstmt.setInt(4, category.getIsActive());
            pstmt.setInt(5, category.getDisplayOrder());
            pstmt.setInt(6, category.getCategoryId());

            return pstmt.executeUpdate() > 0;

        } catch (SQLException e) {
            System.err.println("❌ Error updating category: " + e.getMessage());
        }

        return false;
    }

    /**
     * Xóa category
     * @param categoryId Category ID
     * @return true nếu thành công
     */
    public boolean delete(int categoryId) {
        String sql = "DELETE FROM Category WHERE category_id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, categoryId);
            return pstmt.executeUpdate() > 0;

        } catch (SQLException e) {
            System.err.println("❌ Error deleting category: " + e.getMessage());
        }

        return false;
    }

    /**
     * Tìm category theo ID
     * @param categoryId Category ID
     * @return Category hoặc null
     */
    public Category findById(int categoryId) {
        String sql = "SELECT * FROM Category WHERE category_id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, categoryId);

            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return mapResultSetToCategory(rs);
                }
            }

        } catch (SQLException e) {
            System.err.println("❌ Error finding category: " + e.getMessage());
        }

        return null;
    }

    /**
     * Lấy tất cả categories của user
     * @param userId User ID
     * @return List categories
     */
    public List<Category> findByUserId(int userId) {
        List<Category> categories = new ArrayList<>();
        String sql = "SELECT * FROM Category WHERE user_id = ? ORDER BY display_order, category_name";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, userId);

            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    categories.add(mapResultSetToCategory(rs));
                }
            }

        } catch (SQLException e) {
            System.err.println("❌ Error finding categories: " + e.getMessage());
        }

        return categories;
    }

    /**
     * Lấy categories theo user và type
     * @param userId User ID
     * @param type "income" hoặc "expense"
     * @return List categories
     */
    public List<Category> findByUserIdAndType(int userId, String type) {
        List<Category> categories = new ArrayList<>();
        String sql = "SELECT * FROM Category WHERE user_id = ? AND type = ? AND is_active = 1 " +
                "ORDER BY display_order, category_name";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, userId);
            pstmt.setString(2, type);

            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    categories.add(mapResultSetToCategory(rs));
                }
            }

        } catch (SQLException e) {
            System.err.println("❌ Error finding categories by type: " + e.getMessage());
        }

        return categories;
    }

    /**
     * Find categories by type
     */
    public List<Category> findByType(String type, int userId) {
        List<Category> categories = new ArrayList<>();
        String sql = "SELECT * FROM Category WHERE user_id = ? AND type = ? ORDER BY category_name";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, userId);
            pstmt.setString(2, type);
            ResultSet rs = pstmt.executeQuery();

            while (rs.next()) {
                categories.add(mapResultSetToCategory(rs));
            }

        } catch (SQLException e) {
            System.err.println("❌ Error finding categories by type: " + e.getMessage());
            e.printStackTrace();
        }

        return categories;
    }

    /**
     * ✅ NEW: Find category by name and type (for duplicate check in JSON restore)
     */
    public Category findByNameAndType(String name, String type, int userId) {
        String sql = "SELECT * FROM Category WHERE user_id = ? AND category_name = ? AND type = ? LIMIT 1";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, userId);
            pstmt.setString(2, name);
            pstmt.setString(3, type);
            ResultSet rs = pstmt.executeQuery();

            if (rs.next()) {
                return mapResultSetToCategory(rs);
            }

        } catch (SQLException e) {
            System.err.println("❌ Error finding category by name: " + e.getMessage());
            e.printStackTrace();
        }

        return null;
    }



    /**
     * Map ResultSet sang Category
     */
    private Category mapResultSetToCategory(ResultSet rs) throws SQLException {
        Category category = new Category();
        category.setCategoryId(rs.getInt("category_id"));
        category.setUserId(rs.getInt("user_id"));
        category.setCategoryName(rs.getString("category_name"));
        category.setType(rs.getString("type"));
        category.setIcon(rs.getString("icon"));
        category.setColor(rs.getString("color"));
        category.setIsDefault(rs.getInt("is_default"));
        category.setIsActive(rs.getInt("is_active"));
        category.setDisplayOrder(rs.getInt("display_order"));

        String createdAtStr = rs.getString("created_at");
        if (createdAtStr != null) {
            category.setCreatedAt(DateUtil.fromSQLTimestamp(createdAtStr));
        }

        String updatedAtStr = rs.getString("updated_at");
        if (updatedAtStr != null) {
            category.setUpdatedAt(DateUtil.fromSQLTimestamp(updatedAtStr));
        }

        return category;
    }
}