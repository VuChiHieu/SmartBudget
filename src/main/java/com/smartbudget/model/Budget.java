package com.smartbudget.model;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Model class cho bảng Budget
 * Lưu thông tin ngân sách chi tiêu
 */
public class Budget {
    private int budgetId;
    private int userId;
    private int categoryId;
    private double amount;              // Số tiền ngân sách
    private String period;              // 'weekly', 'monthly', 'quarterly', 'yearly'
    private LocalDate startDate;
    private LocalDate endDate;
    private double alertThreshold;      // Mặc định 80%
    private int isActive;               // 1 = active, 0 = inactive
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    // ⭐ Thêm các fields để hiển thị
    private String categoryName;
    private String categoryIcon;
    private String categoryColor;
    private double spentAmount;         // ⭐ Chi tiêu thực tế

    // Constructor mặc định
    public Budget() {
        this.alertThreshold = 80.0;
        this.isActive = 1;
        this.spentAmount = 0;
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    // Constructor đầy đủ
    public Budget(int budgetId, int userId, int categoryId, double amount,
                  String period, LocalDate startDate, LocalDate endDate,
                  double alertThreshold, int isActive) {
        this();
        this.budgetId = budgetId;
        this.userId = userId;
        this.categoryId = categoryId;
        this.amount = amount;
        this.period = period;
        this.startDate = startDate;
        this.endDate = endDate;
        this.alertThreshold = alertThreshold;
        this.isActive = isActive;
    }

    // Getters and Setters
    public int getBudgetId() {
        return budgetId;
    }

    public void setBudgetId(int budgetId) {
        this.budgetId = budgetId;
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

    public double getAmount() {
        return amount;
    }

    public void setAmount(double amount) {
        this.amount = amount;
    }

    public String getPeriod() {
        return period;
    }

    public void setPeriod(String period) {
        this.period = period;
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

    public double getAlertThreshold() {
        return alertThreshold;
    }

    public void setAlertThreshold(double alertThreshold) {
        this.alertThreshold = alertThreshold;
    }

    public int getIsActive() {
        return isActive;
    }

    public void setIsActive(int isActive) {
        this.isActive = isActive;
    }

    public boolean isActive() {
        return isActive == 1;
    }

    public void setActive(boolean active) {
        this.isActive = active ? 1 : 0;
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

    public String getCategoryColor() {
        return categoryColor;
    }

    public void setCategoryColor(String categoryColor) {
        this.categoryColor = categoryColor;
    }

    public double getSpentAmount() {
        return spentAmount;
    }

    public void setSpentAmount(double spentAmount) {
        this.spentAmount = spentAmount;
    }

    // ⭐ Helper methods

    /**
     * Tính phần trăm sử dụng ngân sách
     */
    public double getUsagePercentage() {
        if (amount <= 0) return 0;
        return (spentAmount / amount) * 100;
    }

    /**
     * Tính số tiền còn lại
     */
    public double getRemainingAmount() {
        return Math.max(0, amount - spentAmount);
    }

    /**
     * Kiểm tra đã vượt ngân sách chưa
     */
    public boolean isExceeded() {
        return spentAmount > amount;
    }

    /**
     * Kiểm tra có vượt threshold cảnh báo không
     */
    public boolean isAlertTriggered() {
        return getUsagePercentage() >= alertThreshold;
    }

    /**
     * Lấy tên period thân thiện
     */
    public String getPeriodDisplay() {
        return switch (period) {
            case "weekly" -> "Hàng tuần";
            case "monthly" -> "Hàng tháng";
            case "quarterly" -> "Hàng quý";
            case "yearly" -> "Hàng năm";
            default -> period;
        };
    }

    /**
     * Lấy màu cho progress bar dựa trên usage %
     */
    public String getStatusColor() {
        double usage = getUsagePercentage();
        if (usage < 50) return "#4CAF50";      // Green
        if (usage < 80) return "#FFC107";      // Amber
        if (usage < 100) return "#FF9800";     // Orange
        return "#F44336";                       // Red
    }

    /**
     * Lấy status text
     */
    public String getStatus() {
        double usage = getUsagePercentage();
        if (usage < 50) return "Bình thường";
        if (usage < 80) return "Cảnh báo nhẹ";
        if (usage < 100) return "Cảnh báo";
        return "Đã vượt";
    }

    /**
     * ⭐ Kiểm tra đã vượt ngân sách chưa (spent > budget)
     */
    public boolean isOverBudget() {
        return spentAmount > amount;
    }

    /**
     * ⭐ Kiểm tra gần đạt ngưỡng cảnh báo (>= threshold)
     */
    public boolean isNearThreshold() {
        return getUsagePercentage() >= alertThreshold;
    }

    /**
     * Format hiển thị cho UI
     */
    public String getFormattedInfo() {
        return String.format(
                "%s - %,.0f₫ / %,.0f₫ (%.1f%%)",
                categoryName != null ? categoryName : "N/A",
                spentAmount,
                amount,
                getUsagePercentage()
        );
    }

    @Override
    public String toString() {
        return "Budget{" +
                "budgetId=" + budgetId +
                ", categoryName='" + categoryName + '\'' +
                ", amount=" + amount +
                ", spentAmount=" + spentAmount +
                ", period='" + period + '\'' +
                ", usage=" + String.format("%.1f%%", getUsagePercentage()) +
                '}';
    }
}