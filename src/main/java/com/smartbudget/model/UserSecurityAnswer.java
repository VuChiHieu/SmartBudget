package com.smartbudget.model;

import java.time.LocalDateTime;

/**
 * Model cho bảng UserSecurityAnswer
 * Lưu câu trả lời bảo mật của user (đã hash)
 */
public class UserSecurityAnswer {
    private int answerId;
    private int userId;
    private int questionId;
    private String answerHash;
    private String answerSalt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    // For display purpose
    private String questionText; // Không lưu DB, chỉ để hiển thị

    // Constructor mặc định
    public UserSecurityAnswer() {
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    // Constructor đầy đủ
    public UserSecurityAnswer(int answerId, int userId, int questionId,
                              String answerHash, String answerSalt,
                              LocalDateTime createdAt, LocalDateTime updatedAt) {
        this.answerId = answerId;
        this.userId = userId;
        this.questionId = questionId;
        this.answerHash = answerHash;
        this.answerSalt = answerSalt;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    // Constructor cho tạo mới
    public UserSecurityAnswer(int userId, int questionId, String answerHash, String answerSalt) {
        this();
        this.userId = userId;
        this.questionId = questionId;
        this.answerHash = answerHash;
        this.answerSalt = answerSalt;
    }

    // Getters and Setters
    public int getAnswerId() {
        return answerId;
    }

    public void setAnswerId(int answerId) {
        this.answerId = answerId;
    }

    public int getUserId() {
        return userId;
    }

    public void setUserId(int userId) {
        this.userId = userId;
    }

    public int getQuestionId() {
        return questionId;
    }

    public void setQuestionId(int questionId) {
        this.questionId = questionId;
    }

    public String getAnswerHash() {
        return answerHash;
    }

    public void setAnswerHash(String answerHash) {
        this.answerHash = answerHash;
    }

    public String getAnswerSalt() {
        return answerSalt;
    }

    public void setAnswerSalt(String answerSalt) {
        this.answerSalt = answerSalt;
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

    public String getQuestionText() {
        return questionText;
    }

    public void setQuestionText(String questionText) {
        this.questionText = questionText;
    }

    @Override
    public String toString() {
        return "UserSecurityAnswer{" +
                "answerId=" + answerId +
                ", userId=" + userId +
                ", questionId=" + questionId +
                ", questionText='" + questionText + '\'' +
                '}';
    }
}