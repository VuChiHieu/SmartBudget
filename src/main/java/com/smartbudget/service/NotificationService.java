package com.smartbudget.service;

import com.smartbudget.dao.NotificationDAO;
import com.smartbudget.model.Notification;
import com.smartbudget.model.UserSettings;
import com.smartbudget.util.SessionManager;
import com.smartbudget.model.Budget;
import java.util.List;

/**
 * Service xử lý notifications
 * ⭐ ENHANCED: Color-coded notifications (Red/Green) + Settings Integration
 * ✅ Kiểm tra Settings trước khi tạo notification
 */
public class NotificationService {

    private final NotificationDAO notificationDAO;
    private final SettingsService settingsService;

    public NotificationService() {
        this.notificationDAO = new NotificationDAO();
        this.settingsService = new SettingsService();
    }

    /**
     * Kiểm tra xem có nên tạo notification dựa trên settings
     * @param type Loại notification
     * @return true = nên tạo, false = tắt rồi
     */
    private boolean shouldCreateNotification(String type) {
        UserSettings settings = settingsService.getCurrentSettings();

        // Nếu tắt thông báo chung → không tạo bất kỳ notification nào
        if (!settings.isNotificationsEnabled()) {
            System.out.println("📵 Thông báo chung bị tắt, bỏ qua tạo: " + type);
            return false;
        }

        // Kiểm tra loại thông báo cụ thể
        switch (type) {
            case "budget_alert":
                if (!settings.isBudgetAlertsEnabled()) {
                    System.out.println("📵 Cảnh báo ngân sách bị tắt, bỏ qua");
                    return false;
                }
                break;

            case "recurring_due":
                if (!settings.isRecurringRemindersEnabled()) {
                    System.out.println("📵 Nhắc nhở giao dịch định kỳ bị tắt, bỏ qua");
                    return false;
                }
                break;

            case "insight":
                // Insights cũng dùng chung thông báo chung (đã kiểm tra ở trên)
                // Nếu muốn thêm toggle riêng, có thể extend UserSettings
                break;

            case "system":
                // System notifications cũng phụ thuộc vào thông báo chung
                break;
        }

        return true;
    }

    /**
     * Tạo notification mới
     * @param type Type
     * @param title Title
     * @param message Message
     * @return ServiceResult
     */
    public ServiceResult createNotification(String type, String title, String message) {
        return createNotification(type, title, message, null);
    }

    /**
     * Tạo notification với action URL
     * ✅ Kiểm tra Settings trước khi tạo
     * @param type Type
     * @param title Title
     * @param message Message
     * @param actionUrl Action URL
     * @return ServiceResult
     */
    public ServiceResult createNotification(String type, String title, String message, String actionUrl) {
        int userId = SessionManager.getInstance().getCurrentUserId();
        if (userId == -1) {
            return new ServiceResult(false, "User not logged in");
        }

        // ✅ KIỂM TRA SETTINGS - nếu không nên tạo thì bỏ qua
        if (!shouldCreateNotification(type)) {
            System.out.println("⏭️  Bỏ qua tạo notification (cài đặt tắt): " + type);
            return new ServiceResult(false, "Notification disabled in settings");
        }

        Notification notification = new Notification(userId, type, title, message);
        notification.setActionUrl(actionUrl);

        int notificationId = notificationDAO.insert(notification);

        if (notificationId > 0) {
            System.out.println("✅ Tạo notification thành công: " + title);
            return new ServiceResult(true, "Notification created", notificationId);
        }

        return new ServiceResult(false, "Failed to create notification");
    }

    /**
     * Lấy tất cả notifications
     * @return List Notification
     */
    public List<Notification> getAllNotifications() {
        int userId = SessionManager.getInstance().getCurrentUserId();
        return notificationDAO.findByUserId(userId);
    }

    /**
     * Lấy notifications chưa đọc
     * @return List Notification
     */
    public List<Notification> getUnreadNotifications() {
        int userId = SessionManager.getInstance().getCurrentUserId();
        return notificationDAO.findUnreadByUserId(userId);
    }

    /**
     * Lấy notifications theo type
     * @param type Type
     * @return List Notification
     */
    public List<Notification> getNotificationsByType(String type) {
        int userId = SessionManager.getInstance().getCurrentUserId();
        return notificationDAO.findByType(userId, type);
    }

    /**
     * Lấy notifications gần đây
     * @param limit Số lượng
     * @return List Notification
     */
    public List<Notification> getRecentNotifications(int limit) {
        int userId = SessionManager.getInstance().getCurrentUserId();
        return notificationDAO.findRecent(userId, limit);
    }

    /**
     * Đếm notifications chưa đọc
     * @return Số lượng
     */
    public int getUnreadCount() {
        int userId = SessionManager.getInstance().getCurrentUserId();
        return notificationDAO.countUnread(userId);
    }

    /**
     * Đánh dấu notification đã đọc
     * @param notificationId Notification ID
     * @return ServiceResult
     */
    public ServiceResult markAsRead(int notificationId) {
        if (notificationDAO.markAsRead(notificationId)) {
            return new ServiceResult(true, "Marked as read");
        }
        return new ServiceResult(false, "Failed to mark as read");
    }

    /**
     * Đánh dấu tất cả đã đọc
     * @return ServiceResult
     */
    public ServiceResult markAllAsRead() {
        int userId = SessionManager.getInstance().getCurrentUserId();
        if (notificationDAO.markAllAsRead(userId)) {
            return new ServiceResult(true, "All marked as read");
        }
        return new ServiceResult(false, "Failed to mark all as read");
    }

    /**
     * Xóa notification
     * @param notificationId Notification ID
     * @return ServiceResult
     */
    public ServiceResult deleteNotification(int notificationId) {
        if (notificationDAO.delete(notificationId)) {
            return new ServiceResult(true, "Đã xóa thông báo");
        }
        return new ServiceResult(false, "Không thể xóa thông báo");
    }

    /**
     * Xóa tất cả notifications
     * @return ServiceResult
     */
    public ServiceResult deleteAllNotifications() {
        int userId = SessionManager.getInstance().getCurrentUserId();
        if (notificationDAO.deleteAllByUserId(userId)) {
            return new ServiceResult(true, "Đã xóa tất cả thông báo");
        }
        return new ServiceResult(false, "Không thể xóa thông báo");
    }

    /**
     * Dọn dẹp notifications cũ (giữ lại 100 thông báo gần nhất)
     * @return Số lượng đã xóa
     */
    public int cleanupOldNotifications() {
        int userId = SessionManager.getInstance().getCurrentUserId();
        return notificationDAO.deleteOldNotifications(userId, 100);
    }

    /**
     * Tạo budget alert notification từ Budget object
     * ✅ Sẽ kiểm tra settings tự động qua createNotification()
     * @param budget Budget object
     * @param percentage Phần trăm đã sử dụng
     */
    public void createBudgetAlertFromBudget(Budget budget, double percentage) {
        String title = "⚠ Cảnh báo ngân sách: " + budget.getCategoryName();
        String message = String.format(
                "Bạn đã chi %.1f%% ngân sách cho '%s'.\n" +
                        "Đã chi: %,.0f ₫ / %,.0f ₫\n" +
                        "Cần kiểm soát chi tiêu!",
                percentage,
                budget.getCategoryName(),
                budget.getSpentAmount(),
                budget.getAmount()
        );

        createNotification("budget_alert", title, message, "/budget");
    }

    /**
     * Tạo budget alert notification (phiên bản đơn giản)
     * ✅ Sẽ kiểm tra settings tự động qua createNotification()
     * @param categoryName Category name
     * @param message Message đã format sẵn
     */
    public void createSimpleBudgetAlert(String categoryName, String message) {
        String title = "⚠ Cảnh báo ngân sách: " + categoryName;
        createNotification("budget_alert", title, message, "/budget");
    }

    /**
     * ⭐ Tạo recurring notification với màu khác nhau
     * RED (🚨) cho chi tiêu, GREEN (✅) cho thu nhập
     * ✅ Sẽ kiểm tra settings tự động qua createNotification()
     * @param recurringName Recurring name
     * @param amount Số tiền
     * @param dueDate Ngày đến hạn
     * @param isExpense true = chi tiêu (red), false = thu nhập (green)
     */
    public void createRecurringNotification(String recurringName, double amount,
                                            String dueDate, boolean isExpense) {
        String icon = isExpense ? "🚨" : "✅";
        String typeText = isExpense ? "Chi tiêu" : "Thu nhập";

        String title = icon + " Giao dịch định kỳ: " + recurringName;
        String message = String.format(
                "Giao dịch định kỳ (%s) vừa được tạo:\n" +
                        "Số tiền: %,.0f ₫\n" +
                        "Loại: %s\n" +
                        "Ngày: %s",
                typeText,
                amount,
                typeText,
                dueDate
        );

        createNotification("recurring_due", title, message, "/recurring");
    }

    /**
     * Tạo recurring reminder notification
     * ✅ Sẽ kiểm tra settings tự động qua createNotification()
     * @param recurringName Recurring name
     * @param amount Số tiền
     * @param dueDate Ngày đến hạn
     */
    public void createRecurringReminder(String recurringName, double amount, String dueDate) {
        String title = "🔄 Nhắc nhở giao dịch định kỳ";
        String message = String.format(
                "Giao dịch '%s' sắp đến hạn!\n" +
                        "Số tiền: %,.0f ₫\n" +
                        "Ngày: %s",
                recurringName, amount, dueDate
        );

        createNotification("recurring_due", title, message, "/recurring");
    }

    /**
     * Tạo insight notification
     * ✅ Sẽ kiểm tra settings tự động qua createNotification()
     * @param insightTitle Insight title
     * @param insightMessage Insight message
     */
    public void createInsightNotification(String insightTitle, String insightMessage) {
        String title = "💡 " + insightTitle;
        createNotification("insight", title, insightMessage, "/statistics");
    }

    /**
     * Tạo system notification
     * ✅ Sẽ kiểm tra settings tự động qua createNotification()
     * @param title Title
     * @param message Message
     */
    public void createSystemNotification(String title, String message) {
        createNotification("system", "⚙️ " + title, message, null);
    }

    /**
     * Kết quả service
     */
    public static class ServiceResult {
        private final boolean success;
        private final String message;
        private final int notificationId;

        public ServiceResult(boolean success, String message) {
            this(success, message, -1);
        }

        public ServiceResult(boolean success, String message, int notificationId) {
            this.success = success;
            this.message = message;
            this.notificationId = notificationId;
        }

        public boolean isSuccess() { return success; }
        public String getMessage() { return message; }
        public int getNotificationId() { return notificationId; }
    }
}