package com.smartbudget.controller;

import com.smartbudget.service.AuthService;
import com.smartbudget.util.AlertUtil;
import com.smartbudget.util.PasswordUtil;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.stage.Stage;

import java.io.IOException;

/**
 * Controller cho màn hình đăng ký
 */
public class RegisterController {

    @FXML private TextField usernameField;
    @FXML private TextField emailField;
    @FXML private PasswordField passwordField;
    @FXML private PasswordField confirmPasswordField;
    @FXML private CheckBox agreeTermsCheckbox;
    @FXML private Button registerButton;
    @FXML private Hyperlink loginLink;
    @FXML private Label passwordStrengthLabel;

    private final AuthService authService;

    public RegisterController() {
        this.authService = new AuthService();
    }

    @FXML
    public void initialize() {
        // Password strength indicator
        passwordField.textProperty().addListener((observable, oldValue, newValue) -> {
            updatePasswordStrength(newValue);
        });

        // Enter key action
        confirmPasswordField.setOnAction(event -> handleRegister(null));

        System.out.println("✅ RegisterController initialized");
    }

    /**
     * Cập nhật hiển thị độ mạnh mật khẩu
     */
    private void updatePasswordStrength(String password) {
        if (password.isEmpty()) {
            passwordStrengthLabel.setText("");
            return;
        }

        if (PasswordUtil.isStrongPassword(password)) {
            passwordStrengthLabel.setText("✓ Mật khẩu mạnh");
            passwordStrengthLabel.setStyle("-fx-text-fill: #10B981; -fx-font-size: 12px;");
        } else {
            String message = PasswordUtil.getPasswordStrengthMessage(password);
            passwordStrengthLabel.setText("⚠ " + message);
            passwordStrengthLabel.setStyle("-fx-text-fill: #F59E0B; -fx-font-size: 12px;");
        }
    }

    /**
     * Xử lý đăng ký
     */
    @FXML
    private void handleRegister(ActionEvent event) {
        String username = usernameField.getText().trim();
        String email = emailField.getText().trim();
        String password = passwordField.getText();
        String confirmPassword = confirmPasswordField.getText();

        // Validate empty fields
        if (username.isEmpty()) {
            AlertUtil.showWarning("Vui lòng nhập tên đăng nhập");
            usernameField.requestFocus();
            return;
        }

        if (email.isEmpty()) {
            AlertUtil.showWarning("Vui lòng nhập email");
            emailField.requestFocus();
            return;
        }

        if (password.isEmpty()) {
            AlertUtil.showWarning("Vui lòng nhập mật khẩu");
            passwordField.requestFocus();
            return;
        }

        if (confirmPassword.isEmpty()) {
            AlertUtil.showWarning("Vui lòng xác nhận mật khẩu");
            confirmPasswordField.requestFocus();
            return;
        }

        // Check terms agreement
        if (!agreeTermsCheckbox.isSelected()) {
            AlertUtil.showWarning("Vui lòng đồng ý với Điều khoản sử dụng");
            return;
        }

        // Disable button to prevent multiple clicks
        registerButton.setDisable(true);
        registerButton.setText("Đang đăng ký...");

        // Perform registration
        AuthService.AuthResult result = authService.register(username, email, password, confirmPassword);

        if (result.isSuccess()) {
            AlertUtil.showSuccess(
                    "Đăng ký thành công!",
                    "Tiếp theo, vui lòng thiết lập câu hỏi bảo mật để bảo vệ tài khoản."
            );

            // Navigate to Setup Security Questions
            navigateToSetupSecurity(result.getUser().getUserId());

        } else {
            AlertUtil.showError("Đăng ký thất bại", result.getMessage());
        }

        // Re-enable button
        registerButton.setDisable(false);
        registerButton.setText("Đăng ký");
    }

    /**
     * Quay lại màn hình đăng nhập
     */
    @FXML
    private void handleBackToLogin(ActionEvent event) {
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/com/smartbudget/view/login.fxml")
            );
            Parent root = loader.load();

            Stage stage = (Stage) loginLink.getScene().getWindow();
            Scene scene = new Scene(root);
            stage.setScene(scene);
            stage.setTitle("Đăng nhập - SmartBudget");

        } catch (IOException e) {
            System.err.println("❌ Error loading login view: " + e.getMessage());
            AlertUtil.showError("Không thể mở màn hình đăng nhập");
        }
    }

    /**
     * Chuyển đến màn hình setup security questions
     */
    private void navigateToSetupSecurity(int userId) {
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/com/smartbudget/view/setup-security-questions.fxml")
            );
            Parent root = loader.load();

            // Pass user ID to controller
            SetupSecurityQuestionsController controller = loader.getController();
            controller.setUserId(userId);

            Stage stage = (Stage) registerButton.getScene().getWindow();
            Scene scene = new Scene(root);
            stage.setScene(scene);
            stage.setTitle("Thiết lập câu hỏi bảo mật - SmartBudget");

            System.out.println("✅ Navigated to setup security questions");

        } catch (IOException e) {
            System.err.println("❌ Error loading setup security view: " + e.getMessage());
            e.printStackTrace();
            AlertUtil.showError("Không thể mở màn hình thiết lập bảo mật");

            // Fallback: Go to login
            handleBackToLogin(null);
        }
    }
}