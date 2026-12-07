package com.hrmgmt.model;

import java.math.BigDecimal;
import java.util.Objects;

/** Thực thể Chức vụ (bảng dbo.positions). */
public class Position {

    private String posId;
    private String posName;
    private BigDecimal baseSalary;
    private BigDecimal allowance;
    private int employeeCount;

    public Position() {
    }

    public Position(String posId, String posName, BigDecimal baseSalary, BigDecimal allowance) {
        this.posId = posId;
        this.posName = posName;
        this.baseSalary = baseSalary;
        this.allowance = allowance;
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

    public int getEmployeeCount() {
        return employeeCount;
    }

    public void setEmployeeCount(int employeeCount) {
        this.employeeCount = employeeCount;
    }

    @Override
    public String toString() {
        return (posId == null ? "" : posId) + " - " + (posName == null ? "" : posName);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Position other)) return false;
        return Objects.equals(posId, other.posId);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(posId);
    }
}
