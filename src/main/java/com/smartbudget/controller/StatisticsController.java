package com.smartbudget.controller;

import com.smartbudget.service.StatisticsService;
import com.smartbudget.service.StatisticsService.*;
import com.smartbudget.util.ValidationUtil;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Group;
import javafx.scene.chart.*;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.Node;
import javafx.stage.Stage;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * Controller with improved UI - Beautiful card-based insights and analysis
 */
public class StatisticsController {

    // ========== TAB 1: MONTHLY STATISTICS ==========
    @FXML private LineChart<String, Number> trendLineChart;
    @FXML private CategoryAxis trendXAxis;
    @FXML private NumberAxis trendYAxis;

    @FXML private PieChart categoryPieChart;
    @FXML private Label categoryInfoLabel;

    @FXML private BarChart<String, Number> comparisonBarChart;
    @FXML private CategoryAxis comparisonXAxis;
    @FXML private NumberAxis comparisonYAxis;

    @FXML private Label currentMonthIncomeLabel;
    @FXML private Label currentMonthExpenseLabel;
    @FXML private Label currentMonthBalanceLabel;
    @FXML private Label previousMonthIncomeLabel;
    @FXML private Label previousMonthExpenseLabel;
    @FXML private Label previousMonthBalanceLabel;
    @FXML private Label monthChangePercentLabel;
    @FXML private ComboBox<String> periodComboBox;

    // ========== TAB 2: WEEKLY ANALYSIS ==========
    @FXML private BarChart<String, Number> weeklyBarChart;
    @FXML private CategoryAxis weeklyXAxis;
    @FXML private NumberAxis weeklyYAxis;
    @FXML private Label thisWeekTotalLabel;
    @FXML private Label lastWeekTotalLabel;
    @FXML private Label weekChangePercentLabel;
    @FXML private Label avgDailyLabel;
    @FXML private VBox weeklyAnalysisContainer;

    // ========== TAB 3: SMART INSIGHTS ==========
    @FXML private VBox insightsContainer;

    // ========== COMMON ==========
    @FXML private TabPane mainTabPane;
    @FXML private Button refreshButton;
    @FXML private Button closeButton;

    private final StatisticsService statisticsService;

    public StatisticsController() {
        this.statisticsService = new StatisticsService();
    }

    @FXML
    public void initialize() {
        System.out.println("=== STATISTICS CONTROLLER INITIALIZED ===");
        setupUI();
        setupFilters();
        loadAllData();
        System.out.println("✅ Controller initialized successfully");
    }

    /**
     * Setup UI components
     */
    private void setupUI() {
        setupAxisFormatter(trendYAxis);
        setupAxisFormatter(comparisonYAxis);
        setupAxisFormatter(weeklyYAxis);

        // Setup trend chart axis
        if (trendXAxis != null) {
            trendXAxis.setLabel("📅 Tháng");
            trendXAxis.setTickMarkVisible(true);
            trendXAxis.setTickLabelGap(5);
            trendXAxis.setStyle("-fx-font-weight: bold; -fx-font-size: 12px;");
        }
        if (trendYAxis != null) {
            trendYAxis.setLabel("💰 Số tiền (₫)");
            trendYAxis.setTickMarkVisible(true);
            trendYAxis.setMinorTickVisible(true);
            trendYAxis.setTickLabelGap(5);
            trendYAxis.setStyle("-fx-font-weight: bold; -fx-font-size: 12px;");
        }

        // Enable grid lines for trend chart
        if (trendLineChart != null) {
            trendLineChart.setVerticalGridLinesVisible(true);
            trendLineChart.setHorizontalGridLinesVisible(true);
            trendLineChart.setAlternativeRowFillVisible(false);
            trendLineChart.setAlternativeColumnFillVisible(false);
        }

        // Setup comparison chart axis
        if (comparisonXAxis != null) {
            comparisonXAxis.setLabel("Loại");
            comparisonXAxis.setTickMarkVisible(true);
        }
        if (comparisonYAxis != null) {
            comparisonYAxis.setLabel("Số tiền (₫)");
            comparisonYAxis.setTickMarkVisible(true);
            comparisonYAxis.setMinorTickVisible(true);
        }

        // Setup weekly chart axis
        if (weeklyXAxis != null) {
            weeklyXAxis.setLabel("📅 Ngày trong tuần");
            weeklyXAxis.setCategories(FXCollections.observableArrayList(
                    "T2", "T3", "T4", "T5", "T6", "T7", "CN"
            ));
            weeklyXAxis.setTickMarkVisible(true);
            weeklyXAxis.setTickLabelGap(5);
            weeklyXAxis.setStyle("-fx-font-weight: bold; -fx-font-size: 12px;");
        }
        if (weeklyYAxis != null) {
            weeklyYAxis.setLabel("💰 Số tiền (₫)");
            weeklyYAxis.setTickMarkVisible(true);
            weeklyYAxis.setMinorTickVisible(true);
            weeklyYAxis.setTickLabelGap(5);
            weeklyYAxis.setStyle("-fx-font-weight: bold; -fx-font-size: 12px;");
        }

        // Enable grid lines for weekly chart
        if (weeklyBarChart != null) {
            weeklyBarChart.setVerticalGridLinesVisible(true);
            weeklyBarChart.setHorizontalGridLinesVisible(true);
            weeklyBarChart.setAlternativeRowFillVisible(false);
            weeklyBarChart.setAlternativeColumnFillVisible(false);
        }
    }

    private void setupAxisFormatter(NumberAxis axis) {
        if (axis == null) return;

        axis.setTickLabelFormatter(new javafx.util.StringConverter<Number>() {
            @Override
            public String toString(Number number) {
                if (number == null) return "";
                double value = number.doubleValue();
                if (value >= 1_000_000) {
                    return String.format("%.1ftr", value / 1_000_000);
                } else if (value >= 1_000) {
                    return String.format("%.0fk", value / 1_000);
                } else if (value > 0) {
                    return String.format("%.0f", value);
                }
                return "0";
            }

            @Override
            public Number fromString(String string) {
                return null;
            }
        });

        axis.setAutoRanging(true);
        axis.setForceZeroInRange(true);
        axis.setMinorTickVisible(true);
        axis.setTickMarkVisible(true);
        axis.setMinorTickCount(4);
        axis.setTickLabelGap(5);
    }

    private void setupFilters() {
        periodComboBox.getItems().addAll(
                "6 tháng gần nhất",
                "12 tháng gần nhất",
                "Quý này",
                "Năm nay"
        );
        periodComboBox.setValue("6 tháng gần nhất");
        periodComboBox.setOnAction(e -> loadMonthlyStatistics());
    }

    private void loadAllData() {
        loadMonthlyStatistics();
        loadWeeklyAnalysis();
        loadSmartInsights();
    }

    // ==========================================
    // TAB 1: MONTHLY STATISTICS
    // ==========================================

    private void loadMonthlyStatistics() {
        loadMonthlySummaryCards();
        loadTrendChart();
        loadCategoryPieChart();
        loadComparisonChart();
    }

    private void loadMonthlySummaryCards() {
        MonthlyComparison comparison = statisticsService.getMonthlyComparison();

        MonthlyStats thisMonth = comparison.thisMonth;
        MonthlyStats lastMonth = comparison.lastMonth;

        currentMonthIncomeLabel.setText(ValidationUtil.formatAmount(thisMonth.income) + " ₫");
        currentMonthExpenseLabel.setText(ValidationUtil.formatAmount(thisMonth.expense) + " ₫");
        currentMonthBalanceLabel.setText(ValidationUtil.formatAmount(thisMonth.balance) + " ₫");

        previousMonthIncomeLabel.setText(ValidationUtil.formatAmount(lastMonth.income) + " ₫");
        previousMonthExpenseLabel.setText(ValidationUtil.formatAmount(lastMonth.expense) + " ₫");
        previousMonthBalanceLabel.setText(ValidationUtil.formatAmount(lastMonth.balance) + " ₫");

        double changePercent = comparison.changePercent;
        updateChangeLabel(monthChangePercentLabel, changePercent, "so với tháng trước");

        if (thisMonth.balance >= 0) {
            currentMonthBalanceLabel.setStyle("-fx-text-fill: #10B981; -fx-font-weight: bold;");
        } else {
            currentMonthBalanceLabel.setStyle("-fx-text-fill: #EF4444; -fx-font-weight: bold;");
        }
    }

    private void loadTrendChart() {
        System.out.println("🔍 Loading Trend Chart...");
        trendLineChart.getData().clear();

        int monthsToShow = periodComboBox.getValue().contains("12") ? 12 : 6;
        Map<String, MonthlyStats> trendData = statisticsService.getTrendData(monthsToShow);

        System.out.println("📊 Trend data received: " + trendData.size() + " months");

        XYChart.Series<String, Number> incomeSeries = new XYChart.Series<>();
        incomeSeries.setName("💰 Thu nhập");
        XYChart.Series<String, Number> expenseSeries = new XYChart.Series<>();
        expenseSeries.setName("💸 Chi tiêu");

        double maxValue = 0;

        for (Map.Entry<String, MonthlyStats> entry : trendData.entrySet()) {
            String monthLabel = entry.getKey();
            MonthlyStats stats = entry.getValue();

            System.out.println(String.format("  📅 Month: '%s' | Income: %,.0f | Expense: %,.0f",
                    monthLabel, stats.income, stats.expense));

            incomeSeries.getData().add(new XYChart.Data<>(monthLabel, stats.income));
            expenseSeries.getData().add(new XYChart.Data<>(monthLabel, stats.expense));

            maxValue = Math.max(maxValue, Math.max(stats.income, stats.expense));
        }

        // Set Y-axis bounds
        if (maxValue > 0) {
            double upperBound = maxValue * 1.25;
            trendYAxis.setAutoRanging(false);
            trendYAxis.setLowerBound(0);
            trendYAxis.setUpperBound(upperBound);
            trendYAxis.setTickUnit(upperBound / 8);
        } else {
            trendYAxis.setAutoRanging(true);
        }

        // Add data to chart
        trendLineChart.getData().addAll(incomeSeries, expenseSeries);

        System.out.println("✅ Chart data added");

        // Apply styling after render
        javafx.animation.PauseTransition pause = new javafx.animation.PauseTransition(javafx.util.Duration.millis(150));
        pause.setOnFinished(e -> {
            // Style chart grid and background
            styleChartGrid(trendLineChart);

            // Style axis labels (color only)
            styleAxisLabels(trendXAxis);
            styleAxisLabels(trendYAxis);

            // Style axis title labels (📅 Tháng, 💰 Số tiền)
            trendLineChart.lookupAll(".axis-label").forEach(node -> {
                node.setStyle("-fx-font-weight: bold; -fx-font-size: 13px; -fx-text-fill: #1F2937;");
            });

            // Style series lines and points
            styleSeries(trendLineChart, 0, "#10B981"); // Income = Green
            styleSeries(trendLineChart, 1, "#EF4444");  // Expense = Red

            // Style legend
            styleLegend(trendLineChart);

            // Add value labels and tooltips
            addLineChartLabelsAndTooltips(incomeSeries, "Thu nhập", "#10B981");
            addLineChartLabelsAndTooltips(expenseSeries, "Chi tiêu", "#EF4444");

            System.out.println("✅ Styling applied");
        });
        pause.play();
    }

    // ==========================================
    // HELPER METHODS - Style Chart Components
    // ==========================================

    /**
     * Style chart grid lines and background
     */
    private void styleChartGrid(Chart chart) {
        Node vGrid = chart.lookup(".chart-vertical-grid-lines");
        if (vGrid != null) {
            vGrid.setStyle("-fx-stroke: #D1D5DB; -fx-stroke-width: 1;");
        }

        Node hGrid = chart.lookup(".chart-horizontal-grid-lines");
        if (hGrid != null) {
            hGrid.setStyle("-fx-stroke: #D1D5DB; -fx-stroke-width: 1;");
        }

        Node plotBg = chart.lookup(".chart-plot-background");
        if (plotBg != null) {
            plotBg.setStyle("-fx-background-color: #FAFBFC;");
        }
    }

    /**
     * Style axis tick labels (custom color)
     */
    private void styleAxisLabels(Axis<?> axis) {
        if (axis == null) return;

        axis.getChildrenUnmodifiable().forEach(node -> {
            if (node instanceof javafx.scene.text.Text) {
                javafx.scene.text.Text text = (javafx.scene.text.Text) node;
                text.setFill(javafx.scene.paint.Color.web("#1F2937"));
                text.setFont(javafx.scene.text.Font.font("System", 12));
            }
        });

        System.out.println("✅ Styled " + axis.getLabel());
    }

    /**
     * Style series line and data points
     */
    private void styleSeries(XYChart<String, Number> chart, int seriesIndex, String color) {
        if (seriesIndex >= chart.getData().size()) return;

        XYChart.Series<String, Number> series = chart.getData().get(seriesIndex);

        // Style line
        Node line = series.getNode().lookup(".chart-series-line");
        if (line != null) {
            line.setStyle("-fx-stroke: " + color + "; -fx-stroke-width: 3px;");
        }

        // Style data points
        for (XYChart.Data<String, Number> data : series.getData()) {
            if (data.getNode() != null) {
                data.getNode().setStyle(
                        "-fx-background-color: " + color + ", white; " +
                                "-fx-background-insets: 0, 2; " +
                                "-fx-background-radius: 8px; " +
                                "-fx-padding: 6px;"
                );
            }
        }
    }

    /**
     * Style chart legend
     */
    private void styleLegend(Chart chart) {
        // Style legend container
        Node legend = chart.lookup(".chart-legend");
        if (legend != null) {
            legend.setStyle(
                    "-fx-background-color: rgba(255,255,255,0.95); " +
                            "-fx-background-radius: 8; " +
                            "-fx-padding: 10 15; " +
                            "-fx-border-color: #E5E7EB; " +
                            "-fx-border-width: 1; " +
                            "-fx-border-radius: 8; " +
                            "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.1), 5, 0, 0, 2);"
            );
        }

        // Style legend items
        chart.lookupAll(".chart-legend-item").forEach(node -> {
            if (node instanceof Label) {
                Label legendLabel = (Label) node;
                legendLabel.setStyle(
                        "-fx-font-size: 13px; " +
                                "-fx-font-weight: 600; " +
                                "-fx-text-fill: #1F2937; " +
                                "-fx-padding: 2 5;"
                );

                Node symbol = legendLabel.getGraphic();
                if (symbol != null) {
                    String legendColor;
                    if (legendLabel.getText().contains("Thu nhập")) {
                        legendColor = "#10B981";
                    } else if (legendLabel.getText().contains("Chi tiêu")) {
                        legendColor = "#EF4444";
                    } else {
                        legendColor = "#6B7280";
                    }

                    // Line-style legend symbol
                    symbol.setStyle(
                            "-fx-background-color: " + legendColor + "; " +
                                    "-fx-min-width: 30; -fx-min-height: 3; " +
                                    "-fx-pref-width: 30; -fx-pref-height: 3; " +
                                    "-fx-max-width: 30; -fx-max-height: 3; " +
                                    "-fx-background-radius: 1.5;"
                    );
                }
            }
        });
    }

    /**
     * Style bar series with color
     */
    private void styleBarSeries(BarChart<String, Number> chart, int seriesIndex, String color) {
        if (seriesIndex >= chart.getData().size()) return;

        XYChart.Series<String, Number> series = chart.getData().get(seriesIndex);
        for (XYChart.Data<String, Number> data : series.getData()) {
            if (data.getNode() != null) {
                data.getNode().setStyle("-fx-bar-fill: " + color + ";");
            }
        }
    }

    /**
     * Style legend for bar charts (rectangle symbols)
     */
    private void styleLegendBar(Chart chart) {
        // Style legend container
        Node legend = chart.lookup(".chart-legend");
        if (legend != null) {
            legend.setStyle(
                    "-fx-background-color: rgba(255,255,255,0.95); " +
                            "-fx-background-radius: 8; " +
                            "-fx-padding: 10 15; " +
                            "-fx-border-color: #E5E7EB; " +
                            "-fx-border-width: 1; " +
                            "-fx-border-radius: 8; " +
                            "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.1), 5, 0, 0, 2);"
            );
        }

        // Style legend items
        chart.lookupAll(".chart-legend-item").forEach(node -> {
            if (node instanceof Label) {
                Label legendLabel = (Label) node;
                legendLabel.setStyle(
                        "-fx-font-size: 13px; " +
                                "-fx-font-weight: 600; " +
                                "-fx-text-fill: #1F2937; " +
                                "-fx-padding: 2 5;"
                );

                Node symbol = legendLabel.getGraphic();
                if (symbol != null) {
                    String color = getColorForLegendText(legendLabel.getText());
                    symbol.setStyle(
                            "-fx-background-color: " + color + "; " +
                                    "-fx-background-radius: 3; " +
                                    "-fx-min-width: 20; -fx-min-height: 12; " +
                                    "-fx-pref-width: 20; -fx-pref-height: 12;"
                    );
                }
            }
        });
    }

    /**
     * Get color based on legend text
     */
    private String getColorForLegendText(String text) {
        if (text.contains("Thu nhập")) return "#10B981";
        if (text.contains("Chi tiêu")) return "#EF4444";
        if (text.contains("Tuần này")) return "#3B82F6";
        if (text.contains("Tuần trước")) return "#F59E0B";
        return "#6B7280";
    }

    private void addLineChartLabelsAndTooltips(XYChart.Series<String, Number> series, String seriesName, String color) {
        for (XYChart.Data<String, Number> data : series.getData()) {
            if (data.getNode() != null) {
                String month = data.getXValue();
                double value = data.getYValue().doubleValue();

                // Create label for value
                Label valueLabel = new Label(ValidationUtil.formatAmount(value));
                valueLabel.setStyle(String.format(
                        "-fx-font-size: 10px; -fx-font-weight: bold; -fx-text-fill: %s; " +
                                "-fx-background-color: white; -fx-padding: 2 4; -fx-background-radius: 3; " +
                                "-fx-border-color: %s; -fx-border-width: 1; -fx-border-radius: 3;",
                        color, color
                ));

                // Position label above the point
                data.getNode().parentProperty().addListener((obs, oldParent, newParent) -> {
                    if (newParent != null) {
                        Group parent = (Group) newParent;
                        parent.getChildren().add(valueLabel);

                        data.getNode().boundsInParentProperty().addListener((obs2, oldBounds, newBounds) -> {
                            valueLabel.setLayoutX(newBounds.getMinX() - valueLabel.getWidth() / 2 + 5);
                            valueLabel.setLayoutY(newBounds.getMinY() - 20);
                        });
                    }
                });

                // Tooltip
                String tooltipText = String.format("%s - %s:\n%s ₫",
                        month, seriesName, ValidationUtil.formatAmount(value));

                Tooltip tooltip = new Tooltip(tooltipText);
                tooltip.setStyle("-fx-font-size: 13px; -fx-background-color: #1F2937; " +
                        "-fx-text-fill: white; -fx-padding: 8px;");
                Tooltip.install(data.getNode(), tooltip);

                data.getNode().setOnMouseEntered(e -> data.getNode().setStyle("-fx-cursor: hand; -fx-scale-x: 1.3; -fx-scale-y: 1.3;"));
                data.getNode().setOnMouseExited(e -> data.getNode().setStyle("-fx-scale-x: 1; -fx-scale-y: 1;"));
            }
        }
    }

    private void loadCategoryPieChart() {
        categoryPieChart.getData().clear();

        // Hide legend to remove colored dots
        categoryPieChart.setLegendVisible(false);

        MonthlyStats thisMonth = statisticsService.getMonthlyStats(LocalDate.now());
        Map<String, Double> categoryTotals = statisticsService.getCategoryExpenses(
                thisMonth.startDate, thisMonth.endDate
        );

        String monthName = thisMonth.startDate.format(DateTimeFormatter.ofPattern("MMMM yyyy"));
        categoryInfoLabel.setText("📅 " + monthName);

        if (categoryTotals.isEmpty()) {
            categoryPieChart.setTitle("Chưa có dữ liệu chi tiêu tháng này");
            return;
        }

        List<Map.Entry<String, Double>> sortedEntries = categoryTotals.entrySet()
                .stream()
                .sorted(Map.Entry.<String, Double>comparingByValue().reversed())
                .toList();

        double othersTotal = 0;
        int count = 0;
        double totalExpense = categoryTotals.values().stream().mapToDouble(Double::doubleValue).sum();

        for (Map.Entry<String, Double> entry : sortedEntries) {
            if (count < 8) {
                double percent = (entry.getValue() / totalExpense) * 100;
                PieChart.Data slice = new PieChart.Data(
                        String.format("%s (%.1f%%)", entry.getKey(), percent),
                        entry.getValue()
                );
                categoryPieChart.getData().add(slice);
                count++;
            } else {
                othersTotal += entry.getValue();
            }
        }

        if (othersTotal > 0) {
            double percent = (othersTotal / totalExpense) * 100;
            categoryPieChart.getData().add(new PieChart.Data(
                    String.format("Khác (%.1f%%)", percent),
                    othersTotal
            ));
        }

        categoryPieChart.setTitle(String.format("Tổng: %s ₫", ValidationUtil.formatAmount(totalExpense)));
    }

    private void loadComparisonChart() {
        comparisonBarChart.getData().clear();

        MonthlyComparison comparison = statisticsService.getMonthlyComparison();

        // Tên tháng đầy đủ cho label
        String thisMonthFullName = "Tháng " + comparison.thisMonth.startDate.format(DateTimeFormatter.ofPattern("MM/yyyy"));
        String lastMonthFullName = "Tháng " + comparison.lastMonth.startDate.format(DateTimeFormatter.ofPattern("MM/yyyy"));

        // ✅ Tạo 2 series: Thu nhập và Chi tiêu
        XYChart.Series<String, Number> incomeSeries = new XYChart.Series<>();
        incomeSeries.setName("💰 Thu nhập");

        XYChart.Series<String, Number> expenseSeries = new XYChart.Series<>();
        expenseSeries.setName("💸 Chi tiêu");

        // Tháng này
        incomeSeries.getData().add(new XYChart.Data<>(thisMonthFullName, comparison.thisMonth.income));
        expenseSeries.getData().add(new XYChart.Data<>(thisMonthFullName, comparison.thisMonth.expense));

        // Tháng trước
        incomeSeries.getData().add(new XYChart.Data<>(lastMonthFullName, comparison.lastMonth.income));
        expenseSeries.getData().add(new XYChart.Data<>(lastMonthFullName, comparison.lastMonth.expense));

        // Set Y-axis bounds
        double maxValue = Math.max(
                Math.max(comparison.thisMonth.income, comparison.thisMonth.expense),
                Math.max(comparison.lastMonth.income, comparison.lastMonth.expense)
        );

        if (maxValue > 0) {
            comparisonYAxis.setAutoRanging(false);
            comparisonYAxis.setLowerBound(0);
            comparisonYAxis.setUpperBound(maxValue * 1.2);
            comparisonYAxis.setTickUnit(maxValue / 8);
        }

        // Add data to chart
        comparisonBarChart.getData().addAll(incomeSeries, expenseSeries);

        // Apply styling after render
        javafx.animation.PauseTransition pause = new javafx.animation.PauseTransition(javafx.util.Duration.millis(150));
        pause.setOnFinished(e -> {
            // Style chart grid and background
            styleChartGrid(comparisonBarChart);

            // Style axis labels
            styleAxisLabels(comparisonXAxis);
            styleAxisLabels(comparisonYAxis);

            // Style axis title labels
            comparisonBarChart.lookupAll(".axis-label").forEach(node -> {
                node.setStyle("-fx-font-weight: bold; -fx-font-size: 13px; -fx-text-fill: #1F2937;");
            });

            // ✅ Style bars: Thu = Green #10B981, Chi = Red #EF4444
            styleBarSeries(comparisonBarChart, 0, "#10B981"); // Income
            styleBarSeries(comparisonBarChart, 1, "#EF4444");  // Expense

            // Style legend
            styleLegendBar(comparisonBarChart);

            // ✅ Add value labels on top of bars
            addComparisonBarLabelsHorizontal(incomeSeries);
            addComparisonBarLabelsHorizontal(expenseSeries);

            // ✅ Add total labels for each month
            addMonthTotalLabels(comparison);
        });
        pause.play();
    }

    // ✅ Helper: Add value labels trên mỗi cột (nằm ngang)
    private void addComparisonBarLabelsHorizontal(XYChart.Series<String, Number> series) {
        for (XYChart.Data<String, Number> data : series.getData()) {
            if (data.getNode() != null && data.getYValue().doubleValue() > 0) {
                double value = data.getYValue().doubleValue();
                String labelText = ValidationUtil.formatAmount(value);

                Label label = new Label(labelText);
                label.setStyle("-fx-font-size: 10px; -fx-font-weight: bold; -fx-text-fill: #1F2937; " +
                        "-fx-background-color: rgba(255,255,255,0.95); -fx-padding: 3 8; " +
                        "-fx-background-radius: 4; -fx-border-color: #E5E7EB; -fx-border-width: 1; -fx-border-radius: 4;");

                StackPane bar = (StackPane) data.getNode();

                bar.boundsInParentProperty().addListener((obs, oldBounds, newBounds) -> {
                    label.setLayoutX(newBounds.getMinX() + (newBounds.getWidth() - label.getWidth()) / 2);
                    label.setLayoutY(newBounds.getMinY() - 22);
                });

                bar.parentProperty().addListener((obs, oldParent, newParent) -> {
                    if (newParent instanceof Group) {
                        ((Group) newParent).getChildren().add(label);
                    }
                });

                Tooltip tooltip = new Tooltip(data.getXValue() + ": " + ValidationUtil.formatAmount(value) + " ₫");
                tooltip.setStyle("-fx-font-size: 12px; -fx-background-color: #1F2937; -fx-text-fill: white; -fx-padding: 8px;");
                Tooltip.install(bar, tooltip);
            }
        }
    }

    // ✅ NEW: Add total labels phía trên cột (tổng thu + chi của mỗi tháng)
    // ✅ FIXED: Add total labels phía trên cột (tổng thu + chi của mỗi tháng)
    private void addMonthTotalLabels(MonthlyComparison comparison) {
        // Tính tổng cho mỗi tháng
        double thisMonthTotal = comparison.thisMonth.income + comparison.thisMonth.expense;
        double lastMonthTotal = comparison.lastMonth.income + comparison.lastMonth.expense;

        // Get chart plot area
        Node plotArea = comparisonBarChart.lookup(".chart-plot-background");
        if (plotArea == null) return;

        // ✅ FIX: Dùng Pane thay vì Group
        javafx.scene.Parent plotParent = plotArea.getParent();
        if (plotParent == null || !(plotParent instanceof javafx.scene.layout.Pane)) return;

        javafx.scene.layout.Pane pane = (javafx.scene.layout.Pane) plotParent;

        // Tháng này - label nằm ngang phía trên cụm cột đầu tiên
        Label thisMonthLabel = new Label("Tổng: " + ValidationUtil.formatAmount(thisMonthTotal) + " ₫");
        thisMonthLabel.setStyle(
                "-fx-font-size: 11px; -fx-font-weight: bold; -fx-text-fill: #3B82F6; " +
                        "-fx-background-color: rgba(59, 130, 246, 0.1); " +
                        "-fx-padding: 4 10; -fx-background-radius: 5; " +
                        "-fx-border-color: #3B82F6; -fx-border-width: 1.5; -fx-border-radius: 5;"
        );

        // Tháng trước - label nằm ngang phía trên cụm cột thứ hai
        Label lastMonthLabel = new Label("Tổng: " + ValidationUtil.formatAmount(lastMonthTotal) + " ₫");
        lastMonthLabel.setStyle(
                "-fx-font-size: 11px; -fx-font-weight: bold; -fx-text-fill: #8B5CF6; " +
                        "-fx-background-color: rgba(139, 92, 246, 0.1); " +
                        "-fx-padding: 4 10; -fx-background-radius: 5; " +
                        "-fx-border-color: #8B5CF6; -fx-border-width: 1.5; -fx-border-radius: 5;"
        );

        pane.getChildren().addAll(thisMonthLabel, lastMonthLabel);

        // Position labels (tính toán sau khi chart render xong)
        Platform.runLater(() -> {
            try {
                // Get bars positions
                if (comparisonBarChart.getData().size() < 2) return;

                XYChart.Series<String, Number> incomeSeries = comparisonBarChart.getData().get(0);
                XYChart.Series<String, Number> expenseSeries = comparisonBarChart.getData().get(1);

                if (incomeSeries.getData().size() >= 2 && expenseSeries.getData().size() >= 2) {
                    // Tháng này (cột đầu tiên) - tính center của 2 cột thu/chi
                    Node thisIncomeBar = incomeSeries.getData().get(0).getNode();
                    Node thisExpenseBar = expenseSeries.getData().get(0).getNode();

                    if (thisIncomeBar != null && thisExpenseBar != null) {
                        double thisIncomeX = thisIncomeBar.getBoundsInParent().getMinX();
                        double thisExpenseX = thisExpenseBar.getBoundsInParent().getMaxX();
                        double thisCenterX = (thisIncomeX + thisExpenseX) / 2 - thisMonthLabel.getWidth() / 2;
                        double thisY = Math.min(
                                thisIncomeBar.getBoundsInParent().getMinY(),
                                thisExpenseBar.getBoundsInParent().getMinY()
                        ) - 45;

                        thisMonthLabel.setLayoutX(thisCenterX);
                        thisMonthLabel.setLayoutY(thisY);
                    }

                    // Tháng trước (cột thứ hai)
                    Node lastIncomeBar = incomeSeries.getData().get(1).getNode();
                    Node lastExpenseBar = expenseSeries.getData().get(1).getNode();

                    if (lastIncomeBar != null && lastExpenseBar != null) {
                        double lastIncomeX = lastIncomeBar.getBoundsInParent().getMinX();
                        double lastExpenseX = lastExpenseBar.getBoundsInParent().getMaxX();
                        double lastCenterX = (lastIncomeX + lastExpenseX) / 2 - lastMonthLabel.getWidth() / 2;
                        double lastY = Math.min(
                                lastIncomeBar.getBoundsInParent().getMinY(),
                                lastExpenseBar.getBoundsInParent().getMinY()
                        ) - 45;

                        lastMonthLabel.setLayoutX(lastCenterX);
                        lastMonthLabel.setLayoutY(lastY);
                    }
                }
            } catch (Exception ex) {
                System.err.println("⚠️ Error positioning month total labels: " + ex.getMessage());
            }
        });
    }

    private void addHorizontalBarLabelsAbove(XYChart.Series<String, Number> series) {
        for (XYChart.Data<String, Number> data : series.getData()) {
            if (data.getNode() != null) {
                double value = data.getYValue().doubleValue();
                String labelText = ValidationUtil.formatAmount(value) + "₫";

                Label label = new Label(labelText);
                label.setStyle("-fx-font-size: 11px; -fx-font-weight: bold; -fx-text-fill: #1F2937; " +
                        "-fx-background-color: rgba(255,255,255,0.9); -fx-padding: 2 6; " +
                        "-fx-background-radius: 3; -fx-border-color: #E5E7EB; -fx-border-width: 1; -fx-border-radius: 3;");

                StackPane bar = (StackPane) data.getNode();

                // Position label above the bar
                bar.boundsInParentProperty().addListener((obs, oldBounds, newBounds) -> {
                    label.setLayoutX(newBounds.getMinX() + (newBounds.getWidth() - label.getWidth()) / 2);
                    label.setLayoutY(newBounds.getMinY() - 20);
                });

                // Add label to parent
                bar.parentProperty().addListener((obs, oldParent, newParent) -> {
                    if (newParent instanceof Group) {
                        ((Group) newParent).getChildren().add(label);
                    }
                });

                // Tooltip
                String tooltipText = String.format("%s:\n%s ₫", data.getXValue(), ValidationUtil.formatAmount(value));
                Tooltip tooltip = new Tooltip(tooltipText);
                tooltip.setStyle("-fx-font-size: 13px; -fx-background-color: #1F2937; " +
                        "-fx-text-fill: white; -fx-padding: 8px;");
                Tooltip.install(bar, tooltip);
            }
        }
    }

    // ==========================================
    // TAB 2: WEEKLY ANALYSIS
    // ==========================================

    private void loadWeeklyAnalysis() {
        WeeklyComparison comparison = statisticsService.getWeeklyComparison();

        updateWeeklySummary(comparison);
        updateWeeklyChart(comparison);
        updateWeeklyAnalysisCards(comparison);
    }

    private void updateWeeklySummary(WeeklyComparison comparison) {
        WeeklyStats thisWeek = comparison.thisWeek;
        WeeklyStats lastWeek = comparison.lastWeek;

        thisWeekTotalLabel.setText(ValidationUtil.formatAmount(thisWeek.total) + " ₫");
        lastWeekTotalLabel.setText(ValidationUtil.formatAmount(lastWeek.total) + " ₫");
        avgDailyLabel.setText(ValidationUtil.formatAmount(thisWeek.avgDaily) + " ₫");

        updateChangeLabel(weekChangePercentLabel, comparison.changePercent, null);
    }

    private void updateWeeklyChart(WeeklyComparison comparison) {
        System.out.println("🔍 Loading Weekly Chart...");
        weeklyBarChart.getData().clear();

        XYChart.Series<String, Number> thisWeekSeries = new XYChart.Series<>();
        thisWeekSeries.setName("Tuần này");
        XYChart.Series<String, Number> lastWeekSeries = new XYChart.Series<>();
        lastWeekSeries.setName("Tuần trước");

        String[] daysOrder = {"T2", "T3", "T4", "T5", "T6", "T7", "CN"};

        double maxValue = 0;
        for (String day : daysOrder) {
            double thisWeekValue = comparison.thisWeek.dailyData.getOrDefault(day, 0.0);
            double lastWeekValue = comparison.lastWeek.dailyData.getOrDefault(day, 0.0);

            thisWeekSeries.getData().add(new XYChart.Data<>(day, thisWeekValue));
            lastWeekSeries.getData().add(new XYChart.Data<>(day, lastWeekValue));

            maxValue = Math.max(maxValue, Math.max(thisWeekValue, lastWeekValue));
        }

        // Set axis
        weeklyXAxis.setCategories(FXCollections.observableArrayList(daysOrder));

        // Set Y-axis bounds
        if (maxValue > 0) {
            weeklyYAxis.setAutoRanging(false);
            weeklyYAxis.setLowerBound(0);
            weeklyYAxis.setUpperBound(maxValue * 1.25);
            weeklyYAxis.setTickUnit(maxValue / 8);
        } else {
            weeklyYAxis.setAutoRanging(true);
        }

        // Add data to chart
        weeklyBarChart.getData().addAll(thisWeekSeries, lastWeekSeries);

        // Apply styling after render
        javafx.animation.PauseTransition pause = new javafx.animation.PauseTransition(javafx.util.Duration.millis(150));
        pause.setOnFinished(e -> {
            // Style chart grid and background
            styleChartGrid(weeklyBarChart);

            // Style axis labels
            styleAxisLabels(weeklyXAxis);
            styleAxisLabels(weeklyYAxis);

            // Style axis title labels
            weeklyBarChart.lookupAll(".axis-label").forEach(node -> {
                node.setStyle("-fx-font-weight: bold; -fx-font-size: 13px; -fx-text-fill: #1F2937;");
            });

            // ✅ Style bars: Tuần này = Blue #3B82F6, Tuần trước = Orange #F59E0B
            styleBarSeries(weeklyBarChart, 0, "#3B82F6");  // This week
            styleBarSeries(weeklyBarChart, 1, "#F59E0B");  // Last week

            // Style legend
            styleLegendBar(weeklyBarChart);

            // Add value labels and tooltips
            addWeeklyBarLabelsAndTooltips(thisWeekSeries, "Tuần này");
            addWeeklyBarLabelsAndTooltips(lastWeekSeries, "Tuần trước");

            System.out.println("✅ Weekly chart styling done");
        });
        pause.play();
    }

    private void addWeeklyBarLabelsAndTooltips(XYChart.Series<String, Number> series, String seriesName) {
        for (XYChart.Data<String, Number> data : series.getData()) {
            if (data.getNode() != null) {
                String day = data.getXValue();
                double value = data.getYValue().doubleValue();

                // Add value label above bar
                if (value > 0) {
                    Label valueLabel = new Label(ValidationUtil.formatAmount(value));
                    valueLabel.setStyle("-fx-font-size: 9px; -fx-font-weight: bold; -fx-text-fill: #1F2937; " +
                            "-fx-background-color: rgba(255,255,255,0.9); -fx-padding: 2 4; " +
                            "-fx-background-radius: 3;");

                    StackPane bar = (StackPane) data.getNode();

                    bar.boundsInParentProperty().addListener((obs, oldBounds, newBounds) -> {
                        valueLabel.setLayoutX(newBounds.getMinX() + (newBounds.getWidth() - valueLabel.getWidth()) / 2);
                        valueLabel.setLayoutY(newBounds.getMinY() - 18);
                    });

                    bar.parentProperty().addListener((obs, oldParent, newParent) -> {
                        if (newParent instanceof Group) {
                            ((Group) newParent).getChildren().add(valueLabel);
                        }
                    });
                }

                // Tooltip
                String fullDayName = statisticsService.getFullDayName(day);
                String tooltipText = String.format("%s - %s:\n%s ₫",
                        seriesName, fullDayName, ValidationUtil.formatAmount(value));

                Tooltip tooltip = new Tooltip(tooltipText);
                tooltip.setStyle("-fx-font-size: 13px; -fx-background-color: #1F2937; " +
                        "-fx-text-fill: white; -fx-padding: 8px;");
                Tooltip.install(data.getNode(), tooltip);

                if (value > 0) {
                    data.getNode().setOnMouseEntered(e -> data.getNode().setOpacity(0.7));
                    data.getNode().setOnMouseExited(e -> data.getNode().setOpacity(1.0));
                }
            }
        }
    }

    private void updateWeeklyAnalysisCards(WeeklyComparison comparison) {
        weeklyAnalysisContainer.getChildren().clear();

        WeeklyStats thisWeek = comparison.thisWeek;
        WeeklyStats lastWeek = comparison.lastWeek;

        // Card 1: Tổng quan
        VBox overviewCard = createAnalysisCard(
                "📋 TỔNG QUAN",
                "#EFF6FF",
                "#3B82F6",
                createOverviewContent(thisWeek)
        );

        // Card 2: So sánh
        VBox comparisonCard = createAnalysisCard(
                "📈 SO SÁNH VỚI TUẦN TRƯỚC",
                "#FFFBEB",
                "#F59E0B",
                createComparisonContent(comparison)
        );

        // Card 3: So sánh ngày hiện tại
        VBox todayComparisonCard = createAnalysisCard(
                "📅 NGÀY HIỆN TẠI SO VỚI TUẦN TRƯỚC",
                "#FEF2F2",
                "#EF4444",
                createTodayComparisonContent(thisWeek, lastWeek)
        );

        // Card 4: Phân tích theo ngày
        VBox dailyCard = createAnalysisCard(
                "💰 PHÂN TÍCH THEO NGÀY",
                "#F0FDF4",
                "#10B981",
                createDailyAnalysisContent(thisWeek)
        );

        weeklyAnalysisContainer.getChildren().addAll(overviewCard, comparisonCard, todayComparisonCard, dailyCard);
    }

    private VBox createAnalysisCard(String title, String bgColor, String titleColor, VBox content) {
        VBox card = new VBox(10);
        card.setStyle(String.format(
                "-fx-background-color: %s; " +
                        "-fx-padding: 15; " +
                        "-fx-background-radius: 8; " +
                        "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.08), 5, 0, 0, 2);",
                bgColor
        ));

        Label titleLabel = new Label(title);
        titleLabel.setStyle(String.format(
                "-fx-font-size: 13px; -fx-font-weight: bold; -fx-text-fill: %s;",
                titleColor
        ));

        Separator separator = new Separator();
        separator.setStyle("-fx-background-color: " + titleColor + "; -fx-opacity: 0.3;");

        card.getChildren().addAll(titleLabel, separator, content);
        return card;
    }

    private VBox createOverviewContent(WeeklyStats thisWeek) {
        VBox content = new VBox(8);

        content.getChildren().add(createInfoRow("Tổng chi tuần này:",
                ValidationUtil.formatAmount(thisWeek.total) + " ₫", true));
        content.getChildren().add(createInfoRow("Số ngày có dữ liệu:",
                thisWeek.daysWithData + "/7 ngày", false));

        if (thisWeek.daysWithData == 0) {
            content.getChildren().add(createAlertLabel("⚠ Chưa có giao dịch nào trong tuần này!"));
        } else if (thisWeek.daysWithData < 7) {
            content.getChildren().add(createAlertLabel(
                    String.format("ℹ Còn %d ngày chưa có dữ liệu", 7 - thisWeek.daysWithData)));
        } else {
            content.getChildren().add(createAlertLabel("✅ Đã ghi chép đầy đủ cả tuần!"));
        }

        return content;
    }

    private VBox createComparisonContent(WeeklyComparison comparison) {
        VBox content = new VBox(8);

        if (comparison.lastWeek.total > 0) {
            double changePercent = comparison.changePercent;
            double changeMoney = comparison.thisWeek.total - comparison.lastWeek.total;

            String message;
            String icon;

            if (changePercent > 20) {
                icon = "⚠";
                message = String.format("Chi tiêu TĂNG %.1f%% (%s ₫)\n→ Cảnh báo: Tăng đáng kể! Cần kiểm soát ngay.",
                        changePercent, ValidationUtil.formatAmount(Math.abs(changeMoney)));
            } else if (changePercent > 0) {
                icon = "📊";
                message = String.format("Chi tiêu tăng %.1f%% (%s ₫)\n→ Theo dõi chặt chẽ để tránh vượt ngân sách.",
                        changePercent, ValidationUtil.formatAmount(changeMoney));
            } else if (changePercent < -20) {
                icon = "✅";
                message = String.format("Chi tiêu GIẢM %.1f%% (%s ₫)\n→ Xuất sắc! Tiếp tục duy trì thói quen tốt này!",
                        Math.abs(changePercent), ValidationUtil.formatAmount(Math.abs(changeMoney)));
            } else if (changePercent < 0) {
                icon = "📉";
                message = String.format("Chi tiêu giảm %.1f%% (%s ₫)\n→ Tốt! Hãy duy trì xu hướng này.",
                        Math.abs(changePercent), ValidationUtil.formatAmount(Math.abs(changeMoney)));
            } else {
                icon = "➡️";
                message = "Chi tiêu ổn định so với tuần trước";
            }

            Label messageLabel = new Label(icon + " " + message);
            messageLabel.setWrapText(true);
            messageLabel.setStyle("-fx-font-size: 12px; -fx-text-fill: #374151;");
            content.getChildren().add(messageLabel);
        } else {
            content.getChildren().add(createAlertLabel("ℹ Tuần trước không có dữ liệu để so sánh"));
        }

        return content;
    }

    private VBox createTodayComparisonContent(WeeklyStats thisWeek, WeeklyStats lastWeek) {
        VBox content = new VBox(8);

        LocalDate today = LocalDate.now();
        DayOfWeek currentDayOfWeek = today.getDayOfWeek();
        String currentDayName = statisticsService.getDayName(currentDayOfWeek);
        String fullDayName = statisticsService.getFullDayName(currentDayName);

        double todayExpense = thisWeek.dailyData.getOrDefault(currentDayName, 0.0);
        double lastWeekSameDayExpense = lastWeek.dailyData.getOrDefault(currentDayName, 0.0);

        content.getChildren().add(createInfoRow("Hôm nay:", fullDayName, true));
        content.getChildren().add(createInfoRow("Chi tiêu tuần này:",
                ValidationUtil.formatAmount(todayExpense) + " ₫", false));
        content.getChildren().add(createInfoRow("Chi tiêu tuần trước:",
                ValidationUtil.formatAmount(lastWeekSameDayExpense) + " ₫", false));

        if (lastWeekSameDayExpense > 0 || todayExpense > 0) {
            double diff = todayExpense - lastWeekSameDayExpense;
            double changePercent = lastWeekSameDayExpense > 0
                    ? (diff / lastWeekSameDayExpense) * 100
                    : (todayExpense > 0 ? 100 : 0);

            String message;
            if (diff > 0) {
                message = String.format("⚠️ Bạn đã chi NHIỀU HƠN %s ₫ so với %s tuần trước (tăng %.1f%%).",
                        ValidationUtil.formatAmount(Math.abs(diff)), fullDayName, changePercent);
            } else if (diff < 0) {
                message = String.format("✅ Bạn đã TIẾT KIỆM được %s ₫ so với %s tuần trước (giảm %.1f%%).",
                        ValidationUtil.formatAmount(Math.abs(diff)), fullDayName, Math.abs(changePercent));
            } else {
                message = String.format("➡️ Chi tiêu ổn định so với %s tuần trước.", fullDayName);
            }

            Label messageLabel = new Label(message);
            messageLabel.setWrapText(true);
            messageLabel.setStyle("-fx-font-size: 12px; -fx-text-fill: #374151; " +
                    "-fx-padding: 8; -fx-background-color: rgba(255,255,255,0.5); " +
                    "-fx-background-radius: 5;");
            content.getChildren().add(messageLabel);
        } else {
            content.getChildren().add(createAlertLabel("ℹ Chưa có dữ liệu để so sánh cho ngày này"));
        }

        return content;
    }

    private VBox createDailyAnalysisContent(WeeklyStats thisWeek) {
        VBox content = new VBox(8);

        if (thisWeek.dailyData.isEmpty() || thisWeek.total == 0) {
            content.getChildren().add(createAlertLabel("ℹ Chưa có dữ liệu để phân tích"));
            return content;
        }

        Map.Entry<String, Double> maxDay = thisWeek.dailyData.entrySet().stream()
                .filter(e -> e.getValue() > 0)
                .max(Map.Entry.comparingByValue())
                .orElse(null);

        if (maxDay != null) {
            double percentOfTotal = (maxDay.getValue() / thisWeek.total) * 100;

            content.getChildren().add(createInfoRow("Ngày chi NHIỀU NHẤT:",
                    statisticsService.getFullDayName(maxDay.getKey()), true));
            content.getChildren().add(createInfoRow("Số tiền:",
                    ValidationUtil.formatAmount(maxDay.getValue()) + " ₫", false));
            content.getChildren().add(createInfoRow("Tỷ lệ:",
                    String.format("%.1f%% tổng chi tuần", percentOfTotal), false));

            if (percentOfTotal > 70) {
                content.getChildren().add(createAlertLabel("⚠️ Chiếm quá nhiều! Hãy phân bổ đều hơn."));
            }
        }

        return content;
    }

    private HBox createInfoRow(String label, String value, boolean bold) {
        HBox row = new HBox(10);
        row.setAlignment(Pos.CENTER_LEFT);

        Label labelText = new Label(label);
        labelText.setStyle("-fx-font-size: 12px; -fx-text-fill: #6B7280;");

        Label valueText = new Label(value);
        valueText.setStyle(String.format("-fx-font-size: 12px; -fx-text-fill: #1F2937; %s",
                bold ? "-fx-font-weight: bold;" : ""));

        HBox.setHgrow(labelText, Priority.ALWAYS);
        row.getChildren().addAll(labelText, valueText);

        return row;
    }

    private Label createAlertLabel(String text) {
        Label label = new Label(text);
        label.setWrapText(true);
        label.setStyle("-fx-font-size: 11px; -fx-text-fill: #374151; " +
                "-fx-padding: 8; -fx-background-color: rgba(255,255,255,0.5); " +
                "-fx-background-radius: 5;");
        return label;
    }


    // ==========================================
    // TAB 3: SMART INSIGHTS - IMPROVED UI
    // ==========================================

    private void loadSmartInsights() {
        insightsContainer.getChildren().clear();

        List<Insight> insights = statisticsService.getAllInsights();

        if (insights.isEmpty()) {
            VBox emptyCard = createEmptyInsightCard();
            insightsContainer.getChildren().add(emptyCard);
        } else {
            for (Insight insight : insights) {
                VBox insightCard = createInsightCard(insight);
                insightsContainer.getChildren().add(insightCard);
            }
        }
    }

    private VBox createEmptyInsightCard() {
        VBox card = new VBox(20);
        card.setAlignment(Pos.CENTER);
        card.setStyle(
                "-fx-background-color: linear-gradient(from 0% 0% to 0% 100%, #667eea 0%, #764ba2 100%); " +
                        "-fx-padding: 50 40; " +
                        "-fx-background-radius: 16; " +
                        "-fx-effect: dropshadow(gaussian, rgba(102, 126, 234, 0.5), 20, 0, 0, 8);"
        );

        // ✅ Icon container với animation effect
        StackPane iconContainer = new StackPane();
        iconContainer.setStyle(
                "-fx-background-color: rgba(255, 255, 255, 0.2); " +
                        "-fx-background-radius: 100; " +
                        "-fx-padding: 25; " +
                        "-fx-effect: dropshadow(gaussian, rgba(0, 0, 0, 0.3), 15, 0, 0, 5);"
        );

        Label iconLabel = new Label("🤖");
        iconLabel.setStyle("-fx-font-size: 64px;");
        iconContainer.getChildren().add(iconLabel);

        // ✅ Title nổi bật hơn
        Label titleLabel = new Label("HỆ THỐNG PHÂN TÍCH THÔNG MINH");
        titleLabel.setStyle(
                "-fx-font-size: 20px; " +
                        "-fx-font-weight: bold; " +
                        "-fx-text-fill: white; " +
                        "-fx-effect: dropshadow(gaussian, rgba(0, 0, 0, 0.3), 5, 0, 0, 2);"
        );

        // ✅ Subtitle
        Label subtitleLabel = new Label("Powered by AI 🚀");
        subtitleLabel.setStyle(
                "-fx-font-size: 13px; " +
                        "-fx-font-weight: 600; " +
                        "-fx-text-fill: rgba(255, 255, 255, 0.85); " +
                        "-fx-font-style: italic;"
        );

        // ✅ Message box với background
        VBox messageBox = new VBox(10);
        messageBox.setAlignment(Pos.CENTER);
        messageBox.setStyle(
                "-fx-background-color: rgba(255, 255, 255, 0.15); " +
                        "-fx-padding: 20; " +
                        "-fx-background-radius: 10; " +
                        "-fx-border-color: rgba(255, 255, 255, 0.3); " +
                        "-fx-border-width: 1.5; " +
                        "-fx-border-radius: 10;"
        );

        Label messageLabel = new Label(
                "Hãy tiếp tục ghi chép giao dịch để nhận được\n" +
                        "những gợi ý và phân tích hữu ích từ hệ thống!"
        );
        messageLabel.setWrapText(true);
        messageLabel.setTextAlignment(javafx.scene.text.TextAlignment.CENTER);
        messageLabel.setStyle(
                "-fx-font-size: 14px; " +
                        "-fx-text-fill: white; " +
                        "-fx-line-spacing: 3px;"
        );

        Label tipLabel = new Label("💡 Mẹo: Ghi chép đầy đủ ít nhất 1 tháng để có phân tích chính xác nhất.");
        tipLabel.setWrapText(true);
        tipLabel.setTextAlignment(javafx.scene.text.TextAlignment.CENTER);
        tipLabel.setStyle(
                "-fx-font-size: 12px; " +
                        "-fx-text-fill: rgba(255, 255, 255, 0.9); " +
                        "-fx-font-weight: 600;"
        );

        messageBox.getChildren().addAll(messageLabel, tipLabel);

        card.getChildren().addAll(iconContainer, titleLabel, subtitleLabel, messageBox);

        // ✅ Hover effect để tăng interactivity
        card.setOnMouseEntered(e -> {
            card.setStyle(
                    "-fx-background-color: linear-gradient(from 0% 0% to 0% 100%, #667eea 0%, #764ba2 100%); " +
                            "-fx-padding: 50 40; " +
                            "-fx-background-radius: 16; " +
                            "-fx-effect: dropshadow(gaussian, rgba(102, 126, 234, 0.7), 25, 0, 0, 10); " +
                            "-fx-scale-x: 1.02; -fx-scale-y: 1.02;"
            );
        });
        card.setOnMouseExited(e -> {
            card.setStyle(
                    "-fx-background-color: linear-gradient(from 0% 0% to 0% 100%, #667eea 0%, #764ba2 100%); " +
                            "-fx-padding: 50 40; " +
                            "-fx-background-radius: 16; " +
                            "-fx-effect: dropshadow(gaussian, rgba(102, 126, 234, 0.5), 20, 0, 0, 8);"
            );
        });

        return card;
    }

    private VBox createInsightCard(Insight insight) {
        VBox card = new VBox(12);

        String bgColor, borderColor, iconBg, priorityBg;

        // Use JavaFX compatible linear-gradient syntax (from top to bottom)
        switch (insight.getType()) {
            case "success":
                bgColor = "linear-gradient(from 0% 0% to 0% 100%, #E0F2F1 0%, #B2DFDB 100%)";
                borderColor = "#10B981";
                iconBg = "#C8E6C9";
                priorityBg = "#A5D6A7";
                break;
            case "warning":
                bgColor = "linear-gradient(from 0% 0% to 0% 100%, #FFF3E0 0%, #FFE0B2 100%)";
                borderColor = "#F59E0B";
                iconBg = "#FFE082";
                priorityBg = "#FFD54F";
                break;
            case "danger":
                bgColor = "linear-gradient(from 0% 0% to 0% 100%, #FCE4EC 0%, #F8BBD0 100%)";
                borderColor = "#EF4444";
                iconBg = "#F48FB1";
                priorityBg = "#F06292";
                break;
            case "info":
            default:
                bgColor = "linear-gradient(from 0% 0% to 0% 100%, #E3F2FD 0%, #BBDEFB 100%)";
                borderColor = "#3B82F6";
                iconBg = "#90CAF9";
                priorityBg = "#64B5F6";
                break;
        }

        card.setStyle(String.format(
                "-fx-background-color: %s; " +
                        "-fx-padding: 18; " +
                        "-fx-background-radius: 12; " +
                        "-fx-border-color: %s; " +
                        "-fx-border-width: 0 0 0 5; " +
                        "-fx-border-radius: 12; " +
                        "-fx-effect: dropshadow(gaussian, #00000030, 10, 0, 0, 3);",
                bgColor, borderColor
        ));

        // Header with icon and title
        HBox header = new HBox(12);
        header.setAlignment(Pos.CENTER_LEFT);

        // Icon with background
        StackPane iconContainer = new StackPane();
        iconContainer.setStyle(String.format(
                "-fx-background-color: %s; " +
                        "-fx-background-radius: 50; " +
                        "-fx-min-width: 45; -fx-min-height: 45; " +
                        "-fx-max-width: 45; -fx-max-height: 45;",
                iconBg
        ));

        Label iconLabel = new Label(insight.getIcon());
        iconLabel.setStyle("-fx-font-size: 24px;");
        iconContainer.getChildren().add(iconLabel);

        VBox titleBox = new VBox(3);
        Label titleLabel = new Label(insight.getTitle());
        titleLabel.setStyle("-fx-font-size: 15px; -fx-font-weight: bold; -fx-text-fill: #1F2937;");

        Label subtitleLabel = new Label(getInsightSubtitle(insight.getType()));
        subtitleLabel.setStyle("-fx-font-size: 10px; -fx-text-fill: #6B7280; -fx-font-style: italic;");

        titleBox.getChildren().addAll(titleLabel, subtitleLabel);
        HBox.setHgrow(titleBox, Priority.ALWAYS);

        // Priority badge with improved styling
        StackPane priorityBadge = new StackPane();
        priorityBadge.setStyle(String.format(
                "-fx-background-color: %s; " +
                        "-fx-background-radius: 15; " +
                        "-fx-padding: 5 12;",
                priorityBg
        ));

        Label priorityLabel = new Label("★ " + insight.getPriority());
        priorityLabel.setStyle(String.format(
                "-fx-font-size: 11px; -fx-text-fill: %s; -fx-font-weight: bold;",
                borderColor
        ));
        priorityBadge.getChildren().add(priorityLabel);

        header.getChildren().addAll(iconContainer, titleBox, priorityBadge);

        // Separator with matching color
        Separator separator = new Separator();
        separator.setStyle(String.format(
                "-fx-background-color: %s; -fx-opacity: 0.4; -fx-padding: 3 0;",
                borderColor
        ));

        // Message with better styling
        Label messageLabel = new Label(insight.getMessage());
        messageLabel.setWrapText(true);
        messageLabel.setStyle("-fx-font-size: 13px; -fx-text-fill: #1F2937; " +
                "-fx-line-spacing: 3px; -fx-padding: 5 0 0 0;");

        card.getChildren().addAll(header, separator, messageLabel);

        // Hover effect
        card.setOnMouseEntered(e -> {
            card.setStyle(String.format(
                    "-fx-background-color: %s; " +
                            "-fx-padding: 18; " +
                            "-fx-background-radius: 12; " +
                            "-fx-border-color: %s; " +
                            "-fx-border-width: 0 0 0 5; " +
                            "-fx-border-radius: 12; " +
                            "-fx-effect: dropshadow(gaussian, #00000040, 15, 0, 0, 5); " +
                            "-fx-scale-x: 1.01; -fx-scale-y: 1.01;",
                    bgColor, borderColor
            ));
        });
        card.setOnMouseExited(e -> {
            card.setStyle(String.format(
                    "-fx-background-color: %s; " +
                            "-fx-padding: 18; " +
                            "-fx-background-radius: 12; " +
                            "-fx-border-color: %s; " +
                            "-fx-border-width: 0 0 0 5; " +
                            "-fx-border-radius: 12; " +
                            "-fx-effect: dropshadow(gaussian, #00000030, 10, 0, 0, 3);",
                    bgColor, borderColor
            ));
        });

        return card;
    }

    private String getInsightSubtitle(String type) {
        return switch (type) {
            case "success" -> "Làm tốt lắm! 🎉";
            case "warning" -> "Cần chú ý ⚡";
            case "danger" -> "Khẩn cấp! 🚨";
            case "info" -> "Thông tin hữu ích 💡";
            default -> "Gợi ý";
        };
    }

    // ==========================================
    // UTILITIES
    // ==========================================

    private void updateChangeLabel(Label label, double changePercent, String suffix) {
        String changeText = String.format("%.1f%%", Math.abs(changePercent));
        String fullText = suffix != null ? changeText + " " + suffix : changeText;

        if (changePercent > 0) {
            label.setText("↑ " + fullText);
            label.setStyle("-fx-text-fill: #EF4444; -fx-font-weight: bold; -fx-font-size: 20px;");
        } else if (changePercent < 0) {
            label.setText("↓ " + fullText);
            label.setStyle("-fx-text-fill: #10B981; -fx-font-weight: bold; -fx-font-size: 20px;");
        } else {
            label.setText(suffix != null ? "Không thay đổi" : "0%");
            label.setStyle("-fx-text-fill: #6B7280; -fx-font-weight: bold; -fx-font-size: 20px;");
        }
    }

    // ==========================================
    // EVENT HANDLERS
    // ==========================================

    @FXML
    private void handleRefresh() {
        System.out.println("🔄 Refreshing all statistics...");
        loadAllData();
        System.out.println("✅ Refresh completed");
    }

    @FXML
    private void handleClose() {
        Stage stage = (Stage) closeButton.getScene().getWindow();
        stage.close();
    }
}