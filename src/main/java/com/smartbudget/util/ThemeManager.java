package com.smartbudget.util;

import javafx.application.Platform;
import javafx.stage.Stage;

import java.util.ArrayList;
import java.util.List;

/**
 * Singleton class quản lý theme cho toàn bộ ứng dụng
 * Áp dụng theme cho TẤT CẢ các cửa sổ đang mở
 */
public class ThemeManager {

    private static ThemeManager instance;
    private String currentTheme = "light";
    private final List<Stage> registeredStages = new ArrayList<>();

    // Private constructor cho Singleton
    private ThemeManager() {}

    /**
     * Lấy instance duy nhất của ThemeManager
     */
    public static ThemeManager getInstance() {
        if (instance == null) {
            instance = new ThemeManager();
        }
        return instance;
    }

    /**
     * Đăng ký một Stage để quản lý theme
     * @param stage Stage cần apply theme
     */
    public void registerStage(Stage stage) {
        if (!registeredStages.contains(stage)) {
            registeredStages.add(stage);

            applyThemeToStage(stage, currentTheme);

            final Stage s = stage;
            stage.setOnCloseRequest(e -> registeredStages.remove(s));

            System.out.println("✅ Stage registered: " + stage.getTitle());
        }
    }

    /**
     * Áp dụng theme cho TOÀN BỘ ứng dụng
     * @param theme "light" hoặc "dark"
     */
    public void applyTheme(String theme) {
        // Sử dụng biến final để có thể dùng trong lambda
        final String selectedTheme = (theme == null || theme.isEmpty()) ? "light" : theme;

        this.currentTheme = selectedTheme;

        Platform.runLater(() -> {
            // Áp dụng cho TẤT CẢ các stage đã đăng ký
            for (Stage stage : new ArrayList<>(registeredStages)) {
                if (stage.isShowing()) {
                    applyThemeToStage(stage, selectedTheme);
                }
            }

            System.out.println("✅ Theme applied to " + registeredStages.size() + " windows: " + selectedTheme);
        });
    }

    /**
     * Áp dụng theme cho một Stage cụ thể
     */
    private void applyThemeToStage(Stage stage, String theme) {
        try {
            if (stage.getScene() == null) return;

            // Xóa tất cả stylesheets cũ
            stage.getScene().getStylesheets().clear();

            // Thêm stylesheet mới
            String cssPath;
            if ("dark".equals(theme)) {
                cssPath = "/com/smartbudget/css/dark-theme.css";
            } else {
                cssPath = "/com/smartbudget/css/light-theme.css";
            }

            var cssUrl = getClass().getResource(cssPath);
            if (cssUrl != null) {
                stage.getScene().getStylesheets().add(cssUrl.toExternalForm());
                System.out.println("  ✓ Theme applied to: " + stage.getTitle());
            } else {
                System.out.println("  ⚠️ CSS not found: " + cssPath);
            }

        } catch (Exception e) {
            System.err.println("❌ Error applying theme to stage: " + e.getMessage());
        }
    }

    /**
     * Lấy theme hiện tại
     */
    public String getCurrentTheme() {
        return currentTheme;
    }

    /**
     * Xóa đăng ký một stage
     */
    public void unregisterStage(Stage stage) {
        registeredStages.remove(stage);
        System.out.println("✅ Stage unregistered: " + stage.getTitle());
    }

    /**
     * Xóa tất cả đăng ký
     */
    public void clear() {
        registeredStages.clear();
        System.out.println("✅ All stages unregistered");
    }
}