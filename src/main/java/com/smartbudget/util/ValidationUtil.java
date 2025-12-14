package com.smartbudget.util;

import java.time.LocalDate;
import java.util.regex.Pattern;

/**
 * Utility class cho validation các input
 * Version: 2.0 - Updated for Phase 3D+
 */
public class ValidationUtil {

    // Regex patterns
    private static final Pattern EMAIL_PATTERN = Pattern.compile(
            "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$"
    );

    private static final Pattern USERNAME_PATTERN = Pattern.compile(
            "^[a-zA-Z0-9_]{3,20}$"
    );

    private static final Pattern PHONE_PATTERN = Pattern.compile(
            "^(\\+84|0)[0-9]{9,10}$"
    );

    // Constants
    private static final int MAX_NOTE_LENGTH = 500;
    private static final double MAX_AMOUNT = 1_000_000_000_000.0; // 1 nghìn tỷ
    private static final double MAX_BUDGET_AMOUNT = 1_000_000_000.0; // 1 tỷ

    // ============================================================================
    // STRING VALIDATION
    // ============================================================================

    /**
     * Kiểm tra string có empty hoặc null không
     */
    public static boolean isEmpty(String str) {
        return str == null || str.trim().isEmpty();
    }

    /**
     * Kiểm tra string có hợp lệ (không null, không empty)
     */
    public static boolean isNotEmpty(String str) {
        return !isEmpty(str);
    }

    /**
     * Kiểm tra độ dài string
     */
    public static boolean isValidLength(String str, int minLength, int maxLength) {
        if (str == null) return false;
        int length = str.length();
        return length >= minLength && length <= maxLength;
    }

    /**
     * Kiểm tra string chỉ chứa chữ
     */
    public static boolean isAlphabetic(String str) {
        if (isEmpty(str)) return false;
        return str.matches("[a-zA-ZÀ-ỹ\\s]+");
    }

    /**
     * Kiểm tra string chỉ chứa số
     */
    public static boolean isNumeric(String str) {
        if (isEmpty(str)) return false;
        return str.matches("\\d+");
    }

    /**
     * Kiểm tra string chỉ chứa chữ và số
     */
    public static boolean isAlphanumeric(String str) {
        if (isEmpty(str)) return false;
        return str.matches("[a-zA-Z0-9]+");
    }

    /**
     * Sanitize input string (xóa ký tự đặc biệt nguy hiểm)
     */
    public static String sanitize(String input) {
        if (input == null) return null;
        // Xóa các ký tự có thể gây SQL injection hoặc XSS
        return input.replaceAll("[<>'\";]", "").trim();
    }

    // ============================================================================
    // USER VALIDATION
    // ============================================================================

    /**
     * Kiểm tra username có hợp lệ không
     * Yêu cầu: 3-20 ký tự, chỉ chữ, số và dấu gạch dưới
     */
    public static boolean isValidUsername(String username) {
        if (isEmpty(username)) return false;
        return USERNAME_PATTERN.matcher(username).matches();
    }

    /**
     * Lấy message lỗi cho username
     */
    public static String getUsernameErrorMessage(String username) {
        if (isEmpty(username)) {
            return "Tên đăng nhập không được để trống";
        }
        if (username.length() < 3) {
            return "Tên đăng nhập phải có ít nhất 3 ký tự";
        }
        if (username.length() > 20) {
            return "Tên đăng nhập không được quá 20 ký tự";
        }
        if (!USERNAME_PATTERN.matcher(username).matches()) {
            return "Tên đăng nhập chỉ được chứa chữ, số và dấu gạch dưới";
        }
        return null;
    }

    /**
     * Kiểm tra email có hợp lệ không
     */
    public static boolean isValidEmail(String email) {
        if (isEmpty(email)) return false;
        return EMAIL_PATTERN.matcher(email).matches();
    }

    /**
     * Kiểm tra số điện thoại Việt Nam
     */
    public static boolean isValidPhone(String phone) {
        if (isEmpty(phone)) return false;
        return PHONE_PATTERN.matcher(phone).matches();
    }

    /**
     * Kiểm tra password có hợp lệ không (tối thiểu 8 ký tự)
     * @param password Mật khẩu cần kiểm tra
     * @return true nếu hợp lệ
     */
    public static boolean isValidPassword(String password) {
        if (isEmpty(password)) return false;
        return password.length() >= 8;
    }

    /**
     * Lấy error message cho password
     * @param password Mật khẩu
     * @return Error message hoặc null nếu hợp lệ
     */
    public static String getPasswordErrorMessage(String password) {
        if (isEmpty(password)) {
            return "Mật khẩu không được để trống";
        }
        if (password.length() < 8) {
            return "Mật khẩu phải có ít nhất 8 ký tự";
        }
        return null;
    }

    /**
     * Kiểm tra password có đủ mạnh không (sử dụng PasswordUtil)
     * Method này đã tồn tại trong PasswordUtil, đây chỉ là wrapper
     * @param password Mật khẩu
     * @return true nếu đủ mạnh
     */
    public static boolean isStrongPassword(String password) {
        // Delegate to PasswordUtil để kiểm tra độ mạnh
        return PasswordUtil.isStrongPassword(password);
    }

    /**
     * Validate full name
     */
    public static boolean isValidFullName(String fullName) {
        if (isEmpty(fullName)) return true; // Full name không bắt buộc
        return isAlphabetic(fullName) && isValidLength(fullName, 2, 100);
    }

    /**
     * Kiểm tra 2 password có khớp không
     */
    public static boolean passwordsMatch(String password, String confirmPassword) {
        if (password == null || confirmPassword == null) return false;
        return password.equals(confirmPassword);
    }

    /**
     * Validate toàn bộ thông tin đăng ký
     */
    public static ValidationResult validateRegistration(String username, String email,
                                                        String password, String confirmPassword) {
        // Validate username
        String usernameError = getUsernameErrorMessage(username);
        if (usernameError != null) {
            return ValidationResult.error(usernameError);
        }

        // Validate email
        if (!isValidEmail(email)) {
            return ValidationResult.error("Email không hợp lệ");
        }

        // Validate password
        if (!PasswordUtil.isStrongPassword(password)) {
            return ValidationResult.error(PasswordUtil.getPasswordStrengthMessage(password));
        }

        // Validate confirm password
        if (!passwordsMatch(password, confirmPassword)) {
            return ValidationResult.error("Mật khẩu xác nhận không khớp");
        }

        return ValidationResult.success();
    }

    // ============================================================================
    // AMOUNT VALIDATION (✅ IMPROVED)
    // ============================================================================

    /**
     * ✅ Parse số tiền từ String (xử lý dấu phẩy)
     * @param amountStr String số tiền (có thể có dấu phân cách: "1,000,000")
     * @return Số tiền hoặc 0 nếu parse lỗi
     */
    public static double parseAmount(String amountStr) {
        if (isEmpty(amountStr)) return 0;
        try {
            // Loại bỏ tất cả dấu phân cách (dấu phẩy, dấu chấm nếu là separator)
            String cleaned = amountStr.replaceAll(",", "").trim();
            return Double.parseDouble(cleaned);
        } catch (NumberFormatException e) {
            System.err.println("⚠️ Parse amount error: " + amountStr);
            return 0;
        }
    }

    /**
     * ✅ Kiểm tra số tiền có hợp lệ không (double)
     * @param amount Số tiền
     * @return true nếu > 0 và <= MAX_AMOUNT
     */
    public static boolean isValidAmount(double amount) {
        return amount > 0 && amount <= MAX_AMOUNT;
    }

    /**
     *  Kiểm tra số tiền có hợp lệ không (String) - Backward compatibility
     */
    public static boolean isValidAmount(String amountStr) {
        if (isEmpty(amountStr)) return false;
        try {
            double amount = parseAmount(amountStr);
            return isValidAmount(amount);
        } catch (Exception e) {
            return false;
        }
    }

    /**
     *  Format số tiền có dấu phẩy (không có currency)
     * VD: 1000000 -> "1,000,000"
     */
    public static String formatAmount(double amount) {
        return String.format("%,.0f", amount);
    }

    /**
     *  Format số tiền với currency symbol
     */
    public static String formatAmountWithCurrency(double amount, String currencySymbol) {
        if ("₫".equals(currencySymbol) || "VND".equals(currencySymbol)) {
            return String.format("%,.0f ₫", amount);
        } else if ("$".equals(currencySymbol) || "USD".equals(currencySymbol)) {
            return String.format("$%,.2f", amount);
        } else if ("€".equals(currencySymbol) || "EUR".equals(currencySymbol)) {
            return String.format("€%,.2f", amount);
        } else {
            return String.format("%,.2f %s", amount, currencySymbol);
        }
    }

    /**
     *  Convert số tiền sang text dễ đọc
     * VD: 1000000 -> "1 triệu", 5500000 -> "5.5 triệu"
     */
    public static String amountToReadableText(double amount) {
        if (amount >= 1_000_000_000) {
            return String.format("%.1f tỷ", amount / 1_000_000_000);
        } else if (amount >= 1_000_000) {
            return String.format("%.1f triệu", amount / 1_000_000);
        } else if (amount >= 1_000) {
            return String.format("%.0f nghìn", amount / 1_000);
        } else {
            return String.format("%.0f", amount);
        }
    }

    /**
     *  Validate amount trong khoảng
     */
    public static boolean isAmountInRange(double amount, double min, double max) {
        return amount >= min && amount <= max;
    }

    /**
     * Validate transaction - VERSION 1: Nhận String (dùng trong Controller)
     * @param amountStr String số tiền
     * @param categoryId Category ID
     * @param note Ghi chú
     * @return ValidationResult
     */
    public static ValidationResult validateTransaction(String amountStr, Integer categoryId, String note) {
        // Parse amount
        double amount = parseAmount(amountStr);

        // Delegate to version 2
        return validateTransaction(amount, categoryId, note);
    }

    /**
     * Validate transaction - VERSION 2: Nhận double (dùng trong Service)
     * @param amount Số tiền (double)
     * @param categoryId Category ID
     * @param note Ghi chú
     * @return ValidationResult
     */
    public static ValidationResult validateTransaction(double amount, Integer categoryId, String note) {
        // Validate amount
        if (amount <= 0) {
            return ValidationResult.error("Số tiền phải lớn hơn 0");
        }

        if (amount > MAX_AMOUNT) {
            return ValidationResult.error("Số tiền quá lớn (tối đa " +
                    amountToReadableText(MAX_AMOUNT) + ")");
        }

        // Validate category
        if (categoryId == null || categoryId <= 0) {
            return ValidationResult.error("Vui lòng chọn danh mục");
        }

        // Validate note
        if (!isValidNote(note)) {
            return ValidationResult.error("Ghi chú không được quá " + MAX_NOTE_LENGTH + " ký tự");
        }

        return ValidationResult.success();
    }

    /**
     * Validate transaction note
     * Note có thể empty, nhưng nếu có thì không quá MAX_NOTE_LENGTH
     */
    public static boolean isValidNote(String note) {
        if (isEmpty(note)) return true;
        return note.length() <= MAX_NOTE_LENGTH;
    }

    /**
     * Validate category name
     */
    public static boolean isValidCategoryName(String name) {
        return isNotEmpty(name) && isValidLength(name, 1, 100);
    }

    /**
     * Validate category name với error message
     */
    public static ValidationResult validateCategoryName(String categoryName) {
        if (isEmpty(categoryName)) {
            return ValidationResult.error("Tên danh mục không được để trống");
        }

        if (categoryName.length() > 100) {
            return ValidationResult.error("Tên danh mục không được quá 100 ký tự");
        }

        return ValidationResult.success();
    }

    /**
     * Validate category type
     */
    public static boolean isValidCategoryType(String type) {
        return "income".equals(type) || "expense".equals(type);
    }

    /**
     * Validate hex color code
     */
    public static boolean isValidHexColor(String color) {
        if (isEmpty(color)) return false;
        return color.matches("^#[0-9A-Fa-f]{6}$");
    }

    /**
     * Validate budget amount (phải > 0 và <= MAX_BUDGET_AMOUNT)
     */
    public static boolean isValidBudgetAmount(double amount) {
        return amount > 0 && amount <= MAX_BUDGET_AMOUNT;
    }

    /**
     *  Validate budget với error message
     */
    public static ValidationResult validateBudget(String amountStr, Integer categoryId, String period) {
        // Validate amount
        double amount = parseAmount(amountStr);
        if (!isValidBudgetAmount(amount)) {
            return ValidationResult.error("Số tiền ngân sách phải từ 1 đến " +
                    amountToReadableText(MAX_BUDGET_AMOUNT));
        }

        // Validate category
        if (categoryId == null || categoryId <= 0) {
            return ValidationResult.error("Vui lòng chọn danh mục");
        }

        // Validate period
        if (isEmpty(period)) {
            return ValidationResult.error("Vui lòng chọn chu kỳ");
        }

        if (!isValidBudgetPeriod(period)) {
            return ValidationResult.error("Chu kỳ không hợp lệ");
        }

        return ValidationResult.success();
    }

    /**
     *  Validate budget period
     */
    public static boolean isValidBudgetPeriod(String period) {
        return "weekly".equals(period)
                || "monthly".equals(period)
                || "quarterly".equals(period)
                || "yearly".equals(period);
    }

    /**
     * Validate alert threshold (0-100%)
     */
    public static boolean isValidAlertThreshold(double threshold) {
        return threshold > 0 && threshold <= 100;
    }

    /**
     *  Validate alert threshold với error message
     */
    public static ValidationResult validateAlertThreshold(double threshold) {
        if (threshold < 0 || threshold > 100) {
            return ValidationResult.error("Ngưỡng cảnh báo phải từ 0-100%");
        }
        return ValidationResult.success();
    }

    /**
     *  Validate date range
     */
    public static ValidationResult validateDateRange(LocalDate startDate, LocalDate endDate) {
        if (startDate == null || endDate == null) {
            return ValidationResult.error("Ngày bắt đầu và kết thúc không được để trống");
        }

        if (startDate.isAfter(endDate)) {
            return ValidationResult.error("Ngày bắt đầu phải trước ngày kết thúc");
        }

        return ValidationResult.success();
    }

    /**
     * Validate date not in future
     */
    public static boolean isNotFutureDate(LocalDate date) {
        return date == null || !date.isAfter(LocalDate.now());
    }

    /**
     * Kiểm tra file extension có hợp lệ không
     */
    public static boolean isValidImageExtension(String fileName) {
        if (isEmpty(fileName)) return false;
        String lower = fileName.toLowerCase();
        return lower.endsWith(".jpg") || lower.endsWith(".jpeg") ||
                lower.endsWith(".png") || lower.endsWith(".gif");
    }

    /**
     * Kiểm tra file size (MB)
     */
    public static boolean isValidFileSize(long sizeInBytes, long maxSizeInMB) {
        long maxBytes = maxSizeInMB * 1024 * 1024;
        return sizeInBytes <= maxBytes;
    }

    /**
     * Tạo error message cho validation
     */
    public static class ValidationResult {
        private final boolean valid;
        private final String errorMessage;

        private ValidationResult(boolean valid, String errorMessage) {
            this.valid = valid;
            this.errorMessage = errorMessage;
        }

        public static ValidationResult success() {
            return new ValidationResult(true, null);
        }

        public static ValidationResult error(String message) {
            return new ValidationResult(false, message);
        }

        // ✅ Alias cho consistency
        public static ValidationResult valid() {
            return success();
        }

        public static ValidationResult invalid(String message) {
            return error(message);
        }

        public boolean isValid() {
            return valid;
        }

        public String getErrorMessage() {
            return errorMessage;
        }

        @Override
        public String toString() {
            return valid ? "Valid" : "Invalid: " + errorMessage;
        }
    }
}