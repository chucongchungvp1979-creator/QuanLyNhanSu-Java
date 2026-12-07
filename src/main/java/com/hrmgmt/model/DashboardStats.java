package com.hrmgmt.model;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/** DTO thống kê tổng quan cho màn hình Dashboard. */
public class DashboardStats {

    public static class DeptStat {
        private final String deptName;
        private final int headcount;
        private final BigDecimal payrollTotal;

        public DeptStat(String deptName, int headcount, BigDecimal payrollTotal) {
            this.deptName = deptName;
            this.headcount = headcount;
            this.payrollTotal = payrollTotal;
        }

        public String getDeptName() {
            return deptName;
        }

        public int getHeadcount() {
            return headcount;
        }

        public BigDecimal getPayrollTotal() {
            return payrollTotal;
        }
    }

    private int totalEmployees;
    private int activeEmployees;
    private int totalDepartments;
    private int totalPositions;
    private int latestMonth;
    private int latestYear;
    private BigDecimal latestPayrollTotal = BigDecimal.ZERO;
    private final List<DeptStat> departmentStats = new ArrayList<>();

    public int getTotalEmployees() {
        return totalEmployees;
    }

    public void setTotalEmployees(int totalEmployees) {
        this.totalEmployees = totalEmployees;
    }

    public int getActiveEmployees() {
        return activeEmployees;
    }

    public void setActiveEmployees(int activeEmployees) {
        this.activeEmployees = activeEmployees;
    }

    public int getTotalDepartments() {
        return totalDepartments;
    }

    public void setTotalDepartments(int totalDepartments) {
        this.totalDepartments = totalDepartments;
    }

    public int getTotalPositions() {
        return totalPositions;
    }

    public void setTotalPositions(int totalPositions) {
        this.totalPositions = totalPositions;
    }

    public int getLatestMonth() {
        return latestMonth;
    }

    public void setLatestMonth(int latestMonth) {
        this.latestMonth = latestMonth;
    }

    public int getLatestYear() {
        return latestYear;
    }

    public void setLatestYear(int latestYear) {
        this.latestYear = latestYear;
    }

    public BigDecimal getLatestPayrollTotal() {
        return latestPayrollTotal;
    }

    public void setLatestPayrollTotal(BigDecimal latestPayrollTotal) {
        this.latestPayrollTotal = latestPayrollTotal;
    }

    public List<DeptStat> getDepartmentStats() {
        return departmentStats;
    }
}
