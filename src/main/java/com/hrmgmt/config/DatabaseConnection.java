package com.hrmgmt.config;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Cung cấp kết nối JDBC tới Microsoft SQL Server, đọc từ {@code db.properties} trên classpath.
 */
public final class DatabaseConnection {

    private static final String CONFIG_FILE = "db.properties";
    private static final String KEY_URL = "db.url";
    private static final String KEY_USER = "db.user";
    private static final String KEY_PASSWORD = "db.password";
    private static final String KEY_LOGIN_TIMEOUT = "db.loginTimeout";
    private static final int DEFAULT_LOGIN_TIMEOUT = 5;

    private static volatile Properties properties;

    private DatabaseConnection() {
    }

    private static Properties config() throws SQLException {
        Properties local = properties;
        if (local == null) {
            synchronized (DatabaseConnection.class) {
                local = properties;
                if (local == null) {
                    local = loadProperties();
                    properties = local;
                }
            }
        }
        return local;
    }

    private static Properties loadProperties() throws SQLException {
        Properties props = new Properties();
        try (InputStream in = DatabaseConnection.class.getClassLoader().getResourceAsStream(CONFIG_FILE)) {
            if (in == null) {
                throw new SQLException("Không tìm thấy file cấu hình '" + CONFIG_FILE + "' trong classpath.");
            }
            try (InputStreamReader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
                props.load(reader);
            }
        } catch (IOException e) {
            throw new SQLException("Không đọc được file cấu hình '" + CONFIG_FILE + "': " + e.getMessage(), e);
        }
        for (String key : new String[]{KEY_URL, KEY_USER, KEY_PASSWORD, KEY_LOGIN_TIMEOUT}) {
            String override = System.getProperty(key);
            if (override != null) {
                props.setProperty(key, override);
            }
        }
        if (props.getProperty(KEY_URL, "").isBlank()) {
            throw new SQLException("Thiếu khóa '" + KEY_URL + "' trong " + CONFIG_FILE + ".");
        }
        return props;
    }

    /** Mở một kết nối mới tới SQL Server. Người gọi chịu trách nhiệm đóng bằng try-with-resources. */
    public static Connection getConnection() throws SQLException {
        Properties props = config();
        DriverManager.setLoginTimeout(parseTimeout(props.getProperty(KEY_LOGIN_TIMEOUT)));
        return DriverManager.getConnection(
                props.getProperty(KEY_URL).trim(),
                props.getProperty(KEY_USER, "").trim(),
                props.getProperty(KEY_PASSWORD, ""));
    }

    /** Kiểm tra kết nối tới SQL Server. */
    public static void testConnection() throws SQLException {
        try (Connection connection = getConnection()) {
            if (!connection.isValid(DEFAULT_LOGIN_TIMEOUT)) {
                throw new SQLException("Kết nối tới SQL Server không hợp lệ.");
            }
        }
    }

    /** Chuỗi mô tả máy chủ / CSDL / tài khoản hiển thị trên thanh trạng thái. */
    public static String describeTarget() {
        try {
            Properties props = config();
            String url = props.getProperty(KEY_URL).trim();
            int paramStart = url.indexOf(';');
            String server = paramStart > 0 ? url.substring(0, paramStart) : url;
            server = server.replace("jdbc:sqlserver://", "");
            String database = "";
            for (String part : url.split(";")) {
                int eq = part.indexOf('=');
                if (eq > 0 && part.substring(0, eq).trim().equalsIgnoreCase("databaseName")) {
                    database = part.substring(eq + 1).trim();
                }
            }
            return server + (database.isEmpty() ? "" : " / " + database)
                    + " (user: " + props.getProperty(KEY_USER, "") + ")";
        } catch (SQLException e) {
            return "chưa cấu hình";
        }
    }

    private static int parseTimeout(String value) {
        if (value == null || value.isBlank()) {
            return DEFAULT_LOGIN_TIMEOUT;
        }
        try {
            int timeout = Integer.parseInt(value.trim());
            return timeout > 0 ? timeout : DEFAULT_LOGIN_TIMEOUT;
        } catch (NumberFormatException e) {
            return DEFAULT_LOGIN_TIMEOUT;
        }
    }
}
