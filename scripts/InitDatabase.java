import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * Chạy file sql/database.sql qua JDBC (tách batch theo dòng GO).
 */
public class InitDatabase {

    private static final String MASTER_URL =
            "jdbc:sqlserver://localhost:1433;databaseName=master;encrypt=true;trustServerCertificate=true;";
    private static final String TARGET_PASSWORD = "123456";
    private static final String SETUP_PASSWORD = "SqlAdmin@2026!";

    public static void main(String[] args) throws Exception {
        Path sqlPath = Path.of(args.length > 0 ? args[0] : "sql/database.sql");
        if (!Files.exists(sqlPath)) {
            throw new IllegalArgumentException("Không tìm thấy file SQL: " + sqlPath.toAbsolutePath());
        }

        ensureSaPassword();

        String content = Files.readString(sqlPath, StandardCharsets.UTF_8);
        List<String> batches = splitGoBatches(content);
        System.out.println("Đang thực thi " + batches.size() + " batch từ " + sqlPath + "...");

        try (Connection conn = DriverManager.getConnection(MASTER_URL, "sa", TARGET_PASSWORD);
             Statement st = conn.createStatement()) {
            for (String batch : batches) {
                st.execute(batch);
                while (st.getMoreResults() || st.getUpdateCount() != -1) {
                    // Drain any result sets
                }
            }
            try (ResultSet rs = st.executeQuery(
                    "SELECT "
                    + "(SELECT COUNT(*) FROM HRManagement.dbo.users), "
                    + "(SELECT COUNT(*) FROM HRManagement.dbo.departments), "
                    + "(SELECT COUNT(*) FROM HRManagement.dbo.positions), "
                    + "(SELECT COUNT(*) FROM HRManagement.dbo.employees), "
                    + "(SELECT COUNT(*) FROM HRManagement.dbo.salaries)")) {
                if (rs.next()) {
                    System.out.println("Khởi tạo CSDL HRManagement thành công! "
                            + "Users: " + rs.getInt(1)
                            + " | Departments: " + rs.getInt(2)
                            + " | Positions: " + rs.getInt(3)
                            + " | Employees: " + rs.getInt(4)
                            + " | Salaries: " + rs.getInt(5));
                }
            }
        }
    }

    private static void ensureSaPassword() throws SQLException {
        try (Connection ignored = DriverManager.getConnection(MASTER_URL, "sa", TARGET_PASSWORD)) {
            System.out.println("Đăng nhập sa/123456 thành công.");
            return;
        } catch (SQLException first) {
            try (Connection conn = DriverManager.getConnection(MASTER_URL, "sa", SETUP_PASSWORD);
                 Statement st = conn.createStatement()) {
                st.execute("ALTER LOGIN sa WITH PASSWORD = N'" + TARGET_PASSWORD + "', CHECK_POLICY = OFF");
                st.execute("ALTER LOGIN sa ENABLE");
                System.out.println("Đã đặt mật khẩu sa = 123456.");
            } catch (SQLException second) {
                throw new SQLException("Không đăng nhập được SQL Server bằng tài khoản sa ("
                        + first.getMessage() + ")", second);
            }
        }
    }

    private static List<String> splitGoBatches(String sql) {
        List<String> batches = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        for (String line : sql.split("\\R")) {
            if (line.trim().equalsIgnoreCase("GO")) {
                String batch = current.toString().trim();
                if (!batch.isEmpty()) {
                    batches.add(batch);
                }
                current.setLength(0);
            } else {
                current.append(line).append('\n');
            }
        }
        String tail = current.toString().trim();
        if (!tail.isEmpty()) {
            batches.add(tail);
        }
        return batches;
    }
}
