package com.smartbudget.service;

import com.google.gson.*;
import com.smartbudget.dao.*;
import com.smartbudget.model.*;
import com.smartbudget.util.SessionManager;

import java.io.*;
import java.lang.reflect.Type;
import java.nio.file.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Service xử lý backup và restore dữ liệu
 * Hỗ trợ 2 định dạng: .db (SQLite) và .json
 * ✅ FIXED: Proper restore with connection reset và session clear
 */
public class BackupService {

    private final BackupHistoryDAO backupHistoryDAO;
    private final TransactionDAO transactionDAO;
    private final CategoryDAO categoryDAO;
    private final BudgetDAO budgetDAO;
    private final RecurringTransactionDAO recurringDAO;
    private final Gson gson;

    private static final String BACKUP_FOLDER = "backups";
    private static final String DB_PATH = "database/smartbudget.db";

    public BackupService() {
        this.backupHistoryDAO = new BackupHistoryDAO();
        this.transactionDAO = new TransactionDAO();
        this.categoryDAO = new CategoryDAO();
        this.budgetDAO = new BudgetDAO();
        this.recurringDAO = new RecurringTransactionDAO();

        // ✅ FIX: Register TypeAdapter cho LocalDateTime và LocalDate
        this.gson = new GsonBuilder()
                .setPrettyPrinting()
                // LocalDateTime adapter
                .registerTypeAdapter(LocalDateTime.class, new JsonSerializer<LocalDateTime>() {
                    @Override
                    public JsonElement serialize(LocalDateTime src, Type typeOfSrc, JsonSerializationContext context) {
                        return new JsonPrimitive(src.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME));
                    }
                })
                .registerTypeAdapter(LocalDateTime.class, new JsonDeserializer<LocalDateTime>() {
                    @Override
                    public LocalDateTime deserialize(JsonElement json, Type typeOfT, JsonDeserializationContext context) throws JsonParseException {
                        return LocalDateTime.parse(json.getAsString(), DateTimeFormatter.ISO_LOCAL_DATE_TIME);
                    }
                })
                // LocalDate adapter
                .registerTypeAdapter(LocalDate.class, new JsonSerializer<LocalDate>() {
                    @Override
                    public JsonElement serialize(LocalDate src, Type typeOfSrc, JsonSerializationContext context) {
                        return new JsonPrimitive(src.format(DateTimeFormatter.ISO_LOCAL_DATE));
                    }
                })
                .registerTypeAdapter(LocalDate.class, new JsonDeserializer<LocalDate>() {
                    @Override
                    public LocalDate deserialize(JsonElement json, Type typeOfT, JsonDeserializationContext context) throws JsonParseException {
                        return LocalDate.parse(json.getAsString(), DateTimeFormatter.ISO_LOCAL_DATE);
                    }
                })
                .create();
    }

    /**
     * Backup database dạng .db (copy file SQLite)
     */
    public ServiceResult backupDatabase(String backupType) {
        int userId = SessionManager.getInstance().getCurrentUserId();
        if (userId == -1) {
            return new ServiceResult(false, "Vui lòng đăng nhập để sao lưu");
        }

        try {
            File backupDir = new File(BACKUP_FOLDER);
            if (!backupDir.exists()) {
                backupDir.mkdirs();
            }

            String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
            String fileName = String.format("smartbudget_backup_%d_%s.db", userId, timestamp);
            String backupPath = BACKUP_FOLDER + File.separator + fileName;

            BackupHistory backup = new BackupHistory(userId, backupPath, 0, backupType);
            backup.setStatus("in_progress");
            int backupId = backupHistoryDAO.insert(backup);

            if (backupId == -1) {
                return new ServiceResult(false, "Không thể tạo bản ghi backup");
            }

            Path source = Paths.get(DB_PATH);
            Path target = Paths.get(backupPath);

            if (!Files.exists(source)) {
                backupHistoryDAO.updateStatus(backupId, "failed", 0);
                return new ServiceResult(false, "Không tìm thấy file database");
            }

            Files.copy(source, target, StandardCopyOption.REPLACE_EXISTING);

            long fileSize = Files.size(target);
            backupHistoryDAO.updateStatus(backupId, "completed", fileSize);

            System.out.println("✅ Database backed up: " + backupPath);
            return new ServiceResult(true, "Sao lưu thành công!\nFile: " + fileName, backupPath);

        } catch (IOException e) {
            System.err.println("❌ Backup failed: " + e.getMessage());
            e.printStackTrace();
            return new ServiceResult(false, "Lỗi sao lưu: " + e.getMessage());
        }
    }

    /**
     * Backup dữ liệu dạng JSON
     */
    public ServiceResult backupToJson(String backupType) {
        int userId = SessionManager.getInstance().getCurrentUserId();
        if (userId == -1) {
            return new ServiceResult(false, "Vui lòng đăng nhập để sao lưu");
        }

        try {
            File backupDir = new File(BACKUP_FOLDER);
            if (!backupDir.exists()) {
                backupDir.mkdirs();
            }

            String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
            String fileName = String.format("smartbudget_data_%d_%s.json", userId, timestamp);
            String backupPath = BACKUP_FOLDER + File.separator + fileName;

            BackupHistory backup = new BackupHistory(userId, backupPath, 0, backupType);
            backup.setStatus("in_progress");
            int backupId = backupHistoryDAO.insert(backup);

            JsonObject data = collectUserData(userId);

            try (FileWriter writer = new FileWriter(backupPath)) {
                gson.toJson(data, writer);
            }

            long fileSize = Files.size(Paths.get(backupPath));
            backupHistoryDAO.updateStatus(backupId, "completed", fileSize);

            System.out.println("✅ JSON backup created: " + backupPath);
            return new ServiceResult(true, "Xuất dữ liệu JSON thành công!\nFile: " + fileName, backupPath);

        } catch (Exception e) {
            System.err.println("❌ JSON backup failed: " + e.getMessage());
            e.printStackTrace();
            return new ServiceResult(false, "Lỗi xuất JSON: " + e.getMessage());
        }
    }

    /**
     * Backup đến thư mục tùy chọn
     */
    public ServiceResult backupToPath(String targetPath, String format) {
        int userId = SessionManager.getInstance().getCurrentUserId();
        if (userId == -1) {
            return new ServiceResult(false, "Vui lòng đăng nhập để sao lưu");
        }

        try {
            BackupHistory backup = new BackupHistory(userId, targetPath, 0, "manual");
            backup.setStatus("in_progress");
            int backupId = backupHistoryDAO.insert(backup);

            if ("json".equalsIgnoreCase(format)) {
                JsonObject data = collectUserData(userId);
                try (FileWriter writer = new FileWriter(targetPath)) {
                    gson.toJson(data, writer);
                }
            } else {
                Path source = Paths.get(DB_PATH);
                Path target = Paths.get(targetPath);
                Files.copy(source, target, StandardCopyOption.REPLACE_EXISTING);
            }

            long fileSize = Files.size(Paths.get(targetPath));
            backupHistoryDAO.updateStatus(backupId, "completed", fileSize);

            return new ServiceResult(true, "Sao lưu thành công!", targetPath);

        } catch (Exception e) {
            System.err.println("❌ Backup to path failed: " + e.getMessage());
            e.printStackTrace();
            return new ServiceResult(false, "Lỗi sao lưu: " + e.getMessage());
        }
    }

    /**
     * ✅ FIXED: Restore database với proper connection reset
     */
    public ServiceResult restoreDatabase(String backupPath) {
        try {
            Path source = Paths.get(backupPath);
            Path target = Paths.get(DB_PATH);

            if (!Files.exists(source)) {
                return new ServiceResult(false, "Không tìm thấy file backup");
            }

            if (!backupPath.toLowerCase().endsWith(".db")) {
                return new ServiceResult(false, "File không đúng định dạng .db");
            }

            System.out.println("🔄 Starting database restore...");

            // ✅ FIX 1: Đóng tất cả connections
            System.out.println("📌 Closing all database connections...");
            DatabaseConnection.closeConnection();

            // ✅ FIX 2: Backup database hiện tại (safety net)
            String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
            String preRestoreBackup = DB_PATH + ".pre_restore_" + timestamp;
            Files.copy(target, Paths.get(preRestoreBackup), StandardCopyOption.REPLACE_EXISTING);
            System.out.println("💾 Pre-restore backup saved: " + preRestoreBackup);

            // ✅ FIX 3: Copy backup file
            Files.copy(source, target, StandardCopyOption.REPLACE_EXISTING);
            System.out.println("✅ Backup file copied to database location");

            // ✅ FIX 4: Force reconnect để load data mới
            System.out.println("🔌 Reconnecting to database...");
            DatabaseConnection.getConnection();

            // ✅ FIX 5: Clear session để force reload
            System.out.println("🧹 Clearing user session...");
            SessionManager.getInstance().clearSession();

            System.out.println("✅ Database restored successfully from: " + backupPath);

            return new ServiceResult(true,
                    "Khôi phục thành công!\n\n" +
                            "⚠️ Ứng dụng cần được khởi động lại để áp dụng dữ liệu.\n" +
                            "Vui lòng đóng và mở lại ứng dụng.",
                    backupPath,
                    true); // needsRestart = true

        } catch (IOException e) {
            System.err.println("❌ Restore failed: " + e.getMessage());
            e.printStackTrace();
            return new ServiceResult(false, "Lỗi khôi phục: " + e.getMessage());
        }
    }

    /**
     * ✅ FIXED: Restore dữ liệu từ JSON với proper handling
     */
    public ServiceResult restoreFromJson(String jsonPath) {
        int userId = SessionManager.getInstance().getCurrentUserId();
        if (userId == -1) {
            return new ServiceResult(false, "Vui lòng đăng nhập để khôi phục");
        }

        try {
            System.out.println("🔄 Starting JSON restore...");

            // Đọc file JSON
            String jsonContent = Files.readString(Paths.get(jsonPath));
            JsonObject data = gson.fromJson(jsonContent, JsonObject.class);

            String version = data.has("version") ? data.get("version").getAsString() : "1.0";
            System.out.println("📦 Restoring from JSON version: " + version);

            int importedCategories = 0;
            int importedTransactions = 0;
            int importedBudgets = 0;
            int importedRecurring = 0;

            // ✅ Import Categories
            if (data.has("categories")) {
                JsonArray categories = data.getAsJsonArray("categories");
                System.out.println("📊 Importing " + categories.size() + " categories...");

                for (JsonElement element : categories) {
                    try {
                        Category category = gson.fromJson(element, Category.class);
                        category.setUserId(userId); // Override userId

                        // Kiểm tra xem category đã tồn tại chưa (theo tên)
                        Category existing = categoryDAO.findByNameAndType(
                                category.getCategoryName(),
                                category.getType(),
                                userId
                        );

                        if (existing == null) {
                            categoryDAO.insert(category);
                            importedCategories++;
                        }
                    } catch (Exception e) {
                        System.err.println("⚠️ Failed to import category: " + e.getMessage());
                    }
                }
            }

            // ✅ Import Transactions
            if (data.has("transactions")) {
                JsonArray transactions = data.getAsJsonArray("transactions");
                System.out.println("📊 Importing " + transactions.size() + " transactions...");

                for (JsonElement element : transactions) {
                    try {
                        Transaction transaction = gson.fromJson(element, Transaction.class);
                        transaction.setUserId(userId); // Override userId
                        transactionDAO.insert(transaction);
                        importedTransactions++;
                    } catch (Exception e) {
                        System.err.println("⚠️ Failed to import transaction: " + e.getMessage());
                    }
                }
            }

            // ✅ Import Budgets
            if (data.has("budgets")) {
                JsonArray budgets = data.getAsJsonArray("budgets");
                System.out.println("📊 Importing " + budgets.size() + " budgets...");

                for (JsonElement element : budgets) {
                    try {
                        Budget budget = gson.fromJson(element, Budget.class);
                        budget.setUserId(userId); // Override userId
                        budgetDAO.insert(budget);
                        importedBudgets++;
                    } catch (Exception e) {
                        System.err.println("⚠️ Failed to import budget: " + e.getMessage());
                    }
                }
            }

            // ✅ Import Recurring Transactions
            if (data.has("recurringTransactions")) {
                JsonArray recurrings = data.getAsJsonArray("recurringTransactions");
                System.out.println("📊 Importing " + recurrings.size() + " recurring transactions...");

                for (JsonElement element : recurrings) {
                    try {
                        RecurringTransaction recurring = gson.fromJson(element, RecurringTransaction.class);
                        recurring.setUserId(userId); // Override userId
                        recurringDAO.insert(recurring);
                        importedRecurring++;
                    } catch (Exception e) {
                        System.err.println("⚠️ Failed to import recurring transaction: " + e.getMessage());
                    }
                }
            }

            System.out.println("✅ JSON restore completed successfully");

            String message = String.format(
                    "Khôi phục JSON thành công!\n\n" +
                            "📊 Thống kê import:\n" +
                            "- Danh mục: %d\n" +
                            "- Giao dịch: %d\n" +
                            "- Ngân sách: %d\n" +
                            "- Giao dịch định kỳ: %d\n\n" +
                            "✅ Vui lòng reload lại màn hình để xem dữ liệu mới.",
                    importedCategories, importedTransactions, importedBudgets, importedRecurring
            );

            return new ServiceResult(true, message, jsonPath, true); // needsReload = true

        } catch (Exception e) {
            System.err.println("❌ JSON restore failed: " + e.getMessage());
            e.printStackTrace();
            return new ServiceResult(false, "Lỗi khôi phục JSON: " + e.getMessage());
        }
    }

    /**
     * Lấy danh sách backup history
     */
    public List<BackupHistory> getBackupHistory() {
        int userId = SessionManager.getInstance().getCurrentUserId();
        return backupHistoryDAO.findByUserId(userId);
    }

    /**
     * Lấy backup history gần đây
     */
    public List<BackupHistory> getRecentBackups(int limit) {
        int userId = SessionManager.getInstance().getCurrentUserId();
        return backupHistoryDAO.findRecentBackups(userId, limit);
    }

    /**
     * Lấy backup thành công gần nhất
     */
    public BackupHistory getLastSuccessfulBackup() {
        int userId = SessionManager.getInstance().getCurrentUserId();
        return backupHistoryDAO.findLastSuccessfulBackup(userId);
    }

    /**
     * Xóa backup history record
     */
    public ServiceResult deleteBackup(int backupId, boolean deleteFile) {
        BackupHistory backup = backupHistoryDAO.findById(backupId);
        if (backup == null) {
            return new ServiceResult(false, "Không tìm thấy bản ghi backup");
        }

        if (deleteFile && backup.getBackupPath() != null) {
            try {
                Files.deleteIfExists(Paths.get(backup.getBackupPath()));
                System.out.println("🗑️ Deleted backup file: " + backup.getBackupPath());
            } catch (IOException e) {
                System.err.println("⚠️ Could not delete backup file: " + e.getMessage());
            }
        }

        if (backupHistoryDAO.delete(backupId)) {
            return new ServiceResult(true, "Đã xóa bản ghi backup");
        }

        return new ServiceResult(false, "Không thể xóa bản ghi backup");
    }

    /**
     * Dọn dẹp backup cũ
     */
    public int cleanupOldBackups(int keepCount) {
        int userId = SessionManager.getInstance().getCurrentUserId();
        return backupHistoryDAO.deleteOldBackups(userId, keepCount);
    }

    /**
     * Thu thập dữ liệu user cho export
     */
    private JsonObject collectUserData(int userId) {
        JsonObject data = new JsonObject();
        data.addProperty("version", "1.0");
        data.addProperty("exportDate", LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME));
        data.addProperty("userId", userId);

        List<Category> categories = categoryDAO.findByUserId(userId);
        List<Transaction> transactions = transactionDAO.findByUserId(userId);
        List<Budget> budgets = budgetDAO.findByUserId(userId);
        List<RecurringTransaction> recurrings = recurringDAO.findByUserId(userId);

        data.add("categories", gson.toJsonTree(categories));
        data.add("transactions", gson.toJsonTree(transactions));
        data.add("budgets", gson.toJsonTree(budgets));
        data.add("recurringTransactions", gson.toJsonTree(recurrings));

        System.out.println("📊 Collected data: " + categories.size() + " categories, " +
                transactions.size() + " transactions, " +
                budgets.size() + " budgets, " +
                recurrings.size() + " recurring");

        return data;
    }

    /**
     * ✅ UPDATED: ServiceResult với flag needsRestart/needsReload
     */
    public static class ServiceResult {
        private final boolean success;
        private final String message;
        private final String filePath;
        private final boolean needsRestart;

        public ServiceResult(boolean success, String message) {
            this(success, message, null, false);
        }

        public ServiceResult(boolean success, String message, String filePath) {
            this(success, message, filePath, false);
        }

        public ServiceResult(boolean success, String message, String filePath, boolean needsRestart) {
            this.success = success;
            this.message = message;
            this.filePath = filePath;
            this.needsRestart = needsRestart;
        }

        public boolean isSuccess() { return success; }
        public String getMessage() { return message; }
        public String getFilePath() { return filePath; }
        public boolean needsRestart() { return needsRestart; }
    }
}