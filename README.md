# 💰 SmartBudget - Personal Finance Management Application

[![Version](https://img.shields.io/badge/version-1.0.0-blue.svg)](https://github.com/VuChiHieu/SmartBudget)
[![Java](https://img.shields.io/badge/Java-17-orange.svg)](https://adoptium.net/)
[![JavaFX](https://img.shields.io/badge/JavaFX-17.0.2-green.svg)](https://openjfx.io/)
[![License](https://img.shields.io/badge/license-MIT-green.svg)](LICENSE)

> Ứng dụng quản lý tài chính cá nhân được xây dựng bằng JavaFX 17

---

## 📦 Tải ứng dụng

### 🚀 Phiên bản mới nhất: **v1.0.0** (December 2025)

| Nền tảng | File                  | Kích thước | Link tải      |
|:---------|:----------------------|:-----------|:--------------|
| 🪟 Windows 10/11 (64-bit) | SmartBudget-1.0.1.exe | ~100 MB    | [📥 Tải về](https://drive.google.com/file/d/1Te45eAdY3x1brhl_Phq4O5fn6KN_DFQE/view?usp=sharing) |

> **Lưu ý:** File .exe đã tích hợp sẵn Java Runtime, không cần cài đặt Java!

---

## ✨ Tính năng chính

- 🔐 **Xác thực người dùng**: Đăng ký, đăng nhập an toàn với mã hóa BCrypt
- 💵 **Quản lý giao dịch**: Thêm, sửa, xóa các khoản thu/chi dễ dàng
- 📊 **Dashboard**: Xem tổng quan tài chính trực quan
- 🏷️ **Danh mục**: Tùy chỉnh danh mục thu/chi theo nhu cầu
- 🔄 **Giao dịch định kỳ**: Tự động tạo giao dịch lặp lại
- 💰 **Ngân sách**: Thiết lập và theo dõi ngân sách chi tiêu
- 📈 **Thống kê**: Biểu đồ và phân tích chi tiêu chi tiết
- 📄 **Báo cáo**: Xuất báo cáo PDF chuyên nghiệp

---

## 🚀 Hướng dẫn cài đặt (Dành cho người dùng)

### Bước 1: Tải file cài đặt
- Click vào link **[📥 Tải về]** ở bảng trên
- Trên Google Drive, click nút **Download** ⬇️ (góc trên bên phải)
- Lưu file `SmartBudget-1.0.0.exe` vào máy

### Bước 2: Cài đặt
1. Double-click file `SmartBudget-1.0.0.exe`
2. Chọn thư mục cài đặt (hoặc để mặc định)
3. Nhấn **Install** và đợi ~30 giây
4. Nhấn **Finish**

### Bước 3: Sử dụng
- Tìm **SmartBudget** trong Start Menu
- Hoặc click shortcut trên Desktop
- Đăng ký tài khoản mới và bắt đầu sử dụng!

---

## 💻 Build từ Source Code (Dành cho Developer)

### Yêu cầu:
- ✅ JDK 17+
- ✅ Maven 3.6+
- ✅ WiX Toolset 3.x (để build .exe)

### Các bước:

```bash
# 1. Clone repository
git clone https://github.com/VuChiHieu/SmartBudget.git
cd SmartBudget

# 2. Build project
mvn clean install

# 3. Chạy ứng dụng (để test)
mvn javafx:run

# 4. File .exe sẽ nằm tại:
# target/installer/SmartBudget-1.0.0.exe
```

Chi tiết xem [Hướng dẫn Build](docs/BUILD.md)

---

## 📋 Yêu cầu hệ thống

### Cho người dùng cuối:
- 🪟 Windows 10/11 (64-bit)
- 💾 100 MB dung lượng trống
- 🧠 RAM tối thiểu: 512 MB

### Cho developer:
- ☕ JDK 17 trở lên
- 📦 Maven 3.6+
- 🔧 IntelliJ IDEA hoặc Eclipse
- 🛠️ WiX Toolset 3.x

---

## 🛠️ Công nghệ sử dụng

| Công nghệ | Version | Mục đích |
|:----------|:--------|:---------|
| Java | 17 | Ngôn ngữ lập trình |
| JavaFX | 17.0.2 | Framework UI |
| SQLite | 3.50.3.0 | Database |
| Maven | 3.x | Build tool |
| BCrypt | 0.4 | Mã hóa mật khẩu |
| iText 7 | 7.2.5 | Xuất PDF |
| Gson | 2.10.1 | JSON parsing |

---

## 📁 Cấu trúc Project

```
SmartBudget/
├── src/main/
│   ├── java/com/smartbudget/
│   │   ├── Main.java
│   │   ├── controller/          # JavaFX Controllers
│   │   ├── dao/                 # Database Access
│   │   ├── model/               # Data Models
│   │   ├── service/             # Business Logic
│   │   └── util/                # Utilities
│   └── resources/
│       ├── fxml/                # UI Layouts
│       ├── css/                 # Stylesheets
│       └── images/              # Icons
├── database/
│   └── smartbudget.db           # Database Template
├── docs/                        # Documentation
├── pom.xml                      # Maven Config
└── README.md
```

---

## 👥 Nhóm thực hiện

| STT | Họ và tên            | MSSV |
|:---:|:---------------------|:-----|
| 1 | **Vũ Chí Hiếu**      | 070205008865 | 
| 2 | **Hà Ngọc Hiếu**     | 070205002579 | 
| 3 | **Phạm Nhật Huy**    | 070205010593 | 
| 4 | Nguyễn Thúc Gia khôi | 068205002184 | 

---

## 📞 Liên hệ & Hỗ trợ

- 📧 Email: vuchihieu05@gmail.com
---

## Cảm ơn

Cảm ơn các công nghệ mã nguồn mở: JavaFX, SQLite, Maven, và cộng đồng developers đã hỗ trợ!

---

**Phát triển bởi:** Nhóm SmartBudget - Đồ án Công nghệ phần mềm 2025 ❤️