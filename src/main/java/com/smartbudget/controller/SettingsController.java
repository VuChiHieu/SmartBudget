package com.smartbudget.controller;

import com.smartbudget.model.User;
import com.smartbudget.model.UserSettings;
import com.smartbudget.service.SettingsService;
import com.smartbudget.service.AutoBackupService;
import com.smartbudget.util.AlertUtil;
import com.smartbudget.util.SessionManager;
import com.smartbudget.util.ThemeManager;
import com.smartbudget.service.SecurityQuestionService;
import com.smartbudget.model.UserSecurityAnswer;

import java.util.List;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;

/**
 * Controller cho màn hình Cài đặt
 * ✅ UPDATED: Không cần startAutoBackup() trong initialize() nữa
 *    vì đã được start ở LoginController
 */
public class SettingsController {

    // === THÔNG TIN USER ===
    @FXML private Label userNameLabel;
    @FXML private Label userEmailLabel;
    @FXML private Label userIdLabel;

    // === GIAO DIỆN ===
    @FXML private ComboBox<String> themeComboBox;

    // === THÔNG BÁO ===
    @FXML private CheckBox notificationsCheckBox;
    @FXML private CheckBox budgetAlertsCheckBox;
    @FXML private CheckBox recurringRemindersCheckBox;

    // === SAO LƯU ===
    @FXML private CheckBox autoBackupCheckBox;
    @FXML private ComboBox<String> backupFrequencyComboBox;
    @FXML private Button openBackupButton;

    // === CÂU HỎI BẢO MẬT ===
    @FXML private Button manageSecurityQuestionsButton;
    @FXML private HBox securityQuestionsStatusBox;
    @FXML private Label securityQuestionsStatusIcon;
    @FXML private Label securityQuestionsStatusLabel;
    @FXML private Label securityQuestionsDescLabel;
    @FXML private VBox securityQuestionsListBox;
    @FXML private Label question1Display;
    @FXML private Label question2Display;

    // === BUTTONS ===
    @FXML private Button saveButton;
    @FXML private Button resetButton;
    @FXML private Button closeButton;
    @FXML private Button auditLogButton;

    private final SettingsService settingsService;
    private final AutoBackupService autoBackupService;
    private final SecurityQuestionService securityQuestionService;
    private UserSettings currentSettings;

    public SettingsController() {
        this.settingsService = new SettingsService();
        this.autoBackupService = new AutoBackupService();
        this.securityQuestionService = new SecurityQuestionService();
    }

    @FXML
    public void initialize() {
        System.out.println("✅ SettingsController initialized");

        loadUserInfo();
        setupComboBoxes();
        loadCurrentSettings();
        setupListeners();
        loadSecurityQuestionsStatus();

        // ❌ XÓA DÒNG NÀY - Không cần start ở đây nữa vì đã start ở Login
        // autoBackupService.startAutoBackup();

        System.out.println("ℹ [SETTINGS] Auto backup đã được start từ Login, không cần start lại");
    }

    /**
     * Load thông tin user
     */
    private void loadUserInfo() {
        User user = SessionManager.getInstance().getCurrentUser();
        if (user != null) {
            userNameLabel.setText(user.getFullName() != null ? user.getFullName() : user.getUsername());
            userEmailLabel.setText(user.getEmail() != null ? user.getEmail() : "Chưa có email");
            userIdLabel.setText("ID: " + user.getUserId());
        }
    }

    /**
     * Setup các ComboBox
     */
    private void setupComboBoxes() {
        // Theme
        themeComboBox.getItems().clear();
        for (String[] theme : SettingsService.getSupportedThemes()) {
            themeComboBox.getItems().add(theme[1]); // Display name
        }

        // Backup Frequency
        backupFrequencyComboBox.getItems().clear();
        for (String[] freq : SettingsService.getBackupFrequencies()) {
            backupFrequencyComboBox.getItems().add(freq[1]);
        }
    }

    /**
     * Load settings hiện tại
     */
    private void loadCurrentSettings() {
        currentSettings = settingsService.getCurrentSettings();

        // Theme
        String themeDisplay = getDisplayValue(SettingsService.getSupportedThemes(), currentSettings.getTheme());
        themeComboBox.setValue(themeDisplay);

        // Notifications
        notificationsCheckBox.setSelected(currentSettings.isNotificationsEnabled());
        budgetAlertsCheckBox.setSelected(currentSettings.isBudgetAlertsEnabled());
        recurringRemindersCheckBox.setSelected(currentSettings.isRecurringRemindersEnabled());

        // Backup
        autoBackupCheckBox.setSelected(currentSettings.isAutoBackupEnabled());
        String freqDisplay = getDisplayValue(SettingsService.getBackupFrequencies(),
                currentSettings.getBackupFrequency());
        backupFrequencyComboBox.setValue(freqDisplay);
        backupFrequencyComboBox.setDisable(!currentSettings.isAutoBackupEnabled());
    }

    /**
     * Setup listeners
     */
    private void setupListeners() {
        // Auto backup toggle
        autoBackupCheckBox.setOnAction(e -> {
            backupFrequencyComboBox.setDisable(!autoBackupCheckBox.isSelected());
        });

        // Theme change - áp dụng ngay cho TOÀN BỘ ỨNG DỤNG
        themeComboBox.setOnAction(e -> {
            String selectedTheme = getCodeValue(SettingsService.getSupportedThemes(),
                    themeComboBox.getValue());
            ThemeManager.getInstance().applyTheme(selectedTheme);
        });
    }

    /**
     * Lưu settings
     * ✅ Gọi refreshAutoBackupSchedule() sau khi lưu để cập nhật lịch sao lưu
     */
    @FXML
    private void handleSave() {
        // Thu thập dữ liệu từ UI
        currentSettings.setTheme(getCodeValue(SettingsService.getSupportedThemes(),
                themeComboBox.getValue()));

        currentSettings.setEnableNotifications(notificationsCheckBox.isSelected() ? 1 : 0);
        currentSettings.setEnableBudgetAlerts(budgetAlertsCheckBox.isSelected() ? 1 : 0);
        currentSettings.setEnableRecurringReminders(recurringRemindersCheckBox.isSelected() ? 1 : 0);

        currentSettings.setAutoBackup(autoBackupCheckBox.isSelected() ? 1 : 0);
        currentSettings.setBackupFrequency(getCodeValue(SettingsService.getBackupFrequencies(),
                backupFrequencyComboBox.getValue()));

        // Lưu
        SettingsService.ServiceResult result = settingsService.saveSettings(currentSettings);

        if (result.isSuccess()) {
            AlertUtil.showSuccess(result.getMessage());

            // Áp dụng theme cho toàn bộ app
            ThemeManager.getInstance().applyTheme(currentSettings.getTheme());

            // ✅ CẬP NHẬT LỊCH SAO LƯU THEO CÀI ĐẶT MỚI
            System.out.println("🔄 [SETTINGS] Cập nhật lịch sao lưu tự động theo cài đặt mới");
            autoBackupService.refreshAutoBackupSchedule();

            // ✅ Hiển thị thông báo về backup
            String backupStatus = autoBackupCheckBox.isSelected()
                    ? "Sao lưu tự động: " + backupFrequencyComboBox.getValue()
                    : "Sao lưu tự động: TẮT";
            System.out.println("💾 [SETTINGS] " + backupStatus);

        } else {
            AlertUtil.showError("Lỗi", result.getMessage());
        }
    }

    /**
     * Reset về mặc định
     */
    @FXML
    private void handleReset() {
        boolean confirmed = AlertUtil.showConfirmation(
                "Xác nhận reset",
                "Bạn có chắc muốn khôi phục tất cả cài đặt về mặc định?"
        );

        if (confirmed) {
            SettingsService.ServiceResult result = settingsService.resetToDefault();

            if (result.isSuccess()) {
                AlertUtil.showSuccess("Đã khôi phục cài đặt mặc định");
                loadCurrentSettings(); // Reload UI
                ThemeManager.getInstance().applyTheme("light");

                // ✅ Cập nhật lịch sao lưu (reset thường tắt auto backup)
                System.out.println("🔄 [SETTINGS] Reset về mặc định, cập nhật lịch sao lưu");
                autoBackupService.refreshAutoBackupSchedule();

            } else {
                AlertUtil.showError("Lỗi", result.getMessage());
            }
        }
    }

    /**
     * Mở màn hình Báo cáo & Sao lưu
     */
    @FXML
    private void handleOpenBackup() {
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/com/smartbudget/view/report-backup.fxml")
            );
            Parent root = loader.load();

            Stage dialog = new Stage();
            dialog.initModality(Modality.APPLICATION_MODAL);
            dialog.initOwner(openBackupButton.getScene().getWindow());
            dialog.setTitle("Báo cáo & Sao lưu - SmartBudget");
            dialog.setScene(new Scene(root));
            dialog.setResizable(true);
            dialog.setMinWidth(800);
            dialog.setMinHeight(650);

            dialog.showAndWait();

        } catch (Exception e) {
            System.err.println("❌ Error opening backup: " + e.getMessage());
            AlertUtil.showError("Không thể mở Báo cáo & Sao lưu");
        }
    }

    /**
     * Đóng cửa sổ
     * ✅ KHÔNG dừng auto backup khi đóng Settings
     *    (vì nó cần chạy suốt background cho đến khi logout)
     */
    @FXML
    private void handleClose() {
        Stage stage = (Stage) closeButton.getScene().getWindow();
        stage.close();

        // ✅ Không dừng auto backup - giữ chạy trong background
        System.out.println("💾 [SETTINGS] Settings đã đóng, auto backup vẫn chạy trong background");
    }

    /**
     * Helper: Lấy display value từ code
     */
    private String getDisplayValue(String[][] options, String code) {
        for (String[] option : options) {
            if (option[0].equals(code)) {
                return option[1];
            }
        }
        return options[0][1]; // Default
    }

    /**
     * Helper: Lấy code từ display value
     */
    private String getCodeValue(String[][] options, String display) {
        for (String[] option : options) {
            if (option[1].equals(display)) {
                return option[0];
            }
        }
        return options[0][0]; // Default
    }

    @FXML
    private void handleOpenAuditLog() {
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/com/smartbudget/view/audit-log-viewer.fxml")
            );
            Parent root = loader.load();

            Stage dialog = new Stage();
            dialog.initModality(Modality.APPLICATION_MODAL);
            dialog.initOwner(auditLogButton.getScene().getWindow());
            dialog.setTitle("Lịch Hoạt Động - SmartBudget");
            dialog.setScene(new Scene(root));
            dialog.setResizable(true);
            dialog.setMinWidth(1000);
            dialog.setMinHeight(700);

            dialog.showAndWait();

        } catch (Exception e) {
            System.err.println("❌ Error opening audit log: " + e.getMessage());
            AlertUtil.showError("Không thể mở Lịch Hoạt Động");
        }
    }

    /**
     * Load trạng thái Security Questions
     */
    private void loadSecurityQuestionsStatus() {
        int userId = SessionManager.getInstance().getCurrentUserId();
        boolean hasSetup = securityQuestionService.hasSetupQuestions(userId);

        if (hasSetup) {
            // Đã thiết lập
            securityQuestionsStatusIcon.setText("✅");
            securityQuestionsStatusLabel.setText("Đã thiết lập");
            securityQuestionsDescLabel.setText("Bạn có thể dùng câu hỏi bảo mật để khôi phục tài khoản");

            securityQuestionsStatusBox.setStyle(
                    "-fx-background-color: #D1FAE5; -fx-padding: 12; -fx-background-radius: 8; " +
                            "-fx-border-color: #10B981; -fx-border-width: 1; -fx-border-radius: 8;"
            );

            // Load và hiển thị câu hỏi
            List<UserSecurityAnswer> questions = securityQuestionService.getUserQuestions(userId);
            if (questions.size() >= 2) {
                question1Display.setText("• " + questions.get(0).getQuestionText());
                question2Display.setText("• " + questions.get(1).getQuestionText());
                securityQuestionsListBox.setVisible(true);
                securityQuestionsListBox.setManaged(true);
            }

            System.out.println("✅ Security questions: Already setup");

        } else {
            // Chưa thiết lập
            securityQuestionsStatusIcon.setText("⚠️");
            securityQuestionsStatusLabel.setText("Chưa thiết lập");
            securityQuestionsDescLabel.setText("Thiết lập câu hỏi bảo mật để bảo vệ tài khoản của bạn");

            securityQuestionsStatusBox.setStyle(
                    "-fx-background-color: #FEF3C7; -fx-padding: 12; -fx-background-radius: 8; " +
                            "-fx-border-color: #F59E0B; -fx-border-width: 1; -fx-border-radius: 8;"
            );

            securityQuestionsListBox.setVisible(false);
            securityQuestionsListBox.setManaged(false);

            System.out.println("⚠️ Security questions: Not setup yet");
        }
    }

    /**
     * Xử lý quản lý Security Questions
     */
    @FXML
    private void handleManageSecurityQuestions() {
        int userId = SessionManager.getInstance().getCurrentUserId();
        boolean hasSetup = securityQuestionService.hasSetupQuestions(userId);

        if (hasSetup) {
            // ✅ ĐÃ SETUP → YÊU CẦU XÁC THỰC TRƯỚC
            System.out.println("🔐 User has setup questions, requiring verification...");

            // Mở dialog xác thực
            boolean verified = openVerificationDialog();

            if (!verified) {
                System.out.println("⚠️ Verification failed or cancelled");
                AlertUtil.showWarning(
                        "Xác thực thất bại",
                        "Bạn cần trả lời đúng câu hỏi bảo mật hiện tại để thay đổi"
                );
                return;
            }

            System.out.println("✅ Verification successful, proceeding to setup...");

            // Xác thực thành công → Cho phép setup lại
            boolean confirm = AlertUtil.showConfirmation(
                    "Thay đổi câu hỏi bảo mật",
                    "Bạn đã xác thực thành công.\n\n" +
                            "Bạn có muốn thiết lập câu hỏi bảo mật mới không?\n\n" +
                            "⚠️ Lưu ý: Câu hỏi cũ sẽ bị xóa và bạn cần thiết lập lại."
            );

            if (!confirm) {
                return;
            }
        } else {
            // ✅ CHƯA SETUP → CHO PHÉP SETUP NGAY
            System.out.println("📝 User hasn't setup questions, allowing direct setup...");
        }

        // Mở màn hình setup
        openSecurityQuestionsSetup();
    }

    /**
     * Mở dialog xác thực Security Questions
     * @return true nếu xác thực thành công
     */
    private boolean openVerificationDialog() {
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/com/smartbudget/view/verify-security-questions-dialog.fxml")
            );
            javafx.scene.Parent root = loader.load();

            // Get controller
            VerifySecurityQuestionsDialogController controller = loader.getController();

            // Create dialog
            javafx.stage.Stage dialog = new javafx.stage.Stage();
            dialog.initModality(javafx.stage.Modality.APPLICATION_MODAL);
            dialog.initOwner(manageSecurityQuestionsButton.getScene().getWindow());
            dialog.setTitle("Xác thực danh tính - SmartBudget");
            dialog.setScene(new javafx.scene.Scene(root));
            dialog.setResizable(false);

            // Show and wait
            dialog.showAndWait();

            // Return verification result
            boolean verified = controller.isVerified();
            System.out.println("🔐 Verification result: " + (verified ? "SUCCESS" : "FAILED"));

            return verified;

        } catch (java.io.IOException e) {
            System.err.println("❌ Error opening verification dialog: " + e.getMessage());
            e.printStackTrace();
            AlertUtil.showError("Không thể mở dialog xác thực");
            return false;
        }
    }

    /**
     * Mở màn hình Setup Security Questions
     */
    private void openSecurityQuestionsSetup() {
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/com/smartbudget/view/setup-security-questions.fxml")
            );
            javafx.scene.Parent root = loader.load();

            // Get controller và set user ID
            com.smartbudget.controller.SetupSecurityQuestionsController controller =
                    loader.getController();
            controller.setUserId(SessionManager.getInstance().getCurrentUserId());

            // Create dialog
            javafx.stage.Stage dialog = new javafx.stage.Stage();
            dialog.initModality(javafx.stage.Modality.APPLICATION_MODAL);
            dialog.initOwner(manageSecurityQuestionsButton.getScene().getWindow());
            dialog.setTitle("Quản lý câu hỏi bảo mật - SmartBudget");
            dialog.setScene(new javafx.scene.Scene(root));
            dialog.setResizable(false);

            dialog.showAndWait();

            // Refresh status sau khi đóng
            loadSecurityQuestionsStatus();

            System.out.println("✅ Security questions dialog closed, refreshing status");

        } catch (java.io.IOException e) {
            System.err.println("❌ Error opening security questions setup: " + e.getMessage());
            e.printStackTrace();
            AlertUtil.showError("Không thể mở màn hình quản lý câu hỏi bảo mật");
        }
    }
}