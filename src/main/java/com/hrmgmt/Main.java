package com.hrmgmt;

import com.formdev.flatlaf.FlatLightLaf;
import com.hrmgmt.ui.LoginFrame;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import java.awt.Font;

/** Điểm khởi chạy chính của Phần mềm Quản lý Nhân sự. */
public final class Main {

    private Main() {
    }

    public static void main(String[] args) {
        FlatLightLaf.setup();
        UIManager.put("defaultFont", new Font("Segoe UI", Font.PLAIN, 13));
        UIManager.put("Button.arc", 8);
        UIManager.put("Component.arc", 8);
        UIManager.put("TextComponent.arc", 8);

        SwingUtilities.invokeLater(() -> new LoginFrame().setVisible(true));
    }
}
