package com.hrmgmt.util;

/** Ngoại lệ khi dữ liệu đầu vào hoặc quy tắc nghiệp vụ không hợp lệ. */
public class ValidationException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public ValidationException(String message) {
        super(message);
    }
}
