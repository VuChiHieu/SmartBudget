package com.smartbudget.service;

import com.smartbudget.model.Transaction;
import com.smartbudget.util.ValidationUtil;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.TextStyle;
import java.time.temporal.TemporalAdjusters;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Service tập trung xử lý logic thống kê và phân tích
 */
public class StatisticsService {

    private final TransactionService transactionService;

    public StatisticsService() {
        this.transactionService = new TransactionService();
    }

    // ==========================================
    // MONTHLY STATISTICS
    // ==========================================

    public MonthlyStats getMonthlyStats(LocalDate date) {
        LocalDate monthStart = date.withDayOfMonth(1);
        LocalDate monthEnd = date.withDayOfMonth(date.lengthOfMonth());

        double income = transactionService.getTotalIncome(monthStart, monthEnd);
        double expense = transactionService.getTotalExpense(monthStart, monthEnd);
        double balance = income - expense;

        return new MonthlyStats(income, expense, balance, monthStart, monthEnd);
    }

    public MonthlyComparison getMonthlyComparison() {
        LocalDate now = LocalDate.now();

        MonthlyStats thisMonth = getMonthlyStats(now);
        MonthlyStats lastMonth = getMonthlyStats(now.minusMonths(1));

        double changePercent = lastMonth.expense > 0
                ? ((thisMonth.expense - lastMonth.expense) / lastMonth.expense) * 100
                : 0;

        return new MonthlyComparison(thisMonth, lastMonth, changePercent);
    }

    public Map<String, MonthlyStats> getTrendData(int months) {
        Map<String, MonthlyStats> trendData = new LinkedHashMap<>();
        LocalDate now = LocalDate.now();

        for (int i = months - 1; i >= 0; i--) {
            LocalDate month = now.minusMonths(i);
            String monthLabel = month.getMonth().getDisplayName(TextStyle.SHORT, new Locale("vi"))
                    + " " + month.getYear();

            trendData.put(monthLabel, getMonthlyStats(month));
        }

        return trendData;
    }

    public Map<String, Double> getCategoryExpenses(LocalDate startDate, LocalDate endDate) {
        List<Transaction> expenses = transactionService.getTransactionsByDateRange(startDate, endDate)
                .stream()
                .filter(t -> "expense".equals(t.getType()))
                .collect(Collectors.toList());

        Map<String, Double> categoryTotals = new HashMap<>();
        for (Transaction t : expenses) {
            String categoryName = t.getCategoryName() != null ? t.getCategoryName() : "Khác";
            categoryTotals.merge(categoryName, t.getAmount(), Double::sum);
        }

        return categoryTotals;
    }

    // ==========================================
    // WEEKLY ANALYSIS
    // ==========================================

    public WeeklyStats getWeeklyStats(LocalDate weekStart) {
        LocalDate weekEnd = weekStart.plusDays(6);

        Map<String, Double> dailyData = getDailyExpenses(weekStart, weekEnd);
        double total = dailyData.values().stream().mapToDouble(Double::doubleValue).sum();
        long daysWithData = dailyData.values().stream().filter(v -> v > 0).count();
        double avgDaily = daysWithData > 0 ? total / daysWithData : 0;

        return new WeeklyStats(weekStart, weekEnd, dailyData, total, daysWithData, avgDaily);
    }

    public WeeklyComparison getWeeklyComparison() {
        LocalDate today = LocalDate.now();
        LocalDate thisWeekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDate lastWeekStart = thisWeekStart.minusWeeks(1);

        WeeklyStats thisWeek = getWeeklyStats(thisWeekStart);
        WeeklyStats lastWeek = getWeeklyStats(lastWeekStart);

        double changePercent = lastWeek.total > 0
                ? ((thisWeek.total - lastWeek.total) / lastWeek.total) * 100
                : 0;

        return new WeeklyComparison(thisWeek, lastWeek, changePercent);
    }

    /**
     * So sánh chi tiêu theo ngày của tuần này với cùng ngày tháng trước
     */
    public DailyComparison getDailyComparison() {
        LocalDate today = LocalDate.now();
        LocalDate lastMonthSameDay = today.minusMonths(1);

        // Lấy chi tiêu ngày hôm nay
        double todayExpense = transactionService.getTransactionsByDateRange(today, today)
                .stream()
                .filter(t -> "expense".equals(t.getType()))
                .mapToDouble(Transaction::getAmount)
                .sum();

        // Lấy chi tiêu cùng ngày tháng trước
        double lastMonthExpense = transactionService.getTransactionsByDateRange(lastMonthSameDay, lastMonthSameDay)
                .stream()
                .filter(t -> "expense".equals(t.getType()))
                .mapToDouble(Transaction::getAmount)
                .sum();

        double changePercent = lastMonthExpense > 0
                ? ((todayExpense - lastMonthExpense) / lastMonthExpense) * 100
                : 0;

        return new DailyComparison(todayExpense, lastMonthExpense, changePercent, today, lastMonthSameDay);
    }

    /**
     * Phân tích chi tiêu theo category trong tuần này vs tuần trước
     */
    public Map<String, CategoryComparison> getCategoryWeeklyComparison() {
        LocalDate today = LocalDate.now();
        LocalDate thisWeekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDate thisWeekEnd = thisWeekStart.plusDays(6);
        LocalDate lastWeekStart = thisWeekStart.minusWeeks(1);
        LocalDate lastWeekEnd = lastWeekStart.plusDays(6);

        Map<String, Double> thisWeekCategories = getCategoryExpenses(thisWeekStart, thisWeekEnd);
        Map<String, Double> lastWeekCategories = getCategoryExpenses(lastWeekStart, lastWeekEnd);

        Map<String, CategoryComparison> comparisons = new HashMap<>();

        // So sánh các category có trong cả 2 tuần
        Set<String> allCategories = new HashSet<>();
        allCategories.addAll(thisWeekCategories.keySet());
        allCategories.addAll(lastWeekCategories.keySet());

        for (String category : allCategories) {
            double thisWeekAmount = thisWeekCategories.getOrDefault(category, 0.0);
            double lastWeekAmount = lastWeekCategories.getOrDefault(category, 0.0);

            double changePercent = lastWeekAmount > 0
                    ? ((thisWeekAmount - lastWeekAmount) / lastWeekAmount) * 100
                    : (thisWeekAmount > 0 ? 100 : 0);

            comparisons.put(category, new CategoryComparison(
                    category, thisWeekAmount, lastWeekAmount, changePercent
            ));
        }

        return comparisons;
    }

    private Map<String, Double> getDailyExpenses(LocalDate startDate, LocalDate endDate) {
        Map<String, Double> dailyData = new LinkedHashMap<>();

        LocalDate current = startDate;
        while (!current.isAfter(endDate)) {
            String dayName = getDayName(current.getDayOfWeek());
            dailyData.put(dayName, 0.0);
            current = current.plusDays(1);
        }

        List<Transaction> expenses = transactionService.getTransactionsByDateRange(startDate, endDate)
                .stream()
                .filter(t -> "expense".equals(t.getType()))
                .collect(Collectors.toList());

        for (Transaction t : expenses) {
            String dayName = getDayName(t.getTransactionDate().getDayOfWeek());
            dailyData.merge(dayName, t.getAmount(), Double::sum);
        }

        return dailyData;
    }

    public String getDayName(DayOfWeek dayOfWeek) {
        return switch (dayOfWeek) {
            case MONDAY -> "T2";
            case TUESDAY -> "T3";
            case WEDNESDAY -> "T4";
            case THURSDAY -> "T5";
            case FRIDAY -> "T6";
            case SATURDAY -> "T7";
            case SUNDAY -> "CN";
        };
    }

    public String getFullDayName(String shortName) {
        return switch (shortName) {
            case "T2" -> "Thứ 2";
            case "T3" -> "Thứ 3";
            case "T4" -> "Thứ 4";
            case "T5" -> "Thứ 5";
            case "T6" -> "Thứ 6";
            case "T7" -> "Thứ 7";
            case "CN" -> "Chủ nhật";
            default -> shortName;
        };
    }

    // ==========================================
    // INSIGHTS GENERATION
    // ==========================================

    public List<Insight> getAllInsights() {
        List<Insight> insights = new ArrayList<>();

        insights.addAll(getSpendingTrendInsights());
        insights.addAll(getCategoryInsights());
        insights.addAll(getBudgetInsights());
        insights.addAll(getSavingsInsights());
        insights.addAll(getTimingInsights());
        insights.addAll(getDailyComparisonInsights());
        insights.addAll(getCategoryWeeklyInsights());

        insights.sort(Comparator.comparingInt(Insight::getPriority).reversed());

        return insights;
    }

    private List<Insight> getDailyComparisonInsights() {
        List<Insight> insights = new ArrayList<>();

        DailyComparison comparison = getDailyComparison();

        if (comparison.lastMonthExpense > 0 || comparison.todayExpense > 0) {
            if (comparison.changePercent > 50) {
                insights.add(new Insight(
                        "warning",
                        "Chi tiêu hôm nay tăng cao",
                        String.format("Hôm nay bạn chi nhiều hơn %.1f%% so với cùng ngày tháng trước " +
                                        "(%s ₫ so với %s ₫). Hãy kiểm soát chi tiêu!",
                                comparison.changePercent,
                                ValidationUtil.formatAmount(comparison.todayExpense),
                                ValidationUtil.formatAmount(comparison.lastMonthExpense)),
                        7
                ));
            } else if (comparison.changePercent < -30) {
                insights.add(new Insight(
                        "success",
                        "Tiết kiệm tốt hôm nay",
                        String.format("Hôm nay bạn tiết kiệm được %.1f%% so với cùng ngày tháng trước. Tuyệt vời!",
                                Math.abs(comparison.changePercent)),
                        6
                ));
            }
        }

        return insights;
    }

    private List<Insight> getCategoryWeeklyInsights() {
        List<Insight> insights = new ArrayList<>();

        Map<String, CategoryComparison> comparisons = getCategoryWeeklyComparison();

        // Tìm category tăng nhiều nhất
        Optional<CategoryComparison> maxIncrease = comparisons.values().stream()
                .filter(c -> c.changePercent > 20)
                .max(Comparator.comparingDouble(c -> c.changePercent));

        if (maxIncrease.isPresent()) {
            CategoryComparison cat = maxIncrease.get();
            insights.add(new Insight(
                    "info",
                    "Chi tiêu tăng ở danh mục " + cat.categoryName,
                    String.format("Tuần này bạn chi nhiều hơn %.1f%% cho '%s' so với tuần trước " +
                                    "(%s ₫ so với %s ₫).",
                            cat.changePercent, cat.categoryName,
                            ValidationUtil.formatAmount(cat.thisWeekAmount),
                            ValidationUtil.formatAmount(cat.lastWeekAmount)),
                    6
            ));
        }

        // Tìm category giảm nhiều nhất
        Optional<CategoryComparison> maxDecrease = comparisons.values().stream()
                .filter(c -> c.changePercent < -20)
                .min(Comparator.comparingDouble(c -> c.changePercent));

        if (maxDecrease.isPresent()) {
            CategoryComparison cat = maxDecrease.get();
            insights.add(new Insight(
                    "success",
                    "Tiết kiệm tốt ở danh mục " + cat.categoryName,
                    String.format("Tuần này bạn tiết kiệm được %.1f%% cho '%s' so với tuần trước. Tốt lắm!",
                            Math.abs(cat.changePercent), cat.categoryName),
                    6
            ));
        }

        return insights;
    }

    private List<Insight> getSpendingTrendInsights() {
        List<Insight> insights = new ArrayList<>();

        MonthlyComparison comparison = getMonthlyComparison();
        double changePercent = comparison.changePercent;

        if (comparison.lastMonth.expense > 0) {
            if (changePercent > 20) {
                insights.add(new Insight(
                        "warning",
                        "Chi tiêu tăng đột biến",
                        String.format("Chi tiêu tháng này tăng %.1f%% so với tháng trước (tăng %s ₫). " +
                                        "Hãy xem xét cắt giảm chi tiêu không cần thiết.",
                                changePercent,
                                ValidationUtil.formatAmount(comparison.thisMonth.expense - comparison.lastMonth.expense)),
                        9
                ));
            } else if (changePercent > 10) {
                insights.add(new Insight(
                        "info",
                        "Chi tiêu tăng nhẹ",
                        String.format("Chi tiêu tăng %.1f%% so với tháng trước. " +
                                "Theo dõi và kiểm soát để tránh vượt ngân sách.", changePercent),
                        7
                ));
            } else if (changePercent < -15) {
                insights.add(new Insight(
                        "success",
                        "Tiết kiệm xuất sắc",
                        String.format("Tuyệt vời! Bạn đã giảm %.1f%% chi tiêu so với tháng trước. " +
                                "Tiếp tục duy trì thói quen tốt này!", Math.abs(changePercent)),
                        8
                ));
            }
        }

        return insights;
    }

    private List<Insight> getCategoryInsights() {
        List<Insight> insights = new ArrayList<>();

        LocalDate now = LocalDate.now();
        LocalDate monthStart = now.withDayOfMonth(1);

        Map<String, Double> categoryTotals = getCategoryExpenses(monthStart, now);

        if (categoryTotals.isEmpty()) return insights;

        double totalExpense = categoryTotals.values().stream().mapToDouble(Double::doubleValue).sum();

        Map.Entry<String, Double> topCategory = categoryTotals.entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .orElse(null);

        if (topCategory != null) {
            double percentage = (topCategory.getValue() / totalExpense) * 100;

            if (percentage > 40) {
                insights.add(new Insight(
                        "warning",
                        "Chi tiêu tập trung vào 1 danh mục",
                        String.format("%.1f%% chi tiêu của bạn dành cho '%s' (%s ₫). " +
                                        "Hãy cân bằng chi tiêu giữa các danh mục.",
                                percentage, topCategory.getKey(),
                                ValidationUtil.formatAmount(topCategory.getValue())),
                        8
                ));
            } else if (percentage > 25) {
                insights.add(new Insight(
                        "info",
                        "Danh mục chi tiêu nhiều nhất",
                        String.format("'%s' chiếm %.1f%% tổng chi tiêu (%s ₫).",
                                topCategory.getKey(), percentage,
                                ValidationUtil.formatAmount(topCategory.getValue())),
                        6
                ));
            }
        }

        return insights;
    }

    private List<Insight> getBudgetInsights() {
        List<Insight> insights = new ArrayList<>();

        MonthlyStats thisMonth = getMonthlyStats(LocalDate.now());

        if (thisMonth.income > 0) {
            double spendingRatio = (thisMonth.expense / thisMonth.income) * 100;

            if (spendingRatio > 95) {
                insights.add(new Insight(
                        "danger",
                        "Nguy cơ chi vượt thu",
                        String.format("Bạn đã chi %.1f%% thu nhập! " +
                                "Cẩn thận với tình trạng chi vượt thu nhập.", spendingRatio),
                        10
                ));
            } else if (spendingRatio > 80) {
                insights.add(new Insight(
                        "warning",
                        "Chi tiêu cao",
                        String.format("Chi tiêu chiếm %.1f%% thu nhập. " +
                                "Hãy kiểm soát để đảm bảo có tiền tiết kiệm.", spendingRatio),
                        8
                ));
            } else if (spendingRatio < 50) {
                insights.add(new Insight(
                        "success",
                        "Khả năng tiết kiệm tốt",
                        String.format("Bạn chỉ chi %.1f%% thu nhập. " +
                                "Khả năng tiết kiệm của bạn rất tốt! Cân nhắc đầu tư số dư.", spendingRatio),
                        7
                ));
            }
        }

        return insights;
    }

    private List<Insight> getSavingsInsights() {
        List<Insight> insights = new ArrayList<>();

        LocalDate now = LocalDate.now();
        double[] monthlyExpenses = new double[3];

        for (int i = 0; i < 3; i++) {
            MonthlyStats stats = getMonthlyStats(now.minusMonths(i));
            monthlyExpenses[i] = stats.expense;
        }

        boolean decreasingTrend = monthlyExpenses[0] < monthlyExpenses[1] &&
                monthlyExpenses[1] < monthlyExpenses[2];

        if (decreasingTrend && monthlyExpenses[2] > 0) {
            double improvement = ((monthlyExpenses[2] - monthlyExpenses[0]) / monthlyExpenses[2]) * 100;
            insights.add(new Insight(
                    "success",
                    "Xu hướng tiết kiệm tích cực",
                    String.format("Chi tiêu giảm dần trong 3 tháng qua (giảm %.1f%%). " +
                            "Xu hướng rất tốt, hãy duy trì!", improvement),
                    8
            ));
        }

        return insights;
    }

    private List<Insight> getTimingInsights() {
        List<Insight> insights = new ArrayList<>();

        LocalDate now = LocalDate.now();
        LocalDate monthStart = now.withDayOfMonth(1);

        List<Transaction> expenses = transactionService.getTransactionsByDateRange(monthStart, now)
                .stream()
                .filter(t -> "expense".equals(t.getType()))
                .collect(Collectors.toList());

        if (expenses.isEmpty()) return insights;

        Map<DayOfWeek, Double> dayOfWeekExpenses = new EnumMap<>(DayOfWeek.class);
        for (Transaction t : expenses) {
            DayOfWeek day = t.getTransactionDate().getDayOfWeek();
            dayOfWeekExpenses.merge(day, t.getAmount(), Double::sum);
        }

        Map.Entry<DayOfWeek, Double> maxDay = dayOfWeekExpenses.entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .orElse(null);

        if (maxDay != null && (maxDay.getKey() == DayOfWeek.SATURDAY || maxDay.getKey() == DayOfWeek.SUNDAY)) {
            double totalExpense = expenses.stream().mapToDouble(Transaction::getAmount).sum();
            double weekendPercent = (maxDay.getValue() / totalExpense) * 100;

            if (weekendPercent > 30) {
                insights.add(new Insight(
                        "info",
                        "Chi tiêu cuối tuần cao",
                        String.format("Bạn chi nhiều vào %s (%.1f%% tổng chi). " +
                                        "Hãy lập kế hoạch chi tiêu cuối tuần để tiết kiệm hơn.",
                                maxDay.getKey() == DayOfWeek.SATURDAY ? "Thứ 7" : "Chủ nhật",
                                weekendPercent),
                        6
                ));
            }
        }

        return insights;
    }

    // ==========================================
    // DATA CLASSES
    // ==========================================

    public static class MonthlyStats {
        public final double income;
        public final double expense;
        public final double balance;
        public final LocalDate startDate;
        public final LocalDate endDate;

        public MonthlyStats(double income, double expense, double balance,
                            LocalDate startDate, LocalDate endDate) {
            this.income = income;
            this.expense = expense;
            this.balance = balance;
            this.startDate = startDate;
            this.endDate = endDate;
        }
    }

    public static class MonthlyComparison {
        public final MonthlyStats thisMonth;
        public final MonthlyStats lastMonth;
        public final double changePercent;

        public MonthlyComparison(MonthlyStats thisMonth, MonthlyStats lastMonth, double changePercent) {
            this.thisMonth = thisMonth;
            this.lastMonth = lastMonth;
            this.changePercent = changePercent;
        }
    }

    public static class WeeklyStats {
        public final LocalDate startDate;
        public final LocalDate endDate;
        public final Map<String, Double> dailyData;
        public final double total;
        public final long daysWithData;
        public final double avgDaily;

        public WeeklyStats(LocalDate startDate, LocalDate endDate, Map<String, Double> dailyData,
                           double total, long daysWithData, double avgDaily) {
            this.startDate = startDate;
            this.endDate = endDate;
            this.dailyData = dailyData;
            this.total = total;
            this.daysWithData = daysWithData;
            this.avgDaily = avgDaily;
        }
    }

    public static class WeeklyComparison {
        public final WeeklyStats thisWeek;
        public final WeeklyStats lastWeek;
        public final double changePercent;

        public WeeklyComparison(WeeklyStats thisWeek, WeeklyStats lastWeek, double changePercent) {
            this.thisWeek = thisWeek;
            this.lastWeek = lastWeek;
            this.changePercent = changePercent;
        }
    }

    public static class DailyComparison {
        public final double todayExpense;
        public final double lastMonthExpense;
        public final double changePercent;
        public final LocalDate today;
        public final LocalDate lastMonthDate;

        public DailyComparison(double todayExpense, double lastMonthExpense, double changePercent,
                               LocalDate today, LocalDate lastMonthDate) {
            this.todayExpense = todayExpense;
            this.lastMonthExpense = lastMonthExpense;
            this.changePercent = changePercent;
            this.today = today;
            this.lastMonthDate = lastMonthDate;
        }
    }

    public static class CategoryComparison {
        public final String categoryName;
        public final double thisWeekAmount;
        public final double lastWeekAmount;
        public final double changePercent;

        public CategoryComparison(String categoryName, double thisWeekAmount,
                                  double lastWeekAmount, double changePercent) {
            this.categoryName = categoryName;
            this.thisWeekAmount = thisWeekAmount;
            this.lastWeekAmount = lastWeekAmount;
            this.changePercent = changePercent;
        }
    }

    public static class Insight {
        private final String type;
        private final String title;
        private final String message;
        private final int priority;

        public Insight(String type, String title, String message, int priority) {
            this.type = type;
            this.title = title;
            this.message = message;
            this.priority = priority;
        }

        public String getType() { return type; }
        public String getTitle() { return title; }
        public String getMessage() { return message; }
        public int getPriority() { return priority; }

        public String getIcon() {
            return switch (type) {
                case "success" -> "✅";
                case "info" -> "ℹ";
                case "warning" -> "⚠";
                case "danger" -> "🚨";
                default -> "📌";
            };
        }
    }
}