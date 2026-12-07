package com.hrmgmt.dao;

import com.hrmgmt.config.DatabaseConnection;
import com.hrmgmt.model.Employee;
import com.hrmgmt.util.DateUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** DAO quản lý bảng dbo.employees và view dbo.vw_employee_detail. */
public class EmployeeDAO {

    public List<Employee> findAll() throws SQLException {
        return search("", null, null, null, "EMP_ID");
    }

    public List<Employee> findActiveEmployees() throws SQLException {
        return search("", null, null, "Đang làm việc", "EMP_ID");
    }

    public List<Employee> search(String keyword, String deptId, String posId, String status, String sortBy)
            throws SQLException {
        StringBuilder sql = new StringBuilder(
                "SELECT emp_id, full_name, dob, gender, phone, email, address, hire_date, "
                + "dept_id, dept_name, pos_id, pos_name, base_salary, allowance, status "
                + "FROM dbo.vw_employee_detail WHERE 1=1 ");
        List<Object> params = new ArrayList<>();

        String kw = keyword == null ? "" : keyword.trim();
        if (!kw.isEmpty()) {
            String pattern = "%" + DaoUtils.escapeLike(kw) + "%";
            sql.append("AND (emp_id LIKE ? ESCAPE '\\' "
                    + "OR full_name LIKE ? ESCAPE '\\' "
                    + "OR phone LIKE ? ESCAPE '\\' "
                    + "OR email LIKE ? ESCAPE '\\' "
                    + "OR address LIKE ? ESCAPE '\\') ");
            for (int i = 0; i < 5; i++) {
                params.add(pattern);
            }
        }
        if (deptId != null && !deptId.isBlank()) {
            sql.append("AND dept_id = ? ");
            params.add(deptId);
        }
        if (posId != null && !posId.isBlank()) {
            sql.append("AND pos_id = ? ");
            params.add(posId);
        }
        if (status != null && !status.isBlank()) {
            sql.append("AND status = ? ");
            params.add(status);
        }

        sql.append(orderClause(sortBy));

        List<Employee> list = new ArrayList<>();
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

    public Optional<Employee> findById(String empId) throws SQLException {
        String sql = "SELECT emp_id, full_name, dob, gender, phone, email, address, hire_date, "
                + "dept_id, dept_name, pos_id, pos_name, base_salary, allowance, status "
                + "FROM dbo.vw_employee_detail WHERE emp_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, empId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
            }
        }
        return Optional.empty();
    }

    public void insert(Employee emp) throws SQLException {
        String sql = "INSERT INTO dbo.employees "
                + "(emp_id, full_name, dob, gender, phone, email, address, hire_date, dept_id, pos_id, status) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            bindInsertOrUpdate(ps, emp, true);
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw DaoUtils.translate(ex,
                    "Mã nhân viên '" + emp.getEmpId() + "' đã tồn tại trong hệ thống.",
                    "Phòng ban hoặc Chức vụ được chọn không tồn tại.");
        }
    }

    public boolean update(Employee emp) throws SQLException {
        String sql = "UPDATE dbo.employees SET full_name = ?, dob = ?, gender = ?, phone = ?, email = ?, "
                + "address = ?, hire_date = ?, dept_id = ?, pos_id = ?, status = ? WHERE emp_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            bindInsertOrUpdate(ps, emp, false);
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            throw DaoUtils.translate(ex,
                    "Dữ liệu nhân viên bị trùng lặp.",
                    "Phòng ban hoặc Chức vụ được chọn không tồn tại.");
        }
    }

    public boolean delete(String empId) throws SQLException {
        String sql = "DELETE FROM dbo.employees WHERE emp_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, empId);
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            throw DaoUtils.translate(ex,
                    "Lỗi trùng khóa khi xóa nhân viên.",
                    "Không thể xóa nhân viên '" + empId + "' do ràng buộc dữ liệu.");
        }
    }

    private void bindInsertOrUpdate(PreparedStatement ps, Employee emp, boolean insert) throws SQLException {
        int idx = 1;
        if (insert) {
            ps.setString(idx++, emp.getEmpId());
        }
        ps.setString(idx++, emp.getFullName());
        ps.setDate(idx++, DateUtil.toSqlDate(emp.getDob()));
        ps.setString(idx++, emp.getGender());
        ps.setString(idx++, emp.getPhone());
        ps.setString(idx++, emp.getEmail());
        ps.setString(idx++, emp.getAddress());
        ps.setDate(idx++, DateUtil.toSqlDate(emp.getHireDate()));
        ps.setString(idx++, emp.getDeptId());
        ps.setString(idx++, emp.getPosId());
        ps.setString(idx++, emp.getStatus());
        if (!insert) {
            ps.setString(idx, emp.getEmpId());
        }
    }

    private String orderClause(String sortBy) {
        if ("FULL_NAME".equals(sortBy)) {
            return "ORDER BY full_name ASC, emp_id ASC";
        }
        if ("HIRE_DATE_DESC".equals(sortBy)) {
            return "ORDER BY hire_date DESC, emp_id ASC";
        }
        if ("SALARY_DESC".equals(sortBy)) {
            return "ORDER BY base_salary DESC, emp_id ASC";
        }
        return "ORDER BY emp_id ASC";
    }

    private Employee mapRow(ResultSet rs) throws SQLException {
        Employee e = new Employee();
        e.setEmpId(rs.getString("emp_id"));
        e.setFullName(rs.getString("full_name"));
        e.setDob(DateUtil.fromSqlDate(rs.getDate("dob")));
        e.setGender(rs.getString("gender"));
        e.setPhone(rs.getString("phone"));
        e.setEmail(rs.getString("email"));
        e.setAddress(rs.getString("address"));
        e.setHireDate(DateUtil.fromSqlDate(rs.getDate("hire_date")));
        e.setDeptId(rs.getString("dept_id"));
        e.setDeptName(rs.getString("dept_name"));
        e.setPosId(rs.getString("pos_id"));
        e.setPosName(rs.getString("pos_name"));
        e.setBaseSalary(rs.getBigDecimal("base_salary"));
        e.setAllowance(rs.getBigDecimal("allowance"));
        e.setStatus(rs.getString("status"));
        return e;
    }
}
