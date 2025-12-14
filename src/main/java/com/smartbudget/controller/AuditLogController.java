package com.smartbudget.controller;

import com.smartbudget.dao.AuditLogDAO;
import com.smartbudget.model.AuditLog;
import com.smartbudget.service.AuditLogService;
import com.smartbudget.util.AlertUtil;
import com.smartbudget.util.DateUtil;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.LocalDate;
import java.util.List;

/**
 * Controller cho màn hình Xem Lịch Hoạt Động (Audit Log)
 *  Theo dõi tất cả hành động của user
 *  FIXED: Search realtime, Export CSV, Filter actions
 */
public class AuditLogController {

    @FXML private Label totalLogsLabel;
    @FXML private ComboBox<String> filterComboBox;
    @FXML private DatePicker startDatePicker;
    @FXML private DatePicker endDatePicker;
    @FXML private TextField searchField;

    @FXML private TableView<AuditLog> auditTable;
    @FXML private TableColumn<AuditLog, String> timeColumn;
    @FXML private TableColumn<AuditLog, String> actionColumn;
    @FXML private TableColumn<AuditLog, String> entityColumn;
    @FXML private TableColumn<AuditLog, String> detailsColumn;
    @FXML private TableColumn<AuditLog, Void> viewColumn;
    @FXML private TableColumn<AuditLog, Void> deleteColumn;

    @FXML private Button refreshButton;
    @FXML private Button exportButton;
    @FXML private Button cleanupButton;
    @FXML private Button closeButton;

    private final AuditLogService auditLogService;
    private final AuditLogDAO auditLogDAO;
    private List<AuditLog> allLogs;

    public AuditLogController() {
        this.auditLogService = new AuditLogService();
        this.auditLogDAO = new AuditLogDAO();
    }

    @FXML
    public void initialize() {
        System.out.println("✅ AuditLogController initialized");

        setupFilter();
        setupTable();
        setupDatePickers();
        setupSearchField();
        loadAuditLogs();
    }

    /**
     * Setup search field với realtime filter
     */
    private void setupSearchField() {
        searchField.textProperty().addListener((obs, oldVal, newVal) -> applyFilters());
    }

    /**
     * Setup filter combobox
     */
    private void setupFilter() {
        filterComboBox.setItems(FXCollections.observableArrayList(
                "Tất cả",
                "Đăng nhập/Đăng xuất",  // ✅ Đổi từ "Login/Logout"
                "Giao dịch",
                "Danh mục",
                "Ngân sách",
                "Cài đặt",
                "Đổi mật khẩu"
        ));
        filterComboBox.setValue("Tất cả");
        filterComboBox.setOnAction(e -> applyFilters());
    }

    /**
     * Setup date pickers
     */
    private void setupDatePickers() {
        LocalDate today = LocalDate.now();
        endDatePicker.setValue(today);
        startDatePicker.setValue(today.minusMonths(1));

        startDatePicker.setOnAction(e -> applyFilters());
        endDatePicker.setOnAction(e -> applyFilters());
    }

    /**
     * Setup table columns
     */
    private void setupTable() {
        // Time column
        timeColumn.setCellValueFactory(cellData -> {
            String time = DateUtil.formatDateTime(cellData.getValue().getCreatedAt());
            return new SimpleStringProperty(time);
        });

        // Action column
        actionColumn.setCellValueFactory(cellData -> {
            AuditLog log = cellData.getValue();
            String icon = log.getActionIcon();
            String action = log.getActionDisplay();
            return new SimpleStringProperty(icon + " " + action);
        });

        actionColumn.setCellFactory(column -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    setText(item);
                    setStyle("-fx-font-weight: bold;");
                }
            }
        });

        // Entity column
        entityColumn.setCellValueFactory(cellData -> {
            String entity = cellData.getValue().getEntityType();
            return new SimpleStringProperty(entity != null ? entity : "-");
        });

        // Details column
        detailsColumn.setCellValueFactory(cellData -> {
            AuditLog log = cellData.getValue();
            String detail = "";

            if (log.hasChanges()) {
                detail = "Thay đổi: " + log.getOldValue() + " → " + log.getNewValue();
            } else if (log.getNewValue() != null && !log.getNewValue().isEmpty()) {
                detail = log.getNewValue();
            }

            return new SimpleStringProperty(detail);
        });

        detailsColumn.setCellFactory(column -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText(item.length() > 100 ? item.substring(0, 97) + "..." : item);

                    // ✅ Tất cả đều màu đen bình thường
                    setStyle("-fx-text-fill: #374151;");

                    setTooltip(new Tooltip(item));
                }
            }
        });

        // View details column
        viewColumn.setCellFactory(column -> new TableCell<>() {
            private final Button viewBtn = new Button("Chi tiết");

            {
                viewBtn.setStyle("-fx-background-color: #3B82F6; -fx-text-fill: white; " +
                        "-fx-font-size: 11px; -fx-padding: 5 10; -fx-cursor: hand;");
                viewBtn.setOnAction(event -> {
                    AuditLog log = getTableView().getItems().get(getIndex());
                    showDetailDialog(log);
                });
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : viewBtn);
            }
        });

        // Delete column
        deleteColumn.setCellFactory(column -> new TableCell<>() {
            private final Button deleteBtn = new Button("Xóa");

            {
                deleteBtn.setStyle("-fx-background-color: #EF4444; -fx-text-fill: white; " +
                        "-fx-font-size: 11px; -fx-padding: 5 10; -fx-cursor: hand;");
                deleteBtn.setOnAction(event -> {
                    AuditLog log = getTableView().getItems().get(getIndex());
                    handleDeleteLog(log);
                });
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : deleteBtn);
            }
        });

        // Double click để xem chi tiết
        auditTable.setRowFactory(tv -> {
            TableRow<AuditLog> row = new TableRow<AuditLog>() {
                @Override
                protected void updateItem(AuditLog item, boolean empty) {
                    super.updateItem(item, empty);
                    setStyle("");
                }
            };

            row.setOnMouseClicked(event -> {
                if (event.getClickCount() == 2 && !row.isEmpty()) {
                    showDetailDialog(row.getItem());
                }
            });

            return row;
        });

        // ✅ Style cho table
        auditTable.setStyle("-fx-background-color: white;");
    }

    /**
     * Load audit logs
     */
    private void loadAuditLogs() {
        allLogs = auditLogService.getCurrentUserLogs();
        updateTotalCount();
        applyFilters();
    }

    /**
     * Apply filters
     */
    private void applyFilters() {
        String filter = filterComboBox.getValue();
        String search = searchField.getText().toLowerCase();
        LocalDate startDate = startDatePicker.getValue();
        LocalDate endDate = endDatePicker.getValue();

        List<AuditLog> filtered = allLogs.stream()
                .filter(log -> {
                    // ✅ Filter by type - So sánh với ActionDisplay (tiếng Việt)
                    if ("Đăng nhập/Đăng xuất".equals(filter)) {
                        return "LOGIN".equals(log.getAction()) || "LOGOUT".equals(log.getAction());
                    } else if ("Giao dịch".equals(filter)) {
                        return log.getEntityType() != null && log.getEntityType().contains("Transaction");
                    } else if ("Danh mục".equals(filter)) {
                        return "Category".equals(log.getEntityType());
                    } else if ("Ngân sách".equals(filter)) {
                        return "Budget".equals(log.getEntityType());
                    } else if ("Cài đặt".equals(filter)) {
                        return "UPDATE_SETTINGS".equals(log.getAction());
                    } else if ("Đổi mật khẩu".equals(filter)) {
                        return "CHANGE_PASSWORD".equals(log.getAction());
                    }
                    return true;
                })
                .filter(log -> {
                    // Filter by search
                    if (!search.isEmpty()) {
                        String action = log.getActionDisplay().toLowerCase();
                        String entity = log.getEntityType() != null ? log.getEntityType().toLowerCase() : "";
                        String detail = log.getNewValue() != null ? log.getNewValue().toLowerCase() : "";
                        return action.contains(search) || entity.contains(search) || detail.contains(search);
                    }
                    return true;
                })
                .filter(log -> {
                    // Filter by date range
                    LocalDate logDate = log.getCreatedAt().toLocalDate();
                    return !logDate.isBefore(startDate) && !logDate.isAfter(endDate);
                })
                .toList();

        auditTable.setItems(FXCollections.observableArrayList(filtered));
    }

    /**
     * Update total count label
     */
    private void updateTotalCount() {
        totalLogsLabel.setText(String.format("Tổng: %d hành động", allLogs.size()));
    }

    /**
     * Show detail dialog
     */
    private void showDetailDialog(AuditLog log) {
        Stage detailStage = new Stage();
        detailStage.initModality(Modality.APPLICATION_MODAL);
        detailStage.initOwner(closeButton.getScene().getWindow());
        detailStage.setTitle("Chi tiết hoạt động");

        VBox root = new VBox(15);
        root.setStyle("-fx-background-color: white; -fx-padding: 25;");
        root.setPrefWidth(600);
        root.setPrefHeight(500);

        // Header
        HBox headerBox = new HBox(15);
        headerBox.setAlignment(Pos.CENTER_LEFT);
        headerBox.setStyle("-fx-background-color: #3B82F6; -fx-padding: 25; -fx-background-radius: 10;");

        Label icon = new Label(log.getActionIcon());
        icon.setStyle("-fx-font-size: 36px;");

        VBox headerText = new VBox(5);
        Label actionLabel = new Label(log.getActionDisplay());
        actionLabel.setStyle("-fx-font-size: 14px; -fx-text-fill: white; -fx-font-weight: bold;");

        Label timeLabel = new Label(DateUtil.formatDateTime(log.getCreatedAt()));
        timeLabel.setStyle("-fx-font-size: 12px; -fx-text-fill: #DBEAFE;");

        headerText.getChildren().addAll(actionLabel, timeLabel);
        headerBox.getChildren().addAll(icon, headerText);

        // Content
        VBox contentBox = new VBox(10);
        contentBox.setStyle("-fx-border-color: #E5E7EB; -fx-border-width: 1; -fx-padding: 20; -fx-background-radius: 8;");

        // Entity Type
        addContentRow(contentBox, "Loại", log.getEntityType() != null ? log.getEntityType() : "-");

        // Entity ID
        if (log.getEntityId() != null) {
            addContentRow(contentBox, "ID", log.getEntityId().toString());
        }

        // Action
        addContentRow(contentBox, "Hành động", log.getAction());

        // Old Value
        if (log.getOldValue() != null && !log.getOldValue().isEmpty()) {
            addContentRow(contentBox, "Giá trị cũ", log.getOldValue());
        }

        // New Value
        if (log.getNewValue() != null && !log.getNewValue().isEmpty()) {
            addContentRow(contentBox, "Giá trị mới", log.getNewValue());
        }

        // IP Address
        if (log.getIpAddress() != null && !log.getIpAddress().isEmpty()) {
            addContentRow(contentBox, "IP Address", log.getIpAddress());
        }

        // User Agent
        if (log.getUserAgent() != null && !log.getUserAgent().isEmpty()) {
            addContentRow(contentBox, "User Agent", log.getUserAgent());
        }

        // Time
        addContentRow(contentBox, "Thời gian", DateUtil.formatDateTime(log.getCreatedAt()));

        // Close button
        HBox buttonBox = new HBox(10);
        buttonBox.setAlignment(Pos.CENTER_RIGHT);
        buttonBox.setPadding(new Insets(15, 0, 0, 0));

        Button closeBtn = new Button("Đóng");
        closeBtn.setStyle("-fx-background-color: #E5E7EB; -fx-text-fill: #374151; " +
                "-fx-font-weight: bold; -fx-padding: 10 25; -fx-background-radius: 5; -fx-cursor: hand;");
        closeBtn.setOnAction(e -> detailStage.close());

        buttonBox.getChildren().add(closeBtn);

        root.getChildren().addAll(headerBox, contentBox, buttonBox);

        Scene scene = new Scene(root);
        detailStage.setScene(scene);
        detailStage.setResizable(true);
        detailStage.setMinWidth(600);
        detailStage.setMinHeight(400);
        detailStage.show();
    }

    /**
     * Add row to content box
     */
    private void addContentRow(VBox parent, String label, String value) {
        HBox row = new HBox(15);
        row.setStyle("-fx-padding: 10; -fx-background-color: #F9FAFB; -fx-background-radius: 5;");

        Label labelText = new Label(label + ":");
        labelText.setStyle("-fx-font-weight: bold; -fx-font-size: 12px; -fx-text-fill: #6B7280; -fx-min-width: 120;");

        Label valueText = new Label(value);
        valueText.setStyle("-fx-font-size: 12px; -fx-text-fill: #1F2937;");
        valueText.setWrapText(true);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        row.getChildren().addAll(labelText, valueText);
        parent.getChildren().add(row);
    }

    /**
     * Xử lý xóa log
     */
    private void handleDeleteLog(AuditLog log) {
        boolean confirmed = AlertUtil.showConfirmation(
                "Xác nhận xóa",
                "Bạn có chắc muốn xóa log này?\n" +
                        "Hành động: " + log.getActionDisplay()
        );

        if (confirmed) {
            boolean success = auditLogDAO.deleteById(log.getLogId());
            if (success) {
                AlertUtil.showSuccess("Đã xóa log");
                loadAuditLogs();
            } else {
                AlertUtil.showError("Không thể xóa log");
            }
        }
    }

    /**
     * Refresh logs
     */
    @FXML
    private void handleRefresh() {
        loadAuditLogs();
        AlertUtil.showSuccess("Đã cập nhật");
    }

    /**
     * ✅ FIX #3: Export logs ra file CSV thực sự
     */
    @FXML
    private void handleExport() {
        try {
            FileChooser fileChooser = new FileChooser();
            fileChooser.setTitle("Lưu file CSV");
            fileChooser.setInitialFileName("audit_log_" + LocalDate.now() + ".csv");
            fileChooser.getExtensionFilters().add(
                    new FileChooser.ExtensionFilter("CSV Files", "*.csv")
            );

            File file = fileChooser.showSaveDialog(closeButton.getScene().getWindow());

            if (file != null) {
                StringBuilder csv = new StringBuilder();
                csv.append("Thời gian,Hành động,Loại,Chi tiết,IP,Thiết bị\n");

                for (AuditLog log : auditTable.getItems()) {
                    csv.append(DateUtil.formatDateTime(log.getCreatedAt())).append(",");
                    csv.append("\"").append(log.getActionDisplay()).append("\",");
                    csv.append(log.getEntityType() != null ? log.getEntityType() : "-").append(",");
                    csv.append("\"").append(log.getNewValue() != null ? log.getNewValue().replaceAll("\"", "\"\"") : "-").append("\",");
                    csv.append(log.getIpAddress() != null ? log.getIpAddress() : "-").append(",");
                    csv.append("\"").append(log.getUserAgent() != null ? log.getUserAgent() : "-").append("\"\n");
                }

                Files.writeString(file.toPath(), csv.toString(), StandardCharsets.UTF_8);
                AlertUtil.showSuccess("Đã xuất file: " + file.getName());

                System.out.println("✅ CSV file exported to: " + file.getAbsolutePath());
            }

        } catch (Exception e) {
            System.err.println("❌ Error exporting CSV: " + e.getMessage());
            e.printStackTrace();
            AlertUtil.showError("Lỗi", "Không thể xuất file: " + e.getMessage());
        }
    }

    /**
     * Cleanup old logs
     */
    @FXML
    private void handleCleanup() {
        boolean confirmed = AlertUtil.showConfirmation(
                "Xác nhận",
                "Xóa tất cả log cũ hơn 90 ngày?\n(Không thể hoàn tác)"
        );

        if (confirmed) {
            int deleted = auditLogService.cleanupOldLogs();
            AlertUtil.showSuccess("Đã xóa " + deleted + " log cũ");
            loadAuditLogs();
        }
    }

    /**
     * Close window
     */
    @FXML
    private void handleClose() {
        Stage stage = (Stage) closeButton.getScene().getWindow();
        stage.close();
    }
}