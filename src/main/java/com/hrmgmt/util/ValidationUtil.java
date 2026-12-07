package com.hrmgmt.util;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.regex.Pattern;

/** Kiểm tra tính hợp lệ của dữ liệu đầu vào trên các form nghiệp vụ. */
public final class ValidationUtil {

    private static final Pattern CODE_PATTERN = Pattern.compile("^[A-Za-z0-9_-]{2,20}$");
    private static final Pattern PHONE_PATTERN = Pattern.compile("^0\\d{9}$");
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");

    private ValidationUtil() {
    }

    public static String requireCode(String value, String fieldLabel) {
        String s = requireNonBlank(value, fieldLabel).toUpperCase();
        if (!CODE_PATTERN.matcher(s).matches()) {
            throw new ValidationException(fieldLabel + " chỉ gồm 2-20 ký tự chữ không dấu, số, '_' hoặc '-'.");
        }
        return s;
    }

    public static String requireNonBlank(String value, String fieldLabel) {
        String s = value == null ? "" : value.trim();
        if (s.isEmpty()) {
            throw new ValidationException(fieldLabel + " không được để trống.");
        }
        return s;
    }

    public static String optionalTrim(String value) {
        return value == null ? "" : value.trim();
    }

    public static String requirePhone(String value, String fieldLabel) {
        String s = requireNonBlank(value, fieldLabel);
        if (!PHONE_PATTERN.matcher(s).matches()) {
            throw new ValidationException(fieldLabel + " phải gồm đúng 10 chữ số và bắt đầu bằng số 0 (ví dụ: 0912345678).");
        }
        return s;
    }

    public static String optionalPhone(String value, String fieldLabel) {
        String s = optionalTrim(value);
        if (s.isEmpty()) {
            return "";
        }
        if (!PHONE_PATTERN.matcher(s).matches()) {
            throw new ValidationException(fieldLabel + " phải gồm đúng 10 chữ số bắt đầu bằng 0 hoặc để trống.");
        }
        return s;
    }

    public static String requireEmail(String value, String fieldLabel) {
        String s = requireNonBlank(value, fieldLabel);
        if (!EMAIL_PATTERN.matcher(s).matches()) {
            throw new ValidationException(fieldLabel + " không đúng định dạng email (ví dụ: ten@congty.vn).");
        }
        return s;
    }

    public static BigDecimal parseNonNegativeMoney(String text, String fieldLabel) {
        String s = requireNonBlank(text, fieldLabel).replace(".", "").replace(",", "").replace(" ", "");
        try {
            BigDecimal val = new BigDecimal(s);
            if (val.compareTo(BigDecimal.ZERO) < 0) {
                throw new ValidationException(fieldLabel + " không được nhỏ hơn 0.");
            }
            return val;
        } catch (NumberFormatException e) {
            throw new ValidationException(fieldLabel + " phải là số tiền hợp lệ.");
        }
    }

    public static int parseIntRange(String text, String fieldLabel, int min, int max) {
        String s = requireNonBlank(text, fieldLabel);
        try {
            int val = Integer.parseInt(s);
            if (val < min || val > max) {
                throw new ValidationException(fieldLabel + " phải nằm trong khoảng " + min + " đến " + max + ".");
            }
            return val;
        } catch (NumberFormatException e) {
            throw new ValidationException(fieldLabel + " phải là số nguyên hợp lệ.");
        }
    }

    public static BigDecimal parseDecimalRange(String text, String fieldLabel, double min, double max) {
        String s = requireNonBlank(text, fieldLabel).replace(",", ".");
        try {
            BigDecimal val = new BigDecimal(s);
            if (val.doubleValue() < min || val.doubleValue() > max) {
                throw new ValidationException(fieldLabel + " phải nằm trong khoảng " + min + " đến " + max + ".");
            }
            return val;
        } catch (NumberFormatException e) {
            throw new ValidationException(fieldLabel + " phải là số hợp lệ.");
        }
    }

    public static void validateEmployeeDates(LocalDate dob, LocalDate hireDate) {
        LocalDate today = LocalDate.now();
        if (dob.isAfter(today.minusYears(18))) {
            throw new ValidationException("Nhân viên phải đủ 18 tuổi trở lên tính đến hiện tại.");
        }
        if (dob.isBefore(today.minusYears(75))) {
            throw new ValidationException("Ngày sinh không hợp lệ (quá 75 năm trước).");
        }
        if (hireDate.isBefore(dob.plusYears(18))) {
            throw new ValidationException("Ngày vào làm phải sau ngày sinh ít nhất 18 năm.");
        }
        if (hireDate.isAfter(today.plusDays(30))) {
            throw new ValidationException("Ngày vào làm không được vượt quá hiện tại quá 30 ngày.");
        }
    }
}
