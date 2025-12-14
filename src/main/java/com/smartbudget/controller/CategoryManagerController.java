package com.smartbudget.controller;

import com.smartbudget.model.Category;
import com.smartbudget.service.CategoryService;
import com.smartbudget.util.AlertUtil;
import com.smartbudget.util.ValidationUtil;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Controller cho Category Manager Dialog
 */
public class CategoryManagerController {

    @FXML private TabPane categoryTabPane;
    @FXML private Tab expenseTab;
    @FXML private Tab incomeTab;

    // Expense Table
    @FXML private TableView<Category> expenseTable;
    @FXML private TableColumn<Category, String> expenseIconColumn;
    @FXML private TableColumn<Category, String> expenseNameColumn;
    @FXML private TableColumn<Category, String> expenseColorColumn;
    @FXML private TableColumn<Category, Integer> expenseCountColumn;
    @FXML private TableColumn<Category, Void> expenseActionColumn;

    // Income Table
    @FXML private TableView<Category> incomeTable;
    @FXML private TableColumn<Category, String> incomeIconColumn;
    @FXML private TableColumn<Category, String> incomeNameColumn;
    @FXML private TableColumn<Category, String> incomeColorColumn;
    @FXML private TableColumn<Category, Integer> incomeCountColumn;
    @FXML private TableColumn<Category, Void> incomeActionColumn;

    // Buttons
    @FXML private Button addExpenseButton;
    @FXML private Button addIncomeButton;
    @FXML private Button closeButton;

    private final CategoryService categoryService;

    // Danh sách màu sắc với tên
    private static final ColorOption[] COLORS = {
            new ColorOption("Đỏ", "#EF4444"),
            new ColorOption("Cam", "#F59E0B"),
            new ColorOption("Xanh lá", "#10B981"),
            new ColorOption("Xanh dương", "#3B82F6"),
            new ColorOption("Tím", "#8B5CF6"),
            new ColorOption("Hồng", "#EC4899"),
            new ColorOption("Xanh lam", "#6366F1"),
            new ColorOption("Xanh ngọc", "#14B8A6"),
            new ColorOption("Vàng", "#EAB308"),
            new ColorOption("Xám", "#6B7280"),
            new ColorOption("Xanh lá nhạt", "#84CC16"),
            new ColorOption("Hồng đậm", "#DB2777")
    };
    

    public CategoryManagerController() {
        this.categoryService = new CategoryService();
    }

    @FXML
    public void initialize() {
        // Setup tables
        setupExpenseTable();
        setupIncomeTable();

        // Load data
        loadCategories();

        System.out.println("✅ CategoryManagerController initialized");
    }

    /**
     * Setup Expense Table
     */
    private void setupExpenseTable() {
        expenseIconColumn.setCellValueFactory(cellData ->
                new SimpleStringProperty(cellData.getValue().getIcon()));

        // Custom cell cho icon với background color
        expenseIconColumn.setCellFactory(column -> new TableCell<>() {
            @Override
            protected void updateItem(String icon, boolean empty) {
                super.updateItem(icon, empty);
                if (empty || icon == null) {
                    setGraphic(null);
                } else {
                    Category category = getTableView().getItems().get(getIndex());

                    StackPane iconContainer = new StackPane();
                    iconContainer.setPrefSize(35, 35);
                    iconContainer.setStyle("-fx-background-color: " + category.getColor() +
                            "; -fx-background-radius: 8; -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.15), 4, 0, 0, 2);");

                    Label iconLabel = new Label(icon);
                    iconLabel.setStyle("-fx-font-size: 18px; -fx-font-weight: bold; -fx-text-fill: white;");

                    iconContainer.getChildren().add(iconLabel);
                    setGraphic(iconContainer);
                }
            }
        });

        expenseNameColumn.setCellValueFactory(cellData ->
                new SimpleStringProperty(cellData.getValue().getCategoryName()));

        // Color column với preview đẹp hơn
        expenseColorColumn.setCellValueFactory(cellData ->
                new SimpleStringProperty(cellData.getValue().getColor()));

        expenseColorColumn.setCellFactory(column -> new TableCell<>() {
            @Override
            protected void updateItem(String color, boolean empty) {
                super.updateItem(color, empty);
                if (empty || color == null) {
                    setGraphic(null);
                } else {
                    Circle colorCircle = new Circle(12);
                    colorCircle.setFill(Color.web(color));
                    colorCircle.setStroke(Color.web("#E5E7EB"));
                    colorCircle.setStrokeWidth(2);

                    HBox container = new HBox(colorCircle);
                    container.setAlignment(Pos.CENTER);
                    setGraphic(container);
                }
            }
        });

        expenseCountColumn.setCellValueFactory(cellData -> {
            int count = categoryService.getTransactionCount(cellData.getValue().getCategoryId());
            return new SimpleIntegerProperty(count).asObject();
        });

        expenseActionColumn.setCellFactory(column -> createActionCell());
    }

    /**
     * Setup Income Table (tương tự Expense)
     */
    private void setupIncomeTable() {
        incomeIconColumn.setCellValueFactory(cellData ->
                new SimpleStringProperty(cellData.getValue().getIcon()));

        incomeIconColumn.setCellFactory(column -> new TableCell<>() {
            @Override
            protected void updateItem(String icon, boolean empty) {
                super.updateItem(icon, empty);
                if (empty || icon == null) {
                    setGraphic(null);
                } else {
                    Category category = getTableView().getItems().get(getIndex());

                    StackPane iconContainer = new StackPane();
                    iconContainer.setPrefSize(35, 35);
                    iconContainer.setStyle("-fx-background-color: " + category.getColor() +
                            "; -fx-background-radius: 8; -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.15), 4, 0, 0, 2);");

                    Label iconLabel = new Label(icon);
                    iconLabel.setStyle("-fx-font-size: 18px; -fx-font-weight: bold; -fx-text-fill: white;");

                    iconContainer.getChildren().add(iconLabel);
                    setGraphic(iconContainer);
                }
            }
        });

        incomeNameColumn.setCellValueFactory(cellData ->
                new SimpleStringProperty(cellData.getValue().getCategoryName()));

        incomeColorColumn.setCellValueFactory(cellData ->
                new SimpleStringProperty(cellData.getValue().getColor()));

        incomeColorColumn.setCellFactory(column -> new TableCell<>() {
            @Override
            protected void updateItem(String color, boolean empty) {
                super.updateItem(color, empty);
                if (empty || color == null) {
                    setGraphic(null);
                } else {
                    Circle colorCircle = new Circle(12);
                    colorCircle.setFill(Color.web(color));
                    colorCircle.setStroke(Color.web("#E5E7EB"));
                    colorCircle.setStrokeWidth(2);

                    HBox container = new HBox(colorCircle);
                    container.setAlignment(Pos.CENTER);
                    setGraphic(container);
                }
            }
        });

        incomeCountColumn.setCellValueFactory(cellData -> {
            int count = categoryService.getTransactionCount(cellData.getValue().getCategoryId());
            return new SimpleIntegerProperty(count).asObject();
        });

        incomeActionColumn.setCellFactory(column -> createActionCell());
    }

    /**
     * Tạo Action Cell với nút Edit/Delete/Hide
     */
    private TableCell<Category, Void> createActionCell() {
        return new TableCell<>() {
            private final Button editButton = new Button("Sửa");
            private final Button deleteButton = new Button("Xóa");
            private final Button toggleButton = new Button("Ẩn");
            private final HBox buttonsBox = new HBox(5, editButton, toggleButton, deleteButton);

            {
                editButton.setStyle("-fx-background-color: #3B82F6; -fx-text-fill: white; " +
                        "-fx-cursor: hand; -fx-padding: 5 10; -fx-background-radius: 5;");
                deleteButton.setStyle("-fx-background-color: #EF4444; -fx-text-fill: white; " +
                        "-fx-cursor: hand; -fx-padding: 5 10; -fx-background-radius: 5;");
                toggleButton.setStyle("-fx-background-color: #F59E0B; -fx-text-fill: white; " +
                        "-fx-cursor: hand; -fx-padding: 5 10; -fx-background-radius: 5;");

                editButton.setOnAction(event -> {
                    Category category = getTableView().getItems().get(getIndex());
                    handleEditCategory(category);
                });

                deleteButton.setOnAction(event -> {
                    Category category = getTableView().getItems().get(getIndex());
                    handleDeleteCategory(category);
                });

                toggleButton.setOnAction(event -> {
                    Category category = getTableView().getItems().get(getIndex());
                    handleToggleActive(category);
                });
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) {
                    setGraphic(null);
                } else {
                    Category category = getTableView().getItems().get(getIndex());

                    if (categoryService.isCategoryInUse(category.getCategoryId())) {
                        deleteButton.setDisable(true);
                        deleteButton.setStyle("-fx-background-color: #D1D5DB; -fx-text-fill: #6B7280; -fx-background-radius: 5;");
                    }

                    toggleButton.setText(category.isActive() ? "Ẩn" : "Hiện");
                    setGraphic(buttonsBox);
                }
            }
        };
    }

    /**
     * Load categories vào tables
     */
    private void loadCategories() {
        List<Category> expenseCategories = categoryService.getCategoriesByType("expense");
        expenseTable.getItems().setAll(expenseCategories);

        List<Category> incomeCategories = categoryService.getCategoriesByType("income");
        incomeTable.getItems().setAll(incomeCategories);
    }

    @FXML
    private void handleAddExpense() {
        openCategoryDialog("expense", null);
    }

    @FXML
    private void handleAddIncome() {
        openCategoryDialog("income", null);
    }

    private void handleEditCategory(Category category) {
        if (category.isDefault()) {
            boolean proceed = AlertUtil.showConfirmation(
                    "Cảnh báo",
                    "Đây là danh mục mặc định. Bạn chỉ có thể sửa icon và màu sắc.\nTiếp tục?"
            );
            if (!proceed) return;
        }

        openCategoryDialog(null, category);
    }

    private void handleDeleteCategory(Category category) {
        if (category.isDefault()) {
            AlertUtil.showWarning("Không thể xóa danh mục mặc định.\nBạn có thể ẩn danh mục này.");
            return;
        }

        int transactionCount = categoryService.getTransactionCount(category.getCategoryId());

        if (transactionCount > 0) {
            String message = "Danh mục '" + category.getCategoryName() + "' đang được sử dụng bởi "
                    + transactionCount + " giao dịch.\n\n" +
                    "Bạn có thể:\n" +
                    "1. Ẩn danh mục (nút Ẩn)\n" +
                    "2. Xóa các giao dịch trước khi xóa danh mục";
            AlertUtil.showWarning(message);
            return;
        }

        boolean confirmed = AlertUtil.showDeleteConfirmation(category.getCategoryName());
        if (confirmed) {
            CategoryService.ServiceResult result = categoryService.deleteCategory(category.getCategoryId());

            if (result.isSuccess()) {
                com.smartbudget.service.AuditLogService auditLogService = new com.smartbudget.service.AuditLogService();
                auditLogService.logDeleteCategory(category.getCategoryId(), category.getCategoryName());

                AlertUtil.showSuccess(result.getMessage());
                loadCategories();
            } else {
                AlertUtil.showError("Lỗi", result.getMessage());
            }
        }
    }

    private void handleToggleActive(Category category) {
        CategoryService.ServiceResult result = categoryService.toggleCategoryActive(category.getCategoryId());

        if (result.isSuccess()) {
            AlertUtil.showSuccess(result.getMessage());
            loadCategories();
        } else {
            AlertUtil.showError("Lỗi", result.getMessage());
        }
    }

    /**
     * Mở dialog thêm/sửa category với giao diện hiện đại
     */
    private void openCategoryDialog(String type, Category category) {
        Stage dialog = new Stage();
        dialog.initModality(Modality.APPLICATION_MODAL);
        dialog.initOwner(closeButton.getScene().getWindow());
        dialog.setTitle(category != null ? "Sửa danh mục" : "Thêm danh mục");

        VBox root = new VBox(20);
        root.setStyle("-fx-background-color: linear-gradient(to bottom, #F9FAFB 0%, #FFFFFF 100%); " +
                "-fx-padding: 30; -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.1), 20, 0, 0, 5);");
        root.setPrefWidth(600);

        // Header với gradient
        VBox header = new VBox(8);
        header.setStyle("-fx-background-color: linear-gradient(to right, #3B82F6, #8B5CF6); " +
                "-fx-background-radius: 12; -fx-padding: 20;");

        Label titleLabel = new Label(category != null ? "SỬA DANH MỤC" : "THÊM DANH MỤC MỚI");
        titleLabel.setStyle("-fx-font-size: 22px; -fx-font-weight: bold; -fx-text-fill: white;");

        Label subtitleLabel = new Label("Tùy chỉnh danh mục của bạn");
        subtitleLabel.setStyle("-fx-font-size: 13px; -fx-text-fill: rgba(255,255,255,0.9);");

        header.getChildren().addAll(titleLabel, subtitleLabel);

        // Content container
        VBox content = new VBox(20);
        content.setStyle("-fx-background-color: white; -fx-background-radius: 12; -fx-padding: 25; " +
                "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.05), 10, 0, 0, 2);");

        // Name field với style đẹp
        VBox nameSection = new VBox(8);
        Label nameLabel = new Label("TÊN DANH MỤC *");
        nameLabel.setStyle("-fx-font-size: 12px; -fx-font-weight: bold; -fx-text-fill: #6B7280;");

        TextField nameField = new TextField(category != null ? category.getCategoryName() : "");
        nameField.setPromptText("Nhập tên danh mục...");
        nameField.setStyle("-fx-pref-height: 45; -fx-font-size: 14px; " +
                "-fx-background-color: #F9FAFB; -fx-border-color: #E5E7EB; " +
                "-fx-border-radius: 8; -fx-background-radius: 8; -fx-padding: 0 15;");

        nameField.focusedProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal) {
                nameField.setStyle("-fx-pref-height: 45; -fx-font-size: 14px; " +
                        "-fx-background-color: white; -fx-border-color: #3B82F6; -fx-border-width: 2; " +
                        "-fx-border-radius: 8; -fx-background-radius: 8; -fx-padding: 0 15;");
            } else {
                nameField.setStyle("-fx-pref-height: 45; -fx-font-size: 14px; " +
                        "-fx-background-color: #F9FAFB; -fx-border-color: #E5E7EB; " +
                        "-fx-border-radius: 8; -fx-background-radius: 8; -fx-padding: 0 15;");
            }
        });

        nameSection.getChildren().addAll(nameLabel, nameField);

        // Icon selection với text input và preview
        VBox iconSection = new VBox(12);
        Label iconLabel = new Label("BIỂU TƯỢNG *");
        iconLabel.setStyle("-fx-font-size: 12px; -fx-font-weight: bold; -fx-text-fill: #6B7280;");

        HBox iconInputBox = new HBox(15);
        iconInputBox.setAlignment(Pos.CENTER_LEFT);

        TextField iconField = new TextField(category != null ? category.getIcon() : "●");
        iconField.setPromptText("Nhập ký tự, emoji hoặc symbol...");
        iconField.setPrefWidth(400);
        iconField.setStyle("-fx-pref-height: 45; -fx-font-size: 14px; " +
                "-fx-background-color: #F9FAFB; -fx-border-color: #E5E7EB; " +
                "-fx-border-radius: 8; -fx-background-radius: 8; -fx-padding: 0 15;");

        iconField.focusedProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal) {
                iconField.setStyle("-fx-pref-height: 45; -fx-font-size: 14px; " +
                        "-fx-background-color: white; -fx-border-color: #3B82F6; -fx-border-width: 2; " +
                        "-fx-border-radius: 8; -fx-background-radius: 8; -fx-padding: 0 15;");
            } else {
                iconField.setStyle("-fx-pref-height: 45; -fx-font-size: 14px; " +
                        "-fx-background-color: #F9FAFB; -fx-border-color: #E5E7EB; " +
                        "-fx-border-radius: 8; -fx-background-radius: 8; -fx-padding: 0 15;");
            }
        });

        // Icon preview
        StackPane iconPreview = new StackPane();
        iconPreview.setPrefSize(50, 50);
        iconPreview.setStyle("-fx-background-color: " + (category != null ? category.getColor() : COLORS[0].hex) +
                "; -fx-background-radius: 10; -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.2), 8, 0, 0, 3);");

        Label previewIcon = new Label(category != null ? category.getIcon() : "●");
        previewIcon.setStyle("-fx-font-size: 24px; -fx-font-weight: bold; -fx-text-fill: white;");
        iconPreview.getChildren().add(previewIcon);

        // Update preview when typing
        iconField.textProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null && !newVal.trim().isEmpty()) {
                previewIcon.setText(newVal.length() > 1 ? newVal.substring(0, 1) : newVal);
            }
        });

        iconInputBox.getChildren().addAll(iconField, iconPreview);

        // Gợi ý symbols
        Label suggestionLabel = new Label("💡 Gợi ý: ●■▲♦★✚◆▣◈❖▼◐▬♣◙◉ hoặc emoji 🍔🚗🛍️📚💊🎮");
        suggestionLabel.setStyle("-fx-font-size: 11px; -fx-text-fill: #9CA3AF; -fx-padding: 5 0 0 0;");
        suggestionLabel.setWrapText(true);

        iconSection.getChildren().addAll(iconLabel, iconInputBox, suggestionLabel);

        // Color selection với gradient cards
        VBox colorSection = new VBox(12);
        Label colorLabel = new Label("CHỌN MÀU SẮC *");
        colorLabel.setStyle("-fx-font-size: 12px; -fx-font-weight: bold; -fx-text-fill: #6B7280;");

        SimpleStringProperty selectedColor = new SimpleStringProperty(
                category != null ? category.getColor() : COLORS[0].hex
        );

        FlowPane colorPane = new FlowPane(12, 12);
        colorPane.setStyle("-fx-background-color: #F9FAFB; -fx-padding: 20; -fx-background-radius: 10;");

        for (ColorOption colorOption : COLORS) {
            VBox colorBox = new VBox(6);
            colorBox.setAlignment(Pos.CENTER);
            colorBox.setStyle("-fx-cursor: hand;");

            StackPane colorCircleContainer = new StackPane();

            Circle colorCircle = new Circle(28);
            colorCircle.setFill(Color.web(colorOption.hex));
            colorCircle.setEffect(new javafx.scene.effect.DropShadow(8, Color.web(colorOption.hex, 0.4)));

            if (colorOption.hex.equals(selectedColor.get())) {
                Circle outerRing = new Circle(32);
                outerRing.setFill(Color.TRANSPARENT);
                outerRing.setStroke(Color.web("#3B82F6"));
                outerRing.setStrokeWidth(3);
                colorCircleContainer.getChildren().add(outerRing);
            }

            colorCircleContainer.getChildren().add(colorCircle);

            Label colorName = new Label(colorOption.name);
            colorName.setStyle("-fx-font-size: 11px; -fx-text-fill: #6B7280; -fx-font-weight: 500;");

            colorBox.getChildren().addAll(colorCircleContainer, colorName);

            colorBox.setOnMouseEntered(e -> {
                colorCircle.setScaleX(1.1);
                colorCircle.setScaleY(1.1);
            });

            colorBox.setOnMouseExited(e -> {
                colorCircle.setScaleX(1.0);
                colorCircle.setScaleY(1.0);
            });

            colorBox.setOnMouseClicked(e -> {
                selectedColor.set(colorOption.hex);

                // Update all color boxes
                colorPane.getChildren().forEach(node -> {
                    if (node instanceof VBox) {
                        VBox box = (VBox) node;
                        StackPane container = (StackPane) box.getChildren().get(0);
                        container.getChildren().clear();

                        Circle circle = new Circle(28);
                        circle.setFill(Color.web(((Label) box.getChildren().get(1)).getText().equals(colorOption.name) ?
                                colorOption.hex : COLORS[0].hex));

                        for (ColorOption co : COLORS) {
                            if (((Label) box.getChildren().get(1)).getText().equals(co.name)) {
                                circle.setFill(Color.web(co.hex));
                                circle.setEffect(new javafx.scene.effect.DropShadow(8, Color.web(co.hex, 0.4)));

                                if (co.hex.equals(colorOption.hex)) {
                                    Circle ring = new Circle(32);
                                    ring.setFill(Color.TRANSPARENT);
                                    ring.setStroke(Color.web("#3B82F6"));
                                    ring.setStrokeWidth(3);
                                    container.getChildren().add(ring);
                                }
                                break;
                            }
                        }

                        container.getChildren().add(circle);
                    }
                });
            });

            colorPane.getChildren().add(colorBox);
        }

        // Update icon preview color when color changes
        selectedColor.addListener((obs, oldVal, newVal) -> {
            if (newVal != null) {
                iconPreview.setStyle("-fx-background-color: " + newVal +
                        "; -fx-background-radius: 10; -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.2), 8, 0, 0, 3);");
            }
        });

        colorSection.getChildren().addAll(colorLabel, colorPane);

        content.getChildren().addAll(nameSection, iconSection, colorSection);

        // Action buttons với gradient
        HBox buttonBox = new HBox(12);
        buttonBox.setAlignment(Pos.CENTER);
        buttonBox.setPadding(new Insets(10, 0, 0, 0));

        Button cancelBtn = new Button("Hủy bỏ");
        cancelBtn.setPrefWidth(140);
        cancelBtn.setStyle("-fx-background-color: #E5E7EB; -fx-text-fill: #374151; " +
                "-fx-font-weight: bold; -fx-font-size: 14px; -fx-padding: 12 24; " +
                "-fx-background-radius: 8; -fx-cursor: hand;");

        cancelBtn.setOnMouseEntered(e ->
                cancelBtn.setStyle("-fx-background-color: #D1D5DB; -fx-text-fill: #374151; " +
                        "-fx-font-weight: bold; -fx-font-size: 14px; -fx-padding: 12 24; " +
                        "-fx-background-radius: 8; -fx-cursor: hand;"));
        cancelBtn.setOnMouseExited(e ->
                cancelBtn.setStyle("-fx-background-color: #E5E7EB; -fx-text-fill: #374151; " +
                        "-fx-font-weight: bold; -fx-font-size: 14px; -fx-padding: 12 24; " +
                        "-fx-background-radius: 8; -fx-cursor: hand;"));
        cancelBtn.setOnAction(e -> dialog.close());

        Button saveBtn = new Button("Lưu lại");
        saveBtn.setPrefWidth(140);
        saveBtn.setStyle("-fx-background-color: linear-gradient(to right, #3B82F6, #8B5CF6); " +
                "-fx-text-fill: white; -fx-font-weight: bold; -fx-font-size: 14px; " +
                "-fx-padding: 12 24; -fx-background-radius: 8; -fx-cursor: hand; " +
                "-fx-effect: dropshadow(gaussian, rgba(59,130,246,0.4), 10, 0, 0, 4);");

        saveBtn.setOnMouseEntered(e -> {
            saveBtn.setScaleX(1.05);
            saveBtn.setScaleY(1.05);
        });
        saveBtn.setOnMouseExited(e -> {
            saveBtn.setScaleX(1.0);
            saveBtn.setScaleY(1.0);
        });

        saveBtn.setOnAction(e -> {
            String categoryName = nameField.getText().trim();
            String iconText = iconField.getText().trim();

            if (categoryName.isEmpty()) {
                AlertUtil.showWarning("Vui lòng nhập tên danh mục");
                nameField.requestFocus();
                return;
            }

            if (iconText.isEmpty()) {
                AlertUtil.showWarning("Vui lòng nhập biểu tượng");
                iconField.requestFocus();
                return;
            }

            if (!ValidationUtil.isValidCategoryName(categoryName)) {
                AlertUtil.showError("Tên danh mục không hợp lệ");
                nameField.requestFocus();
                return;
            }

            // Lấy ký tự đầu tiên nếu nhập nhiều ký tự
            String finalIcon = iconText.length() > 1 ? iconText.substring(0, 1) : iconText;

            // Save category
            CategoryService.ServiceResult result;

            if (category != null) {
                // Edit mode
                category.setCategoryName(categoryName);
                category.setIcon(finalIcon);
                category.setColor(selectedColor.get());
                result = categoryService.updateCategory(category);
            } else {
                // Add mode
                Category newCategory = new Category();
                newCategory.setCategoryName(categoryName);
                newCategory.setType(type);
                newCategory.setIcon(finalIcon);
                newCategory.setColor(selectedColor.get());
                result = categoryService.addCategory(newCategory);
            }

            if (result.isSuccess()) {
                com.smartbudget.service.AuditLogService auditLogService = new com.smartbudget.service.AuditLogService();

                if (category != null) {
                    // Edit mode
                    auditLogService.logUpdateCategory(
                            category.getCategoryId(),
                            "Old: " + category.getCategoryName(),
                            "New: " + categoryName
                    );
                } else {
                    // Add mode - cần lấy categoryId từ result
                    Integer categoryId = result.getData(); // Giả sử ServiceResult có getData()
                    if (categoryId != null) {
                        auditLogService.logCreateCategory(categoryId, categoryName);
                    }
                }

                AlertUtil.showSuccess(result.getMessage());
                loadCategories();
                dialog.close();
            } else {
                AlertUtil.showError("Lỗi", result.getMessage());
            }
        });

        buttonBox.getChildren().addAll(cancelBtn, saveBtn);

        // Add all to root
        root.getChildren().addAll(header, content, buttonBox);

        Scene scene = new Scene(root);
        dialog.setScene(scene);
        dialog.setResizable(false);
        dialog.show();
    }

    /**
     * Đóng dialog
     */
    @FXML
    private void handleClose() {
        Stage stage = (Stage) closeButton.getScene().getWindow();
        stage.close();
    }

    /**
     * Helper class cho color option
     */
    private static class ColorOption {
        final String name;
        final String hex;

        ColorOption(String name, String hex) {
            this.name = name;
            this.hex = hex;
        }
    }
}