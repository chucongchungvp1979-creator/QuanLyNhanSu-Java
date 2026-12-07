package com.hrmgmt.ui;

import com.formdev.flatlaf.FlatClientProperties;
import com.hrmgmt.config.DatabaseConnection;
import com.hrmgmt.model.User;
import com.hrmgmt.service.AuthService;
import com.hrmgmt.util.ValidationException;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.WindowConstants;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.sql.SQLException;

/** Form 1: Đăng nhập hệ thống Quản lý Nhân sự. */
public class LoginFrame extends JFrame {

    private static final long serialVersionUID = 1L;

    private final AuthService authService = new AuthService();

    private final JTextField txtUsername = new JTextField("admin");
    private final JPasswordField txtPassword = new JPasswordField("123456");
    private final JCheckBox chkShowPassword = new JCheckBox("Hiện mật khẩu");
    private final JButton btnLogin = UiUtils.coloredButton("Đăng nhập hệ thống", UiUtils.COLOR_PRIMARY);
    private final JButton btnTestDb = UiUtils.button("Kiểm tra SQL Server");
    private final JLabel lblDbStatus = new JLabel("", SwingConstants.CENTER);
    private final char defaultEchoChar;

    public LoginFrame() {
        super("Đăng nhập - Phần mềm Quản lý Nhân sự");
        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        setResizable(false);
        setSize(520, 440);
        setLocationRelativeTo(null);

        defaultEchoChar = txtPassword.getEchoChar();

        JPanel root = new JPanel(new BorderLayout(0, 12));
        root.setBorder(BorderFactory.createEmptyBorder(20, 28, 18, 28));

        root.add(buildBanner(), BorderLayout.NORTH);
        root.add(buildForm(), BorderLayout.CENTER);
        root.add(buildFooter(), BorderLayout.SOUTH);

        setContentPane(root);
        getRootPane().setDefaultButton(btnLogin);

        wireEvents();
        updateConnectionStatus();
    }

    private JPanel buildBanner() {
        JPanel banner = new JPanel(new BorderLayout(0, 6));
        banner.setBackground(UiUtils.COLOR_PRIMARY);
        banner.setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));
        banner.putClientProperty(FlatClientProperties.STYLE, "arc: 12");

        JLabel lblTitle = new JLabel("PHẦN MỀM QUẢN LÝ NHÂN SỰ", SwingConstants.CENTER);
        lblTitle.setForeground(Color.WHITE);
        lblTitle.setFont(lblTitle.getFont().deriveFont(Font.BOLD, 19f));

        JLabel lblSub = new JLabel("Đồ án phần mềm Java - Khoa CNTT (HUBT)", SwingConstants.CENTER);
        lblSub.setForeground(new Color(0xDCEBFF));
        lblSub.setFont(lblSub.getFont().deriveFont(Font.PLAIN, 13f));

        banner.add(lblTitle, BorderLayout.CENTER);
        banner.add(lblSub, BorderLayout.SOUTH);
        return banner;
    }

    private JPanel buildForm() {
        JPanel card = new JPanel(new GridBagLayout());
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(0xD5DCE6)),
                BorderFactory.createEmptyBorder(16, 18, 16, 18)));

        UiUtils.placeholder(txtUsername, "Nhập tên đăng nhập (ví dụ: admin)");
        UiUtils.placeholder(txtPassword, "Nhập mật khẩu");
        txtUsername.setPreferredSize(new Dimension(240, 34));
        txtPassword.setPreferredSize(new Dimension(240, 34));
        btnLogin.setPreferredSize(new Dimension(200, 38));

        chkShowPassword.setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 8));
        btnTestDb.setBorder(BorderFactory.createEmptyBorder(5, 14, 5, 14));

        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(6, 4, 6, 8);
        c.anchor = GridBagConstraints.LINE_START;

        c.gridx = 0; c.gridy = 0;
        card.add(UiUtils.label("Tên đăng nhập:"), c);
        c.gridx = 1; c.weightx = 1.0; c.fill = GridBagConstraints.HORIZONTAL;
        card.add(txtUsername, c);

        c.gridx = 0; c.gridy = 1; c.weightx = 0; c.fill = GridBagConstraints.NONE;
        card.add(UiUtils.label("Mật khẩu:"), c);
        c.gridx = 1; c.weightx = 1.0; c.fill = GridBagConstraints.HORIZONTAL;
        card.add(txtPassword, c);

        c.gridx = 1; c.gridy = 2; c.insets = new Insets(2, 4, 8, 8);
        card.add(chkShowPassword, c);

        JPanel btnRow = new JPanel(new GridBagLayout());
        GridBagConstraints bc = new GridBagConstraints();
        bc.insets = new Insets(0, 4, 0, 4);
        btnRow.add(btnLogin, bc);
        btnRow.add(btnTestDb, bc);

        c.gridx = 0; c.gridy = 3; c.gridwidth = 2;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(8, 0, 4, 0);
        card.add(btnRow, c);

        JLabel hint = new JLabel("Tài khoản mẫu: admin / 123456 hoặc hr01 / 123456", SwingConstants.CENTER);
        hint.setForeground(UiUtils.COLOR_MUTED);
        hint.setFont(hint.getFont().deriveFont(Font.ITALIC, 12f));
        c.gridy = 4; c.insets = new Insets(6, 0, 0, 0);
        card.add(hint, c);

        return card;
    }

    private JPanel buildFooter() {
        JPanel footer = new JPanel(new BorderLayout());
        lblDbStatus.setFont(lblDbStatus.getFont().deriveFont(Font.BOLD, 12f));
        footer.add(lblDbStatus, BorderLayout.CENTER);
        return footer;
    }

    private void wireEvents() {
        chkShowPassword.addActionListener(e ->
                txtPassword.setEchoChar(chkShowPassword.isSelected() ? (char) 0 : defaultEchoChar));
        btnLogin.addActionListener(e -> performLogin());
        btnTestDb.addActionListener(e -> {
            if (updateConnectionStatus()) {
                UiUtils.showInfo(this, "Kết nối SQL Server thành công!\n" + DatabaseConnection.describeTarget());
            }
        });
    }

    public boolean updateConnectionStatus() {
        try {
            DatabaseConnection.testConnection();
            lblDbStatus.setText("● SQL Server đã kết nối: " + DatabaseConnection.describeTarget());
            lblDbStatus.setForeground(UiUtils.COLOR_SUCCESS);
            return true;
        } catch (SQLException ex) {
            lblDbStatus.setText("● Chưa kết nối SQL Server (" + ex.getMessage() + ")");
            lblDbStatus.setForeground(UiUtils.COLOR_DANGER);
            return false;
        }
    }

    private void performLogin() {
        try {
            String username = txtUsername.getText();
            String password = new String(txtPassword.getPassword());
            User user = authService.login(username, password);
            MainFrame mainFrame = new MainFrame(user);
            mainFrame.setVisible(true);
            mainFrame.initializeData();
            dispose();
        } catch (ValidationException ex) {
            UiUtils.showWarning(this, ex.getMessage());
            txtPassword.requestFocusInWindow();
        } catch (SQLException ex) {
            UiUtils.showDatabaseError(this, "đăng nhập hệ thống", ex);
        }
    }
}
