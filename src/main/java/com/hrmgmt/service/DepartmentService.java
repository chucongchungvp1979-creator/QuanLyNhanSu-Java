package com.hrmgmt.service;

import com.hrmgmt.dao.DepartmentDAO;
import com.hrmgmt.model.Department;
import com.hrmgmt.util.ValidationUtil;

import java.sql.SQLException;
import java.util.List;

/** Dịch vụ nghiệp vụ Quản lý Phòng ban. */
public class DepartmentService {

    private final DepartmentDAO dao = new DepartmentDAO();

    public List<Department> findAll() throws SQLException {
        return dao.findAll();
    }

    public List<Department> search(String keyword) throws SQLException {
        return dao.search(keyword);
    }

    public void add(String deptId, String deptName, String phone, String description) throws SQLException {
        Department d = validate(deptId, deptName, phone, description);
        dao.insert(d);
    }

    public boolean update(String deptId, String deptName, String phone, String description) throws SQLException {
        Department d = validate(deptId, deptName, phone, description);
        return dao.update(d);
    }

    public boolean delete(String deptId) throws SQLException {
        String id = ValidationUtil.requireCode(deptId, "Mã phòng ban");
        return dao.delete(id);
    }

    private Department validate(String deptId, String deptName, String phone, String description) {
        String id = ValidationUtil.requireCode(deptId, "Mã phòng ban");
        String name = ValidationUtil.requireNonBlank(deptName, "Tên phòng ban");
        String ph = ValidationUtil.optionalPhone(phone, "Số điện thoại phòng ban");
        String desc = ValidationUtil.optionalTrim(description);
        return new Department(id, name, ph, desc);
    }
}
