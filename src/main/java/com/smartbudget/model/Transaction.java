package com.smartbudget.model;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Model class cho bảng Transaction
 * Lưu thông tin giao dịch thu/chi
 */
public class Transaction {
    private int transactionId;
    private int userId;
    private int categoryId;
    private String type;                // "income" hoặc "expense"
    private double amount;
    private LocalDate transactionDate;
    private String note;
    private String attachmentPath;
    private int isRecurring;            // 1 = giao dịch định kỳ
    private Integer recurringId;        // Foreign key (có thể null)
    private String location;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    // Thuộc tính bổ sung (không lưu trong DB)
    private String categoryName;        // Để hiển thị
    private String categoryIcon;        // Để hiển thị

    // Constructor mặc định
    public Transaction() {
        this.transactionDate = LocalDate.now();
        this.isRecurring = 0;
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    // Constructor đầy đủ
    public Transaction(int transactionId, int userId, int categoryId, String type,
                       double amount, LocalDate transactionDate, String note,
                       String attachmentPath, int isRecurring, Integer recurringId,
                       String location, LocalDateTime createdAt, LocalDateTime updatedAt) {
        this.transactionId = transactionId;
        this.userId = userId;
        this.categoryId = categoryId;
        this.type = type;
        this.amount = amount;
        this.transactionDate = transactionDate;
        this.note = note;
        this.attachmentPath = attachmentPath;
        this.isRecurring = isRecurring;
        this.recurringId = recurringId;
        this.location = location;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    // Constructor cho tạo mới
    public Transaction(int userId, int categoryId, String type, double amount,
                       LocalDate transactionDate, String note) {
        this();
        this.userId = userId;
        this.categoryId = categoryId;
        this.type = type;
        this.amount = amount;
        this.transactionDate = transactionDate;
        this.note = note;
    }

    // Getters and Setters
    public int getTransactionId() {
        return transactionId;
    }

    public void setTransactionId(int transactionId) {
        this.transactionId = transactionId;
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

    public LocalDate getTransactionDate() {
        return transactionDate;
    }

    public void setTransactionDate(LocalDate transactionDate) {
        this.transactionDate = transactionDate;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }

    public String getAttachmentPath() {
        return attachmentPath;
    }

    public void setAttachmentPath(String attachmentPath) {
        this.attachmentPath = attachmentPath;
    }

    public int getIsRecurring() {
        return isRecurring;
    }

    public void setIsRecurring(int isRecurring) {
        this.isRecurring = isRecurring;
    }

    public boolean isRecurring() {
        return this.isRecurring == 1;
    }

    public Integer getRecurringId() {
        return recurringId;
    }

    public void setRecurringId(Integer recurringId) {
        this.recurringId = recurringId;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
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
        return "Transaction{" +
                "transactionId=" + transactionId +
                ", type='" + type + '\'' +
                ", amount=" + amount +
                ", transactionDate=" + transactionDate +
                ", categoryName='" + categoryName + '\'' +
                ", note='" + note + '\'' +
                '}';
    }
}