package com.hrmgmt.util;

import java.io.BufferedWriter;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/** Xuất dữ liệu dạng CSV kèm UTF-8 BOM để Microsoft Excel hiển thị tiếng Việt có dấu chính xác. */
public final class CsvExportUtil {

    private CsvExportUtil() {
    }

    public static void writeCsv(Path path, String[] headers, List<String[]> rows) throws IOException {
        if (path.getParent() != null) {
            Files.createDirectories(path.getParent());
        }
        try (BufferedWriter writer = new BufferedWriter(
                new OutputStreamWriter(Files.newOutputStream(path), StandardCharsets.UTF_8))) {
            writer.write('\uFEFF');
            writer.write(joinRow(headers));
            writer.newLine();
            for (String[] row : rows) {
                writer.write(joinRow(row));
                writer.newLine();
            }
        }
    }

    private static String joinRow(String[] cells) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < cells.length; i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append(escapeCell(cells[i]));
        }
        return sb.toString();
    }

    private static String escapeCell(String value) {
        if (value == null) {
            return "";
        }
        boolean needsQuotes = value.contains(",") || value.contains("\"")
                || value.contains("\n") || value.contains("\r");
        if (!needsQuotes) {
            return value;
        }
        return '"' + value.replace("\"", "\"\"") + '"';
    }
}
