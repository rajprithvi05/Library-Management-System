import javax.swing.*;
import javax.swing.event.ListSelectionEvent;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * Panel for CRUD operations on the 'staff' table.
 * This class is a simplified version of BookPanel/MemberPanel.
 */
public class StaffPanel extends JPanel {

    private JTable staffTable;
    private JScrollPane scrollPane;
    private DefaultTableModel tableModel;

    // Form fields
    private JTextField idField;
    private JTextField nameField;
    private JTextField contactField;

    // Buttons
    private JButton addButton;
    private JButton updateButton;
    private JButton deleteButton;
    private JButton clearButton;
    private JButton refreshButton;

    public StaffPanel() {
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        // --- Table Panel (Center) ---
        staffTable = new JTable();
        scrollPane = new JScrollPane(staffTable);
        add(scrollPane, BorderLayout.CENTER);

        // --- Form Panel (South) ---
        JPanel formPanel = new JPanel(new GridBagLayout());
        formPanel.setBorder(BorderFactory.createTitledBorder("Manage Staff"));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        // Row 1: ID and Name
        gbc.gridx = 0; gbc.gridy = 0;
        formPanel.add(new JLabel("Staff ID:"), gbc);
        gbc.gridx = 1; gbc.gridy = 0;
        idField = new JTextField(10);
        idField.setEditable(false);
        formPanel.add(idField, gbc);

        gbc.gridx = 2; gbc.gridy = 0;
        formPanel.add(new JLabel("Name:"), gbc);
        gbc.gridx = 3; gbc.gridy = 0;
        nameField = new JTextField(20);
        formPanel.add(nameField, gbc);

        // Row 2: Contact
        gbc.gridx = 0; gbc.gridy = 1;
        formPanel.add(new JLabel("Contact:"), gbc);
        gbc.gridx = 1; gbc.gridy = 1;
        contactField = new JTextField(20);
        formPanel.add(contactField, gbc);

        add(formPanel, BorderLayout.SOUTH);

        // --- Button Panel (East) ---
        JPanel buttonPanel = new JPanel();
        buttonPanel.setLayout(new BoxLayout(buttonPanel, BoxLayout.Y_AXIS));
        buttonPanel.setBorder(BorderFactory.createEmptyBorder(10, 0, 10, 10));

        Dimension buttonSize = new Dimension(100, 30);
        refreshButton = new JButton("Refresh");
        addButton = new JButton("Add");
        updateButton = new JButton("Update");
        deleteButton = new JButton("Delete");
        clearButton = new JButton("Clear");

        JButton[] buttons = {refreshButton, addButton, updateButton, deleteButton, clearButton};
        for (JButton btn : buttons) {
            btn.setPreferredSize(buttonSize);
            btn.setMinimumSize(buttonSize);
            btn.setMaximumSize(buttonSize);
            buttonPanel.add(btn);
            buttonPanel.add(Box.createRigidArea(new Dimension(0, 10)));
        }
        add(buttonPanel, BorderLayout.EAST);

        // --- Load Initial Data ---
        loadStaffData();

        // --- Add Action Listeners ---
        refreshButton.addActionListener(e -> loadStaffData());
        addButton.addActionListener(e -> addStaff());
        updateButton.addActionListener(e -> updateStaff());
        deleteButton.addActionListener(e -> deleteStaff());
        clearButton.addActionListener(e -> clearForm());

        // Add Table Row Selection Listener
        staffTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && staffTable.getSelectedRow() != -1) {
                populateFormFromSelectedRow();
            }
        });
    }

    private void loadStaffData() {
        Connection conn = DatabaseConnection.getConnection();
        if (conn == null) return;

        String sql = "SELECT * FROM staff ORDER BY staff_id";
        try (PreparedStatement pstmt = conn.prepareStatement(sql);
             ResultSet rs = pstmt.executeQuery()) {
            tableModel = TableHelper.buildTableModel(rs);
            staffTable.setModel(tableModel);
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this,
                    "Error loading staff data: " + ex.getMessage(),
                    "Database Error",
                    JOptionPane.ERROR_MESSAGE);
            ex.printStackTrace();
        }
    }

    private void populateFormFromSelectedRow() {
        int selectedRow = staffTable.getSelectedRow();
        if (selectedRow == -1) return;

        idField.setText(tableModel.getValueAt(selectedRow, 0).toString());
        nameField.setText(tableModel.getValueAt(selectedRow, 1).toString());
        contactField.setText(tableModel.getValueAt(selectedRow, 2).toString());
    }

    private void clearForm() {
        idField.setText("");
        nameField.setText("");
        contactField.setText("");
        staffTable.clearSelection();
    }

    private void addStaff() {
        String name = nameField.getText();
        String contact = contactField.getText();

        if (name.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    "Name is required.",
                    "Input Error",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }

        Connection conn = DatabaseConnection.getConnection();
        if (conn == null) return;

        String sql = "INSERT INTO staff (name, contact) VALUES (?, ?)";
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, name);
            pstmt.setString(2, contact);

            int rowsAffected = pstmt.executeUpdate();
            if (rowsAffected > 0) {
                JOptionPane.showMessageDialog(this,
                        "Staff member added successfully!",
                        "Success",
                        JOptionPane.INFORMATION_MESSAGE);
                loadStaffData();
                clearForm();
            }
        } catch (SQLException ex) {
             JOptionPane.showMessageDialog(this,
                    "Error adding staff: " + ex.getMessage(),
                    "Database Error",
                    JOptionPane.ERROR_MESSAGE);
            ex.printStackTrace();
        }
    }

    private void updateStaff() {
        String idStr = idField.getText();
        if (idStr.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    "Please select a staff member from the table to update.",
                    "Update Error",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }

        String name = nameField.getText();
        String contact = contactField.getText();

        if (name.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    "Name is required.",
                    "Input Error",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }

        int staffId;
        try {
            staffId = Integer.parseInt(idStr);
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this,
                    "Invalid Staff ID.", "Input Error",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }

        Connection conn = DatabaseConnection.getConnection();
        if (conn == null) return;

        String sql = "UPDATE staff SET name = ?, contact = ? WHERE staff_id = ?";
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, name);
            pstmt.setString(2, contact);
            pstmt.setInt(3, staffId);

            int rowsAffected = pstmt.executeUpdate();
            if (rowsAffected > 0) {
                JOptionPane.showMessageDialog(this,
                        "Staff member updated successfully!",
                        "Success",
                        JOptionPane.INFORMATION_MESSAGE);
                loadStaffData();
                clearForm();
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this,
                    "Error updating staff: " + ex.getMessage(),
                    "Database Error",
                    JOptionPane.ERROR_MESSAGE);
            ex.printStackTrace();
        }
    }

    private void deleteStaff() {
        String idStr = idField.getText();
        if (idStr.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    "Please select a staff member from the table to delete.",
                    "Delete Error",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }

        int staffId;
        try {
            staffId = Integer.parseInt(idStr);
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this,
                    "Invalid Staff ID.", "Delete Error",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }

        int choice = JOptionPane.showConfirmDialog(this,
                "Are you sure you want to delete this staff member? (ID: " + staffId + ")",
                "Confirm Deletion",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE);

        if (choice != JOptionPane.YES_OPTION) return;

        Connection conn = DatabaseConnection.getConnection();
        if (conn == null) return;

        String sql = "DELETE FROM staff WHERE staff_id = ?";
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, staffId);
            int rowsAffected = pstmt.executeUpdate();
            if (rowsAffected > 0) {
                JOptionPane.showMessageDialog(this,
                        "Staff member deleted successfully!",
                        "Success",
                        JOptionPane.INFORMATION_MESSAGE);
                loadStaffData();
                clearForm();
            }
        } catch (SQLException ex) {
            // Staff table has no foreign keys pointing to it in this schema
            JOptionPane.showMessageDialog(this,
                    "Error deleting staff: " + ex.getMessage(),
                    "Database Error",
                    JOptionPane.ERROR_MESSAGE);
            ex.printStackTrace();
        }
    }
}