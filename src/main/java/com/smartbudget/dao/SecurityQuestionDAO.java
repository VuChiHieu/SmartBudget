package com.smartbudget.dao;

import com.smartbudget.model.SecurityQuestion;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * DAO cho bảng SecurityQuestion
 */
public class SecurityQuestionDAO {

    /**
     * Lấy tất cả câu hỏi bảo mật đang active
     */
    public List<SecurityQuestion> getAllActiveQuestions() {
        List<SecurityQuestion> questions = new ArrayList<>();
        String sql = """
            SELECT * FROM SecurityQuestion 
            WHERE is_active = 1 
            ORDER BY display_order, question_id
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) {
                questions.add(mapResultSetToQuestion(rs));
            }

            System.out.println("✅ Loaded " + questions.size() + " security questions");

        } catch (SQLException e) {
            System.err.println("❌ Error loading security questions: " + e.getMessage());
            e.printStackTrace();
        }

        return questions;
    }

    /**
     * Tìm câu hỏi theo ID
     */
    public SecurityQuestion findById(int questionId) {
        String sql = "SELECT * FROM SecurityQuestion WHERE question_id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, questionId);

            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return mapResultSetToQuestion(rs);
                }
            }

        } catch (SQLException e) {
            System.err.println("❌ Error finding security question: " + e.getMessage());
        }

        return null;
    }

    /**
     * Map ResultSet sang SecurityQuestion
     */
    private SecurityQuestion mapResultSetToQuestion(ResultSet rs) throws SQLException {
        SecurityQuestion question = new SecurityQuestion();
        question.setQuestionId(rs.getInt("question_id"));
        question.setQuestionText(rs.getString("question_text"));
        question.setDisplayOrder(rs.getInt("display_order"));
        question.setIsActive(rs.getInt("is_active"));

        // Parse created_at
        String createdAtStr = rs.getString("created_at");
        if (createdAtStr != null) {
            try {
                question.setCreatedAt(LocalDateTime.parse(createdAtStr.replace(" ", "T")));
            } catch (Exception e) {
                question.setCreatedAt(LocalDateTime.now());
            }
        }

        return question;
    }
}