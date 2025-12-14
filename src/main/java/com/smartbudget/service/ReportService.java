package com.smartbudget.service;

import com.itextpdf.kernel.colors.ColorConstants;
import com.itextpdf.kernel.colors.DeviceRgb;
import com.itextpdf.kernel.font.PdfFont;
import com.itextpdf.kernel.font.PdfFontFactory;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.element.*;
import com.itextpdf.layout.properties.TextAlignment;
import com.itextpdf.layout.properties.UnitValue;
import com.itextpdf.io.font.PdfEncodings;
import com.smartbudget.dao.CategoryDAO;
import com.smartbudget.dao.TransactionDAO;
import com.smartbudget.model.Category;
import com.smartbudget.model.Transaction;
import com.smartbudget.model.User;
import com.smartbudget.util.SessionManager;
import com.smartbudget.util.ValidationUtil;

import java.io.File;
import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Service xuất báo cáo PDF
 * Sử dụng iText 7 để tạo file PDF
 */
public class ReportService {

    private final TransactionDAO transactionDAO;
    private final CategoryDAO categoryDAO;

    private static final String REPORTS_FOLDER = "reports";

    // Colors
    private static final DeviceRgb PRIMARY_COLOR = new DeviceRgb(59, 130, 246);    // Blue
    private static final DeviceRgb SUCCESS_COLOR = new DeviceRgb(16, 185, 129);    // Green
    private static final DeviceRgb DANGER_COLOR = new DeviceRgb(239, 68, 68);      // Red
    private static final DeviceRgb GRAY_COLOR = new DeviceRgb(107, 114, 128);      // Gray
    private static final DeviceRgb LIGHT_GRAY = new DeviceRgb(243, 244, 246);      // Light gray

    // Vietnamese font
    private PdfFont vietnameseFont;

    public ReportService() {
        this.transactionDAO = new TransactionDAO();
        this.categoryDAO = new CategoryDAO();
        initializeFont();
    }

    /**
     * Khởi tạo font hỗ trợ tiếng Việt
     */
    private void initializeFont() {
        try {
            // Sử dụng font hệ thống có sẵn hỗ trợ Unicode
            // Thử các font phổ biến theo thứ tự ưu tiên
            String[] fontPaths = {
                    "C:/Windows/Fonts/arial.ttf",           // Windows
                    "C:/Windows/Fonts/times.ttf",           // Windows
                    "C:/Windows/Fonts/tahoma.ttf",          // Windows
                    "/System/Library/Fonts/Helvetica.ttc",  // macOS
                    "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf", // Linux
            };

            for (String fontPath : fontPaths) {
                File fontFile = new File(fontPath);
                if (fontFile.exists()) {
                    vietnameseFont = PdfFontFactory.createFont(fontPath, PdfEncodings.IDENTITY_H,
                            PdfFontFactory.EmbeddingStrategy.PREFER_EMBEDDED);
                    System.out.println("✅ Loaded font: " + fontPath);
                    return;
                }
            }

            // Fallback: Sử dụng font mặc định với encoding UTF-8
            vietnameseFont = PdfFontFactory.createFont("Helvetica", PdfEncodings.IDENTITY_H);
            System.out.println("⚠ Using default Helvetica font");

        } catch (IOException e) {
            System.err.println("❌ Error loading Vietnamese font: " + e.getMessage());
            try {
                vietnameseFont = PdfFontFactory.createFont();
            } catch (IOException ex) {
                ex.printStackTrace();
            }
        }
    }

    /**
     * Xuất báo cáo theo tháng
     * @param month Tháng (1-12)
     * @param year Năm
     * @return ServiceResult với đường dẫn file
     */
    public ServiceResult exportMonthlyReport(int month, int year) {
        int userId = SessionManager.getInstance().getCurrentUserId();
        if (userId == -1) {
            return new ServiceResult(false, "Vui lòng đăng nhập");
        }

        try {
            // Tạo thư mục reports
            File reportsDir = new File(REPORTS_FOLDER);
            if (!reportsDir.exists()) {
                reportsDir.mkdirs();
            }

            // Tạo tên file
            String fileName = String.format("BaoCao_Thang%02d_%d_%s.pdf",
                    month, year,
                    LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss")));
            String filePath = REPORTS_FOLDER + File.separator + fileName;

            // Lấy dữ liệu
            LocalDate startDate = LocalDate.of(year, month, 1);
            LocalDate endDate = startDate.withDayOfMonth(startDate.lengthOfMonth());

            List<Transaction> transactions = transactionDAO.findByDateRange(userId, startDate, endDate);
            List<Category> categories = categoryDAO.findByUserId(userId);

            // Tạo PDF
            PdfWriter writer = new PdfWriter(filePath);
            PdfDocument pdf = new PdfDocument(writer);
            Document document = new Document(pdf);

            // Áp dụng font tiếng Việt cho toàn bộ document
            if (vietnameseFont != null) {
                document.setFont(vietnameseFont);
            }

            // Header
            addReportHeader(document, String.format("BÁO CÁO TÀI CHÍNH THÁNG %02d/%d", month, year));

            // Summary
            addMonthlySummary(document, transactions);

            // Chi tiết theo danh mục
            addCategoryBreakdown(document, transactions, categories, "expense");
            addCategoryBreakdown(document, transactions, categories, "income");

            // Bảng giao dịch chi tiết
            addTransactionTable(document, transactions);

            // Footer
            addReportFooter(document);

            document.close();

            System.out.println("✅ Monthly report exported: " + filePath);
            return new ServiceResult(true, "Xuất báo cáo thành công!\nFile: " + fileName, filePath);

        } catch (Exception e) {
            System.err.println("❌ Export failed: " + e.getMessage());
            e.printStackTrace();
            return new ServiceResult(false, "Lỗi xuất báo cáo: " + e.getMessage());
        }
    }

    /**
     * Xuất báo cáo theo khoảng thời gian tùy chọn
     * @param startDate Ngày bắt đầu
     * @param endDate Ngày kết thúc
     * @return ServiceResult
     */
    public ServiceResult exportCustomReport(LocalDate startDate, LocalDate endDate) {
        int userId = SessionManager.getInstance().getCurrentUserId();
        if (userId == -1) {
            return new ServiceResult(false, "Vui lòng đăng nhập");
        }

        try {
            File reportsDir = new File(REPORTS_FOLDER);
            if (!reportsDir.exists()) {
                reportsDir.mkdirs();
            }

            String fileName = String.format("BaoCao_%s_den_%s.pdf",
                    startDate.format(DateTimeFormatter.ofPattern("ddMMyyyy")),
                    endDate.format(DateTimeFormatter.ofPattern("ddMMyyyy")));
            String filePath = REPORTS_FOLDER + File.separator + fileName;

            List<Transaction> transactions = transactionDAO.findByDateRange(userId, startDate, endDate);
            List<Category> categories = categoryDAO.findByUserId(userId);

            PdfWriter writer = new PdfWriter(filePath);
            PdfDocument pdf = new PdfDocument(writer);
            Document document = new Document(pdf);

            // Header
            String title = String.format("BÁO CÁO TÀI CHÍNH\n%s - %s",
                    startDate.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")),
                    endDate.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")));
            addReportHeader(document, title);

            // Summary
            addMonthlySummary(document, transactions);

            // Chi tiết theo danh mục
            addCategoryBreakdown(document, transactions, categories, "expense");
            addCategoryBreakdown(document, transactions, categories, "income");

            // Bảng giao dịch
            addTransactionTable(document, transactions);

            // Footer
            addReportFooter(document);

            document.close();

            return new ServiceResult(true, "Xuất báo cáo thành công!\nFile: " + fileName, filePath);

        } catch (Exception e) {
            System.err.println("❌ Custom report export failed: " + e.getMessage());
            return new ServiceResult(false, "Lỗi xuất báo cáo: " + e.getMessage());
        }
    }

    /**
     * Xuất báo cáo đến đường dẫn tùy chọn
     * @param targetPath Đường dẫn file đích
     * @param startDate Ngày bắt đầu
     * @param endDate Ngày kết thúc
     * @return ServiceResult
     */
    public ServiceResult exportToPath(String targetPath, LocalDate startDate, LocalDate endDate) {
        int userId = SessionManager.getInstance().getCurrentUserId();
        if (userId == -1) {
            return new ServiceResult(false, "Vui lòng đăng nhập");
        }

        try {
            List<Transaction> transactions = transactionDAO.findByDateRange(userId, startDate, endDate);
            List<Category> categories = categoryDAO.findByUserId(userId);

            PdfWriter writer = new PdfWriter(targetPath);
            PdfDocument pdf = new PdfDocument(writer);
            Document document = new Document(pdf);

            String title = String.format("BÁO CÁO TÀI CHÍNH\n%s - %s",
                    startDate.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")),
                    endDate.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")));
            addReportHeader(document, title);

            addMonthlySummary(document, transactions);
            addCategoryBreakdown(document, transactions, categories, "expense");
            addCategoryBreakdown(document, transactions, categories, "income");
            addTransactionTable(document, transactions);
            addReportFooter(document);

            document.close();

            return new ServiceResult(true, "Xuất báo cáo thành công!", targetPath);

        } catch (Exception e) {
            return new ServiceResult(false, "Lỗi xuất báo cáo: " + e.getMessage());
        }
    }

    /**
     * Thêm header báo cáo
     */
    private void addReportHeader(Document document, String title) {
        // Logo/Title
        Paragraph header = new Paragraph("SMARTBUDGET")
                .setFontSize(24)
                .setBold()
                .setFontColor(PRIMARY_COLOR)
                .setTextAlignment(TextAlignment.CENTER);
        document.add(header);

        Paragraph subtitle = new Paragraph("Ứng dụng quản lý tài chính cá nhân")
                .setFontSize(10)
                .setFontColor(GRAY_COLOR)
                .setTextAlignment(TextAlignment.CENTER);
        document.add(subtitle);

        document.add(new Paragraph("\n"));

        // Report title
        Paragraph reportTitle = new Paragraph(title)
                .setFontSize(16)
                .setBold()
                .setTextAlignment(TextAlignment.CENTER);
        document.add(reportTitle);

        // User info
        User user = SessionManager.getInstance().getCurrentUser();
        if (user != null) {
            String userInfo = String.format("Người dùng: %s | Ngày xuất: %s",
                    user.getFullName() != null ? user.getFullName() : user.getUsername(),
                    LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")));

            Paragraph userPara = new Paragraph(userInfo)
                    .setFontSize(10)
                    .setFontColor(GRAY_COLOR)
                    .setTextAlignment(TextAlignment.CENTER);
            document.add(userPara);
        }

        document.add(new Paragraph("\n"));

        // Separator line
        document.add(new LineSeparator(new com.itextpdf.kernel.pdf.canvas.draw.SolidLine()));
        document.add(new Paragraph("\n"));
    }

    /**
     * Thêm tổng quan tháng
     */
    private void addMonthlySummary(Document document, List<Transaction> transactions) {
        Paragraph sectionTitle = new Paragraph("TỔNG QUAN")
                .setFontSize(14)
                .setBold()
                .setFontColor(PRIMARY_COLOR);
        document.add(sectionTitle);

        // Tính toán
        double totalIncome = transactions.stream()
                .filter(t -> "income".equals(t.getType()))
                .mapToDouble(Transaction::getAmount)
                .sum();

        double totalExpense = transactions.stream()
                .filter(t -> "expense".equals(t.getType()))
                .mapToDouble(Transaction::getAmount)
                .sum();

        double balance = totalIncome - totalExpense;

        // Tạo bảng summary
        Table summaryTable = new Table(UnitValue.createPercentArray(new float[]{1, 1, 1}))
                .useAllAvailableWidth();

        // Thu nhập
        Cell incomeCell = new Cell()
                .add(new Paragraph("THU NHẬP").setFontSize(10).setFontColor(GRAY_COLOR))
                .add(new Paragraph(formatMoney(totalIncome)).setFontSize(16).setBold().setFontColor(SUCCESS_COLOR))
                .setTextAlignment(TextAlignment.CENTER)
                .setBackgroundColor(new DeviceRgb(209, 250, 229))
                .setPadding(15);
        summaryTable.addCell(incomeCell);

        // Chi tiêu
        Cell expenseCell = new Cell()
                .add(new Paragraph("CHI TIÊU").setFontSize(10).setFontColor(GRAY_COLOR))
                .add(new Paragraph(formatMoney(totalExpense)).setFontSize(16).setBold().setFontColor(DANGER_COLOR))
                .setTextAlignment(TextAlignment.CENTER)
                .setBackgroundColor(new DeviceRgb(254, 226, 226))
                .setPadding(15);
        summaryTable.addCell(expenseCell);

        // Số dư
        DeviceRgb balanceColor = balance >= 0 ? SUCCESS_COLOR : DANGER_COLOR;
        DeviceRgb balanceBg = balance >= 0 ? new DeviceRgb(219, 234, 254) : new DeviceRgb(254, 226, 226);

        Cell balanceCell = new Cell()
                .add(new Paragraph("SỐ DƯ").setFontSize(10).setFontColor(GRAY_COLOR))
                .add(new Paragraph(formatMoney(balance)).setFontSize(16).setBold().setFontColor(balanceColor))
                .setTextAlignment(TextAlignment.CENTER)
                .setBackgroundColor(balanceBg)
                .setPadding(15);
        summaryTable.addCell(balanceCell);

        document.add(summaryTable);

        // Thống kê số lượng
        int totalCount = transactions.size();
        int incomeCount = (int) transactions.stream().filter(t -> "income".equals(t.getType())).count();
        int expenseCount = (int) transactions.stream().filter(t -> "expense".equals(t.getType())).count();

        Paragraph stats = new Paragraph(String.format(
                "Tổng số giao dịch: %d (Thu: %d | Chi: %d)", totalCount, incomeCount, expenseCount))
                .setFontSize(10)
                .setFontColor(GRAY_COLOR)
                .setTextAlignment(TextAlignment.CENTER)
                .setMarginTop(10);
        document.add(stats);

        document.add(new Paragraph("\n"));
    }

    /**
     * Thêm phân tích theo danh mục
     */
    private void addCategoryBreakdown(Document document, List<Transaction> transactions,
                                      List<Category> categories, String type) {
        String title = "expense".equals(type) ? "CHI TIÊU THEO DANH MỤC" : "THU NHẬP THEO DANH MỤC";
        DeviceRgb titleColor = "expense".equals(type) ? DANGER_COLOR : SUCCESS_COLOR;

        Paragraph sectionTitle = new Paragraph(title)
                .setFontSize(12)
                .setBold()
                .setFontColor(titleColor);
        document.add(sectionTitle);

        // Group by category
        Map<Integer, Double> categoryTotals = transactions.stream()
                .filter(t -> type.equals(t.getType()))
                .collect(Collectors.groupingBy(
                        Transaction::getCategoryId,
                        Collectors.summingDouble(Transaction::getAmount)
                ));

        if (categoryTotals.isEmpty()) {
            document.add(new Paragraph("Không có dữ liệu").setFontColor(GRAY_COLOR).setItalic());
            document.add(new Paragraph("\n"));
            return;
        }

        double total = categoryTotals.values().stream().mapToDouble(Double::doubleValue).sum();

        // Tạo bảng
        Table table = new Table(UnitValue.createPercentArray(new float[]{3, 2, 1}))
                .useAllAvailableWidth();

        // Header
        table.addHeaderCell(createHeaderCell("Danh mục"));
        table.addHeaderCell(createHeaderCell("Số tiền"));
        table.addHeaderCell(createHeaderCell("Tỷ lệ"));

        // Sắp xếp theo số tiền giảm dần
        List<Map.Entry<Integer, Double>> sortedEntries = categoryTotals.entrySet().stream()
                .sorted(Map.Entry.<Integer, Double>comparingByValue().reversed())
                .collect(Collectors.toList());

        for (Map.Entry<Integer, Double> entry : sortedEntries) {
            Category category = categories.stream()
                    .filter(c -> c.getCategoryId() == entry.getKey())
                    .findFirst()
                    .orElse(null);

            String categoryName = category != null
                    ? (category.getIcon() + " " + category.getCategoryName())
                    : "Không xác định";
            double amount = entry.getValue();
            double percentage = (amount / total) * 100;

            table.addCell(new Cell().add(new Paragraph(categoryName)).setPadding(8));
            table.addCell(new Cell().add(new Paragraph(formatMoney(amount)))
                    .setTextAlignment(TextAlignment.RIGHT).setPadding(8));
            table.addCell(new Cell().add(new Paragraph(String.format("%.1f%%", percentage)))
                    .setTextAlignment(TextAlignment.CENTER).setPadding(8));
        }

        document.add(table);
        document.add(new Paragraph("\n"));
    }

    /**
     * Thêm bảng giao dịch chi tiết
     */
    private void addTransactionTable(Document document, List<Transaction> transactions) {
        Paragraph sectionTitle = new Paragraph("CHI TIẾT GIAO DỊCH")
                .setFontSize(12)
                .setBold()
                .setFontColor(PRIMARY_COLOR);
        document.add(sectionTitle);

        if (transactions.isEmpty()) {
            document.add(new Paragraph("Không có giao dịch nào").setFontColor(GRAY_COLOR).setItalic());
            return;
        }

        // Tạo bảng
        Table table = new Table(UnitValue.createPercentArray(new float[]{1.5f, 1, 2, 2, 2}))
                .useAllAvailableWidth();

        // Header
        table.addHeaderCell(createHeaderCell("Ngày"));
        table.addHeaderCell(createHeaderCell("Loại"));
        table.addHeaderCell(createHeaderCell("Danh mục"));
        table.addHeaderCell(createHeaderCell("Số tiền"));
        table.addHeaderCell(createHeaderCell("Ghi chú"));

        // Data rows (giới hạn 100 dòng để file không quá lớn)
        int maxRows = Math.min(transactions.size(), 100);
        for (int i = 0; i < maxRows; i++) {
            Transaction t = transactions.get(i);

            // Ngày
            table.addCell(new Cell()
                    .add(new Paragraph(t.getTransactionDate().format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))))
                    .setFontSize(9).setPadding(5));

            // Loại
            String typeText = "income".equals(t.getType()) ? "Thu" : "Chi";
            DeviceRgb typeColor = "income".equals(t.getType()) ? SUCCESS_COLOR : DANGER_COLOR;
            table.addCell(new Cell()
                    .add(new Paragraph(typeText).setFontColor(typeColor))
                    .setFontSize(9).setPadding(5));

            // Danh mục
            String catName = t.getCategoryIcon() != null ? t.getCategoryIcon() + " " : "";
            catName += t.getCategoryName() != null ? t.getCategoryName() : "N/A";
            table.addCell(new Cell()
                    .add(new Paragraph(catName))
                    .setFontSize(9).setPadding(5));

            // Số tiền
            table.addCell(new Cell()
                    .add(new Paragraph(formatMoney(t.getAmount())).setFontColor(typeColor))
                    .setTextAlignment(TextAlignment.RIGHT)
                    .setFontSize(9).setPadding(5));

            // Ghi chú
            table.addCell(new Cell()
                    .add(new Paragraph(t.getNote() != null ? t.getNote() : "-"))
                    .setFontSize(9).setPadding(5));
        }

        document.add(table);

        if (transactions.size() > 100) {
            document.add(new Paragraph(String.format("... và %d giao dịch khác", transactions.size() - 100))
                    .setFontSize(9).setFontColor(GRAY_COLOR).setItalic());
        }
    }

    /**
     * Thêm footer báo cáo
     */
    private void addReportFooter(Document document) {
        document.add(new Paragraph("\n"));
        document.add(new LineSeparator(new com.itextpdf.kernel.pdf.canvas.draw.SolidLine()));

        Paragraph footer = new Paragraph(
                "Báo cáo được tạo tự động bởi SmartBudget | " +
                        LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss")))
                .setFontSize(8)
                .setFontColor(GRAY_COLOR)
                .setTextAlignment(TextAlignment.CENTER)
                .setMarginTop(10);
        document.add(footer);
    }

    /**
     * Tạo header cell cho bảng
     */
    private Cell createHeaderCell(String text) {
        return new Cell()
                .add(new Paragraph(text).setBold().setFontColor(ColorConstants.WHITE))
                .setBackgroundColor(PRIMARY_COLOR)
                .setTextAlignment(TextAlignment.CENTER)
                .setPadding(8);
    }

    /**
     * Format số tiền
     */
    private String formatMoney(double amount) {
        return ValidationUtil.formatAmount(amount) + " ₫";
    }

    /**
     * Kết quả service
     */
    public static class ServiceResult {
        private final boolean success;
        private final String message;
        private final String filePath;

        public ServiceResult(boolean success, String message) {
            this(success, message, null);
        }

        public ServiceResult(boolean success, String message, String filePath) {
            this.success = success;
            this.message = message;
            this.filePath = filePath;
        }

        public boolean isSuccess() { return success; }
        public String getMessage() { return message; }
        public String getFilePath() { return filePath; }
    }
}