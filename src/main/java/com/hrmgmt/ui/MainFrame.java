package com.hrmgmt.ui;

import com.formdev.flatlaf.FlatClientProperties;
import com.hrmgmt.config.DatabaseConnection;
import com.hrmgmt.model.User;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.KeyStroke;
import javax.swing.WindowConstants;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.sql.SQLException;

/** Form 2: Cửa sổ chính điều hướng toàn bộ các chức năng Quản lý Nhân sự. */
public class MainFrame extends JFrame {

    private static final long serialVersionUID = 1L;
    private static final String APP_TITLE = "Phần mềm Quản lý Nhân sự";

    private final User currentUser;
    private final DashboardPanel dashboardPanel = new DashboardPanel();
    private final DepartmentPositionPanel deptPosPanel = new DepartmentPositionPanel();
    private final EmployeePanel employeePanel = new EmployeePanel();
    private final SalaryPanel salaryPanel = new SalaryPanel();

    private final JTabbedPane tabs = new JTabbedPane();
    private final JLabel lblStatus = new JLabel();

    public MainFrame(User user) {
        super(APP_TITLE);
        this.currentUser = user;
        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1180, 740));
        setSize(1360, 840);
        setLocationRelativeTo(null);

        setJMenuBar(buildMenuBar());

        tabs.addTab("1. Tổng quan hệ thống", dashboardPanel);
        tabs.addTab("2. Phòng ban & Chức vụ", deptPosPanel);
        tabs.addTab("3. Hồ sơ Nhân sự", employeePanel);
        tabs.addTab("4. Chấm công & Tính lương", salaryPanel);
        tabs.putClientProperty(FlatClientProperties.STYLE, "tabHeight: 38; font: bold +1");
        tabs.addChangeListener(e -> refreshSelectedTab());

        JPanel root = new JPanel(new BorderLayout());
        root.add(buildHeader(), BorderLayout.NORTH);
        root.add(tabs, BorderLayout.CENTER);
        root.add(buildStatusBar(), BorderLayout.SOUTH);
        setContentPane(root);
    }

    public void initializeData() {
        setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        try {
            if (checkConnection(false)) {
                refreshAll();
            }
        } finally {
            setCursor(Cursor.getDefaultCursor());
        }
    }

    public void selectTab(int index) {
        if (index >= 0 && index < tabs.getTabCount()) {
            tabs.setSelectedIndex(index);
            refreshSelectedTab();
        }
    }

    public DashboardPanel getDashboardPanel() {
        return dashboardPanel;
    }

    public DepartmentPositionPanel getDeptPosPanel() {
        return deptPosPanel;
    }

    public EmployeePanel getEmployeePanel() {
        return employeePanel;
    }

    public SalaryPanel getSalaryPanel() {
        return salaryPanel;
    }

    private JComponent buildHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBorder(BorderFactory.createEmptyBorder(10, 16, 6, 16));

        JLabel title = new JLabel("HỆ THỐNG QUẢN LÝ NHÂN SỰ DOANH NGHIỆP");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 20f));
        title.setForeground(UiUtils.COLOR_PRIMARY);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        String userText = currentUser != null
                ? "Xin chào: " + currentUser.getFullName() + " [" + currentUser.getRole() + "]"
                : "Xin chào: Quản trị viên";
        JLabel lblUser = new JLabel(userText);
        lblUser.setFont(lblUser.getFont().deriveFont(Font.BOLD, 13f));
        lblUser.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 14));
        lblUser.setMinimumSize(lblUser.getPreferredSize());

        JButton btnRefresh = UiUtils.button("Làm mới (F5)");
        JButton btnLogout = UiUtils.coloredButton("Đăng xuất", UiUtils.COLOR_MUTED);
        btnRefresh.addActionListener(e -> refreshAll());
        btnLogout.addActionListener(e -> logout());

        right.add(lblUser);
        right.add(btnRefresh);
        right.add(btnLogout);

        header.add(title, BorderLayout.WEST);
        header.add(right, BorderLayout.EAST);
        return header;
    }

    private JMenuBar buildMenuBar() {
        JMenuBar bar = new JMenuBar();

        JMenu mSystem = new JMenu("Hệ thống");
        JMenuItem miTest = new JMenuItem("Kiểm tra kết nối SQL Server");
        miTest.addActionListener(e -> checkConnection(true));

        JMenuItem miRefresh = new JMenuItem("Làm mới toàn bộ dữ liệu");
        miRefresh.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_F5, 0));
        miRefresh.addActionListener(e -> refreshAll());

        JMenuItem miLogout = new JMenuItem("Đăng xuất");
        miLogout.addActionListener(e -> logout());

        JMenuItem miExit = new JMenuItem("Thoát chương trình");
        miExit.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_Q, InputEvent.CTRL_DOWN_MASK));
        miExit.addActionListener(e -> dispose());

        mSystem.add(miTest);
        mSystem.add(miRefresh);
        mSystem.addSeparator();
        mSystem.add(miLogout);
        mSystem.add(miExit);

        JMenu mForms = new JMenu("Mở Form riêng");
        JMenuItem miDeptForm = new JMenuItem("Form Quản lý Phòng ban & Chức vụ");
        miDeptForm.addActionListener(e -> openStandaloneForm("Quản lý Phòng ban & Chức vụ", new DepartmentPositionPanel()));
        JMenuItem miEmpForm = new JMenuItem("Form Quản lý Hồ sơ Nhân sự");
        miEmpForm.addActionListener(e -> openStandaloneForm("Quản lý Hồ sơ Nhân sự", new EmployeePanel()));
        JMenuItem miSalForm = new JMenuItem("Form Quản lý Chấm công & Tính lương");
        miSalForm.addActionListener(e -> openStandaloneForm("Quản lý Chấm công & Tính lương", new SalaryPanel()));

        mForms.add(miDeptForm);
        mForms.add(miEmpForm);
        mForms.add(miSalForm);

        JMenu mHelp = new JMenu("Trợ giúp");
        JMenuItem miAbout = new JMenuItem("Thông tin đồ án & Công thức lương");
        miAbout.addActionListener(e -> UiUtils.showInfo(this,
                "Phần mềm Quản lý Nhân sự - Đồ án phần mềm Java (Khoa CNTT - HUBT)\n"
                + "Công nghệ: Java 17, Swing + FlatLaf 3.5.4, JDBC SQL Server.\n\n"
                + "Công thức tính lương:\n"
                + "Thực lĩnh = (Lương cơ bản / 26 * Số ngày công) + Phụ cấp + (Giờ tăng ca * 50.000) + Thưởng - Khấu trừ."));
        mHelp.add(miAbout);

        bar.add(mSystem);
        bar.add(mForms);
        bar.add(mHelp);
        return bar;
    }

    private JPanel buildStatusBar() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(0xD8DEE6)),
                BorderFactory.createEmptyBorder(5, 16, 5, 16)));
        lblStatus.setFont(lblStatus.getFont().deriveFont(12f));
        bar.add(lblStatus, BorderLayout.WEST);

        JLabel copy = new JLabel("Đồ án phần mềm Java - Khoa CNTT HUBT");
        copy.setForeground(UiUtils.COLOR_MUTED);
        copy.setFont(copy.getFont().deriveFont(12f));
        bar.add(copy, BorderLayout.EAST);
        return bar;
    }

    private void openStandaloneForm(String title, JPanel panel) {
        JFrame frame = new JFrame(title + " - Phần mềm Quản lý Nhân sự");
        frame.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        frame.setSize(1220, 740);
        frame.setLocationRelativeTo(this);
        frame.setContentPane(panel);
        if (panel instanceof Refreshable r) {
            r.refreshData();
        }
        frame.setVisible(true);
    }

    private void refreshSelectedTab() {
        if (tabs.getSelectedComponent() instanceof Refreshable r) {
            r.refreshData();
        }
    }

    private void refreshAll() {
        dashboardPanel.refreshData();
        deptPosPanel.refreshData();
        employeePanel.refreshData();
        salaryPanel.refreshData();
    }

    private boolean checkConnection(boolean showPopup) {
        try {
            DatabaseConnection.testConnection();
            lblStatus.setText("● Đã kết nối SQL Server: " + DatabaseConnection.describeTarget());
            lblStatus.setForeground(UiUtils.COLOR_SUCCESS);
            if (showPopup) {
                UiUtils.showInfo(this, "Kết nối SQL Server ổn định!\n" + DatabaseConnection.describeTarget());
            }
            return true;
        } catch (SQLException ex) {
            lblStatus.setText("● Mất kết nối SQL Server: " + ex.getMessage());
            lblStatus.setForeground(UiUtils.COLOR_DANGER);
            if (showPopup) {
                UiUtils.showDatabaseError(this, "kiểm tra kết nối CSDL", ex);
            }
            return false;
        }
    }

    private void logout() {
        if (UiUtils.confirm(this, "Bạn có muốn đăng xuất khỏi hệ thống?", "Xác nhận đăng xuất")) {
            dispose();
            new LoginFrame().setVisible(true);
        }
    }
}
