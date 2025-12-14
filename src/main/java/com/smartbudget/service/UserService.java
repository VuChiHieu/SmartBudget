package com.smartbudget.service;

import com.smartbudget.dao.UserDAO;
import com.smartbudget.dao.UserSettingsDAO;
import com.smartbudget.model.User;
import com.smartbudget.model.UserSettings;
import com.smartbudget.util.PasswordUtil;
import com.smartbudget.util.SessionManager;
import com.smartbudget.util.ValidationUtil;

/**
 * Service class xử lý user management
 */
public class UserService {

    private final UserDAO userDAO;
    private final UserSettingsDAO settingsDAO;

    public UserService() {
        this.userDAO = new UserDAO();
        this.settingsDAO = new UserSettingsDAO();
    }

    /**
     * Cập nhật thông tin profile
     * @param fullName Họ tên
     * @param email Email
     * @return ServiceResult
     */
    public ServiceResult updateProfile(String fullName, String email) {
        User currentUser = SessionManager.getInstance().getCurrentUser();

        if (currentUser == null) {
            return ServiceResult.failure("Vui lòng đăng nhập");
        }

        // Validate input
        if (ValidationUtil.isNotEmpty(fullName) && !ValidationUtil.isValidFullName(fullName)) {
            return ServiceResult.failure("Họ tên không hợp lệ");
        }

        if (ValidationUtil.isNotEmpty(email) && !ValidationUtil.isValidEmail(email)) {
            return ServiceResult.failure("Email không hợp lệ");
        }

        // Kiểm tra email mới có trùng với user khác không
        if (ValidationUtil.isNotEmpty(email) && !email.equals(currentUser.getEmail())) {
            User existingUser = userDAO.findByEmail(email);
            if (existingUser != null && existingUser.getUserId() != currentUser.getUserId()) {
                return ServiceResult.failure("Email đã được sử dụng bởi tài khoản khác");
            }
        }

        // Update user
        currentUser.setFullName(fullName);
        currentUser.setEmail(email);

        if (userDAO.update(currentUser)) {
            SessionManager.getInstance().updateCurrentUser(currentUser);
            return ServiceResult.success("Cập nhật thông tin thành công");
        }

        return ServiceResult.failure("Không thể cập nhật thông tin");
    }

    /**
     * Cập nhật thời gian đăng nhập cuối
     * @param userId ID của user
     * @return true nếu cập nhật thành công
     */
    public boolean updateLastLogin(int userId) {
        System.out.println("🔍 [DEBUG] Updating last login for userId: " + userId);

        boolean success = userDAO.updateLastLogin(userId);
        System.out.println("🔍 [DEBUG] Update DB result: " + success);

        if (success) {
            User updatedUser = userDAO.findById(userId);
            System.out.println("🔍 [DEBUG] Found user after update: " + (updatedUser != null));

            if (updatedUser != null) {
                System.out.println("🔍 [DEBUG] User lastLogin: " + updatedUser.getLastLogin());
                SessionManager.getInstance().updateCurrentUser(updatedUser);
                System.out.println("✅ Updated last login for user: " + userId);
            }
        }

        return success;
    }

    /**
     * Đổi mật khẩu
     * @param currentPassword Mật khẩu hiện tại
     * @param newPassword Mật khẩu mới
     * @param confirmPassword Xác nhận mật khẩu mới
     * @return ServiceResult
     */
    public ServiceResult changePassword(String currentPassword, String newPassword, String confirmPassword) {
        User user = SessionManager.getInstance().getCurrentUser();

        if (user == null) {
            return ServiceResult.failure("Vui lòng đăng nhập");
        }

        // Validate input
        if (ValidationUtil.isEmpty(currentPassword)) {
            return ServiceResult.failure("Vui lòng nhập mật khẩu hiện tại");
        }

        if (ValidationUtil.isEmpty(newPassword)) {
            return ServiceResult.failure("Vui lòng nhập mật khẩu mới");
        }

        // Verify current password
        boolean currentPasswordCorrect = PasswordUtil.verifyPassword(
                currentPassword,
                user.getSalt(),
                user.getPasswordHash()
        );

        if (!currentPasswordCorrect) {
            return ServiceResult.failure("Mật khẩu hiện tại không đúng");
        }

        // Validate new password
        if (!PasswordUtil.isStrongPassword(newPassword)) {
            return ServiceResult.failure(PasswordUtil.getPasswordStrengthMessage(newPassword));
        }

        // Kiểm tra new password khác current password
        if (currentPassword.equals(newPassword)) {
            return ServiceResult.failure("Mật khẩu mới phải khác mật khẩu hiện tại");
        }

        // Kiểm tra confirm password
        if (!ValidationUtil.passwordsMatch(newPassword, confirmPassword)) {
            return ServiceResult.failure("Mật khẩu xác nhận không khớp");
        }

        // Generate new salt and hash
        String newSalt = PasswordUtil.generateSalt();
        String newPasswordHash = PasswordUtil.hashPassword(newPassword, newSalt);

        // Update password
        if (userDAO.updatePassword(user.getUserId(), newPasswordHash, newSalt)) {
            return ServiceResult.success("Đổi mật khẩu thành công");
        }

        return ServiceResult.failure("Không thể đổi mật khẩu");
    }

    /**
     * Cập nhật avatar
     * @param avatarPath Đường dẫn avatar
     * @return ServiceResult
     */
    public ServiceResult updateAvatar(String avatarPath) {
        User currentUser = SessionManager.getInstance().getCurrentUser();

        if (currentUser == null) {
            return ServiceResult.failure("Vui lòng đăng nhập");
        }

        currentUser.setAvatarPath(avatarPath);

        if (userDAO.update(currentUser)) {
            SessionManager.getInstance().updateCurrentUser(currentUser);
            return ServiceResult.success("Cập nhật ảnh đại diện thành công");
        }

        return ServiceResult.failure("Không thể cập nhật ảnh đại diện");
    }

    /**
     * Lấy settings của user hiện tại
     * @return UserSettings
     */
    public UserSettings getUserSettings() {
        int userId = SessionManager.getInstance().getCurrentUserId();
        if (userId == -1) return null;

        return settingsDAO.findByUserId(userId);
    }

    /**
     * Cập nhật settings
     * @param settings UserSettings
     * @return ServiceResult
     */
    public ServiceResult updateSettings(UserSettings settings) {
        if (settingsDAO.update(settings)) {
            SessionManager.getInstance().updateSettings(settings);
            return ServiceResult.success("Cập nhật cài đặt thành công");
        }

        return ServiceResult.failure("Không thể cập nhật cài đặt");
    }

    /**
     * Xóa tài khoản (soft delete)
     * @param password Mật khẩu để xác nhận
     * @return ServiceResult
     */
    public ServiceResult deleteAccount(String password) {
        User user = SessionManager.getInstance().getCurrentUser();

        if (user == null) {
            return ServiceResult.failure("Vui lòng đăng nhập");
        }

        // Verify password
        boolean passwordCorrect = PasswordUtil.verifyPassword(
                password,
                user.getSalt(),
                user.getPasswordHash()
        );

        if (!passwordCorrect) {
            return ServiceResult.failure("Mật khẩu không đúng");
        }

        // Soft delete
        if (userDAO.delete(user.getUserId())) {
            SessionManager.getInstance().logout();
            return ServiceResult.success("Tài khoản đã được xóa");
        }

        return ServiceResult.failure("Không thể xóa tài khoản");
    }

    /**
     * Inner class cho service result
     */
    public static class ServiceResult {
        private final boolean success;
        private final String message;

        private ServiceResult(boolean success, String message) {
            this.success = success;
            this.message = message;
        }

        public static ServiceResult success(String message) {
            return new ServiceResult(true, message);
        }

        public static ServiceResult failure(String message) {
            return new ServiceResult(false, message);
        }

        public boolean isSuccess() {
            return success;
        }

        public String getMessage() {
            return message;
        }
    }
}