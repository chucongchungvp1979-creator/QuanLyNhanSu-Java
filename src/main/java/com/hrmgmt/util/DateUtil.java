package com.hrmgmt.util;

import java.sql.Date;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;

/** Tiện ích chuyển đổi và kiểm tra ngày tháng theo chuẩn dd/MM/yyyy. */
public final class DateUtil {

    private static final DateTimeFormatter DISPLAY_FMT =
            DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT);

    private DateUtil() {
    }

    public static String format(LocalDate date) {
        return date == null ? "" : date.format(DISPLAY_FMT);
    }

    public static LocalDate parse(String text, String fieldLabel) {
        String trimmed = text == null ? "" : text.trim();
        if (trimmed.isEmpty()) {
            throw new ValidationException(fieldLabel + " không được để trống.");
        }
        try {
            return LocalDate.parse(trimmed, DISPLAY_FMT);
        } catch (DateTimeParseException e) {
            throw new ValidationException(fieldLabel + " phải đúng định dạng dd/MM/yyyy (ví dụ: 15/08/1998).");
        }
    }

    public static Date toSqlDate(LocalDate date) {
        return date == null ? null : Date.valueOf(date);
    }

    public static LocalDate fromSqlDate(Date date) {
        return date == null ? null : date.toLocalDate();
    }
}
