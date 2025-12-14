package com.smartbudget.model;

import java.time.LocalDateTime;

/**
 * Model class cho bảng BackupHistory
 * Lưu lịch sử sao lưu dữ liệu
 */
public class BackupHistory {
    private int backupId;
    private int userId;
    private String backupPath;          // Đường dẫn file backup
    private long backupSize;            // Kích thước (bytes)
    private String backupType;          // "manual" hoặc "auto"
    private String status;              // "completed", "failed", "in_progress"
    private LocalDateTime createdAt;

    // Constructor mặc định
    public BackupHistory() {
        this.status = "completed";
        this.createdAt = LocalDateTime.now();
    }

    // Constructor đầy đủ
    public BackupHistory(int backupId, int userId, String backupPath, long backupSize,
                         String backupType, String status, LocalDateTime createdAt) {
        this.backupId = backupId;
        this.userId = userId;
        this.backupPath = backupPath;
        this.backupSize = backupSize;
        this.backupType = backupType;
        this.status = status;
        this.createdAt = createdAt;
    }

    // Constructor cho tạo mới
    public BackupHistory(int userId, String backupPath, long backupSize, String backupType) {
        this();
        this.userId = userId;
        this.backupPath = backupPath;
        this.backupSize = backupSize;
        this.backupType = backupType;
    }

    // Getters and Setters
    public int getBackupId() {
        return backupId;
    }

    public void setBackupId(int backupId) {
        this.backupId = backupId;
    }

    public int getUserId() {
        return userId;
    }

    public void setUserId(int userId) {
        this.userId = userId;
    }

    public String getBackupPath() {
        return backupPath;
    }

    public void setBackupPath(String backupPath) {
        this.backupPath = backupPath;
    }

    public long getBackupSize() {
        return backupSize;
    }

    public void setBackupSize(long backupSize) {
        this.backupSize = backupSize;
    }

    public String getBackupType() {
        return backupType;
    }

    public void setBackupType(String backupType) {
        this.backupType = backupType;
    }

    public String getBackupTypeDisplay() {
        return "manual".equals(backupType) ? "Thủ công" : "Tự động";
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getStatusDisplay() {
        return switch (status) {
            case "completed" -> "Hoàn thành";
            case "failed" -> "Thất bại";
            case "in_progress" -> "Đang xử lý";
            default -> status;
        };
    }

    public boolean isCompleted() {
        return "completed".equals(this.status);
    }

    public boolean isFailed() {
        return "failed".equals(this.status);
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    // Helper methods
    public String getBackupSizeFormatted() {
        if (backupSize < 1024) {
            return backupSize + " B";
        } else if (backupSize < 1024 * 1024) {
            return String.format("%.2f KB", backupSize / 1024.0);
        } else if (backupSize < 1024 * 1024 * 1024) {
            return String.format("%.2f MB", backupSize / (1024.0 * 1024));
        } else {
            return String.format("%.2f GB", backupSize / (1024.0 * 1024 * 1024));
        }
    }

    public String getFileName() {
        if (backupPath == null) return "";
        int lastSeparator = Math.max(backupPath.lastIndexOf('/'), backupPath.lastIndexOf('\\'));
        return lastSeparator >= 0 ? backupPath.substring(lastSeparator + 1) : backupPath;
    }

    @Override
    public String toString() {
        return "BackupHistory{" +
                "backupId=" + backupId +
                ", userId=" + userId +
                ", backupPath='" + backupPath + '\'' +
                ", backupSize=" + getBackupSizeFormatted() +
                ", backupType='" + backupType + '\'' +
                ", status='" + status + '\'' +
                ", createdAt=" + createdAt +
                '}';
    }
}