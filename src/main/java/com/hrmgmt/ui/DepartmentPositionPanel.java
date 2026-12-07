package com.hrmgmt.ui;

import com.hrmgmt.dao.DuplicateKeyException;
import com.hrmgmt.dao.ForeignKeyConstraintException;
import com.hrmgmt.model.Department;
import com.hrmgmt.model.Position;
import com.hrmgmt.service.DepartmentService;
import com.hrmgmt.service.PositionService;
import com.hrmgmt.util.FormatUtil;
import com.hrmgmt.util.ValidationException;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.sql.SQLException;
import java.util.List;

/** Form 3: Quản lý Phòng ban và Chức vụ (Thêm, Sửa, Xóa, Tìm kiếm). */
public class DepartmentPositionPanel extends JPanel implements Refreshable {

    private static final long serialVersionUID = 1L;

    private final DepartmentService deptService = new DepartmentService();
    private final PositionService posService = new PositionService();

    // Left: Phòng ban
    private final JTextField txtDeptId = new JTextField();
    private final JTextField txtDeptName = new JTextField();
    private final JTextField txtDeptPhone = new JTextField();
    private final JTextField txtDeptDesc = new JTextField();
    private final JTextField txtDeptSearch = new JTextField(16);
    private final DefaultTableModel deptModel = UiUtils.readOnlyModel(
            new String[]{"Mã PB", "Tên phòng ban", "Số ĐT", "Số NV", "Mô tả"});
    private final JTable deptTable = UiUtils.table(deptModel);
    private List<Department> deptRows = List.of();

    // Right: Chức vụ
    private final JTextField txtPosId = new JTextField();
    private final JTextField txtPosName = new JTextField();
    private final JTextField txtBaseSalary = new JTextField();
    private final JTextField txtAllowance = new JTextField();
    private final JTextField txtPosSearch = new JTextField(16);
    private final DefaultTableModel posModel = UiUtils.readOnlyModel(
            new String[]{"Mã CV", "Tên chức vụ", "Lương cơ bản", "Phụ cấp", "Số NV"});
    private final JTable posTable = UiUtils.table(posModel);
    private List<Position> posRows = List.of();

    public DepartmentPositionPanel() {
        setLayout(new GridLayout(1, 2, 14, 0));
        setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));

        add(buildDepartmentPane());
        add(buildPositionPane());
    }

    private JPanel buildDepartmentPane() {
        JPanel container = new JPanel(new BorderLayout(0, 8));
        container.setBorder(UiUtils.titledBorder("Quản lý Phòng ban"));

        JPanel form = new JPanel(new GridBagLayout());
        UiUtils.placeholder(txtDeptId, "Ví dụ: PB06");
        UiUtils.placeholder(txtDeptName, "Nhập tên phòng ban");
        UiUtils.placeholder(txtDeptPhone, "10 số, ví dụ: 0243811006");
        UiUtils.placeholder(txtDeptDesc, "Chức năng, nhiệm vụ phòng ban");

        UiUtils.addField(form, 0, 0, "Mã phòng ban (*):", txtDeptId);
        UiUtils.addField(form, 1, 0, "Tên phòng ban (*):", txtDeptName);
        UiUtils.addField(form, 2, 0, "Số điện thoại:", txtDeptPhone);
        UiUtils.addField(form, 3, 0, "Mô tả:", txtDeptDesc);

        JButton btnAdd = UiUtils.coloredButton("Thêm PB", UiUtils.COLOR_PRIMARY);
        JButton btnUpdate = UiUtils.coloredButton("Sửa PB", UiUtils.COLOR_SUCCESS);
        JButton btnDelete = UiUtils.coloredButton("Xóa PB", UiUtils.COLOR_DANGER);
        JButton btnReset = UiUtils.button("Làm mới");

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        actions.add(btnAdd);
        actions.add(btnUpdate);
        actions.add(btnDelete);
        actions.add(btnReset);
        UiUtils.addFullRow(form, 4, 1, actions);

        JPanel searchBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        UiUtils.placeholder(txtDeptSearch, "Tìm theo mã, tên phòng ban, SĐT...");
        JButton btnSearch = UiUtils.button("Tìm kiếm");
        JButton btnAll = UiUtils.button("Tất cả");
        searchBar.add(new JLabel("Tìm kiếm:"));
        searchBar.add(txtDeptSearch);
        searchBar.add(btnSearch);
        searchBar.add(btnAll);

        JPanel top = new JPanel(new BorderLayout(0, 6));
        top.add(form, BorderLayout.CENTER);
        top.add(searchBar, BorderLayout.SOUTH);

        UiUtils.columnWidths(deptTable, 70, 175, 95, 55, 190);
        UiUtils.centerColumns(deptTable, 0, 2, 3);

        container.add(top, BorderLayout.NORTH);
        container.add(new JScrollPane(deptTable), BorderLayout.CENTER);

        deptTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                fillDeptForm(deptTable.getSelectedRow());
            }
        });
        btnAdd.addActionListener(e -> addDepartment());
        btnUpdate.addActionListener(e -> updateDepartment());
        btnDelete.addActionListener(e -> deleteDepartment());
        btnReset.addActionListener(e -> clearDeptForm());
        btnSearch.addActionListener(e -> loadDepartments(txtDeptSearch.getText()));
        txtDeptSearch.addActionListener(e -> loadDepartments(txtDeptSearch.getText()));
        btnAll.addActionListener(e -> {
            txtDeptSearch.setText("");
            loadDepartments("");
        });

        return container;
    }

    private JPanel buildPositionPane() {
        JPanel container = new JPanel(new BorderLayout(0, 8));
        container.setBorder(UiUtils.titledBorder("Quản lý Chức vụ & Mức lương"));

        JPanel form = new JPanel(new GridBagLayout());
        UiUtils.placeholder(txtPosId, "Ví dụ: CV07");
        UiUtils.placeholder(txtPosName, "Nhập tên chức vụ");
        UiUtils.placeholder(txtBaseSalary, "Ví dụ: 14000000");
        UiUtils.placeholder(txtAllowance, "Ví dụ: 1200000");

        UiUtils.addField(form, 0, 0, "Mã chức vụ (*):", txtPosId);
        UiUtils.addField(form, 1, 0, "Tên chức vụ (*):", txtPosName);
        UiUtils.addField(form, 2, 0, "Lương cơ bản (*):", txtBaseSalary);
        UiUtils.addField(form, 3, 0, "Phụ cấp (VND):", txtAllowance);

        JButton btnAdd = UiUtils.coloredButton("Thêm CV", UiUtils.COLOR_PRIMARY);
        JButton btnUpdate = UiUtils.coloredButton("Sửa CV", UiUtils.COLOR_SUCCESS);
        JButton btnDelete = UiUtils.coloredButton("Xóa CV", UiUtils.COLOR_DANGER);
        JButton btnReset = UiUtils.button("Làm mới");

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        actions.add(btnAdd);
        actions.add(btnUpdate);
        actions.add(btnDelete);
        actions.add(btnReset);
        UiUtils.addFullRow(form, 4, 1, actions);

        JPanel searchBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        UiUtils.placeholder(txtPosSearch, "Tìm theo mã hoặc tên chức vụ...");
        JButton btnSearch = UiUtils.button("Tìm kiếm");
        JButton btnAll = UiUtils.button("Tất cả");
        searchBar.add(new JLabel("Tìm kiếm:"));
        searchBar.add(txtPosSearch);
        searchBar.add(btnSearch);
        searchBar.add(btnAll);

        JPanel top = new JPanel(new BorderLayout(0, 6));
        top.add(form, BorderLayout.CENTER);
        top.add(searchBar, BorderLayout.SOUTH);

        UiUtils.columnWidths(posTable, 70, 175, 125, 110, 55);
        UiUtils.centerColumns(posTable, 0, 4);
        UiUtils.rightColumns(posTable, 2, 3);

        container.add(top, BorderLayout.NORTH);
        container.add(new JScrollPane(posTable), BorderLayout.CENTER);

        posTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                fillPosForm(posTable.getSelectedRow());
            }
        });
        btnAdd.addActionListener(e -> addPosition());
        btnUpdate.addActionListener(e -> updatePosition());
        btnDelete.addActionListener(e -> deletePosition());
        btnReset.addActionListener(e -> clearPosForm());
        btnSearch.addActionListener(e -> loadPositions(txtPosSearch.getText()));
        txtPosSearch.addActionListener(e -> loadPositions(txtPosSearch.getText()));
        btnAll.addActionListener(e -> {
            txtPosSearch.setText("");
            loadPositions("");
        });

        return container;
    }

    @Override
    public void refreshData() {
        loadDepartments(txtDeptSearch.getText());
        loadPositions(txtPosSearch.getText());
    }

    public void selectFirstRows() {
        UiUtils.selectRow(deptTable, 0);
        UiUtils.selectRow(posTable, 0);
    }

    private void loadDepartments(String keyword) {
        try {
            deptRows = deptService.search(keyword);
            deptModel.setRowCount(0);
            for (Department d : deptRows) {
                deptModel.addRow(new Object[]{
                        d.getDeptId(),
                        d.getDeptName(),
                        FormatUtil.safe(d.getPhone()),
                        d.getEmployeeCount(),
                        FormatUtil.safe(d.getDescription())
                });
            }
        } catch (SQLException ex) {
            UiUtils.showDatabaseError(this, "tải danh sách phòng ban", ex);
        }
    }

    private void loadPositions(String keyword) {
        try {
            posRows = posService.search(keyword);
            posModel.setRowCount(0);
            for (Position p : posRows) {
                posModel.addRow(new Object[]{
                        p.getPosId(),
                        p.getPosName(),
                        FormatUtil.formatCurrency(p.getBaseSalary()),
                        FormatUtil.formatCurrency(p.getAllowance()),
                        p.getEmployeeCount()
                });
            }
        } catch (SQLException ex) {
            UiUtils.showDatabaseError(this, "tải danh sách chức vụ", ex);
        }
    }

    private void fillDeptForm(int row) {
        if (row < 0 || row >= deptRows.size()) {
            return;
        }
        Department d = deptRows.get(row);
        txtDeptId.setText(d.getDeptId());
        txtDeptId.setEditable(false);
        txtDeptName.setText(d.getDeptName());
        txtDeptPhone.setText(FormatUtil.safe(d.getPhone()));
        txtDeptDesc.setText(FormatUtil.safe(d.getDescription()));
    }

    private void fillPosForm(int row) {
        if (row < 0 || row >= posRows.size()) {
            return;
        }
        Position p = posRows.get(row);
        txtPosId.setText(p.getPosId());
        txtPosId.setEditable(false);
        txtPosName.setText(p.getPosName());
        txtBaseSalary.setText(FormatUtil.formatPlainNumber(p.getBaseSalary()));
        txtAllowance.setText(FormatUtil.formatPlainNumber(p.getAllowance()));
    }

    private void clearDeptForm() {
        txtDeptId.setEditable(true);
        txtDeptId.setText("");
        txtDeptName.setText("");
        txtDeptPhone.setText("");
        txtDeptDesc.setText("");
        deptTable.clearSelection();
        txtDeptId.requestFocusInWindow();
    }

    private void clearPosForm() {
        txtPosId.setEditable(true);
        txtPosId.setText("");
        txtPosName.setText("");
        txtBaseSalary.setText("");
        txtAllowance.setText("");
        posTable.clearSelection();
        txtPosId.requestFocusInWindow();
    }

    private void addDepartment() {
        try {
            deptService.add(txtDeptId.getText(), txtDeptName.getText(), txtDeptPhone.getText(), txtDeptDesc.getText());
            loadDepartments(txtDeptSearch.getText());
            clearDeptForm();
            UiUtils.showInfo(this, "Đã thêm phòng ban mới thành công.");
        } catch (ValidationException ex) {
            UiUtils.showWarning(this, ex.getMessage());
        } catch (DuplicateKeyException ex) {
            UiUtils.showWarning(this, ex.getMessage());
        } catch (SQLException ex) {
            UiUtils.showDatabaseError(this, "thêm phòng ban", ex);
        }
    }

    private void updateDepartment() {
        try {
            if (deptTable.getSelectedRow() < 0 && txtDeptId.isEditable()) {
                UiUtils.showWarning(this, "Vui lòng chọn phòng ban cần sửa trong bảng.");
                return;
            }
            if (deptService.update(txtDeptId.getText(), txtDeptName.getText(), txtDeptPhone.getText(), txtDeptDesc.getText())) {
                loadDepartments(txtDeptSearch.getText());
                UiUtils.showInfo(this, "Đã cập nhật thông tin phòng ban.");
            } else {
                UiUtils.showWarning(this, "Không tìm thấy mã phòng ban để cập nhật.");
            }
        } catch (ValidationException | DuplicateKeyException ex) {
            UiUtils.showWarning(this, ex.getMessage());
        } catch (SQLException ex) {
            UiUtils.showDatabaseError(this, "cập nhật phòng ban", ex);
        }
    }

    private void deleteDepartment() {
        String id = txtDeptId.getText().trim();
        if (id.isEmpty()) {
            UiUtils.showWarning(this, "Vui lòng chọn phòng ban cần xóa trong bảng.");
            return;
        }
        if (!UiUtils.confirm(this, "Bạn có chắc chắn muốn xóa phòng ban '" + id + "'?", "Xác nhận xóa phòng ban")) {
            return;
        }
        try {
            if (deptService.delete(id)) {
                loadDepartments(txtDeptSearch.getText());
                clearDeptForm();
                UiUtils.showInfo(this, "Đã xóa phòng ban '" + id + "'.");
            }
        } catch (ValidationException | ForeignKeyConstraintException ex) {
            UiUtils.showWarning(this, ex.getMessage());
        } catch (SQLException ex) {
            UiUtils.showDatabaseError(this, "xóa phòng ban", ex);
        }
    }

    private void addPosition() {
        try {
            posService.add(txtPosId.getText(), txtPosName.getText(), txtBaseSalary.getText(), txtAllowance.getText());
            loadPositions(txtPosSearch.getText());
            clearPosForm();
            UiUtils.showInfo(this, "Đã thêm chức vụ mới thành công.");
        } catch (ValidationException | DuplicateKeyException ex) {
            UiUtils.showWarning(this, ex.getMessage());
        } catch (SQLException ex) {
            UiUtils.showDatabaseError(this, "thêm chức vụ", ex);
        }
    }

    private void updatePosition() {
        try {
            if (posTable.getSelectedRow() < 0 && txtPosId.isEditable()) {
                UiUtils.showWarning(this, "Vui lòng chọn chức vụ cần sửa trong bảng.");
                return;
            }
            if (posService.update(txtPosId.getText(), txtPosName.getText(), txtBaseSalary.getText(), txtAllowance.getText())) {
                loadPositions(txtPosSearch.getText());
                UiUtils.showInfo(this, "Đã cập nhật thông tin chức vụ.");
            } else {
                UiUtils.showWarning(this, "Không tìm thấy mã chức vụ để cập nhật.");
            }
        } catch (ValidationException | DuplicateKeyException ex) {
            UiUtils.showWarning(this, ex.getMessage());
        } catch (SQLException ex) {
            UiUtils.showDatabaseError(this, "cập nhật chức vụ", ex);
        }
    }

    private void deletePosition() {
        String id = txtPosId.getText().trim();
        if (id.isEmpty()) {
            UiUtils.showWarning(this, "Vui lòng chọn chức vụ cần xóa trong bảng.");
            return;
        }
        if (!UiUtils.confirm(this, "Bạn có chắc chắn muốn xóa chức vụ '" + id + "'?", "Xác nhận xóa chức vụ")) {
            return;
        }
        try {
            if (posService.delete(id)) {
                loadPositions(txtPosSearch.getText());
                clearPosForm();
                UiUtils.showInfo(this, "Đã xóa chức vụ '" + id + "'.");
            }
        } catch (ValidationException | ForeignKeyConstraintException ex) {
            UiUtils.showWarning(this, ex.getMessage());
        } catch (SQLException ex) {
            UiUtils.showDatabaseError(this, "xóa chức vụ", ex);
        }
    }
}
