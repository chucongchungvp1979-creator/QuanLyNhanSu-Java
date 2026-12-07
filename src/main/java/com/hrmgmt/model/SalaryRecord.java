package com.hrmgmt.model;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Thực thể Bảng lương tháng (bảng dbo.salaries + thông tin nhân viên từ View). */
public class SalaryRecord {

    public static final BigDecimal STANDARD_WORK_DAYS = new BigDecimal("26");
    public static final BigDecimal OVERTIME_RATE = new BigDecimal("50000");

    private int salaryId;
    private String empId;
    private String empName;
    private String deptId;
    private String deptName;
    private String posId;
    private String posName;
    private int month;
    private int year;
    private int workDays;
    private BigDecimal overtimeHours;
    private BigDecimal baseSalary;
    private BigDecimal allowance;
    private BigDecimal bonus;
    private BigDecimal deduction;
    private BigDecimal netSalary;
    private String note;

    public SalaryRecord() {
    }

    /**
     * Tính lương thực lĩnh:
     * Thực lĩnh = (Lương cơ bản / 26 * Số ngày công) + Phụ cấp + (Giờ tăng ca * 50.000) + Thưởng - Khấu trừ.
     */
    public static BigDecimal calculateNetSalary(BigDecimal baseSalary,
                                                BigDecimal allowance,
                                                int workDays,
                                                BigDecimal overtimeHours,
                                                BigDecimal bonus,
                                                BigDecimal deduction) {
        BigDecimal base = baseSalary != null ? baseSalary : BigDecimal.ZERO;
        BigDecimal allow = allowance != null ? allowance : BigDecimal.ZERO;
        BigDecimal ot = overtimeHours != null ? overtimeHours : BigDecimal.ZERO;
        BigDecimal bon = bonus != null ? bonus : BigDecimal.ZERO;
        BigDecimal ded = deduction != null ? deduction : BigDecimal.ZERO;

        BigDecimal dayPay = base.multiply(BigDecimal.valueOf(workDays))
                .divide(STANDARD_WORK_DAYS, 2, RoundingMode.HALF_UP);
        BigDecimal otPay = ot.multiply(OVERTIME_RATE);
        BigDecimal total = dayPay.add(allow).add(otPay).add(bon).subtract(ded);
        if (total.compareTo(BigDecimal.ZERO) < 0) {
            total = BigDecimal.ZERO;
        }
        return total.setScale(0, RoundingMode.HALF_UP);
    }

    public int getSalaryId() {
        return salaryId;
    }

    public void setSalaryId(int salaryId) {
        this.salaryId = salaryId;
    }

    public String getEmpId() {
        return empId;
    }

    public void setEmpId(String empId) {
        this.empId = empId;
    }

    public String getEmpName() {
        return empName;
    }

    public void setEmpName(String empName) {
        this.empName = empName;
    }

    public String getDeptId() {
        return deptId;
    }

    public void setDeptId(String deptId) {
        this.deptId = deptId;
    }

    public String getDeptName() {
        return deptName;
    }

    public void setDeptName(String deptName) {
        this.deptName = deptName;
    }

    public String getPosId() {
        return posId;
    }

    public void setPosId(String posId) {
        this.posId = posId;
    }

    public String getPosName() {
        return posName;
    }

    public void setPosName(String posName) {
        this.posName = posName;
    }

    public int getMonth() {
        return month;
    }

    public void setMonth(int month) {
        this.month = month;
    }

    public int getYear() {
        return year;
    }

    public void setYear(int year) {
        this.year = year;
    }

    public int getWorkDays() {
        return workDays;
    }

    public void setWorkDays(int workDays) {
        this.workDays = workDays;
    }

    public BigDecimal getOvertimeHours() {
        return overtimeHours;
    }

    public void setOvertimeHours(BigDecimal overtimeHours) {
        this.overtimeHours = overtimeHours;
    }

    public BigDecimal getBaseSalary() {
        return baseSalary;
    }

    public void setBaseSalary(BigDecimal baseSalary) {
        this.baseSalary = baseSalary;
    }

    public BigDecimal getAllowance() {
        return allowance;
    }

    public void setAllowance(BigDecimal allowance) {
        this.allowance = allowance;
    }

    public BigDecimal getBonus() {
        return bonus;
    }

    public void setBonus(BigDecimal bonus) {
        this.bonus = bonus;
    }

    public BigDecimal getDeduction() {
        return deduction;
    }

    public void setDeduction(BigDecimal deduction) {
        this.deduction = deduction;
    }

    public BigDecimal getNetSalary() {
        return netSalary;
    }

    public void setNetSalary(BigDecimal netSalary) {
        this.netSalary = netSalary;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }
}
