package com.hrmgmt.dao;

import com.hrmgmt.config.DatabaseConnection;
import com.hrmgmt.model.Employee;
import com.hrmgmt.model.SalaryRecord;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** DAO quản lý bảng dbo.salaries và view dbo.vw_payroll_detail. */
public class SalaryDAO {

    public List<SalaryRecord> search(Integer month, Integer year, String deptId, String keyword) throws SQLException {
        StringBuilder sql = new StringBuilder(
                "SELECT salary_id, emp_id, full_name, dept_id, dept_name, pos_id, pos_name, "
                + "[month], [year], work_days, overtime_hours, base_salary, allowance, bonus, deduction, net_salary, note "
                + "FROM dbo.vw_payroll_detail WHERE 1=1 ");
        List<Object> params = new ArrayList<>();

        if (month != null && month > 0) {
            sql.append("AND [month] = ? ");
            params.add(month);
        }
        if (year != null && year > 0) {
            sql.append("AND [year] = ? ");
            params.add(year);
        }
        if (deptId != null && !deptId.isBlank()) {
            sql.append("AND dept_id = ? ");
            params.add(deptId);
        }
        String kw = keyword == null ? "" : keyword.trim();
        if (!kw.isEmpty()) {
            String pattern = "%" + DaoUtils.escapeLike(kw) + "%";
            sql.append("AND (emp_id LIKE ? ESCAPE '\\' OR full_name LIKE ? ESCAPE '\\') ");
            params.add(pattern);
            params.add(pattern);
        }
        sql.append("ORDER BY [year] DESC, [month] DESC, emp_id ASC");

        List<SalaryRecord> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        }
        return list;
    }

    public Optional<SalaryRecord> findById(int salaryId) throws SQLException {
        String sql = "SELECT salary_id, emp_id, full_name, dept_id, dept_name, pos_id, pos_name, "
                + "[month], [year], work_days, overtime_hours, base_salary, allowance, bonus, deduction, net_salary, note "
                + "FROM dbo.vw_payroll_detail WHERE salary_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, salaryId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
            }
        }
        return Optional.empty();
    }

    public int insert(SalaryRecord rec) throws SQLException {
        String sql = "INSERT INTO dbo.salaries "
                + "(emp_id, [month], [year], work_days, overtime_hours, base_salary, allowance, bonus, deduction, net_salary, note) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, rec.getEmpId());
            ps.setInt(2, rec.getMonth());
            ps.setInt(3, rec.getYear());
            ps.setInt(4, rec.getWorkDays());
            ps.setBigDecimal(5, rec.getOvertimeHours());
            ps.setBigDecimal(6, rec.getBaseSalary());
            ps.setBigDecimal(7, rec.getAllowance());
            ps.setBigDecimal(8, rec.getBonus());
            ps.setBigDecimal(9, rec.getDeduction());
            ps.setBigDecimal(10, rec.getNetSalary());
            ps.setString(11, rec.getNote());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    int id = keys.getInt(1);
                    rec.setSalaryId(id);
                    return id;
                }
            }
            return 0;
        } catch (SQLException ex) {
            throw DaoUtils.translate(ex,
                    "Nhân viên '" + rec.getEmpId() + "' đã có bảng lương tháng "
                            + rec.getMonth() + "/" + rec.getYear() + ".",
                    "Nhân viên được chọn không tồn tại trong hệ thống.");
        }
    }

    public boolean update(SalaryRecord rec) throws SQLException {
        String sql = "UPDATE dbo.salaries SET emp_id = ?, [month] = ?, [year] = ?, work_days = ?, "
                + "overtime_hours = ?, base_salary = ?, allowance = ?, bonus = ?, deduction = ?, net_salary = ?, note = ? "
                + "WHERE salary_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, rec.getEmpId());
            ps.setInt(2, rec.getMonth());
            ps.setInt(3, rec.getYear());
            ps.setInt(4, rec.getWorkDays());
            ps.setBigDecimal(5, rec.getOvertimeHours());
            ps.setBigDecimal(6, rec.getBaseSalary());
            ps.setBigDecimal(7, rec.getAllowance());
            ps.setBigDecimal(8, rec.getBonus());
            ps.setBigDecimal(9, rec.getDeduction());
            ps.setBigDecimal(10, rec.getNetSalary());
            ps.setString(11, rec.getNote());
            ps.setInt(12, rec.getSalaryId());
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            throw DaoUtils.translate(ex,
                    "Nhân viên '" + rec.getEmpId() + "' đã có bảng lương khác trong tháng "
                            + rec.getMonth() + "/" + rec.getYear() + ".",
                    "Nhân viên được chọn không tồn tại.");
        }
    }

    public boolean delete(int salaryId) throws SQLException {
        String sql = "DELETE FROM dbo.salaries WHERE salary_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, salaryId);
            return ps.executeUpdate() > 0;
        }
    }

    /** Tạo nhanh bảng lương mặc định (26 ngày công) cho các nhân viên đang làm việc chưa có bảng lương trong kỳ. */
    public int generateMonthlyPayrollForActiveEmployees(int month, int year, List<Employee> activeEmployees)
            throws SQLException {
        String existsSql = "SELECT 1 FROM dbo.salaries WHERE emp_id = ? AND [month] = ? AND [year] = ?";
        String insertSql = "INSERT INTO dbo.salaries "
                + "(emp_id, [month], [year], work_days, overtime_hours, base_salary, allowance, bonus, deduction, net_salary, note) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        int created = 0;
        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement checkPs = conn.prepareStatement(existsSql);
                 PreparedStatement insertPs = conn.prepareStatement(insertSql)) {
                for (Employee emp : activeEmployees) {
                    checkPs.setString(1, emp.getEmpId());
                    checkPs.setInt(2, month);
                    checkPs.setInt(3, year);
                    try (ResultSet rs = checkPs.executeQuery()) {
                        if (rs.next()) {
                            continue;
                        }
                    }
                    BigDecimal net = SalaryRecord.calculateNetSalary(
                            emp.getBaseSalary(), emp.getAllowance(), 26,
                            BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);
                    insertPs.setString(1, emp.getEmpId());
                    insertPs.setInt(2, month);
                    insertPs.setInt(3, year);
                    insertPs.setInt(4, 26);
                    insertPs.setBigDecimal(5, BigDecimal.ZERO);
                    insertPs.setBigDecimal(6, emp.getBaseSalary());
                    insertPs.setBigDecimal(7, emp.getAllowance());
                    insertPs.setBigDecimal(8, BigDecimal.ZERO);
                    insertPs.setBigDecimal(9, BigDecimal.ZERO);
                    insertPs.setBigDecimal(10, net);
                    insertPs.setString(11, "Tính lương tự động kỳ " + month + "/" + year);
                    insertPs.addBatch();
                    created++;
                }
                if (created > 0) {
                    insertPs.executeBatch();
                }
                conn.commit();
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        }
        return created;
    }

    private SalaryRecord mapRow(ResultSet rs) throws SQLException {
        SalaryRecord s = new SalaryRecord();
        s.setSalaryId(rs.getInt("salary_id"));
        s.setEmpId(rs.getString("emp_id"));
        s.setEmpName(rs.getString("full_name"));
        s.setDeptId(rs.getString("dept_id"));
        s.setDeptName(rs.getString("dept_name"));
        s.setPosId(rs.getString("pos_id"));
        s.setPosName(rs.getString("pos_name"));
        s.setMonth(rs.getInt("month"));
        s.setYear(rs.getInt("year"));
        s.setWorkDays(rs.getInt("work_days"));
        s.setOvertimeHours(rs.getBigDecimal("overtime_hours"));
        s.setBaseSalary(rs.getBigDecimal("base_salary"));
        s.setAllowance(rs.getBigDecimal("allowance"));
        s.setBonus(rs.getBigDecimal("bonus"));
        s.setDeduction(rs.getBigDecimal("deduction"));
        s.setNetSalary(rs.getBigDecimal("net_salary"));
        s.setNote(rs.getString("note"));
        return s;
    }
}
