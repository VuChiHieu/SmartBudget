package com.smartbudget.controller;

import com.smartbudget.model.Transaction;
import com.smartbudget.model.User;
import com.smartbudget.service.TransactionService;
import com.smartbudget.service.NotificationService;
import com.smartbudget.service.AutoBackupService;
import com.smartbudget.util.AlertUtil;
import com.smartbudget.util.DateUtil;
import com.smartbudget.util.SessionManager;
import com.smartbudget.util.ValidationUtil;
import javafx.beans.property.SimpleStringProperty;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import com.smartbudget.controller.TransactionFormController;
import java.time.LocalDate;
import java.util.List;

/**
 * Controller cho màn hình Dashboard
 */
public class DashboardController {

    // Header
    @FXML private Label userNameLabel;
    @FXML private Label lastLoginLabel;
    @FXML private Button notificationButton;
    @FXML private Button logoutButton;

    // Summary Cards
    @FXML private Label incomeLabel;
    @FXML private Label expenseLabel;
    @FXML private Label balanceLabel;

    // Quick Actions
    @FXML private Button addIncomeButton;
    @FXML private Button addExpenseButton;

    // Recent Transactions Table
    @FXML private TableView<Transaction> recentTransactionsTable;
    @FXML private TableColumn<Transaction, String> dateColumn;
    @FXML private TableColumn<Transaction, String> typeColumn;
    @FXML private TableColumn<Transaction, String> categoryColumn;
    @FXML private TableColumn<Transaction, String> amountColumn;
    @FXML private TableColumn<Transaction, String> noteColumn;
    @FXML private TableColumn<Transaction, Void> actionColumn;

    // Navigation
    @FXML private Button dashboardNavButton;
    @FXML private Button categoriesNavButton;
    @FXML private Button statisticsNavButton;
    @FXML private Button settingsNavButton;
    @FXML private Button viewAllButton;
    @FXML private Button recurringNavButton;
    @FXML private Button budgetNavButton;

    private final NotificationService notificationService = new NotificationService();

    private final TransactionService transactionService;

    public DashboardController() {
        this.transactionService = new TransactionService();
    }

    @FXML
    public void initialize() {
        System.out.println("✅ DashboardController initialized");

        // Load user info
        loadUserInfo();

        // Setup table columns
        setupTableColumns();

        // Load data
        loadDashboardData();

        // Update notification badge
        updateNotificationBadge();
    }

    /**
     * Load thông tin user lên header
     */
    private void loadUserInfo() {
        User currentUser = SessionManager.getInstance().getCurrentUser();
        if (currentUser != null) {
            // Set username
            String displayName = currentUser.getFullName() != null && !currentUser.getFullName().isEmpty()
                    ? currentUser.getFullName()
                    : currentUser.getUsername();
            userNameLabel.setText(displayName);

            // Set last login
            if (currentUser.getLastLogin() != null) {
                lastLoginLabel.setText("Last login: " +
                        DateUtil.formatRelativeDateTime(currentUser.getLastLogin()));
            }
        }
    }

    /**
     * Setup các cột của TableView
     */
    private void setupTableColumns() {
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

        // Category column with icon
        categoryColumn.setCellValueFactory(cellData -> {
            Transaction t = cellData.getValue();
            String icon = t.getCategoryIcon() != null ? t.getCategoryIcon() : "📁";
            String name = t.getCategoryName() != null ? t.getCategoryName() : "N/A";
            return new SimpleStringProperty(icon + " " + name);
        });

        // Amount column with color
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

        // Action column (Edit/Delete buttons)
        actionColumn.setCellFactory(column -> new TableCell<>() {
            private final Button editButton = new Button("Sửa");
            private final Button deleteButton = new Button("Xóa");
            private final HBox buttonsBox = new HBox(5, editButton, deleteButton);

            {
                editButton.setStyle("-fx-background-color: #3B82F6; " +
                        "-fx-text-fill: white; " +
                        "-fx-cursor: hand; " +
                        "-fx-padding: 5 10;");

                deleteButton.setStyle("-fx-background-color: #EF4444; " +
                        "-fx-text-fill: white; " +
                        "-fx-cursor: hand; " +
                        "-fx-padding: 5 10;");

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
     * Load tất cả dữ liệu dashboard
     */
    private void loadDashboardData() {
        loadSummaryCards();
        loadRecentTransactions();
        updateNotificationBadge();
    }

    /**
     * Load dữ liệu cho 3 cards tổng quan
     */
    private void loadSummaryCards() {
        TransactionService.MonthlyStats stats = transactionService.getCurrentMonthStats();

        // Format numbers
        incomeLabel.setText(ValidationUtil.formatAmount(stats.getIncome()) + " ₫");
        expenseLabel.setText(ValidationUtil.formatAmount(stats.getExpense()) + " ₫");
        balanceLabel.setText(ValidationUtil.formatAmount(stats.getBalance()) + " ₫");

        // Change balance color based on positive/negative
        if (stats.getBalance() >= 0) {
            balanceLabel.setStyle("-fx-font-size: 24px; -fx-font-weight: bold; -fx-text-fill: #10B981;");
        } else {
            balanceLabel.setStyle("-fx-font-size: 24px; -fx-font-weight: bold; -fx-text-fill: #EF4444;");
        }
    }

    /**
     * Load 10 giao dịch gần nhất
     */
    private void loadRecentTransactions() {
        List<Transaction> transactions = transactionService.getRecentTransactions(10);
        recentTransactionsTable.getItems().setAll(transactions);
    }

    /**
     * Xử lý xóa transaction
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
                loadDashboardData(); // Reload data
            } else {
                AlertUtil.showError("Lỗi", result.getMessage());
            }
        }
    }

    /**
     * Xử lý xem tất cả transactions
     */
    @FXML
    private void handleViewAllTransactions() {
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/com/smartbudget/view/transaction-list.fxml")
            );
            javafx.scene.Parent root = loader.load();

            // Create dialog
            javafx.stage.Stage dialog = new javafx.stage.Stage();
            dialog.initModality(javafx.stage.Modality.APPLICATION_MODAL);
            dialog.initOwner(viewAllButton.getScene().getWindow());
            dialog.setTitle("Tất cả giao dịch");
            dialog.setScene(new javafx.scene.Scene(root));
            dialog.setResizable(false);

            dialog.showAndWait();

            // Refresh dashboard after closing
            loadDashboardData();

        } catch (java.io.IOException e) {
            System.err.println("❌ Error opening transaction list: " + e.getMessage());
            e.printStackTrace();
            AlertUtil.showError("Không thể mở danh sách giao dịch");
        }
    }

    /**
     * Xử lý quản lý danh mục
     */
    @FXML
    private void handleManageCategories() {
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/com/smartbudget/view/category-manager.fxml")
            );
            javafx.scene.Parent root = loader.load();

            // Create dialog
            javafx.stage.Stage dialog = new javafx.stage.Stage();
            dialog.initModality(javafx.stage.Modality.APPLICATION_MODAL);
            dialog.initOwner(categoriesNavButton.getScene().getWindow());
            dialog.setTitle("Quản lý danh mục");
            dialog.setScene(new javafx.scene.Scene(root));
            dialog.setResizable(false);

            dialog.showAndWait();

            // Refresh dashboard after closing
            loadDashboardData();

        } catch (java.io.IOException e) {
            System.err.println("❌ Error opening category manager: " + e.getMessage());
            e.printStackTrace();
            AlertUtil.showError("Không thể mở Quản lý danh mục");
        }
    }

    /**
     * Xử lý đăng xuất
     */
    @FXML
    private void handleLogout() {
        boolean confirmed = AlertUtil.showConfirmation(
                "Xác nhận đăng xuất",
                "Bạn có chắc chắn muốn đăng xuất?"
        );

        if (confirmed) {
            try {
                System.out.println("👋 [LOGOUT] Starting logout process...");

                // ⭐ DỪNG AUTO BACKUP TRƯỚC KHI LOGOUT
                System.out.println("🛑 [LOGOUT] Stopping auto backup service...");
                AutoBackupService autoBackupService = new AutoBackupService();
                autoBackupService.stopAutoBackup();
                System.out.println("✅ [LOGOUT] Auto backup service stopped");

                // Logout session
                SessionManager.getInstance().logout();
                System.out.println("✅ [LOGOUT] Session cleared");

                // Navigate back to login
                javafx.fxml.FXMLLoader loader = new javafx.fxml.FXMLLoader(
                        getClass().getResource("/com/smartbudget/view/login.fxml")
                );
                javafx.scene.Parent root = loader.load();

                javafx.stage.Stage stage = (javafx.stage.Stage) logoutButton.getScene().getWindow();
                javafx.scene.Scene scene = new javafx.scene.Scene(root);
                stage.setScene(scene);
                stage.setTitle("Đăng nhập - SmartBudget");
                stage.centerOnScreen();

                System.out.println("✅ [LOGOUT] Logged out successfully, navigated to login");

            } catch (java.io.IOException e) {
                System.err.println("❌ [LOGOUT] Error loading login view: " + e.getMessage());
                e.printStackTrace();
                AlertUtil.showError("Không thể đăng xuất");
            }
        } else {
            System.out.println("ℹ [LOGOUT] Logout cancelled by user");
        }
    }

    /**
     * Xử lý thêm thu nhập
     */
    @FXML
    private void handleAddIncome() {
        openTransactionDialog("income", null);
    }

    /**
     * Xử lý thêm chi tiêu
     */
    @FXML
    private void handleAddExpense() {
        openTransactionDialog("expense", null);
    }

    /**
     * Xử lý sửa transaction
     */
    private void handleEditTransaction(Transaction transaction) {
        openTransactionDialog(null, transaction);
    }

    /**
     * Mở dialog thêm/sửa transaction
     * @param type "income" hoặc "expense" (null nếu edit mode)
     * @param transaction Transaction cần sửa (null nếu add mode)
     */
    private void openTransactionDialog(String type, Transaction transaction) {
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/com/smartbudget/view/transaction-form-dialog.fxml")
            );
            javafx.scene.Parent root = loader.load();

            // Get controller
            TransactionFormController controller = loader.getController();

            // Set mode
            if (transaction != null) {
                // Edit mode
                controller.setEditMode(transaction);
            } else if ("income".equals(type)) {
                // Add income mode
                controller.setIncomeMode();
            } else {
                // Add expense mode
                controller.setExpenseMode();
            }

            // Set callback to refresh dashboard
            controller.setOnSaveCallback(this::loadDashboardData);

            // Create dialog
            javafx.stage.Stage dialog = new javafx.stage.Stage();
            dialog.initModality(javafx.stage.Modality.APPLICATION_MODAL);
            dialog.initOwner(addIncomeButton.getScene().getWindow());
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
     * Xử lý quản lý giao dịch định kỳ
     */
    @FXML
    private void handleManageRecurring() {
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/com/smartbudget/view/recurring-manager.fxml")
            );
            javafx.scene.Parent root = loader.load();

            // Create dialog
            javafx.stage.Stage dialog = new javafx.stage.Stage();
            dialog.initModality(javafx.stage.Modality.APPLICATION_MODAL);
            dialog.initOwner(recurringNavButton.getScene().getWindow());
            dialog.setTitle("Quản lý giao dịch định kỳ");
            dialog.setScene(new javafx.scene.Scene(root));
            dialog.setResizable(false);

            dialog.showAndWait();

            // Refresh dashboard after closing
            loadDashboardData();

        } catch (java.io.IOException e) {
            System.err.println("❌ Error opening recurring manager: " + e.getMessage());
            e.printStackTrace();
            AlertUtil.showError("Không thể mở Quản lý giao dịch định kỳ");
        }

    }

    /**
     * Xử lý quản lý ngân sách
     */
    @FXML
    private void handleManageBudget() {
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/com/smartbudget/view/budget-manager.fxml")
            );
            javafx.scene.Parent root = loader.load();

            // Create dialog
            javafx.stage.Stage dialog = new javafx.stage.Stage();
            dialog.initModality(javafx.stage.Modality.APPLICATION_MODAL);
            dialog.initOwner(budgetNavButton.getScene().getWindow());
            dialog.setTitle("Quản lý ngân sách");
            dialog.setScene(new javafx.scene.Scene(root));
            dialog.setResizable(false);
            dialog.showAndWait();

            // Refresh dashboard after closing
            loadDashboardData();

        } catch (java.io.IOException e) {
            System.err.println("❌ Error opening budget manager: " + e.getMessage());
            e.printStackTrace();
            AlertUtil.showError("Không thể mở Quản lý ngân sách");
        }
    }

    /**
     * Xử lý mở thống kê
     */
    @FXML
    private void handleStatistics() {
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/com/smartbudget/view/statistics.fxml")
            );
            javafx.scene.Parent root = loader.load();

            // Create dialog
            javafx.stage.Stage dialog = new javafx.stage.Stage();
            dialog.initModality(javafx.stage.Modality.APPLICATION_MODAL);
            dialog.initOwner(statisticsNavButton.getScene().getWindow());
            dialog.setTitle("Thống kê & Phân tích");
            dialog.setScene(new javafx.scene.Scene(root));
            dialog.setResizable(true);

            dialog.show();

        } catch (java.io.IOException e) {
            System.err.println("❌ Error opening statistics: " + e.getMessage());
            e.printStackTrace();
            AlertUtil.showError("Không thể mở Thống kê");
        }
    }

    /**
     * Xử lý mở Cài đặt (tạm thời mở Report & Backup)
     * TODO: Phase 8 sẽ tạo Settings UI đầy đủ với link đến Report & Backup
     */

    /**
     * Mở màn hình Báo cáo & Sao lưu
     */
    private void openReportBackup() {
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/com/smartbudget/view/report-backup.fxml")
            );
            javafx.scene.Parent root = loader.load();

            // Create dialog
            javafx.stage.Stage dialog = new javafx.stage.Stage();
            dialog.initModality(javafx.stage.Modality.APPLICATION_MODAL);
            dialog.initOwner(settingsNavButton.getScene().getWindow());
            dialog.setTitle("Báo cáo & Sao lưu - SmartBudget");
            dialog.setScene(new javafx.scene.Scene(root));
            dialog.setResizable(true);
            dialog.setMinWidth(800);
            dialog.setMinHeight(650);

            dialog.showAndWait();

            // Refresh dashboard after closing
            loadDashboardData();

        } catch (java.io.IOException e) {
            System.err.println("❌ Error opening report & backup: " + e.getMessage());
            e.printStackTrace();
            AlertUtil.showError("Không thể mở Báo cáo & Sao lưu");
        }
    }

    /**
     * Xử lý mở Cài đặt
     */
    @FXML
    private void handleSettings() {
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/com/smartbudget/view/settings.fxml")
            );
            javafx.scene.Parent root = loader.load();

            // Create dialog
            javafx.stage.Stage dialog = new javafx.stage.Stage();
            dialog.initModality(javafx.stage.Modality.APPLICATION_MODAL);
            dialog.initOwner(settingsNavButton.getScene().getWindow());
            dialog.setTitle("Cài đặt - SmartBudget");
            dialog.setScene(new javafx.scene.Scene(root));
            dialog.setResizable(false);
            dialog.setMinWidth(650);
            dialog.setMinHeight(700);

            dialog.showAndWait();

            // Refresh dashboard after closing
            loadDashboardData();

        } catch (java.io.IOException e) {
            System.err.println("❌ Error opening settings: " + e.getMessage());
            e.printStackTrace();
            AlertUtil.showError("Không thể mở Cài đặt");
        }
    }

    /**
     * Cập nhật badge số lượng thông báo chưa đọc
     */
    private void updateNotificationBadge() {
        int unreadCount = notificationService.getUnreadCount();

        if (unreadCount > 0) {
            // Hiển thị badge số lượng trên button
            String badgeText = unreadCount > 99 ? "99+" : String.valueOf(unreadCount);
            notificationButton.setText("🔔 THÔNG BÁO (" + badgeText + ")");

            // Red background
            notificationButton.setStyle(
                    "-fx-background-color: #EF4444; " +
                            "-fx-text-fill: white; " +
                            "-fx-font-size: 12px; " +
                            "-fx-font-weight: bold; " +
                            "-fx-padding: 10 18; " +
                            "-fx-background-radius: 6; " +
                            "-fx-cursor: hand; " +
                            "-fx-effect: dropshadow(gaussian, rgba(239,68,68,0.3), 8, 0, 0, 2);"
            );
        } else {
            // Normal state
            notificationButton.setText("🔔 THÔNG BÁO");
            notificationButton.setStyle(
                    "-fx-background-color: rgba(255,255,255,0.2); " +
                            "-fx-text-fill: white; " +
                            "-fx-font-size: 12px; " +
                            "-fx-font-weight: bold; " +
                            "-fx-padding: 10 18; " +
                            "-fx-background-radius: 6; " +
                            "-fx-cursor: hand;"
            );
        }
    }

    /**
     * Xử lý mở Thông báo
     */
    @FXML
    private void handleNotifications() {
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/com/smartbudget/view/notifications.fxml")
            );
            javafx.scene.Parent root = loader.load();

            // Create dialog
            javafx.stage.Stage dialog = new javafx.stage.Stage();
            dialog.initModality(javafx.stage.Modality.APPLICATION_MODAL);
            dialog.initOwner(notificationButton.getScene().getWindow());
            dialog.setTitle("Thông báo - SmartBudget");
            dialog.setScene(new javafx.scene.Scene(root));
            dialog.setResizable(true);
            dialog.setMinWidth(900);
            dialog.setMinHeight(600);

            dialog.showAndWait();

            // Refresh badge after closing
            updateNotificationBadge();

        } catch (java.io.IOException e) {
            System.err.println("❌ Error opening notifications: " + e.getMessage());
            e.printStackTrace();
            AlertUtil.showError("Không thể mở Thông báo");
        }
    }

    private void startNotificationPoller() {
        // Tạo thread để check notifications mỗi 30 giây
        Thread pollerThread = new Thread(() -> {
            while (true) {
                try {
                    Thread.sleep(30000); // 30 seconds

                    // Update UI trên JavaFX thread
                    javafx.application.Platform.runLater(() -> {
                        updateNotificationBadge();
                    });

                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        });

        pollerThread.setDaemon(true); // Daemon thread sẽ auto shutdown khi app close
        pollerThread.start();
        System.out.println("✅ Notification poller started");
    }
}