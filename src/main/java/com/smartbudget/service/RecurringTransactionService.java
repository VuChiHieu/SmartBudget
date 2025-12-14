package com.smartbudget.service;

import com.smartbudget.dao.RecurringTransactionDAO;
import com.smartbudget.dao.TransactionDAO;
import com.smartbudget.dao.CategoryDAO;
import com.smartbudget.dao.NotificationDAO;
import com.smartbudget.model.Category;
import com.smartbudget.model.RecurringTransaction;
import com.smartbudget.model.Transaction;
import com.smartbudget.model.Notification;
import com.smartbudget.util.DateUtil;
import com.smartbudget.util.SessionManager;
import com.smartbudget.util.ValidationUtil;

import java.time.LocalDate;
import java.util.List;

/**
 * Service class xử lý Recurring Transactions
 * ⭐ FIXED: Backfill logic để tạo tất cả transactions bị thiếu
 */
public class RecurringTransactionService {

    private final RecurringTransactionDAO recurringDAO;
    private final TransactionDAO transactionDAO;
    private final CategoryDAO categoryDAO;
    private final NotificationService notificationService;

    public RecurringTransactionService() {
        this.recurringDAO = new RecurringTransactionDAO();
        this.transactionDAO = new TransactionDAO();
        this.categoryDAO = new CategoryDAO();
        this.notificationService = new NotificationService();
    }

    /**
     * Thêm recurring transaction mới
     */
    public ServiceResult addRecurringTransaction(RecurringTransaction recurring) {
        ValidationUtil.ValidationResult validation = validateRecurring(recurring);
        if (!validation.isValid()) {
            return ServiceResult.failure(validation.getErrorMessage());
        }

        int userId = SessionManager.getInstance().getCurrentUserId();
        if (userId == -1) {
            return ServiceResult.failure("Vui lòng đăng nhập");
        }
        recurring.setUserId(userId);

        Category category = categoryDAO.findById(recurring.getCategoryId());
        if (category == null) {
            return ServiceResult.failure("Danh mục không tồn tại");
        }

        if (recurring.getNextOccurrence() == null) {
            recurring.setNextOccurrence(recurring.getStartDate());
        }

        int recurringId = recurringDAO.insert(recurring);
        if (recurringId == -1) {
            return ServiceResult.failure("Không thể thêm giao dịch định kỳ");
        }

        return ServiceResult.success("Thêm giao dịch định kỳ thành công", recurringId);
    }

    /**
     * Cập nhật recurring transaction
     */
    public ServiceResult updateRecurringTransaction(RecurringTransaction recurring) {
        ValidationUtil.ValidationResult validation = validateRecurring(recurring);
        if (!validation.isValid()) {
            return ServiceResult.failure(validation.getErrorMessage());
        }

        RecurringTransaction existing = recurringDAO.findById(recurring.getRecurringId());
        if (existing == null) {
            return ServiceResult.failure("Giao dịch định kỳ không tồn tại");
        }

        int userId = SessionManager.getInstance().getCurrentUserId();
        if (existing.getUserId() != userId) {
            return ServiceResult.failure("Bạn không có quyền sửa giao dịch này");
        }

        if (recurringDAO.update(recurring)) {
            return ServiceResult.success("Cập nhật giao dịch định kỳ thành công");
        }

        return ServiceResult.failure("Không thể cập nhật giao dịch định kỳ");
    }

    /**
     * Xóa recurring transaction
     */
    public ServiceResult deleteRecurringTransaction(int recurringId) {
        RecurringTransaction recurring = recurringDAO.findById(recurringId);
        if (recurring == null) {
            return ServiceResult.failure("Giao dịch định kỳ không tồn tại");
        }

        int userId = SessionManager.getInstance().getCurrentUserId();
        if (recurring.getUserId() != userId) {
            return ServiceResult.failure("Bạn không có quyền xóa giao dịch này");
        }

        if (recurringDAO.delete(recurringId)) {
            return ServiceResult.success("Xóa giao dịch định kỳ thành công");
        }

        return ServiceResult.failure("Không thể xóa giao dịch định kỳ");
    }

    /**
     * Pause/Resume recurring transaction
     */
    public ServiceResult toggleActiveStatus(int recurringId) {
        RecurringTransaction recurring = recurringDAO.findById(recurringId);
        if (recurring == null) {
            return ServiceResult.failure("Giao dịch định kỳ không tồn tại");
        }

        int userId = SessionManager.getInstance().getCurrentUserId();
        if (recurring.getUserId() != userId) {
            return ServiceResult.failure("Bạn không có quyền thay đổi giao dịch này");
        }

        recurring.setIsActive(recurring.isActive() ? 0 : 1);

        if (recurringDAO.update(recurring)) {
            String status = recurring.isActive() ? "Đã kích hoạt" : "Đã tạm dừng";
            return ServiceResult.success(status + " giao dịch định kỳ");
        }

        return ServiceResult.failure("Không thể thay đổi trạng thái");
    }

    /**
     * Lấy tất cả recurring transactions của user
     */
    public List<RecurringTransaction> getAllRecurringTransactions() {
        int userId = SessionManager.getInstance().getCurrentUserId();
        if (userId == -1) return List.of();
        return recurringDAO.findByUserId(userId);
    }

    /**
     * Lấy recurring transactions active
     */
    public List<RecurringTransaction> getActiveRecurringTransactions() {
        int userId = SessionManager.getInstance().getCurrentUserId();
        if (userId == -1) return List.of();
        return recurringDAO.findActiveByUserId(userId);
    }

    /**
     * Lấy upcoming recurring transactions (trong X ngày tới)
     */
    public List<RecurringTransaction> getUpcomingTransactions(int daysAhead) {
        int userId = SessionManager.getInstance().getCurrentUserId();
        if (userId == -1) return List.of();
        return recurringDAO.findUpcoming(userId, daysAhead);
    }

    /**
     * ⭐ FIXED: AUTO-GENERATE WITH BACKFILL
     * Tạo tất cả transactions bị thiếu (backfill) cho mỗi recurring
     */
    public AutoGenerateResult autoGenerateTransactions() {
        System.out.println("🤖 Auto-generating recurring transactions with backfill...");
        System.out.println("📅 Today: " + LocalDate.now());

        List<RecurringTransaction> dueTransactions = recurringDAO.findDueOrOverdue();
        int successCount = 0;
        int failCount = 0;
        LocalDate today = LocalDate.now();

        // ⭐ Track backfill info per user
        java.util.Map<Integer, Integer> userBackfillCounts = new java.util.HashMap<>();

        for (RecurringTransaction recurring : dueTransactions) {
            try {
                System.out.println("📌 Processing recurring ID: " + recurring.getRecurringId() +
                        " | Next: " + recurring.getNextOccurrence());

                // ⭐ BACKFILL LOOP: Tạo tất cả transactions từ next_occurrence đến today
                LocalDate currentOccurrence = recurring.getNextOccurrence();
                int backfillCount = 0;
                int backfillLimit = 365; // Safety limit: tối đa 1 năm backfill

                while (!currentOccurrence.isAfter(today) && backfillCount < backfillLimit) {
                    // Check end_date
                    if (recurring.getEndDate() != null &&
                            currentOccurrence.isAfter(recurring.getEndDate())) {
                        System.out.println("⏹️ Reached end_date, deactivating...");
                        recurringDAO.deactivate(recurring.getRecurringId());
                        break;
                    }

                    // Tạo transaction cho ngày này
                    Transaction newTransaction = new Transaction();
                    newTransaction.setUserId(recurring.getUserId());
                    newTransaction.setCategoryId(recurring.getCategoryId());
                    newTransaction.setType(recurring.getType());
                    newTransaction.setAmount(recurring.getAmount());
                    newTransaction.setTransactionDate(currentOccurrence);
                    newTransaction.setNote(recurring.getNote() + " (Tự động)");
                    newTransaction.setIsRecurring(1);
                    newTransaction.setRecurringId(recurring.getRecurringId());

                    int transactionId = transactionDAO.insert(newTransaction);

                    if (transactionId != -1) {
                        backfillCount++;
                        System.out.println("   ✅ Created transaction for: " + currentOccurrence);

                        // ⭐ Chỉ tạo notification cho transaction gần nhất (today)
                        if (currentOccurrence.isEqual(today)) {
                            Category category = categoryDAO.findById(recurring.getCategoryId());
                            if (category != null) {
                                createRecurringNotification(recurring, category);
                            }
                        }
                    } else {
                        System.err.println("   ❌ Failed to create transaction for: " +
                                currentOccurrence);
                        failCount++;
                    }

                    // Tính next occurrence
                    currentOccurrence = DateUtil.calculateNextOccurrence(
                            currentOccurrence,
                            recurring.getFrequency()
                    );
                }

                // Cập nhật next_occurrence sang lần tiếp theo (sau today)
                recurringDAO.updateNextOccurrence(
                        recurring.getRecurringId(),
                        currentOccurrence
                );

                successCount += backfillCount;

                // ⭐ Track backfill count cho user này
                if (backfillCount > 0) {
                    int userId = recurring.getUserId();
                    userBackfillCounts.put(userId,
                            userBackfillCounts.getOrDefault(userId, 0) + backfillCount);
                }

                if (backfillCount > 1) {
                    System.out.println("🔄 Backfilled " + backfillCount +
                            " transaction(s) for recurring ID: " +
                            recurring.getRecurringId());
                }

            } catch (Exception e) {
                failCount++;
                System.err.println("❌ Error processing recurring ID " +
                        recurring.getRecurringId() + ": " + e.getMessage());
                e.printStackTrace();
            }
        }

        System.out.println("🤖 Auto-generate completed: " + successCount +
                " success, " + failCount + " failed");

        // ⭐ TẠO SUMMARY NOTIFICATION cho mỗi user có backfill
        for (java.util.Map.Entry<Integer, Integer> entry : userBackfillCounts.entrySet()) {
            int userId = entry.getKey();
            int count = entry.getValue();
            createBackfillSummaryNotification(userId, count);
        }

        return new AutoGenerateResult(successCount, failCount);
    }

    /**
     * ⭐ Tạo summary notification cho backfill transactions
     * @param userId User ID
     * @param totalTransactions Tổng số transactions đã tạo
     */
    private void createBackfillSummaryNotification(int userId, int totalTransactions) {
        try {
            String title = "🔄 Giao dịch định kỳ đã được cập nhật";
            String message = String.format(
                    "Hệ thống đã tự động tạo %d giao dịch định kỳ trong thời gian bạn chưa đăng nhập.\n\n" +
                            "✅ Các giao dịch đã được thêm vào lịch sử\n" +
                            "📊 Nhấn để xem chi tiết",
                    totalTransactions
            );

            // Tạo notification trực tiếp vào DB cho user này
            Notification notification = new Notification();
            notification.setUserId(userId);
            notification.setType("recurring_due");
            notification.setTitle(title);
            notification.setMessage(message);
            notification.setActionUrl("/recurring");
            notification.setIsRead(0);

            NotificationDAO notifDAO = new NotificationDAO();
            int notifId = notifDAO.insert(notification);

            if (notifId > 0) {
                System.out.println("✅ Backfill summary notification created for user " +
                        userId + " (" + totalTransactions + " transactions)");
            }

        } catch (Exception e) {
            System.err.println("⚠ Error creating backfill summary notification: " +
                    e.getMessage());
        }
    }

    /**
     * Tạo transaction thủ công từ recurring
     */
    public ServiceResult generateNow(int recurringId) {
        RecurringTransaction recurring = recurringDAO.findById(recurringId);
        if (recurring == null) {
            return ServiceResult.failure("Giao dịch định kỳ không tồn tại");
        }

        int userId = SessionManager.getInstance().getCurrentUserId();
        if (recurring.getUserId() != userId) {
            return ServiceResult.failure("Bạn không có quyền thực hiện thao tác này");
        }

        try {
            Transaction newTransaction = new Transaction();
            newTransaction.setUserId(recurring.getUserId());
            newTransaction.setCategoryId(recurring.getCategoryId());
            newTransaction.setType(recurring.getType());
            newTransaction.setAmount(recurring.getAmount());
            newTransaction.setTransactionDate(LocalDate.now());
            newTransaction.setNote(recurring.getNote() + " (Thủ công)");
            newTransaction.setIsRecurring(1);
            newTransaction.setRecurringId(recurring.getRecurringId());

            int transactionId = transactionDAO.insert(newTransaction);

            if (transactionId != -1) {
                Category category = categoryDAO.findById(recurring.getCategoryId());
                if (category != null) {
                    createRecurringNotification(recurring, category);
                }

                return ServiceResult.success("Đã tạo giao dịch thành công", transactionId);
            }

        } catch (Exception e) {
            System.err.println("❌ Error generating transaction: " + e.getMessage());
        }

        return ServiceResult.failure("Không thể tạo giao dịch");
    }

    /**
     * ⭐ Tạo notification cho recurring transaction
     */
    private void createRecurringNotification(RecurringTransaction recurring, Category category) {
        try {
            boolean isExpense = "expense".equals(recurring.getType());

            String title = isExpense
                    ? "🚨 Chi tiêu định kỳ: " + category.getCategoryName()
                    : "✅ Thu nhập định kỳ: " + category.getCategoryName();

            String message = String.format(
                    "Giao dịch định kỳ vừa được tạo:\n" +
                            "Loại: %s\n" +
                            "Số tiền: %,.0f ₫\n" +
                            "Tần suất: %s\n" +
                            "Ngày: %s",
                    isExpense ? "Chi tiêu" : "Thu nhập",
                    recurring.getAmount(),
                    recurring.getFrequencyDisplay(),
                    DateUtil.formatDate(LocalDate.now())
            );

            notificationService.createNotification(
                    "recurring_due",
                    title,
                    message,
                    "/recurring"
            );

            System.out.println("✅ Notification created for recurring ID: " +
                    recurring.getRecurringId());

        } catch (Exception e) {
            System.err.println("⚠ Error creating notification: " + e.getMessage());
        }
    }

    /**
     * Validate recurring transaction
     */
    private ValidationUtil.ValidationResult validateRecurring(RecurringTransaction recurring) {
        if (!ValidationUtil.isValidAmount(recurring.getAmount())) {
            return ValidationUtil.ValidationResult.error("Số tiền phải lớn hơn 0");
        }

        if (recurring.getCategoryId() <= 0) {
            return ValidationUtil.ValidationResult.error("Vui lòng chọn danh mục");
        }

        if (!isValidFrequency(recurring.getFrequency())) {
            return ValidationUtil.ValidationResult.error("Tần suất không hợp lệ");
        }

        if (recurring.getStartDate() == null) {
            return ValidationUtil.ValidationResult.error("Vui lòng chọn ngày bắt đầu");
        }

        if (recurring.getEndDate() != null &&
                recurring.getEndDate().isBefore(recurring.getStartDate())) {
            return ValidationUtil.ValidationResult.error(
                    "Ngày kết thúc phải sau ngày bắt đầu");
        }

        return ValidationUtil.ValidationResult.success();
    }

    /**
     * Kiểm tra frequency hợp lệ
     */
    private boolean isValidFrequency(String frequency) {
        return "daily".equals(frequency) ||
                "weekly".equals(frequency) ||
                "monthly".equals(frequency) ||
                "yearly".equals(frequency);
    }

    /**
     * Inner class cho service result
     */
    public static class ServiceResult {
        private final boolean success;
        private final String message;
        private final Integer data;

        private ServiceResult(boolean success, String message, Integer data) {
            this.success = success;
            this.message = message;
            this.data = data;
        }

        public static ServiceResult success(String message) {
            return new ServiceResult(true, message, null);
        }

        public static ServiceResult success(String message, Integer data) {
            return new ServiceResult(true, message, data);
        }

        public static ServiceResult failure(String message) {
            return new ServiceResult(false, message, null);
        }

        public boolean isSuccess() { return success; }
        public String getMessage() { return message; }
        public Integer getData() { return data; }
    }

    /**
     * Inner class cho auto-generate result
     */
    public static class AutoGenerateResult {
        private final int successCount;
        private final int failCount;

        public AutoGenerateResult(int successCount, int failCount) {
            this.successCount = successCount;
            this.failCount = failCount;
        }

        public int getSuccessCount() { return successCount; }
        public int getFailCount() { return failCount; }
        public int getTotalCount() { return successCount + failCount; }
        public boolean hasFailures() { return failCount > 0; }
    }
}