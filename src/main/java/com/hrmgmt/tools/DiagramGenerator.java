package com.hrmgmt.tools;

import javax.imageio.ImageIO;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** Sinh bộ 5 sơ đồ kỹ thuật sắc nét (PNG) cho báo cáo đồ án HUBT bằng Java2D. */
public class DiagramGenerator {

    private static final Color BG = Color.WHITE;
    private static final Color TEXT_DARK = new Color(0x1E293B);
    private static final Color TEXT_MUTED = new Color(0x475569);
    private static final Color BLUE_HEADER = new Color(0x1565C0);
    private static final Color BLUE_FILL = new Color(0xEFF6FF);
    private static final Color GREEN_HEADER = new Color(0x2E7D32);
    private static final Color GREEN_FILL = new Color(0xECFDF5);
    private static final Color ORANGE_HEADER = new Color(0xD97706);
    private static final Color ORANGE_FILL = new Color(0xFFFBEB);
    private static final Color PURPLE_HEADER = new Color(0x6D28D9);
    private static final Color PURPLE_FILL = new Color(0xF5F3FF);
    private static final Color LINE_COLOR = new Color(0x334155);

    public static void main(String[] args) throws IOException {
        Path outDir = Path.of(args.length > 0 ? args[0] : "docs/images");
        generateAll(outDir);
    }

    public static void generateAll(Path outDir) throws IOException {
        Files.createDirectories(outDir);
        drawErd(outDir.resolve("erd_diagram.png"));
        drawBfd(outDir.resolve("bfd_diagram.png"));
        drawUseCase(outDir.resolve("usecase_diagram.png"));
        drawArchitecture(outDir.resolve("architecture_diagram.png"));
        drawClassDiagram(outDir.resolve("class_diagram.png"));
        System.out.println("Đã sinh 5 sơ đồ PNG tại: " + outDir.toAbsolutePath());
    }

    private static Graphics2D initGraphics(BufferedImage img) {
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setColor(BG);
        g.fillRect(0, 0, img.getWidth(), img.getHeight());
        return g;
    }

    private static void drawTitle(Graphics2D g, String title, String subtitle, int width) {
        g.setColor(BLUE_HEADER);
        g.setFont(new Font("Segoe UI", Font.BOLD, 24));
        FontMetrics fm = g.getFontMetrics();
        g.drawString(title, (width - fm.stringWidth(title)) / 2, 42);

        g.setColor(TEXT_MUTED);
        g.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        FontMetrics fm2 = g.getFontMetrics();
        g.drawString(subtitle, (width - fm2.stringWidth(subtitle)) / 2, 68);
    }

    private static void drawEntityBox(Graphics2D g, int x, int y, int w, String header, Color hColor, String[] fields) {
        int headerH = 36;
        int rowH = 24;
        int totalH = headerH + fields.length * rowH + 10;

        g.setColor(new Color(0xE2E8F0));
        g.fillRoundRect(x + 4, y + 4, w, totalH, 12, 12);

        g.setColor(Color.WHITE);
        g.fillRoundRect(x, y, w, totalH, 12, 12);

        g.setColor(hColor);
        g.fillRoundRect(x, y, w, headerH, 12, 12);
        g.fillRect(x, y + headerH - 10, w, 10);

        g.setColor(Color.WHITE);
        g.setFont(new Font("Segoe UI", Font.BOLD, 15));
        g.drawString(header, x + 14, y + 23);

        g.setColor(hColor);
        g.setStroke(new BasicStroke(1.8f));
        g.drawRoundRect(x, y, w, totalH, 12, 12);

        g.setFont(new Font("Consolas", Font.PLAIN, 13));
        for (int i = 0; i < fields.length; i++) {
            int fy = y + headerH + 20 + i * rowH;
            String f = fields[i];
            if (f.startsWith("[PK]")) {
                g.setColor(new Color(0xB91C1C));
                g.setFont(new Font("Consolas", Font.BOLD, 13));
            } else if (f.startsWith("[FK]")) {
                g.setColor(new Color(0x1D4ED8));
                g.setFont(new Font("Consolas", Font.BOLD, 13));
            } else {
                g.setColor(TEXT_DARK);
                g.setFont(new Font("Consolas", Font.PLAIN, 13));
            }
            g.drawString(f, x + 12, fy);
        }
    }

    private static void drawArrow(Graphics2D g, int x1, int y1, int x2, int y2, String label) {
        g.setColor(LINE_COLOR);
        g.setStroke(new BasicStroke(2f));
        g.drawLine(x1, y1, x2, y2);

        double angle = Math.atan2(y2 - y1, x2 - x1);
        int len = 11;
        Polygon arrow = new Polygon();
        arrow.addPoint(x2, y2);
        arrow.addPoint((int) (x2 - len * Math.cos(angle - Math.PI / 6)),
                (int) (y2 - len * Math.sin(angle - Math.PI / 6)));
        arrow.addPoint((int) (x2 - len * Math.cos(angle + Math.PI / 6)),
                (int) (y2 - len * Math.sin(angle + Math.PI / 6)));
        g.fillPolygon(arrow);

        if (label != null && !label.isEmpty()) {
            int mx = (x1 + x2) / 2;
            int my = (y1 + y2) / 2;
            g.setFont(new Font("Segoe UI", Font.BOLD, 13));
            FontMetrics fm = g.getFontMetrics();
            int tw = fm.stringWidth(label) + 10;
            g.setColor(Color.WHITE);
            g.fillRoundRect(mx - tw / 2, my - 12, tw, 20, 6, 6);
            g.setColor(new Color(0x0F172A));
            g.drawString(label, mx - tw / 2 + 5, my + 3);
        }
    }

    private static void drawErd(Path out) throws IOException {
        int w = 1520, h = 920;
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = initGraphics(img);
        drawTitle(g, "SƠ ĐỒ LIÊN KẾT THỰC THỂ (ERD) - CSDL HRManagement",
                "Hệ quản trị Microsoft SQL Server 2022 — Gồm 5 bảng chuẩn hóa có ràng buộc PK / FK / UNIQUE / CHECK", w);

        drawEntityBox(g, 60, 120, 340, "dbo.departments (Phòng ban)", BLUE_HEADER, new String[]{
                "[PK] dept_id       VARCHAR(20)",
                "[UQ] dept_name     NVARCHAR(100)",
                "     phone         VARCHAR(15)",
                "     description   NVARCHAR(255)"
        });

        drawEntityBox(g, 60, 440, 340, "dbo.positions (Chức vụ)", PURPLE_HEADER, new String[]{
                "[PK] pos_id        VARCHAR(20)",
                "[UQ] pos_name      NVARCHAR(100)",
                "     base_salary   DECIMAL(15,2)",
                "     allowance     DECIMAL(15,2)"
        });

        drawEntityBox(g, 540, 140, 390, "dbo.employees (Nhân viên)", GREEN_HEADER, new String[]{
                "[PK] emp_id        VARCHAR(20)",
                "     full_name     NVARCHAR(100)",
                "     dob           DATE",
                "     gender        NVARCHAR(10)",
                "     phone         VARCHAR(15)",
                "     email         VARCHAR(100)",
                "     address       NVARCHAR(255)",
                "     hire_date     DATE",
                "[FK] dept_id       VARCHAR(20)",
                "[FK] pos_id        VARCHAR(20)",
                "     status        NVARCHAR(30)"
        });

        drawEntityBox(g, 1080, 140, 380, "dbo.salaries (Bảng lương)", ORANGE_HEADER, new String[]{
                "[PK] salary_id     INT IDENTITY",
                "[FK] emp_id        VARCHAR(20)",
                "[UQ] month         INT (1..12)",
                "[UQ] year          INT",
                "     work_days     INT (0..31)",
                "     overtime_hours DECIMAL(5,1)",
                "     base_salary   DECIMAL(15,2)",
                "     allowance     DECIMAL(15,2)",
                "     bonus         DECIMAL(15,2)",
                "     deduction     DECIMAL(15,2)",
                "     net_salary    DECIMAL(15,2)",
                "     note          NVARCHAR(255)"
        });

        drawEntityBox(g, 1080, 620, 380, "dbo.users (Tài khoản hệ thống)", new Color(0x334155), new String[]{
                "[PK] user_id       INT IDENTITY",
                "[UQ] username      VARCHAR(50)",
                "     password      VARCHAR(100)",
                "     full_name     NVARCHAR(100)",
                "     role          VARCHAR(20)",
                "     active        BIT"
        });

        // Connectors
        drawArrow(g, 400, 210, 540, 290, "1 : N (dept_id)");
        drawArrow(g, 400, 510, 540, 390, "1 : N (pos_id)");
        drawArrow(g, 930, 260, 1080, 260, "1 : N (emp_id)");

        // Legend box
        g.setColor(BLUE_FILL);
        g.fillRoundRect(60, 700, 870, 130, 12, 12);
        g.setColor(BLUE_HEADER);
        g.drawRoundRect(60, 700, 870, 130, 12, 12);
        g.setFont(new Font("Segoe UI", Font.BOLD, 15));
        g.drawString("QUY TẮC TOÀN VẸN & VIEW TỔNG HỢP:", 82, 732);
        g.setColor(TEXT_DARK);
        g.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        g.drawString("• FK_employees_departments & FK_employees_positions: ON DELETE NO ACTION (Chặn xóa Phòng ban/Chức vụ còn nhân viên).", 82, 760);
        g.drawString("• FK_salaries_employees: ON DELETE CASCADE; UQ_salaries_emp_period: mỗi nhân viên chỉ có 1 bảng lương / tháng / năm.", 82, 786);
        g.drawString("• Hai View hỗ trợ truy vấn UI: dbo.vw_employee_detail và dbo.vw_payroll_detail.", 82, 812);

        g.dispose();
        ImageIO.write(img, "PNG", out.toFile());
    }

    private static void drawRoundedNode(Graphics2D g, int x, int y, int w, int h, String text, Color fill, Color border, Color textColor, boolean bold) {
        g.setColor(fill);
        g.fillRoundRect(x, y, w, h, 12, 12);
        g.setColor(border);
        g.setStroke(new BasicStroke(2f));
        g.drawRoundRect(x, y, w, h, 12, 12);

        g.setColor(textColor);
        g.setFont(new Font("Segoe UI", bold ? Font.BOLD : Font.PLAIN, bold ? 14 : 13));
        FontMetrics fm = g.getFontMetrics();
        String[] lines = text.split("\n");
        int startY = y + (h - lines.length * fm.getHeight()) / 2 + fm.getAscent();
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i];
            g.drawString(line, x + (w - fm.stringWidth(line)) / 2, startY + i * fm.getHeight());
        }
    }

    private static void drawBfd(Path out) throws IOException {
        int w = 1520, h = 840;
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = initGraphics(img);
        drawTitle(g, "BIỂU ĐỒ PHÂN RÃ CHỨC NĂNG (BFD)",
                "Phân cấp các nhóm chức năng chính của Phần mềm Quản lý Nhân sự", w);

        int rootW = 360, rootH = 60, rootX = (w - rootW) / 2, rootY = 105;
        drawRoundedNode(g, rootX, rootY, rootW, rootH, "HỆ THỐNG QUẢN LÝ NHÂN SỰ", BLUE_HEADER, BLUE_HEADER, Color.WHITE, true);

        String[] headers = {
                "1. Hệ thống &\nĐăng nhập",
                "2. Tổng quan &\nThống kê",
                "3. Quản lý Phòng ban\n& Chức vụ",
                "4. Quản lý Hồ sơ\nNhân sự",
                "5. Chấm công &\nTính lương"
        };
        String[][] leaves = {
                {"Đăng nhập tài khoản", "Kiểm tra kết nối SQL", "Làm mới / Đăng xuất"},
                {"Xem 4 thẻ KPI tổng hợp", "Biểu đồ nhân sự phòng ban", "Bảng quỹ lương theo đơn vị"},
                {"Thêm / Sửa Phòng ban", "Xóa & Tìm Phòng ban", "Thêm / Sửa / Xóa Chức vụ"},
                {"Thêm / Sửa hồ sơ NV", "Xóa & Kiểm tra hợp lệ", "Tìm kiếm, Lọc, Xuất CSV"},
                {"Chấm công tháng/năm", "Tính lương nhanh cả tháng", "Thêm/Sửa/Xóa & Xuất CSV"}
        };
        Color[] fills = {BLUE_FILL, GREEN_FILL, PURPLE_FILL, ORANGE_FILL, new Color(0xECFEFF)};
        Color[] borders = {BLUE_HEADER, GREEN_HEADER, PURPLE_HEADER, ORANGE_HEADER, new Color(0x0E7490)};

        int busY = 210;
        g.setColor(LINE_COLOR);
        g.setStroke(new BasicStroke(2f));
        g.drawLine(w / 2, rootY + rootH, w / 2, busY);

        int colW = 250, gap = 36;
        int startX = (w - (5 * colW + 4 * gap)) / 2;
        g.drawLine(startX + colW / 2, busY, startX + 4 * (colW + gap) + colW / 2, busY);

        for (int i = 0; i < 5; i++) {
            int cx = startX + i * (colW + gap);
            int midX = cx + colW / 2;
            g.setColor(LINE_COLOR);
            g.drawLine(midX, busY, midX, 250);
            drawRoundedNode(g, cx, 250, colW, 64, headers[i], borders[i], borders[i], Color.WHITE, true);

            g.setColor(LINE_COLOR);
            g.drawLine(midX, 314, midX, 360);
            for (int j = 0; j < leaves[i].length; j++) {
                int ly = 370 + j * 96;
                if (j > 0) {
                    g.setColor(LINE_COLOR);
                    g.drawLine(midX, ly - 32, midX, ly);
                }
                drawRoundedNode(g, cx + 10, ly, colW - 20, 64, leaves[i][j], fills[i], borders[i], TEXT_DARK, false);
            }
        }

        g.dispose();
        ImageIO.write(img, "PNG", out.toFile());
    }

    private static void drawActor(Graphics2D g, int cx, int cy, String label) {
        g.setColor(BLUE_HEADER);
        g.setStroke(new BasicStroke(2.5f));
        g.drawOval(cx - 18, cy - 55, 36, 36);
        g.drawLine(cx, cy - 19, cx, cy + 22);
        g.drawLine(cx - 26, cy - 4, cx + 26, cy - 4);
        g.drawLine(cx, cy + 22, cx - 22, cy + 56);
        g.drawLine(cx, cy + 22, cx + 22, cy + 56);

        g.setColor(TEXT_DARK);
        g.setFont(new Font("Segoe UI", Font.BOLD, 14));
        FontMetrics fm = g.getFontMetrics();
        g.drawString(label, cx - fm.stringWidth(label) / 2, cy + 80);
    }

    private static void drawUseCaseOval(Graphics2D g, int x, int y, int w, int h, String text) {
        g.setColor(BLUE_FILL);
        g.fillOval(x, y, w, h);
        g.setColor(BLUE_HEADER);
        g.setStroke(new BasicStroke(1.8f));
        g.drawOval(x, y, w, h);

        g.setColor(TEXT_DARK);
        g.setFont(new Font("Segoe UI", Font.BOLD, 13));
        FontMetrics fm = g.getFontMetrics();
        g.drawString(text, x + (w - fm.stringWidth(text)) / 2, y + (h + fm.getAscent()) / 2 - 3);
    }

    private static void drawUseCase(Path out) throws IOException {
        int w = 1480, h = 860;
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = initGraphics(img);
        drawTitle(g, "BIỂU ĐỒ USE CASE TỔNG QUÁT",
                "Tác nhân Quản trị viên (ADMIN) và Chuyên viên Nhân sự (HR)", w);

        // System boundary
        int bx = 320, by = 110, bw = 840, bh = 690;
        g.setColor(new Color(0xF8FAFC));
        g.fillRoundRect(bx, by, bw, bh, 18, 18);
        g.setColor(new Color(0x94A3B8));
        g.setStroke(new BasicStroke(2f));
        g.drawRoundRect(bx, by, bw, bh, 18, 18);
        g.setColor(BLUE_HEADER);
        g.setFont(new Font("Segoe UI", Font.BOLD, 16));
        g.drawString("Hệ thống Phần mềm Quản lý Nhân sự (Java Swing + SQL Server)", bx + 20, by + 30);

        drawActor(g, 140, 320, "Quản trị viên (ADMIN)");
        drawActor(g, 1340, 440, "Nhân viên Nhân sự (HR)");

        String[] useCases = {
                "UC1: Đăng nhập & Kiểm tra kết nối SQL",
                "UC2: Xem Dashboard thống kê nhân sự & lương",
                "UC3: Quản lý Phòng ban (Thêm/Sửa/Xóa/Tìm)",
                "UC4: Quản lý Chức vụ & Mức lương cơ bản",
                "UC5: Quản lý Hồ sơ Nhân sự (CRUD + Tìm/Lọc)",
                "UC6: Chấm công & Tính lương hàng tháng",
                "UC7: Tính lương nhanh cả tháng tự động",
                "UC8: Xuất danh sách nhân sự & bảng lương CSV"
        };

        int ovalW = 470, ovalH = 58, ovalX = 505;
        for (int i = 0; i < useCases.length; i++) {
            int oy = 160 + i * 76;
            drawUseCaseOval(g, ovalX, oy, ovalW, ovalH, useCases[i]);

            // Connect Admin to all 8 UCs
            g.setColor(LINE_COLOR);
            g.setStroke(new BasicStroke(1.4f));
            g.drawLine(175, 320, ovalX, oy + ovalH / 2);

            // Connect HR to UC1, UC2, UC5, UC6, UC7, UC8
            if (i == 0 || i == 1 || i >= 4) {
                g.setColor(GREEN_HEADER);
                g.drawLine(1305, 440, ovalX + ovalW, oy + ovalH / 2);
            }
        }

        g.dispose();
        ImageIO.write(img, "PNG", out.toFile());
    }

    private static void drawArchitecture(Path out) throws IOException {
        int w = 1480, h = 760;
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = initGraphics(img);
        drawTitle(g, "KIẾN TRÚC PHÂN LỚP (3-LAYER + JDBC)",
                "Tổ chức mã nguồn theo chuẩn mô hình UI - Service - DAO - Database", w);

        String[] titles = {
                "TẦNG GIAO DIỆN (UI Layer - Swing + FlatLaf 3.5.4)",
                "TẦNG NGHIỆP VỤ (Service & Validation Layer)",
                "TẦNG TRUY CẬP DỮ LIỆU (DAO Layer - JDBC PreparedStatement)",
                "TẦNG CƠ SỞ DỮ LIỆU (Microsoft SQL Server 2022)"
        };
        String[] details = {
                "LoginFrame  |  MainFrame  |  DashboardPanel  |  DepartmentPositionPanel  |  EmployeePanel  |  SalaryPanel",
                "AuthService  |  DepartmentService  |  PositionService  |  EmployeeService  |  SalaryService  |  ValidationUtil",
                "UserDAO  |  DepartmentDAO  |  PositionDAO  |  EmployeeDAO  |  SalaryDAO  |  StatsDAO  |  DatabaseConnection",
                "CSDL HRManagement: dbo.users, dbo.departments, dbo.positions, dbo.employees, dbo.salaries + 2 Views"
        };
        Color[] fills = {BLUE_FILL, GREEN_FILL, PURPLE_FILL, ORANGE_FILL};
        Color[] borders = {BLUE_HEADER, GREEN_HEADER, PURPLE_HEADER, ORANGE_HEADER};

        int boxW = 1220, boxH = 108, boxX = (w - boxW) / 2;
        for (int i = 0; i < 4; i++) {
            int y = 115 + i * 155;
            g.setColor(fills[i]);
            g.fillRoundRect(boxX, y, boxW, boxH, 14, 14);
            g.setColor(borders[i]);
            g.setStroke(new BasicStroke(2.2f));
            g.drawRoundRect(boxX, y, boxW, boxH, 14, 14);

            g.fillRoundRect(boxX, y, boxW, 38, 14, 14);
            g.fillRect(boxX, y + 26, boxW, 12);

            g.setColor(Color.WHITE);
            g.setFont(new Font("Segoe UI", Font.BOLD, 16));
            g.drawString(titles[i], boxX + 20, y + 25);

            g.setColor(TEXT_DARK);
            g.setFont(new Font("Consolas", Font.BOLD, 14));
            FontMetrics fm = g.getFontMetrics();
            g.drawString(details[i], boxX + (boxW - fm.stringWidth(details[i])) / 2, y + 78);

            if (i < 3) {
                drawArrow(g, w / 2, y + boxH, w / 2, y + 155, "");
            }
        }

        g.dispose();
        ImageIO.write(img, "PNG", out.toFile());
    }

    private static void drawClassDiagram(Path out) throws IOException {
        int w = 1540, h = 900;
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = initGraphics(img);
        drawTitle(g, "SƠ ĐỒ LỚP CHÍNH (CLASS DIAGRAM)",
                "Liên kết giữa các gói model, dao, service và ui trong package com.hrmgmt", w);

        drawEntityBox(g, 50, 115, 330, "<<model>> Department", BLUE_HEADER, new String[]{
                "- deptId : String",
                "- deptName : String",
                "- phone : String",
                "- employeeCount : int"
        });
        drawEntityBox(g, 50, 310, 330, "<<model>> Position", BLUE_HEADER, new String[]{
                "- posId : String",
                "- posName : String",
                "- baseSalary : BigDecimal",
                "- allowance : BigDecimal"
        });
        drawEntityBox(g, 50, 505, 330, "<<model>> Employee", BLUE_HEADER, new String[]{
                "- empId, fullName, gender",
                "- dob, hireDate : LocalDate",
                "- phone, email, address",
                "- deptId, posId, status"
        });
        drawEntityBox(g, 50, 700, 330, "<<model>> SalaryRecord", BLUE_HEADER, new String[]{
                "- salaryId, empId, month, year",
                "- workDays, overtimeHours",
                "- bonus, deduction, netSalary",
                "+ calculateNetSalary(...)"
        });

        drawEntityBox(g, 470, 140, 320, "<<dao>> DepartmentDAO", PURPLE_HEADER, new String[]{
                "+ findAll() : List",
                "+ search(keyword) : List",
                "+ insert(Department)",
                "+ update(Department)",
                "+ delete(deptId)"
        });
        drawEntityBox(g, 470, 375, 320, "<<dao>> EmployeeDAO", PURPLE_HEADER, new String[]{
                "+ search(kw,dept,pos,st)",
                "+ findById(empId)",
                "+ insert(Employee)",
                "+ update(Employee)",
                "+ delete(empId)"
        });
        drawEntityBox(g, 470, 620, 320, "<<dao>> SalaryDAO", PURPLE_HEADER, new String[]{
                "+ search(m,y,dept,kw)",
                "+ insert(SalaryRecord)",
                "+ update(SalaryRecord)",
                "+ delete(salaryId)",
                "+ generateMonthlyPayroll()"
        });

        drawEntityBox(g, 870, 140, 310, "<<service>> DepartmentService", GREEN_HEADER, new String[]{
                "- dao : DepartmentDAO",
                "+ add / update / delete",
                "+ search(keyword)"
        });
        drawEntityBox(g, 870, 375, 310, "<<service>> EmployeeService", GREEN_HEADER, new String[]{
                "- dao : EmployeeDAO",
                "+ add / update / delete",
                "+ exportCsv(path, list)"
        });
        drawEntityBox(g, 870, 620, 310, "<<service>> SalaryService", GREEN_HEADER, new String[]{
                "- salaryDAO, employeeDAO",
                "+ add / update / delete",
                "+ generateMonthlyPayroll()"
        });

        drawEntityBox(g, 1245, 160, 250, "<<ui>> LoginFrame", ORANGE_HEADER, new String[]{
                "- authService",
                "+ updateConnectionStatus()",
                "- performLogin()"
        });
        drawEntityBox(g, 1245, 360, 250, "<<ui>> MainFrame", ORANGE_HEADER, new String[]{
                "- dashboardPanel",
                "- deptPosPanel",
                "- employeePanel",
                "- salaryPanel"
        });
        drawEntityBox(g, 1245, 580, 250, "<<ui>> CRUD Panels", ORANGE_HEADER, new String[]{
                "DepartmentPositionPanel",
                "EmployeePanel",
                "SalaryPanel",
                "+ refreshData()"
        });

        // Arrows DAO -> Service -> UI
        drawArrow(g, 870, 210, 790, 210, "");
        drawArrow(g, 870, 445, 790, 445, "");
        drawArrow(g, 870, 695, 790, 695, "");
        drawArrow(g, 1245, 445, 1180, 445, "");
        drawArrow(g, 1245, 650, 1180, 650, "");
        drawArrow(g, 470, 445, 380, 560, "");
        drawArrow(g, 470, 695, 380, 745, "");

        g.dispose();
        ImageIO.write(img, "PNG", out.toFile());
    }
}
