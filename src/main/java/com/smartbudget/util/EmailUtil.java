package com.smartbudget.util;

/**
 * Utility class cho việc gửi email
 * NOTE: Đây là class mẫu, chưa implement thật sự
 * Để implement thật sự cần thêm JavaMail API và SMTP server
 */
public class EmailUtil {

    // SMTP Configuration (nếu implement thật)
    private static final String SMTP_HOST = "smtp.gmail.com";
    private static final String SMTP_PORT = "587";
    private static final String SENDER_EMAIL = "smartbudget@example.com";
    private static final String SENDER_PASSWORD = "your-app-password";

    /**
     * Gửi email xác thực tài khoản
     * @param recipientEmail Email người nhận
     * @param verificationToken Token xác thực
     * @return true nếu gửi thành công
     */
    public static boolean sendVerificationEmail(String recipientEmail, String verificationToken) {
        // TODO: Implement với JavaMail API
        System.out.println("📧 [MOCK] Sending verification email to: " + recipientEmail);
        System.out.println("Token: " + verificationToken);
        System.out.println("Link: http://localhost/verify?token=" + verificationToken);

        // Mock success
        return true;
    }

    /**
     * Gửi email reset mật khẩu
     * @param recipientEmail Email người nhận
     * @param resetToken Reset token
     * @return true nếu gửi thành công
     */
    public static boolean sendPasswordResetEmail(String recipientEmail, String resetToken) {
        // TODO: Implement với JavaMail API
        System.out.println("📧 [MOCK] Sending password reset email to: " + recipientEmail);
        System.out.println("Token: " + resetToken);
        System.out.println("Link: http://localhost/reset-password?token=" + resetToken);

        // Mock success
        return true;
    }

    /**
     * Gửi email chào mừng
     * @param recipientEmail Email người nhận
     * @param username Username
     * @return true nếu gửi thành công
     */
    public static boolean sendWelcomeEmail(String recipientEmail, String username) {
        System.out.println("📧 [MOCK] Sending welcome email to: " + recipientEmail);
        System.out.println("Welcome, " + username + "!");
        return true;
    }

    /**
     * Gửi email thông báo budget alert
     * @param recipientEmail Email người nhận
     * @param categoryName Tên danh mục
     * @param usagePercentage % đã sử dụng
     * @return true nếu gửi thành công
     */
    public static boolean sendBudgetAlertEmail(String recipientEmail, String categoryName, double usagePercentage) {
        System.out.println("📧 [MOCK] Sending budget alert email to: " + recipientEmail);
        System.out.println("Category: " + categoryName);
        System.out.println("Usage: " + usagePercentage + "%");
        return true;
    }

    /**
     * Gửi email backup reminder
     * @param recipientEmail Email người nhận
     * @return true nếu gửi thành công
     */
    public static boolean sendBackupReminderEmail(String recipientEmail) {
        System.out.println("📧 [MOCK] Sending backup reminder email to: " + recipientEmail);
        return true;
    }

    /**
     * Validate email configuration
     * @return true nếu config hợp lệ
     */
    public static boolean isEmailConfigured() {
        // TODO: Check SMTP settings
        return false; // Mock: chưa config
    }

    /**
     * Test email connection
     * @return true nếu kết nối thành công
     */
    public static boolean testEmailConnection() {
        System.out.println("📧 Testing email connection...");
        // TODO: Test SMTP connection
        return false; // Mock
    }

    /**
     * Generate email verification link
     */
    public static String generateVerificationLink(String token) {
        return "http://localhost:8080/verify?token=" + token;
    }

    /**
     * Generate password reset link
     */
    public static String generatePasswordResetLink(String token) {
        return "http://localhost:8080/reset-password?token=" + token;
    }

    // =====================================================
    // TEMPLATE EMAILS (HTML)
    // =====================================================

    /**
     * Generate HTML template cho verification email
     */
    private static String getVerificationEmailTemplate(String username, String verificationLink) {
        return """
            <!DOCTYPE html>
            <html>
            <head>
                <style>
                    body { font-family: Arial, sans-serif; }
                    .container { max-width: 600px; margin: 0 auto; padding: 20px; }
                    .button { background-color: #4CAF50; color: white; padding: 10px 20px; 
                             text-decoration: none; border-radius: 5px; }
                </style>
            </head>
            <body>
                <div class="container">
                    <h2>Xin chào %s!</h2>
                    <p>Cảm ơn bạn đã đăng ký SmartBudget.</p>
                    <p>Vui lòng click vào nút bên dưới để xác thực email của bạn:</p>
                    <p><a href="%s" class="button">Xác thực Email</a></p>
                    <p>Hoặc copy link sau vào trình duyệt:</p>
                    <p>%s</p>
                    <p>Link này sẽ hết hạn sau 24 giờ.</p>
                    <br>
                    <p>Trân trọng,<br>SmartBudget Team</p>
                </div>
            </body>
            </html>
            """.formatted(username, verificationLink, verificationLink);
    }

    /**
     * Generate HTML template cho password reset email
     */
    private static String getPasswordResetEmailTemplate(String username, String resetLink) {
        return """
            <!DOCTYPE html>
            <html>
            <head>
                <style>
                    body { font-family: Arial, sans-serif; }
                    .container { max-width: 600px; margin: 0 auto; padding: 20px; }
                    .button { background-color: #FF5722; color: white; padding: 10px 20px; 
                             text-decoration: none; border-radius: 5px; }
                </style>
            </head>
            <body>
                <div class="container">
                    <h2>Xin chào %s!</h2>
                    <p>Chúng tôi nhận được yêu cầu đặt lại mật khẩu cho tài khoản của bạn.</p>
                    <p>Click vào nút bên dưới để đặt lại mật khẩu:</p>
                    <p><a href="%s" class="button">Đặt lại mật khẩu</a></p>
                    <p>Hoặc copy link sau vào trình duyệt:</p>
                    <p>%s</p>
                    <p>Link này sẽ hết hạn sau 1 giờ.</p>
                    <p><strong>Nếu bạn không yêu cầu đặt lại mật khẩu, vui lòng bỏ qua email này.</strong></p>
                    <br>
                    <p>Trân trọng,<br>SmartBudget Team</p>
                </div>
            </body>
            </html>
            """.formatted(username, resetLink, resetLink);
    }

    /**
     * NOTE: Để sử dụng email thật, cần:
     * 1. Thêm dependency JavaMail API vào pom.xml
     * 2. Cấu hình SMTP server (Gmail, SendGrid, etc.)
     * 3. Implement các method gửi email với javax.mail
     *
     * Ví dụ dependency:
     * <dependency>
     *     <groupId>com.sun.mail</groupId>
     *     <artifactId>javax.mail</artifactId>
     *     <version>1.6.2</version>
     * </dependency>
     */
}