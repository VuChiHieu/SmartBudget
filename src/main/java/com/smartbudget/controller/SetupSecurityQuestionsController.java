package com.smartbudget.controller;

import com.smartbudget.model.SecurityQuestion;
import com.smartbudget.service.SecurityQuestionService;
import com.smartbudget.util.AlertUtil;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.stage.Stage;

import java.io.IOException;
import java.util.List;

/**
 * Controller cho màn hình Setup Security Questions
 * Hiển thị sau khi user đăng ký thành công
 */
public class SetupSecurityQuestionsController {

    @FXML private ComboBox<SecurityQuestion> question1ComboBox;
    @FXML private TextField answer1Field;
    @FXML private ComboBox<SecurityQuestion> question2ComboBox;
    @FXML private TextField answer2Field;
    @FXML private Button saveButton;
    @FXML private Button skipButton;
    @FXML private Label statusLabel;
    @FXML private ProgressIndicator loadingIndicator;

    private final SecurityQuestionService securityQuestionService;
    private int userId;
    private List<SecurityQuestion> allQuestions;

    public SetupSecurityQuestionsController() {
        this.securityQuestionService = new SecurityQuestionService();
    }

    @FXML
    public void initialize() {
        System.out.println("✅ SetupSecurityQuestionsController initialized");

        loadingIndicator.setVisible(false);
        statusLabel.setText("");

        // Load questions
        loadQuestions();

        // Prevent selecting same question
        question1ComboBox.setOnAction(e -> filterQuestion2Options());
        question2ComboBox.setOnAction(e -> filterQuestion1Options());
    }

    /**
     * Set user ID (gọi từ RegisterController)
     */
    public void setUserId(int userId) {
        this.userId = userId;
        System.out.println("📝 Setup security questions for user ID: " + userId);
    }

    /**
     * Load danh sách câu hỏi
     */
    private void loadQuestions() {
        allQuestions = securityQuestionService.getAllQuestions();

        if (allQuestions.isEmpty()) {
            AlertUtil.showError("Không thể tải danh sách câu hỏi bảo mật");
            return;
        }

        question1ComboBox.setItems(FXCollections.observableArrayList(allQuestions));
        question2ComboBox.setItems(FXCollections.observableArrayList(allQuestions));

        // Select first 2 by default
        if (allQuestions.size() >= 2) {
            question1ComboBox.setValue(allQuestions.get(0));
            question2ComboBox.setValue(allQuestions.get(1));
        }

        System.out.println("✅ Loaded " + allQuestions.size() + " security questions");
    }

    /**
     * Filter question 2 để không trùng với question 1
     */
    private void filterQuestion2Options() {
        SecurityQuestion selected1 = question1ComboBox.getValue();
        if (selected1 != null) {
            List<SecurityQuestion> filtered = allQuestions.stream()
                    .filter(q -> q.getQuestionId() != selected1.getQuestionId())
                    .toList();

            SecurityQuestion currentQ2 = question2ComboBox.getValue();
            question2ComboBox.setItems(FXCollections.observableArrayList(filtered));

            // Reselect nếu còn hợp lệ
            if (currentQ2 != null && filtered.contains(currentQ2)) {
                question2ComboBox.setValue(currentQ2);
            } else if (!filtered.isEmpty()) {
                question2ComboBox.setValue(filtered.get(0));
            }
        }
    }

    /**
     * Filter question 1 để không trùng với question 2
     */
    private void filterQuestion1Options() {
        SecurityQuestion selected2 = question2ComboBox.getValue();
        if (selected2 != null) {
            List<SecurityQuestion> filtered = allQuestions.stream()
                    .filter(q -> q.getQuestionId() != selected2.getQuestionId())
                    .toList();

            SecurityQuestion currentQ1 = question1ComboBox.getValue();
            question1ComboBox.setItems(FXCollections.observableArrayList(filtered));

            if (currentQ1 != null && filtered.contains(currentQ1)) {
                question1ComboBox.setValue(currentQ1);
            } else if (!filtered.isEmpty()) {
                question1ComboBox.setValue(filtered.get(0));
            }
        }
    }

    /**
     * Lưu câu trả lời
     */
    @FXML
    private void handleSave() {
        // Validate
        SecurityQuestion q1 = question1ComboBox.getValue();
        SecurityQuestion q2 = question2ComboBox.getValue();
        String a1 = answer1Field.getText().trim();
        String a2 = answer2Field.getText().trim();

        if (q1 == null || q2 == null) {
            AlertUtil.showWarning("Vui lòng chọn câu hỏi");
            return;
        }

        if (a1.isEmpty()) {
            AlertUtil.showWarning("Vui lòng trả lời câu hỏi 1");
            answer1Field.requestFocus();
            return;
        }

        if (a2.isEmpty()) {
            AlertUtil.showWarning("Vui lòng trả lời câu hỏi 2");
            answer2Field.requestFocus();
            return;
        }

        // Disable UI
        setUIEnabled(false);
        statusLabel.setText("Đang lưu...");
        statusLabel.setStyle("-fx-text-fill: #3B82F6;");

        // Save (async)
        Thread thread = new Thread(() -> {
            try {
                SecurityQuestionService.ServiceResult result =
                        securityQuestionService.setupSecurityQuestions(
                                userId, q1.getQuestionId(), a1, q2.getQuestionId(), a2
                        );

                javafx.application.Platform.runLater(() -> {
                    setUIEnabled(true);

                    if (result.isSuccess()) {
                        statusLabel.setText("✅ " + result.getMessage());
                        statusLabel.setStyle("-fx-text-fill: #10B981;");

                        AlertUtil.showSuccess(
                                "Thiết lập thành công!",
                                "Câu hỏi bảo mật đã được lưu.\n\n" +
                                        "Bạn có thể sử dụng chúng để khôi phục mật khẩu nếu quên."
                        );

                        // Navigate to login
                        navigateToLogin();

                    } else {
                        statusLabel.setText("❌ " + result.getMessage());
                        statusLabel.setStyle("-fx-text-fill: #EF4444;");
                    }
                });

            } catch (Exception e) {
                javafx.application.Platform.runLater(() -> {
                    setUIEnabled(true);
                    statusLabel.setText("❌ Đã xảy ra lỗi");
                    statusLabel.setStyle("-fx-text-fill: #EF4444;");
                });
            }
        });
        thread.setDaemon(true);
        thread.start();
    }

    /**
     * Bỏ qua (skip)
     */
    @FXML
    private void handleSkip() {
        // Nếu gọi từ Settings → không cho skip
        if (skipButton == null || !skipButton.isVisible()) {
            return;
        }

        boolean confirm = AlertUtil.showConfirmation(
                "Bỏ qua thiết lập?",
                "Câu hỏi bảo mật giúp bạn khôi phục mật khẩu nếu quên.\n\n" +
                        "Bạn có chắc muốn bỏ qua?"
        );

        if (confirm) {
            navigateToLogin();
        }
    }

    /**
     * Navigate to login
     */
    private void navigateToLogin() {
        // Kiểm tra xem có phải đang ở Settings không
        javafx.stage.Stage stage = (javafx.stage.Stage) saveButton.getScene().getWindow();

        // Nếu là dialog (từ Settings) → chỉ cần đóng
        if (stage.getModality() == javafx.stage.Modality.APPLICATION_MODAL) {
            stage.close();
            System.out.println("✅ Security questions setup closed (from Settings)");
            return;
        }

        // Nếu không phải dialog → navigate to login (sau register)
        try {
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
            AlertUtil.showError("Không thể mở màn hình đăng nhập");
        }
    }

    /**
     * Enable/Disable UI
     */
    private void setUIEnabled(boolean enabled) {
        question1ComboBox.setDisable(!enabled);
        answer1Field.setDisable(!enabled);
        question2ComboBox.setDisable(!enabled);
        answer2Field.setDisable(!enabled);
        saveButton.setDisable(!enabled);
        skipButton.setDisable(!enabled);
        loadingIndicator.setVisible(!enabled);
    }
}