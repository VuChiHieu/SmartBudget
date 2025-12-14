package com.smartbudget.controller;

import com.smartbudget.model.BackupHistory;
import com.smartbudget.service.BackupService;
import com.smartbudget.service.ReportService;
import com.smartbudget.util.AlertUtil;
import com.smartbudget.util.DateUtil;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.stage.DirectoryChooser;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import java.awt.Desktop;
import java.io.File;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;

/**
 * ✅ FIXED: Controller với proper restore handling và UI reload
 */
public class ReportBackupController {

    // === TAB BÁO CÁO ===
    @FXML private ComboBox<String> reportTypeComboBox;
    @FXML private ComboBox<String> monthComboBox;
    @FXML private ComboBox<Integer> yearComboBox;
    @FXML private DatePicker startDatePicker;
    @FXML private DatePicker endDatePicker;
    @FXML private HBox monthYearBox;
    @FXML private HBox customDateBox;
    @FXML private Button exportPdfButton;
    @FXML private Button openReportsFolderButton;

    // === TAB SAO LƯU ===
    @FXML private Label lastBackupLabel;
    @FXML private Button backupDbButton;
    @FXML private Button backupJsonButton;
    @FXML private Button backupToFolderButton;
    @FXML private Button restoreButton;
    @FXML private Button openBackupsFolderButton;

    // === BẢNG LỊCH SỬ BACKUP ===
    @FXML private TableView<BackupHistory> backupHistoryTable;
    @FXML private TableColumn<BackupHistory, String> backupDateColumn;
    @FXML private TableColumn<BackupHistory, String> backupTypeColumn;
    @FXML private TableColumn<BackupHistory, String> backupSizeColumn;
    @FXML private TableColumn<BackupHistory, String> backupStatusColumn;
    @FXML private TableColumn<BackupHistory, String> backupFileColumn;
    @FXML private TableColumn<BackupHistory, Void> backupActionColumn;

    // === CHUNG ===
    @FXML private Button closeButton;

    private final ReportService reportService;
    private final BackupService backupService;

    // ✅ Callback để reload main app sau restore
    private Runnable onDataRestored;

    public ReportBackupController() {
        this.reportService = new ReportService();
        this.backupService = new BackupService();
    }

    @FXML
    public void initialize() {
        System.out.println("✅ ReportBackupController initialized");

        setupReportTab();
        setupBackupTab();
        setupBackupHistoryTable();
        loadBackupHistory();
    }

    /**
     * ✅ NEW: Set callback để reload main app
     */
    public void setOnDataRestored(Runnable callback) {
        this.onDataRestored = callback;
    }

    // ==================== SETUP ====================

    private void setupReportTab() {
        reportTypeComboBox.getItems().addAll("Theo tháng", "Tùy chọn khoảng thời gian");
        reportTypeComboBox.setValue("Theo tháng");
        reportTypeComboBox.setOnAction(e -> toggleReportDateOptions());

        monthComboBox.getItems().addAll(
                "Tháng 1", "Tháng 2", "Tháng 3", "Tháng 4", "Tháng 5", "Tháng 6",
                "Tháng 7", "Tháng 8", "Tháng 9", "Tháng 10", "Tháng 11", "Tháng 12"
        );
        monthComboBox.setValue("Tháng " + LocalDate.now().getMonthValue());

        int currentYear = LocalDate.now().getYear();
        for (int y = currentYear; y >= currentYear - 5; y--) {
            yearComboBox.getItems().add(y);
        }
        yearComboBox.setValue(currentYear);

        startDatePicker.setValue(LocalDate.now().withDayOfMonth(1));
        endDatePicker.setValue(LocalDate.now());

        toggleReportDateOptions();
    }

    private void setupBackupTab() {
        updateLastBackupInfo();
    }

    private void setupBackupHistoryTable() {
        backupDateColumn.setCellValueFactory(cellData -> {
            BackupHistory b = cellData.getValue();
            String date = b.getCreatedAt() != null
                    ? DateUtil.formatDateTime(b.getCreatedAt())
                    : "N/A";
            return new SimpleStringProperty(date);
        });

        backupTypeColumn.setCellValueFactory(cellData ->
                new SimpleStringProperty(cellData.getValue().getBackupTypeDisplay()));

        backupSizeColumn.setCellValueFactory(cellData ->
                new SimpleStringProperty(cellData.getValue().getBackupSizeFormatted()));

        backupStatusColumn.setCellValueFactory(cellData ->
                new SimpleStringProperty(cellData.getValue().getStatusDisplay()));

        backupStatusColumn.setCellFactory(column -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText(item);
                    BackupHistory backup = getTableView().getItems().get(getIndex());
                    if (backup.isCompleted()) {
                        setStyle("-fx-text-fill: #10B981; -fx-font-weight: bold;");
                    } else if (backup.isFailed()) {
                        setStyle("-fx-text-fill: #EF4444; -fx-font-weight: bold;");
                    } else {
                        setStyle("-fx-text-fill: #F59E0B; -fx-font-weight: bold;");
                    }
                }
            }
        });

        backupFileColumn.setCellValueFactory(cellData ->
                new SimpleStringProperty(cellData.getValue().getFileName()));

        backupActionColumn.setCellFactory(column -> new TableCell<>() {
            private final Button openButton = new Button("Mở");
            private final Button deleteButton = new Button("Xóa");
            private final HBox buttonsBox = new HBox(5, openButton, deleteButton);

            {
                openButton.setStyle("-fx-background-color: #3B82F6; -fx-text-fill: white; " +
                        "-fx-font-size: 11px; -fx-padding: 3 8; -fx-cursor: hand;");
                deleteButton.setStyle("-fx-background-color: #EF4444; -fx-text-fill: white; " +
                        "-fx-font-size: 11px; -fx-padding: 3 8; -fx-cursor: hand;");

                openButton.setOnAction(event -> {
                    BackupHistory backup = getTableView().getItems().get(getIndex());
                    openBackupFile(backup);
                });

                deleteButton.setOnAction(event -> {
                    BackupHistory backup = getTableView().getItems().get(getIndex());
                    handleDeleteBackup(backup);
                });
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : buttonsBox);
            }
        });
    }

    // ==================== BÁO CÁO ====================

    private void toggleReportDateOptions() {
        String type = reportTypeComboBox.getValue();
        boolean isMonthly = "Theo tháng".equals(type);

        monthYearBox.setVisible(isMonthly);
        monthYearBox.setManaged(isMonthly);
        customDateBox.setVisible(!isMonthly);
        customDateBox.setManaged(!isMonthly);
    }

    @FXML
    private void handleExportPdf() {
        String reportType = reportTypeComboBox.getValue();
        ReportService.ServiceResult result;

        if ("Theo tháng".equals(reportType)) {
            String monthStr = monthComboBox.getValue();
            int month = Integer.parseInt(monthStr.replace("Tháng ", ""));
            int year = yearComboBox.getValue();

            result = reportService.exportMonthlyReport(month, year);
        } else {
            LocalDate start = startDatePicker.getValue();
            LocalDate end = endDatePicker.getValue();

            if (start == null || end == null) {
                AlertUtil.showWarning("Thiếu thông tin", "Vui lòng chọn ngày bắt đầu và kết thúc");
                return;
            }

            if (start.isAfter(end)) {
                AlertUtil.showWarning("Lỗi", "Ngày bắt đầu phải trước ngày kết thúc");
                return;
            }

            result = reportService.exportCustomReport(start, end);
        }

        if (result.isSuccess()) {
            boolean openFile = AlertUtil.showConfirmation(
                    "Xuất báo cáo thành công",
                    result.getMessage() + "\n\nBạn có muốn mở file không?"
            );

            if (openFile && result.getFilePath() != null) {
                openFile(result.getFilePath());
            }
        } else {
            AlertUtil.showError("Lỗi xuất báo cáo", result.getMessage());
        }
    }

    @FXML
    private void handleOpenReportsFolder() {
        openFolder("reports");
    }

    // ==================== SAO LƯU ====================

    @FXML
    private void handleBackupDatabase() {
        // ✅ Show loading indicator
        backupDbButton.setDisable(true);
        backupDbButton.setText("Đang sao lưu...");

        // Run in background thread
        new Thread(() -> {
            BackupService.ServiceResult result = backupService.backupDatabase("manual");

            // Update UI in JavaFX thread
            Platform.runLater(() -> {
                backupDbButton.setDisable(false);
                backupDbButton.setText("Sao lưu Database (.db)");

                if (result.isSuccess()) {
                    AlertUtil.showSuccess(result.getMessage());
                    loadBackupHistory();
                    updateLastBackupInfo();
                } else {
                    AlertUtil.showError("Lỗi sao lưu", result.getMessage());
                }
            });
        }).start();
    }

    @FXML
    private void handleBackupJson() {
        backupJsonButton.setDisable(true);
        backupJsonButton.setText("Đang xuất...");

        new Thread(() -> {
            BackupService.ServiceResult result = backupService.backupToJson("manual");

            Platform.runLater(() -> {
                backupJsonButton.setDisable(false);
                backupJsonButton.setText("Xuất dữ liệu JSON");

                if (result.isSuccess()) {
                    AlertUtil.showSuccess(result.getMessage());
                    loadBackupHistory();
                    updateLastBackupInfo();
                } else {
                    AlertUtil.showError("Lỗi sao lưu", result.getMessage());
                }
            });
        }).start();
    }

    @FXML
    private void handleBackupToFolder() {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Chọn vị trí lưu file backup");
        fileChooser.setInitialFileName("smartbudget_backup_" +
                LocalDate.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyyMMdd")) + ".db");
        fileChooser.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter("SQLite Database", "*.db"),
                new FileChooser.ExtensionFilter("JSON File", "*.json")
        );

        Stage stage = (Stage) backupToFolderButton.getScene().getWindow();
        File file = fileChooser.showSaveDialog(stage);

        if (file != null) {
            String format = file.getName().toLowerCase().endsWith(".json") ? "json" : "db";

            backupToFolderButton.setDisable(true);
            backupToFolderButton.setText("Đang sao lưu...");

            new Thread(() -> {
                BackupService.ServiceResult result = backupService.backupToPath(file.getAbsolutePath(), format);

                Platform.runLater(() -> {
                    backupToFolderButton.setDisable(false);
                    backupToFolderButton.setText("Sao lưu tới thư mục...");

                    if (result.isSuccess()) {
                        AlertUtil.showSuccess(result.getMessage());
                        loadBackupHistory();
                        updateLastBackupInfo();
                    } else {
                        AlertUtil.showError("Lỗi sao lưu", result.getMessage());
                    }
                });
            }).start();
        }
    }

    /**
     * ✅ FIXED: Restore với proper handling và app restart
     */
    @FXML
    private void handleRestore() {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Chọn file backup để khôi phục");
        fileChooser.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter("SQLite Database", "*.db"),
                new FileChooser.ExtensionFilter("JSON File", "*.json"),
                new FileChooser.ExtensionFilter("All Files", "*.*")
        );

        Stage stage = (Stage) restoreButton.getScene().getWindow();
        File file = fileChooser.showOpenDialog(stage);

        if (file != null) {
            // ✅ Enhanced confirmation dialog
            Alert confirmAlert = new Alert(Alert.AlertType.CONFIRMATION);
            confirmAlert.setTitle("Xác nhận khôi phục");
            confirmAlert.setHeaderText("⚠️ CẢNH BÁO QUAN TRỌNG");
            confirmAlert.setContentText(
                    "Khôi phục sẽ THAY THẾ TOÀN BỘ dữ liệu hiện tại!\n\n" +
                            "File: " + file.getName() + "\n" +
                            "Kích thước: " + String.format("%.2f KB", file.length() / 1024.0) + "\n\n" +
                            "📌 Hệ thống sẽ tự động:\n" +
                            "   • Backup dữ liệu hiện tại (an toàn)\n" +
                            "   • Khôi phục dữ liệu từ file backup\n" +
                            "   • Yêu cầu khởi động lại ứng dụng\n\n" +
                            "Bạn có chắc chắn muốn tiếp tục?"
            );

            ButtonType btnContinue = new ButtonType("Tiếp tục", ButtonBar.ButtonData.OK_DONE);
            ButtonType btnCancel = new ButtonType("Hủy", ButtonBar.ButtonData.CANCEL_CLOSE);
            confirmAlert.getButtonTypes().setAll(btnContinue, btnCancel);

            Optional<ButtonType> result = confirmAlert.showAndWait();

            if (result.isPresent() && result.get() == btnContinue) {
                performRestore(file);
            }
        }
    }

    /**
     * ✅ NEW: Thực hiện restore với loading indicator
     */
    private void performRestore(File file) {
        // Disable buttons
        restoreButton.setDisable(true);
        restoreButton.setText("Đang khôi phục...");

        // Show progress
        Alert progressAlert = new Alert(Alert.AlertType.INFORMATION);
        progressAlert.setTitle("Đang khôi phục");
        progressAlert.setHeaderText("Vui lòng đợi...");
        progressAlert.setContentText("Hệ thống đang khôi phục dữ liệu từ backup.\nQuá trình này có thể mất vài giây.");
        progressAlert.show();

        // Run restore in background
        new Thread(() -> {
            BackupService.ServiceResult result;

            if (file.getName().toLowerCase().endsWith(".json")) {
                result = backupService.restoreFromJson(file.getAbsolutePath());
            } else {
                result = backupService.restoreDatabase(file.getAbsolutePath());
            }

            // Update UI
            Platform.runLater(() -> {
                progressAlert.close();
                restoreButton.setDisable(false);
                restoreButton.setText("Khôi phục từ Backup");

                if (result.isSuccess()) {
                    // ✅ Check if needs restart
                    if (result.needsRestart()) {
                        showRestartDialog(result.getMessage());
                    } else {
                        AlertUtil.showSuccess(result.getMessage());

                        // ✅ Reload UI if callback exists
                        if (onDataRestored != null) {
                            onDataRestored.run();
                        }

                        // Refresh backup history
                        loadBackupHistory();
                        updateLastBackupInfo();
                    }
                } else {
                    AlertUtil.showError("Lỗi khôi phục", result.getMessage());
                }
            });
        }).start();
    }

    /**
     * ✅ NEW: Show dialog yêu cầu restart app
     */
    private void showRestartDialog(String message) {
        Alert restartAlert = new Alert(Alert.AlertType.INFORMATION);
        restartAlert.setTitle("Khôi phục thành công");
        restartAlert.setHeaderText("✅ Dữ liệu đã được khôi phục!");
        restartAlert.setContentText(
                message + "\n\n" +
                        "🔄 Ứng dụng cần được KHỞI ĐỘNG LẠI để áp dụng dữ liệu mới.\n\n" +
                        "Vui lòng:\n" +
                        "1. Nhấn OK để đóng cửa sổ này\n" +
                        "2. Đóng hoàn toàn ứng dụng\n" +
                        "3. Mở lại ứng dụng và đăng nhập"
        );

        ButtonType btnOk = new ButtonType("OK, tôi hiểu", ButtonBar.ButtonData.OK_DONE);
        restartAlert.getButtonTypes().setAll(btnOk);

        restartAlert.showAndWait();

        // ✅ FIX: Tự động thoát app
        System.out.println("👋 Exiting application for database reload...");
        Platform.exit();
        System.exit(0);
    }

    @FXML
    private void handleOpenBackupsFolder() {
        openFolder("backups");
    }

    // ==================== LỊCH SỬ BACKUP ====================

    /**
     * ✅ IMPROVED: Load với error handling
     */
    private void loadBackupHistory() {
        try {
            List<BackupHistory> backups = backupService.getRecentBackups(20);
            backupHistoryTable.getItems().setAll(backups);
            System.out.println("📊 Loaded " + backups.size() + " backup records");
        } catch (Exception e) {
            System.err.println("❌ Error loading backup history: " + e.getMessage());
            e.printStackTrace();
            AlertUtil.showError("Lỗi", "Không thể tải lịch sử backup: " + e.getMessage());
        }
    }

    private void updateLastBackupInfo() {
        BackupHistory lastBackup = backupService.getLastSuccessfulBackup();

        if (lastBackup != null) {
            String info = String.format("Lần sao lưu gần nhất: %s (%s)",
                    DateUtil.formatDateTime(lastBackup.getCreatedAt()),
                    lastBackup.getBackupSizeFormatted());
            lastBackupLabel.setText(info);
            lastBackupLabel.setStyle("-fx-text-fill: #10B981;");
        } else {
            lastBackupLabel.setText("Chưa có bản sao lưu nào");
            lastBackupLabel.setStyle("-fx-text-fill: #F59E0B;");
        }
    }

    private void handleDeleteBackup(BackupHistory backup) {
        boolean confirmed = AlertUtil.showConfirmation(
                "Xác nhận xóa",
                "Bạn có muốn xóa bản ghi backup này?\n\n" +
                        "File: " + backup.getFileName() + "\n" +
                        "Ngày: " + DateUtil.formatDateTime(backup.getCreatedAt()) + "\n\n" +
                        "⚠️ File backup cũng sẽ bị xóa khỏi ổ đĩa!"
        );

        if (confirmed) {
            BackupService.ServiceResult result = backupService.deleteBackup(backup.getBackupId(), true);

            if (result.isSuccess()) {
                AlertUtil.showSuccess(result.getMessage());
                loadBackupHistory();
                updateLastBackupInfo();
            } else {
                AlertUtil.showError("Lỗi", result.getMessage());
            }
        }
    }

    private void openBackupFile(BackupHistory backup) {
        if (backup.getBackupPath() != null) {
            File file = new File(backup.getBackupPath());
            if (file.exists()) {
                openFolder(file.getParent());
            } else {
                AlertUtil.showWarning("Không tìm thấy file",
                        "File backup không còn tồn tại:\n" + backup.getBackupPath());
            }
        }
    }

    // ==================== HELPERS ====================

    private void openFile(String filePath) {
        try {
            File file = new File(filePath);
            if (file.exists() && Desktop.isDesktopSupported()) {
                Desktop.getDesktop().open(file);
            }
        } catch (Exception e) {
            System.err.println("Cannot open file: " + e.getMessage());
            AlertUtil.showWarning("Không thể mở file",
                    "Vui lòng mở file thủ công tại:\n" + filePath);
        }
    }

    private void openFolder(String folderPath) {
        try {
            File folder = new File(folderPath);
            if (!folder.exists()) {
                folder.mkdirs();
            }

            if (Desktop.isDesktopSupported()) {
                Desktop.getDesktop().open(folder);
            }
        } catch (Exception e) {
            System.err.println("Cannot open folder: " + e.getMessage());
            AlertUtil.showWarning("Không thể mở thư mục",
                    "Vui lòng mở thư mục thủ công tại:\n" + folderPath);
        }
    }

    @FXML
    private void handleClose() {
        Stage stage = (Stage) closeButton.getScene().getWindow();
        stage.close();
    }

    /**
     * ✅ NEW: Public method để reload data từ main controller
     */
    public void refreshData() {
        loadBackupHistory();
        updateLastBackupInfo();
        System.out.println("🔄 Backup data refreshed");
    }
}