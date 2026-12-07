package com.hrmgmt.dao;

import com.hrmgmt.config.DatabaseConnection;
import com.hrmgmt.model.Department;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** DAO quản lý bảng dbo.departments. */
public class DepartmentDAO {

    private static final String BASE_SELECT =
            "SELECT d.dept_id, d.dept_name, d.phone, d.description, COUNT(e.emp_id) AS emp_count "
            + "FROM dbo.departments d "
            + "LEFT JOIN dbo.employees e ON d.dept_id = e.dept_id ";

    public List<Department> findAll() throws SQLException {
        return search("");
    }

    public List<Department> search(String keyword) throws SQLException {
        String kw = keyword == null ? "" : keyword.trim();
        StringBuilder sql = new StringBuilder(BASE_SELECT);
        if (!kw.isEmpty()) {
            sql.append("WHERE d.dept_id LIKE ? ESCAPE '\\' "
                    + "OR d.dept_name LIKE ? ESCAPE '\\' "
                    + "OR d.phone LIKE ? ESCAPE '\\' ");
        }
        sql.append("GROUP BY d.dept_id, d.dept_name, d.phone, d.description ORDER BY d.dept_id");

        List<Department> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            if (!kw.isEmpty()) {
                String pattern = "%" + DaoUtils.escapeLike(kw) + "%";
                ps.setString(1, pattern);
                ps.setString(2, pattern);
                ps.setString(3, pattern);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        }
        return list;
    }

    public Optional<Department> findById(String deptId) throws SQLException {
        String sql = BASE_SELECT + "WHERE d.dept_id = ? GROUP BY d.dept_id, d.dept_name, d.phone, d.description";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, deptId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
            }
        }
        return Optional.empty();
    }

    public void insert(Department dept) throws SQLException {
        String sql = "INSERT INTO dbo.departments (dept_id, dept_name, phone, description) VALUES (?, ?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, dept.getDeptId());
            ps.setString(2, dept.getDeptName());
            ps.setString(3, dept.getPhone());
            ps.setString(4, dept.getDescription());
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw DaoUtils.translate(ex,
                    "Mã phòng ban hoặc Tên phòng ban đã tồn tại.",
                    "Không thể thêm phòng ban do vi phạm ràng buộc dữ liệu.");
        }
    }

    public boolean update(Department dept) throws SQLException {
        String sql = "UPDATE dbo.departments SET dept_name = ?, phone = ?, description = ? WHERE dept_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, dept.getDeptName());
            ps.setString(2, dept.getPhone());
            ps.setString(3, dept.getDescription());
            ps.setString(4, dept.getDeptId());
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            throw DaoUtils.translate(ex,
                    "Tên phòng ban đã bị trùng với phòng ban khác.",
                    "Không thể cập nhật phòng ban do vi phạm ràng buộc dữ liệu.");
        }
    }

    public boolean delete(String deptId) throws SQLException {
        String sql = "DELETE FROM dbo.departments WHERE dept_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, deptId);
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            throw DaoUtils.translate(ex,
                    "Lỗi trùng khóa khi xóa phòng ban.",
                    "Không thể xóa phòng ban '" + deptId + "' vì vẫn còn nhân viên thuộc phòng ban này.");
        }
    }

    private Department mapRow(ResultSet rs) throws SQLException {
        Department d = new Department(
                rs.getString("dept_id"),
                rs.getString("dept_name"),
                rs.getString("phone"),
                rs.getString("description"));
        d.setEmployeeCount(rs.getInt("emp_count"));
        return d;
    }
}
