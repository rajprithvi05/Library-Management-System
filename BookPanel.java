import javax.swing.*;
import javax.swing.event.ListSelectionEvent;
import javax.swing.event.ListSelectionListener;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * Panel for CRUD operations on the 'books' table.
 */
public class BookPanel extends JPanel {

    private JTable bookTable;
    private JScrollPane scrollPane;
    private DefaultTableModel tableModel;

    // Form fields
    private JTextField idField;
    private JTextField categoryField;
    private JTextField nameField;
    private JTextField authorField;
    private JTextField copiesField;

    // Buttons
    private JButton addButton;
    private JButton updateButton;
    private JButton deleteButton;
    private JButton clearButton;
    private JButton refreshButton;

    public BookPanel() {
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        // --- Table Panel (Center) ---
        bookTable = new JTable();
        scrollPane = new JScrollPane(bookTable);
        add(scrollPane, BorderLayout.CENTER);

        // --- Form Panel (South) ---
        JPanel formPanel = new JPanel(new GridBagLayout());
        formPanel.setBorder(BorderFactory.createTitledBorder("Manage Books"));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        // Row 1: ID and Category
        gbc.gridx = 0; gbc.gridy = 0;
        formPanel.add(new JLabel("Book ID:"), gbc);
        gbc.gridx = 1; gbc.gridy = 0;
        idField = new JTextField(10);
        idField.setEditable(false); // ID is auto-increment
        formPanel.add(idField, gbc);

        gbc.gridx = 2; gbc.gridy = 0;
        formPanel.add(new JLabel("Category:"), gbc);
        gbc.gridx = 3; gbc.gridy = 0;
        categoryField = new JTextField(20);
        formPanel.add(categoryField, gbc);

        // Row 2: Name
        gbc.gridx = 0; gbc.gridy = 1;
        formPanel.add(new JLabel("Name:"), gbc);
        gbc.gridx = 1; gbc.gridy = 1; gbc.gridwidth = 3; // Span 3 columns
        nameField = new JTextField(30);
        formPanel.add(nameField, gbc);
        gbc.gridwidth = 1; // Reset gridwidth

        // Row 3: Author and Copies
        gbc.gridx = 0; gbc.gridy = 2;
        formPanel.add(new JLabel("Author:"), gbc);
        gbc.gridx = 1; gbc.gridy = 2;
        authorField = new JTextField(20);
        formPanel.add(authorField, gbc);

        gbc.gridx = 2; gbc.gridy = 2;
        formPanel.add(new JLabel("Copies:"), gbc);
        gbc.gridx = 3; gbc.gridy = 2;
        copiesField = new JTextField(10);
        formPanel.add(copiesField, gbc);

        add(formPanel, BorderLayout.SOUTH);

        // --- Button Panel (East) ---
        JPanel buttonPanel = new JPanel();
        // Use BoxLayout for a vertical stack of buttons
        buttonPanel.setLayout(new BoxLayout(buttonPanel, BoxLayout.Y_AXIS));
        buttonPanel.setBorder(BorderFactory.createEmptyBorder(10, 0, 10, 10));

        // Create buttons with consistent sizing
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
            buttonPanel.add(Box.createRigidArea(new Dimension(0, 10))); // Add spacing
        }
        add(buttonPanel, BorderLayout.EAST);


        // --- Load Initial Data ---
        loadBookData();

        // --- Add Action Listeners ---
        refreshButton.addActionListener(e -> loadBookData());
        addButton.addActionListener(e -> addBook());
        updateButton.addActionListener(e -> updateBook());
        deleteButton.addActionListener(e -> deleteBook());
        clearButton.addActionListener(e -> clearForm());

        // Add Table Row Selection Listener
        bookTable.getSelectionModel().addListSelectionListener(new ListSelectionListener() {
            @Override
            public void valueChanged(ListSelectionEvent e) {
                // When a row is selected, populate the form
                if (!e.getValueIsAdjusting() && bookTable.getSelectedRow() != -1) {
                    populateFormFromSelectedRow();
                }
            }
        });
    }

    /**
     * Fetches book data from the database and populates the JTable.
     */
    private void loadBookData() {
        Connection conn = DatabaseConnection.getConnection();
        if (conn == null) return;

        String sql = "SELECT * FROM books ORDER BY book_id";
        try (PreparedStatement pstmt = conn.prepareStatement(sql);
             ResultSet rs = pstmt.executeQuery()) {

            // Use the helper class to build the table model
            tableModel = TableHelper.buildTableModel(rs);
            bookTable.setModel(tableModel);

        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this,
                    "Error loading book data: " + ex.getMessage(),
                    "Database Error",
                    JOptionPane.ERROR_MESSAGE);
            ex.printStackTrace();
        }
    }

    /**
     * Populates the form fields based on the currently selected row in the table.
     */
    private void populateFormFromSelectedRow() {
        int selectedRow = bookTable.getSelectedRow();
        if (selectedRow == -1) return;

        idField.setText(tableModel.getValueAt(selectedRow, 0).toString());
        categoryField.setText(tableModel.getValueAt(selectedRow, 1).toString());
        nameField.setText(tableModel.getValueAt(selectedRow, 2).toString());
        authorField.setText(tableModel.getValueAt(selectedRow, 3).toString());
        copiesField.setText(tableModel.getValueAt(selectedRow, 4).toString());
    }

    /**
     * Clears all form fields.
     */
    private void clearForm() {
        idField.setText("");
        categoryField.setText("");
        nameField.setText("");
        authorField.setText("");
        copiesField.setText("");
        bookTable.clearSelection();
    }

    /**
     * Adds a new book record to the database.
     */
    private void addBook() {
        String category = categoryField.getText();
        String name = nameField.getText();
        String author = authorField.getText();
        String copiesStr = copiesField.getText();

        if (name.isEmpty() || copiesStr.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    "Name and Copies are required.",
                    "Input Error",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }

        int copies;
        try {
            copies = Integer.parseInt(copiesStr);
            if (copies < 0) throw new NumberFormatException();
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this,
                    "Copies must be a valid non-negative number.",
                    "Input Error",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }

        Connection conn = DatabaseConnection.getConnection();
        if (conn == null) return;

        String sql = "INSERT INTO books (category, name, author, copies) VALUES (?, ?, ?, ?)";
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, category);
            pstmt.setString(2, name);
            pstmt.setString(3, author);
            pstmt.setInt(4, copies);

            int rowsAffected = pstmt.executeUpdate();
            if (rowsAffected > 0) {
                JOptionPane.showMessageDialog(this,
                        "Book added successfully!",
                        "Success",
                        JOptionPane.INFORMATION_MESSAGE);
                loadBookData(); // Refresh table
                clearForm();    // Clear form
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this,
                    "Error adding book: " + ex.getMessage(),
                    "Database Error",
                    JOptionPane.ERROR_MESSAGE);
            ex.printStackTrace();
        }
    }

    /**
     * Updates an existing book record in the database.
     */
    private void updateBook() {
        String idStr = idField.getText();
        if (idStr.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    "Please select a book from the table to update.",
                    "Update Error",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }

        String category = categoryField.getText();
        String name = nameField.getText();
        String author = authorField.getText();
        String copiesStr = copiesField.getText();

        if (name.isEmpty() || copiesStr.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    "Name and Copies are required.",
                    "Input Error",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }

        int bookId, copies;
        try {
            bookId = Integer.parseInt(idStr);
            copies = Integer.parseInt(copiesStr);
            if (copies < 0) throw new NumberFormatException();
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this,
                    "Copies must be a valid non-negative number.",
                    "Input Error",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }

        Connection conn = DatabaseConnection.getConnection();
        if (conn == null) return;

        String sql = "UPDATE books SET category = ?, name = ?, author = ?, copies = ? WHERE book_id = ?";
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, category);
            pstmt.setString(2, name);
            pstmt.setString(3, author);
            pstmt.setInt(4, copies);
            pstmt.setInt(5, bookId);

            int rowsAffected = pstmt.executeUpdate();
            if (rowsAffected > 0) {
                JOptionPane.showMessageDialog(this,
                        "Book updated successfully!",
                        "Success",
                        JOptionPane.INFORMATION_MESSAGE);
                loadBookData(); // Refresh table
                clearForm();    // Clear form
            } else {
                JOptionPane.showMessageDialog(this,
                        "Could not find book with ID " + bookId + " to update.",
                        "Update Error",
                        JOptionPane.ERROR_MESSAGE);
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this,
                    "Error updating book: " + ex.getMessage(),
                    "Database Error",
                    JOptionPane.ERROR_MESSAGE);
            ex.printStackTrace();
        }
    }

    /**
     * Deletes a book record from the database.
     */
    private void deleteBook() {
        String idStr = idField.getText();
        if (idStr.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    "Please select a book from the table to delete.",
                    "Delete Error",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }

        int bookId;
        try {
            bookId = Integer.parseInt(idStr);
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this,
                    "Invalid Book ID.",
                    "Delete Error",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }

        // Confirmation dialog
        int choice = JOptionPane.showConfirmDialog(this,
                "Are you sure you want to delete this book? (ID: " + bookId + ")",
                "Confirm Deletion",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE);

        if (choice != JOptionPane.YES_OPTION) {
            return; // User cancelled
        }

        Connection conn = DatabaseConnection.getConnection();
        if (conn == null) return;

        // Note: You should check for foreign key constraints first.
        // If a book is currently issued, deleting it will cause an SQL error.
        // A more robust app would check issue_records first or use ON DELETE SET NULL/CASCADE
        String sql = "DELETE FROM books WHERE book_id = ?";
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, bookId);

            int rowsAffected = pstmt.executeUpdate();
            if (rowsAffected > 0) {
                JOptionPane.showMessageDialog(this,
                        "Book deleted successfully!",
                        "Success",
                        JOptionPane.INFORMATION_MESSAGE);
                loadBookData(); // Refresh table
                clearForm();    // Clear form
            }
        } catch (SQLException ex) {
            // Check for foreign key constraint violation
            if (ex.getErrorCode() == 1451) { // MySQL error code for FK constraint
                 JOptionPane.showMessageDialog(this,
                    "Cannot delete book: It is currently issued to a member. \nReturn the book first.",
                    "Delete Error",
                    JOptionPane.ERROR_MESSAGE);
            } else {
                 JOptionPane.showMessageDialog(this,
                    "Error deleting book: " + ex.getMessage(),
                    "Database Error",
                    JOptionPane.ERROR_MESSAGE);
            }
            ex.printStackTrace();
        }
    }
}