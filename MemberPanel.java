import javax.swing.*;
import javax.swing.event.ListSelectionEvent;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Date;

/**
 * Panel for CRUD operations on the 'members' table.
 * This class is very similar in structure to BookPanel.
 */
public class MemberPanel extends JPanel {

    private JTable memberTable;
    private JScrollPane scrollPane;
    private DefaultTableModel tableModel;

    // Form fields
    private JTextField idField;
    private JTextField nameField;
    private JTextField emailField;
    private JTextField contactField;
    private JTextField joinDateField; // Will be auto-filled on add, editable on update
    private JComboBox<String> statusComboBox;

    // Buttons
    private JButton addButton;
    private JButton updateButton;
    private JButton deleteButton;
    private JButton clearButton;
    private JButton refreshButton;

    public MemberPanel() {
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        // --- Table Panel (Center) ---
        memberTable = new JTable();
        scrollPane = new JScrollPane(memberTable);
        add(scrollPane, BorderLayout.CENTER);

        // --- Form Panel (South) ---
        JPanel formPanel = new JPanel(new GridBagLayout());
        formPanel.setBorder(BorderFactory.createTitledBorder("Manage Members"));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        // Row 1: ID and Name
        gbc.gridx = 0; gbc.gridy = 0;
        formPanel.add(new JLabel("Member ID:"), gbc);
        gbc.gridx = 1; gbc.gridy = 0;
        idField = new JTextField(10);
        idField.setEditable(false);
        formPanel.add(idField, gbc);

        gbc.gridx = 2; gbc.gridy = 0;
        formPanel.add(new JLabel("Name:"), gbc);
        gbc.gridx = 3; gbc.gridy = 0;
        nameField = new JTextField(20);
        formPanel.add(nameField, gbc);

        // Row 2: Email and Contact
        gbc.gridx = 0; gbc.gridy = 1;
        formPanel.add(new JLabel("Email:"), gbc);
        gbc.gridx = 1; gbc.gridy = 1;
        emailField = new JTextField(20);
        formPanel.add(emailField, gbc);

        gbc.gridx = 2; gbc.gridy = 1;
        formPanel.add(new JLabel("Contact:"), gbc);
        gbc.gridx = 3; gbc.gridy = 1;
        contactField = new JTextField(20);
        formPanel.add(contactField, gbc);

        // Row 3: Join Date and Status
        gbc.gridx = 0; gbc.gridy = 2;
        formPanel.add(new JLabel("Join Date (YYYY-MM-DD):"), gbc);
        gbc.gridx = 1; gbc.gridy = 2;
        joinDateField = new JTextField(10);
        formPanel.add(joinDateField, gbc);

        gbc.gridx = 2; gbc.gridy = 2;
        formPanel.add(new JLabel("Status:"), gbc);
        gbc.gridx = 3; gbc.gridy = 2;
        statusComboBox = new JComboBox<>(new String[]{"Active", "Suspended"});
        formPanel.add(statusComboBox, gbc);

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
        loadMemberData();

        // --- Add Action Listeners ---
        refreshButton.addActionListener(e -> loadMemberData());
        addButton.addActionListener(e -> addMember());
        updateButton.addActionListener(e -> updateMember());
        deleteButton.addActionListener(e -> deleteMember());
        clearButton.addActionListener(e -> clearForm());

        // Add Table Row Selection Listener
        memberTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && memberTable.getSelectedRow() != -1) {
                populateFormFromSelectedRow();
            }
        });
    }

    private void loadMemberData() {
        Connection conn = DatabaseConnection.getConnection();
        if (conn == null) return;

        String sql = "SELECT * FROM members ORDER BY member_id";
        try (PreparedStatement pstmt = conn.prepareStatement(sql);
             ResultSet rs = pstmt.executeQuery()) {
            tableModel = TableHelper.buildTableModel(rs);
            memberTable.setModel(tableModel);
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this,
                    "Error loading member data: " + ex.getMessage(),
                    "Database Error",
                    JOptionPane.ERROR_MESSAGE);
            ex.printStackTrace();
        }
    }

    private void populateFormFromSelectedRow() {
        int selectedRow = memberTable.getSelectedRow();
        if (selectedRow == -1) return;

        idField.setText(tableModel.getValueAt(selectedRow, 0).toString());
        nameField.setText(tableModel.getValueAt(selectedRow, 1).toString());
        emailField.setText(tableModel.getValueAt(selectedRow, 2).toString());
        contactField.setText(tableModel.getValueAt(selectedRow, 3).toString());
        joinDateField.setText(tableModel.getValueAt(selectedRow, 4).toString());
        statusComboBox.setSelectedItem(tableModel.getValueAt(selectedRow, 5).toString());
    }

    private void clearForm() {
        idField.setText("");
        nameField.setText("");
        emailField.setText("");
        contactField.setText("");
        joinDateField.setText(""); // Will be auto-set on add
        statusComboBox.setSelectedIndex(0); // Default to 'Active'
        memberTable.clearSelection();
    }

    private void addMember() {
        String name = nameField.getText();
        String email = emailField.getText();
        String contact = contactField.getText();
        String status = (String) statusComboBox.getSelectedItem();

        if (name.isEmpty() || email.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    "Name and Email are required.",
                    "Input Error",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }

        // Use current date for join_date
        long millis = System.currentTimeMillis();
        Date joinDate = new Date(millis);

        Connection conn = DatabaseConnection.getConnection();
        if (conn == null) return;

        String sql = "INSERT INTO members (name, email, contact, join_date, status) VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, name);
            pstmt.setString(2, email);
            pstmt.setString(3, contact);
            pstmt.setDate(4, joinDate);
            pstmt.setString(5, status);

            int rowsAffected = pstmt.executeUpdate();
            if (rowsAffected > 0) {
                JOptionPane.showMessageDialog(this,
                        "Member added successfully!",
                        "Success",
                        JOptionPane.INFORMATION_MESSAGE);
                loadMemberData();
                clearForm();
            }
        } catch (SQLException ex) {
             JOptionPane.showMessageDialog(this,
                    "Error adding member: " + ex.getMessage(),
                    "Database Error",
                    JOptionPane.ERROR_MESSAGE);
            ex.printStackTrace();
        }
    }

    private void updateMember() {
        String idStr = idField.getText();
        if (idStr.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    "Please select a member from the table to update.",
                    "Update Error",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }

        String name = nameField.getText();
        String email = emailField.getText();
        String contact = contactField.getText();
        String joinDateStr = joinDateField.getText();
        String status = (String) statusComboBox.getSelectedItem();

        if (name.isEmpty() || email.isEmpty() || joinDateStr.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    "Name, Email, and Join Date are required.",
                    "Input Error",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }

        int memberId;
        Date joinDate;
        try {
            memberId = Integer.parseInt(idStr);
            joinDate = Date.valueOf(joinDateStr); // Assumes YYYY-MM-DD format
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this,
                    "Invalid Member ID or Date format (use YYYY-MM-DD).",
                    "Input Error",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }

        Connection conn = DatabaseConnection.getConnection();
        if (conn == null) return;

        String sql = "UPDATE members SET name = ?, email = ?, contact = ?, join_date = ?, status = ? WHERE member_id = ?";
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, name);
            pstmt.setString(2, email);
            pstmt.setString(3, contact);
            pstmt.setDate(4, joinDate);
            pstmt.setString(5, status);
            pstmt.setInt(6, memberId);

            int rowsAffected = pstmt.executeUpdate();
            if (rowsAffected > 0) {
                JOptionPane.showMessageDialog(this,
                        "Member updated successfully!",
                        "Success",
                        JOptionPane.INFORMATION_MESSAGE);
                loadMemberData();
                clearForm();
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this,
                    "Error updating member: " + ex.getMessage(),
                    "Database Error",
                    JOptionPane.ERROR_MESSAGE);
            ex.printStackTrace();
        }
    }

    private void deleteMember() {
        String idStr = idField.getText();
        if (idStr.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    "Please select a member from the table to delete.",
                    "Delete Error",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }

        int memberId;
        try {
            memberId = Integer.parseInt(idStr);
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this,
                    "Invalid Member ID.", "Delete Error",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }

        int choice = JOptionPane.showConfirmDialog(this,
                "Are you sure you want to delete this member? (ID: " + memberId + ")",
                "Confirm Deletion",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE);

        if (choice != JOptionPane.YES_OPTION) return;

        Connection conn = DatabaseConnection.getConnection();
        if (conn == null) return;

        String sql = "DELETE FROM members WHERE member_id = ?";
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, memberId);
            int rowsAffected = pstmt.executeUpdate();
            if (rowsAffected > 0) {
                JOptionPane.showMessageDialog(this,
                        "Member deleted successfully!",
                        "Success",
                        JOptionPane.INFORMATION_MESSAGE);
                loadMemberData();
                clearForm();
            }
        } catch (SQLException ex) {
            if (ex.getErrorCode() == 1451) {
                 JOptionPane.showMessageDialog(this,
                    "Cannot delete member: They have active issue records. \nReturn all books first.",
                    "Delete Error",
                    JOptionPane.ERROR_MESSAGE);
            } else {
                 JOptionPane.showMessageDialog(this,
                    "Error deleting member: " + ex.getMessage(),
                    "Database Error",
                    JOptionPane.ERROR_MESSAGE);
            }
            ex.printStackTrace();
        }
    }
}