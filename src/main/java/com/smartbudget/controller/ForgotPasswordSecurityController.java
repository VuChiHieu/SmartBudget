package com.smartbudget.controller;

import com.smartbudget.model.SecurityQuestion;
import com.smartbudget.model.User;
import com.smartbudget.model.UserSecurityAnswer;
import com.smartbudget.service.SecurityQuestionService;
import com.smartbudget.util.AlertUtil;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.stage.Stage;

import java.io.IOException;
import java.util.List;

/**
 * Controller cho màn hình Forgot Password với Security Questions
 * Flow: Nhập username/email → Trả lời 2 câu hỏi → Đặt lại mật khẩu
 */
public class ForgotPasswordSecurityController {

    // Step 1: Enter username
    @FXML private TextField usernameField;
    @FXML private Button findAccountButton;

    // Step 2: Answer questions
    @FXML private Label question1Label;
    @FXML private TextField answer1Field;
    @FXML private Label question2Label;
    @FXML private TextField answer2Field;
    @FXML private Button verifyButton;

    // Step 3: Reset password
    @FXML private PasswordField newPasswordField;
    @FXML private PasswordField confirmPasswordField;
    @FXML private Label passwordStrengthLabel;
    @FXML private ProgressBar passwordStrengthBar;
    @FXML private Button resetPasswordButton;

    // Common
    @FXML private Button backButton;
    @FXML private Label statusLabel;
    @FXML private ProgressIndicator loadingIndicator;

    // Step containers
    @FXML private javafx.scene.layout.VBox step1Container;
    @FXML private javafx.scene.layout.VBox step2Container;
    @FXML private javafx.scene.layout.VBox step3Container;

    private final SecurityQuestionService securityQuestionService;
    private User verifiedUser; // User after verify questions
    private List<UserSecurityAnswer> userQuestions;

    public ForgotPasswordSecurityController() {
        this.securityQuestionService = new SecurityQuestionService();
    }

    @FXML
    public void initialize() {
        System.out.println("✅ ForgotPasswordSecurityController initialized");

        loadingIndicator.setVisible(false);
        statusLabel.setText("");

        // Show step 1, hide step 2 & 3
        showStep(1);

        // Password strength monitor
        newPasswordField.textProperty().addListener((obs, oldVal, newVal) -> {
            updatePasswordStrength(newVal);
        });

        // Enter key actions
        usernameField.setOnAction(e -> handleFindAccount());
        answer1Field.setOnAction(e -> answer2Field.requestFocus());
        answer2Field.setOnAction(e -> handleVerifyAnswers());
        confirmPasswordField.setOnAction(e -> handleResetPassword());
    }

    /**
     * Show step (1, 2, or 3)
     */
    private void showStep(int step) {
        step1Container.setVisible(step == 1);
        step1Container.setManaged(step == 1);

        step2Container.setVisible(step == 2);
        step2Container.setManaged(step == 2);

        step3Container.setVisible(step == 3);
        step3Container.setManaged(step == 3);
    }

    /**
     * STEP 1: Tìm tài khoản và load câu hỏi
     */
    @FXML
    private void handleFindAccount() {
        String usernameOrEmail = usernameField.getText().trim();

        if (usernameOrEmail.isEmpty()) {
            AlertUtil.showWarning("Vui lòng nhập username hoặc email");
            usernameField.requestFocus();
            return;
        }

        // Disable UI
        findAccountButton.setDisable(true);
        loadingIndicator.setVisible(true);
        statusLabel.setText("Đang tìm tài khoản...");
        statusLabel.setStyle("-fx-text-fill: #3B82F6;");

        // Async
        Thread thread = new Thread(() -> {
            try {
                // Load user's security questions
                userQuestions = securityQuestionService.getUserQuestions(
                        // Need to find userId first - we'll handle this differently
                        0 // Temporary, will fix below
                );

                // Actually, we need to verify via service which will find user
                // Let's use a simpler approach: Load questions in Step 2

                Platform.runLater(() -> {
                    findAccountButton.setDisable(false);
                    loadingIndicator.setVisible(false);

                    // For now, directly go to step 2 and let service handle user lookup
                    // We'll load questions dynamically based on username
                    loadSecurityQuestionsForUser(usernameOrEmail);
                });

            } catch (Exception e) {
                Platform.runLater(() -> {
                    findAccountButton.setDisable(false);
                    loadingIndicator.setVisible(false);
                    statusLabel.setText("❌ Đã xảy ra lỗi");
                    statusLabel.setStyle("-fx-text-fill: #EF4444;");
                });
            }
        });
        thread.setDaemon(true);
        thread.start();
    }

    /**
     * Load security questions cho user
     */
    private void loadSecurityQuestionsForUser(String usernameOrEmail) {
        // Temporarily use direct DAO access to find user and load questions
        // In production, add a method to service layer

        try {
            // Find user via UserDAO
            com.smartbudget.dao.UserDAO userDAO = new com.smartbudget.dao.UserDAO();
            User user = userDAO.findByUsernameOrEmail(usernameOrEmail);

            if (user == null) {
                statusLabel.setText("❌ Không tìm thấy tài khoản");
                statusLabel.setStyle("-fx-text-fill: #EF4444;");
                return;
            }

            if (!user.isActive()) {
                statusLabel.setText("❌ Tài khoản đã bị khóa");
                statusLabel.setStyle("-fx-text-fill: #EF4444;");
                return;
            }

            // Load user's security questions
            userQuestions = securityQuestionService.getUserQuestions(user.getUserId());

            if (userQuestions.isEmpty() || userQuestions.size() < 2) {
                AlertUtil.showError(
                        "Chưa thiết lập câu hỏi bảo mật",
                        "Tài khoản này chưa thiết lập câu hỏi bảo mật.\n\n" +
                                "Vui lòng liên hệ quản trị viên để khôi phục tài khoản."
                );
                return;
            }

            // Display questions
            question1Label.setText(userQuestions.get(0).getQuestionText());
            question2Label.setText(userQuestions.get(1).getQuestionText());

            // Go to step 2
            showStep(2);
            answer1Field.requestFocus();

            statusLabel.setText("✅ Vui lòng trả lời câu hỏi bảo mật");
            statusLabel.setStyle("-fx-text-fill: #10B981;");

            System.out.println("✅ Loaded security questions for: " + user.getUsername());

        } catch (Exception e) {
            System.err.println("❌ Error loading security questions: " + e.getMessage());
            e.printStackTrace();
            statusLabel.setText("❌ Không thể tải câu hỏi bảo mật");
            statusLabel.setStyle("-fx-text-fill: #EF4444;");
        }
    }

    /**
     * STEP 2: Verify câu trả lời
     */
    @FXML
    private void handleVerifyAnswers() {
        String answer1 = answer1Field.getText().trim();
        String answer2 = answer2Field.getText().trim();

        if (answer1.isEmpty()) {
            AlertUtil.showWarning("Vui lòng trả lời câu hỏi 1");
            answer1Field.requestFocus();
            return;
        }

        if (answer2.isEmpty()) {
            AlertUtil.showWarning("Vui lòng trả lời câu hỏi 2");
            answer2Field.requestFocus();
            return;
        }

        // Disable UI
        verifyButton.setDisable(true);
        loadingIndicator.setVisible(true);
        statusLabel.setText("Đang xác thực...");
        statusLabel.setStyle("-fx-text-fill: #3B82F6;");

        String usernameOrEmail = usernameField.getText().trim();
        int q1Id = userQuestions.get(0).getQuestionId();
        int q2Id = userQuestions.get(1).getQuestionId();

        // Async
        Thread thread = new Thread(() -> {
            try {
                SecurityQuestionService.ServiceResult result =
                        securityQuestionService.verifyAllAnswers(
                                usernameOrEmail, q1Id, answer1, q2Id, answer2
                        );

                Platform.runLater(() -> {
                    verifyButton.setDisable(false);
                    loadingIndicator.setVisible(false);

                    if (result.isSuccess()) {
                        verifiedUser = (User) result.getData();

                        statusLabel.setText("✅ Xác thực thành công! Vui lòng đặt mật khẩu mới");
                        statusLabel.setStyle("-fx-text-fill: #10B981;");

                        // Go to step 3
                        showStep(3);
                        newPasswordField.requestFocus();

                        System.out.println("✅ Security questions verified for: " + verifiedUser.getUsername());

                    } else {
                        statusLabel.setText("❌ " + result.getMessage());
                        statusLabel.setStyle("-fx-text-fill: #EF4444;");

                        // Clear answers
                        answer1Field.clear();
                        answer2Field.clear();
                        answer1Field.requestFocus();
                    }
                });

            } catch (Exception e) {
                Platform.runLater(() -> {
                    verifyButton.setDisable(false);
                    loadingIndicator.setVisible(false);
                    statusLabel.setText("❌ Đã xảy ra lỗi");
                    statusLabel.setStyle("-fx-text-fill: #EF4444;");
                });
            }
        });
        thread.setDaemon(true);
        thread.start();
    }

    /**
     * STEP 3: Đặt lại mật khẩu
     */
    @FXML
    private void handleResetPassword() {
        String newPassword = newPasswordField.getText();
        String confirmPassword = confirmPasswordField.getText();

        if (newPassword.isEmpty()) {
            AlertUtil.showWarning("Vui lòng nhập mật khẩu mới");
            newPasswordField.requestFocus();
            return;
        }

        if (confirmPassword.isEmpty()) {
            AlertUtil.showWarning("Vui lòng xác nhận mật khẩu");
            confirmPasswordField.requestFocus();
            return;
        }

        if (!newPassword.equals(confirmPassword)) {
            AlertUtil.showWarning("Xác nhận mật khẩu không khớp");
            confirmPasswordField.clear();
            confirmPasswordField.requestFocus();
            return;
        }

        if (newPassword.length() < 8) {
            AlertUtil.showWarning("Mật khẩu phải có ít nhất 8 ký tự");
            newPasswordField.requestFocus();
            return;
        }

        // Disable UI
        resetPasswordButton.setDisable(true);
        loadingIndicator.setVisible(true);
        statusLabel.setText("Đang đặt lại mật khẩu...");
        statusLabel.setStyle("-fx-text-fill: #3B82F6;");

        // Async
        Thread thread = new Thread(() -> {
            try {
                SecurityQuestionService.ServiceResult result =
                        securityQuestionService.resetPasswordWithSecurityQuestions(
                                verifiedUser, newPassword, confirmPassword
                        );

                Platform.runLater(() -> {
                    resetPasswordButton.setDisable(false);
                    loadingIndicator.setVisible(false);

                    if (result.isSuccess()) {
                        statusLabel.setText("✅ " + result.getMessage());
                        statusLabel.setStyle("-fx-text-fill: #10B981;");

                        AlertUtil.showSuccess(
                                "Đặt lại mật khẩu thành công!",
                                "Mật khẩu của bạn đã được thay đổi.\n\n" +
                                        "Vui lòng đăng nhập lại với mật khẩu mới."
                        );

                        // Navigate to login after 2 seconds
                        Thread delayThread = new Thread(() -> {
                            try {
                                Thread.sleep(2000);
                                Platform.runLater(this::navigateToLogin);
                            } catch (InterruptedException e) {
                                e.printStackTrace();
                            }
                        });
                        delayThread.setDaemon(true);
                        delayThread.start();

                    } else {
                        statusLabel.setText("❌ " + result.getMessage());
                        statusLabel.setStyle("-fx-text-fill: #EF4444;");
                    }
                });

            } catch (Exception e) {
                Platform.runLater(() -> {
                    resetPasswordButton.setDisable(false);
                    loadingIndicator.setVisible(false);
                    statusLabel.setText("❌ Đã xảy ra lỗi");
                    statusLabel.setStyle("-fx-text-fill: #EF4444;");
                });
            }
        });
        thread.setDaemon(true);
        thread.start();
    }

    /**
     * Update password strength indicator
     */
    private void updatePasswordStrength(String password) {
        if (password.isEmpty()) {
            passwordStrengthLabel.setText("");
            passwordStrengthBar.setProgress(0);
            passwordStrengthBar.setStyle("-fx-accent: #D1D5DB;");
            return;
        }

        if (password.length() < 8) {
            passwordStrengthLabel.setText("🔴 Yếu - Cần ít nhất 8 ký tự");
            passwordStrengthLabel.setStyle("-fx-text-fill: #EF4444; -fx-font-weight: bold;");
            passwordStrengthBar.setStyle("-fx-accent: #EF4444;");
            passwordStrengthBar.setProgress(0.25);
        } else {
            boolean isStrong = com.smartbudget.util.PasswordUtil.isStrongPassword(password);

            if (isStrong) {
                passwordStrengthLabel.setText("🟢 Mạnh - Mật khẩu bảo mật tốt");
                passwordStrengthLabel.setStyle("-fx-text-fill: #10B981; -fx-font-weight: bold;");
                passwordStrengthBar.setStyle("-fx-accent: #10B981;");
                passwordStrengthBar.setProgress(1.0);
            } else {
                String message = com.smartbudget.util.PasswordUtil.getPasswordStrengthMessage(password);
                passwordStrengthLabel.setText("🟡 Trung bình - " + message);
                passwordStrengthLabel.setStyle("-fx-text-fill: #F59E0B; -fx-font-weight: bold;");
                passwordStrengthBar.setStyle("-fx-accent: #F59E0B;");
                passwordStrengthBar.setProgress(0.6);
            }
        }
    }

    /**
     * Quay lại login
     */
    @FXML
    private void handleBack() {
        navigateToLogin();
    }

    /**
     * Navigate to login
     */
    private void navigateToLogin() {
        try {
            // Get current stage - dùng bất kỳ component nào còn tồn tại
            javafx.stage.Stage stage = null;

            // Try to get stage from multiple sources
            if (backButton != null && backButton.getScene() != null) {
                stage = (javafx.stage.Stage) backButton.getScene().getWindow();
            } else if (resetPasswordButton != null && resetPasswordButton.getScene() != null) {
                stage = (javafx.stage.Stage) resetPasswordButton.getScene().getWindow();
            } else if (usernameField != null && usernameField.getScene() != null) {
                stage = (javafx.stage.Stage) usernameField.getScene().getWindow();
            }

            if (stage == null) {
                System.err.println("⚠️ Cannot get stage, window might be closing");
                return;
            }

            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/com/smartbudget/view/login.fxml")
            );
            Parent root = loader.load();

            Scene scene = new Scene(root);
            stage.setScene(scene);
            stage.setTitle("Đăng nhập - SmartBudget");

            System.out.println("✅ Navigated to login");

        } catch (IOException e) {
            System.err.println("❌ Error loading login view: " + e.getMessage());
            e.printStackTrace();
            AlertUtil.showError("Không thể mở màn hình đăng nhập");
        } catch (Exception e) {
            System.err.println("❌ Unexpected error during navigation: " + e.getMessage());
            e.printStackTrace();
        }
    }
}