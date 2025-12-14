package com.smartbudget.dao;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.sql.*;

public class DatabaseConnection {
    // Đường dẫn database trong thư mục user
    private static final String USER_HOME = System.getProperty("user.home");
    private static final String APP_DIR = USER_HOME + File.separator + ".smartbudget";
    private static final String DB_PATH = APP_DIR + File.separator + "smartbudget.db";
    private static final String DB_URL = "jdbc:sqlite:" + DB_PATH;
    private static Connection connection = null;

    // Template database trong resources (khi đóng gói .exe)
    private static final String TEMPLATE_DB_PATH = "/database/smartbudget.db";

    /**
     * Singleton pattern - Lấy kết nối duy nhất
     */
    public static Connection getConnection() {
        try {
            if (connection == null || connection.isClosed()) {
                // Tạo thư mục database nếu chưa có
                File appDir = new File(APP_DIR);
                if (!appDir.exists()) {
                    appDir.mkdirs();
                    System.out.println("Created app directory: " + APP_DIR);
                }

                // Nếu database chưa tồn tại, copy từ template
                File dbFile = new File(DB_PATH);
                if (!dbFile.exists()) {
                    copyDatabaseTemplate();
                }

                connection = DriverManager.getConnection(DB_URL);
                connection.setAutoCommit(true);

                // Enable foreign keys
                Statement stmt = connection.createStatement();
                stmt.execute("PRAGMA foreign_keys = ON");
                stmt.close();

                System.out.println("Database connected successfully at: " + DB_PATH);
                connection.setAutoCommit(true);

                System.out.println("Database connected successfully!");
            }
        } catch (SQLException e) {
            System.err.println("Database connection failed: " + e.getMessage());
            e.printStackTrace();
        }
        return connection;
    }

    /**
     * Khởi tạo toàn bộ database schema
     */
    public static void initializeDatabase() {
        try (Statement stmt = getConnection().createStatement()) {

            System.out.println("Initializing database tables...");

            // 1. BẢNG USER
            stmt.execute("""
                CREATE TABLE IF NOT EXISTS User (
                    user_id INTEGER PRIMARY KEY AUTOINCREMENT,
                    username TEXT NOT NULL UNIQUE,
                    email TEXT UNIQUE,
                    password_hash TEXT NOT NULL,
                    salt TEXT NOT NULL,
                    full_name TEXT,
                    avatar_path TEXT,
                    is_active INTEGER DEFAULT 1,
                    email_verified INTEGER DEFAULT 0,
                    last_login DATETIME,
                    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
                    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP
                )
            """);

            // Index cho User
            stmt.execute("CREATE INDEX IF NOT EXISTS idx_user_username ON User(username)");
            stmt.execute("CREATE INDEX IF NOT EXISTS idx_user_email ON User(email)");

            // 2. BẢNG CATEGORY
            stmt.execute("""
                CREATE TABLE IF NOT EXISTS Category (
                    category_id INTEGER PRIMARY KEY AUTOINCREMENT,
                    user_id INTEGER NOT NULL,
                    category_name TEXT NOT NULL,
                    type TEXT NOT NULL CHECK(type IN ('income', 'expense')),
                    icon TEXT DEFAULT '📁',
                    color TEXT DEFAULT '#3B82F6',
                    is_default INTEGER DEFAULT 0,
                    is_active INTEGER DEFAULT 1,
                    display_order INTEGER DEFAULT 0,
                    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
                    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP,
                    FOREIGN KEY (user_id) REFERENCES User(user_id) ON DELETE CASCADE
                )
            """);

            stmt.execute("CREATE INDEX IF NOT EXISTS idx_category_user ON Category(user_id)");
            stmt.execute("CREATE INDEX IF NOT EXISTS idx_category_type ON Category(type)");

            // 3. BẢNG TRANSACTION
            stmt.execute("""
                CREATE TABLE IF NOT EXISTS 'Transaction' (
                    transaction_id INTEGER PRIMARY KEY AUTOINCREMENT,
                    user_id INTEGER NOT NULL,
                    category_id INTEGER NOT NULL,
                    type TEXT NOT NULL CHECK(type IN ('income', 'expense')),
                    amount REAL NOT NULL CHECK(amount > 0),
                    transaction_date DATE NOT NULL,
                    note TEXT,
                    attachment_path TEXT,
                    is_recurring INTEGER DEFAULT 0,
                    recurring_id INTEGER,
                    location TEXT,
                    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
                    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP,
                    FOREIGN KEY (user_id) REFERENCES User(user_id) ON DELETE CASCADE,
                    FOREIGN KEY (category_id) REFERENCES Category(category_id) ON DELETE RESTRICT,
                    FOREIGN KEY (recurring_id) REFERENCES RecurringTransaction(recurring_id)
                )
            """);

            stmt.execute("CREATE INDEX IF NOT EXISTS idx_transaction_user ON 'Transaction'(user_id)");
            stmt.execute("CREATE INDEX IF NOT EXISTS idx_transaction_date ON 'Transaction'(transaction_date)");
            stmt.execute("CREATE INDEX IF NOT EXISTS idx_transaction_category ON 'Transaction'(category_id)");

            // 4. BẢNG RECURRING_TRANSACTION
            stmt.execute("""
                CREATE TABLE IF NOT EXISTS RecurringTransaction (
                    recurring_id INTEGER PRIMARY KEY AUTOINCREMENT,
                    user_id INTEGER NOT NULL,
                    category_id INTEGER NOT NULL,
                    type TEXT NOT NULL CHECK(type IN ('income', 'expense')),
                    amount REAL NOT NULL,
                    frequency TEXT NOT NULL CHECK(frequency IN ('daily', 'weekly', 'monthly', 'yearly')),
                    start_date DATE NOT NULL,
                    end_date DATE,
                    next_occurrence DATE NOT NULL,
                    note TEXT,
                    is_active INTEGER DEFAULT 1,
                    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
                    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP,
                    FOREIGN KEY (user_id) REFERENCES User(user_id) ON DELETE CASCADE,
                    FOREIGN KEY (category_id) REFERENCES Category(category_id) ON DELETE RESTRICT
                )
            """);

            stmt.execute("CREATE INDEX IF NOT EXISTS idx_recurring_user ON RecurringTransaction(user_id)");
            stmt.execute("CREATE INDEX IF NOT EXISTS idx_recurring_next ON RecurringTransaction(next_occurrence)");

            // 5. BẢNG BUDGET
            stmt.execute("""
                CREATE TABLE IF NOT EXISTS Budget (
                    budget_id INTEGER PRIMARY KEY AUTOINCREMENT,
                    user_id INTEGER NOT NULL,
                    category_id INTEGER NOT NULL,
                    amount REAL NOT NULL CHECK(amount > 0),
                    period TEXT NOT NULL CHECK(period IN ('weekly', 'monthly', 'quarterly', 'yearly')),
                    start_date DATE NOT NULL,
                    end_date DATE,
                    alert_threshold REAL DEFAULT 80.0,
                    is_active INTEGER DEFAULT 1,
                    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
                    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP,
                    FOREIGN KEY (user_id) REFERENCES User(user_id) ON DELETE CASCADE,
                    FOREIGN KEY (category_id) REFERENCES Category(category_id) ON DELETE CASCADE,
                    UNIQUE(user_id, category_id, period, start_date)
                )
            """);

            stmt.execute("CREATE INDEX IF NOT EXISTS idx_budget_user ON Budget(user_id)");
            stmt.execute("CREATE INDEX IF NOT EXISTS idx_budget_category ON Budget(category_id)");

            // 6. BẢNG NOTIFICATION
            stmt.execute("""
                CREATE TABLE IF NOT EXISTS Notification (
                    notification_id INTEGER PRIMARY KEY AUTOINCREMENT,
                    user_id INTEGER NOT NULL,
                    type TEXT NOT NULL CHECK(type IN ('budget_alert', 'recurring_due', 'insight', 'system')),
                    title TEXT NOT NULL,
                    message TEXT NOT NULL,
                    is_read INTEGER DEFAULT 0,
                    action_url TEXT,
                    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
                    FOREIGN KEY (user_id) REFERENCES User(user_id) ON DELETE CASCADE
                )
            """);

            stmt.execute("CREATE INDEX IF NOT EXISTS idx_notification_user ON Notification(user_id)");
            stmt.execute("CREATE INDEX IF NOT EXISTS idx_notification_read ON Notification(is_read)");

            // 7. BẢNG USER_SETTINGS
            stmt.execute("""
                CREATE TABLE IF NOT EXISTS UserSettings (
                    setting_id INTEGER PRIMARY KEY AUTOINCREMENT,
                    user_id INTEGER NOT NULL UNIQUE,
                    currency TEXT DEFAULT 'VND',
                    language TEXT DEFAULT 'vi',
                    theme TEXT DEFAULT 'light' CHECK(theme IN ('light', 'dark', 'auto')),
                    date_format TEXT DEFAULT 'DD/MM/YYYY',
                    first_day_of_week INTEGER DEFAULT 1 CHECK(first_day_of_week BETWEEN 0 AND 6),
                    enable_notifications INTEGER DEFAULT 1,
                    enable_budget_alerts INTEGER DEFAULT 1,
                    enable_recurring_reminders INTEGER DEFAULT 1,
                    auto_backup INTEGER DEFAULT 0,
                    backup_frequency TEXT DEFAULT 'weekly',
                    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
                    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP,
                    FOREIGN KEY (user_id) REFERENCES User(user_id) ON DELETE CASCADE
                )
            """);

            // 8. BẢNG BACKUP_HISTORY
            stmt.execute("""
                CREATE TABLE IF NOT EXISTS BackupHistory (
                    backup_id INTEGER PRIMARY KEY AUTOINCREMENT,
                    user_id INTEGER NOT NULL,
                    backup_path TEXT NOT NULL,
                    backup_size INTEGER,
                    backup_type TEXT CHECK(backup_type IN ('manual', 'auto')),
                    status TEXT DEFAULT 'completed' CHECK(status IN ('completed', 'failed', 'in_progress')),
                    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
                    FOREIGN KEY (user_id) REFERENCES User(user_id) ON DELETE CASCADE
                )
            """);

            stmt.execute("CREATE INDEX IF NOT EXISTS idx_backup_user ON BackupHistory(user_id)");

            // 9. BẢNG PASSWORD_RESET
            stmt.execute("""
                CREATE TABLE IF NOT EXISTS PasswordReset (
                    reset_id INTEGER PRIMARY KEY AUTOINCREMENT,
                    user_id INTEGER NOT NULL,
                    reset_token TEXT NOT NULL UNIQUE,
                    expires_at DATETIME NOT NULL,
                    is_used INTEGER DEFAULT 0,
                    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
                    FOREIGN KEY (user_id) REFERENCES User(user_id) ON DELETE CASCADE
                )
            """);

            stmt.execute("CREATE INDEX IF NOT EXISTS idx_reset_token ON PasswordReset(reset_token)");
            stmt.execute("CREATE INDEX IF NOT EXISTS idx_reset_expires ON PasswordReset(expires_at)");

            // 10. BẢNG AUDIT_LOG
            stmt.execute("""
                CREATE TABLE IF NOT EXISTS AuditLog (
                    log_id INTEGER PRIMARY KEY AUTOINCREMENT,
                    user_id INTEGER,
                    action TEXT NOT NULL,
                    entity_type TEXT,
                    entity_id INTEGER,
                    old_value TEXT,
                    new_value TEXT,
                    ip_address TEXT,
                    user_agent TEXT,
                    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
                    FOREIGN KEY (user_id) REFERENCES User(user_id) ON DELETE SET NULL
                )
            """);

            // 11. BẢNG SECURITY QUESTION
            stmt.execute("""
                CREATE TABLE IF NOT EXISTS SecurityQuestion (
                    question_id INTEGER PRIMARY KEY AUTOINCREMENT,
                    question_text TEXT NOT NULL UNIQUE,
                    display_order INTEGER DEFAULT 0,
                    is_active INTEGER DEFAULT 1,
                    created_at DATETIME DEFAULT CURRENT_TIMESTAMP
                )
            """);

            stmt.execute("CREATE INDEX IF NOT EXISTS idx_security_question_active ON SecurityQuestion(is_active)");

            // 12. BẢNG USER SECURITY ANSWER
                        stmt.execute("""
                CREATE TABLE IF NOT EXISTS UserSecurityAnswer (
                    answer_id INTEGER PRIMARY KEY AUTOINCREMENT,
                    user_id INTEGER NOT NULL,
                    question_id INTEGER NOT NULL,
                    answer_hash TEXT NOT NULL,
                    answer_salt TEXT NOT NULL,
                    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
                    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP,
                    FOREIGN KEY (user_id) REFERENCES User(user_id) ON DELETE CASCADE,
                    FOREIGN KEY (question_id) REFERENCES SecurityQuestion(question_id) ON DELETE CASCADE,
                    UNIQUE(user_id, question_id)
                )
            """);
                        stmt.execute("CREATE INDEX IF NOT EXISTS idx_security_answer_user ON UserSecurityAnswer(user_id)");

            // Insert default security questions
                        stmt.execute("""
                INSERT OR IGNORE INTO SecurityQuestion (question_text, display_order) VALUES
                ('Tên thú cưng đầu tiên của bạn?', 1),
                ('Tên trường cấp 3 của bạn?', 2),
                ('Thành phố bạn sinh ra?', 3),
                ('Tên người bạn thân nhất thời thơ ấu?', 4),
                ('Món ăn yêu thích của bạn?', 5),
                ('Tên đường bạn sống khi còn nhỏ?', 6),
                ('Biệt danh của bạn khi còn bé?', 7),
                ('Tên giáo viên yêu thích của bạn?', 8)
            """);

            System.out.println("Security Questions tables created successfully!");

            stmt.execute("CREATE INDEX IF NOT EXISTS idx_audit_user ON AuditLog(user_id)");
            stmt.execute("CREATE INDEX IF NOT EXISTS idx_audit_date ON AuditLog(created_at)");

            System.out.println("All tables created successfully!");

            // Tạo triggers
            createTriggers();

            // Tạo views
            createViews();

        } catch (SQLException e) {
            System.err.println("Error initializing database: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * Copy database template từ resources (khi chạy từ .exe)
     */
    private static void copyDatabaseTemplate() {
        System.out.println("Copying database template...");

        // Thử copy từ resources (khi chạy từ .exe)
        try (InputStream is = DatabaseConnection.class.getResourceAsStream(TEMPLATE_DB_PATH)) {
            if (is != null) {
                File dbFile = new File(DB_PATH);
                try (FileOutputStream fos = new FileOutputStream(dbFile)) {
                    byte[] buffer = new byte[8192];
                    int length;
                    while ((length = is.read(buffer)) > 0) {
                        fos.write(buffer, 0, length);
                    }
                    System.out.println("✅ Database template copied successfully!");
                }
            } else {
                // Nếu không có template (dev mode), tạo database mới
                System.out.println("No template found, will create new database...");
            }
        } catch (IOException e) {
            System.err.println("Could not copy database template: " + e.getMessage());
            System.out.println("Will create new database instead...");
        }
    }

    /**
     * Tạo các triggers
     */
    private static void createTriggers() {
        try (Statement stmt = getConnection().createStatement()) {

            System.out.println("Creating triggers...");

            // Trigger: Auto update timestamp cho User
            stmt.execute("""
                CREATE TRIGGER IF NOT EXISTS update_user_timestamp
                AFTER UPDATE ON User
                BEGIN
                    UPDATE User SET updated_at = CURRENT_TIMESTAMP 
                    WHERE user_id = NEW.user_id;
                END
            """);

            // Trigger: Auto update timestamp cho Transaction
            stmt.execute("""
                CREATE TRIGGER IF NOT EXISTS update_transaction_timestamp
                AFTER UPDATE ON 'Transaction'
                BEGIN
                    UPDATE 'Transaction' SET updated_at = CURRENT_TIMESTAMP 
                    WHERE transaction_id = NEW.transaction_id;
                END
            """);

            // Trigger: Auto update timestamp cho Category
            stmt.execute("""
                CREATE TRIGGER IF NOT EXISTS update_category_timestamp
                AFTER UPDATE ON Category
                BEGIN
                    UPDATE Category SET updated_at = CURRENT_TIMESTAMP 
                    WHERE category_id = NEW.category_id;
                END
            """);

            // ⭐ Trigger 4: Check budget after transaction (THÊM MỚI - OPTIONAL)
            // NOTE: Notification chưa có NotificationDAO, sẽ làm ở Phase 7
            // Trigger này chỉ demo logic, thực tế budget alert đã handle trong TransactionService
            stmt.execute("""
            CREATE TRIGGER IF NOT EXISTS check_budget_after_transaction
            AFTER INSERT ON 'Transaction'
            FOR EACH ROW
            WHEN NEW.type = 'expense'
            BEGIN
                -- Logic này chỉ demo, thực tế đã handle trong Java code
                -- Vì SQLite trigger khó tạo notification phức tạp
                SELECT 1; -- Placeholder
            END
        """);
            // Trigger: Auto update timestamp cho UserSecurityAnswer
            stmt.execute("""
            CREATE TRIGGER IF NOT EXISTS update_security_answer_timestamp
            AFTER UPDATE ON UserSecurityAnswer
            BEGIN
                UPDATE UserSecurityAnswer SET updated_at = CURRENT_TIMESTAMP 
                WHERE answer_id = NEW.answer_id;
            END
        """);

            System.out.println("Triggers created successfully!");

        } catch (SQLException e) {
            System.err.println("Error creating triggers: " + e.getMessage());
        }
    }

    /**
     * Tạo các views
     */
    private static void createViews() {
        try (Statement stmt = getConnection().createStatement()) {

            System.out.println("Creating views...");

            // View: Tổng thu chi theo tháng
            stmt.execute("""
                CREATE VIEW IF NOT EXISTS MonthlyTransactionSummary AS
                SELECT
                    user_id,
                    strftime('%Y-%m', transaction_date) AS month,
                    type,
                    SUM(amount) AS total_amount,
                    COUNT(*) AS transaction_count
                FROM 'Transaction'
                GROUP BY user_id, month, type
            """);

            // View: Chi tiêu theo danh mục
            stmt.execute("""
                CREATE VIEW IF NOT EXISTS CategorySpendingSummary AS
                SELECT
                    t.user_id,
                    c.category_name,
                    c.type,
                    COUNT(t.transaction_id) AS transaction_count,
                    SUM(t.amount) AS total_amount,
                    AVG(t.amount) AS avg_amount
                FROM 'Transaction' t
                JOIN Category c ON t.category_id = c.category_id
                GROUP BY t.user_id, c.category_id
            """);

            // ⭐ View 3: BudgetVsActual
            stmt.execute("""
            CREATE VIEW IF NOT EXISTS BudgetVsActual AS
            SELECT
                b.budget_id,
                b.user_id,
                b.category_id,
                c.category_name,
                c.icon,
                c.color,
                b.amount AS budget_amount,
                b.period,
                b.start_date,
                b.end_date,
                b.alert_threshold,
                b.is_active,
                COALESCE(SUM(t.amount), 0) AS actual_spent,
                b.amount - COALESCE(SUM(t.amount), 0) AS remaining,
                ROUND((COALESCE(SUM(t.amount), 0) / b.amount * 100), 2) AS usage_percentage
            FROM Budget b
            LEFT JOIN Category c ON b.category_id = c.category_id
            LEFT JOIN 'Transaction' t ON t.category_id = b.category_id
                AND t.type = 'expense'
                AND t.transaction_date BETWEEN b.start_date AND COALESCE(b.end_date, date('now'))
                AND t.user_id = b.user_id
            WHERE b.is_active = 1
            GROUP BY b.budget_id, b.user_id, b.category_id, c.category_name, 
                     c.icon, c.color, b.amount, b.period, b.start_date, 
                     b.end_date, b.alert_threshold, b.is_active
        """);

            System.out.println("Views created successfully!");

        } catch (SQLException e) {
            System.err.println("Error creating views: " + e.getMessage());
        }
    }

    /**
     * Drop và recreate views (dùng khi cần update view structure)
     */
    public static void recreateViews() {
        try (Statement stmt = getConnection().createStatement()) {
            System.out.println("Dropping old views...");

            // Drop old views
            stmt.execute("DROP VIEW IF EXISTS BudgetVsActual");
            stmt.execute("DROP VIEW IF EXISTS MonthlyTransactionSummary");
            stmt.execute("DROP VIEW IF EXISTS CategorySpendingSummary");

            System.out.println("✅ Old views dropped!");

            // Recreate views
            createViews();

        } catch (SQLException e) {
            System.err.println("❌ Error recreating views: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * Đóng kết nối database
     */
    public static void closeConnection() {
        try {
            if (connection != null && !connection.isClosed()) {
                connection.close();
                System.out.println("Database connection closed.");
            }
        } catch (SQLException e) {
            System.err.println("Error closing database: " + e.getMessage());
        }
    }
}