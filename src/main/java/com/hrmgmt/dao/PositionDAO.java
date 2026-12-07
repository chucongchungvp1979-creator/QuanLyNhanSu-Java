package com.hrmgmt.dao;

import com.hrmgmt.config.DatabaseConnection;
import com.hrmgmt.model.Position;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** DAO quản lý bảng dbo.positions. */
public class PositionDAO {

    private static final String BASE_SELECT =
            "SELECT p.pos_id, p.pos_name, p.base_salary, p.allowance, COUNT(e.emp_id) AS emp_count "
            + "FROM dbo.positions p "
            + "LEFT JOIN dbo.employees e ON p.pos_id = e.pos_id ";

    public List<Position> findAll() throws SQLException {
        return search("");
    }

    public List<Position> search(String keyword) throws SQLException {
        String kw = keyword == null ? "" : keyword.trim();
        StringBuilder sql = new StringBuilder(BASE_SELECT);
        if (!kw.isEmpty()) {
            sql.append("WHERE p.pos_id LIKE ? ESCAPE '\\' OR p.pos_name LIKE ? ESCAPE '\\' ");
        }
        sql.append("GROUP BY p.pos_id, p.pos_name, p.base_salary, p.allowance ORDER BY p.pos_id");

        List<Position> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            if (!kw.isEmpty()) {
                String pattern = "%" + DaoUtils.escapeLike(kw) + "%";
                ps.setString(1, pattern);
                ps.setString(2, pattern);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        }
        return list;
    }

    public Optional<Position> findById(String posId) throws SQLException {
        String sql = BASE_SELECT + "WHERE p.pos_id = ? GROUP BY p.pos_id, p.pos_name, p.base_salary, p.allowance";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, posId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
            }
        }
        return Optional.empty();
    }

    public void insert(Position pos) throws SQLException {
        String sql = "INSERT INTO dbo.positions (pos_id, pos_name, base_salary, allowance) VALUES (?, ?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, pos.getPosId());
            ps.setString(2, pos.getPosName());
            ps.setBigDecimal(3, pos.getBaseSalary());
            ps.setBigDecimal(4, pos.getAllowance());
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw DaoUtils.translate(ex,
                    "Mã chức vụ hoặc Tên chức vụ đã tồn tại.",
                    "Không thể thêm chức vụ do vi phạm ràng buộc dữ liệu.");
        }
    }

    public boolean update(Position pos) throws SQLException {
        String sql = "UPDATE dbo.positions SET pos_name = ?, base_salary = ?, allowance = ? WHERE pos_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, pos.getPosName());
            ps.setBigDecimal(2, pos.getBaseSalary());
            ps.setBigDecimal(3, pos.getAllowance());
            ps.setString(4, pos.getPosId());
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            throw DaoUtils.translate(ex,
                    "Tên chức vụ đã bị trùng với chức vụ khác.",
                    "Không thể cập nhật chức vụ do vi phạm ràng buộc dữ liệu.");
        }
    }

    public boolean delete(String posId) throws SQLException {
        String sql = "DELETE FROM dbo.positions WHERE pos_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, posId);
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            throw DaoUtils.translate(ex,
                    "Lỗi trùng khóa khi xóa chức vụ.",
                    "Không thể xóa chức vụ '" + posId + "' vì vẫn còn nhân viên đang giữ chức vụ này.");
        }
    }

    private Position mapRow(ResultSet rs) throws SQLException {
        Position p = new Position(
                rs.getString("pos_id"),
                rs.getString("pos_name"),
                rs.getBigDecimal("base_salary"),
                rs.getBigDecimal("allowance"));
        p.setEmployeeCount(rs.getInt("emp_count"));
        return p;
    }
}
