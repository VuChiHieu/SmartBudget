package com.smartbudget.service;

import com.smartbudget.dao.BudgetDAO;
import com.smartbudget.dao.CategoryDAO;
import com.smartbudget.model.Budget;
import com.smartbudget.model.Category;
import com.smartbudget.util.DateUtil;
import com.smartbudget.util.SessionManager;
import com.smartbudget.util.ValidationUtil;

import java.time.LocalDate;
import java.util.List;

/**
 * Service class xử lý Budget Management
 */
public class BudgetService {

    private final BudgetDAO budgetDAO;
    private final CategoryDAO categoryDAO;

    public BudgetService() {
        this.budgetDAO = new BudgetDAO();
        this.categoryDAO = new CategoryDAO();
    }

    /**
     * Thêm budget mới
     */
    public ServiceResult addBudget(Budget budget) {
        // Validate
        ValidationUtil.ValidationResult validation = ValidationUtil.validateBudget(
                String.valueOf(budget.getAmount()),
                budget.getCategoryId(),
                budget.getPeriod()
        );

        if (!validation.isValid()) {
            return ServiceResult.failure(validation.getErrorMessage());
        }

        // Set user_id từ session
        int userId = SessionManager.getInstance().getCurrentUserId();
        if (userId == -1) {
            return ServiceResult.failure("Vui lòng đăng nhập");
        }
        budget.setUserId(userId);

        // Validate category
        Category category = categoryDAO.findById(budget.getCategoryId());
        if (category == null) {
            return ServiceResult.failure("Danh mục không tồn tại");
        }

        // Chỉ cho phép budget cho expense categories
        if (!"expense".equals(category.getType())) {
            return ServiceResult.failure("Chỉ có thể tạo ngân sách cho danh mục chi tiêu");
        }

        // Kiểm tra đã có budget cho category này chưa
        if (budgetDAO.existsBudgetForCategory(userId, budget.getCategoryId(),
                budget.getPeriod(), budget.getStartDate())) {
            return ServiceResult.failure("Đã tồn tại ngân sách cho danh mục này trong kỳ này");
        }

        // Tính end_date nếu chưa có
        if (budget.getEndDate() == null) {
            LocalDate endDate = DateUtil.calculateBudgetEndDate(
                    budget.getStartDate(),
                    budget.getPeriod()
            );
            budget.setEndDate(endDate);
        }

        // Set default alert threshold nếu chưa có
        if (budget.getAlertThreshold() <= 0) {
            budget.setAlertThreshold(80.0);
        }

        // Insert
        int budgetId = budgetDAO.insert(budget);
        if (budgetId == -1) {
            return ServiceResult.failure("Không thể thêm ngân sách");
        }

        return ServiceResult.success("Thêm ngân sách thành công", budgetId);
    }

    /**
     * Cập nhật budget
     */
    public ServiceResult updateBudget(Budget budget) {
        // Validate
        ValidationUtil.ValidationResult validation = ValidationUtil.validateBudget(
                String.valueOf(budget.getAmount()),
                budget.getCategoryId(),
                budget.getPeriod()
        );

        if (!validation.isValid()) {
            return ServiceResult.failure(validation.getErrorMessage());
        }

        // Kiểm tra tồn tại
        Budget existing = budgetDAO.findById(budget.getBudgetId());
        if (existing == null) {
            return ServiceResult.failure("Ngân sách không tồn tại");
        }

        // Kiểm tra quyền sở hữu
        int userId = SessionManager.getInstance().getCurrentUserId();
        if (existing.getUserId() != userId) {
            return ServiceResult.failure("Bạn không có quyền sửa ngân sách này");
        }

        // Tính lại end_date nếu thay đổi period hoặc start_date
        if (budget.getEndDate() == null ||
                !budget.getPeriod().equals(existing.getPeriod()) ||
                !budget.getStartDate().equals(existing.getStartDate())) {

            LocalDate endDate = DateUtil.calculateBudgetEndDate(
                    budget.getStartDate(),
                    budget.getPeriod()
            );
            budget.setEndDate(endDate);
        }

        // Update
        if (budgetDAO.update(budget)) {
            return ServiceResult.success("Cập nhật ngân sách thành công");
        }

        return ServiceResult.failure("Không thể cập nhật ngân sách");
    }

    /**
     * Xóa budget
     */
    public ServiceResult deleteBudget(int budgetId) {
        Budget budget = budgetDAO.findById(budgetId);
        if (budget == null) {
            return ServiceResult.failure("Ngân sách không tồn tại");
        }

        // Kiểm tra quyền sở hữu
        int userId = SessionManager.getInstance().getCurrentUserId();
        if (budget.getUserId() != userId) {
            return ServiceResult.failure("Bạn không có quyền xóa ngân sách này");
        }

        if (budgetDAO.delete(budgetId)) {
            return ServiceResult.success("Xóa ngân sách thành công");
        }

        return ServiceResult.failure("Không thể xóa ngân sách");
    }

    /**
     * Toggle active status
     */
    public ServiceResult toggleActiveStatus(int budgetId) {
        Budget budget = budgetDAO.findById(budgetId);
        if (budget == null) {
            return ServiceResult.failure("Ngân sách không tồn tại");
        }

        // Kiểm tra quyền sở hữu
        int userId = SessionManager.getInstance().getCurrentUserId();
        if (budget.getUserId() != userId) {
            return ServiceResult.failure("Bạn không có quyền thay đổi ngân sách này");
        }

        // Toggle
        budget.setIsActive(budget.isActive() ? 0 : 1);

        if (budgetDAO.update(budget)) {
            String status = budget.isActive() ? "Đã kích hoạt" : "Đã tạm dừng";
            return ServiceResult.success(status + " ngân sách");
        }

        return ServiceResult.failure("Không thể thay đổi trạng thái");
    }

    /**
     * Lấy tất cả budgets
     */
    public List<Budget> getAllBudgets() {
        int userId = SessionManager.getInstance().getCurrentUserId();
        if (userId == -1) return List.of();
        return budgetDAO.findByUserId(userId);
    }

    /**
     * Lấy budgets active
     */
    public List<Budget> getActiveBudgets() {
        int userId = SessionManager.getInstance().getCurrentUserId();
        if (userId == -1) return List.of();
        return budgetDAO.findActiveByUserId(userId);
    }

    /**
     * ⭐ Lấy Budget vs Actual (với chi tiêu thực tế)
     */
    public List<Budget> getBudgetVsActual() {
        int userId = SessionManager.getInstance().getCurrentUserId();
        if (userId == -1) return List.of();
        return budgetDAO.getBudgetVsActual(userId);
    }

    /**
     * ⭐ Check budget alert sau khi thêm transaction
     * Gọi từ TransactionService.addTransaction()
     */
    public BudgetAlert checkBudgetAlert(int userId, int categoryId, LocalDate transactionDate) {
        try {
            // Tìm budget active cho category này
            List<Budget> budgets = budgetDAO.findActiveByUserId(userId).stream()
                    .filter(b -> b.getCategoryId() == categoryId)
                    .filter(b -> isDateInBudgetPeriod(transactionDate, b))
                    .toList();

            if (budgets.isEmpty()) {
                return null; // Không có budget → không alert
            }

            Budget budget = budgets.get(0); // Lấy budget đầu tiên

            // Tính spent amount
            double spentAmount = budgetDAO.calculateSpentAmount(budget.getBudgetId());
            budget.setSpentAmount(spentAmount);

            // Check nếu vượt threshold
            if (budget.getUsagePercentage() >= budget.getAlertThreshold()) {
                return new BudgetAlert(budget, true,
                        "Bạn đã sử dụng " + String.format("%.1f", budget.getUsagePercentage()) +
                                "% ngân sách của " + budget.getCategoryName());
            }

        } catch (Exception e) {
            System.err.println("⚠ Error checking budget alert: " + e.getMessage());
        }

        return null;
    }

    /**
     * Kiểm tra date có trong period của budget không
     */
    private boolean isDateInBudgetPeriod(LocalDate date, Budget budget) {
        return !date.isBefore(budget.getStartDate()) &&
                (budget.getEndDate() == null || !date.isAfter(budget.getEndDate()));
    }

    /**
     * Lấy budget theo ID
     */
    public Budget getBudgetById(int budgetId) {
        return budgetDAO.findById(budgetId);
    }

    /**
     * Đếm số budgets
     */
    public int countBudgets() {
        return getAllBudgets().size();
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
     * Inner class cho budget alert
     */
    public static class BudgetAlert {
        private final Budget budget;
        private final boolean shouldAlert;
        private final String message;

        public BudgetAlert(Budget budget, boolean shouldAlert, String message) {
            this.budget = budget;
            this.shouldAlert = shouldAlert;
            this.message = message;
        }

        public Budget getBudget() { return budget; }
        public boolean shouldAlert() { return shouldAlert; }
        public String getMessage() { return message; }
    }
}