package com.hrmgmt.dao;

import java.sql.SQLException;

/** Ngoại lệ khi thao tác vi phạm ràng buộc khóa ngoại trong SQL Server. */
public class ForeignKeyConstraintException extends SQLException {

    private static final long serialVersionUID = 1L;

    public ForeignKeyConstraintException(String message, Throwable cause) {
        super(message, cause);
    }
}
