package com.smartbudget.model;

import java.time.LocalDateTime;

/**
 * Model class cho bảng Notification
 * Lưu thông tin thông báo hệ thống
 */
public class Notification {
    private int notificationId;
    private int userId;
    private String type;                // "budget_alert", "recurring_due", "insight", "system"
    private String title;
    private String message;
    private int isRead;                 // 1 = đã đọc, 0 = chưa đọc
    private String actionUrl;           // Đường dẫn hoặc hành động liên kết
    private LocalDateTime createdAt;

    // Constructor mặc định
    public Notification() {
        this.isRead = 0;
        this.createdAt = LocalDateTime.now();
    }

    // Constructor đầy đủ
    public Notification(int notificationId, int userId, String type, String title,
                        String message, int isRead, String actionUrl, LocalDateTime createdAt) {
        this.notificationId = notificationId;
        this.userId = userId;
        this.type = type;
        this.title = title;
        this.message = message;
        this.isRead = isRead;
        this.actionUrl = actionUrl;
        this.createdAt = createdAt;
    }

    // Constructor cho tạo mới
    public Notification(int userId, String type, String title, String message) {
        this();
        this.userId = userId;
        this.type = type;
        this.title = title;
        this.message = message;
    }

    // Getters and Setters
    public int getNotificationId() {
        return notificationId;
    }

    public void setNotificationId(int notificationId) {
        this.notificationId = notificationId;
    }

    public int getUserId() {
        return userId;
    }

    public void setUserId(int userId) {
        this.userId = userId;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public int getIsRead() {
        return isRead;
    }

    public void setIsRead(int isRead) {
        this.isRead = isRead;
    }

    public boolean isRead() {
        return this.isRead == 1;
    }

    public String getActionUrl() {
        return actionUrl;
    }

    public void setActionUrl(String actionUrl) {
        this.actionUrl = actionUrl;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    // Helper methods
    public String getTypeIcon() {
        return switch (type) {
            case "budget_alert" -> "🎯";
            case "recurring_due" -> "🔄";
            case "insight" -> "💡";
            case "system" -> "⚙️";
            default -> "🔔";
        };
    }

    public String getTypeDisplay() {
        return switch (type) {
            case "budget_alert" -> "Cảnh báo ngân sách";
            case "recurring_due" -> "Giao dịch định kỳ";
            case "insight" -> "Phân tích mới";
            case "system" -> "Thông báo hệ thống";
            default -> "Thông báo";
        };
    }

    public void markAsRead() {
        this.isRead = 1;
    }

    public void markAsUnread() {
        this.isRead = 0;
    }

    @Override
    public String toString() {
        return "Notification{" +
                "notificationId=" + notificationId +
                ", type='" + type + '\'' +
                ", title='" + title + '\'' +
                ", isRead=" + isRead +
                ", createdAt=" + createdAt +
                '}';
    }
}