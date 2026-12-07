package com.hrmgmt.service;

import com.hrmgmt.dao.PositionDAO;
import com.hrmgmt.model.Position;
import com.hrmgmt.util.ValidationUtil;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;

/** Dịch vụ nghiệp vụ Quản lý Chức vụ. */
public class PositionService {

    private final PositionDAO dao = new PositionDAO();

    public List<Position> findAll() throws SQLException {
        return dao.findAll();
    }

    public List<Position> search(String keyword) throws SQLException {
        return dao.search(keyword);
    }

    public void add(String posId, String posName, String baseSalaryText, String allowanceText) throws SQLException {
        Position p = validate(posId, posName, baseSalaryText, allowanceText);
        dao.insert(p);
    }

    public boolean update(String posId, String posName, String baseSalaryText, String allowanceText) throws SQLException {
        Position p = validate(posId, posName, baseSalaryText, allowanceText);
        return dao.update(p);
    }

    public boolean delete(String posId) throws SQLException {
        String id = ValidationUtil.requireCode(posId, "Mã chức vụ");
        return dao.delete(id);
    }

    private Position validate(String posId, String posName, String baseSalaryText, String allowanceText) {
        String id = ValidationUtil.requireCode(posId, "Mã chức vụ");
        String name = ValidationUtil.requireNonBlank(posName, "Tên chức vụ");
        BigDecimal base = ValidationUtil.parseNonNegativeMoney(baseSalaryText, "Lương cơ bản");
        BigDecimal allow = allowanceText == null || allowanceText.isBlank()
                ? BigDecimal.ZERO
                : ValidationUtil.parseNonNegativeMoney(allowanceText, "Phụ cấp");
        return new Position(id, name, base, allow);
    }
}
