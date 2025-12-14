package com.smartbudget.model;

import java.time.LocalDateTime;

/**
 * Model class cho bảng AuditLog
 * Lưu nhật ký hoạt động của người dùng và hệ thống
 */
public class AuditLog {
    private int logId;
    private Integer userId;             // Có thể null nếu hành động do hệ thống
    private String action;              // INSERT, UPDATE, DELETE, LOGIN, LOGOUT, etc.
    private String entityType;          // Transaction, Category, Budget, User, etc.
    private Integer entityId;           // ID của đối tượng bị tác động
    private String oldValue;            // Dữ liệu trước khi thay đổi (JSON/text)
    private String newValue;            // Dữ liệu sau khi thay đổi (JSON/text)
    private String ipAddress;           // Địa chỉ IP
    private String userAgent;           // Thông tin trình duyệt/thiết bị
    private LocalDateTime createdAt;

    // Constructor mặc định
    public AuditLog() {
        this.createdAt = LocalDateTime.now();
    }

    // Constructor đầy đủ
    public AuditLog(int logId, Integer userId, String action, String entityType,
                    Integer entityId, String oldValue, String newValue,
                    String ipAddress, String userAgent, LocalDateTime createdAt) {
        this.logId = logId;
        this.userId = userId;
        this.action = action;
        this.entityType = entityType;
        this.entityId = entityId;
        this.oldValue = oldValue;
        this.newValue = newValue;
        this.ipAddress = ipAddress;
        this.userAgent = userAgent;
        this.createdAt = createdAt;
    }

    // Constructor cho tạo log đơn giản
    public AuditLog(Integer userId, String action, String entityType, Integer entityId) {
        this();
        this.userId = userId;
        this.action = action;
        this.entityType = entityType;
        this.entityId = entityId;
    }

    // Constructor cho tạo log với giá trị cũ/mới
    public AuditLog(Integer userId, String action, String entityType,
                    Integer entityId, String oldValue, String newValue) {
        this();
        this.userId = userId;
        this.action = action;
        this.entityType = entityType;
        this.entityId = entityId;
        this.oldValue = oldValue;
        this.newValue = newValue;
    }

    // Getters and Setters
    public int getLogId() {
        return logId;
    }

    public void setLogId(int logId) {
        this.logId = logId;
    }

    public Integer getUserId() {
        return userId;
    }

    public void setUserId(Integer userId) {
        this.userId = userId;
    }

    public String getAction() {
        return action;
    }

    public void setAction(String action) {
        this.action = action;
    }

    public String getEntityType() {
        return entityType;
    }

    public void setEntityType(String entityType) {
        this.entityType = entityType;
    }

    public Integer getEntityId() {
        return entityId;
    }

    public void setEntityId(Integer entityId) {
        this.entityId = entityId;
    }

    public String getOldValue() {
        return oldValue;
    }

    public void setOldValue(String oldValue) {
        this.oldValue = oldValue;
    }

    public String getNewValue() {
        return newValue;
    }

    public void setNewValue(String newValue) {
        this.newValue = newValue;
    }

    public String getIpAddress() {
        return ipAddress;
    }

    public void setIpAddress(String ipAddress) {
        this.ipAddress = ipAddress;
    }

    public String getUserAgent() {
        return userAgent;
    }

    public void setUserAgent(String userAgent) {
        this.userAgent = userAgent;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    // Helper methods
    public String getActionDisplay() {
        return switch (action) {
            case "LOGIN" -> "Đăng nhập";
            case "LOGOUT" -> "Đăng xuất";
            case "CREATE_TRANSACTION" -> "Thêm giao dịch";
            case "UPDATE_TRANSACTION" -> "Sửa giao dịch";
            case "DELETE_TRANSACTION" -> "Xóa giao dịch";
            case "CREATE_CATEGORY" -> "Thêm danh mục";
            case "UPDATE_CATEGORY" -> "Sửa danh mục";
            case "DELETE_CATEGORY" -> "Xóa danh mục";
            case "CREATE_BUDGET" -> "Thêm ngân sách";
            case "UPDATE_BUDGET" -> "Sửa ngân sách";
            case "DELETE_BUDGET" -> "Xóa ngân sách";
            case "CHANGE_PASSWORD" -> "Đổi mật khẩu";
            case "EXPORT_DATA" -> "Xuất dữ liệu";
            case "IMPORT_DATA" -> "Nhập dữ liệu";
            case "UPDATE_PROFILE" -> "Cập nhật thông tin";
            case "UPDATE_SETTINGS" -> "Cập nhật cài đặt";
            default -> action;
        };
    }

    public String getActionIcon() {
        return switch (action) {
            case "LOGIN", "LOGOUT" -> "🔐";
            case "CREATE_TRANSACTION", "UPDATE_TRANSACTION", "DELETE_TRANSACTION" -> "💰";
            case "CREATE_CATEGORY", "UPDATE_CATEGORY", "DELETE_CATEGORY" -> "📁";
            case "CREATE_BUDGET", "UPDATE_BUDGET", "DELETE_BUDGET" -> "🎯";
            case "CHANGE_PASSWORD" -> "🔒";
            case "EXPORT_DATA", "IMPORT_DATA" -> "💾";
            case "UPDATE_PROFILE" -> "👤";
            case "UPDATE_SETTINGS" -> "⚙️";
            default -> "📝";
        };
    }

    public boolean hasChanges() {
        return oldValue != null && newValue != null && !oldValue.equals(newValue);
    }

    @Override
    public String toString() {
        return "AuditLog{" +
                "logId=" + logId +
                ", userId=" + userId +
                ", action='" + action + '\'' +
                ", entityType='" + entityType + '\'' +
                ", entityId=" + entityId +
                ", createdAt=" + createdAt +
                '}';
    }
}