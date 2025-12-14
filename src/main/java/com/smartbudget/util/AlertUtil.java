package com.smartbudget.util;

import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.TextInputDialog;
import javafx.stage.StageStyle;

import java.util.Optional;

/**
 * Utility class cho việc hiển thị thông báo JavaFX
 */
public class AlertUtil {

    /**
     * Hiển thị thông báo thông tin
     * @param title Tiêu đề
     * @param message Nội dung
     */
    public static void showInfo(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    /**
     * Hiển thị thông báo thành công
     * @param message Nội dung
     */
    public static void showSuccess(String message) {
        showInfo("Thành công", message);
    }
    public static void showSuccess(String title, String message) {
        showInfo(title, message);
    }


    /**
     * Hiển thị thông báo lỗi
     * @param title Tiêu đề
     * @param message Nội dung
     */
    public static void showError(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    /**
     * Hiển thị thông báo lỗi (tiêu đề mặc định)
     * @param message Nội dung
     */
    public static void showError(String message) {
        showError("Lỗi", message);
    }

    /**
     * Hiển thị cảnh báo
     * @param title Tiêu đề
     * @param message Nội dung
     */
    public static void showWarning(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.WARNING);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    /**
     * Hiển thị cảnh báo (tiêu đề mặc định)
     * @param message Nội dung
     */
    public static void showWarning(String message) {
        showWarning("Cảnh báo", message);
    }

    /**
     * Hiển thị hộp thoại xác nhận (Yes/No)
     * @param title Tiêu đề
     * @param message Nội dung
     * @return true nếu người dùng chọn OK/Yes
     */
    public static boolean showConfirmation(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);

        Optional<ButtonType> result = alert.showAndWait();
        return result.isPresent() && result.get() == ButtonType.OK;
    }

    /**
     * Hiển thị hộp thoại xác nhận với custom buttons
     * @param title Tiêu đề
     * @param message Nội dung
     * @param buttons Các nút tùy chỉnh
     * @return ButtonType được chọn
     */
    public static Optional<ButtonType> showConfirmation(String title, String message, ButtonType... buttons) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.getButtonTypes().setAll(buttons);

        return alert.showAndWait();
    }

    /**
     * Hiển thị hộp thoại xác nhận xóa
     * @param itemName Tên item cần xóa
     * @return true nếu xác nhận xóa
     */
    public static boolean showDeleteConfirmation(String itemName) {
        return showConfirmation(
                "Xác nhận xóa",
                "Bạn có chắc chắn muốn xóa \"" + itemName + "\"?\nHành động này không thể hoàn tác."
        );
    }

    /**
     * Hiển thị hộp thoại nhập văn bản
     * @param title Tiêu đề
     * @param header Header text
     * @param defaultValue Giá trị mặc định
     * @return Văn bản nhập vào hoặc null nếu hủy
     */
    public static String showInputDialog(String title, String header, String defaultValue) {
        TextInputDialog dialog = new TextInputDialog(defaultValue);
        dialog.setTitle(title);
        dialog.setHeaderText(header);
        dialog.setContentText("Nhập:");

        Optional<String> result = dialog.showAndWait();
        return result.orElse(null);
    }

    /**
     * Hiển thị hộp thoại nhập văn bản (không có giá trị mặc định)
     */
    public static String showInputDialog(String title, String header) {
        return showInputDialog(title, header, "");
    }

    /**
     * Hiển thị thông báo với Exception details
     * @param title Tiêu đề
     * @param message Nội dung
     * @param exception Exception
     */
    public static void showException(String title, String message, Exception exception) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(message);
        alert.setContentText(exception.getMessage());

        // Thêm stack trace vào expandable content
        java.io.StringWriter sw = new java.io.StringWriter();
        java.io.PrintWriter pw = new java.io.PrintWriter(sw);
        exception.printStackTrace(pw);

        javafx.scene.control.TextArea textArea = new javafx.scene.control.TextArea(sw.toString());
        textArea.setEditable(false);
        textArea.setWrapText(true);
        textArea.setMaxWidth(Double.MAX_VALUE);
        textArea.setMaxHeight(Double.MAX_VALUE);

        javafx.scene.layout.GridPane.setVgrow(textArea, javafx.scene.layout.Priority.ALWAYS);
        javafx.scene.layout.GridPane.setHgrow(textArea, javafx.scene.layout.Priority.ALWAYS);

        javafx.scene.layout.GridPane expContent = new javafx.scene.layout.GridPane();
        expContent.setMaxWidth(Double.MAX_VALUE);
        expContent.add(new javafx.scene.control.Label("Chi tiết lỗi:"), 0, 0);
        expContent.add(textArea, 0, 1);

        alert.getDialogPane().setExpandableContent(expContent);
        alert.showAndWait();
    }

    /**
     * Hiển thị loading dialog (không có nút)
     * @param message Nội dung
     * @return Alert instance (để có thể close sau)
     */
    public static Alert showLoading(String message) {
        Alert alert = new Alert(Alert.AlertType.NONE);
        alert.setTitle("Đang xử lý");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.initStyle(StageStyle.UTILITY);
        alert.show();
        return alert;
    }

    /**
     * Đóng loading dialog
     * @param alert Alert instance từ showLoading()
     */
    public static void closeLoading(Alert alert) {
        if (alert != null) {
            alert.close();
        }
    }

    /**
     * Hiển thị thông báo validation lỗi
     * @param errors Danh sách lỗi
     */
    public static void showValidationErrors(java.util.List<String> errors) {
        if (errors.isEmpty()) return;

        StringBuilder message = new StringBuilder("Vui lòng kiểm tra lại:\n\n");
        for (int i = 0; i < errors.size(); i++) {
            message.append(i + 1).append(". ").append(errors.get(i)).append("\n");
        }

        showError("Lỗi nhập liệu", message.toString());
    }
}