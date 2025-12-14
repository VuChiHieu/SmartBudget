package com.smartbudget.controller;

import com.smartbudget.model.Budget;
import com.smartbudget.model.Category;
import com.smartbudget.service.BudgetService;
import com.smartbudget.service.CategoryService;
import com.smartbudget.util.AlertUtil;
import com.smartbudget.util.DateUtil;
import com.smartbudget.util.ValidationUtil;
import javafx.beans.property.SimpleStringProperty;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

/**
 * Controller cho Budget Manager
 */
public class BudgetManagerController {

    @FXML private TableView<Budget> budgetTable;
    @FXML private TableColumn<Budget, String> categoryColumn;
    @FXML private TableColumn<Budget, String> amountColumn;
    @FXML private TableColumn<Budget, String> spentColumn;
    @FXML private TableColumn<Budget, String> remainingColumn;
    @FXML private TableColumn<Budget, String> periodColumn;
    @FXML private TableColumn<Budget, Void> progressColumn;
    @FXML private TableColumn<Budget, String> statusColumn;
    @FXML private TableColumn<Budget, Void> actionColumn;

    @FXML private Button addButton;
    @FXML private Button refreshButton;
    @FXML private Button closeButton;

    @FXML private Label totalBudgetLabel;
    @FXML private Label totalSpentLabel;
    @FXML private Label totalRemainingLabel;
    @FXML private Label avgUsageLabel;

    private final BudgetService budgetService;
    private final CategoryService categoryService;
    private final DecimalFormat amountFormatter;

    public BudgetManagerController() {
        this.budgetService = new BudgetService();
        this.categoryService = new CategoryService();

        // Setup formatter: 1000 -> 1,000
        DecimalFormatSymbols symbols = new DecimalFormatSymbols(Locale.getDefault());
        symbols.setGroupingSeparator(',');
        this.amountFormatter = new DecimalFormat("#,###", symbols);
    }

    @FXML
    public void initialize() {
        setupTable();
        loadBudgets();
        System.out.println("✅ BudgetManagerController initialized");
    }

    /**
     * Setup table columns
     */
    private void setupTable() {
        // Category column
        categoryColumn.setCellValueFactory(cellData -> {
            Budget b = cellData.getValue();
            String name = b.getCategoryName() != null ? b.getCategoryName() : "N/A";
            return new SimpleStringProperty(name);
        });

        // Amount column
        amountColumn.setCellValueFactory(cellData -> {
            double amount = cellData.getValue().getAmount();
            return new SimpleStringProperty(ValidationUtil.formatAmount(amount) + " ₫");
        });

        // Spent column
        spentColumn.setCellValueFactory(cellData -> {
            double spent = cellData.getValue().getSpentAmount();
            return new SimpleStringProperty(ValidationUtil.formatAmount(spent) + " ₫");
        });

        // Custom cell factory for spent color
        spentColumn.setCellFactory(column -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText(item);
                    Budget budget = getTableView().getItems().get(getIndex());
                    setStyle("-fx-text-fill: " + budget.getStatusColor() + "; -fx-font-weight: bold;");
                }
            }
        });

        // Remaining column
        remainingColumn.setCellValueFactory(cellData -> {
            double remaining = cellData.getValue().getRemainingAmount();
            return new SimpleStringProperty(ValidationUtil.formatAmount(remaining) + " ₫");
        });

        // Custom cell factory for remaining color
        remainingColumn.setCellFactory(column -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText(item);
                    Budget budget = getTableView().getItems().get(getIndex());
                    if (budget.getRemainingAmount() >= 0) {
                        setStyle("-fx-text-fill: #10B981; -fx-font-weight: bold;");
                    } else {
                        setStyle("-fx-text-fill: #EF4444; -fx-font-weight: bold;");
                    }
                }
            }
        });

        // Period column
        periodColumn.setCellValueFactory(cellData -> {
            String period = cellData.getValue().getPeriodDisplay();
            LocalDate startDate = cellData.getValue().getStartDate();
            LocalDate endDate = cellData.getValue().getEndDate();
            String dateRange;

            if (startDate != null) {
                dateRange = DateUtil.formatDate(startDate) + " - ";
                if (endDate != null) {
                    dateRange += DateUtil.formatDate(endDate);
                } else {
                    dateRange += "Không xác định";
                }
            } else {
                dateRange = "N/A";
            }

            return new SimpleStringProperty(period + "\n" + dateRange);
        });

        // Progress column (Progress Bar)
        progressColumn.setCellFactory(column -> new TableCell<>() {
            private final ProgressBar progressBar = new ProgressBar();
            private final Label percentLabel = new Label();
            private final VBox container = new VBox(5, progressBar, percentLabel);

            {
                progressBar.setPrefWidth(100);
                progressBar.setPrefHeight(20);
                percentLabel.setStyle("-fx-font-size: 11px; -fx-font-weight: bold;");
                container.setAlignment(Pos.CENTER);
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) {
                    setGraphic(null);
                } else {
                    Budget budget = getTableView().getItems().get(getIndex());
                    double percentage = budget.getUsagePercentage();

                    // Clamp progress to 0-1 (max 100%)
                    double progress = Math.min(percentage / 100.0, 1.0);
                    progressBar.setProgress(progress);
                    percentLabel.setText(String.format("%.1f%%", percentage));

                    // Set color based on percentage
                    String color = budget.getStatusColor();
                    progressBar.setStyle("-fx-accent: " + color + ";");
                    percentLabel.setStyle("-fx-text-fill: " + color + "; -fx-font-weight: bold;");

                    setGraphic(container);
                }
            }
        });

        // Status column
        statusColumn.setCellValueFactory(cellData -> {
            Budget budget = cellData.getValue();
            String status;

            if (budget.isOverBudget()) {
                status = "🚨 Vượt mức";
            } else if (budget.isNearThreshold()) {
                status = "⚠️ Gần đạt";
            } else {
                status = "✅ Bình thường";
            }

            return new SimpleStringProperty(status);
        });

        // Action column
        actionColumn.setCellFactory(column -> createActionCell());
    }

    /**
     * Tạo action cell với text buttons
     */
    private TableCell<Budget, Void> createActionCell() {
        return new TableCell<>() {
            private final Button editButton = new Button("Sửa");
            private final Button toggleButton = new Button("Dừng");
            private final Button deleteButton = new Button("Xóa");
            private final HBox buttonsBox = new HBox(5, editButton, toggleButton, deleteButton);

            {
                editButton.setStyle("-fx-background-color: #3B82F6; -fx-text-fill: white; " +
                        "-fx-cursor: hand; -fx-padding: 5 12; -fx-background-radius: 5; " +
                        "-fx-font-size: 11px; -fx-font-weight: bold;");
                toggleButton.setStyle("-fx-background-color: #F59E0B; -fx-text-fill: white; " +
                        "-fx-cursor: hand; -fx-padding: 5 12; -fx-background-radius: 5; " +
                        "-fx-font-size: 11px; -fx-font-weight: bold;");
                deleteButton.setStyle("-fx-background-color: #EF4444; -fx-text-fill: white; " +
                        "-fx-cursor: hand; -fx-padding: 5 12; -fx-background-radius: 5; " +
                        "-fx-font-size: 11px; -fx-font-weight: bold;");

                editButton.setOnAction(event -> {
                    Budget budget = getTableView().getItems().get(getIndex());
                    handleEdit(budget);
                });

                toggleButton.setOnAction(event -> {
                    Budget budget = getTableView().getItems().get(getIndex());
                    handleToggle(budget);
                });

                deleteButton.setOnAction(event -> {
                    Budget budget = getTableView().getItems().get(getIndex());
                    handleDelete(budget);
                });
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) {
                    setGraphic(null);
                } else {
                    Budget budget = getTableView().getItems().get(getIndex());
                    toggleButton.setText(budget.isActive() ? "Dừng" : "Bật");
                    setGraphic(buttonsBox);
                }
            }
        };
    }

    /**
     * Load budgets với chi tiêu thực tế
     */
    private void loadBudgets() {
        List<Budget> budgets = budgetService.getBudgetVsActual();
        budgetTable.getItems().setAll(budgets);

        updateSummary(budgets);
    }

    /**
     * Update summary statistics
     */
    private void updateSummary(List<Budget> budgets) {
        double totalBudget = budgets.stream()
                .mapToDouble(Budget::getAmount)
                .sum();

        double totalSpent = budgets.stream()
                .mapToDouble(Budget::getSpentAmount)
                .sum();

        double totalRemaining = totalBudget - totalSpent;

        double avgUsage = budgets.isEmpty() ? 0 :
                budgets.stream()
                        .mapToDouble(Budget::getUsagePercentage)
                        .average()
                        .orElse(0);

        totalBudgetLabel.setText(ValidationUtil.formatAmount(totalBudget) + " ₫");
        totalSpentLabel.setText(ValidationUtil.formatAmount(totalSpent) + " ₫");
        totalRemainingLabel.setText(ValidationUtil.formatAmount(totalRemaining) + " ₫");
        avgUsageLabel.setText(String.format("%.1f%%", avgUsage));

        // Change remaining color
        if (totalRemaining >= 0) {
            totalRemainingLabel.setStyle("-fx-font-size: 18px; -fx-font-weight: bold; -fx-text-fill: #10B981;");
        } else {
            totalRemainingLabel.setStyle("-fx-font-size: 18px; -fx-font-weight: bold; -fx-text-fill: #EF4444;");
        }
    }

    /**
     * Thêm budget mới
     */
    @FXML
    private void handleAdd() {
        openBudgetDialog(null);
    }

    /**
     * Sửa budget
     */
    private void handleEdit(Budget budget) {
        openBudgetDialog(budget);
    }

    /**
     * Toggle active status
     */
    private void handleToggle(Budget budget) {
        BudgetService.ServiceResult result =
                budgetService.toggleActiveStatus(budget.getBudgetId());

        if (result.isSuccess()) {
            AlertUtil.showSuccess(result.getMessage());
            loadBudgets();
        } else {
            AlertUtil.showError("Lỗi", result.getMessage());
        }
    }

    /**
     * Xóa budget
     */
    private void handleDelete(Budget budget) {
        boolean confirmed = AlertUtil.showConfirmation(
                "Xác nhận xóa",
                "Bạn có chắc chắn muốn xóa ngân sách này?\n\n" +
                        "Danh mục: " + budget.getCategoryName() + "\n" +
                        "Số tiền: " + ValidationUtil.formatAmount(budget.getAmount()) + " ₫\n" +
                        "Chu kỳ: " + budget.getPeriodDisplay()
        );

        if (confirmed) {
            BudgetService.ServiceResult result =
                    budgetService.deleteBudget(budget.getBudgetId());

            if (result.isSuccess()) {
                AlertUtil.showSuccess(result.getMessage());
                loadBudgets();
            } else {
                AlertUtil.showError("Lỗi", result.getMessage());
            }
        }
    }

    /**
     * Refresh data
     */
    @FXML
    private void handleRefresh() {
        loadBudgets();
        AlertUtil.showSuccess("Đã làm mới dữ liệu");
    }

    /**
     * Mở dialog thêm/sửa budget - FORM ĐẸP, TẤT CẢ TRONG 1 CỬA SỔ
     */
    private void openBudgetDialog(Budget budget) {
        // Kiểm tra có danh mục chi tiêu không
        List<Category> expenseCategories = categoryService.getExpenseCategories();
        if (expenseCategories.isEmpty()) {
            AlertUtil.showError("Lỗi", "Không có danh mục chi tiêu nào.\nVui lòng tạo danh mục trước.");
            return;
        }

        Stage dialog = new Stage();
        dialog.initModality(Modality.APPLICATION_MODAL);
        dialog.initOwner(closeButton.getScene().getWindow());
        dialog.setTitle(budget != null ? "Sửa ngân sách" : "Thêm ngân sách");

        VBox root = new VBox(15);
        root.setStyle("-fx-background-color: white; -fx-padding: 20;");
        root.setPrefWidth(500);

        // Title
        Label titleLabel = new Label(budget != null ? "SỬA NGÂN SÁCH" : "THÊM NGÂN SÁCH");
        titleLabel.setStyle("-fx-font-size: 20px; -fx-font-weight: bold; -fx-text-fill: #1F2937;");

        // Category selection
        Label categoryLabel = new Label("Danh mục chi tiêu: *");
        categoryLabel.setStyle("-fx-font-weight: bold; -fx-font-size: 13px;");

        ComboBox<Category> categoryCombo = new ComboBox<>();
        categoryCombo.getItems().setAll(expenseCategories);
        categoryCombo.setPromptText("Chọn danh mục...");
        categoryCombo.setStyle("-fx-pref-height: 40; -fx-font-size: 14px;");
        categoryCombo.setMaxWidth(Double.MAX_VALUE);

        if (budget != null) {
            Category selectedCategory = categoryService.getCategoryById(budget.getCategoryId());
            if (selectedCategory != null) {
                categoryCombo.setValue(selectedCategory);
            }
        } else if (!expenseCategories.isEmpty()) {
            categoryCombo.setValue(expenseCategories.get(0));
        }

        // Amount field
        Label amountLabel = new Label("Số tiền ngân sách: *");
        amountLabel.setStyle("-fx-font-weight: bold; -fx-font-size: 13px;");

        TextField amountField = new TextField();
        amountField.setPromptText("Nhập số tiền (VD: 5,000,000)");
        amountField.setStyle("-fx-pref-height: 40; -fx-font-size: 14px;");

        // Format số tiền khi nhập
        final boolean[] isFormatting = {false};

        amountField.textProperty().addListener((observable, oldValue, newValue) -> {
            if (isFormatting[0]) {
                return;
            }

            if (newValue == null || newValue.isEmpty()) {
                return;
            }

            String cleanValue = newValue.replaceAll("[^\\d]", "");

            if (cleanValue.isEmpty()) {
                isFormatting[0] = true;
                amountField.setText("");
                isFormatting[0] = false;
                return;
            }

            try {
                long amount = Long.parseLong(cleanValue);
                String formatted = amountFormatter.format(amount);

                if (!newValue.equals(formatted)) {
                    isFormatting[0] = true;

                    int caretPos = amountField.getCaretPosition();
                    int lengthDiff = formatted.length() - newValue.length();
                    int newCaretPos = Math.min(Math.max(0, caretPos + lengthDiff), formatted.length());

                    amountField.setText(formatted);

                    javafx.application.Platform.runLater(() -> {
                        try {
                            amountField.positionCaret(newCaretPos);
                        } catch (Exception e) {
                            amountField.positionCaret(formatted.length());
                        }
                    });

                    isFormatting[0] = false;
                }
            } catch (NumberFormatException e) {
                isFormatting[0] = true;
                amountField.setText(oldValue != null ? oldValue : "");
                isFormatting[0] = false;
            }
        });

        if (budget != null) {
            amountField.setText(amountFormatter.format((long) budget.getAmount()));
        }

        // ⭐ THÊM: Start Date Picker
        Label startDateLabel = new Label("Ngày bắt đầu: *");
        startDateLabel.setStyle("-fx-font-weight: bold; -fx-font-size: 13px;");

        DatePicker startDatePicker = new DatePicker();
        startDatePicker.setPromptText("Chọn ngày bắt đầu ngân sách");
        startDatePicker.setStyle("-fx-pref-height: 40; -fx-font-size: 14px;");
        startDatePicker.setMaxWidth(Double.MAX_VALUE);

        // Set giá trị mặc định
        if (budget != null && budget.getStartDate() != null) {
            startDatePicker.setValue(budget.getStartDate());
        } else {
            startDatePicker.setValue(LocalDate.now()); // Mặc định là hôm nay
        }

        Label startDateHint = new Label("Ngày bắt đầu chu kỳ ngân sách (hệ thống sẽ tính toán ngày kết thúc tự động)");
        startDateHint.setStyle("-fx-font-size: 11px; -fx-text-fill: #6B7280;");

        // Period selection
        Label periodLabel = new Label("Chu kỳ ngân sách: *");
        periodLabel.setStyle("-fx-font-weight: bold; -fx-font-size: 13px;");

        ComboBox<String> periodCombo = new ComboBox<>();
        periodCombo.getItems().addAll("Hàng tuần", "Hàng tháng", "Hàng quý", "Hàng năm");
        periodCombo.setPromptText("Chọn chu kỳ...");
        periodCombo.setStyle("-fx-pref-height: 40; -fx-font-size: 14px;");
        periodCombo.setMaxWidth(Double.MAX_VALUE);

        if (budget != null) {
            periodCombo.setValue(budget.getPeriodDisplay());
        } else {
            periodCombo.setValue("Hàng tháng");
        }

        // Alert threshold
        Label thresholdLabel = new Label("Ngưỡng cảnh báo (%): *");
        thresholdLabel.setStyle("-fx-font-weight: bold; -fx-font-size: 13px;");

        TextField thresholdField = new TextField(
                budget != null ? String.valueOf((int) budget.getAlertThreshold()) : "80"
        );
        thresholdField.setPromptText("Nhập từ 0-100 (VD: 80)");
        thresholdField.setStyle("-fx-pref-height: 40; -fx-font-size: 14px;");

        Label thresholdHint = new Label("Cảnh báo khi sử dụng đạt ngưỡng này. VD: 80 = cảnh báo khi dùng 80%");
        thresholdHint.setStyle("-fx-font-size: 11px; -fx-text-fill: #6B7280;");

        // Only allow numbers
        thresholdField.textProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null && !newVal.matches("\\d*")) {
                thresholdField.setText(oldVal);
            }
        });

        // Info box
        HBox infoBox = new HBox(10);
        infoBox.setAlignment(Pos.CENTER_LEFT);
        infoBox.setStyle("-fx-background-color: #EFF6FF; -fx-padding: 12; -fx-background-radius: 5; " +
                "-fx-border-color: #BFDBFE; -fx-border-width: 1; -fx-border-radius: 5;");

        Label infoIcon = new Label("ℹ");
        infoIcon.setStyle("-fx-font-size: 16px;");

        VBox infoText = new VBox(3);
        Label infoTitle = new Label("Ngân sách giúp bạn kiểm soát chi tiêu");
        infoTitle.setStyle("-fx-font-size: 12px; -fx-font-weight: bold; -fx-text-fill: #1E40AF;");
        Label infoDesc = new Label("Hệ thống sẽ tự động theo dõi chi tiêu và cảnh báo khi gần đạt ngưỡng");
        infoDesc.setStyle("-fx-font-size: 11px; -fx-text-fill: #3B82F6;");
        infoText.getChildren().addAll(infoTitle, infoDesc);

        infoBox.getChildren().addAll(infoIcon, infoText);

        // Buttons
        HBox buttonBox = new HBox(10);
        buttonBox.setAlignment(Pos.CENTER_RIGHT);
        buttonBox.setPadding(new Insets(10, 0, 0, 0));

        Button cancelBtn = new Button("Hủy");
        cancelBtn.setStyle("-fx-background-color: #E5E7EB; -fx-text-fill: #374151; " +
                "-fx-font-weight: bold; -fx-padding: 12 30; -fx-background-radius: 5; " +
                "-fx-cursor: hand; -fx-font-size: 13px;");
        cancelBtn.setOnAction(e -> dialog.close());

        Button saveBtn = new Button("Lưu");
        saveBtn.setStyle("-fx-background-color: #3B82F6; -fx-text-fill: white; " +
                "-fx-font-weight: bold; -fx-padding: 12 30; -fx-background-radius: 5; " +
                "-fx-cursor: hand; -fx-font-size: 13px;");
        saveBtn.setOnAction(e -> {
            // Validate
            if (categoryCombo.getValue() == null) {
                AlertUtil.showWarning("Vui lòng chọn danh mục");
                return;
            }

            if (amountField.getText().trim().isEmpty()) {
                AlertUtil.showWarning("Vui lòng nhập số tiền");
                return;
            }

            String cleanAmount = amountField.getText().replaceAll("[^\\d]", "");
            double amount;
            try {
                amount = Double.parseDouble(cleanAmount);
            } catch (NumberFormatException ex) {
                AlertUtil.showWarning("Số tiền không hợp lệ");
                return;
            }

            if (amount <= 0) {
                AlertUtil.showWarning("Số tiền phải lớn hơn 0");
                return;
            }

            // ⭐ VALIDATE: Ngày bắt đầu
            if (startDatePicker.getValue() == null) {
                AlertUtil.showWarning("Vui lòng chọn ngày bắt đầu");
                return;
            }

            if (periodCombo.getValue() == null) {
                AlertUtil.showWarning("Vui lòng chọn chu kỳ");
                return;
            }

            if (thresholdField.getText().trim().isEmpty()) {
                AlertUtil.showWarning("Vui lòng nhập ngưỡng cảnh báo");
                return;
            }

            double threshold;
            try {
                threshold = Double.parseDouble(thresholdField.getText());
                if (threshold < 0 || threshold > 100) {
                    AlertUtil.showWarning("Ngưỡng cảnh báo phải từ 0-100%");
                    return;
                }
            } catch (NumberFormatException ex) {
                AlertUtil.showWarning("Ngưỡng cảnh báo không hợp lệ");
                return;
            }

            // Collect data
            Category category = categoryCombo.getValue();
            LocalDate startDate = startDatePicker.getValue();
            String period = switch (periodCombo.getValue()) {
                case "Hàng tuần" -> "weekly";
                case "Hàng quý" -> "quarterly";
                case "Hàng năm" -> "yearly";
                default -> "monthly";
            };

            // Save
            BudgetService.ServiceResult result;

            if (budget != null) {
                // Edit mode
                budget.setCategoryId(category.getCategoryId());
                budget.setAmount(amount);
                budget.setStartDate(startDate);
                budget.setPeriod(period);
                budget.setAlertThreshold(threshold);
                result = budgetService.updateBudget(budget);
            } else {
                // Add mode
                Budget newBudget = new Budget();
                newBudget.setCategoryId(category.getCategoryId());
                newBudget.setAmount(amount);
                newBudget.setStartDate(startDate);
                newBudget.setPeriod(period);
                newBudget.setAlertThreshold(threshold);
                result = budgetService.addBudget(newBudget);
            }

            if (result.isSuccess()) {
                AlertUtil.showSuccess(result.getMessage());
                loadBudgets();
                dialog.close();
            } else {
                AlertUtil.showError("Lỗi", result.getMessage());
            }
        });

        buttonBox.getChildren().addAll(cancelBtn, saveBtn);

        // Add all to root
        root.getChildren().addAll(
                titleLabel,
                new Separator(),
                categoryLabel, categoryCombo,
                amountLabel, amountField,
                startDateLabel, startDatePicker, startDateHint,  // ⭐ THÊM: Start Date
                periodLabel, periodCombo,
                thresholdLabel, thresholdField, thresholdHint,
                infoBox,
                buttonBox
        );

        Scene scene = new Scene(root);
        dialog.setScene(scene);
        dialog.setResizable(false);
        dialog.show();
    }

    /**
     * Đóng dialog
     */
    @FXML
    private void handleClose() {
        Stage stage = (Stage) closeButton.getScene().getWindow();
        stage.close();
    }
}