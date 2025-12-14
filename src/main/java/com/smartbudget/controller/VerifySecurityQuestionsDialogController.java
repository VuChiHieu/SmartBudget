package com.smartbudget.controller;

import com.smartbudget.model.UserSecurityAnswer;
import com.smartbudget.service.SecurityQuestionService;
import com.smartbudget.util.AlertUtil;
import com.smartbudget.util.SessionManager;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.stage.Stage;

import java.util.List;

/**
 * Controller cho Dialog xác thực Security Questions
 * Dùng trước khi cho phép thay đổi câu hỏi bảo mật
 */
public class VerifySecurityQuestionsDialogController {

    @FXML private Label question1Label;
    @FXML private TextField answer1Field;
    @FXML private Label question2Label;
    @FXML private TextField answer2Field;
    @FXML private Label statusLabel;
    @FXML private ProgressIndicator loadingIndicator;
    @FXML private Button verifyButton;
    @FXML private Button cancelButton;

    private final SecurityQuestionService securityQuestionService;
    private List<UserSecurityAnswer> userQuestions;
    private boolean isVerified = false; // Result flag

    public VerifySecurityQuestionsDialogController() {
        this.securityQuestionService = new SecurityQuestionService();
    }

    @FXML
    public void initialize() {
        System.out.println("✅ VerifySecurityQuestionsDialogController initialized");

        loadingIndicator.setVisible(false);
        statusLabel.setText("");

        // Load user's questions
        loadUserQuestions();

        // Enter key actions
        answer1Field.setOnAction(e -> answer2Field.requestFocus());
        answer2Field.setOnAction(e -> handleVerify());
    }

    /**
     * Load câu hỏi của user
     */
    private void loadUserQuestions() {
        int userId = SessionManager.getInstance().getCurrentUserId();
        userQuestions = securityQuestionService.getUserQuestions(userId);

        if (userQuestions.size() >= 2) {
            question1Label.setText(userQuestions.get(0).getQuestionText());
            question2Label.setText(userQuestions.get(1).getQuestionText());
            System.out.println("✅ Loaded security questions for verification");
        } else {
            statusLabel.setText("❌ Không tìm thấy câu hỏi bảo mật");
            statusLabel.setStyle("-fx-text-fill: #EF4444;");
            verifyButton.setDisable(true);
        }
    }

    /**
     * Xử lý xác thực
     */
    @FXML
    private void handleVerify() {
        String answer1 = answer1Field.getText().trim();
        String answer2 = answer2Field.getText().trim();

        // Validate
        if (answer1.isEmpty()) {
            showError("Vui lòng trả lời câu hỏi 1");
            answer1Field.requestFocus();
            return;
        }

        if (answer2.isEmpty()) {
            showError("Vui lòng trả lời câu hỏi 2");
            answer2Field.requestFocus();
            return;
        }

        // Disable UI
        setUIEnabled(false);
        statusLabel.setText("Đang xác thực...");
        statusLabel.setStyle("-fx-text-fill: #3B82F6;");

        // Get username
        String username = SessionManager.getInstance().getCurrentUser().getUsername();
        int q1Id = userQuestions.get(0).getQuestionId();
        int q2Id = userQuestions.get(1).getQuestionId();

        // Async verify
        Thread thread = new Thread(() -> {
            try {
                SecurityQuestionService.ServiceResult result =
                        securityQuestionService.verifyAllAnswers(
                                username, q1Id, answer1, q2Id, answer2
                        );

                Platform.runLater(() -> {
                    setUIEnabled(true);

                    if (result.isSuccess()) {
                        statusLabel.setText("✅ Xác thực thành công!");
                        statusLabel.setStyle("-fx-text-fill: #10B981; -fx-font-weight: bold;");

                        // Set verified flag
                        isVerified = true;

                        System.out.println("✅ Security questions verified successfully");

                        // Close dialog after 1 second
                        Thread delayThread = new Thread(() -> {
                            try {
                                Thread.sleep(1000);
                                Platform.runLater(() -> closeDialog());
                            } catch (InterruptedException e) {
                                e.printStackTrace();
                            }
                        });
                        delayThread.setDaemon(true);
                        delayThread.start();

                    } else {
                        statusLabel.setText("❌ " + result.getMessage());
                        statusLabel.setStyle("-fx-text-fill: #EF4444; -fx-font-weight: bold;");

                        // Clear answers
                        answer1Field.clear();
                        answer2Field.clear();
                        answer1Field.requestFocus();

                        System.out.println("⚠ Verification failed: " + result.getMessage());
                    }
                });

            } catch (Exception e) {
                Platform.runLater(() -> {
                    setUIEnabled(true);
                    statusLabel.setText("❌ Đã xảy ra lỗi");
                    statusLabel.setStyle("-fx-text-fill: #EF4444;");
                    System.err.println("❌ Error during verification: " + e.getMessage());
                });
            }
        });
        thread.setDaemon(true);
        thread.start();
    }

    /**
     * Hủy
     */
    @FXML
    private void handleCancel() {
        isVerified = false;
        closeDialog();
    }

    /**
     * Close dialog
     */
    private void closeDialog() {
        Stage stage = (Stage) cancelButton.getScene().getWindow();
        stage.close();
    }

    /**
     * Get verification result
     */
    public boolean isVerified() {
        return isVerified;
    }

    /**
     * Show error
     */
    private void showError(String message) {
        statusLabel.setText("⚠ " + message);
        statusLabel.setStyle("-fx-text-fill: #EF4444;");
    }

    /**
     * Enable/Disable UI
     */
    private void setUIEnabled(boolean enabled) {
        answer1Field.setDisable(!enabled);
        answer2Field.setDisable(!enabled);
        verifyButton.setDisable(!enabled);
        cancelButton.setDisable(!enabled);
        loadingIndicator.setVisible(!enabled);
    }
}