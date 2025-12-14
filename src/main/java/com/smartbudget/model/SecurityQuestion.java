package com.smartbudget.model;

import java.time.LocalDateTime;

/**
 * Model cho bảng SecurityQuestion
 * Lưu các câu hỏi bảo mật có sẵn
 */
public class SecurityQuestion {
    private int questionId;
    private String questionText;
    private int displayOrder;
    private int isActive;
    private LocalDateTime createdAt;

    // Constructor mặc định
    public SecurityQuestion() {
        this.isActive = 1;
        this.createdAt = LocalDateTime.now();
    }

    // Constructor đầy đủ
    public SecurityQuestion(int questionId, String questionText, int displayOrder,
                            int isActive, LocalDateTime createdAt) {
        this.questionId = questionId;
        this.questionText = questionText;
        this.displayOrder = displayOrder;
        this.isActive = isActive;
        this.createdAt = createdAt;
    }

    // Getters and Setters
    public int getQuestionId() {
        return questionId;
    }

    public void setQuestionId(int questionId) {
        this.questionId = questionId;
    }

    public String getQuestionText() {
        return questionText;
    }

    public void setQuestionText(String questionText) {
        this.questionText = questionText;
    }

    public int getDisplayOrder() {
        return displayOrder;
    }

    public void setDisplayOrder(int displayOrder) {
        this.displayOrder = displayOrder;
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

    @Override
    public String toString() {
        return questionText; // Cho ComboBox/ListView hiển thị
    }
}