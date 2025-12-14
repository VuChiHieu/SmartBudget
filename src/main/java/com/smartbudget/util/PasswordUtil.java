package com.smartbudget.util;

import org.mindrot.jbcrypt.BCrypt;

import java.security.SecureRandom;
import java.util.Base64;

/**
 * Utility class cho việc mã hóa và xác thực mật khẩu
 * Sử dụng BCrypt để hash password và tạo salt
 */
public class PasswordUtil {

    private static final int BCRYPT_ROUNDS = 12; // Độ phức tạp của BCrypt

    /**
     * Tạo salt ngẫu nhiên
     * @return Salt string (Base64 encoded)
     */
    public static String generateSalt() {
        SecureRandom random = new SecureRandom();
        byte[] salt = new byte[16];
        random.nextBytes(salt);
        return Base64.getEncoder().encodeToString(salt);
    }

    /**
     * Hash password với salt sử dụng BCrypt
     * @param plainPassword Mật khẩu gốc
     * @param salt Salt đã tạo
     * @return Password đã hash
     */
    public static String hashPassword(String plainPassword, String salt) {
        // Kết hợp password và salt
        String combined = plainPassword + salt;
        // Hash bằng BCrypt
        return BCrypt.hashpw(combined, BCrypt.gensalt(BCRYPT_ROUNDS));
    }

    /**
     * Kiểm tra mật khẩu có khớp với hash không
     * @param plainPassword Mật khẩu người dùng nhập
     * @param salt Salt đã lưu
     * @param hashedPassword Password hash đã lưu trong DB
     * @return true nếu khớp, false nếu không
     */
    public static boolean verifyPassword(String plainPassword, String salt, String hashedPassword) {
        try {
            String combined = plainPassword + salt;
            return BCrypt.checkpw(combined, hashedPassword);
        } catch (Exception e) {
            System.err.println("Error verifying password: " + e.getMessage());
            return false;
        }
    }

    /**
     * Kiểm tra mật khẩu có đủ mạnh không
     * Yêu cầu:
     * - Ít nhất 8 ký tự
     * - Có chữ hoa
     * - Có chữ thường
     * - Có số
     * - Có ký tự đặc biệt
     * @param password Mật khẩu cần kiểm tra
     * @return true nếu đủ mạnh
     */
    public static boolean isStrongPassword(String password) {
        if (password == null || password.length() < 8) {
            return false;
        }

        boolean hasUpper = false;
        boolean hasLower = false;
        boolean hasDigit = false;
        boolean hasSpecial = false;

        for (char c : password.toCharArray()) {
            if (Character.isUpperCase(c)) hasUpper = true;
            else if (Character.isLowerCase(c)) hasLower = true;
            else if (Character.isDigit(c)) hasDigit = true;
            else hasSpecial = true;
        }

        return hasUpper && hasLower && hasDigit && hasSpecial;
    }

    /**
     * Lấy thông báo lỗi cho mật khẩu yếu
     * @param password Mật khẩu cần kiểm tra
     * @return Thông báo lỗi chi tiết
     */
    public static String getPasswordStrengthMessage(String password) {
        if (password == null || password.isEmpty()) {
            return "Mật khẩu không được để trống";
        }

        if (password.length() < 8) {
            return "Mật khẩu phải có ít nhất 8 ký tự";
        }

        StringBuilder message = new StringBuilder("Mật khẩu thiếu: ");
        boolean hasIssue = false;

        if (!password.matches(".*[A-Z].*")) {
            message.append("chữ hoa, ");
            hasIssue = true;
        }
        if (!password.matches(".*[a-z].*")) {
            message.append("chữ thường, ");
            hasIssue = true;
        }
        if (!password.matches(".*\\d.*")) {
            message.append("số, ");
            hasIssue = true;
        }
        if (!password.matches(".*[!@#$%^&*()_+\\-=\\[\\]{};':\"\\\\|,.<>/?].*")) {
            message.append("ký tự đặc biệt, ");
            hasIssue = true;
        }

        if (!hasIssue) {
            return "Mật khẩu đủ mạnh";
        }

        // Xóa dấu phẩy cuối
        String result = message.toString();
        return result.substring(0, result.length() - 2);
    }

    /**
     * Tạo mật khẩu ngẫu nhiên
     * @param length Độ dài mật khẩu
     * @return Mật khẩu ngẫu nhiên
     */
    public static String generateRandomPassword(int length) {
        String chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789!@#$%^&*";
        SecureRandom random = new SecureRandom();
        StringBuilder password = new StringBuilder();

        for (int i = 0; i < length; i++) {
            password.append(chars.charAt(random.nextInt(chars.length())));
        }

        return password.toString();
    }
}