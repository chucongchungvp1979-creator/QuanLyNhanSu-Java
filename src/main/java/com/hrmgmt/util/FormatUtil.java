package com.hrmgmt.util;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

/** Tiện ích định dạng tiền tệ VND và chuỗi hiển thị. */
public final class FormatUtil {

    private static final DecimalFormatSymbols VI_SYMBOLS;

    static {
        VI_SYMBOLS = new DecimalFormatSymbols(Locale.forLanguageTag("vi-VN"));
        VI_SYMBOLS.setGroupingSeparator('.');
        VI_SYMBOLS.setDecimalSeparator(',');
    }

    private FormatUtil() {
    }

    public static String formatCurrency(BigDecimal amount) {
        if (amount == null) {
            return "0 đ";
        }
        DecimalFormat df = new DecimalFormat("#,##0", VI_SYMBOLS);
        return df.format(amount.setScale(0, RoundingMode.HALF_UP)) + " đ";
    }

    public static String formatPlainNumber(BigDecimal amount) {
        if (amount == null) {
            return "0";
        }
        return amount.setScale(0, RoundingMode.HALF_UP).toPlainString();
    }

    public static String formatHours(BigDecimal hours) {
        if (hours == null) {
            return "0";
        }
        return hours.stripTrailingZeros().toPlainString();
    }

    public static String safe(String text) {
        return text == null ? "" : text;
    }
}
