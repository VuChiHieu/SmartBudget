# 💰 SmartBudget - Personal Finance Management Application

## 📋 Mô tả

SmartBudget là ứng dụng quản lý tài chính cá nhân được xây dựng bằng JavaFX 17, giúp người dùng theo dõi thu chi, lập ngân sách, và phân tích tài chính một cách dễ dàng.

## ✨ Tính năng

- 🔐 **Xác thực người dùng**: Đăng ký, đăng nhập với mã hóa BCrypt
- 💵 **Quản lý giao dịch**: Thêm, sửa, xóa các khoản thu/chi
- 📊 **Dashboard**: Xem tổng quan tài chính
- 🏷️ **Danh mục**: Tùy chỉnh danh mục thu/chi
- 🔄 **Giao dịch định kỳ**: Tự động tạo giao dịch lặp lại
- 💰 **Ngân sách**: Thiết lập và theo dõi ngân sách
- 📈 **Thống kê**: Biểu đồ và phân tích chi tiêu
- 📄 **Báo cáo**: Xuất báo cáo PDF

## 🛠️ Công nghệ sử dụng

- **Java**: JDK 17
- **JavaFX**: 17.0.2
- **Database**: SQLite 3.50.3.0
- **Build Tool**: Maven 3.x
- **Mã hóa**: BCrypt (jBCrypt 0.4)
- **PDF**: iText 7.2.5
- **JSON**: Gson 2.10.1
- **Email**: JavaMail 1.6.2

---

## 📦 Yêu cầu hệ thống

### Cho người dùng cuối (chạy .exe):
- ✅ Windows 10/11 (64-bit)
- ✅ **KHÔNG CẦN** cài đặt Java
- ✅ Tối thiểu 100MB dung lượng trống
- ✅ RAM: 512MB

### Cho developer (build từ source):
- ✅ JDK 17 trở lên
- ✅ Maven 3.6+
- ✅ IntelliJ IDEA (khuyên dùng) hoặc Eclipse
- ✅ WiX Toolset 3.x (để build .exe installer)

---

## 🚀 Hướng dẫn cài đặt cho người dùng

### Cách 1: Cài đặt từ file .exe (Khuyên dùng)

1. **Tải file cài đặt:**
    - Download `SmartBudget-1.0.0.exe`

2. **Chạy installer:**
    - Double-click file `.exe`
    - Chọn thư mục cài đặt (hoặc để mặc định)
    - Nhấn **Install**

3. **Khởi chạy ứng dụng:**
    - Tìm **SmartBudget** trong Start Menu
    - Hoặc click shortcut trên Desktop

4. **Lưu ý:**
    - Database sẽ được tạo tự động tại: `C:\Users\[tên-user]\.smartbudget\`
    - Dữ liệu của mỗi user Windows được lưu riêng biệt

---

## 💻 Hướng dẫn Build từ Source Code

### Bước 1: Cài đặt môi trường

#### 1.1. Cài đặt JDK 17
```bash
# Kiểm tra Java version
java -version
# Phải hiển thị: openjdk version "17.x.x"
```

**Download:** https://adoptium.net/temurin/releases/?version=17

#### 1.2. Cài đặt Maven
```bash
# Kiểm tra Maven
mvn -version
# Phải hiển thị: Apache Maven 3.x.x
```

**Download:** https://maven.apache.org/download.cgi

#### 1.3. Cài đặt WiX Toolset (Để build .exe)
- Download: https://github.com/wixtoolset/wix3/releases
- Tải file: `wix314.exe` (hoặc version mới nhất 3.x)
- Cài đặt và thêm vào PATH: `C:\Program Files (x86)\WiX Toolset v3.14\bin`

```bash
# Kiểm tra WiX
jpackage --version
# Phải hiển thị: 17.x.x
```

---

### Bước 2: Clone project

```bash
git clone https://github.com/yourusername/SmartBudget.git
cd SmartBudget
```

Hoặc giải nén file ZIP source code.

---

### Bước 3: Build project

#### 3.1. Clean và compile
```bash
mvn clean compile
```

#### 3.2. Chạy ứng dụng (để test)
```bash
mvn javafx:run
```

Nếu app hiện lên → Code OK!

#### 3.3. Build file JAR
```bash
mvn clean package
```

**Kết quả:**
- `target/SmartBudget-1.0.0.jar` (shaded JAR)
- `target/libs/` (chứa tất cả dependencies)

#### 3.4. Build file .exe installer
```bash
mvn clean install
```

**Quá trình build (~2-5 phút):**
1. Compile Java code
2. Bundle dependencies
3. Copy JARs vào `target/libs/`
4. jpackage tạo runtime image
5. WiX tạo .exe installer

**Kết quả:**
```
target/installer/SmartBudget-1.0.0.exe
```

---

### Bước 4: Test ứng dụng

#### Test file JAR:
```bash
cd target/libs
java --module-path "javafx-controls-17.0.2-win.jar;javafx-fxml-17.0.2-win.jar;javafx-graphics-17.0.2-win.jar;javafx-base-17.0.2-win.jar" --add-modules javafx.controls,javafx.fxml -jar SmartBudget-1.0.0.jar
```

#### Test file .exe:
1. Double-click `SmartBudget-1.0.0.exe`
2. Cài đặt vào `C:\Program Files\SmartBudget`
3. Chạy từ Start Menu

---

## 🐛 Xử lý lỗi thường gặp

### Lỗi 1: "JavaFX runtime components are missing"
**Nguyên nhân:** Thiếu JavaFX jars

**Giải pháp:**
```bash
mvn clean install -U
```

### Lỗi 2: "Can not find WiX tools"
**Nguyên nhân:** Chưa cài WiX Toolset

**Giải pháp:**
1. Cài WiX Toolset 3.x
2. Thêm vào PATH
3. Restart terminal

### Lỗi 3: "Module javafx.base not found"
**Nguyên nhân:** Config sai trong pom.xml

**Giải pháp:** Kiểm tra `<javaOptions>` trong jpackage plugin đã đúng chưa

### Lỗi 4: App không mở sau khi cài đặt
**Nguyên nhân:** Database path hoặc JavaFX config sai

**Giải pháp:**
```bash
cd "C:\Program Files\SmartBudget"
.\SmartBudget.exe > log.txt 2>&1
```
Xem file `log.txt` để debug

---

## 📁 Cấu trúc project

```
SmartBudget/
├── src/
│   ├── main/
│   │   ├── java/
│   │   │   └── com/smartbudget/
│   │   │       ├── Main.java              # Entry point
│   │   │       ├── controller/            # JavaFX Controllers
│   │   │       ├── dao/                   # Database Access Objects
│   │   │       │   └── DatabaseConnection.java
│   │   │       ├── model/                 # Data models
│   │   │       ├── service/               # Business logic
│   │   │       └── util/                  # Utilities
│   │   └── resources/
│   │       ├── fxml/                      # JavaFX layouts
│   │       ├── css/                       # Stylesheets
│   │       └── images/                    # Icons, images
├── database/
│   └── smartbudget.db                     # Database template
├── target/
│   ├── libs/                              # Dependencies
│   └── installer/
│       └── SmartBudget-1.0.0.exe         # Final installer
├── pom.xml                                # Maven config
└── README.md
```

---

## 🔧 Cấu hình Maven (pom.xml)

### Các plugin chính:

1. **maven-compiler-plugin**: Compile Java 17
2. **javafx-maven-plugin**: Chạy JavaFX app
3. **maven-shade-plugin**: Bundle dependencies (trừ JavaFX)
4. **maven-dependency-plugin**: Copy dependencies vào libs/
5. **maven-antrun-plugin**: Copy main JAR vào libs/
6. **jpackage-maven-plugin**: Tạo .exe installer

### Cấu hình quan trọng:

```xml
<!-- JavaFX module path - CHỈ trỏ đến JavaFX JARs -->
<javaOptions>
    <option>--module-path</option>
    <option>$APPDIR/javafx-controls-17.0.2-win.jar;$APPDIR/javafx-fxml-17.0.2-win.jar;$APPDIR/javafx-graphics-17.0.2-win.jar;$APPDIR/javafx-base-17.0.2-win.jar</option>
    <option>--add-modules</option>
    <option>javafx.controls,javafx.fxml</option>
</javaOptions>
```

---

## 📝 Database Schema

App sử dụng SQLite với 12 bảng chính:

- **User**: Thông tin người dùng
- **Category**: Danh mục thu/chi
- **Transaction**: Giao dịch
- **RecurringTransaction**: Giao dịch định kỳ
- **Budget**: Ngân sách
- **Notification**: Thông báo
- **UserSettings**: Cài đặt người dùng
- **BackupHistory**: Lịch sử backup
- **PasswordReset**: Reset mật khẩu
- **AuditLog**: Log hoạt động
- **SecurityQuestion**: Câu hỏi bảo mật
- **UserSecurityAnswer**: Câu trả lời bảo mật

**Database location:**
- Dev mode: `database/smartbudget.db`
- Production: `C:\Users\[user]\.smartbudget\smartbudget.db`

---

## 🔐 Bảo mật

- ✅ Mật khẩu được hash bằng BCrypt
- ✅ Session management
- ✅ SQL Injection protection (PreparedStatement)
- ✅ Database foreign keys enabled
- ✅ Audit log cho các thay đổi quan trọng

---

## 🚢 Deployment

### Phân phối cho người dùng:

1. **Build release version:**
```bash
mvn clean install
```

2. **File cần gửi:**
    - `SmartBudget-1.0.0.exe` (~50-80MB)

3. **Hướng dẫn cài đặt:**
    - Double-click file .exe
    - Chọn thư mục cài đặt
    - Nhấn Install
    - Chạy từ Start Menu

### Update version mới:

1. Đổi version trong `pom.xml`:
```xml
<version>1.0.1</version>
```

2. Build lại:
```bash
mvn clean install
```

3. File mới: `SmartBudget-1.0.1.exe`

---

## 📊 Roadmap

- [x] Phase 1: Core Setup
- [x] Phase 2: Authentication
- [x] Phase 3: Dashboard & Transaction (40%)
- [ ] Phase 4: Recurring Transaction
- [ ] Phase 5: Budget Management
- [ ] Phase 6: Statistics & Charts
- [ ] Phase 7: Reports & Backup
- [ ] Phase 8: Settings & Theme
- [ ] Phase 9: Advanced Features
- [x] Phase 10: Build & Deploy

---

## 🤝 Đóng góp

Dự án này là đồ án thực tế môn Công nghệ phần mềm. Mọi đóng góp và feedback đều được hoan nghênh!

---

## 👥 Nhóm thực hiện

| STT | Họ và tên                | MSSV | 
|:---:|:-------------------------|:-----|
| 1 | **Vũ Chí Hiếu**          | 070205008865 |
| 2 | **Phạm Nhật Huy**        | 070205010593 | 
| 3 | **Hà Ngọc Hiếu**         | 070205002579 | 
| 4 | **Nguyễn Thúc Gia Khôi** | [068205002184 | 

---

## Lời cảm ơn

- **JavaFX**: Framework UI
- **SQLite**: Database engine
- **Maven**: Build automation
- **jpackage**: Native packaging
- **WiX Toolset**: Windows installer

---

**Phát triển bởi:** Nhóm 3 - Đồ án môn Công nghệ phần mềm 2025

**Version:** 1.0.0 | **Build date:** December 2025