package com.hrmgmt.tools;

import com.hrmgmt.config.DatabaseConnection;
import com.hrmgmt.dao.ForeignKeyConstraintException;
import com.hrmgmt.model.DashboardStats;
import com.hrmgmt.model.Department;
import com.hrmgmt.model.Employee;
import com.hrmgmt.model.Position;
import com.hrmgmt.model.SalaryRecord;
import com.hrmgmt.model.User;
import com.hrmgmt.service.AuthService;
import com.hrmgmt.service.DepartmentService;
import com.hrmgmt.service.EmployeeService;
import com.hrmgmt.service.PositionService;
import com.hrmgmt.service.SalaryService;
import com.hrmgmt.service.StatsService;
import com.hrmgmt.util.ValidationException;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/** Kiểm thử tự động toàn bộ CSDL, DAO, Service, công thức tính lương và xuất CSV. */
public class VerifySystemRunner {

    public static void main(String[] args) throws Exception {
        System.out.println("=== KIỂM THỬ HỆ THỐNG QUẢN LÝ NHÂN SỰ ===");
        DatabaseConnection.testConnection();
        System.out.println("[PASS] Kết nối SQL Server: " + DatabaseConnection.describeTarget());

        // 1. AuthService
        AuthService auth = new AuthService();
        User admin = auth.login("admin", "123456");
        assertTrue("ADMIN".equals(admin.getRole()), "admin role must be ADMIN");
        try {
            auth.login("admin", "wrong");
            throw new AssertionError("Sai mật khẩu phải ném ValidationException");
        } catch (ValidationException expected) {
            System.out.println("[PASS] AuthService đăng nhập đúng & từ chối sai mật khẩu");
        }

        // 2. Stats & Seed counts
        StatsService statsService = new StatsService();
        DashboardStats stats = statsService.loadStats();
        assertTrue(stats.getTotalDepartments() >= 5, "Seed >= 5 departments");
        assertTrue(stats.getTotalPositions() >= 6, "Seed >= 6 positions");
        assertTrue(stats.getTotalEmployees() >= 12, "Seed >= 12 employees");
        System.out.println("[PASS] Dữ liệu mẫu: " + stats.getTotalEmployees() + " nhân viên, "
                + stats.getTotalDepartments() + " phòng ban, " + stats.getTotalPositions() + " chức vụ");

        // 3. Department & Position CRUD + FK protection
        DepartmentService deptService = new DepartmentService();
        PositionService posService = new PositionService();
        deptService.add("PB99", "Phòng Kiểm thử Tạm", "0243999888", "Mô tả tạm");
        List<Department> foundDept = deptService.search("Kiểm thử Tạm");
        assertTrue(foundDept.size() == 1, "Search department PB99");
        assertTrue(deptService.update("PB99", "Phòng Kiểm thử Đã Sửa", "0243999777", "Đã cập nhật"), "Update PB99");
        try {
            deptService.delete("PB04");
            throw new AssertionError("Không được xóa phòng ban đang có nhân viên");
        } catch (ForeignKeyConstraintException expected) {
            System.out.println("[PASS] Chặn xóa phòng ban PB04 đang có nhân viên");
        }

        posService.add("CV99", "Chức vụ Tạm", "12000000", "1000000");
        assertTrue(posService.search("CV99").size() == 1, "Search position CV99");
        assertTrue(posService.update("CV99", "Chức vụ Đã Sửa", "13000000", "1500000"), "Update CV99");

        // 4. Employee CRUD + Validation + Search + CSV
        EmployeeService empService = new EmployeeService();
        try {
            empService.add("NV999", "Test Underage", "01/01/2015", "Nam", "0912345999",
                    "test@hubttech.vn", "Hà Nội", "01/01/2026", "PB99", "CV99", "Đang làm việc");
            throw new AssertionError("Nhân viên < 18 tuổi phải bị từ chối");
        } catch (ValidationException expected) {
            // expected
        }
        empService.add("NV999", "Nguyễn Kiểm Thử", "15/05/1996", "Nam", "0988777666",
                "kiemthu@hubttech.vn", "Hà Nội", "01/06/2024", "PB99", "CV99", "Đang làm việc");
        List<Employee> foundEmp = empService.search("NV999", "PB99", "CV99", "Đang làm việc", "EMP_ID");
        assertTrue(foundEmp.size() == 1, "Search NV999");
        assertTrue(empService.update("NV999", "Nguyễn Kiểm Thử Updated", "15/05/1996", "Nam", "0988777555",
                "kiemthu2@hubttech.vn", "TP.HCM", "01/06/2024", "PB99", "CV99", "Đang làm việc"), "Update NV999");
        System.out.println("[PASS] EmployeeService Thêm / Tìm kiếm / Lọc / Sửa / Validate hợp lệ");

        // 5. Salary formula, CRUD, CSV Export
        BigDecimal expectedNet = SalaryRecord.calculateNetSalary(
                new BigDecimal("15000000"), new BigDecimal("1200000"),
                26, new BigDecimal("4"), new BigDecimal("500000"), new BigDecimal("100000"));
        assertTrue(expectedNet.compareTo(new BigDecimal("16800000")) == 0,
                "Salary formula expected 16800000, got " + expectedNet);

        SalaryService salaryService = new SalaryService();
        int sid = salaryService.add("NV999", 11, 2026, "26", "4", "500000", "100000", "Kiểm thử lương");
        assertTrue(sid > 0, "Inserted salary id > 0");
        assertTrue(salaryService.update(sid, "NV999", 11, 2026, "25", "2", "300000", "0", "Sửa lương"), "Update salary");

        Path tmpCsv = Files.createTempFile("hrm_verify_", ".csv");
        salaryService.exportCsv(tmpCsv, salaryService.search(11, 2026, null, null));
        byte[] csvBytes = Files.readAllBytes(tmpCsv);
        assertTrue(csvBytes.length > 50 && (csvBytes[0] & 0xFF) == 0xEF, "CSV has UTF-8 BOM and content");
        String csvText = new String(csvBytes, StandardCharsets.UTF_8);
        assertTrue(csvText.contains("Thực lĩnh"), "CSV contains Vietnamese header");
        Files.deleteIfExists(tmpCsv);
        System.out.println("[PASS] SalaryService tính công thức, Thêm/Sửa & Xuất CSV UTF-8 BOM");

        // 6. Cleanup temporary test records so seed data stays clean
        assertTrue(salaryService.delete(sid), "Delete temp salary");
        assertTrue(empService.delete("NV999"), "Delete temp employee");
        assertTrue(posService.delete("CV99"), "Delete temp position");
        assertTrue(deptService.delete("PB99"), "Delete temp department");
        System.out.println("[PASS] Dọn dẹp dữ liệu kiểm thử thành công - CSDL giữ nguyên trạng thái sạch");
        System.out.println("ALL_TESTS_PASSED");
    }

    private static void assertTrue(boolean cond, String message) {
        if (!cond) {
            throw new AssertionError("Assertion failed: " + message);
        }
    }
}
