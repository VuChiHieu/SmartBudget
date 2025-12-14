package com.smartbudget.util;

import java.time.*;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import java.util.Locale;

/**
 * Utility class cho xử lý ngày tháng
 */
public class DateUtil {
    // Múi giờ Việt Nam
    public static final ZoneId VN_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    public static final ZoneOffset VN_OFFSET = ZoneOffset.ofHours(7);

    // Các formatter thường dùng
    public static final DateTimeFormatter DD_MM_YYYY = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    public static final DateTimeFormatter MM_DD_YYYY = DateTimeFormatter.ofPattern("MM/dd/yyyy");
    public static final DateTimeFormatter YYYY_MM_DD = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    public static final DateTimeFormatter DD_MM_YYYY_HH_MM = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    public static final DateTimeFormatter DD_MM_YYYY_HH_MM_SS = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");

    /**
     * Chuyển LocalDate sang String theo định dạng
     * @param date LocalDate
     * @param pattern Pattern (DD/MM/YYYY, etc.)
     * @return String hoặc null nếu date null
     */
    public static String formatDate(LocalDate date, String pattern) {
        if (date == null) return null;
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern(pattern);
        return date.format(formatter);
    }

    /**
     * Chuyển LocalDate sang String (DD/MM/YYYY mặc định)
     */
    public static String formatDate(LocalDate date) {
        return formatDate(date, "dd/MM/yyyy");
    }

    /**
     * Chuyển LocalDateTime sang String
     */
    public static String formatDateTime(LocalDateTime dateTime, String pattern) {
        if (dateTime == null) return null;
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern(pattern);
        return dateTime.format(formatter);
    }

    /**
     * Chuyển LocalDateTime sang String (DD/MM/YYYY HH:mm mặc định)
     */
    public static String formatDateTime(LocalDateTime dateTime) {
        return formatDateTime(dateTime, "dd/MM/yyyy HH:mm");
    }

    /**
     * Parse String sang LocalDate
     * @param dateString String ngày
     * @param pattern Pattern
     * @return LocalDate hoặc null nếu parse lỗi
     */
    public static LocalDate parseDate(String dateString, String pattern) {
        if (dateString == null || dateString.trim().isEmpty()) return null;
        try {
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern(pattern);
            return LocalDate.parse(dateString, formatter);
        } catch (DateTimeParseException e) {
            System.err.println("Error parsing date: " + dateString + " with pattern: " + pattern);
            return null;
        }
    }

    /**
     * Parse String sang LocalDate (DD/MM/YYYY mặc định)
     */
    public static LocalDate parseDate(String dateString) {
        return parseDate(dateString, "dd/MM/yyyy");
    }

    /**
     * Parse String sang LocalDateTime
     */
    public static LocalDateTime parseDateTime(String dateTimeString, String pattern) {
        if (dateTimeString == null || dateTimeString.trim().isEmpty()) return null;
        try {
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern(pattern);
            return LocalDateTime.parse(dateTimeString, formatter);
        } catch (DateTimeParseException e) {
            System.err.println("Error parsing datetime: " + dateTimeString);
            return null;
        }
    }

    /**
     * Lấy ngày đầu tháng
     */
    public static LocalDate getFirstDayOfMonth(LocalDate date) {
        return date.with(TemporalAdjusters.firstDayOfMonth());
    }

    /**
     * Lấy ngày cuối tháng
     */
    public static LocalDate getLastDayOfMonth(LocalDate date) {
        return date.with(TemporalAdjusters.lastDayOfMonth());
    }

    /**
     * Lấy ngày đầu tuần (Thứ 2)
     */
    public static LocalDate getFirstDayOfWeek(LocalDate date) {
        return date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
    }

    /**
     * Lấy ngày cuối tuần (Chủ nhật)
     */
    public static LocalDate getLastDayOfWeek(LocalDate date) {
        return date.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY));
    }

    /**
     * Lấy ngày đầu quý
     */
    public static LocalDate getFirstDayOfQuarter(LocalDate date) {
        int month = date.getMonthValue();
        int quarterStartMonth = ((month - 1) / 3) * 3 + 1;
        return LocalDate.of(date.getYear(), quarterStartMonth, 1);
    }

    /**
     * Lấy ngày cuối quý
     */
    public static LocalDate getLastDayOfQuarter(LocalDate date) {
        LocalDate firstDay = getFirstDayOfQuarter(date);
        return firstDay.plusMonths(3).minusDays(1);
    }

    /**
     * Lấy ngày đầu năm
     */
    public static LocalDate getFirstDayOfYear(LocalDate date) {
        return LocalDate.of(date.getYear(), 1, 1);
    }

    /**
     * Lấy ngày cuối năm
     */
    public static LocalDate getLastDayOfYear(LocalDate date) {
        return LocalDate.of(date.getYear(), 12, 31);
    }

    /**
     * Tính số ngày giữa 2 ngày
     */
    public static long daysBetween(LocalDate start, LocalDate end) {
        return ChronoUnit.DAYS.between(start, end);
    }

    /**
     * Tính số tháng giữa 2 ngày
     */
    public static long monthsBetween(LocalDate start, LocalDate end) {
        return ChronoUnit.MONTHS.between(start, end);
    }

    /**
     * Kiểm tra ngày có hợp lệ không
     */
    public static boolean isValidDate(String dateString, String pattern) {
        return parseDate(dateString, pattern) != null;
    }

    /**
     * Lấy tên tháng tiếng Việt
     */
    public static String getMonthNameVi(int month) {
        return switch (month) {
            case 1 -> "Tháng Một";
            case 2 -> "Tháng Hai";
            case 3 -> "Tháng Ba";
            case 4 -> "Tháng Tư";
            case 5 -> "Tháng Năm";
            case 6 -> "Tháng Sáu";
            case 7 -> "Tháng Bảy";
            case 8 -> "Tháng Tám";
            case 9 -> "Tháng Chín";
            case 10 -> "Tháng Mười";
            case 11 -> "Tháng Mười Một";
            case 12 -> "Tháng Mười Hai";
            default -> "Không xác định";
        };
    }

    /**
     * Lấy tên ngày trong tuần tiếng Việt
     */
    public static String getDayNameVi(DayOfWeek day) {
        return switch (day) {
            case MONDAY -> "Thứ Hai";
            case TUESDAY -> "Thứ Ba";
            case WEDNESDAY -> "Thứ Tư";
            case THURSDAY -> "Thứ Năm";
            case FRIDAY -> "Thứ Sáu";
            case SATURDAY -> "Thứ Bảy";
            case SUNDAY -> "Chủ Nhật";
        };
    }

    /**
     * Format ngày theo kiểu tương đối (hôm nay, hôm qua, etc.)
     */
    public static String formatRelativeDate(LocalDate date) {
        LocalDate today = LocalDate.now();
        long daysDiff = daysBetween(date, today);

        if (daysDiff == 0) return "Hôm nay";
        if (daysDiff == 1) return "Hôm qua";
        if (daysDiff == -1) return "Ngày mai";
        if (daysDiff > 0 && daysDiff <= 7) return daysDiff + " ngày trước";
        if (daysDiff < 0 && daysDiff >= -7) return Math.abs(daysDiff) + " ngày nữa";

        return formatDate(date);
    }

    /**
     * Format datetime theo kiểu tương đối
     */
    public static String formatRelativeDateTime(LocalDateTime dateTime) {
        LocalDateTime now = LocalDateTime.now();
        long minutesDiff = ChronoUnit.MINUTES.between(dateTime, now);

        if (minutesDiff < 1) return "Vừa xong";
        if (minutesDiff < 60) return minutesDiff + " phút trước";

        long hoursDiff = ChronoUnit.HOURS.between(dateTime, now);
        if (hoursDiff < 24) return hoursDiff + " giờ trước";

        long daysDiff = ChronoUnit.DAYS.between(dateTime, now);
        if (daysDiff == 1) return "Hôm qua lúc " + dateTime.format(DateTimeFormatter.ofPattern("HH:mm"));
        if (daysDiff < 7) return daysDiff + " ngày trước";

        return formatDateTime(dateTime);
    }

    /**
     * Tính next occurrence cho recurring transaction
     * @param lastDate Ngày gần nhất
     * @param frequency Tần suất (daily, weekly, monthly, yearly)
     * @return Ngày tiếp theo
     */
    public static LocalDate calculateNextOccurrence(LocalDate lastDate, String frequency) {
        return switch (frequency.toLowerCase()) {
            case "daily" -> lastDate.plusDays(1);
            case "weekly" -> lastDate.plusWeeks(1);
            case "monthly" -> lastDate.plusMonths(1);
            case "yearly" -> lastDate.plusYears(1);
            default -> lastDate.plusDays(1);
        };
    }

    /**
     * Tính end date cho budget dựa trên period
     * @param startDate Ngày bắt đầu
     * @param period weekly, monthly, quarterly, yearly
     * @return Ngày kết thúc
     */
    public static LocalDate calculateBudgetEndDate(LocalDate startDate, String period) {
        return switch (period.toLowerCase()) {
            case "weekly" -> startDate.plusWeeks(1).minusDays(1);
            case "monthly" -> startDate.plusMonths(1).minusDays(1);
            case "quarterly" -> startDate.plusMonths(3).minusDays(1);
            case "yearly" -> startDate.plusYears(1).minusDays(1);
            default -> startDate.plusMonths(1).minusDays(1);
        };
    }

    /**
     * Chuyển SQL Timestamp string sang LocalDateTime
     * ✅ Tự động convert sang múi giờ Việt Nam (UTC+7)
     */
    public static LocalDateTime fromSQLTimestamp(String timestamp) {
        if (timestamp == null || timestamp.trim().isEmpty()) {
            return null;
        }

        try {
            timestamp = timestamp.trim();

            LocalDateTime utcDateTime = null;

            // Format 1: ISO-8601 với T
            if (timestamp.contains("T")) {
                if (timestamp.contains(".")) {
                    int dotIndex = timestamp.indexOf(".");
                    String beforeDot = timestamp.substring(0, dotIndex);
                    String afterDot = timestamp.substring(dotIndex + 1);

                    if (afterDot.length() > 6) {
                        afterDot = afterDot.substring(0, 6);
                    }

                    timestamp = beforeDot + "." + afterDot;
                }

                utcDateTime = LocalDateTime.parse(timestamp, DateTimeFormatter.ISO_LOCAL_DATE_TIME);
            }
            // Format 2: SQL với milliseconds
            else if (timestamp.contains(".")) {
                int dotIndex = timestamp.indexOf(".");
                String beforeDot = timestamp.substring(0, dotIndex);
                String afterDot = timestamp.substring(dotIndex + 1);

                if (afterDot.length() > 3) {
                    afterDot = afterDot.substring(0, 3);
                }

                timestamp = beforeDot + "." + afterDot;

                utcDateTime = LocalDateTime.parse(timestamp,
                        DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS"));
            }
            // Format 3: SQL standard
            else {
                utcDateTime = LocalDateTime.parse(timestamp,
                        DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
            }

            // ✅ Convert UTC → VN timezone (+7 hours)
            if (utcDateTime != null) {
                return utcDateTime.plusHours(7);
            }

            return null;

        } catch (DateTimeParseException e) {
            System.err.println("❌ Error parsing SQL timestamp: " + timestamp);
            System.err.println("   Error: " + e.getMessage());
            return null;
        }
    }

    /**
     * Chuyển LocalDateTime sang SQL Timestamp string
     */
    public static String toSQLTimestamp(LocalDateTime dateTime) {
        if (dateTime == null) return null;
        // Convert VN → UTC (-7 hours) trước khi lưu
        LocalDateTime utcDateTime = dateTime.minusHours(7);
        return utcDateTime.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
    }

    /**
     * Chuyển LocalDate sang SQL Date string
     */
    public static String toSQLDate(LocalDate date) {
        if (date == null) return null;
        return date.format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
    }
}