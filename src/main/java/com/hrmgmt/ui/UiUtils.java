package com.hrmgmt.ui;

import com.formdev.flatlaf.FlatClientProperties;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.border.Border;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableColumnModel;
import java.awt.Color;
import java.awt.Component;
import java.awt.GridBagConstraints;
import java.awt.Insets;
import java.sql.SQLException;

/** Tiện ích dựng giao diện Swing + FlatLaf đồng bộ cho các Form. */
public final class UiUtils {

    public static final Color COLOR_PRIMARY = new Color(0x1565C0);
    public static final Color COLOR_SUCCESS = new Color(0x2E7D32);
    public static final Color COLOR_WARNING = new Color(0xEF6C00);
    public static final Color COLOR_DANGER = new Color(0xC62828);
    public static final Color COLOR_MUTED = new Color(0x546E7A);

    private UiUtils() {
    }

    public static JButton button(String text) {
        JButton b = new JButton(text);
        b.setFocusable(false);
        b.setMargin(new Insets(5, 14, 5, 14));
        b.putClientProperty(FlatClientProperties.STYLE, "arc: 8");
        return b;
    }

    public static JButton coloredButton(String text, Color background) {
        JButton b = button(text);
        String hex = String.format("#%06X", background.getRGB() & 0xFFFFFF);
        b.putClientProperty(FlatClientProperties.STYLE,
                "arc: 8; font: bold; foreground: #FFFFFF; background: " + hex
                        + "; borderColor: " + hex + "; focusedBorderColor: " + hex);
        return b;
    }

    public static Border titledBorder(String title) {
        return BorderFactory.createCompoundBorder(
                BorderFactory.createTitledBorder(title),
                BorderFactory.createEmptyBorder(4, 8, 8, 8));
    }

    public static JLabel label(String text) {
        JLabel lbl = new JLabel(text);
        lbl.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 12));
        lbl.setMinimumSize(lbl.getPreferredSize());
        return lbl;
    }

    public static void addField(JPanel form, int row, int col, String label, JComponent field) {
        JLabel lbl = label(label);

        GridBagConstraints lc = new GridBagConstraints();
        lc.gridx = col * 2;
        lc.gridy = row;
        lc.weightx = 0.0;
        lc.anchor = GridBagConstraints.LINE_START;
        lc.insets = new Insets(5, col == 0 ? 4 : 16, 5, 6);
        form.add(lbl, lc);

        GridBagConstraints fc = new GridBagConstraints();
        fc.gridx = col * 2 + 1;
        fc.gridy = row;
        fc.weightx = 1.0;
        fc.fill = GridBagConstraints.HORIZONTAL;
        fc.insets = new Insets(5, 0, 5, 4);
        form.add(field, fc);
    }

    public static void addFullRow(JPanel form, int row, int columns, JComponent component) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.gridy = row;
        c.gridwidth = columns * 2;
        c.anchor = GridBagConstraints.LINE_START;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(8, 0, 0, 0);
        form.add(component, c);
    }

    public static void placeholder(JComponent field, String text) {
        field.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, text);
    }

    public static DefaultTableModel readOnlyModel(String[] columns) {
        return new DefaultTableModel(columns, 0) {
            private static final long serialVersionUID = 1L;

            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    public static JTable table(DefaultTableModel model) {
        JTable table = new JTable(model);
        table.setRowHeight(28);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setFillsViewportHeight(true);
        table.setShowHorizontalLines(true);
        table.setShowVerticalLines(false);
        table.getTableHeader().setReorderingAllowed(false);
        table.getTableHeader().putClientProperty(FlatClientProperties.STYLE, "font: bold; height: 30");
        return table;
    }

    public static void columnWidths(JTable table, int... widths) {
        TableColumnModel cm = table.getColumnModel();
        for (int i = 0; i < widths.length && i < cm.getColumnCount(); i++) {
            cm.getColumn(i).setPreferredWidth(widths[i]);
        }
    }

    public static void alignColumns(JTable table, int alignment, int... columns) {
        DefaultTableCellRenderer renderer = new DefaultTableCellRenderer();
        renderer.setHorizontalAlignment(alignment);
        for (int col : columns) {
            table.getColumnModel().getColumn(col).setCellRenderer(renderer);
        }
    }

    public static void centerColumns(JTable table, int... columns) {
        alignColumns(table, SwingConstants.CENTER, columns);
    }

    public static void rightColumns(JTable table, int... columns) {
        alignColumns(table, SwingConstants.RIGHT, columns);
    }

    public static void selectRow(JTable table, int row) {
        if (row >= 0 && row < table.getRowCount()) {
            table.setRowSelectionInterval(row, row);
            table.scrollRectToVisible(table.getCellRect(row, 0, true));
        }
    }

    public static void showInfo(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "Thông báo", JOptionPane.INFORMATION_MESSAGE);
    }

    public static void showWarning(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "Dữ liệu không hợp lệ", JOptionPane.WARNING_MESSAGE);
    }

    public static void showError(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "Lỗi", JOptionPane.ERROR_MESSAGE);
    }

    public static void showDatabaseError(Component parent, String action, SQLException ex) {
        showError(parent, "Lỗi cơ sở dữ liệu khi " + action + ":\n" + ex.getMessage()
                + "\n\n(Mã lỗi SQL Server: " + ex.getErrorCode() + ", SQLState: " + ex.getSQLState() + ")");
    }

    public static boolean confirm(Component parent, String message, String title) {
        Object[] options = {"Đồng ý", "Hủy"};
        int choice = JOptionPane.showOptionDialog(parent, message, title, JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE, null, options, options[1]);
        return choice == JOptionPane.YES_OPTION;
    }
}
