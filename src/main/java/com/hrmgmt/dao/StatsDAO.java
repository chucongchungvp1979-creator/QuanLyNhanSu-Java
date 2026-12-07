package com.hrmgmt.dao;

import com.hrmgmt.config.DatabaseConnection;
import com.hrmgmt.model.DashboardStats;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/** DAO tổng hợp số liệu thống kê Dashboard từ SQL Server. */
public class StatsDAO {

    public DashboardStats loadStats() throws SQLException {
        DashboardStats stats = new DashboardStats();
        try (Connection conn = DatabaseConnection.getConnection()) {
            loadCounts(conn, stats);
            loadLatestPeriod(conn, stats);
            loadDepartmentBreakdown(conn, stats);
        }
        return stats;
    }

    private void loadCounts(Connection conn, DashboardStats stats) throws SQLException {
        String sql = "SELECT "
                + "(SELECT COUNT(*) FROM dbo.employees) AS total_emp, "
                + "(SELECT COUNT(*) FROM dbo.employees WHERE status = N'Đang làm việc') AS active_emp, "
                + "(SELECT COUNT(*) FROM dbo.departments) AS total_dept, "
                + "(SELECT COUNT(*) FROM dbo.positions) AS total_pos";
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                stats.setTotalEmployees(rs.getInt("total_emp"));
                stats.setActiveEmployees(rs.getInt("active_emp"));
                stats.setTotalDepartments(rs.getInt("total_dept"));
                stats.setTotalPositions(rs.getInt("total_pos"));
            }
        }
    }

    private void loadLatestPeriod(Connection conn, DashboardStats stats) throws SQLException {
        String sql = "SELECT TOP 1 [year], [month], SUM(net_salary) AS total_payroll "
                + "FROM dbo.salaries GROUP BY [year], [month] ORDER BY [year] DESC, [month] DESC";
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                stats.setLatestYear(rs.getInt("year"));
                stats.setLatestMonth(rs.getInt("month"));
                BigDecimal total = rs.getBigDecimal("total_payroll");
                stats.setLatestPayrollTotal(total != null ? total : BigDecimal.ZERO);
            }
        }
    }

    private void loadDepartmentBreakdown(Connection conn, DashboardStats stats) throws SQLException {
        String sql = "SELECT d.dept_name, "
                + "COUNT(DISTINCT e.emp_id) AS headcount, "
                + "COALESCE(SUM(CASE WHEN s.[month] = ? AND s.[year] = ? THEN s.net_salary ELSE 0 END), 0) AS dept_payroll "
                + "FROM dbo.departments d "
                + "LEFT JOIN dbo.employees e ON d.dept_id = e.dept_id "
                + "LEFT JOIN dbo.salaries s ON e.emp_id = s.emp_id "
                + "GROUP BY d.dept_id, d.dept_name "
                + "ORDER BY headcount DESC, d.dept_id ASC";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, stats.getLatestMonth());
            ps.setInt(2, stats.getLatestYear());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    BigDecimal pay = rs.getBigDecimal("dept_payroll");
                    stats.getDepartmentStats().add(new DashboardStats.DeptStat(
                            rs.getString("dept_name"),
                            rs.getInt("headcount"),
                            pay != null ? pay : BigDecimal.ZERO));
                }
            }
        }
    }
}
