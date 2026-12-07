# Phần mềm Quản lý Nhân sự (Java Swing + FlatLaf + SQL Server)

Đồ án môn học **Đồ án phần mềm Java** – Khoa Công nghệ Thông tin, Trường Đại học Kinh doanh và Công nghệ Hà Nội (HUBT).

## 1. Tính năng nổi bật (05 Form / Màn hình)
1. **Form Đăng nhập (`LoginFrame`)**: Xác thực từ bảng `dbo.users`, nút Hiện/Ẩn mật khẩu, kiểm tra trạng thái kết nối SQL Server trực tiếp.
2. **Màn hình Chính & Tổng quan (`MainFrame` / `DashboardPanel`)**: 4 thẻ KPI tổng hợp, biểu đồ Java2D phân bố nhân sự theo phòng ban, menu mở từng Form dưới dạng cửa sổ độc lập (`JFrame`), phím tắt `F5` làm mới.
3. **Form Phòng ban & Chức vụ (`DepartmentPositionPanel`)**: Đầy đủ Thêm, Sửa, Xóa, Tìm kiếm; bảo vệ khóa ngoại không cho xóa phòng ban/chức vụ đang có nhân viên.
4. **Form Hồ sơ Nhân sự (`EmployeePanel`)**: Đầy đủ Thêm, Sửa, Xóa, Tìm kiếm theo từ khóa, Lọc theo Phòng ban/Chức vụ/Trạng thái, Sắp xếp, kiểm tra hợp lệ dữ liệu và Xuất Excel (`.csv` UTF-8 BOM).
5. **Form Chấm công & Tính lương (`SalaryPanel`)**: Thêm, Sửa, Xóa, Tìm kiếm theo Tháng/Năm/Phòng ban/Nhân viên; tự động tính lương theo công thức chuẩn, nút **Tính lương nhanh cả tháng** và Xuất bảng lương `.csv`.

**Tài khoản đăng nhập mẫu:**
- Quản trị viên: `admin` / `123456`
- Chuyên viên nhân sự: `hr01` / `123456`

## 2. Cấu trúc thư mục dự án
```text
HRManagement/
├── docs/
│   ├── 1_Thiet_Ke_CSDL_Quan_Ly_Nhan_Su.docx      # File Word nộp đợt Thiết kế CSDL
│   ├── 2_Bao_Cao_Do_An_Java_Quan_Ly_Nhan_Su.docx  # File Word Báo cáo 3 chương (kèm ảnh chạy thật)
│   ├── 3_Cau_Hoi_Bao_Ve_Do_An.md                  # 15 câu hỏi vấn đáp bảo vệ đồ án
│   └── images/                                    # 5 sơ đồ thiết kế + 6 ảnh chụp giao diện thật
├── lib/                                           # flatlaf-3.5.4.jar, mssql-jdbc-12.8.1.jre11.jar
├── scripts/InitDatabase.java                      # Tool nạp sql/database.sql qua JDBC
├── sql/database.sql                               # Script tạo CSDL HRManagement (5 bảng, 2 view, dữ liệu mẫu)
├── src/main/java/com/hrmgmt/
│   ├── Main.java
│   ├── config/DatabaseConnection.java
│   ├── model/  (User, Department, Position, Employee, SalaryRecord, DashboardStats)
│   ├── dao/    (UserDAO, DepartmentDAO, PositionDAO, EmployeeDAO, SalaryDAO, StatsDAO)
│   ├── service/(AuthService, DepartmentService, PositionService, EmployeeService, SalaryService, StatsService)
│   ├── ui/     (LoginFrame, MainFrame, DashboardPanel, DepartmentPositionPanel, EmployeePanel, SalaryPanel)
│   ├── util/   (ValidationUtil, DateUtil, FormatUtil, CsvExportUtil, ValidationException)
│   └── tools/  (VerifySystemRunner, DiagramGenerator, UiScreenshotCapturer, DocxBuilder, GenerateHubtDocs)
├── src/main/resources/db.properties               # Cấu hình SQL Server (localhost:1433, sa/123456)
├── pom.xml
├── init_db.bat                                    # Nạp lại CSDL mẫu vào SQL Server
├── run_app.bat                                    # Chạy nhanh phần mềm trên Windows
└── restart_sql_and_run.bat                        # Khởi động lại SQL Server Express rồi mở phần mềm
```

## 3. Hướng dẫn cài đặt và chạy nhanh
1. Đảm bảo dịch vụ SQL Server đang chạy trên cổng `1433` (user `sa`, password `123456` – chỉnh sửa trong `src/main/resources/db.properties` nếu khác).
2. Nạp cơ sở dữ liệu mẫu:
   - Nháy đúp `init_db.bat` (hoặc mở `sql/database.sql` trong SSMS và nhấn `F5`).
3. Biên dịch & chạy phần mềm:
   - Nháy đúp `run_app.bat`, hoặc chạy lệnh:
     ```bat
     mvn clean package
     java -jar target\hr-management-1.0.0-all.jar
     ```

## 4. Hướng dẫn đẩy mã nguồn lên GitHub để nộp bài trên hệ thống PIT HUBT
- **Cách 1 (Upload trực tiếp trên trình duyệt — nhanh nhất nếu máy chưa cài Git):**
  1. Tạo repository mới trên GitHub (ví dụ `QuanLyNhanSu-Java`).
  2. Chọn **uploading an existing file**, kéo thả thư mục `src/`, `sql/`, `scripts/`, `lib/`, `pom.xml`, `README.md`, `.gitignore`, `run_app.bat`, `init_db.bat` (không cần up `target/`).
  3. Nhấn **Commit changes** rồi copy đường dẫn repo gửi lên LMS.
- **Cách 2 (Dùng Git CLI nếu đã cài Git):**
  ```bash
  git init
  git add .
  git commit -m "Do an Phan mem Quan ly Nhan su Java Swing SQL Server"
  git branch -M main
  git remote add origin https://github.com/<username>/QuanLyNhanSu-Java.git
  git push -u origin main
  ```
