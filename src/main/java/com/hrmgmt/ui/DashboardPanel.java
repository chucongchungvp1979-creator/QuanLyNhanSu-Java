package com.hrmgmt.ui;

import com.formdev.flatlaf.FlatClientProperties;
import com.hrmgmt.model.DashboardStats;
import com.hrmgmt.service.StatsService;
import com.hrmgmt.util.FormatUtil;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.sql.SQLException;
import java.util.List;

/** Màn hình Tổng quan: 4 thẻ KPI, biểu đồ nhân sự theo phòng ban và bảng quỹ lương. */
public class DashboardPanel extends JPanel implements Refreshable {

    private static final long serialVersionUID = 1L;

    private final StatsService statsService = new StatsService();

    private final JLabel lblTotalEmp = new JLabel("0");
    private final JLabel lblActiveEmp = new JLabel("0");
    private final JLabel lblDeptPos = new JLabel("0 / 0");
    private final JLabel lblPayrollTotal = new JLabel("0 đ");
    private final JLabel lblPayrollTitle = new JLabel("Quỹ lương kỳ gần nhất");

    private final DeptBarChartPanel chartPanel = new DeptBarChartPanel();
    private final DefaultTableModel summaryModel = UiUtils.readOnlyModel(
            new String[]{"Phòng ban", "Số nhân sự", "Quỹ lương kỳ gần nhất"});
    private final JTable summaryTable = UiUtils.table(summaryModel);

    public DashboardPanel() {
        setLayout(new BorderLayout(12, 12));
        setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));

        add(buildKpiRow(), BorderLayout.NORTH);
        add(buildCenterContent(), BorderLayout.CENTER);
    }

    private JPanel buildKpiRow() {
        JPanel row = new JPanel(new GridLayout(1, 4, 14, 0));
        row.add(kpiCard("Tổng số nhân viên", lblTotalEmp, new Color(0x1565C0), new Color(0xEAF2FD)));
        row.add(kpiCard("Đang làm việc", lblActiveEmp, new Color(0x2E7D32), new Color(0xEBF7ED)));
        row.add(kpiCard("Phòng ban / Chức vụ", lblDeptPos, new Color(0x6A1B9A), new Color(0xF5ECFA)));
        row.add(kpiCardCustomTitle(lblPayrollTitle, lblPayrollTotal, new Color(0xEF6C00), new Color(0xFFF3E6)));
        return row;
    }

    private JPanel kpiCard(String title, JLabel valueLabel, Color accent, Color bg) {
        return kpiCardCustomTitle(new JLabel(title), valueLabel, accent, bg);
    }

    private JPanel kpiCardCustomTitle(JLabel titleLabel, JLabel valueLabel, Color accent, Color bg) {
        JPanel card = new JPanel(new BorderLayout(0, 6));
        card.setBackground(bg);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 5, 0, 0, accent),
                BorderFactory.createEmptyBorder(14, 16, 14, 16)));
        card.putClientProperty(FlatClientProperties.STYLE, "arc: 10");

        titleLabel.setForeground(new Color(0x37474F));
        titleLabel.setFont(titleLabel.getFont().deriveFont(Font.BOLD, 13f));

        valueLabel.setForeground(accent);
        valueLabel.setFont(valueLabel.getFont().deriveFont(Font.BOLD, 24f));

        card.add(titleLabel, BorderLayout.NORTH);
        card.add(valueLabel, BorderLayout.CENTER);
        return card;
    }

    private JPanel buildCenterContent() {
        JPanel split = new JPanel(new GridLayout(1, 2, 14, 0));

        JPanel left = new JPanel(new BorderLayout());
        left.setBorder(UiUtils.titledBorder("Biểu đồ phân bố nhân sự theo Phòng ban"));
        left.add(chartPanel, BorderLayout.CENTER);

        JPanel right = new JPanel(new BorderLayout());
        right.setBorder(UiUtils.titledBorder("Chi tiết nhân sự và quỹ lương theo Phòng ban"));
        UiUtils.columnWidths(summaryTable, 240, 100, 180);
        UiUtils.centerColumns(summaryTable, 1);
        UiUtils.rightColumns(summaryTable, 2);
        right.add(new JScrollPane(summaryTable), BorderLayout.CENTER);

        split.add(left);
        split.add(right);
        return split;
    }

    @Override
    public void refreshData() {
        try {
            DashboardStats stats = statsService.loadStats();
            lblTotalEmp.setText(String.valueOf(stats.getTotalEmployees()));
            lblActiveEmp.setText(String.valueOf(stats.getActiveEmployees()));
            lblDeptPos.setText(stats.getTotalDepartments() + " / " + stats.getTotalPositions());
            if (stats.getLatestMonth() > 0) {
                lblPayrollTitle.setText("Quỹ lương tháng " + stats.getLatestMonth() + "/" + stats.getLatestYear());
            } else {
                lblPayrollTitle.setText("Quỹ lương kỳ gần nhất");
            }
            lblPayrollTotal.setText(FormatUtil.formatCurrency(stats.getLatestPayrollTotal()));

            chartPanel.setData(stats.getDepartmentStats());
            summaryModel.setRowCount(0);
            for (DashboardStats.DeptStat ds : stats.getDepartmentStats()) {
                summaryModel.addRow(new Object[]{
                        ds.getDeptName(),
                        ds.getHeadcount(),
                        FormatUtil.formatCurrency(ds.getPayrollTotal())
                });
            }
        } catch (SQLException ex) {
            UiUtils.showDatabaseError(this, "nạp thống kê tổng quan", ex);
        }
    }

    /** Biểu đồ cột ngang vẽ trực tiếp bằng Java2D. */
    private static class DeptBarChartPanel extends JPanel {
        private static final long serialVersionUID = 1L;
        private static final Color[] PALETTE = {
                new Color(0x1565C0), new Color(0x2E7D32), new Color(0x00838F),
                new Color(0xEF6C00), new Color(0x6A1B9A), new Color(0xAD1457)
        };

        private List<DashboardStats.DeptStat> items = List.of();

        DeptBarChartPanel() {
            setBackground(Color.WHITE);
            setPreferredSize(new Dimension(480, 340));
        }

        void setData(List<DashboardStats.DeptStat> data) {
            this.items = data != null ? data : List.of();
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            if (items.isEmpty()) {
                g2.setColor(Color.GRAY);
                g2.drawString("Chưa có dữ liệu phòng ban.", 24, 40);
                g2.dispose();
                return;
            }

            int maxCount = 1;
            for (DashboardStats.DeptStat ds : items) {
                if (ds.getHeadcount() > maxCount) {
                    maxCount = ds.getHeadcount();
                }
            }

            int width = getWidth();
            int height = getHeight();
            int topPad = 24;
            int leftLabelWidth = 195;
            int rightPad = 60;
            int barAreaWidth = Math.max(100, width - leftLabelWidth - rightPad);
            int slotHeight = Math.max(44, Math.min(68, (height - topPad - 20) / items.size()));

            Font labelFont = getFont().deriveFont(Font.PLAIN, 13f);
            Font valueFont = getFont().deriveFont(Font.BOLD, 13f);
            FontMetrics fm = g2.getFontMetrics(labelFont);

            for (int i = 0; i < items.size(); i++) {
                DashboardStats.DeptStat ds = items.get(i);
                int y = topPad + i * slotHeight;
                int barHeight = 24;
                int barY = y + (slotHeight - barHeight) / 2;

                g2.setFont(labelFont);
                g2.setColor(new Color(0x263238));
                String name = ds.getDeptName();
                if (fm.stringWidth(name) > leftLabelWidth - 16) {
                    while (name.length() > 3 && fm.stringWidth(name + "...") > leftLabelWidth - 16) {
                        name = name.substring(0, name.length() - 1);
                    }
                    name = name + "...";
                }
                g2.drawString(name, 14, barY + 17);

                g2.setColor(new Color(0xEEF2F6));
                g2.fillRoundRect(leftLabelWidth, barY, barAreaWidth, barHeight, 8, 8);

                int barW = ds.getHeadcount() == 0 ? 4 : Math.max(14, (int) Math.round((ds.getHeadcount() * 1.0 / maxCount) * barAreaWidth));
                g2.setColor(PALETTE[i % PALETTE.length]);
                g2.fillRoundRect(leftLabelWidth, barY, barW, barHeight, 8, 8);

                g2.setFont(valueFont);
                g2.setColor(new Color(0x263238));
                g2.drawString(ds.getHeadcount() + " NV", leftLabelWidth + barAreaWidth + 10, barY + 17);
            }
            g2.dispose();
        }
    }
}
