package com.smartbudget.model;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Model class cho bảng RecurringTransaction
 * Lưu thông tin giao dịch định kỳ
 */
public class RecurringTransaction {
    private int recurringId;
    private int userId;
    private int categoryId;
    private String type;                // "income" hoặc "expense"
    private double amount;
    private String frequency;           // "daily", "weekly", "monthly", "yearly"
    private LocalDate startDate;
    private LocalDate endDate;          // Có thể null
    private LocalDate nextOccurrence;
    private String note;
    private int isActive;               // 1 = còn hiệu lực
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    // Thuộc tính bổ sung
    private String categoryName;
    private String categoryIcon;

    // Constructor mặc định
    public RecurringTransaction() {
        this.startDate = LocalDate.now();
        this.nextOccurrence = LocalDate.now();
        this.isActive = 1;
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    // Constructor đầy đủ
    public RecurringTransaction(int recurringId, int userId, int categoryId, String type,
                                double amount, String frequency, LocalDate startDate,
                                LocalDate endDate, LocalDate nextOccurrence, String note,
                                int isActive, LocalDateTime createdAt, LocalDateTime updatedAt) {
        this.recurringId = recurringId;
        this.userId = userId;
        this.categoryId = categoryId;
        this.type = type;
        this.amount = amount;
        this.frequency = frequency;
        this.startDate = startDate;
        this.endDate = endDate;
        this.nextOccurrence = nextOccurrence;
        this.note = note;
        this.isActive = isActive;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    // Constructor cho tạo mới
    public RecurringTransaction(int userId, int categoryId, String type, double amount,
                                String frequency, LocalDate startDate, String note) {
        this();
        this.userId = userId;
        this.categoryId = categoryId;
        this.type = type;
        this.amount = amount;
        this.frequency = frequency;
        this.startDate = startDate;
        this.note = note;
    }

    // Getters and Setters
    public int getRecurringId() {
        return recurringId;
    }

    public void setRecurringId(int recurringId) {
        this.recurringId = recurringId;
    }

    public int getUserId() {
        return userId;
    }

    public void setUserId(int userId) {
        this.userId = userId;
    }

    public int getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(int categoryId) {
        this.categoryId = categoryId;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public boolean isIncome() {
        return "income".equals(this.type);
    }

    public boolean isExpense() {
        return "expense".equals(this.type);
    }

    public double getAmount() {
        return amount;
    }

    public void setAmount(double amount) {
        this.amount = amount;
    }

    public String getFrequency() {
        return frequency;
    }

    public void setFrequency(String frequency) {
        this.frequency = frequency;
    }

    public String getFrequencyDisplay() {
        return switch (frequency) {
            case "daily" -> "Hàng ngày";
            case "weekly" -> "Hàng tuần";
            case "monthly" -> "Hàng tháng";
            case "yearly" -> "Hàng năm";
            default -> frequency;
        };
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public void setStartDate(LocalDate startDate) {
        this.startDate = startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public void setEndDate(LocalDate endDate) {
        this.endDate = endDate;
    }

    public LocalDate getNextOccurrence() {
        return nextOccurrence;
    }

    public void setNextOccurrence(LocalDate nextOccurrence) {
        this.nextOccurrence = nextOccurrence;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }

    public int getIsActive() {
        return isActive;
    }

    public void setIsActive(int isActive) {
        this.isActive = isActive;
    }

    public boolean isActive() {
        return this.isActive == 1;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    // Thuộc tính bổ sung
    public String getCategoryName() {
        return categoryName;
    }

    public void setCategoryName(String categoryName) {
        this.categoryName = categoryName;
    }

    public String getCategoryIcon() {
        return categoryIcon;
    }

    public void setCategoryIcon(String categoryIcon) {
        this.categoryIcon = categoryIcon;
    }

    @Override
    public String toString() {
        return "RecurringTransaction{" +
                "recurringId=" + recurringId +
                ", type='" + type + '\'' +
                ", amount=" + amount +
                ", frequency='" + frequency + '\'' +
                ", nextOccurrence=" + nextOccurrence +
                ", isActive=" + isActive +
                '}';
    }
}