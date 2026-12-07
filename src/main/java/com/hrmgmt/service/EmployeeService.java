package com.hrmgmt.service;

import com.hrmgmt.dao.EmployeeDAO;
import com.hrmgmt.model.Employee;
import com.hrmgmt.util.CsvExportUtil;
import com.hrmgmt.util.DateUtil;
import com.hrmgmt.util.FormatUtil;
import com.hrmgmt.util.ValidationException;
import com.hrmgmt.util.ValidationUtil;

import java.io.IOException;
import java.nio.file.Path;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Dịch vụ nghiệp vụ Quản lý Hồ sơ Nhân sự. */
public class EmployeeService {

    private final EmployeeDAO dao = new EmployeeDAO();

    public List<Employee> findAll() throws SQLException {
        return dao.findAll();
    }

    public List<Employee> findActiveEmployees() throws SQLException {
        return dao.findActiveEmployees();
    }

    public List<Employee> search(String keyword, String deptId, String posId, String status, String sortBy)
            throws SQLException {
        return dao.search(keyword, deptId, posId, status, sortBy);
    }

    public void add(String empId, String fullName, String dobText, String gender, String phone,
                    String email, String address, String hireDateText, String deptId, String posId, String status)
            throws SQLException {
        Employee emp = validate(empId, fullName, dobText, gender, phone, email, address, hireDateText, deptId, posId, status);
        dao.insert(emp);
    }

    public boolean update(String empId, String fullName, String dobText, String gender, String phone,
                          String email, String address, String hireDateText, String deptId, String posId, String status)
            throws SQLException {
        Employee emp = validate(empId, fullName, dobText, gender, phone, email, address, hireDateText, deptId, posId, status);
        return dao.update(emp);
    }

    public boolean delete(String empId) throws SQLException {
        String id = ValidationUtil.requireCode(empId, "Mã nhân viên");
        return dao.delete(id);
    }

    public void exportCsv(Path path, List<Employee> employees) throws IOException {
        String[] headers = {
                "Mã NV", "Họ và tên", "Ngày sinh", "Giới tính", "Số điện thoại",
                "Email", "Địa chỉ", "Ngày vào làm", "Phòng ban", "Chức vụ", "Lương cơ bản", "Trạng thái"
        };
        List<String[]> rows = new ArrayList<>();
        for (Employee e : employees) {
            rows.add(new String[]{
                    e.getEmpId(),
                    e.getFullName(),
                    DateUtil.format(e.getDob()),
                    e.getGender(),
                    e.getPhone(),
                    e.getEmail(),
                    e.getAddress(),
                    DateUtil.format(e.getHireDate()),
                    e.getDeptName(),
                    e.getPosName(),
                    FormatUtil.formatPlainNumber(e.getBaseSalary()),
                    e.getStatus()
            });
        }
        CsvExportUtil.writeCsv(path, headers, rows);
    }

    private Employee validate(String empId, String fullName, String dobText, String gender, String phone,
                              String email, String address, String hireDateText,
                              String deptId, String posId, String status) {
        String id = ValidationUtil.requireCode(empId, "Mã nhân viên");
        String name = ValidationUtil.requireNonBlank(fullName, "Họ và tên");
        LocalDate dob = DateUtil.parse(dobText, "Ngày sinh");
        LocalDate hireDate = DateUtil.parse(hireDateText, "Ngày vào làm");
        ValidationUtil.validateEmployeeDates(dob, hireDate);

        String g = ValidationUtil.requireNonBlank(gender, "Giới tính");
        String ph = ValidationUtil.requirePhone(phone, "Số điện thoại");
        String mail = ValidationUtil.requireEmail(email, "Email");
        String addr = ValidationUtil.requireNonBlank(address, "Địa chỉ");
        if (deptId == null || deptId.isBlank()) {
            throw new ValidationException("Vui lòng chọn Phòng ban.");
        }
        if (posId == null || posId.isBlank()) {
            throw new ValidationException("Vui lòng chọn Chức vụ.");
        }
        String st = ValidationUtil.requireNonBlank(status, "Trạng thái");

        Employee emp = new Employee();
        emp.setEmpId(id);
        emp.setFullName(name);
        emp.setDob(dob);
        emp.setGender(g);
        emp.setPhone(ph);
        emp.setEmail(mail);
        emp.setAddress(addr);
        emp.setHireDate(hireDate);
        emp.setDeptId(deptId);
        emp.setPosId(posId);
        emp.setStatus(st);
        return emp;
    }
}
