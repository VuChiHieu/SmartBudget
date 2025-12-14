package com.smartbudget.service;

import com.smartbudget.dao.SecurityQuestionDAO;
import com.smartbudget.dao.UserSecurityAnswerDAO;
import com.smartbudget.dao.UserDAO;
import com.smartbudget.model.SecurityQuestion;
import com.smartbudget.model.User;
import com.smartbudget.model.UserSecurityAnswer;
import com.smartbudget.util.PasswordUtil;

import java.util.List;

/**
 * Service xử lý nghiệp vụ Security Questions
 */
public class SecurityQuestionService {

    private final SecurityQuestionDAO questionDAO;
    private final UserSecurityAnswerDAO answerDAO;
    private final UserDAO userDAO;
    private final AuditLogService auditLogService;

    public SecurityQuestionService() {
        this.questionDAO = new SecurityQuestionDAO();
        this.answerDAO = new UserSecurityAnswerDAO();
        this.userDAO = new UserDAO();
        this.auditLogService = new AuditLogService();
    }

    /**
     * Lấy tất cả câu hỏi bảo mật
     */
    public List<SecurityQuestion> getAllQuestions() {
        return questionDAO.getAllActiveQuestions();
    }

    /**
     * Setup câu hỏi bảo mật cho user (lần đầu sau khi đăng ký)
     * @param userId User ID
     * @param question1Id Question 1 ID
     * @param answer1 Answer 1 (plain text)
     * @param question2Id Question 2 ID
     * @param answer2 Answer 2 (plain text)
     * @return ServiceResult
     */
    public ServiceResult setupSecurityQuestions(int userId,
                                                int question1Id, String answer1,
                                                int question2Id, String answer2) {
        // Validate
        if (question1Id == question2Id) {
            return new ServiceResult(false, "Hai câu hỏi không được trùng nhau");
        }

        if (answer1 == null || answer1.trim().isEmpty()) {
            return new ServiceResult(false, "Vui lòng trả lời câu hỏi 1");
        }

        if (answer2 == null || answer2.trim().isEmpty()) {
            return new ServiceResult(false, "Vui lòng trả lời câu hỏi 2");
        }

        // Normalize answers (lowercase, trim)
        answer1 = answer1.trim().toLowerCase();
        answer2 = answer2.trim().toLowerCase();

        if (answer1.length() < 2) {
            return new ServiceResult(false, "Câu trả lời 1 quá ngắn (tối thiểu 2 ký tự)");
        }

        if (answer2.length() < 2) {
            return new ServiceResult(false, "Câu trả lời 2 quá ngắn (tối thiểu 2 ký tự)");
        }

        try {
            // Xóa câu trả lời cũ nếu có (setup lại)
            answerDAO.deleteByUserId(userId);

            // Hash answer 1
            String salt1 = PasswordUtil.generateSalt();
            String hash1 = PasswordUtil.hashPassword(answer1, salt1);
            UserSecurityAnswer userAnswer1 = new UserSecurityAnswer(userId, question1Id, hash1, salt1);
            int answerId1 = answerDAO.insert(userAnswer1);

            // Hash answer 2
            String salt2 = PasswordUtil.generateSalt();
            String hash2 = PasswordUtil.hashPassword(answer2, salt2);
            UserSecurityAnswer userAnswer2 = new UserSecurityAnswer(userId, question2Id, hash2, salt2);
            int answerId2 = answerDAO.insert(userAnswer2);

            if (answerId1 > 0 && answerId2 > 0) {
                // Log audit
                auditLogService.logAction(userId, "SETUP_SECURITY_QUESTIONS", "UserSecurityAnswer",
                        userId, "", "Setup 2 security questions");

                System.out.println("✅ Security questions setup for user " + userId);
                return new ServiceResult(true, "Câu hỏi bảo mật đã được thiết lập thành công");
            } else {
                return new ServiceResult(false, "Không thể lưu câu trả lời");
            }

        } catch (Exception e) {
            System.err.println("❌ Error setting up security questions: " + e.getMessage());
            e.printStackTrace();
            return new ServiceResult(false, "Đã xảy ra lỗi: " + e.getMessage());
        }
    }

    /**
     * Kiểm tra user đã setup security questions chưa
     */
    public boolean hasSetupQuestions(int userId) {
        int count = answerDAO.countByUserId(userId);
        return count >= 2; // Yêu cầu tối thiểu 2 câu hỏi
    }

    /**
     * Lấy các câu hỏi mà user đã setup
     */
    public List<UserSecurityAnswer> getUserQuestions(int userId) {
        return answerDAO.findByUserId(userId);
    }

    /**
     * Verify câu trả lời bảo mật (dùng khi forgot password)
     * @param usernameOrEmail Username hoặc email
     * @param questionId Question ID
     * @param answer Answer (plain text)
     * @return ServiceResult với User object nếu đúng
     */
    public ServiceResult verifySecurityAnswer(String usernameOrEmail, int questionId, String answer) {
        // Validate
        if (usernameOrEmail == null || usernameOrEmail.trim().isEmpty()) {
            return new ServiceResult(false, "Vui lòng nhập username hoặc email");
        }

        if (answer == null || answer.trim().isEmpty()) {
            return new ServiceResult(false, "Vui lòng nhập câu trả lời");
        }

        try {
            // Tìm user
            User user = userDAO.findByUsernameOrEmail(usernameOrEmail.trim());
            if (user == null) {
                // Không nói "user không tồn tại" (bảo mật)
                return new ServiceResult(false, "Thông tin không chính xác");
            }

            // Kiểm tra user có active không
            if (!user.isActive()) {
                return new ServiceResult(false, "Tài khoản đã bị khóa");
            }

            // Lấy câu trả lời đã lưu
            UserSecurityAnswer savedAnswer = answerDAO.findByUserAndQuestion(user.getUserId(), questionId);
            if (savedAnswer == null) {
                return new ServiceResult(false, "Câu hỏi không hợp lệ");
            }

            // Verify answer (normalize: lowercase, trim)
            String normalizedAnswer = answer.trim().toLowerCase();
            boolean isCorrect = PasswordUtil.verifyPassword(
                    normalizedAnswer,
                    savedAnswer.getAnswerSalt(),
                    savedAnswer.getAnswerHash()
            );

            if (isCorrect) {
                System.out.println("✅ Security answer verified for user: " + user.getUsername());
                return new ServiceResult(true, "Xác thực thành công", user);
            } else {
                // Log failed attempt
                auditLogService.logAction(user.getUserId(), "FAILED_SECURITY_QUESTION",
                        "UserSecurityAnswer", questionId, "", "Failed verification");

                System.out.println("⚠ Wrong security answer for user: " + user.getUsername());
                return new ServiceResult(false, "Câu trả lời không chính xác");
            }

        } catch (Exception e) {
            System.err.println("❌ Error verifying security answer: " + e.getMessage());
            e.printStackTrace();
            return new ServiceResult(false, "Đã xảy ra lỗi");
        }
    }

    /**
     * Verify tất cả câu trả lời (verify 2 câu cùng lúc)
     */
    public ServiceResult verifyAllAnswers(String usernameOrEmail,
                                          int question1Id, String answer1,
                                          int question2Id, String answer2) {
        // Verify câu 1
        ServiceResult result1 = verifySecurityAnswer(usernameOrEmail, question1Id, answer1);
        if (!result1.isSuccess()) {
            return new ServiceResult(false, "Câu trả lời 1 không chính xác");
        }

        // Verify câu 2
        ServiceResult result2 = verifySecurityAnswer(usernameOrEmail, question2Id, answer2);
        if (!result2.isSuccess()) {
            return new ServiceResult(false, "Câu trả lời 2 không chính xác");
        }

        // Cả 2 đúng
        User user = (User) result1.getData();

        // Log audit
        auditLogService.logAction(user.getUserId(), "VERIFY_SECURITY_QUESTIONS",
                "UserSecurityAnswer", user.getUserId(), "", "All answers correct");

        return new ServiceResult(true, "Xác thực thành công", user);
    }

    /**
     * Reset password sau khi verify security questions
     */
    public ServiceResult resetPasswordWithSecurityQuestions(User user, String newPassword, String confirmPassword) {
        // Validate password
        if (newPassword == null || newPassword.isEmpty()) {
            return new ServiceResult(false, "Vui lòng nhập mật khẩu mới");
        }

        if (!newPassword.equals(confirmPassword)) {
            return new ServiceResult(false, "Xác nhận mật khẩu không khớp");
        }

        if (newPassword.length() < 8) {
            return new ServiceResult(false, "Mật khẩu phải có ít nhất 8 ký tự");
        }

        // Check password strength (optional warning)
        if (!PasswordUtil.isStrongPassword(newPassword)) {
            String message = PasswordUtil.getPasswordStrengthMessage(newPassword);
            System.out.println("⚠ Weak password: " + message);
            // Có thể cho phép tiếp tục hoặc reject
        }

        try {
            // Kiểm tra mật khẩu mới khác mật khẩu cũ
            if (PasswordUtil.verifyPassword(newPassword, user.getSalt(), user.getPasswordHash())) {
                return new ServiceResult(false, "Mật khẩu mới phải khác với mật khẩu cũ");
            }

            // Hash mật khẩu mới
            String newSalt = PasswordUtil.generateSalt();
            String newPasswordHash = PasswordUtil.hashPassword(newPassword, newSalt);

            // Update password
            boolean updateSuccess = userDAO.updatePassword(user.getUserId(), newPasswordHash, newSalt);

            if (updateSuccess) {
                // Log audit
                auditLogService.logAction(user.getUserId(), "RESET_PASSWORD_VIA_SECURITY",
                        "User", user.getUserId(), "", "Password reset via security questions");

                System.out.println("✅ Password reset successful for user: " + user.getUsername());
                return new ServiceResult(true, "Mật khẩu đã được đặt lại thành công");
            } else {
                return new ServiceResult(false, "Không thể cập nhật mật khẩu");
            }

        } catch (Exception e) {
            System.err.println("❌ Error resetting password: " + e.getMessage());
            e.printStackTrace();
            return new ServiceResult(false, "Đã xảy ra lỗi");
        }
    }

    /**
     * Service Result class
     */
    public static class ServiceResult {
        private final boolean success;
        private final String message;
        private final Object data;

        public ServiceResult(boolean success, String message) {
            this(success, message, null);
        }

        public ServiceResult(boolean success, String message, Object data) {
            this.success = success;
            this.message = message;
            this.data = data;
        }

        public boolean isSuccess() { return success; }
        public String getMessage() { return message; }
        public Object getData() { return data; }
    }
}