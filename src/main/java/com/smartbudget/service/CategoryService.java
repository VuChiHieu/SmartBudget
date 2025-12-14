package com.smartbudget.service;

import com.smartbudget.dao.CategoryDAO;
import com.smartbudget.dao.TransactionDAO;
import com.smartbudget.model.Category;
import com.smartbudget.util.SessionManager;
import com.smartbudget.util.ValidationUtil;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Service class xử lý business logic cho Category
 */
public class CategoryService {

    private final CategoryDAO categoryDAO;
    private final TransactionDAO transactionDAO;

    public CategoryService() {
        this.categoryDAO = new CategoryDAO();
        this.transactionDAO = new TransactionDAO();
    }

    /**
     * Thêm category mới
     * @param category Category
     * @return ServiceResult
     */
    public ServiceResult addCategory(Category category) {
        // Validate
        if (!ValidationUtil.isValidCategoryName(category.getCategoryName())) {
            return ServiceResult.failure("Tên danh mục không hợp lệ");
        }

        if (!category.getType().equals("income") && !category.getType().equals("expense")) {
            return ServiceResult.failure("Loại danh mục không hợp lệ");
        }

        if (!ValidationUtil.isValidHexColor(category.getColor())) {
            return ServiceResult.failure("Mã màu không hợp lệ");
        }

        // Set user_id từ session
        int userId = SessionManager.getInstance().getCurrentUserId();
        if (userId == -1) {
            return ServiceResult.failure("Vui lòng đăng nhập");
        }
        category.setUserId(userId);

        // Kiểm tra tên trùng (cùng user, cùng type)
        List<Category> existingCategories = categoryDAO.findByUserIdAndType(userId, category.getType());
        boolean nameExists = existingCategories.stream()
                .anyMatch(c -> c.getCategoryName().equalsIgnoreCase(category.getCategoryName()));

        if (nameExists) {
            return ServiceResult.failure("Tên danh mục đã tồn tại");
        }

        // Set display_order = max + 1
        int maxOrder = existingCategories.stream()
                .mapToInt(Category::getDisplayOrder)
                .max()
                .orElse(0);
        category.setDisplayOrder(maxOrder + 1);

        // Insert
        int categoryId = categoryDAO.insert(category);
        if (categoryId == -1) {
            return ServiceResult.failure("Không thể thêm danh mục");
        }

        return ServiceResult.success("Thêm danh mục thành công", categoryId);
    }

    /**
     * Cập nhật category
     * @param category Category
     * @return ServiceResult
     */
    public ServiceResult updateCategory(Category category) {
        // Validate
        if (!ValidationUtil.isValidCategoryName(category.getCategoryName())) {
            return ServiceResult.failure("Tên danh mục không hợp lệ");
        }

        if (!ValidationUtil.isValidHexColor(category.getColor())) {
            return ServiceResult.failure("Mã màu không hợp lệ");
        }

        // Kiểm tra category tồn tại
        Category existing = categoryDAO.findById(category.getCategoryId());
        if (existing == null) {
            return ServiceResult.failure("Danh mục không tồn tại");
        }

        // Kiểm tra quyền sở hữu
        int userId = SessionManager.getInstance().getCurrentUserId();
        if (existing.getUserId() != userId) {
            return ServiceResult.failure("Bạn không có quyền sửa danh mục này");
        }

        // Không cho đổi tên của danh mục mặc định
        if (existing.isDefault() &&
                !existing.getCategoryName().equals(category.getCategoryName())) {
            return ServiceResult.failure("Không thể đổi tên danh mục mặc định");
        }

        // Kiểm tra tên trùng (trừ chính nó)
        List<Category> existingCategories = categoryDAO.findByUserIdAndType(userId, existing.getType());
        boolean nameExists = existingCategories.stream()
                .filter(c -> c.getCategoryId() != category.getCategoryId())
                .anyMatch(c -> c.getCategoryName().equalsIgnoreCase(category.getCategoryName()));

        if (nameExists) {
            return ServiceResult.failure("Tên danh mục đã tồn tại");
        }

        // Update
        if (categoryDAO.update(category)) {
            return ServiceResult.success("Cập nhật danh mục thành công");
        }

        return ServiceResult.failure("Không thể cập nhật danh mục");
    }

    /**
     * Xóa category
     * @param categoryId Category ID
     * @return ServiceResult
     */
    public ServiceResult deleteCategory(int categoryId) {
        // Kiểm tra category tồn tại
        Category category = categoryDAO.findById(categoryId);
        if (category == null) {
            return ServiceResult.failure("Danh mục không tồn tại");
        }

        // Kiểm tra quyền sở hữu
        int userId = SessionManager.getInstance().getCurrentUserId();
        if (category.getUserId() != userId) {
            return ServiceResult.failure("Bạn không có quyền xóa danh mục này");
        }

        // Không cho xóa danh mục mặc định
        if (category.isDefault()) {
            return ServiceResult.failure("Không thể xóa danh mục mặc định. Bạn có thể ẩn nó.");
        }

        // Kiểm tra có transaction nào đang dùng không
        int transactionCount = transactionDAO.countTransactionsByCategory(categoryId);
        if (transactionCount > 0) {
            return ServiceResult.failure(
                    "Danh mục đang được sử dụng bởi " + transactionCount + " giao dịch. " +
                            "Vui lòng ẩn danh mục hoặc chuyển các giao dịch sang danh mục khác."
            );
        }

        // Delete
        if (categoryDAO.delete(categoryId)) {
            return ServiceResult.success("Xóa danh mục thành công");
        }

        return ServiceResult.failure("Không thể xóa danh mục");
    }

    /**
     * Ẩn/Hiện category (toggle active)
     * @param categoryId Category ID
     * @return ServiceResult
     */
    public ServiceResult toggleCategoryActive(int categoryId) {
        // Kiểm tra category tồn tại
        Category category = categoryDAO.findById(categoryId);
        if (category == null) {
            return ServiceResult.failure("Danh mục không tồn tại");
        }

        // Kiểm tra quyền sở hữu
        int userId = SessionManager.getInstance().getCurrentUserId();
        if (category.getUserId() != userId) {
            return ServiceResult.failure("Bạn không có quyền thay đổi danh mục này");
        }

        // Toggle is_active
        category.setIsActive(category.isActive() ? 0 : 1);

        if (categoryDAO.update(category)) {
            String status = category.isActive() ? "hiển thị" : "ẩn";
            return ServiceResult.success("Đã " + status + " danh mục");
        }

        return ServiceResult.failure("Không thể thay đổi trạng thái danh mục");
    }

    /**
     * Lấy tất cả categories của user hiện tại
     * @return List categories
     */
    public List<Category> getAllCategories() {
        int userId = SessionManager.getInstance().getCurrentUserId();
        if (userId == -1) return List.of();
        return categoryDAO.findByUserId(userId);
    }

    /**
     * Lấy categories theo type
     * @param type "income" hoặc "expense"
     * @return List categories
     */
    public List<Category> getCategoriesByType(String type) {
        int userId = SessionManager.getInstance().getCurrentUserId();
        if (userId == -1) return List.of();
        return categoryDAO.findByUserIdAndType(userId, type);
    }

    /**
     * Lấy categories active theo type
     * @param type "income" hoặc "expense"
     * @return List categories
     */
    public List<Category> getActiveCategoriesByType(String type) {
        return getCategoriesByType(type).stream()
                .filter(Category::isActive)
                .collect(Collectors.toList());
    }

    /**
     * Lấy expense categories (active)
     * @return List categories
     */
    public List<Category> getExpenseCategories() {
        return getActiveCategoriesByType("expense");
    }

    /**
     * Lấy income categories (active)
     * @return List categories
     */
    public List<Category> getIncomeCategories() {
        return getActiveCategoriesByType("income");
    }

    /**
     * Lấy category theo ID
     * @param categoryId Category ID
     * @return Category hoặc null
     */
    public Category getCategoryById(int categoryId) {
        return categoryDAO.findById(categoryId);
    }

    /**
     * Kiểm tra category có đang được sử dụng không
     * @param categoryId Category ID
     * @return true nếu đang được dùng
     */
    public boolean isCategoryInUse(int categoryId) {
        return transactionDAO.countTransactionsByCategory(categoryId) > 0;
    }

    /**
     * Lấy số lượng giao dịch của category
     * @param categoryId Category ID
     * @return Số lượng
     */
    public int getTransactionCount(int categoryId) {
        return transactionDAO.countTransactionsByCategory(categoryId);
    }

    /**
     * Đếm tổng số categories của user
     * @return Số lượng
     */
    public int countCategories() {
        return getAllCategories().size();
    }

    /**
     * Đếm số categories theo type
     * @param type "income" hoặc "expense"
     * @return Số lượng
     */
    public int countCategoriesByType(String type) {
        return getCategoriesByType(type).size();
    }

    /**
     * Reorder categories (thay đổi display_order)
     * @param categoryId Category ID
     * @param newOrder Display order mới
     * @return ServiceResult
     */
    public ServiceResult reorderCategory(int categoryId, int newOrder) {
        Category category = categoryDAO.findById(categoryId);
        if (category == null) {
            return ServiceResult.failure("Danh mục không tồn tại");
        }

        // Kiểm tra quyền sở hữu
        int userId = SessionManager.getInstance().getCurrentUserId();
        if (category.getUserId() != userId) {
            return ServiceResult.failure("Bạn không có quyền thay đổi danh mục này");
        }

        category.setDisplayOrder(newOrder);

        if (categoryDAO.update(category)) {
            return ServiceResult.success("Đã thay đổi thứ tự danh mục");
        }

        return ServiceResult.failure("Không thể thay đổi thứ tự danh mục");
    }

    /**
     * Lấy danh mục mặc định đầu tiên theo type
     * @param type "income" hoặc "expense"
     * @return Category hoặc null
     */
    public Category getDefaultCategory(String type) {
        List<Category> categories = getCategoriesByType(type);
        return categories.stream()
                .filter(Category::isDefault)
                .filter(Category::isActive)
                .findFirst()
                .orElse(null);
    }

    /**
     * Inner class cho service result
     */
    public static class ServiceResult {
        private final boolean success;
        private final String message;
        private final Integer data; // Category ID nếu là add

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