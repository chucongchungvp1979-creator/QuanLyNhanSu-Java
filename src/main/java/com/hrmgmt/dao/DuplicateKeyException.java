package com.hrmgmt.dao;

import java.sql.SQLException;

/** Ngoại lệ khi vi phạm khóa chính hoặc ràng buộc UNIQUE trong SQL Server. */
public class DuplicateKeyException extends SQLException {

    private static final long serialVersionUID = 1L;

    public DuplicateKeyException(String message, Throwable cause) {
        super(message, cause);
    }
}
