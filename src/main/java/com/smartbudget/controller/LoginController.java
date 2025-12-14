package com.smartbudget.controller;

import com.smartbudget.service.AuthService;
import com.smartbudget.service.AuditLogService;
import com.smartbudget.service.AutoBackupService;
import com.smartbudget.util.AlertUtil;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.stage.Stage;

import java.io.IOException;

/**
 * Controller cho màn hình đăng nhập
 * ✅ Updated: Khởi động AutoBackupService ngay sau khi login
 */
public class LoginController {

    @FXML private TextField usernameField;
    @FXML private PasswordField passwordField;
    @FXML private CheckBox rememberMeCheckbox;
    @FXML private Button loginButton;
    @FXML private Hyperlink forgotPasswordLink;
    @FXML private Hyperlink registerLink;

    private final AuthService authService;
    private final AuditLogService auditLogService;
    private final AutoBackupService autoBackupService;

    public LoginController() {
        this.authService = new AuthService();
        this.auditLogService = new AuditLogService();
        this.autoBackupService = new AutoBackupService();
    }

    @FXML
    public void initialize() {
        // Set enter key action
        passwordField.setOnAction(event -> handleLogin(null));

        System.out.println("✅ LoginController initialized");
    }

    /**
     * Xử lý đăng nhập
     */
    @FXML
    private void handleLogin(ActionEvent event) {
        String usernameOrEmail = usernameField.getText().trim();
        String password = passwordField.getText();

        // Validate empty fields
        if (usernameOrEmail.isEmpty()) {
            AlertUtil.showWarning("Vui lòng nhập tên đăng nhập hoặc email");
            usernameField.requestFocus();
            return;
        }

        if (password.isEmpty()) {
            AlertUtil.showWarning("Vui lòng nhập mật khẩu");
            passwordField.requestFocus();
            return;
        }

        // Disable button to prevent multiple clicks
        loginButton.setDisable(true);
        loginButton.setText("Đang đăng nhập...");

        // Perform login
        AuthService.AuthResult result = authService.login(usernameOrEmail, password);

        if (result.isSuccess()) {
            System.out.println("✅ Login successful! Navigating to dashboard...");

            int userId = result.getUser().getUserId();

            // ✅ Update DB
            com.smartbudget.service.UserService userService = new com.smartbudget.service.UserService();
            userService.updateLastLogin(userId);

            // ✅ LẤY USER MỚI TỪ DB
            com.smartbudget.dao.UserDAO userDAO = new com.smartbudget.dao.UserDAO();
            com.smartbudget.model.User freshUser = userDAO.findById(userId);

            System.out.println("🔍 Fresh user lastLogin: " + freshUser.getLastLogin());
            System.out.println("🔍 Current time: " + java.time.LocalDateTime.now());

            // ✅ DÙNG login() THAY VÌ updateCurrentUser()
            com.smartbudget.util.SessionManager.getInstance().login(freshUser);

            // ⭐ KHỞI ĐỘNG AUTO BACKUP NGAY SAU KHI LOGIN THÀNH CÔNG
            System.out.println("💾 [LOGIN] Starting auto backup service for user: " + userId);
            autoBackupService.startAutoBackup();

            // Navigate to Dashboard
            try {
                FXMLLoader loader = new FXMLLoader(
                        getClass().getResource("/com/smartbudget/view/dashboard.fxml")
                );
                Parent root = loader.load();

                Stage stage = (Stage) loginButton.getScene().getWindow();
                Scene scene = new Scene(root, 1000, 700);
                stage.setScene(scene);
                stage.setTitle("Dashboard - SmartBudget");
                stage.centerOnScreen(); // Center window

                System.out.println("✅ Dashboard loaded successfully");

            } catch (IOException e) {
                System.err.println("❌ Error loading dashboard: " + e.getMessage());
                e.printStackTrace();
                AlertUtil.showError("Không thể mở Dashboard");

                // Re-enable button
                loginButton.setDisable(false);
                loginButton.setText("Đăng nhập");
            }

        } else {
            AlertUtil.showError("Đăng nhập thất bại", result.getMessage());

            // Re-enable button
            loginButton.setDisable(false);
            loginButton.setText("Đăng nhập");
        }
    }

    /**
     * ✅ Xử lý quên mật khẩu - Dùng Security Questions
     */
    @FXML
    private void handleForgotPassword(ActionEvent event) {
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/com/smartbudget/view/forgot-password-security.fxml")
            );
            Parent root = loader.load();

            Stage stage = (Stage) forgotPasswordLink.getScene().getWindow();
            Scene scene = new Scene(root);
            stage.setScene(scene);
            stage.setTitle("Khôi phục mật khẩu - SmartBudget");

            System.out.println("✅ Forgot password (security questions) view loaded");

        } catch (IOException e) {
            System.err.println("❌ Error loading forgot password view: " + e.getMessage());
            e.printStackTrace();
            AlertUtil.showError("Không thể mở màn hình quên mật khẩu");
        }
    }

    /**
     * Chuyển đến màn hình đăng ký
     */
    @FXML
    private void handleRegister(ActionEvent event) {
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/com/smartbudget/view/register.fxml")
            );
            Parent root = loader.load();

            Stage stage = (Stage) registerLink.getScene().getWindow();
            Scene scene = new Scene(root);
            stage.setScene(scene);
            stage.setTitle("Đăng ký - SmartBudget");

        } catch (IOException e) {
            System.err.println("❌ Error loading register view: " + e.getMessage());
            AlertUtil.showError("Không thể mở màn hình đăng ký");
        }
    }
}