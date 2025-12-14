package com.smartbudget.service;

import com.smartbudget.dao.AuditLogDAO;
import com.smartbudget.model.AuditLog;
import com.smartbudget.util.SessionManager;

import java.time.LocalDate;
import java.util.List;

/**
 * Service xử lý audit logging
 * ✅ Ghi nhân mọi hành động của user để theo dõi và audit
 */
public class AuditLogService {

    private final AuditLogDAO auditLogDAO;

    public AuditLogService() {
        this.auditLogDAO = new AuditLogDAO();
    }

    /**
     * Ghi nhân hành động đơn giản
     * @param action Hành động (LOGIN, DELETE_TRANSACTION, etc.)
     * @param entityType Loại đối tượng (Transaction, Category, etc.)
     * @param entityId ID của đối tượng
     */
    public void logAction(String action, String entityType, Integer entityId) {
        int userId = SessionManager.getInstance().getCurrentUserId();
        if (userId == -1) {
            System.out.println("⚠️ No user logged in for audit log");
            return;
        }

        logAction(userId, action, entityType, entityId, null, null);
    }

    /**
     * Ghi nhân hành động với chi tiết thay đổi
     * @param action Hành động
     * @param entityType Loại đối tượng
     * @param entityId ID của đối tượng
     * @param oldValue Giá trị cũ
     * @param newValue Giá trị mới
     */
    public void logAction(String action, String entityType, Integer entityId, String oldValue, String newValue) {
        int userId = SessionManager.getInstance().getCurrentUserId();
        if (userId == -1) {
            System.out.println("⚠️ No user logged in for audit log");
            return;
        }

        logAction(userId, action, entityType, entityId, oldValue, newValue);
    }

    /**
     * Ghi nhân hành động (internal - có userId)
     * @param userId User ID (có thể null nếu hành động do system)
     * @param action Hành động
     * @param entityType Loại đối tượng
     * @param entityId ID của đối tượng
     * @param oldValue Giá trị cũ
     * @param newValue Giá trị mới
     */
    public void logAction(Integer userId, String action, String entityType, Integer entityId, String oldValue, String newValue) {
        try {
            AuditLog auditLog = new AuditLog(userId, action, entityType, entityId, oldValue, newValue);

            // Lấy IP address (optional - hiện tại mock)
            auditLog.setIpAddress(getClientIP());

            // Lấy User Agent (optional - hiện tại mock)
            auditLog.setUserAgent(getClientUserAgent());

            // Insert vào database
            int logId = auditLogDAO.insert(auditLog);

            if (logId > 0) {
                System.out.println("✅ Audit log created: " + action + " on " + entityType + "#" + entityId);
            }

        } catch (Exception e) {
            System.err.println("⚠️ Error creating audit log: " + e.getMessage());
        }
    }

    /**
     * Log login action
     * @param userId User ID
     * @param username Username
     */
    public void logLogin(Integer userId, String username) {
        logAction(userId, "LOGIN", "User", userId, "", "Logged in");
        System.out.println("🔐 Login: " + username);
    }

    /**
     * Log logout action
     * @param userId User ID
     */
    public void logLogout(Integer userId) {
        logAction(userId, "LOGOUT", "User", userId, "", "Logged out");
        System.out.println("🔓 Logout: User " + userId);
    }

    /**
     * Log transaction creation
     * @param transactionId Transaction ID
     * @param type income/expense
     * @param amount Số tiền
     */
    public void logCreateTransaction(Integer transactionId, String type, double amount) {
        logAction("CREATE_TRANSACTION", "Transaction", transactionId,
                "", String.format("%s: %.0f ₫", type, amount));
    }

    /**
     * Log transaction update
     * @param transactionId Transaction ID
     * @param oldValue Giá trị cũ
     * @param newValue Giá trị mới
     */
    public void logUpdateTransaction(Integer transactionId, String oldValue, String newValue) {
        logAction("UPDATE_TRANSACTION", "Transaction", transactionId, oldValue, newValue);
    }

    /**
     * Log transaction deletion
     * @param transactionId Transaction ID
     * @param details Chi tiết (ví dụ: "Deleted: 100,000 ₫")
     */
    public void logDeleteTransaction(Integer transactionId, String details) {
        logAction("DELETE_TRANSACTION", "Transaction", transactionId, details, "");
    }

    /**
     * Log category creation
     * @param categoryId Category ID
     * @param categoryName Category name
     */
    public void logCreateCategory(Integer categoryId, String categoryName) {
        logAction("CREATE_CATEGORY", "Category", categoryId, "", categoryName);
    }

    /**
     * Log category update
     * @param categoryId Category ID
     * @param oldName Tên cũ
     * @param newName Tên mới
     */
    public void logUpdateCategory(Integer categoryId, String oldName, String newName) {
        logAction("UPDATE_CATEGORY", "Category", categoryId, oldName, newName);
    }

    /**
     * Log category deletion
     * @param categoryId Category ID
     * @param categoryName Category name
     */
    public void logDeleteCategory(Integer categoryId, String categoryName) {
        logAction("DELETE_CATEGORY", "Category", categoryId, categoryName, "");
    }

    /**
     * Log budget creation
     * @param budgetId Budget ID
     * @param categoryName Category name
     * @param amount Amount
     */
    public void logCreateBudget(Integer budgetId, String categoryName, double amount) {
        logAction("CREATE_BUDGET", "Budget", budgetId,
                "", String.format("%s: %.0f ₫", categoryName, amount));
    }

    /**
     * Log budget update
     * @param budgetId Budget ID
     * @param oldAmount Số tiền cũ
     * @param newAmount Số tiền mới
     */
    public void logUpdateBudget(Integer budgetId, double oldAmount, double newAmount) {
        logAction("UPDATE_BUDGET", "Budget", budgetId,
                String.format("%.0f ₫", oldAmount),
                String.format("%.0f ₫", newAmount));
    }

    /**
     * Log budget deletion
     * @param budgetId Budget ID
     * @param categoryName Category name
     */
    public void logDeleteBudget(Integer budgetId, String categoryName) {
        logAction("DELETE_BUDGET", "Budget", budgetId, categoryName, "");
    }

    /**
     * Log password change
     * @param userId User ID
     */
    public void logPasswordChange(Integer userId) {
        logAction(userId, "CHANGE_PASSWORD", "User", userId, "", "Password changed");
    }

    /**
     * Log profile update
     * @param userId User ID
     * @param oldValue Old profile
     * @param newValue New profile
     */
    public void logUpdateProfile(Integer userId, String oldValue, String newValue) {
        logAction(userId, "UPDATE_PROFILE", "User", userId, oldValue, newValue);
    }

    /**
     * Log settings update
     * @param userId User ID
     * @param settingName Tên setting
     * @param oldValue Giá trị cũ
     * @param newValue Giá trị mới
     */
    public void logUpdateSettings(Integer userId, String settingName, String oldValue, String newValue) {
        logAction(userId, "UPDATE_SETTINGS", "UserSettings", userId,
                settingName + ": " + oldValue,
                settingName + ": " + newValue);
    }

    /**
     * Log data export
     * @param format Format (PDF, JSON, CSV)
     */
    public void logExportData(String format) {
        logAction("EXPORT_DATA", "Report", null, "", format);
    }

    /**
     * Log data import
     * @param format Format (JSON, CSV)
     * @param recordCount Số record
     */
    public void logImportData(String format, int recordCount) {
        logAction("IMPORT_DATA", "Import", null, "", format + ": " + recordCount + " records");
    }

    /**
     * Lấy audit logs của user hiện tại
     * @return List AuditLog
     */
    public List<AuditLog> getCurrentUserLogs() {
        int userId = SessionManager.getInstance().getCurrentUserId();
        if (userId == -1) {
            return List.of();
        }
        return auditLogDAO.findByUserId(userId);
    }

    /**
     * Lấy audit logs gần đây của user
     * @param limit Số lượng
     * @return List AuditLog
     */
    public List<AuditLog> getRecentLogs(int limit) {
        int userId = SessionManager.getInstance().getCurrentUserId();
        if (userId == -1) {
            return List.of();
        }
        return auditLogDAO.findRecentByUserId(userId, limit);
    }

    /**
     * Lấy logs theo action
     * @param action Action type
     * @return List AuditLog
     */
    public List<AuditLog> getLogsByAction(String action) {
        int userId = SessionManager.getInstance().getCurrentUserId();
        if (userId == -1) {
            return List.of();
        }
        return auditLogDAO.findByAction(userId, action);
    }

    /**
     * Lấy logs theo entity type
     * @param entityType Entity type
     * @return List AuditLog
     */
    public List<AuditLog> getLogsByEntityType(String entityType) {
        int userId = SessionManager.getInstance().getCurrentUserId();
        if (userId == -1) {
            return List.of();
        }
        return auditLogDAO.findByEntityType(userId, entityType);
    }

    /**
     * Lấy logs theo khoảng thời gian
     * @param startDate Ngày bắt đầu
     * @param endDate Ngày kết thúc
     * @return List AuditLog
     */
    public List<AuditLog> getLogsByDateRange(LocalDate startDate, LocalDate endDate) {
        int userId = SessionManager.getInstance().getCurrentUserId();
        if (userId == -1) {
            return List.of();
        }
        return auditLogDAO.findByDateRange(userId, startDate, endDate);
    }

    /**
     * Lấy login history
     * @return List AuditLog (LOGIN/LOGOUT actions)
     */
    public List<AuditLog> getLoginHistory() {
        int userId = SessionManager.getInstance().getCurrentUserId();
        if (userId == -1) {
            return List.of();
        }
        return auditLogDAO.findLoginHistory(userId);
    }

    /**
     * Lấy logs có thay đổi dữ liệu
     * @return List AuditLog
     */
    public List<AuditLog> getLogsWithChanges() {
        int userId = SessionManager.getInstance().getCurrentUserId();
        if (userId == -1) {
            return List.of();
        }
        return auditLogDAO.findWithChanges(userId);
    }

    /**
     * Đếm logs của user
     * @return Số lượng
     */
    public int getLogCount() {
        int userId = SessionManager.getInstance().getCurrentUserId();
        if (userId == -1) {
            return 0;
        }
        return auditLogDAO.countByUserId(userId);
    }

    /**
     * Dọn dẹp logs cũ (hơn 90 ngày)
     * @return Số logs đã xóa
     */
    public int cleanupOldLogs() {
        int userId = SessionManager.getInstance().getCurrentUserId();
        if (userId == -1) {
            return 0;
        }
        return auditLogDAO.deleteOldLogs(userId, 90);
    }

    /**
     * Xóa tất cả logs của user (cần xác nhận)
     * @return true nếu thành công
     */
    public boolean deleteAllLogs() {
        int userId = SessionManager.getInstance().getCurrentUserId();
        if (userId == -1) {
            return false;
        }
        return auditLogDAO.deleteAllByUserId(userId);
    }

    /**
     * Lấy IP address client (mock hiện tại)
     * TODO: Lấy IP từ HTTP request
     */
    private String getClientIP() {
        return "127.0.0.1"; // Mock
    }

    /**
     * Lấy User Agent (mock hiện tại)
     * TODO: Lấy từ HTTP request headers
     */
    private String getClientUserAgent() {
        return "JavaFX/17"; // Mock
    }
}