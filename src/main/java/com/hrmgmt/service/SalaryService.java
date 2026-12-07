package com.hrmgmt.service;

import com.hrmgmt.dao.EmployeeDAO;
import com.hrmgmt.dao.SalaryDAO;
import com.hrmgmt.model.Employee;
import com.hrmgmt.model.SalaryRecord;
import com.hrmgmt.util.CsvExportUtil;
import com.hrmgmt.util.FormatUtil;
import com.hrmgmt.util.ValidationException;
import com.hrmgmt.util.ValidationUtil;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** Dịch vụ nghiệp vụ Chấm công & Tính lương hàng tháng. */
public class SalaryService {

    private final SalaryDAO salaryDAO = new SalaryDAO();
    private final EmployeeDAO employeeDAO = new EmployeeDAO();

    public List<SalaryRecord> search(Integer month, Integer year, String deptId, String keyword) throws SQLException {
        return salaryDAO.search(month, year, deptId, keyword);
    }

    public int add(String empId, int month, int year, String workDaysText, String overtimeText,
                   String bonusText, String deductionText, String note) throws SQLException {
        SalaryRecord rec = buildValidatedRecord(0, empId, month, year, workDaysText, overtimeText, bonusText, deductionText, note);
        return salaryDAO.insert(rec);
    }

    public boolean update(int salaryId, String empId, int month, int year, String workDaysText, String overtimeText,
                          String bonusText, String deductionText, String note) throws SQLException {
        if (salaryId <= 0) {
            throw new ValidationException("Vui lòng chọn một bản ghi bảng lương cần cập nhật.");
        }
        SalaryRecord rec = buildValidatedRecord(salaryId, empId, month, year, workDaysText, overtimeText, bonusText, deductionText, note);
        return salaryDAO.update(rec);
    }

    public boolean delete(int salaryId) throws SQLException {
        if (salaryId <= 0) {
            throw new ValidationException("Vui lòng chọn một bản ghi bảng lương cần xóa.");
        }
        return salaryDAO.delete(salaryId);
    }

    public int generateMonthlyPayroll(int month, int year) throws SQLException {
        validatePeriod(month, year);
        List<Employee> active = employeeDAO.findActiveEmployees();
        return salaryDAO.generateMonthlyPayrollForActiveEmployees(month, year, active);
    }

    public void exportCsv(Path path, List<SalaryRecord> records) throws IOException {
        String[] headers = {
                "Mã BL", "Mã NV", "Họ và tên", "Phòng ban", "Chức vụ",
                "Tháng", "Năm", "Ngày công", "Giờ tăng ca",
                "Lương cơ bản", "Phụ cấp", "Thưởng", "Khấu trừ", "Thực lĩnh", "Ghi chú"
        };
        List<String[]> rows = new ArrayList<>();
        for (SalaryRecord r : records) {
            rows.add(new String[]{
                    String.valueOf(r.getSalaryId()),
                    r.getEmpId(),
                    r.getEmpName(),
                    r.getDeptName(),
                    r.getPosName(),
                    String.valueOf(r.getMonth()),
                    String.valueOf(r.getYear()),
                    String.valueOf(r.getWorkDays()),
                    FormatUtil.formatHours(r.getOvertimeHours()),
                    FormatUtil.formatPlainNumber(r.getBaseSalary()),
                    FormatUtil.formatPlainNumber(r.getAllowance()),
                    FormatUtil.formatPlainNumber(r.getBonus()),
                    FormatUtil.formatPlainNumber(r.getDeduction()),
                    FormatUtil.formatPlainNumber(r.getNetSalary()),
                    FormatUtil.safe(r.getNote())
            });
        }
        CsvExportUtil.writeCsv(path, headers, rows);
    }

    private SalaryRecord buildValidatedRecord(int salaryId, String empId, int month, int year,
                                              String workDaysText, String overtimeText,
                                              String bonusText, String deductionText, String note)
            throws SQLException {
        if (empId == null || empId.isBlank()) {
            throw new ValidationException("Vui lòng chọn nhân viên.");
        }
        validatePeriod(month, year);
        int workDays = ValidationUtil.parseIntRange(workDaysText, "Số ngày công", 0, 31);
        BigDecimal overtime = (overtimeText == null || overtimeText.isBlank())
                ? BigDecimal.ZERO
                : ValidationUtil.parseDecimalRange(overtimeText, "Giờ tăng ca", 0, 200);
        BigDecimal bonus = (bonusText == null || bonusText.isBlank())
                ? BigDecimal.ZERO
                : ValidationUtil.parseNonNegativeMoney(bonusText, "Tiền thưởng");
        BigDecimal deduction = (deductionText == null || deductionText.isBlank())
                ? BigDecimal.ZERO
                : ValidationUtil.parseNonNegativeMoney(deductionText, "Khấu trừ");

        Employee emp = employeeDAO.findById(empId)
                .orElseThrow(() -> new ValidationException("Không tìm thấy nhân viên mã '" + empId + "'."));

        BigDecimal base = emp.getBaseSalary();
        BigDecimal allow = emp.getAllowance();
        BigDecimal net = SalaryRecord.calculateNetSalary(base, allow, workDays, overtime, bonus, deduction);

        SalaryRecord rec = new SalaryRecord();
        rec.setSalaryId(salaryId);
        rec.setEmpId(empId);
        rec.setMonth(month);
        rec.setYear(year);
        rec.setWorkDays(workDays);
        rec.setOvertimeHours(overtime);
        rec.setBaseSalary(base);
        rec.setAllowance(allow);
        rec.setBonus(bonus);
        rec.setDeduction(deduction);
        rec.setNetSalary(net);
        rec.setNote(ValidationUtil.optionalTrim(note));
        return rec;
    }

    private void validatePeriod(int month, int year) {
        if (month < 1 || month > 12) {
            throw new ValidationException("Tháng phải từ 1 đến 12.");
        }
        if (year < 2020 || year > 2100) {
            throw new ValidationException("Năm phải từ 2020 đến 2100.");
        }
    }
}
