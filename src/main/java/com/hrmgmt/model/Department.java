package com.hrmgmt.model;

import java.util.Objects;

/** Thực thể Phòng ban (bảng dbo.departments). */
public class Department {

    private String deptId;
    private String deptName;
    private String phone;
    private String description;
    private int employeeCount;

    public Department() {
    }

    public Department(String deptId, String deptName, String phone, String description) {
        this.deptId = deptId;
        this.deptName = deptName;
        this.phone = phone;
        this.description = description;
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

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public int getEmployeeCount() {
        return employeeCount;
    }

    public void setEmployeeCount(int employeeCount) {
        this.employeeCount = employeeCount;
    }

    @Override
    public String toString() {
        return (deptId == null ? "" : deptId) + " - " + (deptName == null ? "" : deptName);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Department other)) return false;
        return Objects.equals(deptId, other.deptId);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(deptId);
    }
}
