package com.hrmgmt.dao;

import java.sql.SQLException;

/** Tiện ích ánh xạ mã lỗi SQL Server sang ngoại lệ nghiệp vụ rõ nghĩa. */
final class DaoUtils {

    private static final int SQL_ERROR_UNIQUE_INDEX = 2601;
    private static final int SQL_ERROR_PRIMARY_KEY = 2627;
    private static final int SQL_ERROR_FOREIGN_KEY = 547;

    private DaoUtils() {
    }

    static SQLException translate(SQLException ex, String duplicateMsg, String fkMsg) {
        int code = ex.getErrorCode();
        if (code == SQL_ERROR_PRIMARY_KEY || code == SQL_ERROR_UNIQUE_INDEX) {
            return new DuplicateKeyException(duplicateMsg, ex);
        }
        if (code == SQL_ERROR_FOREIGN_KEY) {
            return new ForeignKeyConstraintException(fkMsg, ex);
        }
        return ex;
    }

    static String escapeLike(String keyword) {
        return keyword.replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
    }
}
