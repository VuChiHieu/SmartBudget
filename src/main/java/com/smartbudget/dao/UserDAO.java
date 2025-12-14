package com.smartbudget.dao;

import com.smartbudget.model.User;
import com.smartbudget.util.DateUtil;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * DAO class cho bảng User
 * Xử lý các thao tác CRUD với database
 */
public class UserDAO {

    /**
     * Thêm user mới vào database
     * @param user User cần thêm
     * @return user_id của user vừa tạo, hoặc -1 nếu thất bại
     */
    public int insert(User user) {
        String sql = """
            INSERT INTO User (username, email, password_hash, salt, full_name, 
                             avatar_path, is_active, email_verified, created_at, updated_at)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            pstmt.setString(1, user.getUsername());
            pstmt.setString(2, user.getEmail());
            pstmt.setString(3, user.getPasswordHash());
            pstmt.setString(4, user.getSalt());
            pstmt.setString(5, user.getFullName());
            pstmt.setString(6, user.getAvatarPath());
            pstmt.setInt(7, user.getIsActive());
            pstmt.setInt(8, user.getEmailVerified());

            int affectedRows = pstmt.executeUpdate();

            if (affectedRows > 0) {
                try (ResultSet rs = pstmt.getGeneratedKeys()) {
                    if (rs.next()) {
                        int userId = rs.getInt(1);
                        user.setUserId(userId);
                        System.out.println("✅ User inserted with ID: " + userId);
                        return userId;
                    }
                }
            }

        } catch (SQLException e) {
            System.err.println("❌ Error inserting user: " + e.getMessage());
            e.printStackTrace();
        }

        return -1;
    }

    /**
     * Cập nhật thông tin user
     * @param user User cần cập nhật
     * @return true nếu thành công
     */
    public boolean update(User user) {
        String sql = """
            UPDATE User 
            SET username = ?, email = ?, full_name = ?, avatar_path = ?, 
                is_active = ?, email_verified = ?,last_login = ?, updated_at = CURRENT_TIMESTAMP
            WHERE user_id = ?
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, user.getUsername());
            pstmt.setString(2, user.getEmail());
            pstmt.setString(3, user.getFullName());
            pstmt.setString(4, user.getAvatarPath());
            pstmt.setInt(5, user.getIsActive());
            pstmt.setInt(6, user.getEmailVerified());
            pstmt.setInt(7, user.getUserId());

            if (user.getLastLogin() != null) {
                pstmt.setTimestamp(7, Timestamp.valueOf(user.getLastLogin()));
            } else {
                pstmt.setNull(7, Types.TIMESTAMP);
            }

            pstmt.setInt(8, user.getUserId());

            int affectedRows = pstmt.executeUpdate();

            if (affectedRows > 0) {
                System.out.println("✅ User updated: " + user.getUsername());
                return true;
            }

        } catch (SQLException e) {
            System.err.println("❌ Error updating user: " + e.getMessage());
            e.printStackTrace();
        }

        return false;
    }

    /**
     * Cập nhật mật khẩu
     * @param userId User ID
     * @param newPasswordHash Password hash mới
     * @param newSalt Salt mới
     * @return true nếu thành công
     */
    public boolean updatePassword(int userId, String newPasswordHash, String newSalt) {
        String sql = """
            UPDATE User 
            SET password_hash = ?, salt = ?, updated_at = CURRENT_TIMESTAMP
            WHERE user_id = ?
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, newPasswordHash);
            pstmt.setString(2, newSalt);
            pstmt.setInt(3, userId);

            int affectedRows = pstmt.executeUpdate();

            if (affectedRows > 0) {
                System.out.println("✅ Password updated for user ID: " + userId);
                return true;
            }

        } catch (SQLException e) {
            System.err.println("❌ Error updating password: " + e.getMessage());
        }

        return false;
    }

    /**
     * Cập nhật last_login
     * @param userId User ID
     * @return true nếu thành công
     */
    public boolean updateLastLogin(int userId) {
        // ✅ Dùng giá trị từ Java thay vì CURRENT_TIMESTAMP
        String sql = "UPDATE User SET last_login = ? WHERE user_id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            // ✅ Set thời gian hiện tại từ Java (theo múi giờ VN)
            pstmt.setTimestamp(1, java.sql.Timestamp.valueOf(java.time.LocalDateTime.now()));
            pstmt.setInt(2, userId);

            return pstmt.executeUpdate() > 0;

        } catch (SQLException e) {
            System.err.println("❌ Error updating last login: " + e.getMessage());
        }

        return false;
    }

    /**
     * Xóa user (soft delete - set is_active = 0)
     * @param userId User ID
     * @return true nếu thành công
     */
    public boolean delete(int userId) {
        String sql = "UPDATE User SET is_active = 0, updated_at = CURRENT_TIMESTAMP WHERE user_id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, userId);
            int affectedRows = pstmt.executeUpdate();

            if (affectedRows > 0) {
                System.out.println("✅ User deactivated: " + userId);
                return true;
            }

        } catch (SQLException e) {
            System.err.println("❌ Error deleting user: " + e.getMessage());
        }

        return false;
    }

    /**
     * Xóa user hoàn toàn (hard delete)
     * @param userId User ID
     * @return true nếu thành công
     */
    public boolean hardDelete(int userId) {
        String sql = "DELETE FROM User WHERE user_id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, userId);
            int affectedRows = pstmt.executeUpdate();

            if (affectedRows > 0) {
                System.out.println("✅ User permanently deleted: " + userId);
                return true;
            }

        } catch (SQLException e) {
            System.err.println("❌ Error hard deleting user: " + e.getMessage());
        }

        return false;
    }

    /**
     * Tìm user theo ID
     * @param userId User ID
     * @return User object hoặc null nếu không tìm thấy
     */
    public User findById(int userId) {
        String sql = "SELECT * FROM User WHERE user_id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, userId);

            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return mapResultSetToUser(rs);
                }
            }

        } catch (SQLException e) {
            System.err.println("❌ Error finding user by ID: " + e.getMessage());
        }

        return null;
    }

    /**
     * Tìm user theo username
     * @param username Username
     * @return User object hoặc null nếu không tìm thấy
     */
    public User findByUsername(String username) {
        String sql = "SELECT * FROM User WHERE username = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, username);

            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return mapResultSetToUser(rs);
                }
            }

        } catch (SQLException e) {
            System.err.println("❌ Error finding user by username: " + e.getMessage());
        }

        return null;
    }

    /**
     * Tìm user theo email
     * @param email Email
     * @return User object hoặc null nếu không tìm thấy
     */
    public User findByEmail(String email) {
        String sql = "SELECT * FROM User WHERE email = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, email);

            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return mapResultSetToUser(rs);
                }
            }

        } catch (SQLException e) {
            System.err.println("❌ Error finding user by email: " + e.getMessage());
        }

        return null;
    }

    /**
     * Tìm user theo username hoặc email
     * @param usernameOrEmail Username hoặc Email
     * @return User object hoặc null
     */
    public User findByUsernameOrEmail(String usernameOrEmail) {
        String sql = "SELECT * FROM User WHERE username = ? OR email = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, usernameOrEmail);
            pstmt.setString(2, usernameOrEmail);

            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return mapResultSetToUser(rs);
                }
            }

        } catch (SQLException e) {
            System.err.println("❌ Error finding user: " + e.getMessage());
        }

        return null;
    }

    /**
     * Kiểm tra username đã tồn tại chưa
     * @param username Username
     * @return true nếu đã tồn tại
     */
    public boolean usernameExists(String username) {
        String sql = "SELECT COUNT(*) FROM User WHERE username = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, username);

            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1) > 0;
                }
            }

        } catch (SQLException e) {
            System.err.println("❌ Error checking username: " + e.getMessage());
        }

        return false;
    }

    /**
     * Kiểm tra email đã tồn tại chưa
     * @param email Email
     * @return true nếu đã tồn tại
     */
    public boolean emailExists(String email) {
        String sql = "SELECT COUNT(*) FROM User WHERE email = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, email);

            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1) > 0;
                }
            }

        } catch (SQLException e) {
            System.err.println("❌ Error checking email: " + e.getMessage());
        }

        return false;
    }

    /**
     * Lấy tất cả users (admin function)
     * @return List users
     */
    public List<User> findAll() {
        List<User> users = new ArrayList<>();
        String sql = "SELECT * FROM User ORDER BY created_at DESC";

        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) {
                users.add(mapResultSetToUser(rs));
            }

        } catch (SQLException e) {
            System.err.println("❌ Error fetching all users: " + e.getMessage());
        }

        return users;
    }

    /**
     * Đếm tổng số users
     * @return Số lượng users
     */
    public int countUsers() {
        String sql = "SELECT COUNT(*) FROM User WHERE is_active = 1";

        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            if (rs.next()) {
                return rs.getInt(1);
            }

        } catch (SQLException e) {
            System.err.println("❌ Error counting users: " + e.getMessage());
        }

        return 0;
    }

    /**
     * Map ResultSet sang User object
     * @param rs ResultSet
     * @return User object
     */
    private User mapResultSetToUser(ResultSet rs) throws SQLException {
        User user = new User();
        user.setUserId(rs.getInt("user_id"));
        user.setUsername(rs.getString("username"));
        user.setEmail(rs.getString("email"));
        user.setPasswordHash(rs.getString("password_hash"));
        user.setSalt(rs.getString("salt"));
        user.setFullName(rs.getString("full_name"));
        user.setAvatarPath(rs.getString("avatar_path"));
        user.setIsActive(rs.getInt("is_active"));
        user.setEmailVerified(rs.getInt("email_verified"));

        try {
            Timestamp lastLoginTs = rs.getTimestamp("last_login");
            if (lastLoginTs != null) {
                user.setLastLogin(lastLoginTs.toLocalDateTime());
            }
        } catch (SQLException e) {
            System.err.println("⚠️ Could not parse last_login: " + e.getMessage());
        }

        try {
            Timestamp createdAtTs = rs.getTimestamp("created_at");
            if (createdAtTs != null) {
                user.setCreatedAt(createdAtTs.toLocalDateTime());
            }
        } catch (SQLException e) {
            System.err.println("⚠️ Could not parse created_at: " + e.getMessage());
        }

        try {
            Timestamp updatedAtTs = rs.getTimestamp("updated_at");
            if (updatedAtTs != null) {
                user.setUpdatedAt(updatedAtTs.toLocalDateTime());
            }
        } catch (SQLException e) {
            System.err.println("⚠️ Could not parse updated_at: " + e.getMessage());
        }

        return user;
    }
}