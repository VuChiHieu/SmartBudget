package com.smartbudget.service;

import com.smartbudget.dao.BudgetDAO;
import com.smartbudget.dao.CategoryDAO;
import com.smartbudget.dao.TransactionDAO;
import com.smartbudget.model.Budget;
import com.smartbudget.model.Category;
import com.smartbudget.model.Notification;
import com.smartbudget.model.Transaction;
import com.smartbudget.util.AlertUtil;
import com.smartbudget.util.DateUtil;
import com.smartbudget.util.SessionManager;
import com.smartbudget.util.ValidationUtil;
import javafx.application.Platform;

import java.time.LocalDate;
import java.util.List;

/**
 * Service class xử lý business logic cho Transaction
 * ⭐ FIXED: Tích hợp hoàn chỉnh Notification + BudgetAlert
 */
public class TransactionService {

    private final TransactionDAO transactionDAO;
    private final CategoryDAO categoryDAO;
    private final BudgetService budgetService;
    private final NotificationService notificationService;

    public TransactionService() {
        this.transactionDAO = new TransactionDAO();
        this.categoryDAO = new CategoryDAO();
        this.budgetService = new BudgetService();
        this.notificationService = new NotificationService();
    }

    /**
     * Thêm transaction mới
     * @param transaction Transaction
     * @return ServiceResult
     */
    public ServiceResult addTransaction(Transaction transaction) {
        // Validate
        ValidationUtil.ValidationResult validation = ValidationUtil.validateTransaction(
                transaction.getAmount(),
                transaction.getCategoryId(),
                transaction.getNote()
        );

        if (!validation.isValid()) {
            return ServiceResult.failure(validation.getErrorMessage());
        }

        // Set user_id từ session
        int userId = SessionManager.getInstance().getCurrentUserId();
        if (userId == -1) {
            return ServiceResult.failure("Vui lòng đăng nhập");
        }
        transaction.setUserId(userId);

        // Validate category
        Category category = categoryDAO.findById(transaction.getCategoryId());
        if (category == null) {
            return ServiceResult.failure("Danh mục không tồn tại");
        }

        // Validate type khớp với category
        if (!transaction.getType().equals(category.getType())) {
            return ServiceResult.failure("Loại giao dịch không khớp với danh mục");
        }

        // Insert transaction
        int transactionId = transactionDAO.insert(transaction);
        if (transactionId == -1) {
            return ServiceResult.failure("Không thể thêm giao dịch");
        }

        // ⭐ Kiểm tra budget alert nếu là expense
        if ("expense".equals(transaction.getType())) {
            handleBudgetAlertForNewTransaction(userId, transaction.getCategoryId(),
                    transaction.getTransactionDate(), category.getCategoryName());
        }

        return ServiceResult.success("Thêm giao dịch thành công", transactionId);
    }

    /**
     * ⭐ Xử lý budget alert khi thêm transaction mới
     */
    private void handleBudgetAlertForNewTransaction(int userId, int categoryId,
                                                    LocalDate transactionDate,
                                                    String categoryName) {
        try {
            BudgetDAO budgetDAO = new BudgetDAO();
            Budget alertBudget = budgetDAO.checkBudgetAlert(userId, categoryId, transactionDate);

            if (alertBudget != null) {
                // Tạo notification
                notificationService.createBudgetAlertFromBudget(
                        alertBudget,
                        alertBudget.getUsagePercentage()
                );

                // Hiển thị popup alert
                Platform.runLater(() -> {
                    String message = String.format(
                            "Bạn đã sử dụng %.1f%% ngân sách của \"%s\"\n" +
                                    "Chi tiêu thực tế: %,.0f₫ / %,.0f₫\n" +
                                    "Cần kiểm soát chi tiêu!",
                            alertBudget.getUsagePercentage(),
                            categoryName,
                            alertBudget.getSpentAmount(),
                            alertBudget.getAmount()
                    );

                    AlertUtil.showWarning(
                            "⚠ Cảnh báo ngân sách",
                            message
                    );
                });

                System.out.println("🔔 Budget alert triggered for category: " + categoryName);
            }
        } catch (Exception e) {
            System.err.println("⚠ Error handling budget alert: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * Cập nhật transaction
     * @param transaction Transaction
     * @return ServiceResult
     */
    public ServiceResult updateTransaction(Transaction transaction) {
        // Validate
        ValidationUtil.ValidationResult validation = ValidationUtil.validateTransaction(
                transaction.getAmount(),
                transaction.getCategoryId(),
                transaction.getNote()
        );

        if (!validation.isValid()) {
            return ServiceResult.failure(validation.getErrorMessage());
        }

        // Kiểm tra transaction tồn tại
        Transaction existing = transactionDAO.findById(transaction.getTransactionId());
        if (existing == null) {
            return ServiceResult.failure("Giao dịch không tồn tại");
        }

        // Kiểm tra quyền sở hữu
        int userId = SessionManager.getInstance().getCurrentUserId();
        if (existing.getUserId() != userId) {
            return ServiceResult.failure("Bạn không có quyền sửa giao dịch này");
        }

        // Validate category
        Category category = categoryDAO.findById(transaction.getCategoryId());
        if (category == null) {
            return ServiceResult.failure("Danh mục không tồn tại");
        }

        // Update
        if (transactionDAO.update(transaction)) {
            // ⭐ Kiểm tra lại budget nếu là expense
            if ("expense".equals(transaction.getType())) {
                handleBudgetAlertForNewTransaction(userId, transaction.getCategoryId(),
                        transaction.getTransactionDate(), category.getCategoryName());
            }
            return ServiceResult.success("Cập nhật giao dịch thành công");
        }

        return ServiceResult.failure("Không thể cập nhật giao dịch");
    }

    /**
     * Xóa transaction
     * @param transactionId Transaction ID
     * @return ServiceResult
     */
    public ServiceResult deleteTransaction(int transactionId) {
        // Kiểm tra transaction tồn tại
        Transaction transaction = transactionDAO.findById(transactionId);
        if (transaction == null) {
            return ServiceResult.failure("Giao dịch không tồn tại");
        }

        // Kiểm tra quyền sở hữu
        int userId = SessionManager.getInstance().getCurrentUserId();
        if (transaction.getUserId() != userId) {
            return ServiceResult.failure("Bạn không có quyền xóa giao dịch này");
        }

        // Delete
        if (transactionDAO.delete(transactionId)) {
            return ServiceResult.success("Xóa giao dịch thành công");
        }

        return ServiceResult.failure("Không thể xóa giao dịch");
    }

    /**
     * Lấy tất cả transactions của user hiện tại
     * @return List transactions
     */
    public List<Transaction> getAllTransactions() {
        int userId = SessionManager.getInstance().getCurrentUserId();
        if (userId == -1) return List.of();
        return transactionDAO.findByUserId(userId);
    }

    /**
     * Lấy transactions theo type
     * @param type "income" hoặc "expense"
     * @return List transactions
     */
    public List<Transaction> getTransactionsByType(String type) {
        int userId = SessionManager.getInstance().getCurrentUserId();
        if (userId == -1) return List.of();
        return transactionDAO.findByUserIdAndType(userId, type);
    }

    /**
     * Lấy transactions theo khoảng thời gian
     * @param startDate Ngày bắt đầu
     * @param endDate Ngày kết thúc
     * @return List transactions
     */
    public List<Transaction> getTransactionsByDateRange(LocalDate startDate, LocalDate endDate) {
        int userId = SessionManager.getInstance().getCurrentUserId();
        if (userId == -1) return List.of();
        return transactionDAO.findByDateRange(userId, startDate, endDate);
    }

    /**
     * Lấy transactions gần đây
     * @param limit Số lượng
     * @return List transactions
     */
    public List<Transaction> getRecentTransactions(int limit) {
        int userId = SessionManager.getInstance().getCurrentUserId();
        if (userId == -1) return List.of();
        return transactionDAO.findRecentTransactions(userId, limit);
    }

    /**
     * Tìm kiếm transactions
     * @param keyword Từ khóa
     * @return List transactions
     */
    public List<Transaction> searchTransactions(String keyword) {
        int userId = SessionManager.getInstance().getCurrentUserId();
        if (userId == -1) return List.of();
        return transactionDAO.searchByNote(userId, keyword);
    }

    /**
     * Tính tổng thu nhập
     * @param startDate Ngày bắt đầu (null = tất cả)
     * @param endDate Ngày kết thúc (null = tất cả)
     * @return Tổng thu nhập
     */
    public double getTotalIncome(LocalDate startDate, LocalDate endDate) {
        int userId = SessionManager.getInstance().getCurrentUserId();
        if (userId == -1) return 0;
        return transactionDAO.calculateTotal(userId, "income", startDate, endDate);
    }

    /**
     * Tính tổng chi tiêu
     * @param startDate Ngày bắt đầu (null = tất cả)
     * @param endDate Ngày kết thúc (null = tất cả)
     * @return Tổng chi tiêu
     */
    public double getTotalExpense(LocalDate startDate, LocalDate endDate) {
        int userId = SessionManager.getInstance().getCurrentUserId();
        if (userId == -1) return 0;
        return transactionDAO.calculateTotal(userId, "expense", startDate, endDate);
    }

    /**
     * Tính số dư (thu - chi)
     * @param startDate Ngày bắt đầu (null = tất cả)
     * @param endDate Ngày kết thúc (null = tất cả)
     * @return Số dư
     */
    public double getBalance(LocalDate startDate, LocalDate endDate) {
        return getTotalIncome(startDate, endDate) - getTotalExpense(startDate, endDate);
    }

    /**
     * Lấy thống kê tháng hiện tại
     * @return MonthlyStats
     */
    public MonthlyStats getCurrentMonthStats() {
        LocalDate now = LocalDate.now();
        LocalDate startOfMonth = DateUtil.getFirstDayOfMonth(now);
        LocalDate endOfMonth = DateUtil.getLastDayOfMonth(now);

        double income = getTotalIncome(startOfMonth, endOfMonth);
        double expense = getTotalExpense(startOfMonth, endOfMonth);
        double balance = income - expense;

        int userId = SessionManager.getInstance().getCurrentUserId();
        int transactionCount = transactionDAO.countTransactions(userId);

        return new MonthlyStats(income, expense, balance, transactionCount);
    }

    /**
     * Inner class cho monthly statistics
     */
    public static class MonthlyStats {
        private final double income;
        private final double expense;
        private final double balance;
        private final int transactionCount;

        public MonthlyStats(double income, double expense, double balance, int transactionCount) {
            this.income = income;
            this.expense = expense;
            this.balance = balance;
            this.transactionCount = transactionCount;
        }

        public double getIncome() { return income; }
        public double getExpense() { return expense; }
        public double getBalance() { return balance; }
        public int getTransactionCount() { return transactionCount; }

        @Override
        public String toString() {
            return String.format("Income: %.0f, Expense: %.0f, Balance: %.0f, Count: %d",
                    income, expense, balance, transactionCount);
        }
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
}