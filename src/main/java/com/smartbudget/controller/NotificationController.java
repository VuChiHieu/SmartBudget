package com.smartbudget.controller;

import com.smartbudget.model.Notification;
import com.smartbudget.service.NotificationService;
import com.smartbudget.util.AlertUtil;
import com.smartbudget.util.DateUtil;
import javafx.beans.property.SimpleStringProperty;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.util.List;

/**
 * Controller cho màn hình Thông báo
 * ⭐ ENHANCED: Click để xem chi tiết, notification detail popup
 */
public class NotificationController {

    @FXML private Label unreadCountLabel;
    @FXML private ComboBox<String> filterComboBox;

    @FXML private TableView<Notification> notificationsTable;
    @FXML private TableColumn<Notification, String> statusColumn;
    @FXML private TableColumn<Notification, String> typeColumn;
    @FXML private TableColumn<Notification, String> titleColumn;
    @FXML private TableColumn<Notification, String> messageColumn;
    @FXML private TableColumn<Notification, String> timeColumn;
    @FXML private TableColumn<Notification, Void> actionColumn;

    @FXML private Button markAllReadButton;
    @FXML private Button deleteAllButton;
    @FXML private Button refreshButton;
    @FXML private Button closeButton;

    private final NotificationService notificationService;

    public NotificationController() {
        this.notificationService = new NotificationService();
    }

    @FXML
    public void initialize() {
        System.out.println("✅ NotificationController initialized");

        setupFilter();
        setupTable();
        loadNotifications();
    }

    /**
     * Setup filter
     */
    private void setupFilter() {
        filterComboBox.getItems().addAll(
                "Tất cả",
                "Chưa đọc",
                "Cảnh báo ngân sách",
                "Giao dịch định kỳ",
                "Phân tích mới",
                "Hệ thống"
        );
        filterComboBox.setValue("Tất cả");
        filterComboBox.setOnAction(e -> loadNotifications());
    }

    /**
     * Setup table columns
     */
    private void setupTable() {
        // Status column (icon đã đọc/chưa đọc)
        statusColumn.setCellValueFactory(cellData -> {
            String icon = cellData.getValue().isRead() ? "✓" : "●";
            return new SimpleStringProperty(icon);
        });

        statusColumn.setCellFactory(column -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText(item);
                    Notification notification = getTableView().getItems().get(getIndex());
                    if (notification.isRead()) {
                        setStyle("-fx-text-fill: #9CA3AF; -fx-font-size: 16px;");
                    } else {
                        setStyle("-fx-text-fill: #EF4444; -fx-font-size: 18px; -fx-font-weight: bold;");
                    }
                }
            }
        });

        // Type column
        typeColumn.setCellValueFactory(cellData -> {
            String icon = cellData.getValue().getTypeIcon();
            String type = cellData.getValue().getTypeDisplay();
            return new SimpleStringProperty(icon + " " + type);
        });

        // Title column
        titleColumn.setCellValueFactory(cellData ->
                new SimpleStringProperty(cellData.getValue().getTitle()));

        titleColumn.setCellFactory(column -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText(item);
                    Notification notification = getTableView().getItems().get(getIndex());
                    if (!notification.isRead()) {
                        setStyle("-fx-font-weight: bold; -fx-text-fill: #1F2937;");
                    } else {
                        setStyle("-fx-text-fill: #6B7280;");
                    }
                }
            }
        });

        // Message column
        messageColumn.setCellValueFactory(cellData ->
                new SimpleStringProperty(cellData.getValue().getMessage()));

        messageColumn.setCellFactory(column -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("");
                } else {
                    // Truncate long messages
                    String display = item.length() > 80
                            ? item.substring(0, 77) + "..."
                            : item;
                    setText(display);

                    Notification notification = getTableView().getItems().get(getIndex());
                    if (!notification.isRead()) {
                        setStyle("-fx-text-fill: #374151;");
                    } else {
                        setStyle("-fx-text-fill: #9CA3AF;");
                    }

                    // Tooltip with full message
                    setTooltip(new Tooltip(item));
                }
            }
        });

        // Time column
        timeColumn.setCellValueFactory(cellData -> {
            String time = DateUtil.formatRelativeDateTime(cellData.getValue().getCreatedAt());
            return new SimpleStringProperty(time);
        });

        // Action column
        actionColumn.setCellFactory(column -> new TableCell<>() {
            private final Button viewButton = new Button("Xem");
            private final Button markReadButton = new Button("Đọc");
            private final Button deleteButton = new Button("Xóa");
            private final HBox buttonsBox = new HBox(5, viewButton, markReadButton, deleteButton);

            {
                viewButton.setStyle("-fx-background-color: #3B82F6; -fx-text-fill: white; " +
                        "-fx-font-size: 11px; -fx-padding: 5 10; -fx-cursor: hand; " +
                        "-fx-font-weight: bold;");
                markReadButton.setStyle("-fx-background-color: #10B981; -fx-text-fill: white; " +
                        "-fx-font-size: 11px; -fx-padding: 5 10; -fx-cursor: hand; " +
                        "-fx-font-weight: bold;");
                deleteButton.setStyle("-fx-background-color: #EF4444; -fx-text-fill: white; " +
                        "-fx-font-size: 11px; -fx-padding: 5 10; -fx-cursor: hand; " +
                        "-fx-font-weight: bold;");

                viewButton.setOnAction(event -> {
                    Notification notification = getTableView().getItems().get(getIndex());
                    handleViewDetail(notification);
                });

                markReadButton.setOnAction(event -> {
                    Notification notification = getTableView().getItems().get(getIndex());
                    handleMarkAsRead(notification);
                });

                deleteButton.setOnAction(event -> {
                    Notification notification = getTableView().getItems().get(getIndex());
                    handleDelete(notification);
                });
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) {
                    setGraphic(null);
                } else {
                    Notification notification = getTableView().getItems().get(getIndex());

                    // Ẩn nút "Đọc" nếu đã đọc
                    if (notification.isRead()) {
                        markReadButton.setVisible(false);
                        markReadButton.setManaged(false);
                    } else {
                        markReadButton.setVisible(true);
                        markReadButton.setManaged(true);
                    }

                    setGraphic(buttonsBox);
                }
            }
        });

        // ⭐ Double-click để xem chi tiết
        notificationsTable.setRowFactory(tv -> {
            TableRow<Notification> row = new TableRow<Notification>() {
                @Override
                protected void updateItem(Notification item, boolean empty) {
                    super.updateItem(item, empty);
                    if (empty || item == null) {
                        setStyle("");
                    } else {
                        // Highlight chưa đọc
                        if (!item.isRead()) {
                            setStyle("-fx-background-color: #EFF6FF;");
                        } else {
                            setStyle("");
                        }
                    }
                }
            };

            row.setOnMouseClicked(event -> {
                if (event.getClickCount() == 2 && !row.isEmpty()) {
                    Notification notification = row.getItem();
                    handleViewDetail(notification);
                }
            });

            return row;
        });
    }

    /**
     * ⭐ Hiển thị chi tiết notification trong popup
     */
    private void handleViewDetail(Notification notification) {
        Stage detailStage = new Stage();
        detailStage.initModality(Modality.APPLICATION_MODAL);
        detailStage.initOwner(closeButton.getScene().getWindow());
        detailStage.setTitle("Chi tiết thông báo");

        VBox root = new VBox(15);
        root.setStyle("-fx-background-color: white; -fx-padding: 25;");
        root.setPrefWidth(600);
        root.setPrefHeight(500);

        // Header with gradient
        HBox headerBox = new HBox(15);
        headerBox.setAlignment(Pos.CENTER_LEFT);

        // ⭐ Apply gradient style
        applyGradientStyle(headerBox, notification);

        Label typeIcon = new Label(notification.getTypeIcon());
        typeIcon.setStyle("-fx-font-size: 36px;");

        VBox headerText = new VBox(5);
        Label typeLabel = new Label(notification.getTypeDisplay());
        typeLabel.setStyle("-fx-font-size: 14px; -fx-text-fill: white; -fx-font-weight: bold;");

        Label titleLabel = new Label(notification.getTitle());
        titleLabel.setStyle("-fx-font-size: 18px; -fx-text-fill: white; -fx-font-weight: bold;");
        titleLabel.setWrapText(true);

        headerText.getChildren().addAll(typeLabel, titleLabel);
        headerBox.getChildren().addAll(typeIcon, headerText);

        // Content
        VBox contentBox = new VBox(10);
        contentBox.setStyle("-fx-border-color: #E5E7EB; -fx-border-width: 1; " +
                "-fx-padding: 20; -fx-background-radius: 8;");

        Label messageLabel = new Label("Chi tiết:");
        messageLabel.setStyle("-fx-font-weight: bold; -fx-font-size: 13px; -fx-text-fill: #374151;");

        TextArea messageArea = new TextArea(notification.getMessage());
        messageArea.setWrapText(true);
        messageArea.setEditable(false);
        messageArea.setPrefRowCount(10);
        messageArea.setStyle("-fx-font-size: 13px; -fx-text-fill: #1F2937; -fx-padding: 10;");

        contentBox.getChildren().addAll(messageLabel, messageArea);

        // Info
        HBox infoBox = new HBox(20);
        infoBox.setAlignment(Pos.CENTER_LEFT);
        infoBox.setStyle("-fx-padding: 15; -fx-background-color: #F3F4F6; " +
                "-fx-background-radius: 8;");

        Label statusInfo = new Label(notification.isRead() ? "✓ Đã đọc" : "● Chưa đọc");
        statusInfo.setStyle("-fx-font-size: 13px; -fx-font-weight: bold; " +
                "-fx-text-fill: " + (notification.isRead() ? "#6B7280" : "#EF4444") + ";");

        Label timeInfo = new Label("Thời gian: " + DateUtil.formatRelativeDateTime(notification.getCreatedAt()));
        timeInfo.setStyle("-fx-font-size: 13px; -fx-text-fill: #6B7280;");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        infoBox.getChildren().addAll(statusInfo, timeInfo, spacer);

        // Buttons
        HBox buttonBox = new HBox(10);
        buttonBox.setAlignment(Pos.CENTER_RIGHT);
        buttonBox.setPadding(new Insets(15, 0, 0, 0));

        Button closeBtn = new Button("Đóng");
        closeBtn.setStyle("-fx-background-color: #E5E7EB; -fx-text-fill: #374151; " +
                "-fx-font-weight: bold; -fx-padding: 10 25; -fx-background-radius: 5; " +
                "-fx-cursor: hand;");
        closeBtn.setOnAction(e -> detailStage.close());

        Button markReadBtn = new Button("Đánh dấu đã đọc");
        markReadBtn.setStyle("-fx-background-color: #3B82F6; -fx-text-fill: white; " +
                "-fx-font-weight: bold; -fx-padding: 10 25; -fx-background-radius: 5; " +
                "-fx-cursor: hand;");
        markReadBtn.setOnAction(e -> {
            handleMarkAsRead(notification);
            detailStage.close();
            loadNotifications();
        });

        // Ẩn nút "Đánh dấu" nếu đã đọc
        if (notification.isRead()) {
            markReadBtn.setVisible(false);
            markReadBtn.setManaged(false);
        }

        Button deleteBtn = new Button("Xóa");
        deleteBtn.setStyle("-fx-background-color: #EF4444; -fx-text-fill: white; " +
                "-fx-font-weight: bold; -fx-padding: 10 25; -fx-background-radius: 5; " +
                "-fx-cursor: hand;");
        deleteBtn.setOnAction(e -> {
            handleDelete(notification);
            detailStage.close();
            loadNotifications();
        });

        buttonBox.getChildren().addAll(markReadBtn, deleteBtn, closeBtn);

        // Add all
        root.getChildren().addAll(headerBox, contentBox, infoBox, buttonBox);

        Scene scene = new Scene(root);
        detailStage.setScene(scene);
        detailStage.setResizable(true);
        detailStage.setMinWidth(600);
        detailStage.setMinHeight(500);
        detailStage.show();
    }

    /**
     * ⭐ Tạo gradient style theo notification type (JavaFX compatible)
     */
    private void applyGradientStyle(HBox headerBox, Notification notification) {
        String title = notification.getTitle();

        // 🚨 Chi tiêu - Red Gradient
        if (title.contains("🚨")) {
            headerBox.setStyle("-fx-background-color: #E63946; -fx-padding: 25; " +
                    "-fx-background-radius: 10; " +
                    "-fx-effect: dropshadow(gaussian, rgba(230,57,70,0.3), 10, 0, 0, 3);");
        }
        // ✅ Thu nhập - Green Gradient
        else if (title.contains("✅")) {
            headerBox.setStyle("-fx-background-color: #2A9D8F; -fx-padding: 25; " +
                    "-fx-background-radius: 10; " +
                    "-fx-effect: dropshadow(gaussian, rgba(42,157,143,0.3), 10, 0, 0, 3);");
        }
        // ⚠️ Cảnh báo - Orange/Red
        else if (title.contains("⚠️")) {
            headerBox.setStyle("-fx-background-color: #F77F00; -fx-padding: 25; " +
                    "-fx-background-radius: 10; " +
                    "-fx-effect: dropshadow(gaussian, rgba(247,127,0,0.3), 10, 0, 0, 3);");
        }
        // 🔄 Định kỳ - Purple
        else if (title.contains("🔄")) {
            headerBox.setStyle("-fx-background-color: #9B59B6; -fx-padding: 25; " +
                    "-fx-background-radius: 10; " +
                    "-fx-effect: dropshadow(gaussian, rgba(155,89,182,0.3), 10, 0, 0, 3);");
        }
        // 💡 Insight - Yellow/Orange
        else if (title.contains("💡")) {
            headerBox.setStyle("-fx-background-color: #F39C12; -fx-padding: 25; " +
                    "-fx-background-radius: 10; " +
                    "-fx-effect: dropshadow(gaussian, rgba(243,156,18,0.3), 10, 0, 0, 3);");
        }
        // ⚙️ System - Blue
        else if (title.contains("⚙️")) {
            headerBox.setStyle("-fx-background-color: #3498DB; -fx-padding: 25; " +
                    "-fx-background-radius: 10; " +
                    "-fx-effect: dropshadow(gaussian, rgba(52,152,219,0.3), 10, 0, 0, 3);");
        }
        else {
            // Default: Gray
            headerBox.setStyle("-fx-background-color: #95A5A6; -fx-padding: 25; " +
                    "-fx-background-radius: 10; " +
                    "-fx-effect: dropshadow(gaussian, rgba(149,165,166,0.3), 10, 0, 0, 3);");
        }
    }

    /**
     * ⭐ Lấy màu cho notification type (fallback)
     */
    private String getTypeColor(String type) {
        return switch (type) {
            case "budget_alert" -> "#FEE2E2";      // Red
            case "recurring_due" -> "#DDD6FE";     // Purple
            case "insight" -> "#FEF3C7";           // Yellow
            case "system" -> "#E0E7FF";            // Blue
            default -> "#F3F4F6";                  // Gray
        };
    }

    /**
     * ⭐ Lấy color dựa trên tiêu đề notification (để detect chi/thu)
     * Nếu title chứa 🚨 → Red (Chi tiêu)
     * Nếu title chứa ✅ → Green (Thu nhập)
     */
    private String getNotificationColor(Notification notification) {
        String title = notification.getTitle();

        // Check icon trong title
        if (title.contains("🚨")) {
            return "#FEE2E2";  // Red for expense (chi tiêu)
        } else if (title.contains("✅")) {
            return "#DCFCE7";  // Green for income (thu nhập)
        }

        // Fallback: sử dụng màu theo type
        return getTypeColor(notification.getType());
    }

    /**
     * Load notifications
     */
    private void loadNotifications() {
        String filter = filterComboBox.getValue();
        List<Notification> notifications;

        switch (filter) {
            case "Chưa đọc":
                notifications = notificationService.getUnreadNotifications();
                break;
            case "Cảnh báo ngân sách":
                notifications = notificationService.getNotificationsByType("budget_alert");
                break;
            case "Giao dịch định kỳ":
                notifications = notificationService.getNotificationsByType("recurring_due");
                break;
            case "Phân tích mới":
                notifications = notificationService.getNotificationsByType("insight");
                break;
            case "Hệ thống":
                notifications = notificationService.getNotificationsByType("system");
                break;
            default:
                notifications = notificationService.getAllNotifications();
                break;
        }

        notificationsTable.getItems().setAll(notifications);
        updateUnreadCount();
    }

    /**
     * Update unread count badge
     */
    private void updateUnreadCount() {
        int unreadCount = notificationService.getUnreadCount();

        if (unreadCount > 0) {
            unreadCountLabel.setText(String.valueOf(unreadCount));
            unreadCountLabel.setVisible(true);
        } else {
            unreadCountLabel.setVisible(false);
        }
    }

    /**
     * Mark notification as read
     */
    private void handleMarkAsRead(Notification notification) {
        NotificationService.ServiceResult result =
                notificationService.markAsRead(notification.getNotificationId());

        if (result.isSuccess()) {
            loadNotifications(); // Refresh
        }
    }

    /**
     * Delete notification
     */
    private void handleDelete(Notification notification) {
        boolean confirmed = AlertUtil.showConfirmation(
                "Xác nhận xóa",
                "Bạn có chắc muốn xóa thông báo này?"
        );

        if (confirmed) {
            NotificationService.ServiceResult result =
                    notificationService.deleteNotification(notification.getNotificationId());

            if (result.isSuccess()) {
                AlertUtil.showSuccess(result.getMessage());
                loadNotifications();
            } else {
                AlertUtil.showError("Lỗi", result.getMessage());
            }
        }
    }

    /**
     * Mark all as read
     */
    @FXML
    private void handleMarkAllRead() {
        int unreadCount = notificationService.getUnreadCount();

        if (unreadCount == 0) {
            AlertUtil.showInfo("Thông báo", "Không có thông báo chưa đọc");
            return;
        }

        boolean confirmed = AlertUtil.showConfirmation(
                "Xác nhận",
                String.format("Đánh dấu tất cả %d thông báo đã đọc?", unreadCount)
        );

        if (confirmed) {
            NotificationService.ServiceResult result = notificationService.markAllAsRead();

            if (result.isSuccess()) {
                AlertUtil.showSuccess("Đã đánh dấu tất cả đã đọc");
                loadNotifications();
            } else {
                AlertUtil.showError("Lỗi", result.getMessage());
            }
        }
    }

    /**
     * Delete all notifications
     */
    @FXML
    private void handleDeleteAll() {
        int totalCount = notificationsTable.getItems().size();

        if (totalCount == 0) {
            AlertUtil.showInfo("Thông báo", "Không có thông báo để xóa");
            return;
        }

        boolean confirmed = AlertUtil.showConfirmation(
                "Xác nhận xóa tất cả",
                String.format("⚠️ Bạn có chắc muốn xóa TẤT CẢ %d thông báo?\nHành động này không thể hoàn tác!", totalCount)
        );

        if (confirmed) {
            NotificationService.ServiceResult result = notificationService.deleteAllNotifications();

            if (result.isSuccess()) {
                AlertUtil.showSuccess(result.getMessage());
                loadNotifications();
            } else {
                AlertUtil.showError("Lỗi", result.getMessage());
            }
        }
    }

    /**
     * Refresh notifications
     */
    @FXML
    private void handleRefresh() {
        loadNotifications();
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