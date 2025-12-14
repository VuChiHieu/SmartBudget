package com.smartbudget.dao;

import com.smartbudget.model.UserSecurityAnswer;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * DAO cho bảng UserSecurityAnswer
 */
public class UserSecurityAnswerDAO {

    /**
     * Insert câu trả lời bảo mật mới
     */
    public int insert(UserSecurityAnswer answer) {
        String sql = """
            INSERT INTO UserSecurityAnswer (user_id, question_id, answer_hash, answer_salt, created_at)
            VALUES (?, ?, ?, ?, ?)
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            pstmt.setInt(1, answer.getUserId());
            pstmt.setInt(2, answer.getQuestionId());
            pstmt.setString(3, answer.getAnswerHash());
            pstmt.setString(4, answer.getAnswerSalt());
            pstmt.setString(5, Timestamp.valueOf(LocalDateTime.now()).toString());

            int affectedRows = pstmt.executeUpdate();

            if (affectedRows > 0) {
                try (ResultSet rs = pstmt.getGeneratedKeys()) {
                    if (rs.next()) {
                        int answerId = rs.getInt(1);
                        answer.setAnswerId(answerId);
                        System.out.println("✅ Security answer saved: ID " + answerId);
                        return answerId;
                    }
                }
            }

        } catch (SQLException e) {
            System.err.println("❌ Error inserting security answer: " + e.getMessage());
            e.printStackTrace();
        }

        return -1;
    }

    /**
     * Lấy tất cả câu trả lời của user (kèm question text)
     */
    public List<UserSecurityAnswer> findByUserId(int userId) {
        List<UserSecurityAnswer> answers = new ArrayList<>();
        String sql = """
            SELECT usa.*, sq.question_text
            FROM UserSecurityAnswer usa
            JOIN SecurityQuestion sq ON usa.question_id = sq.question_id
            WHERE usa.user_id = ?
            ORDER BY usa.answer_id
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, userId);

            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    UserSecurityAnswer answer = mapResultSetToAnswer(rs);
                    answer.setQuestionText(rs.getString("question_text"));
                    answers.add(answer);
                }
            }

            System.out.println("✅ Found " + answers.size() + " security answers for user " + userId);

        } catch (SQLException e) {
            System.err.println("❌ Error finding security answers: " + e.getMessage());
        }

        return answers;
    }

    /**
     * Lấy câu trả lời theo user_id và question_id
     */
    public UserSecurityAnswer findByUserAndQuestion(int userId, int questionId) {
        String sql = """
            SELECT usa.*, sq.question_text
            FROM UserSecurityAnswer usa
            JOIN SecurityQuestion sq ON usa.question_id = sq.question_id
            WHERE usa.user_id = ? AND usa.question_id = ?
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, userId);
            pstmt.setInt(2, questionId);

            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    UserSecurityAnswer answer = mapResultSetToAnswer(rs);
                    answer.setQuestionText(rs.getString("question_text"));
                    return answer;
                }
            }

        } catch (SQLException e) {
            System.err.println("❌ Error finding security answer: " + e.getMessage());
        }

        return null;
    }

    /**
     * Đếm số câu trả lời của user
     */
    public int countByUserId(int userId) {
        String sql = "SELECT COUNT(*) FROM UserSecurityAnswer WHERE user_id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, userId);

            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }

        } catch (SQLException e) {
            System.err.println("❌ Error counting security answers: " + e.getMessage());
        }

        return 0;
    }

    /**
     * Xóa tất cả câu trả lời của user
     */
    public boolean deleteByUserId(int userId) {
        String sql = "DELETE FROM UserSecurityAnswer WHERE user_id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, userId);
            int deleted = pstmt.executeUpdate();

            if (deleted > 0) {
                System.out.println("✅ Deleted " + deleted + " security answers for user " + userId);
                return true;
            }

        } catch (SQLException e) {
            System.err.println("❌ Error deleting security answers: " + e.getMessage());
        }

        return false;
    }

    /**
     * Map ResultSet sang UserSecurityAnswer
     */
    private UserSecurityAnswer mapResultSetToAnswer(ResultSet rs) throws SQLException {
        UserSecurityAnswer answer = new UserSecurityAnswer();
        answer.setAnswerId(rs.getInt("answer_id"));
        answer.setUserId(rs.getInt("user_id"));
        answer.setQuestionId(rs.getInt("question_id"));
        answer.setAnswerHash(rs.getString("answer_hash"));
        answer.setAnswerSalt(rs.getString("answer_salt"));

        // Parse timestamps
        String createdAtStr = rs.getString("created_at");
        if (createdAtStr != null) {
            try {
                answer.setCreatedAt(LocalDateTime.parse(createdAtStr.replace(" ", "T")));
            } catch (Exception e) {
                answer.setCreatedAt(LocalDateTime.now());
            }
        }

        String updatedAtStr = rs.getString("updated_at");
        if (updatedAtStr != null) {
            try {
                answer.setUpdatedAt(LocalDateTime.parse(updatedAtStr.replace(" ", "T")));
            } catch (Exception e) {
                answer.setUpdatedAt(LocalDateTime.now());
            }
        }

        return answer;
    }
}