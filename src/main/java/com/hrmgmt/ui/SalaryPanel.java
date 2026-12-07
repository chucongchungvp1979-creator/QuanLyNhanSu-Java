package com.hrmgmt.ui;

import com.hrmgmt.dao.DuplicateKeyException;
import com.hrmgmt.model.Department;
import com.hrmgmt.model.Employee;
import com.hrmgmt.model.SalaryRecord;
import com.hrmgmt.service.DepartmentService;
import com.hrmgmt.service.EmployeeService;
import com.hrmgmt.service.SalaryService;
import com.hrmgmt.util.FormatUtil;
import com.hrmgmt.util.ValidationException;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagLayout;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.List;

/** Form 5: Quản lý Chấm công & Tính lương hàng tháng. */
public class SalaryPanel extends JPanel implements Refreshable {

    private static final long serialVersionUID = 1L;

    private final SalaryService salaryService = new SalaryService();
    private final EmployeeService employeeService = new EmployeeService();
    private final DepartmentService departmentService = new DepartmentService();

    private int selectedSalaryId = 0;

    // Form fields
    private final JComboBox<Employee> cboEmployee = new JComboBox<>();
    private final JComboBox<Integer> cboMonth = new JComboBox<>(new Integer[]{1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12});
    private final JComboBox<Integer> cboYear = new JComboBox<>(new Integer[]{2025, 2026, 2027});
    private final JTextField txtBaseSalary = new JTextField();
    private final JTextField txtAllowance = new JTextField();
    private final JTextField txtWorkDays = new JTextField("26");
    private final JTextField txtOvertime = new JTextField("0");
    private final JTextField txtBonus = new JTextField("0");
    private final JTextField txtDeduction = new JTextField("0");
    private final JTextField txtNote = new JTextField();
    private final JLabel lblNetPreview = new JLabel("0 đ");

    // Search & filter controls
    private final JComboBox<Object> cboFilterMonth = new JComboBox<>();
    private final JComboBox<Object> cboFilterYear = new JComboBox<>();
    private final JComboBox<Object> cboFilterDept = new JComboBox<>();
    private final JTextField txtSearch = new JTextField(16);

    private final DefaultTableModel model = UiUtils.readOnlyModel(new String[]{
            "Mã BL", "Mã NV", "Họ và tên", "Phòng ban", "Kỳ lương",
            "Ngày công", "Tăng ca (h)", "Lương CB", "Phụ cấp", "Thưởng", "Khấu trừ", "Thực lĩnh"
    });
    private final JTable table = UiUtils.table(model);
    private final JLabel lblSummary = new JLabel("Tổng thực lĩnh: 0 đ");
    private List<SalaryRecord> currentRows = List.of();

    public SalaryPanel() {
        setLayout(new BorderLayout(0, 10));
        setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));

        cboMonth.setSelectedItem(11);
        cboYear.setSelectedItem(2026);

        cboFilterMonth.addItem("Tất cả");
        for (int m = 1; m <= 12; m++) {
            cboFilterMonth.addItem(m);
        }
        cboFilterYear.addItem("Tất cả");
        cboFilterYear.addItem(2025);
        cboFilterYear.addItem(2026);
        cboFilterYear.addItem(2027);

        JPanel top = new JPanel(new BorderLayout(0, 8));
        top.add(buildForm(), BorderLayout.NORTH);
        top.add(buildFilterBar(), BorderLayout.SOUTH);

        add(top, BorderLayout.NORTH);
        add(buildTablePane(), BorderLayout.CENTER);
    }

    private JPanel buildForm() {
        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(UiUtils.titledBorder("Thông tin chấm công & tính lương tháng"));

        txtBaseSalary.setEditable(false);
        txtAllowance.setEditable(false);
        txtBaseSalary.setBackground(new Color(0xF3F5F8));
        txtAllowance.setBackground(new Color(0xF3F5F8));
        lblNetPreview.setFont(lblNetPreview.getFont().deriveFont(Font.BOLD, 16f));
        lblNetPreview.setForeground(UiUtils.COLOR_SUCCESS);
        UiUtils.placeholder(txtNote, "Ghi chú công/lương (không bắt buộc)");

        UiUtils.addField(form, 0, 0, "Nhân viên (*):", cboEmployee);
        UiUtils.addField(form, 0, 1, "Tháng (*):", cboMonth);
        UiUtils.addField(form, 0, 2, "Năm (*):", cboYear);

        UiUtils.addField(form, 1, 0, "Lương cơ bản:", txtBaseSalary);
        UiUtils.addField(form, 1, 1, "Phụ cấp chức vụ:", txtAllowance);
        UiUtils.addField(form, 1, 2, "Số ngày công (0-31):", txtWorkDays);

        UiUtils.addField(form, 2, 0, "Giờ tăng ca (50k/h):", txtOvertime);
        UiUtils.addField(form, 2, 1, "Tiền thưởng (VND):", txtBonus);
        UiUtils.addField(form, 2, 2, "Khấu trừ (VND):", txtDeduction);

        UiUtils.addField(form, 3, 0, "Ghi chú:", txtNote);
        UiUtils.addField(form, 3, 1, "Thực lĩnh dự kiến:", lblNetPreview);

        JButton btnAdd = UiUtils.coloredButton("Thêm bảng lương", UiUtils.COLOR_PRIMARY);
        JButton btnUpdate = UiUtils.coloredButton("Cập nhật", UiUtils.COLOR_SUCCESS);
        JButton btnDelete = UiUtils.coloredButton("Xóa", UiUtils.COLOR_DANGER);
        JButton btnReset = UiUtils.button("Làm mới");
        JButton btnGenerate = UiUtils.coloredButton("Tính lương nhanh cả tháng", UiUtils.COLOR_WARNING);
        JButton btnExport = UiUtils.coloredButton("Xuất Excel (.csv)", UiUtils.COLOR_MUTED);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        actions.add(btnAdd);
        actions.add(btnUpdate);
        actions.add(btnDelete);
        actions.add(btnReset);
        actions.add(btnGenerate);
        actions.add(btnExport);
        UiUtils.addFullRow(form, 4, 3, actions);

        cboEmployee.addActionListener(e -> onEmployeeSelected());
        DocumentListener recalcListener = new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { updatePreviewNet(); }
            @Override public void removeUpdate(DocumentEvent e) { updatePreviewNet(); }
            @Override public void changedUpdate(DocumentEvent e) { updatePreviewNet(); }
        };
        txtWorkDays.getDocument().addDocumentListener(recalcListener);
        txtOvertime.getDocument().addDocumentListener(recalcListener);
        txtBonus.getDocument().addDocumentListener(recalcListener);
        txtDeduction.getDocument().addDocumentListener(recalcListener);

        btnAdd.addActionListener(e -> addSalary());
        btnUpdate.addActionListener(e -> updateSalary());
        btnDelete.addActionListener(e -> deleteSalary());
        btnReset.addActionListener(e -> clearForm());
        btnGenerate.addActionListener(e -> generateQuickMonth());
        btnExport.addActionListener(e -> exportCsv());

        return form;
    }

    private JPanel buildFilterBar() {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        bar.setBorder(UiUtils.titledBorder("Tìm kiếm & Lọc bảng lương"));

        UiUtils.placeholder(txtSearch, "Mã NV hoặc Họ tên...");
        JButton btnSearch = UiUtils.coloredButton("Tìm kiếm", UiUtils.COLOR_PRIMARY);
        JButton btnShowAll = UiUtils.button("Hiện tất cả");

        bar.add(UiUtils.label("Tháng:"));
        bar.add(cboFilterMonth);
        bar.add(UiUtils.label("Năm:"));
        bar.add(cboFilterYear);
        bar.add(UiUtils.label("Phòng ban:"));
        bar.add(cboFilterDept);
        bar.add(UiUtils.label("Từ khóa:"));
        bar.add(txtSearch);
        bar.add(btnSearch);
        bar.add(btnShowAll);

        btnSearch.addActionListener(e -> loadSalaries());
        txtSearch.addActionListener(e -> loadSalaries());
        btnShowAll.addActionListener(e -> {
            cboFilterMonth.setSelectedIndex(0);
            cboFilterYear.setSelectedIndex(0);
            if (cboFilterDept.getItemCount() > 0) cboFilterDept.setSelectedIndex(0);
            txtSearch.setText("");
            loadSalaries();
        });

        return bar;
    }

    private JPanel buildTablePane() {
        JPanel pane = new JPanel(new BorderLayout(0, 6));
        UiUtils.columnWidths(table, 55, 65, 145, 165, 70, 70, 75, 105, 90, 90, 90, 115);
        UiUtils.centerColumns(table, 0, 1, 4, 5, 6);
        UiUtils.rightColumns(table, 7, 8, 9, 10, 11);

        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                fillForm(table.getSelectedRow());
            }
        });

        lblSummary.setFont(lblSummary.getFont().deriveFont(Font.BOLD, 13f));
        lblSummary.setForeground(UiUtils.COLOR_PRIMARY);

        pane.add(new JScrollPane(table), BorderLayout.CENTER);
        pane.add(lblSummary, BorderLayout.SOUTH);
        return pane;
    }

    @Override
    public void refreshData() {
        loadDropdowns();
        loadSalaries();
        onEmployeeSelected();
    }

    public void filterPeriodAndSelectFirst(Integer month, Integer year) {
        cboFilterMonth.setSelectedItem(month != null ? month : "Tất cả");
        cboFilterYear.setSelectedItem(year != null ? year : "Tất cả");
        loadSalaries();
        UiUtils.selectRow(table, 0);
    }

    private void loadDropdowns() {
        try {
            Employee prevEmp = (Employee) cboEmployee.getSelectedItem();
            List<Employee> employees = employeeService.findAll();
            cboEmployee.removeAllItems();
            for (Employee e : employees) {
                cboEmployee.addItem(e);
            }
            if (prevEmp != null) {
                cboEmployee.setSelectedItem(prevEmp);
            }

            Object prevDept = cboFilterDept.getSelectedItem();
            List<Department> depts = departmentService.findAll();
            cboFilterDept.removeAllItems();
            cboFilterDept.addItem("Tất cả");
            for (Department d : depts) {
                cboFilterDept.addItem(d);
            }
            if (prevDept instanceof Department) {
                cboFilterDept.setSelectedItem(prevDept);
            }
        } catch (SQLException ex) {
            UiUtils.showDatabaseError(this, "nạp danh sách nhân viên / phòng ban", ex);
        }
    }

    private void loadSalaries() {
        try {
            Integer month = cboFilterMonth.getSelectedItem() instanceof Integer m ? m : null;
            Integer year = cboFilterYear.getSelectedItem() instanceof Integer y ? y : null;
            String deptId = cboFilterDept.getSelectedItem() instanceof Department d ? d.getDeptId() : null;

            currentRows = salaryService.search(month, year, deptId, txtSearch.getText());
            model.setRowCount(0);
            BigDecimal totalNet = BigDecimal.ZERO;
            for (SalaryRecord r : currentRows) {
                totalNet = totalNet.add(r.getNetSalary() != null ? r.getNetSalary() : BigDecimal.ZERO);
                model.addRow(new Object[]{
                        r.getSalaryId(),
                        r.getEmpId(),
                        r.getEmpName(),
                        r.getDeptName(),
                        String.format("%02d/%d", r.getMonth(), r.getYear()),
                        r.getWorkDays(),
                        FormatUtil.formatHours(r.getOvertimeHours()),
                        FormatUtil.formatCurrency(r.getBaseSalary()),
                        FormatUtil.formatCurrency(r.getAllowance()),
                        FormatUtil.formatCurrency(r.getBonus()),
                        FormatUtil.formatCurrency(r.getDeduction()),
                        FormatUtil.formatCurrency(r.getNetSalary())
                });
            }
            lblSummary.setText("Số bản ghi: " + currentRows.size()
                    + "   |   Tổng quỹ lương thực lĩnh đang hiển thị: " + FormatUtil.formatCurrency(totalNet));
        } catch (SQLException ex) {
            UiUtils.showDatabaseError(this, "tải bảng lương", ex);
        }
    }

    private void onEmployeeSelected() {
        Employee emp = (Employee) cboEmployee.getSelectedItem();
        if (emp != null) {
            txtBaseSalary.setText(FormatUtil.formatPlainNumber(emp.getBaseSalary()));
            txtAllowance.setText(FormatUtil.formatPlainNumber(emp.getAllowance()));
        } else {
            txtBaseSalary.setText("0");
            txtAllowance.setText("0");
        }
        updatePreviewNet();
    }

    private void updatePreviewNet() {
        try {
            BigDecimal base = parseMoneyQuiet(txtBaseSalary.getText());
            BigDecimal allow = parseMoneyQuiet(txtAllowance.getText());
            int days = Integer.parseInt(txtWorkDays.getText().trim());
            BigDecimal ot = new BigDecimal(txtOvertime.getText().trim().isEmpty() ? "0" : txtOvertime.getText().trim().replace(",", "."));
            BigDecimal bonus = parseMoneyQuiet(txtBonus.getText());
            BigDecimal ded = parseMoneyQuiet(txtDeduction.getText());
            BigDecimal net = SalaryRecord.calculateNetSalary(base, allow, days, ot, bonus, ded);
            lblNetPreview.setText(FormatUtil.formatCurrency(net));
        } catch (Exception ignored) {
            lblNetPreview.setText("--");
        }
    }

    private BigDecimal parseMoneyQuiet(String text) {
        String s = text == null ? "" : text.trim().replace(".", "").replace(",", "");
        if (s.isEmpty()) {
            return BigDecimal.ZERO;
        }
        return new BigDecimal(s);
    }

    private void fillForm(int row) {
        if (row < 0 || row >= currentRows.size()) {
            return;
        }
        SalaryRecord r = currentRows.get(row);
        selectedSalaryId = r.getSalaryId();
        for (int i = 0; i < cboEmployee.getItemCount(); i++) {
            if (cboEmployee.getItemAt(i).getEmpId().equals(r.getEmpId())) {
                cboEmployee.setSelectedIndex(i);
                break;
            }
        }
        cboMonth.setSelectedItem(r.getMonth());
        cboYear.setSelectedItem(r.getYear());
        txtBaseSalary.setText(FormatUtil.formatPlainNumber(r.getBaseSalary()));
        txtAllowance.setText(FormatUtil.formatPlainNumber(r.getAllowance()));
        txtWorkDays.setText(String.valueOf(r.getWorkDays()));
        txtOvertime.setText(FormatUtil.formatHours(r.getOvertimeHours()));
        txtBonus.setText(FormatUtil.formatPlainNumber(r.getBonus()));
        txtDeduction.setText(FormatUtil.formatPlainNumber(r.getDeduction()));
        txtNote.setText(FormatUtil.safe(r.getNote()));
        lblNetPreview.setText(FormatUtil.formatCurrency(r.getNetSalary()));
    }

    private void clearForm() {
        selectedSalaryId = 0;
        if (cboEmployee.getItemCount() > 0) cboEmployee.setSelectedIndex(0);
        txtWorkDays.setText("26");
        txtOvertime.setText("0");
        txtBonus.setText("0");
        txtDeduction.setText("0");
        txtNote.setText("");
        table.clearSelection();
        onEmployeeSelected();
    }

    private void addSalary() {
        try {
            Employee emp = (Employee) cboEmployee.getSelectedItem();
            int month = (Integer) cboMonth.getSelectedItem();
            int year = (Integer) cboYear.getSelectedItem();
            salaryService.add(
                    emp != null ? emp.getEmpId() : null,
                    month, year,
                    txtWorkDays.getText(), txtOvertime.getText(),
                    txtBonus.getText(), txtDeduction.getText(), txtNote.getText());
            loadSalaries();
            clearForm();
            UiUtils.showInfo(this, "Đã thêm bản ghi chấm công & tính lương thành công.");
        } catch (ValidationException | DuplicateKeyException ex) {
            UiUtils.showWarning(this, ex.getMessage());
        } catch (SQLException ex) {
            UiUtils.showDatabaseError(this, "thêm bảng lương", ex);
        }
    }

    private void updateSalary() {
        try {
            Employee emp = (Employee) cboEmployee.getSelectedItem();
            int month = (Integer) cboMonth.getSelectedItem();
            int year = (Integer) cboYear.getSelectedItem();
            if (salaryService.update(
                    selectedSalaryId,
                    emp != null ? emp.getEmpId() : null,
                    month, year,
                    txtWorkDays.getText(), txtOvertime.getText(),
                    txtBonus.getText(), txtDeduction.getText(), txtNote.getText())) {
                loadSalaries();
                UiUtils.showInfo(this, "Đã cập nhật bảng lương thành công.");
            } else {
                UiUtils.showWarning(this, "Không tìm thấy bản ghi bảng lương để cập nhật.");
            }
        } catch (ValidationException | DuplicateKeyException ex) {
            UiUtils.showWarning(this, ex.getMessage());
        } catch (SQLException ex) {
            UiUtils.showDatabaseError(this, "cập nhật bảng lương", ex);
        }
    }

    private void deleteSalary() {
        if (selectedSalaryId <= 0) {
            UiUtils.showWarning(this, "Vui lòng chọn bản ghi bảng lương cần xóa trong bảng.");
            return;
        }
        if (!UiUtils.confirm(this, "Bạn có chắc chắn muốn xóa bản ghi bảng lương mã #" + selectedSalaryId + "?",
                "Xác nhận xóa bảng lương")) {
            return;
        }
        try {
            if (salaryService.delete(selectedSalaryId)) {
                loadSalaries();
                clearForm();
                UiUtils.showInfo(this, "Đã xóa bản ghi bảng lương.");
            }
        } catch (ValidationException ex) {
            UiUtils.showWarning(this, ex.getMessage());
        } catch (SQLException ex) {
            UiUtils.showDatabaseError(this, "xóa bảng lương", ex);
        }
    }

    private void generateQuickMonth() {
        int month = (Integer) cboMonth.getSelectedItem();
        int year = (Integer) cboYear.getSelectedItem();
        if (!UiUtils.confirm(this,
                "Hệ thống sẽ tự động tạo bảng lương mặc định (26 ngày công) cho tất cả nhân viên đang làm việc chưa có lương tháng "
                        + month + "/" + year + ".\nTiếp tục?",
                "Tính lương nhanh cả tháng")) {
            return;
        }
        try {
            int created = salaryService.generateMonthlyPayroll(month, year);
            cboFilterMonth.setSelectedItem(month);
            cboFilterYear.setSelectedItem(year);
            loadSalaries();
            UiUtils.showInfo(this, "Đã tạo tự động " + created + " bảng lương cho kỳ " + month + "/" + year + ".");
        } catch (SQLException ex) {
            UiUtils.showDatabaseError(this, "tính lương nhanh cả tháng", ex);
        }
    }

    private void exportCsv() {
        if (currentRows.isEmpty()) {
            UiUtils.showWarning(this, "Bảng lương hiện tại đang trống.");
            return;
        }
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Xuất bảng lương (.csv)");
        chooser.setSelectedFile(new java.io.File("BangLuongNhanVien.csv"));
        chooser.setFileFilter(new FileNameExtensionFilter("CSV (UTF-8 cho Excel)", "csv"));
        if (chooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            Path path = chooser.getSelectedFile().toPath();
            if (!path.getFileName().toString().toLowerCase().endsWith(".csv")) {
                path = path.resolveSibling(path.getFileName() + ".csv");
            }
            try {
                salaryService.exportCsv(path, currentRows);
                UiUtils.showInfo(this, "Đã xuất bảng lương ra file:\n" + path.toAbsolutePath());
            } catch (IOException ex) {
                UiUtils.showError(this, "Không ghi được file CSV: " + ex.getMessage());
            }
        }
    }
}
