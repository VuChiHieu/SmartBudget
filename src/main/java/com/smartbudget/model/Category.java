package com.smartbudget.model;

import java.time.LocalDateTime;

/**
 * Model class cho bảng Category
 * Lưu thông tin danh mục thu/chi
 */
public class Category {
    private int categoryId;
    private int userId;
    private String categoryName;
    private String type;            // "income" hoặc "expense"
    private String icon;            // Emoji icon
    private String color;           // Hex color code
    private int isDefault;          // 1 = danh mục mặc định hệ thống
    private int isActive;           // 1 = đang hoạt động
    private int displayOrder;       // Thứ tự hiển thị
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    // Constructor mặc định
    public Category() {
        this.icon = "📁";
        this.color = "#3B82F6";
        this.isDefault = 0;
        this.isActive = 1;
        this.displayOrder = 0;
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    // Constructor đầy đủ
    public Category(int categoryId, int userId, String categoryName, String type,
                    String icon, String color, int isDefault, int isActive,
                    int displayOrder, LocalDateTime createdAt, LocalDateTime updatedAt) {
        this.categoryId = categoryId;
        this.userId = userId;
        this.categoryName = categoryName;
        this.type = type;
        this.icon = icon;
        this.color = color;
        this.isDefault = isDefault;
        this.isActive = isActive;
        this.displayOrder = displayOrder;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    // Constructor cho tạo mới (không có ID)
    public Category(int userId, String categoryName, String type, String icon, String color) {
        this();
        this.userId = userId;
        this.categoryName = categoryName;
        this.type = type;
        this.icon = icon;
        this.color = color;
    }

    // Getters and Setters
    public int getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(int categoryId) {
        this.categoryId = categoryId;
    }

    public int getUserId() {
        return userId;
    }

    public void setUserId(int userId) {
        this.userId = userId;
    }

    public String getCategoryName() {
        return categoryName;
    }

    public void setCategoryName(String categoryName) {
        this.categoryName = categoryName;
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

    public String getIcon() {
        return icon;
    }

    public void setIcon(String icon) {
        this.icon = icon;
    }

    public String getColor() {
        return color;
    }

    public void setColor(String color) {
        this.color = color;
    }

    public int getIsDefault() {
        return isDefault;
    }

    public void setIsDefault(int isDefault) {
        this.isDefault = isDefault;
    }

    public boolean isDefault() {
        return this.isDefault == 1;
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

    public int getDisplayOrder() {
        return displayOrder;
    }

    public void setDisplayOrder(int displayOrder) {
        this.displayOrder = displayOrder;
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

    @Override
    public String toString() {
        return icon + " " + categoryName; // Để hiển thị trong ComboBox
    }

    public String toDetailString() {
        return "Category{" +
                "categoryId=" + categoryId +
                ", userId=" + userId +
                ", categoryName='" + categoryName + '\'' +
                ", type='" + type + '\'' +
                ", icon='" + icon + '\'' +
                ", color='" + color + '\'' +
                ", isDefault=" + isDefault +
                ", isActive=" + isActive +
                '}';
    }
}