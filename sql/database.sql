/* =====================================================================
   PHẦN MỀM QUẢN LÝ NHÂN SỰ - SCRIPT KHỞI TẠO CSDL (Microsoft SQL Server)
   Đồ án môn học: Đồ án phần mềm Java - Khoa CNTT (HUBT)
   Script chạy lại nhiều lần an toàn: xóa View/Bảng cũ theo thứ tự khóa ngoại rồi tạo lại.
   ===================================================================== */

IF DB_ID('HRManagement') IS NULL
    CREATE DATABASE HRManagement;
GO

USE HRManagement;
GO

/* ---------- Xóa View và Bảng cũ theo thứ tự phụ thuộc ---------- */
IF OBJECT_ID('dbo.vw_payroll_detail', 'V') IS NOT NULL
    DROP VIEW dbo.vw_payroll_detail;
GO
IF OBJECT_ID('dbo.vw_employee_detail', 'V') IS NOT NULL
    DROP VIEW dbo.vw_employee_detail;
GO

IF OBJECT_ID('dbo.salaries', 'U') IS NOT NULL
    DROP TABLE dbo.salaries;
IF OBJECT_ID('dbo.employees', 'U') IS NOT NULL
    DROP TABLE dbo.employees;
IF OBJECT_ID('dbo.positions', 'U') IS NOT NULL
    DROP TABLE dbo.positions;
IF OBJECT_ID('dbo.departments', 'U') IS NOT NULL
    DROP TABLE dbo.departments;
IF OBJECT_ID('dbo.users', 'U') IS NOT NULL
    DROP TABLE dbo.users;
GO

/* ---------- 1. Bảng Tài khoản người dùng (users) ---------- */
CREATE TABLE dbo.users (
    user_id   INT IDENTITY(1,1) PRIMARY KEY,
    username  VARCHAR(50)   NOT NULL UNIQUE,
    password  VARCHAR(100)  NOT NULL,
    full_name NVARCHAR(100) NOT NULL,
    role      VARCHAR(20)   NOT NULL,
    active    BIT           NOT NULL DEFAULT 1,
    CONSTRAINT CK_users_role CHECK (role IN ('ADMIN', 'HR'))
);
GO

/* ---------- 2. Bảng Phòng ban (departments) ---------- */
CREATE TABLE dbo.departments (
    dept_id     VARCHAR(20)   NOT NULL PRIMARY KEY,
    dept_name   NVARCHAR(100) NOT NULL UNIQUE,
    phone       VARCHAR(15)   NULL,
    description NVARCHAR(255) NULL
);
GO

/* ---------- 3. Bảng Chức vụ (positions) ---------- */
CREATE TABLE dbo.positions (
    pos_id      VARCHAR(20)   NOT NULL PRIMARY KEY,
    pos_name    NVARCHAR(100) NOT NULL UNIQUE,
    base_salary DECIMAL(15,2) NOT NULL,
    allowance   DECIMAL(15,2) NOT NULL DEFAULT 0,
    CONSTRAINT CK_positions_base_salary CHECK (base_salary >= 0),
    CONSTRAINT CK_positions_allowance   CHECK (allowance >= 0)
);
GO

/* ---------- 4. Bảng Nhân viên (employees) ---------- */
CREATE TABLE dbo.employees (
    emp_id    VARCHAR(20)   NOT NULL PRIMARY KEY,
    full_name NVARCHAR(100) NOT NULL,
    dob       DATE          NOT NULL,
    gender    NVARCHAR(10)  NOT NULL,
    phone     VARCHAR(15)   NOT NULL,
    email     VARCHAR(100)  NOT NULL,
    address   NVARCHAR(255) NOT NULL,
    hire_date DATE          NOT NULL,
    dept_id   VARCHAR(20)   NOT NULL,
    pos_id    VARCHAR(20)   NOT NULL,
    status    NVARCHAR(30)  NOT NULL DEFAULT N'Đang làm việc',
    CONSTRAINT CK_employees_gender CHECK (gender IN (N'Nam', N'Nữ', N'Khác')),
    CONSTRAINT CK_employees_status CHECK (status IN (N'Đang làm việc', N'Tạm nghỉ', N'Đã nghỉ việc')),
    CONSTRAINT FK_employees_departments FOREIGN KEY (dept_id)
        REFERENCES dbo.departments(dept_id) ON UPDATE CASCADE ON DELETE NO ACTION,
    CONSTRAINT FK_employees_positions FOREIGN KEY (pos_id)
        REFERENCES dbo.positions(pos_id) ON UPDATE CASCADE ON DELETE NO ACTION
);
GO

CREATE INDEX IX_employees_dept_id ON dbo.employees(dept_id);
CREATE INDEX IX_employees_pos_id  ON dbo.employees(pos_id);
GO

/* ---------- 5. Bảng Chấm công & Lương tháng (salaries) ---------- */
CREATE TABLE dbo.salaries (
    salary_id      INT IDENTITY(1,1) PRIMARY KEY,
    emp_id         VARCHAR(20)   NOT NULL,
    [month]        INT           NOT NULL,
    [year]         INT           NOT NULL,
    work_days      INT           NOT NULL,
    overtime_hours DECIMAL(5,1)  NOT NULL DEFAULT 0,
    base_salary    DECIMAL(15,2) NOT NULL,
    allowance      DECIMAL(15,2) NOT NULL DEFAULT 0,
    bonus          DECIMAL(15,2) NOT NULL DEFAULT 0,
    deduction      DECIMAL(15,2) NOT NULL DEFAULT 0,
    net_salary     DECIMAL(15,2) NOT NULL,
    note           NVARCHAR(255) NULL,
    CONSTRAINT UQ_salaries_emp_period UNIQUE (emp_id, [month], [year]),
    CONSTRAINT CK_salaries_month     CHECK ([month] BETWEEN 1 AND 12),
    CONSTRAINT CK_salaries_year      CHECK ([year] BETWEEN 2020 AND 2100),
    CONSTRAINT CK_salaries_work_days CHECK (work_days BETWEEN 0 AND 31),
    CONSTRAINT CK_salaries_overtime  CHECK (overtime_hours >= 0 AND overtime_hours <= 200),
    CONSTRAINT CK_salaries_money     CHECK (base_salary >= 0 AND allowance >= 0 AND bonus >= 0 AND deduction >= 0 AND net_salary >= 0),
    CONSTRAINT FK_salaries_employees FOREIGN KEY (emp_id)
        REFERENCES dbo.employees(emp_id) ON UPDATE CASCADE ON DELETE CASCADE
);
GO

CREATE INDEX IX_salaries_period ON dbo.salaries([year], [month]);
GO

/* ---------- View tổng hợp chi tiết nhân sự ---------- */
CREATE VIEW dbo.vw_employee_detail AS
SELECT
    e.emp_id,
    e.full_name,
    e.dob,
    e.gender,
    e.phone,
    e.email,
    e.address,
    e.hire_date,
    e.dept_id,
    d.dept_name,
    e.pos_id,
    p.pos_name,
    p.base_salary,
    p.allowance,
    e.status
FROM dbo.employees e
INNER JOIN dbo.departments d ON e.dept_id = d.dept_id
INNER JOIN dbo.positions p ON e.pos_id = p.pos_id;
GO

/* ---------- View tổng hợp chi tiết bảng lương ---------- */
CREATE VIEW dbo.vw_payroll_detail AS
SELECT
    s.salary_id,
    s.emp_id,
    e.full_name,
    e.dept_id,
    d.dept_name,
    e.pos_id,
    p.pos_name,
    s.[month],
    s.[year],
    s.work_days,
    s.overtime_hours,
    s.base_salary,
    s.allowance,
    s.bonus,
    s.deduction,
    s.net_salary,
    s.note
FROM dbo.salaries s
INNER JOIN dbo.employees e ON s.emp_id = e.emp_id
INNER JOIN dbo.departments d ON e.dept_id = d.dept_id
INNER JOIN dbo.positions p ON e.pos_id = p.pos_id;
GO

/* ---------- Dữ liệu mẫu: 3 tài khoản ---------- */
INSERT INTO dbo.users (username, password, full_name, role, active) VALUES
('admin', '123456', N'Nguyễn Quản Trị', 'ADMIN', 1),
('hr01',  '123456', N'Trần Thu Hà',     'HR',    1),
('hr02',  '123456', N'Lê Minh Tuấn',    'HR',    1);
GO

/* ---------- Dữ liệu mẫu: 5 phòng ban ---------- */
INSERT INTO dbo.departments (dept_id, dept_name, phone, description) VALUES
('PB01', N'Ban Giám đốc',               '0243811001', N'Điều hành chiến lược và phê duyệt ngân sách công ty'),
('PB02', N'Phòng Hành chính - Nhân sự', '0243811002', N'Tuyển dụng, quản lý hồ sơ, chấm công và tính lương'),
('PB03', N'Phòng Tài chính - Kế toán',  '0243811003', N'Kế toán tổng hợp, thanh toán lương và kiểm soát chi phí'),
('PB04', N'Phòng Kỹ thuật - Phần mềm',  '0243811004', N'Phân tích, lập trình, kiểm thử và vận hành hệ thống'),
('PB05', N'Phòng Kinh doanh - CSKH',    '0243811005', N'Tư vấn giải pháp, phát triển khách hàng doanh nghiệp');
GO

/* ---------- Dữ liệu mẫu: 6 chức vụ ---------- */
INSERT INTO dbo.positions (pos_id, pos_name, base_salary, allowance) VALUES
('CV01', N'Giám đốc',               28000000, 5000000),
('CV02', N'Trưởng phòng',           20000000, 3000000),
('CV03', N'Phó phòng',              16500000, 2000000),
('CV04', N'Kỹ sư Phần mềm',         15000000, 1200000),
('CV05', N'Chuyên viên Hành chính', 11000000, 1000000),
('CV06', N'Nhân viên Kinh doanh',   10500000, 1500000);
GO

/* ---------- Dữ liệu mẫu: 12 nhân viên ---------- */
INSERT INTO dbo.employees (emp_id, full_name, dob, gender, phone, email, address, hire_date, dept_id, pos_id, status) VALUES
('NV001', N'Nguyễn Hoàng Minh',  '1988-04-12', N'Nam', N'0912345001', 'minh.nh@hubttech.vn',  N'Số 18 Hai Bà Trưng, Hoàn Kiếm, Hà Nội',    '2020-03-01', 'PB01', 'CV01', N'Đang làm việc'),
('NV002', N'Trần Thị Thu Hà',    '1993-08-21', N'Nữ',  N'0912345002', 'ha.ttt@hubttech.vn',   N'Số 45 Minh Khai, Hai Bà Trưng, Hà Nội',    '2021-05-10', 'PB02', 'CV02', N'Đang làm việc'),
('NV003', N'Lê Quang Huy',       '1995-01-17', N'Nam', N'0912345003', 'huy.lq@hubttech.vn',   N'Số 120 Giải Phóng, Đống Đa, Hà Nội',       '2022-02-15', 'PB04', 'CV02', N'Đang làm việc'),
('NV004', N'Phạm Thị Lan Anh',   '1996-11-03', N'Nữ',  N'0912345004', 'anh.ptl@hubttech.vn',  N'Số 72 Lĩnh Nam, Hoàng Mai, Hà Nội',        '2022-07-01', 'PB03', 'CV02', N'Đang làm việc'),
('NV005', N'Vũ Đức Mạnh',        '1997-06-25', N'Nam', N'0912345005', 'manh.vd@hubttech.vn',  N'Số 29 Vĩnh Tuy, Hai Bà Trưng, Hà Nội',     '2023-01-09', 'PB04', 'CV04', N'Đang làm việc'),
('NV006', N'Đỗ Ngọc Mai',        '1998-03-19', N'Nữ',  N'0912345006', 'mai.dn@hubttech.vn',   N'Số 88 Trương Định, Hoàng Mai, Hà Nội',     '2023-04-18', 'PB04', 'CV04', N'Đang làm việc'),
('NV007', N'Hoàng Gia Bảo',      '1999-09-08', N'Nam', N'0912345007', 'bao.hg@hubttech.vn',   N'Số 15 Nguyễn Trãi, Thanh Xuân, Hà Nội',    '2023-09-04', 'PB04', 'CV04', N'Đang làm việc'),
('NV008', N'Bùi Thị Thanh Thảo', '1997-12-14', N'Nữ',  N'0912345008', 'thao.btt@hubttech.vn', N'Số 64 Kim Ngưu, Hai Bà Trưng, Hà Nội',     '2023-11-20', 'PB02', 'CV05', N'Đang làm việc'),
('NV009', N'Đặng Quốc Việt',     '1994-05-30', N'Nam', N'0912345009', 'viet.dq@hubttech.vn',  N'Số 103 Cầu Giấy, Cầu Giấy, Hà Nội',        '2022-08-12', 'PB05', 'CV03', N'Đang làm việc'),
('NV010', N'Ngô Thị Phương',     '2000-02-22', N'Nữ',  N'0912345010', 'phuong.nt@hubttech.vn',N'Số 51 Bạch Mai, Hai Bà Trưng, Hà Nội',     '2024-03-11', 'PB05', 'CV06', N'Đang làm việc'),
('NV011', N'Tạ Minh Khôi',       '1998-07-11', N'Nam', N'0912345011', 'khoi.tm@hubttech.vn',  N'Số 14 Phố Huế, Hoàn Kiếm, Hà Nội',         '2024-06-03', 'PB03', 'CV05', N'Đang làm việc'),
('NV012', N'Chu Khánh Linh',     '1999-10-28', N'Nữ',  N'0912345012', 'linh.ck@hubttech.vn',  N'Số 90 Nguyễn Văn Cừ, Long Biên, Hà Nội',   '2024-01-15', 'PB05', 'CV06', N'Tạm nghỉ');
GO

/* ---------- Dữ liệu mẫu: 22 bản ghi bảng lương (Tháng 10/2026 & 11/2026) ----------
   Công thức: net_salary = ROUND((base_salary / 26.0 * work_days) + allowance + (overtime_hours * 50000) + bonus - deduction, 0)
*/
INSERT INTO dbo.salaries (emp_id, [month], [year], work_days, overtime_hours, base_salary, allowance, bonus, deduction, net_salary, note) VALUES
-- Tháng 10/2026 (11 nhân viên đang làm việc)
('NV001', 10, 2026, 26, 0.0,  28000000, 5000000, 2000000, 0,      35000000, N'Hoàn thành chỉ tiêu điều hành Q4'),
('NV002', 10, 2026, 26, 4.0,  20000000, 3000000, 500000,  0,      23700000, N'Tuyển dụng đủ chỉ tiêu tháng 10'),
('NV003', 10, 2026, 26, 8.0,  20000000, 3000000, 1500000, 0,      24900000, N'Bàn giao đúng hạn module ERP'),
('NV004', 10, 2026, 25, 2.0,  20000000, 3000000, 500000,  0,      22830769, N'Nghỉ phép 1 ngày có báo trước'),
('NV005', 10, 2026, 26, 10.0, 15000000, 1200000, 1000000, 0,      17700000, N'Trực triển khai cuối tuần'),
('NV006', 10, 2026, 26, 6.0,  15000000, 1200000, 800000,  0,      17300000, N'Hỗ trợ kiểm thử tích hợp'),
('NV007', 10, 2026, 24, 4.0,  15000000, 1200000, 0,       200000, 15046154, N'Nghỉ 2 ngày, đi muộn 1 buổi'),
('NV008', 10, 2026, 26, 2.0,  11000000, 1000000, 400000,  0,      12500000, N'Hoàn thành đối chiếu công tháng 10'),
('NV009', 10, 2026, 26, 5.0,  16500000, 2000000, 1200000, 0,      19950000, N'Ký mới 3 hợp đồng doanh nghiệp'),
('NV010', 10, 2026, 25, 0.0,  10500000, 1500000, 900000,  0,      12496154, N'Đạt 105% KPI doanh số'),
('NV011', 10, 2026, 26, 3.0,  11000000, 1000000, 300000,  0,      12450000, N'Quyết toán thuế đúng hạn'),

-- Tháng 11/2026 (11 nhân viên đang làm việc)
('NV001', 11, 2026, 26, 0.0,  28000000, 5000000, 3000000, 0,      36000000, N'Thưởng hiệu quả kinh doanh tháng 11'),
('NV002', 11, 2026, 26, 6.0,  20000000, 3000000, 700000,  0,      24000000, N'Tổ chức đào tạo nhân sự mới'),
('NV003', 11, 2026, 26, 12.0, 20000000, 3000000, 2000000, 0,      25600000, N'Go-live hệ thống nội bộ'),
('NV004', 11, 2026, 26, 4.0,  20000000, 3000000, 800000,  0,      24000000, N'Khóa sổ kế toán đúng tiến độ'),
('NV005', 11, 2026, 26, 8.0,  15000000, 1200000, 1200000, 0,      17800000, N'Tối ưu hiệu năng API'),
('NV006', 11, 2026, 25, 4.0,  15000000, 1200000, 500000,  0,      16323077, N'Nghỉ 1 ngày việc riêng'),
('NV007', 11, 2026, 26, 6.0,  15000000, 1200000, 600000,  0,      17100000, N'Hoàn thành module báo cáo'),
('NV008', 11, 2026, 26, 2.0,  11000000, 1000000, 500000,  0,      12600000, N'Cập nhật hồ sơ bảo hiểm xã hội'),
('NV009', 11, 2026, 26, 4.0,  16500000, 2000000, 1500000, 0,      20200000, N'Vượt chỉ tiêu doanh thu 12%'),
('NV010', 11, 2026, 26, 2.0,  10500000, 1500000, 1100000, 0,      13200000, N'Chăm sóc tốt khách hàng VIP'),
('NV011', 11, 2026, 24, 0.0,  11000000, 1000000, 0,       150000, 11003846, N'Nghỉ 2 ngày không phép 0.5 ngày');
GO
