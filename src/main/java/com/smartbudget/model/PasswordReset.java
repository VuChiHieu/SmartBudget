package com.smartbudget.model;

import java.time.LocalDateTime;

/**
 * Model class cho bảng PasswordReset
 * Lưu thông tin yêu cầu đặt lại mật khẩu
 */
public class PasswordReset {
    private int resetId;
    private int userId;
    private String resetToken;          // UNIQUE token để xác thực
    private LocalDateTime expiresAt;    // Thời gian hết hạn
    private int isUsed;                 // 1 = đã sử dụng, 0 = chưa sử dụng
    private LocalDateTime createdAt;

    // Constructor mặc định
    public PasswordReset() {
        this.isUsed = 0;
        this.createdAt = LocalDateTime.now();
        // Token mặc định hết hạn sau 1 giờ
        this.expiresAt = LocalDateTime.now().plusHours(1);
    }

    // Constructor đầy đủ
    public PasswordReset(int resetId, int userId, String resetToken,
                         LocalDateTime expiresAt, int isUsed, LocalDateTime createdAt) {
        this.resetId = resetId;
        this.userId = userId;
        this.resetToken = resetToken;
        this.expiresAt = expiresAt;
        this.isUsed = isUsed;
        this.createdAt = createdAt;
    }

    // Constructor cho tạo mới
    public PasswordReset(int userId, String resetToken) {
        this();
        this.userId = userId;
        this.resetToken = resetToken;
    }

    // Constructor với custom expiration
    public PasswordReset(int userId, String resetToken, int hoursToExpire) {
        this();
        this.userId = userId;
        this.resetToken = resetToken;
        this.expiresAt = LocalDateTime.now().plusHours(hoursToExpire);
    }

    // Getters and Setters
    public int getResetId() {
        return resetId;
    }

    public void setResetId(int resetId) {
        this.resetId = resetId;
    }

    public int getUserId() {
        return userId;
    }

    public void setUserId(int userId) {
        this.userId = userId;
    }

    public String getResetToken() {
        return resetToken;
    }

    public void setResetToken(String resetToken) {
        this.resetToken = resetToken;
    }

    public LocalDateTime getExpiresAt() {
        return expiresAt;
    }

    public void setExpiresAt(LocalDateTime expiresAt) {
        this.expiresAt = expiresAt;
    }

    public int getIsUsed() {
        return isUsed;
    }

    public void setIsUsed(int isUsed) {
        this.isUsed = isUsed;
    }

    public boolean isUsed() {
        return this.isUsed == 1;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    // ✅ FIXED: Helper methods với null check
    public boolean isExpired() {
        if (expiresAt == null) {
            System.err.println("⚠️ expiresAt is null for reset_id: " + resetId);
            return true; // Coi như hết hạn nếu null
        }
        return LocalDateTime.now().isAfter(this.expiresAt);
    }

    public boolean isValid() {
        if (expiresAt == null) {
            System.err.println("⚠️ expiresAt is null - token invalid");
            return false;
        }
        return !isUsed() && !isExpired();
    }

    public void markAsUsed() {
        this.isUsed = 1;
    }

    public long getMinutesUntilExpiry() {
        if (expiresAt == null || isExpired()) return 0;
        return java.time.Duration.between(LocalDateTime.now(), this.expiresAt).toMinutes();
    }

    @Override
    public String toString() {
        return "PasswordReset{" +
                "resetId=" + resetId +
                ", userId=" + userId +
                ", resetToken='" + (resetToken != null ? resetToken.substring(0, Math.min(10, resetToken.length())) + "..." : "null") + "'" +
                ", expiresAt=" + expiresAt +
                ", isUsed=" + isUsed +
                ", isValid=" + isValid() +
                '}';
    }
}