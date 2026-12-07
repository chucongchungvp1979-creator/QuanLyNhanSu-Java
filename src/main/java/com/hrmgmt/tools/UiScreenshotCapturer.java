package com.hrmgmt.tools;

import com.formdev.flatlaf.FlatLightLaf;
import com.hrmgmt.model.User;
import com.hrmgmt.service.AuthService;
import com.hrmgmt.ui.LoginFrame;
import com.hrmgmt.ui.MainFrame;

import javax.imageio.ImageIO;
import javax.swing.JFrame;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Khởi chạy giao diện Swing + FlatLaf kết nối SQL Server thật và chụp ảnh màn hình từng Form
 * lưu vào docs/images/ để chèn vào Chương 3 của quyển báo cáo Word.
 */
public class UiScreenshotCapturer {

    public static void main(String[] args) throws Exception {
        Path outDir = Path.of(args.length > 0 ? args[0] : "docs/images");
        Files.createDirectories(outDir);

        FlatLightLaf.setup();
        UIManager.put("defaultFont", new Font("Segoe UI", Font.PLAIN, 13));
        UIManager.put("Button.arc", 8);
        UIManager.put("Component.arc", 8);
        UIManager.put("TextComponent.arc", 8);

        // 1. Capture LoginFrame
        LoginFrame[] loginHolder = new LoginFrame[1];
        SwingUtilities.invokeAndWait(() -> {
            LoginFrame lf = new LoginFrame();
            lf.setVisible(true);
            lf.validate();
            loginHolder[0] = lf;
        });
        Thread.sleep(300);
        captureFrame(loginHolder[0], outDir.resolve("screen_01_login.png"));
        SwingUtilities.invokeAndWait(() -> loginHolder[0].dispose());

        // Authenticate real admin user from SQL Server
        User admin = new AuthService().login("admin", "123456");

        // 2. Capture MainFrame tabs
        MainFrame[] mainHolder = new MainFrame[1];
        SwingUtilities.invokeAndWait(() -> {
            MainFrame mf = new MainFrame(admin);
            mf.setVisible(true);
            mf.initializeData();
            mf.validate();
            mainHolder[0] = mf;
        });
        Thread.sleep(350);
        captureFrame(mainHolder[0], outDir.resolve("screen_02_dashboard.png"));

        // Tab 2: Phòng ban & Chức vụ
        SwingUtilities.invokeAndWait(() -> {
            mainHolder[0].selectTab(1);
            mainHolder[0].getDeptPosPanel().selectFirstRows();
            mainHolder[0].validate();
        });
        Thread.sleep(300);
        captureFrame(mainHolder[0], outDir.resolve("screen_03_department_position.png"));

        // Tab 3: Hồ sơ Nhân sự (CRUD form populated with row 0)
        SwingUtilities.invokeAndWait(() -> {
            mainHolder[0].selectTab(2);
            mainHolder[0].getEmployeePanel().selectRow(0);
            mainHolder[0].validate();
        });
        Thread.sleep(300);
        captureFrame(mainHolder[0], outDir.resolve("screen_04_employee_crud.png"));

        // Tab 3 filtered by PB04 (Tìm kiếm & Lọc)
        SwingUtilities.invokeAndWait(() -> {
            mainHolder[0].getEmployeePanel().filterByDepartmentCode("PB04");
            mainHolder[0].getEmployeePanel().selectRow(0);
            mainHolder[0].validate();
        });
        Thread.sleep(300);
        captureFrame(mainHolder[0], outDir.resolve("screen_05_employee_search.png"));

        // Tab 4: Chấm công & Tính lương (11/2026)
        SwingUtilities.invokeAndWait(() -> {
            mainHolder[0].selectTab(3);
            mainHolder[0].getSalaryPanel().filterPeriodAndSelectFirst(11, 2026);
            mainHolder[0].validate();
        });
        Thread.sleep(300);
        captureFrame(mainHolder[0], outDir.resolve("screen_06_salary_payroll.png"));

        SwingUtilities.invokeAndWait(() -> mainHolder[0].dispose());
        System.out.println("Đã chụp đủ 6 ảnh giao diện thực tế tại: " + outDir.toAbsolutePath());
        System.exit(0);
    }

    private static void captureFrame(JFrame frame, Path outFile) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            int w = Math.max(1, frame.getWidth());
            int h = Math.max(1, frame.getHeight());
            BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
            Graphics2D g2 = img.createGraphics();
            frame.paintAll(g2);
            g2.dispose();
            try {
                ImageIO.write(img, "PNG", outFile.toFile());
            } catch (Exception ex) {
                throw new RuntimeException(ex);
            }
        });
    }
}
