package com.smartbudget.controller;

import com.smartbudget.model.Category;
import com.smartbudget.model.RecurringTransaction;
import com.smartbudget.service.CategoryService;
import com.smartbudget.service.RecurringTransactionService;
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
 * Controller cho Recurring Transaction Manager
 */
public class RecurringManagerController {

    @FXML private TableView<RecurringTransaction> recurringTable;
    @FXML private TableColumn<RecurringTransaction, String> typeColumn;
    @FXML private TableColumn<RecurringTransaction, String> categoryColumn;
    @FXML private TableColumn<RecurringTransaction, String> amountColumn;
    @FXML private TableColumn<RecurringTransaction, String> frequencyColumn;
    @FXML private TableColumn<RecurringTransaction, String> nextDateColumn;
    @FXML private TableColumn<RecurringTransaction, String> statusColumn;
    @FXML private TableColumn<RecurringTransaction, Void> actionColumn;

    // Footer labels
    @FXML private Label totalCountLabel;
    @FXML private Label activeCountLabel;
    @FXML private Label pausedCountLabel;

    @FXML private Button addButton;
    @FXML private Button refreshButton;
    @FXML private Button closeButton;

    private final RecurringTransactionService recurringService;
    private final CategoryService categoryService;
    private final DecimalFormat amountFormatter;

    public RecurringManagerController() {
        this.recurringService = new RecurringTransactionService();
        this.categoryService = new CategoryService();

        // Setup formatter: 1000 -> 1,000
        DecimalFormatSymbols symbols = new DecimalFormatSymbols(Locale.getDefault());
        symbols.setGroupingSeparator(',');
        this.amountFormatter = new DecimalFormat("#,###", symbols);
    }

    @FXML
    public void initialize() {
        setupTable();
        loadRecurringTransactions();
        System.out.println("✅ RecurringManagerController initialized");
    }

    /**
     * Setup table columns
     */
    private void setupTable() {
        // Type column
        typeColumn.setCellValueFactory(cellData -> {
            String type = cellData.getValue().getType();
            String display = "income".equals(type) ? "Thu nhập" : "Chi tiêu";
            return new SimpleStringProperty(display);
        });

        // Custom cell factory for type with color
        typeColumn.setCellFactory(column -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText(item);
                    if (item.equals("Thu nhập")) {
                        setStyle("-fx-text-fill: #10B981; -fx-font-weight: bold;");
                    } else {
                        setStyle("-fx-text-fill: #EF4444; -fx-font-weight: bold;");
                    }
                }
            }
        });

        // Category column
        categoryColumn.setCellValueFactory(cellData -> {
            RecurringTransaction r = cellData.getValue();
            String name = r.getCategoryName() != null ? r.getCategoryName() : "N/A";
            return new SimpleStringProperty(name);
        });

        // Amount column
        amountColumn.setCellValueFactory(cellData -> {
            double amount = cellData.getValue().getAmount();
            return new SimpleStringProperty(ValidationUtil.formatAmount(amount) + " ₫");
        });

        // Custom cell factory for amount with color
        amountColumn.setCellFactory(column -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText(item);
                    RecurringTransaction transaction = getTableView().getItems().get(getIndex());
                    if ("income".equals(transaction.getType())) {
                        setStyle("-fx-text-fill: #10B981; -fx-font-weight: bold;");
                    } else {
                        setStyle("-fx-text-fill: #EF4444; -fx-font-weight: bold;");
                    }
                }
            }
        });

        // Frequency column
        frequencyColumn.setCellValueFactory(cellData -> {
            String freq = cellData.getValue().getFrequencyDisplay();
            return new SimpleStringProperty(freq);
        });

        // Next date column
        nextDateColumn.setCellValueFactory(cellData -> {
            LocalDate nextDate = cellData.getValue().getNextOccurrence();
            return new SimpleStringProperty(DateUtil.formatDate(nextDate));
        });

        // Status column
        statusColumn.setCellValueFactory(cellData -> {
            boolean active = cellData.getValue().isActive();
            String status = active ? "Hoạt động" : "Tạm dừng";
            return new SimpleStringProperty(status);
        });

        // Custom cell factory for status with badge
        statusColumn.setCellFactory(column -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText(item);
                    if (item.equals("Hoạt động")) {
                        setStyle("-fx-text-fill: #10B981; -fx-font-weight: bold; " +
                                "-fx-background-color: #D1FAE5; -fx-background-radius: 5; -fx-padding: 5 10;");
                    } else {
                        setStyle("-fx-text-fill: #F59E0B; -fx-font-weight: bold; " +
                                "-fx-background-color: #FEF3C7; -fx-background-radius: 5; -fx-padding: 5 10;");
                    }
                }
            }
        });

        // Action column
        actionColumn.setCellFactory(column -> createActionCell());
    }

    /**
     * Tạo action cell
     */
    private TableCell<RecurringTransaction, Void> createActionCell() {
        return new TableCell<>() {
            private final Button generateButton = new Button("Tạo ngay");
            private final Button editButton = new Button("Sửa");
            private final Button toggleButton = new Button("Dừng");
            private final Button deleteButton = new Button("Xóa");
            private final HBox buttonsBox = new HBox(5, generateButton, editButton,
                    toggleButton, deleteButton);

            {
                generateButton.setStyle("-fx-background-color: #10B981; -fx-text-fill: white; " +
                        "-fx-cursor: hand; -fx-padding: 5 10; -fx-background-radius: 5; " +
                        "-fx-font-size: 11px; -fx-font-weight: bold;");
                editButton.setStyle("-fx-background-color: #3B82F6; -fx-text-fill: white; " +
                        "-fx-cursor: hand; -fx-padding: 5 10; -fx-background-radius: 5; " +
                        "-fx-font-size: 11px; -fx-font-weight: bold;");
                toggleButton.setStyle("-fx-background-color: #F59E0B; -fx-text-fill: white; " +
                        "-fx-cursor: hand; -fx-padding: 5 10; -fx-background-radius: 5; " +
                        "-fx-font-size: 11px; -fx-font-weight: bold;");
                deleteButton.setStyle("-fx-background-color: #EF4444; -fx-text-fill: white; " +
                        "-fx-cursor: hand; -fx-padding: 5 10; -fx-background-radius: 5; " +
                        "-fx-font-size: 11px; -fx-font-weight: bold;");

                generateButton.setOnAction(event -> {
                    RecurringTransaction recurring = getTableView().getItems().get(getIndex());
                    handleGenerateNow(recurring);
                });

                editButton.setOnAction(event -> {
                    RecurringTransaction recurring = getTableView().getItems().get(getIndex());
                    handleEdit(recurring);
                });

                toggleButton.setOnAction(event -> {
                    RecurringTransaction recurring = getTableView().getItems().get(getIndex());
                    handleToggle(recurring);
                });

                deleteButton.setOnAction(event -> {
                    RecurringTransaction recurring = getTableView().getItems().get(getIndex());
                    handleDelete(recurring);
                });
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) {
                    setGraphic(null);
                } else {
                    RecurringTransaction recurring = getTableView().getItems().get(getIndex());
                    toggleButton.setText(recurring.isActive() ? "Dừng" : "Bật");
                    setGraphic(buttonsBox);
                }
            }
        };
    }

    /**
     * Load recurring transactions
     */
    private void loadRecurringTransactions() {
        List<RecurringTransaction> recurrings = recurringService.getAllRecurringTransactions();
        recurringTable.getItems().setAll(recurrings);
        updateFooterStats(recurrings);
    }

    /**
     * Update footer statistics
     */
    private void updateFooterStats(List<RecurringTransaction> recurrings) {
        int total = recurrings.size();
        int active = (int) recurrings.stream().filter(RecurringTransaction::isActive).count();
        int paused = total - active;

        totalCountLabel.setText(String.valueOf(total));
        activeCountLabel.setText(String.valueOf(active));
        pausedCountLabel.setText(String.valueOf(paused));
    }

    /**
     * Thêm recurring transaction mới
     */
    @FXML
    private void handleAdd() {
        openRecurringDialog(null);
    }

    /**
     * Sửa recurring transaction
     */
    private void handleEdit(RecurringTransaction recurring) {
        openRecurringDialog(recurring);
    }

    /**
     * Toggle active status
     */
    private void handleToggle(RecurringTransaction recurring) {
        RecurringTransactionService.ServiceResult result =
                recurringService.toggleActiveStatus(recurring.getRecurringId());

        if (result.isSuccess()) {
            AlertUtil.showSuccess(result.getMessage());
            loadRecurringTransactions();
        } else {
            AlertUtil.showError("Lỗi", result.getMessage());
        }
    }

    /**
     * Xóa recurring transaction
     */
    private void handleDelete(RecurringTransaction recurring) {
        boolean confirmed = AlertUtil.showConfirmation(
                "Xác nhận xóa",
                "Bạn có chắc chắn muốn xóa giao dịch định kỳ này?\n\n" +
                        "Danh mục: " + recurring.getCategoryName() + "\n" +
                        "Số tiền: " + ValidationUtil.formatAmount(recurring.getAmount()) + " ₫\n" +
                        "Tần suất: " + recurring.getFrequencyDisplay()
        );

        if (confirmed) {
            RecurringTransactionService.ServiceResult result =
                    recurringService.deleteRecurringTransaction(recurring.getRecurringId());

            if (result.isSuccess()) {
                // THÊM AUDIT LOG
                com.smartbudget.service.AuditLogService auditLogService = new com.smartbudget.service.AuditLogService();
                auditLogService.logAction(
                        "DELETE_RECURRING",
                        "RecurringTransaction",
                        recurring.getRecurringId(),
                        "Deleted: " + recurring.getCategoryName() + " - " +
                                ValidationUtil.formatAmount(recurring.getAmount()) + " ₫",
                        ""
                );
                AlertUtil.showSuccess(result.getMessage());
                loadRecurringTransactions();
            } else {
                AlertUtil.showError("Lỗi", result.getMessage());
            }
        }
    }

    /**
     * Tạo transaction ngay
     */
    private void handleGenerateNow(RecurringTransaction recurring) {
        boolean confirmed = AlertUtil.showConfirmation(
                "Xác nhận tạo giao dịch",
                "Bạn muốn tạo giao dịch từ mẫu định kỳ này ngay bây giờ?"
        );

        if (confirmed) {
            RecurringTransactionService.ServiceResult result =
                    recurringService.generateNow(recurring.getRecurringId());

            if (result.isSuccess()) {
                AlertUtil.showSuccess(result.getMessage());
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
        loadRecurringTransactions();
        AlertUtil.showSuccess("Đã làm mới dữ liệu");
    }

    /**
     * Mở dialog thêm/sửa recurring với giao diện đẹp
     */
    private void openRecurringDialog(RecurringTransaction recurring) {
        Stage dialog = new Stage();
        dialog.initModality(Modality.APPLICATION_MODAL);
        dialog.initOwner(closeButton.getScene().getWindow());
        dialog.setTitle(recurring != null ? "Sửa giao dịch định kỳ" : "Thêm giao dịch định kỳ");

        VBox root = new VBox(15);
        root.setStyle("-fx-background-color: white; -fx-padding: 20;");
        root.setPrefWidth(500);

        // Title
        Label titleLabel = new Label(recurring != null ? "SỬA GIAO DỊCH ĐỊNH KỲ" : "THÊM GIAO DỊCH ĐỊNH KỲ");
        titleLabel.setStyle("-fx-font-size: 18px; -fx-font-weight: bold;");

        // Type selection
        Label typeLabel = new Label("Loại giao dịch: *");
        typeLabel.setStyle("-fx-font-weight: bold;");

        RadioButton incomeRadio = new RadioButton("Thu nhập");
        RadioButton expenseRadio = new RadioButton("Chi tiêu");
        ToggleGroup typeGroup = new ToggleGroup();
        incomeRadio.setToggleGroup(typeGroup);
        expenseRadio.setToggleGroup(typeGroup);

        // Mặc định là thu nhập
        if (recurring != null && "income".equals(recurring.getType())) {
            incomeRadio.setSelected(true);
        } else if (recurring == null) {
            incomeRadio.setSelected(true);
        } else {
            expenseRadio.setSelected(true);
        }

        HBox typeBox = new HBox(20, incomeRadio, expenseRadio);
        typeBox.setStyle("-fx-padding: 5;");

        // Category selection
        Label categoryLabel = new Label("Danh mục: *");
        categoryLabel.setStyle("-fx-font-weight: bold;");

        ComboBox<Category> categoryCombo = new ComboBox<>();
        categoryCombo.setPromptText("Chọn danh mục");
        categoryCombo.setStyle("-fx-pref-height: 40; -fx-font-size: 14px;");
        categoryCombo.setMaxWidth(Double.MAX_VALUE);

        // Load categories khi thay đổi type
        Runnable loadCategories = () -> {
            String type = incomeRadio.isSelected() ? "income" : "expense";
            List<Category> categories = categoryService.getActiveCategoriesByType(type);
            categoryCombo.getItems().setAll(categories);

            if (recurring != null) {
                Category selectedCategory = categoryService.getCategoryById(recurring.getCategoryId());
                if (selectedCategory != null && selectedCategory.getType().equals(type)) {
                    categoryCombo.setValue(selectedCategory);
                }
            } else if (!categories.isEmpty()) {
                if (type.equals("income")) {
                    Category luongCategory = categories.stream()
                            .filter(cat -> "Lương".equalsIgnoreCase(cat.getCategoryName()))
                            .findFirst()
                            .orElse(categories.get(0));
                    categoryCombo.setValue(luongCategory);
                } else {
                    categoryCombo.setValue(categories.get(0));
                }
            }
        };

        incomeRadio.setOnAction(e -> loadCategories.run());
        expenseRadio.setOnAction(e -> loadCategories.run());
        loadCategories.run();

        // Amount field
        Label amountLabel = new Label("Số tiền: *");
        amountLabel.setStyle("-fx-font-weight: bold;");

        TextField amountField = new TextField();
        amountField.setPromptText("Nhập số tiền...");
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

        if (recurring != null) {
            amountField.setText(amountFormatter.format((long) recurring.getAmount()));
        }

        // ⭐ THÊM: Start Date Picker
        Label startDateLabel = new Label("Ngày bắt đầu: *");
        startDateLabel.setStyle("-fx-font-weight: bold;");

        DatePicker startDatePicker = new DatePicker();
        startDatePicker.setPromptText("Chọn ngày bắt đầu");
        startDatePicker.setStyle("-fx-pref-height: 40; -fx-font-size: 14px;");
        startDatePicker.setMaxWidth(Double.MAX_VALUE);

        // Set giá trị mặc định
        if (recurring != null && recurring.getStartDate() != null) {
            startDatePicker.setValue(recurring.getStartDate());
        } else {
            startDatePicker.setValue(LocalDate.now()); // Mặc định là hôm nay
        }

        // Frequency selection
        Label frequencyLabel = new Label("Tần suất lặp lại: *");
        frequencyLabel.setStyle("-fx-font-weight: bold;");

        ComboBox<String> frequencyCombo = new ComboBox<>();
        frequencyCombo.getItems().addAll("Hàng ngày", "Hàng tuần", "Hàng tháng", "Hàng năm");
        frequencyCombo.setPromptText("Chọn tần suất");
        frequencyCombo.setStyle("-fx-pref-height: 40; -fx-font-size: 14px;");
        frequencyCombo.setMaxWidth(Double.MAX_VALUE);

        if (recurring != null) {
            frequencyCombo.setValue(recurring.getFrequencyDisplay());
        } else {
            frequencyCombo.setValue("Hàng tháng");
        }

        // Note field
        Label noteLabel = new Label("Ghi chú:");
        noteLabel.setStyle("-fx-font-weight: bold;");

        TextArea noteArea = new TextArea(recurring != null ? recurring.getNote() : "");
        noteArea.setPromptText("Nhập ghi chú (tùy chọn)...");
        noteArea.setWrapText(true);
        noteArea.setPrefRowCount(3);
        noteArea.setStyle("-fx-font-size: 14px;");

        // Buttons
        HBox buttonBox = new HBox(10);
        buttonBox.setAlignment(Pos.CENTER_RIGHT);
        buttonBox.setPadding(new Insets(10, 0, 0, 0));

        Button cancelBtn = new Button("Hủy");
        cancelBtn.setStyle("-fx-background-color: #E5E7EB; -fx-text-fill: #374151; " +
                "-fx-font-weight: bold; -fx-padding: 10 25; -fx-background-radius: 5; -fx-cursor: hand;");
        cancelBtn.setOnAction(e -> dialog.close());

        Button saveBtn = new Button("Lưu");
        saveBtn.setStyle("-fx-background-color: #3B82F6; -fx-text-fill: white; " +
                "-fx-font-weight: bold; -fx-padding: 10 25; -fx-background-radius: 5; -fx-cursor: hand;");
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
            double amount = 0;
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

            if (frequencyCombo.getValue() == null) {
                AlertUtil.showWarning("Vui lòng chọn tần suất");
                return;
            }

            // ⭐ VALIDATE: Ngày bắt đầu
            if (startDatePicker.getValue() == null) {
                AlertUtil.showWarning("Vui lòng chọn ngày bắt đầu");
                return;
            }

            // Collect data
            String type = incomeRadio.isSelected() ? "income" : "expense";
            Category category = categoryCombo.getValue();
            LocalDate startDate = startDatePicker.getValue();
            String frequency = switch (frequencyCombo.getValue()) {
                case "Hàng ngày" -> "daily";
                case "Hàng tuần" -> "weekly";
                case "Hàng năm" -> "yearly";
                default -> "monthly";
            };
            String note = noteArea.getText().trim();

            // Save
            RecurringTransactionService.ServiceResult result;

            if (recurring != null) {
                // Edit mode
                recurring.setType(type);
                recurring.setCategoryId(category.getCategoryId());
                recurring.setAmount(amount);
                recurring.setStartDate(startDate);
                recurring.setNextOccurrence(startDate); // Cập nhật next occurrence
                recurring.setFrequency(frequency);
                recurring.setNote(note);
                result = recurringService.updateRecurringTransaction(recurring);
            } else {
                // Add mode
                RecurringTransaction newRecurring = new RecurringTransaction();
                newRecurring.setType(type);
                newRecurring.setCategoryId(category.getCategoryId());
                newRecurring.setAmount(amount);
                newRecurring.setStartDate(startDate);
                newRecurring.setNextOccurrence(startDate);
                newRecurring.setFrequency(frequency);
                newRecurring.setNote(note);
                result = recurringService.addRecurringTransaction(newRecurring);
            }

            if (result.isSuccess()) {
                // THÊM AUDIT LOG
                com.smartbudget.service.AuditLogService auditLogService = new com.smartbudget.service.AuditLogService();

                if (recurring != null) {
                    auditLogService.logAction(
                            "UPDATE_RECURRING",
                            "RecurringTransaction",
                            recurring.getRecurringId(),
                            "Old: " + recurring.getAmount(),
                            "New: " + amount
                    );
                } else {
                    Integer recurringId = result.getData();
                    if (recurringId != null) {
                        auditLogService.logAction(
                                "CREATE_RECURRING",
                                "RecurringTransaction",
                                recurringId,
                                "",
                                type + ": " + ValidationUtil.formatAmount(amount) + " ₫ - " + frequencyCombo.getValue()
                        );
                    }
                }
                AlertUtil.showSuccess(result.getMessage());
                loadRecurringTransactions();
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
                typeLabel, typeBox,
                categoryLabel, categoryCombo,
                amountLabel, amountField,
                startDateLabel, startDatePicker,  // ⭐ THÊM: Start Date
                frequencyLabel, frequencyCombo,
                noteLabel, noteArea,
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