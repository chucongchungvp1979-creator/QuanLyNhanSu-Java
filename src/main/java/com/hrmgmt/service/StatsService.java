package com.hrmgmt.service;

import com.hrmgmt.dao.StatsDAO;
import com.hrmgmt.model.DashboardStats;

import java.sql.SQLException;

/** Dịch vụ lấy dữ liệu tổng hợp cho màn hình Dashboard. */
public class StatsService {

    private final StatsDAO statsDAO = new StatsDAO();

    public DashboardStats loadStats() throws SQLException {
        return statsDAO.loadStats();
    }
}
