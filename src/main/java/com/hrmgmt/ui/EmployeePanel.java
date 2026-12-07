package com.hrmgmt.ui;

import com.hrmgmt.dao.DuplicateKeyException;
import com.hrmgmt.model.Department;
import com.hrmgmt.model.Employee;
import com.hrmgmt.model.Position;
import com.hrmgmt.service.DepartmentService;
import com.hrmgmt.service.EmployeeService;
import com.hrmgmt.service.PositionService;
import com.hrmgmt.util.DateUtil;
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
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridBagLayout;
import java.io.IOException;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.List;

/** Form 4: Quản lý Hồ sơ Nhân sự (Thêm, Sửa, Xóa, Tìm kiếm, Lọc, Sắp xếp, Xuất CSV). */
public class EmployeePanel extends JPanel implements Refreshable {

    private static final long serialVersionUID = 1L;

    private final EmployeeService empService = new EmployeeService();
    private final DepartmentService deptService = new DepartmentService();
    private final PositionService posService = new PositionService();

    // Form fields
    private final JTextField txtEmpId = new JTextField();
    private final JTextField txtFullName = new JTextField();
    private final JTextField txtDob = new JTextField();
    private final JComboBox<String> cboGender = new JComboBox<>(new String[]{"Nam", "Nữ", "Khác"});
    private final JTextField txtPhone = new JTextField();
    private final JTextField txtEmail = new JTextField();
    private final JComboBox<Department> cboDept = new JComboBox<>();
    private final JComboBox<Position> cboPos = new JComboBox<>();
    private final JTextField txtHireDate = new JTextField();
    private final JComboBox<String> cboStatus = new JComboBox<>(
            new String[]{"Đang làm việc", "Tạm nghỉ", "Đã nghỉ việc"});
    private final JTextField txtAddress = new JTextField();

    // Search & filter controls
    private final JTextField txtSearch = new JTextField(13);
    private final JComboBox<Object> cboFilterDept = new JComboBox<>();
    private final JComboBox<Object> cboFilterPos = new JComboBox<>();
    private final JComboBox<String> cboFilterStatus = new JComboBox<>(
            new String[]{"Tất cả", "Đang làm việc", "Tạm nghỉ", "Đã nghỉ việc"});
    private final JComboBox<SortItem> cboSort = new JComboBox<>(new SortItem[]{
            new SortItem("EMP_ID", "Mã nhân viên (A-Z)"),
            new SortItem("FULL_NAME", "Họ và tên (A-Z)"),
            new SortItem("HIRE_DATE_DESC", "Ngày vào làm mới nhất"),
            new SortItem("SALARY_DESC", "Lương cơ bản giảm dần")
    });

    private final DefaultTableModel model = UiUtils.readOnlyModel(new String[]{
            "Mã NV", "Họ và tên", "Ngày sinh", "Giới tính", "Số ĐT",
            "Email", "Phòng ban", "Chức vụ", "Lương CB", "Ngày vào làm", "Trạng thái"
    });
    private final JTable table = UiUtils.table(model);
    private final JLabel lblCount = new JLabel("Tổng số: 0 nhân viên");
    private List<Employee> currentRows = List.of();

    public EmployeePanel() {
        setLayout(new BorderLayout(0, 10));
        setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));

        JPanel top = new JPanel(new BorderLayout(0, 8));
        top.add(buildForm(), BorderLayout.NORTH);
        top.add(buildSearchBar(), BorderLayout.SOUTH);

        add(top, BorderLayout.NORTH);
        add(buildTablePane(), BorderLayout.CENTER);
    }

    private JPanel buildForm() {
        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(UiUtils.titledBorder("Thông tin hồ sơ nhân sự"));

        UiUtils.placeholder(txtEmpId, "Ví dụ: NV013");
        UiUtils.placeholder(txtFullName, "Nhập họ và tên đầy đủ");
        UiUtils.placeholder(txtDob, "dd/MM/yyyy");
        UiUtils.placeholder(txtPhone, "10 số, ví dụ: 0912345678");
        UiUtils.placeholder(txtEmail, "ten@hubttech.vn");
        UiUtils.placeholder(txtHireDate, "dd/MM/yyyy");
        UiUtils.placeholder(txtAddress, "Số nhà, đường, quận/huyện, tỉnh/thành phố");

        UiUtils.addField(form, 0, 0, "Mã nhân viên (*):", txtEmpId);
        UiUtils.addField(form, 0, 1, "Họ và tên (*):", txtFullName);
        UiUtils.addField(form, 0, 2, "Ngày sinh (*):", txtDob);

        UiUtils.addField(form, 1, 0, "Giới tính (*):", cboGender);
        UiUtils.addField(form, 1, 1, "Số điện thoại (*):", txtPhone);
        UiUtils.addField(form, 1, 2, "Email (*):", txtEmail);

        UiUtils.addField(form, 2, 0, "Phòng ban (*):", cboDept);
        UiUtils.addField(form, 2, 1, "Chức vụ (*):", cboPos);
        UiUtils.addField(form, 2, 2, "Ngày vào làm (*):", txtHireDate);

        UiUtils.addField(form, 3, 0, "Trạng thái (*):", cboStatus);
        UiUtils.addField(form, 3, 1, "Địa chỉ (*):", txtAddress);

        JButton btnAdd = UiUtils.coloredButton("Thêm nhân viên", UiUtils.COLOR_PRIMARY);
        JButton btnUpdate = UiUtils.coloredButton("Cập nhật", UiUtils.COLOR_SUCCESS);
        JButton btnDelete = UiUtils.coloredButton("Xóa", UiUtils.COLOR_DANGER);
        JButton btnReset = UiUtils.button("Làm mới form");
        JButton btnExport = UiUtils.coloredButton("Xuất Excel (.csv)", UiUtils.COLOR_MUTED);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        actions.add(btnAdd);
        actions.add(btnUpdate);
        actions.add(btnDelete);
        actions.add(btnReset);
        actions.add(btnExport);
        UiUtils.addFullRow(form, 4, 3, actions);

        btnAdd.addActionListener(e -> addEmployee());
        btnUpdate.addActionListener(e -> updateEmployee());
        btnDelete.addActionListener(e -> deleteEmployee());
        btnReset.addActionListener(e -> clearForm());
        btnExport.addActionListener(e -> exportCsv());

        return form;
    }

    private JPanel buildSearchBar() {
        JPanel wrapper = new JPanel(new BorderLayout(0, 4));
        wrapper.setBorder(UiUtils.titledBorder("Tìm kiếm & Lọc danh sách nhân sự"));

        JPanel row1 = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        UiUtils.placeholder(txtSearch, "Mã NV, Họ tên, SĐT, Email...");
        JButton btnSearch = UiUtils.coloredButton("Tìm kiếm", UiUtils.COLOR_PRIMARY);
        JButton btnClearFilter = UiUtils.button("Bỏ lọc");

        row1.add(UiUtils.label("Từ khóa:"));
        row1.add(txtSearch);
        row1.add(UiUtils.label("Phòng ban:"));
        row1.add(cboFilterDept);
        row1.add(UiUtils.label("Chức vụ:"));
        row1.add(cboFilterPos);

        JPanel row2 = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        row2.add(UiUtils.label("Trạng thái:"));
        row2.add(cboFilterStatus);
        row2.add(UiUtils.label("Sắp xếp:"));
        row2.add(cboSort);
        row2.add(btnSearch);
        row2.add(btnClearFilter);

        wrapper.add(row1, BorderLayout.NORTH);
        wrapper.add(row2, BorderLayout.SOUTH);

        btnSearch.addActionListener(e -> loadEmployees());
        txtSearch.addActionListener(e -> loadEmployees());
        cboFilterDept.addActionListener(e -> {
            if (cboFilterDept.isPopupVisible()) loadEmployees();
        });
        cboFilterPos.addActionListener(e -> {
            if (cboFilterPos.isPopupVisible()) loadEmployees();
        });
        cboFilterStatus.addActionListener(e -> {
            if (cboFilterStatus.isPopupVisible()) loadEmployees();
        });
        cboSort.addActionListener(e -> {
            if (cboSort.isPopupVisible()) loadEmployees();
        });
        btnClearFilter.addActionListener(e -> resetFiltersAndLoad());

        return wrapper;
    }

    private JPanel buildTablePane() {
        JPanel pane = new JPanel(new BorderLayout(0, 6));
        UiUtils.columnWidths(table, 68, 155, 85, 65, 95, 165, 180, 145, 105, 95, 110);
        UiUtils.centerColumns(table, 0, 2, 3, 4, 9, 10);
        UiUtils.rightColumns(table, 8);

        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                fillForm(table.getSelectedRow());
            }
        });

        pane.add(new JScrollPane(table), BorderLayout.CENTER);
        pane.add(lblCount, BorderLayout.SOUTH);
        return pane;
    }

    @Override
    public void refreshData() {
        loadDropdowns();
        loadEmployees();
    }

    public void selectRow(int index) {
        UiUtils.selectRow(table, index);
    }

    public void filterByDepartmentCode(String deptId) {
        for (int i = 0; i < cboFilterDept.getItemCount(); i++) {
            Object item = cboFilterDept.getItemAt(i);
            if (item instanceof Department d && d.getDeptId().equals(deptId)) {
                cboFilterDept.setSelectedIndex(i);
                break;
            }
        }
        loadEmployees();
    }

    private void loadDropdowns() {
        try {
            Object selectedFilterDept = cboFilterDept.getSelectedItem();
            Object selectedFilterPos = cboFilterPos.getSelectedItem();

            List<Department> depts = deptService.findAll();
            cboDept.removeAllItems();
            cboFilterDept.removeAllItems();
            cboFilterDept.addItem("Tất cả");
            for (Department d : depts) {
                cboDept.addItem(d);
                cboFilterDept.addItem(d);
            }
            if (selectedFilterDept instanceof Department) {
                cboFilterDept.setSelectedItem(selectedFilterDept);
            }

            List<Position> positions = posService.findAll();
            cboPos.removeAllItems();
            cboFilterPos.removeAllItems();
            cboFilterPos.addItem("Tất cả");
            for (Position p : positions) {
                cboPos.addItem(p);
                cboFilterPos.addItem(p);
            }
            if (selectedFilterPos instanceof Position) {
                cboFilterPos.setSelectedItem(selectedFilterPos);
            }
        } catch (SQLException ex) {
            UiUtils.showDatabaseError(this, "nạp danh mục phòng ban / chức vụ", ex);
        }
    }

    private void loadEmployees() {
        try {
            String deptId = cboFilterDept.getSelectedItem() instanceof Department d ? d.getDeptId() : null;
            String posId = cboFilterPos.getSelectedItem() instanceof Position p ? p.getPosId() : null;
            String st = (String) cboFilterStatus.getSelectedItem();
            if ("Tất cả".equals(st)) {
                st = null;
            }
            SortItem sort = (SortItem) cboSort.getSelectedItem();
            String sortCode = sort != null ? sort.code : "EMP_ID";

            currentRows = empService.search(txtSearch.getText(), deptId, posId, st, sortCode);
            model.setRowCount(0);
            for (Employee e : currentRows) {
                model.addRow(new Object[]{
                        e.getEmpId(),
                        e.getFullName(),
                        DateUtil.format(e.getDob()),
                        e.getGender(),
                        e.getPhone(),
                        e.getEmail(),
                        e.getDeptName(),
                        e.getPosName(),
                        FormatUtil.formatCurrency(e.getBaseSalary()),
                        DateUtil.format(e.getHireDate()),
                        e.getStatus()
                });
            }
            lblCount.setText("Hiển thị: " + currentRows.size() + " nhân viên");
        } catch (SQLException ex) {
            UiUtils.showDatabaseError(this, "tải danh sách nhân viên", ex);
        }
    }

    private void resetFiltersAndLoad() {
        txtSearch.setText("");
        if (cboFilterDept.getItemCount() > 0) cboFilterDept.setSelectedIndex(0);
        if (cboFilterPos.getItemCount() > 0) cboFilterPos.setSelectedIndex(0);
        cboFilterStatus.setSelectedIndex(0);
        cboSort.setSelectedIndex(0);
        loadEmployees();
    }

    private void fillForm(int row) {
        if (row < 0 || row >= currentRows.size()) {
            return;
        }
        Employee e = currentRows.get(row);
        txtEmpId.setText(e.getEmpId());
        txtEmpId.setEditable(false);
        txtFullName.setText(e.getFullName());
        txtDob.setText(DateUtil.format(e.getDob()));
        cboGender.setSelectedItem(e.getGender());
        txtPhone.setText(e.getPhone());
        txtEmail.setText(e.getEmail());
        txtAddress.setText(e.getAddress());
        txtHireDate.setText(DateUtil.format(e.getHireDate()));
        cboStatus.setSelectedItem(e.getStatus());

        for (int i = 0; i < cboDept.getItemCount(); i++) {
            if (cboDept.getItemAt(i).getDeptId().equals(e.getDeptId())) {
                cboDept.setSelectedIndex(i);
                break;
            }
        }
        for (int i = 0; i < cboPos.getItemCount(); i++) {
            if (cboPos.getItemAt(i).getPosId().equals(e.getPosId())) {
                cboPos.setSelectedIndex(i);
                break;
            }
        }
    }

    private void clearForm() {
        txtEmpId.setEditable(true);
        txtEmpId.setText("");
        txtFullName.setText("");
        txtDob.setText("");
        cboGender.setSelectedIndex(0);
        txtPhone.setText("");
        txtEmail.setText("");
        txtAddress.setText("");
        txtHireDate.setText("");
        if (cboDept.getItemCount() > 0) cboDept.setSelectedIndex(0);
        if (cboPos.getItemCount() > 0) cboPos.setSelectedIndex(0);
        cboStatus.setSelectedIndex(0);
        table.clearSelection();
        txtEmpId.requestFocusInWindow();
    }

    private void addEmployee() {
        try {
            Department d = (Department) cboDept.getSelectedItem();
            Position p = (Position) cboPos.getSelectedItem();
            empService.add(
                    txtEmpId.getText(),
                    txtFullName.getText(),
                    txtDob.getText(),
                    (String) cboGender.getSelectedItem(),
                    txtPhone.getText(),
                    txtEmail.getText(),
                    txtAddress.getText(),
                    txtHireDate.getText(),
                    d != null ? d.getDeptId() : null,
                    p != null ? p.getPosId() : null,
                    (String) cboStatus.getSelectedItem());
            loadEmployees();
            clearForm();
            UiUtils.showInfo(this, "Đã thêm hồ sơ nhân viên mới thành công.");
        } catch (ValidationException | DuplicateKeyException ex) {
            UiUtils.showWarning(this, ex.getMessage());
        } catch (SQLException ex) {
            UiUtils.showDatabaseError(this, "thêm nhân viên", ex);
        }
    }

    private void updateEmployee() {
        try {
            if (table.getSelectedRow() < 0 && txtEmpId.isEditable()) {
                UiUtils.showWarning(this, "Vui lòng chọn nhân viên cần cập nhật trong bảng.");
                return;
            }
            Department d = (Department) cboDept.getSelectedItem();
            Position p = (Position) cboPos.getSelectedItem();
            boolean updated = empService.update(
                    txtEmpId.getText(),
                    txtFullName.getText(),
                    txtDob.getText(),
                    (String) cboGender.getSelectedItem(),
                    txtPhone.getText(),
                    txtEmail.getText(),
                    txtAddress.getText(),
                    txtHireDate.getText(),
                    d != null ? d.getDeptId() : null,
                    p != null ? p.getPosId() : null,
                    (String) cboStatus.getSelectedItem());
            if (updated) {
                loadEmployees();
                UiUtils.showInfo(this, "Đã cập nhật hồ sơ nhân viên thành công.");
            } else {
                UiUtils.showWarning(this, "Không tìm thấy mã nhân viên để cập nhật.");
            }
        } catch (ValidationException ex) {
            UiUtils.showWarning(this, ex.getMessage());
        } catch (SQLException ex) {
            UiUtils.showDatabaseError(this, "cập nhật nhân viên", ex);
        }
    }

    private void deleteEmployee() {
        String id = txtEmpId.getText().trim();
        if (id.isEmpty()) {
            UiUtils.showWarning(this, "Vui lòng chọn nhân viên cần xóa trong bảng.");
            return;
        }
        if (!UiUtils.confirm(this,
                "Bạn có chắc chắn muốn xóa nhân viên '" + id + "'?\n(Các bảng lương gắn với nhân viên này cũng sẽ bị xóa)",
                "Xác nhận xóa nhân viên")) {
            return;
        }
        try {
            if (empService.delete(id)) {
                loadEmployees();
                clearForm();
                UiUtils.showInfo(this, "Đã xóa nhân viên '" + id + "'.");
            }
        } catch (ValidationException ex) {
            UiUtils.showWarning(this, ex.getMessage());
        } catch (SQLException ex) {
            UiUtils.showDatabaseError(this, "xóa nhân viên", ex);
        }
    }

    private void exportCsv() {
        if (currentRows.isEmpty()) {
            UiUtils.showWarning(this, "Danh sách hiện tại đang trống, không có dữ liệu để xuất.");
            return;
        }
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Lưu danh sách nhân viên (.csv)");
        chooser.setSelectedFile(new java.io.File("DanhSachNhanVien.csv"));
        chooser.setFileFilter(new FileNameExtensionFilter("CSV (UTF-8 cho Excel)", "csv"));
        if (chooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            Path path = chooser.getSelectedFile().toPath();
            if (!path.getFileName().toString().toLowerCase().endsWith(".csv")) {
                path = path.resolveSibling(path.getFileName() + ".csv");
            }
            try {
                empService.exportCsv(path, currentRows);
                UiUtils.showInfo(this, "Đã xuất danh sách nhân viên ra file:\n" + path.toAbsolutePath());
            } catch (IOException ex) {
                UiUtils.showError(this, "Không ghi được file CSV: " + ex.getMessage());
            }
        }
    }

    private static class SortItem {
        final String code;
        final String label;

        SortItem(String code, String label) {
            this.code = code;
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }
}
