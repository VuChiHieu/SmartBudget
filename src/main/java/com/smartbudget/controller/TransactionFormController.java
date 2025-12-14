package com.smartbudget.controller;

import com.smartbudget.model.Category;
import com.smartbudget.model.Transaction;
import com.smartbudget.service.CategoryService;
import com.smartbudget.service.TransactionService;
import com.smartbudget.util.AlertUtil;
import com.smartbudget.util.ValidationUtil;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.stage.Stage;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

/**
 * Controller cho Dialog thêm/sửa giao dịch
 */
public class TransactionFormController {

    @FXML private RadioButton incomeRadioButton;
    @FXML private RadioButton expenseRadioButton;
    @FXML private ToggleGroup typeToggleGroup;

    @FXML private TextField amountField;
    @FXML private ComboBox<Category> categoryComboBox;
    @FXML private DatePicker datePicker;
    @FXML private TextArea noteTextArea;

    @FXML private Button cancelButton;
    @FXML private Button saveButton;
    @FXML private Label titleLabel;

    private final TransactionService transactionService;
    private final CategoryService categoryService;

    private Transaction editingTransaction; // null = add mode, not null = edit mode
    private Runnable onSaveCallback; // Callback để refresh Dashboard

    // ✅ Formatter để hiển thị số tiền có dấu phân cách
    private final DecimalFormat amountFormatter;
    private boolean isFormatting = false; // Flag để tránh infinite loop

    public TransactionFormController() {
        this.transactionService = new TransactionService();
        this.categoryService = new CategoryService();

        // Setup formatter: 1000 -> 1,000
        DecimalFormatSymbols symbols = new DecimalFormatSymbols(Locale.getDefault());
        symbols.setGroupingSeparator(','); // Hoặc '.' nếu bạn muốn 1.000
        this.amountFormatter = new DecimalFormat("#,###", symbols);
    }

    @FXML
    public void initialize() {
        // Setup ToggleGroup listener
        typeToggleGroup.selectedToggleProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null) {
                loadCategories();
            }
        });

        // Default: income (thu nhập) để mặc định là "Lương"
        incomeRadioButton.setSelected(true);

        // Set default date = today
        if (datePicker.getValue() == null) {
            datePicker.setValue(LocalDate.now());
        }

        // Load categories lần đầu
        loadCategories();

        // ✅ FORMAT SỐ TIỀN KHI NHẬP (Fix lỗi Backspace)
        amountField.textProperty().addListener((observable, oldValue, newValue) -> {
            if (isFormatting) {
                return; // Đang format, không xử lý nữa
            }

            if (newValue == null || newValue.isEmpty()) {
                return;
            }

            // Chỉ cho phép nhập số và dấu phân cách
            String cleanValue = newValue.replaceAll("[^\\d]", "");

            if (cleanValue.isEmpty()) {
                isFormatting = true;
                amountField.setText("");
                isFormatting = false;
                return;
            }

            try {
                long amount = Long.parseLong(cleanValue);
                String formatted = amountFormatter.format(amount);

                if (!newValue.equals(formatted)) {
                    isFormatting = true;

                    // Lưu vị trí con trỏ hiện tại
                    int caretPos = amountField.getCaretPosition();

                    // Tính toán vị trí con trỏ mới dựa trên độ dài text
                    int lengthDiff = formatted.length() - newValue.length();
                    int newCaretPos = Math.min(Math.max(0, caretPos + lengthDiff), formatted.length());

                    amountField.setText(formatted);

                    // Set vị trí con trỏ an toàn
                    javafx.application.Platform.runLater(() -> {
                        try {
                            amountField.positionCaret(newCaretPos);
                        } catch (Exception e) {
                            // Nếu lỗi thì đưa về cuối
                            amountField.positionCaret(formatted.length());
                        }
                    });

                    isFormatting = false;
                }
            } catch (NumberFormatException e) {
                isFormatting = true;
                amountField.setText(oldValue != null ? oldValue : "");
                isFormatting = false;
            }
        });

        System.out.println("✅ TransactionFormController initialized");
    }


    /**
     * Load categories theo type đã chọn
     */
    private void loadCategories() {
        String type = incomeRadioButton.isSelected() ? "income" : "expense";
        List<Category> categories = categoryService.getActiveCategoriesByType(type);

        categoryComboBox.getItems().setAll(categories);

        if (!categories.isEmpty()) {
            if (type.equals("income")) {
                // 🔹 THU NHẬP → ưu tiên "Lương"
                Category luongCategory = categories.stream()
                        .filter(cat -> "Lương".equalsIgnoreCase(cat.getCategoryName()))
                        .findFirst()
                        .orElse(categories.get(0));

                categoryComboBox.setValue(luongCategory);

            } else {
                // 🔹 CHI TIÊU → ưu tiên "Ăn uống"
                Category anUongCategory = categories.stream()
                        .filter(cat -> "Ăn uống".equalsIgnoreCase(cat.getCategoryName()))
                        .findFirst()
                        .orElse(categories.get(0));

                categoryComboBox.setValue(anUongCategory);
            }
        }
    }

    /**
     * Set mode thêm thu nhập
     */
    public void setIncomeMode() {
        incomeRadioButton.setSelected(true);
        titleLabel.setText("➕ THÊM THU NHẬP");
        loadCategories();
    }

    /**
     * Set mode thêm chi tiêu
     */
    public void setExpenseMode() {
        expenseRadioButton.setSelected(true);
        titleLabel.setText("➕ THÊM CHI TIÊU");
        loadCategories();
    }

    /**
     * Set mode sửa giao dịch
     * @param transaction Transaction cần sửa
     */
    public void setEditMode(Transaction transaction) {
        this.editingTransaction = transaction;
        titleLabel.setText("✏️ SỬA GIAO DỊCH");

        // Load dữ liệu vào form
        if ("income".equals(transaction.getType())) {
            incomeRadioButton.setSelected(true);
        } else {
            expenseRadioButton.setSelected(true);
        }

        // ✅ Format số tiền khi load
        amountField.setText(amountFormatter.format((long) transaction.getAmount()));
        datePicker.setValue(transaction.getTransactionDate());
        noteTextArea.setText(transaction.getNote());

        // Load categories và select đúng category
        loadCategories();
        Category selectedCategory = categoryService.getCategoryById(transaction.getCategoryId());
        if (selectedCategory != null) {
            categoryComboBox.setValue(selectedCategory);
        }
    }

    /**
     * Set callback để refresh Dashboard sau khi save
     */
    public void setOnSaveCallback(Runnable callback) {
        this.onSaveCallback = callback;
    }

    /**
     * Xử lý nút Lưu
     */
    @FXML
    private void handleSave() {
        // Validate inputs
        if (!validateInputs()) {
            return;
        }

        // Collect data - ✅ XOÁ DẤU PHÂN CÁCH TRƯỚC KHI LƯU
        String type = incomeRadioButton.isSelected() ? "income" : "expense";
        String cleanAmount = amountField.getText().replaceAll("[^\\d]", "");
        double amount = Double.parseDouble(cleanAmount);
        Category selectedCategory = categoryComboBox.getValue();
        LocalDate date = datePicker.getValue();
        String note = noteTextArea.getText().trim();

        TransactionService.ServiceResult result;

        if (editingTransaction == null) {
            // ADD MODE
            Transaction newTransaction = new Transaction();
            newTransaction.setType(type);
            newTransaction.setAmount(amount);
            newTransaction.setCategoryId(selectedCategory.getCategoryId());
            newTransaction.setTransactionDate(date);
            newTransaction.setNote(note);

            result = transactionService.addTransaction(newTransaction);

        } else {
            // EDIT MODE
            editingTransaction.setType(type);
            editingTransaction.setAmount(amount);
            editingTransaction.setCategoryId(selectedCategory.getCategoryId());
            editingTransaction.setTransactionDate(date);
            editingTransaction.setNote(note);

            result = transactionService.updateTransaction(editingTransaction);
        }

        // Handle result
        if (result.isSuccess()) {
            com.smartbudget.service.AuditLogService auditLogService = new com.smartbudget.service.AuditLogService();

            if (editingTransaction == null) {
                // Add mode - log create
                auditLogService.logCreateTransaction(
                        result.getData(),
                        type,
                        amount
                );
            } else {
                // Edit mode - log update
                auditLogService.logUpdateTransaction(
                        editingTransaction.getTransactionId(),
                        "Old: " + editingTransaction.getAmount(),
                        "New: " + amount
                );
            }

            AlertUtil.showSuccess(result.getMessage());

            // Call callback to refresh Dashboard
            if (onSaveCallback != null) {
                onSaveCallback.run();
            }

            // Close dialog
            closeDialog();

        } else {
            AlertUtil.showError("Lỗi", result.getMessage());
        }
    }

    /**
     * Validate các input
     */
    private boolean validateInputs() {
        // Validate amount
        if (amountField.getText().trim().isEmpty()) {
            AlertUtil.showWarning("Vui lòng nhập số tiền");
            amountField.requestFocus();
            return false;
        }

        // ✅ XOÁ DẤU PHÂN CÁCH TRƯỚC KHI VALIDATE
        String cleanAmount = amountField.getText().replaceAll("[^\\d]", "");
        double amount = 0;
        try {
            amount = Double.parseDouble(cleanAmount);
        } catch (NumberFormatException e) {
            AlertUtil.showWarning("Số tiền không hợp lệ");
            amountField.requestFocus();
            return false;
        }

        if (amount <= 0) {
            AlertUtil.showWarning("Số tiền phải lớn hơn 0");
            amountField.requestFocus();
            return false;
        }

        // Validate category
        if (categoryComboBox.getValue() == null) {
            AlertUtil.showWarning("Vui lòng chọn danh mục");
            categoryComboBox.requestFocus();
            return false;
        }

        // Validate date
        if (datePicker.getValue() == null) {
            AlertUtil.showWarning("Vui lòng chọn ngày");
            datePicker.requestFocus();
            return false;
        }

        // Validate note (optional, but check length)
        if (!ValidationUtil.isValidNote(noteTextArea.getText())) {
            AlertUtil.showWarning("Ghi chú không được quá 500 ký tự");
            noteTextArea.requestFocus();
            return false;
        }

        return true;
    }

    /**
     * Xử lý nút Hủy
     */
    @FXML
    private void handleCancel() {
        closeDialog();
    }

    /**
     * Đóng dialog
     */
    private void closeDialog() {
        Stage stage = (Stage) cancelButton.getScene().getWindow();
        stage.close();
    }
}