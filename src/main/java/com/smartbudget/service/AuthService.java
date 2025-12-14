package com.smartbudget.service;

import com.smartbudget.dao.CategoryDAO;
import com.smartbudget.dao.UserDAO;
import com.smartbudget.dao.UserSettingsDAO;
import com.smartbudget.model.User;
import com.smartbudget.model.UserSettings;
import com.smartbudget.util.PasswordUtil;
import com.smartbudget.util.SessionManager;
import com.smartbudget.util.ValidationUtil;

/**
 * Service class xử lý authentication
 * ✅ Updated: Thêm audit logging cho login/logout
 */
public class AuthService {

    private final UserDAO userDAO;
    private final UserSettingsDAO settingsDAO;
    private final CategoryDAO categoryDAO;
    private final AuditLogService auditLogService;

    public AuthService() {
        this.userDAO = new UserDAO();
        this.settingsDAO = new UserSettingsDAO();
        this.categoryDAO = new CategoryDAO();
        this.auditLogService = new AuditLogService();
    }

    /**
     * Đăng ký user mới
     * @param username Username
     * @param email Email
     * @param password Password
     * @param confirmPassword Confirm password
     * @return AuthResult
     */
    public AuthResult register(String username, String email, String password, String confirmPassword) {
        // Validate input
        ValidationUtil.ValidationResult validation = ValidationUtil.validateRegistration(
                username, email, password, confirmPassword
        );

        if (!validation.isValid()) {
            return AuthResult.failure(validation.getErrorMessage());
        }

        // Kiểm tra username đã tồn tại
        if (userDAO.usernameExists(username)) {
            return AuthResult.failure("Tên đăng nhập đã được sử dụng");
        }

        // Kiểm tra email đã tồn tại
        if (userDAO.emailExists(email)) {
            return AuthResult.failure("Email đã được đăng ký");
        }

        // Tạo salt và hash password
        String salt = PasswordUtil.generateSalt();
        String passwordHash = PasswordUtil.hashPassword(password, salt);

        // Tạo user
        User user = new User(username, email, passwordHash, salt);

        try {
            // Lưu user vào database
            int userId = userDAO.insert(user);

            if (userId == -1) {
                return AuthResult.failure("Không thể tạo tài khoản. Vui lòng thử lại");
            }

            // Tạo settings mặc định
            UserSettings settings = new UserSettings(userId);
            if (!settingsDAO.insert(settings)) {
                System.err.println("⚠️ Failed to create default settings for user " + userId);
            }

            // Tạo danh mục mặc định
            if (!categoryDAO.createDefaultCategories(userId)) {
                System.err.println("⚠️ Failed to create default categories for user " + userId);
            }

            System.out.println("✅ User registered successfully: " + username);
            return AuthResult.success(user, "Đăng ký thành công!");

        } catch (Exception e) {
            System.err.println("❌ Error during registration: " + e.getMessage());
            return AuthResult.failure("Đã xảy ra lỗi. Vui lòng thử lại");
        }
    }

    /**
     * Đăng nhập
     * @param usernameOrEmail Username hoặc Email
     * @param password Password
     * @return AuthResult
     */
    public AuthResult login(String usernameOrEmail, String password) {
        // Validate input
        if (ValidationUtil.isEmpty(usernameOrEmail)) {
            return AuthResult.failure("Vui lòng nhập tên đăng nhập hoặc email");
        }

        if (ValidationUtil.isEmpty(password)) {
            return AuthResult.failure("Vui lòng nhập mật khẩu");
        }

        // Tìm user
        User user = userDAO.findByUsernameOrEmail(usernameOrEmail);

        if (user == null) {
            return AuthResult.failure("Tên đăng nhập hoặc mật khẩu không đúng");
        }

        // Kiểm tra account active
        if (!user.isActive()) {
            return AuthResult.failure("Tài khoản đã bị khóa. Vui lòng liên hệ hỗ trợ");
        }

        // Verify password
        boolean passwordCorrect = PasswordUtil.verifyPassword(
                password,
                user.getSalt(),
                user.getPasswordHash()
        );

        if (!passwordCorrect) {
            return AuthResult.failure("Tên đăng nhập hoặc mật khẩu không đúng");
        }

        // Cập nhật last_login
        userDAO.updateLastLogin(user.getUserId());

        // Load settings
        UserSettings settings = settingsDAO.findByUserId(user.getUserId());

        // Lưu vào session
        SessionManager.getInstance().login(user, settings);

        // ✅ Log audit: Login
        try {
            auditLogService.logLogin(user.getUserId(), user.getUsername());
        } catch (Exception e) {
            System.err.println("⚠️ Error logging login action: " + e.getMessage());
        }

        System.out.println("✅ User logged in: " + user.getUsername());
        return AuthResult.success(user, "Đăng nhập thành công!");
    }

    /**
     * Đăng xuất
     */
    public void logout() {
        // ✅ Log audit: Logout (trước khi logout)
        try {
            int userId = SessionManager.getInstance().getCurrentUserId();
            if (userId != -1) {
                auditLogService.logLogout(userId);
            }
        } catch (Exception e) {
            System.err.println("⚠️ Error logging logout action: " + e.getMessage());
        }

        SessionManager.getInstance().logout();
        System.out.println("✅ User logged out");
    }

    /**
     * Kiểm tra user có đang đăng nhập không
     */
    public boolean isLoggedIn() {
        return SessionManager.getInstance().isLoggedIn();
    }

    /**
     * Lấy user hiện tại
     */
    public User getCurrentUser() {
        return SessionManager.getInstance().getCurrentUser();
    }

    /**
     * Inner class cho kết quả authentication
     */
    public static class AuthResult {
        private final boolean success;
        private final String message;
        private final User user;

        private AuthResult(boolean success, String message, User user) {
            this.success = success;
            this.message = message;
            this.user = user;
        }

        public static AuthResult success(User user, String message) {
            return new AuthResult(true, message, user);
        }

        public static AuthResult failure(String message) {
            return new AuthResult(false, message, null);
        }

        public boolean isSuccess() {
            return success;
        }

        public String getMessage() {
            return message;
        }

        public User getUser() {
            return user;
        }
    }
}