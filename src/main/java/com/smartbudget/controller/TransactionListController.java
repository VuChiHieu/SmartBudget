package com.smartbudget.controller;

import com.smartbudget.model.Transaction;
import com.smartbudget.service.TransactionService;
import com.smartbudget.util.AlertUtil;
import com.smartbudget.util.DateUtil;
import com.smartbudget.util.ValidationUtil;
import javafx.beans.property.SimpleStringProperty;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.stage.Stage;

import java.time.LocalDate;
import java.time.Month;
import java.time.format.TextStyle;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

public class TransactionListController {

    @FXML private ComboBox<String> monthComboBox;
    @FXML private ComboBox<Integer> yearComboBox;
    @FXML private ComboBox<String> typeComboBox;
    @FXML private TextField searchField;
    @FXML private Button filterButton;
    @FXML private Button resetButton;
    @FXML private Button addTransactionButton;

    @FXML private Label totalIncomeLabel;
    @FXML private Label totalExpenseLabel;
    @FXML private Label balanceLabel;
    @FXML private Label countLabel;

    @FXML private TableView<Transaction> transactionTable;
    @FXML private TableColumn<Transaction, String> dateColumn;
    @FXML private TableColumn<Transaction, String> typeColumn;
    @FXML private TableColumn<Transaction, String> categoryColumn;
    @FXML private TableColumn<Transaction, String> amountColumn;
    @FXML private TableColumn<Transaction, String> noteColumn;
    @FXML private TableColumn<Transaction, Void> actionColumn;

    @FXML private Button closeButton;

    private final TransactionService transactionService;
    private List<Transaction> allTransactions; // Cache tất cả transactions
    private List<Transaction> filteredTransactions; // Transactions sau khi filter

    public TransactionListController() {
        this.transactionService = new TransactionService();
    }

    @FXML
    public void initialize() {
        System.out.println("✅ TransactionListController initialized");

        setupFilters();
        setupTable();
        loadAllTransactions();
    }

    /**
     * Setup các bộ lọc
     */
    private void setupFilters() {
        // Month filter
        monthComboBox.getItems().addAll(
                "Tất cả",
                "Tháng 1", "Tháng 2", "Tháng 3", "Tháng 4",
                "Tháng 5", "Tháng 6", "Tháng 7", "Tháng 8",
                "Tháng 9", "Tháng 10", "Tháng 11", "Tháng 12"
        );
        monthComboBox.setValue("Tất cả");

        // Year filter
        int currentYear = LocalDate.now().getYear();
        for (int year = currentYear; year >= currentYear - 5; year--) {
            yearComboBox.getItems().add(year);
        }
        yearComboBox.setValue(currentYear);

        // Type filter
        typeComboBox.getItems().addAll("Tất cả", "Thu nhập", "Chi tiêu");
        typeComboBox.setValue("Tất cả");

        // Auto-filter khi thay đổi
        monthComboBox.setOnAction(e -> handleFilter());
        yearComboBox.setOnAction(e -> handleFilter());
        typeComboBox.setOnAction(e -> handleFilter());
        searchField.textProperty().addListener((obs, old, newVal) -> handleFilter());
    }

    /**
     * Setup bảng giao dịch
     */
    private void setupTable() {
        // Date column
        dateColumn.setCellValueFactory(cellData -> {
            LocalDate date = cellData.getValue().getTransactionDate();
            return new SimpleStringProperty(DateUtil.formatDate(date));
        });

        // Type column
        typeColumn.setCellValueFactory(cellData -> {
            String type = cellData.getValue().getType();
            String display = "income".equals(type) ? "Thu" : "Chi";
            return new SimpleStringProperty(display);
        });

        // Category column
        categoryColumn.setCellValueFactory(cellData -> {
            Transaction t = cellData.getValue();
            String icon = t.getCategoryIcon() != null ? t.getCategoryIcon() : "📁";
            String name = t.getCategoryName() != null ? t.getCategoryName() : "N/A";
            return new SimpleStringProperty(icon + " " + name);
        });

        // Amount column
        amountColumn.setCellValueFactory(cellData -> {
            Transaction t = cellData.getValue();
            String formatted = ValidationUtil.formatAmount(t.getAmount()) + " ₫";
            return new SimpleStringProperty(formatted);
        });

        // Custom cell factory for amount color
        amountColumn.setCellFactory(column -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText(item);
                    Transaction transaction = getTableView().getItems().get(getIndex());
                    if ("income".equals(transaction.getType())) {
                        setStyle("-fx-text-fill: #10B981; -fx-font-weight: bold;");
                    } else {
                        setStyle("-fx-text-fill: #EF4444; -fx-font-weight: bold;");
                    }
                }
            }
        });

        // Note column
        noteColumn.setCellValueFactory(cellData -> {
            String note = cellData.getValue().getNote();
            return new SimpleStringProperty(note != null ? note : "");
        });

        // Action column
        actionColumn.setCellFactory(column -> new TableCell<>() {
            private final Button editButton = new Button("Sửa");
            private final Button deleteButton = new Button("Xóa");
            private final HBox buttonsBox = new HBox(5, editButton, deleteButton);

            {
                editButton.setStyle("-fx-background-color: #3B82F6; " +
                        "-fx-text-fill: white; " +
                        "-fx-cursor: hand; " +
                        "-fx-padding: 5 10; " +
                        "-fx-background-radius: 5;");

                deleteButton.setStyle("-fx-background-color: #EF4444; " +
                        "-fx-text-fill: white; " +
                        "-fx-cursor: hand; " +
                        "-fx-padding: 5 10; " +
                        "-fx-background-radius: 5;");

                editButton.setOnAction(event -> {
                    Transaction transaction = getTableView().getItems().get(getIndex());
                    handleEditTransaction(transaction);
                });

                deleteButton.setOnAction(event -> {
                    Transaction transaction = getTableView().getItems().get(getIndex());
                    handleDeleteTransaction(transaction);
                });
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) {
                    setGraphic(null);
                } else {
                    setGraphic(buttonsBox);
                }
            }
        });
    }

    /**
     * Load tất cả transactions
     */
    private void loadAllTransactions() {
        allTransactions = transactionService.getAllTransactions();
        handleFilter(); // Apply default filter
    }

    /**
     * Xử lý lọc dữ liệu
     */
    @FXML
    private void handleFilter() {
        if (allTransactions == null) {
            return;
        }

        filteredTransactions = allTransactions.stream()
                .filter(this::matchesFilters)
                .collect(Collectors.toList());

        // Update table
        transactionTable.getItems().setAll(filteredTransactions);

        // Update summary
        updateSummary();
    }

    /**
     * Kiểm tra transaction có match với filters không
     */
    private boolean matchesFilters(Transaction transaction) {
        // Month filter
        String selectedMonth = monthComboBox.getValue();
        if (selectedMonth != null && !selectedMonth.equals("Tất cả")) {
            int monthIndex = monthComboBox.getItems().indexOf(selectedMonth);
            if (transaction.getTransactionDate().getMonthValue() != monthIndex) {
                return false;
            }
        }

        // Year filter
        Integer selectedYear = yearComboBox.getValue();
        if (selectedYear != null) {
            if (transaction.getTransactionDate().getYear() != selectedYear) {
                return false;
            }
        }

        // Type filter
        String selectedType = typeComboBox.getValue();
        if (selectedType != null && !selectedType.equals("Tất cả")) {
            String type = selectedType.equals("Thu nhập") ? "income" : "expense";
            if (!transaction.getType().equals(type)) {
                return false;
            }
        }

        // Search filter
        String searchText = searchField.getText();
        if (searchText != null && !searchText.trim().isEmpty()) {
            String searchLower = searchText.toLowerCase();
            boolean matchNote = transaction.getNote() != null &&
                    transaction.getNote().toLowerCase().contains(searchLower);
            boolean matchCategory = transaction.getCategoryName() != null &&
                    transaction.getCategoryName().toLowerCase().contains(searchLower);

            if (!matchNote && !matchCategory) {
                return false;
            }
        }

        return true;
    }

    /**
     * Update summary statistics
     */
    private void updateSummary() {
        if (filteredTransactions == null) {
            return;
        }

        double totalIncome = filteredTransactions.stream()
                .filter(t -> "income".equals(t.getType()))
                .mapToDouble(Transaction::getAmount)
                .sum();

        double totalExpense = filteredTransactions.stream()
                .filter(t -> "expense".equals(t.getType()))
                .mapToDouble(Transaction::getAmount)
                .sum();

        double balance = totalIncome - totalExpense;

        // Update labels
        totalIncomeLabel.setText(ValidationUtil.formatAmount(totalIncome) + " ₫");
        totalExpenseLabel.setText(ValidationUtil.formatAmount(totalExpense) + " ₫");
        balanceLabel.setText(ValidationUtil.formatAmount(balance) + " ₫");

        // Change balance color
        if (balance >= 0) {
            balanceLabel.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #10B981;");
        } else {
            balanceLabel.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #EF4444;");
        }

        // Update count
        countLabel.setText("Tổng: " + filteredTransactions.size() + " giao dịch");
    }

    /**
     * Reset filters về mặc định
     */
    @FXML
    private void handleResetFilter() {
        monthComboBox.setValue("Tất cả");
        yearComboBox.setValue(LocalDate.now().getYear());
        typeComboBox.setValue("Tất cả");
        searchField.clear();
        handleFilter();
    }

    /**
     * Thêm giao dịch mới
     */
    @FXML
    private void handleAddTransaction() {
        openTransactionDialog("expense", null);
    }

    /**
     * Sửa transaction
     */
    private void handleEditTransaction(Transaction transaction) {
        openTransactionDialog(null, transaction);
    }

    /**
     * Xóa transaction
     */
    private void handleDeleteTransaction(Transaction transaction) {
        boolean confirmed = AlertUtil.showConfirmation(
                "Xác nhận xóa",
                "Bạn có chắc chắn muốn xóa giao dịch này?\n\n" +
                        "Danh mục: " + transaction.getCategoryName() + "\n" +
                        "Số tiền: " + ValidationUtil.formatAmount(transaction.getAmount()) + " ₫\n" +
                        "Ghi chú: " + (transaction.getNote() != null ? transaction.getNote() : "")
        );

        if (confirmed) {
            TransactionService.ServiceResult result =
                    transactionService.deleteTransaction(transaction.getTransactionId());

            if (result.isSuccess()) {
                com.smartbudget.service.AuditLogService auditLogService = new com.smartbudget.service.AuditLogService();
                auditLogService.logDeleteTransaction(
                        transaction.getTransactionId(),
                        "Deleted: " + transaction.getCategoryName() + " - " +
                                ValidationUtil.formatAmount(transaction.getAmount()) + " ₫"
                );

                AlertUtil.showSuccess(result.getMessage());
                loadAllTransactions(); // Reload
            } else {
                AlertUtil.showError("Lỗi", result.getMessage());
            }
        }
    }

    /**
     * Mở dialog thêm/sửa transaction
     */
    private void openTransactionDialog(String type, Transaction transaction) {
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/com/smartbudget/view/transaction-form-dialog.fxml")
            );
            javafx.scene.Parent root = loader.load();

            TransactionFormController controller = loader.getController();

            if (transaction != null) {
                controller.setEditMode(transaction);
            } else if ("income".equals(type)) {
                controller.setIncomeMode();
            } else {
                controller.setExpenseMode();
            }

            controller.setOnSaveCallback(this::loadAllTransactions);

            Stage dialog = new Stage();
            dialog.initModality(javafx.stage.Modality.APPLICATION_MODAL);
            dialog.initOwner(addTransactionButton.getScene().getWindow());
            dialog.setTitle(transaction != null ? "Sửa giao dịch" : "Thêm giao dịch");
            dialog.setScene(new javafx.scene.Scene(root));
            dialog.setResizable(false);

            dialog.show();

        } catch (java.io.IOException e) {
            System.err.println("❌ Error opening transaction dialog: " + e.getMessage());
            e.printStackTrace();
            AlertUtil.showError("Không thể mở form giao dịch");
        }
    }

    /**
     * Đóng cửa sổ
     */
    @FXML
    private void handleClose() {
        Stage stage = (Stage) closeButton.getScene().getWindow();
        stage.close();
    }
}