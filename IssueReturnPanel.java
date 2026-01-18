import javax.swing.*;
import javax.swing.border.TitledBorder;
import java.awt.*;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Date;
import java.util.concurrent.TimeUnit;

/**
 * Panel for handling book issuing and returning.
 * This panel contains the core business logic in SQL transactions.
 */
public class IssueReturnPanel extends JPanel {

    // Issue components
    private JTextField issueBookIdField;
    private JTextField issueMemberIdField;
    private JButton issueButton;

    // Return components
    private JTextField returnBookIdField;
    private JTextField returnMemberIdField;
    private JButton returnButton;

    // Display tables
    private JTable issuedBooksTable;
    private JScrollPane issuedBooksScrollPane;

    public IssueReturnPanel() {
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        // --- Main Forms Panel (North) ---
        JPanel formsPanel = new JPanel(new GridLayout(1, 2, 10, 10)); // 1 row, 2 columns
        formsPanel.add(createIssuePanel());
        formsPanel.add(createReturnPanel());
        add(formsPanel, BorderLayout.NORTH);

        // --- Issued Books Table (Center) ---
        JPanel tablePanel = new JPanel(new BorderLayout());
        tablePanel.setBorder(BorderFactory.createTitledBorder("Currently Issued Books"));
        issuedBooksTable = new JTable();
        issuedBooksScrollPane = new JScrollPane(issuedBooksTable);
        tablePanel.add(issuedBooksScrollPane, BorderLayout.CENTER);

        // Refresh button for the table
        JButton refreshTableButton = new JButton("Refresh Issued Books List");
        refreshTableButton.addActionListener(e -> loadIssuedBooksData());
        tablePanel.add(refreshTableButton, BorderLayout.SOUTH);

        add(tablePanel, BorderLayout.CENTER);

        // --- Load data initially ---
        loadIssuedBooksData();

        // --- Add Action Listeners ---
        issueButton.addActionListener(e -> issueBook());
        returnButton.addActionListener(e -> returnBook());
    }

    /**
     * Creates the "Issue Book" form panel.
     */
    private JPanel createIssuePanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(BorderFactory.createTitledBorder("Issue Book"));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        gbc.gridx = 0; gbc.gridy = 0;
        panel.add(new JLabel("Book ID:"), gbc);
        gbc.gridx = 1; gbc.gridy = 0;
        issueBookIdField = new JTextField(15);
        panel.add(issueBookIdField, gbc);

        gbc.gridx = 0; gbc.gridy = 1;
        panel.add(new JLabel("Member ID:"), gbc);
        gbc.gridx = 1; gbc.gridy = 1;
        issueMemberIdField = new JTextField(15);
        panel.add(issueMemberIdField, gbc);

        gbc.gridx = 0; gbc.gridy = 2; gbc.gridwidth = 2;
        gbc.fill = GridBagConstraints.NONE;
        gbc.anchor = GridBagConstraints.CENTER;
        issueButton = new JButton("Issue Book");
        panel.add(issueButton, gbc);

        return panel;
    }

    /**
     * Creates the "Return Book" form panel.
     */
    private JPanel createReturnPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(BorderFactory.createTitledBorder("Return Book"));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        gbc.gridx = 0; gbc.gridy = 0;
        panel.add(new JLabel("Book ID:"), gbc);
        gbc.gridx = 1; gbc.gridy = 0;
        returnBookIdField = new JTextField(15);
        panel.add(returnBookIdField, gbc);

        gbc.gridx = 0; gbc.gridy = 1;
        panel.add(new JLabel("Member ID:"), gbc);
        gbc.gridx = 1; gbc.gridy = 1;
        returnMemberIdField = new JTextField(15);
        panel.add(returnMemberIdField, gbc);

        gbc.gridx = 0; gbc.gridy = 2; gbc.gridwidth = 2;
        gbc.fill = GridBagConstraints.NONE;
        gbc.anchor = GridBagConstraints.CENTER;
        returnButton = new JButton("Return Book");
        panel.add(returnButton, gbc);

        return panel;
    }

    /**
     * Loads all records from 'issue_records' where status is 'Issued'.
     */
    private void loadIssuedBooksData() {
        Connection conn = DatabaseConnection.getConnection();
        if (conn == null) return;

        // A more complex query to get names instead of just IDs
        String sql = "SELECT ir.issue_id, ir.book_id, b.name AS book_name, " +
                     "ir.member_id, m.name AS member_name, " +
                     "ir.issue_date, ir.due_date, ir.status " +
                     "FROM issue_records ir " +
                     "JOIN books b ON ir.book_id = b.book_id " +
                     "JOIN members m ON ir.member_id = m.member_id " +
                     "WHERE ir.status = 'Issued' " +
                     "ORDER BY ir.due_date ASC"; // Show most urgent first

        try (PreparedStatement pstmt = conn.prepareStatement(sql);
             ResultSet rs = pstmt.executeQuery()) {
            issuedBooksTable.setModel(TableHelper.buildTableModel(rs));
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this,
                    "Error loading issued books data: " + ex.getMessage(),
                    "Database Error",
                    JOptionPane.ERROR_MESSAGE);
            ex.printStackTrace();
        }
    }

    /**
     * Handles the logic for issuing a book. This involves multiple database
     * checks and updates, so it MUST be done in a transaction.
     */
    private void issueBook() {
        int bookId, memberId;
        try {
            bookId = Integer.parseInt(issueBookIdField.getText());
            memberId = Integer.parseInt(issueMemberIdField.getText());
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this,
                    "Book ID and Member ID must be valid numbers.",
                    "Input Error",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }

        Connection conn = DatabaseConnection.getConnection();
        if (conn == null) return;

        try {
            // --- Start Transaction ---
            conn.setAutoCommit(false);

            // 1. Check if member is active
            String checkMemberSql = "SELECT status FROM members WHERE member_id = ?";
            try (PreparedStatement psMember = conn.prepareStatement(checkMemberSql)) {
                psMember.setInt(1, memberId);
                try (ResultSet rsMember = psMember.executeQuery()) {
                    if (!rsMember.next()) {
                        throw new SQLException("Member ID " + memberId + " does not exist.");
                    }
                    if (!"Active".equalsIgnoreCase(rsMember.getString("status"))) {
                         throw new SQLException("Member " + memberId + " is suspended and cannot issue books.");
                    }
                }
            }

            // 2. Check if book is available (copies > 0)
            // Use FOR UPDATE to lock the row for this transaction
            String checkBookSql = "SELECT copies FROM books WHERE book_id = ? FOR UPDATE";
            int copies = 0;
            try (PreparedStatement psBook = conn.prepareStatement(checkBookSql)) {
                psBook.setInt(1, bookId);
                try (ResultSet rsBook = psBook.executeQuery()) {
                    if (!rsBook.next()) {
                        throw new SQLException("Book ID " + bookId + " does not exist.");
                    }
                    copies = rsBook.getInt("copies");
                    if (copies <= 0) {
                        throw new SQLException("Book ID " + bookId + " is out of stock.");
                    }
                }
            }

            // 3. Decrement book copies
            String updateBookSql = "UPDATE books SET copies = copies - 1 WHERE book_id = ?";
            try (PreparedStatement psUpdateBook = conn.prepareStatement(updateBookSql)) {
                psUpdateBook.setInt(1, bookId);
                psUpdateBook.executeUpdate();
            }

            // 4. Create new issue record
            String insertIssueSql = "INSERT INTO issue_records (book_id, member_id, issue_date, due_date, status) " +
                                  "VALUES (?, ?, CURDATE(), DATE_ADD(CURDATE(), INTERVAL 14 DAY), 'Issued')";
            try (PreparedStatement psInsertIssue = conn.prepareStatement(insertIssueSql)) {
                psInsertIssue.setInt(1, bookId);
                psInsertIssue.setInt(2, memberId);
                psInsertIssue.executeUpdate();
            }

            // --- Commit Transaction ---
            conn.commit();
            JOptionPane.showMessageDialog(this,
                    "Book ID " + bookId + " issued to Member ID " + memberId + " successfully.",
                    "Success",
                    JOptionPane.INFORMATION_MESSAGE);

            // Clear fields and refresh table
            issueBookIdField.setText("");
            issueMemberIdField.setText("");
            loadIssuedBooksData();
            // We should also refresh the BookPanel if it's visible, but that's more complex
            // A full app might use a listener/observer pattern. For now, just refresh this panel.

        } catch (SQLException ex) {
            // --- Rollback Transaction ---
            try {
                conn.rollback();
                JOptionPane.showMessageDialog(this,
                        "Transaction Failed: " + ex.getMessage(),
                        "Issue Error",
                        JOptionPane.ERROR_MESSAGE);
                ex.printStackTrace();
            } catch (SQLException rbex) {
                rbex.printStackTrace();
            }
        } finally {
            // --- End Transaction ---
            try {
                conn.setAutoCommit(true);
            } catch (SQLException ex) {
                ex.printStackTrace();
            }
        }
    }

    /**
     * Handles the logic for returning a book. This also MUST be a transaction.
     */
    private void returnBook() {
         int bookId, memberId;
        try {
            bookId = Integer.parseInt(returnBookIdField.getText());
            memberId = Integer.parseInt(returnMemberIdField.getText());
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this,
                    "Book ID and Member ID must be valid numbers.",
                    "Input Error",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }

        Connection conn = DatabaseConnection.getConnection();
        if (conn == null) return;

        try {
            // --- Start Transaction ---
            conn.setAutoCommit(false);

            // 1. Find the 'Issued' record. Lock the row.
            String findIssueSql = "SELECT issue_id, due_date FROM issue_records " +
                                "WHERE book_id = ? AND member_id = ? AND status = 'Issued' " +
                                "FOR UPDATE";
            int issueId = -1;
            Date dueDate = null;
            try (PreparedStatement psFind = conn.prepareStatement(findIssueSql)) {
                psFind.setInt(1, bookId);
                psFind.setInt(2, memberId);
                try (ResultSet rs = psFind.executeQuery()) {
                    if (!rs.next()) {
                        throw new SQLException("No active issue record found for Book ID " +
                                bookId + " and Member ID " + memberId);
                    }
                    issueId = rs.getInt("issue_id");
                    dueDate = rs.getDate("due_date");
                }
            }

            // 2. Update the issue record to 'Returned'
            String updateIssueSql = "UPDATE issue_records SET return_date = CURDATE(), status = 'Returned' " +
                                  "WHERE issue_id = ?";
            try (PreparedStatement psUpdateIssue = conn.prepareStatement(updateIssueSql)) {
                psUpdateIssue.setInt(1, issueId);
                psUpdateIssue.executeUpdate();
            }

            // 3. Increment the book copies
            String updateBookSql = "UPDATE books SET copies = copies + 1 WHERE book_id = ?";
            try (PreparedStatement psUpdateBook = conn.prepareStatement(updateBookSql)) {
                psUpdateBook.setInt(1, bookId);
                psUpdateBook.executeUpdate();
            }

            // --- Commit Transaction ---
            conn.commit();

            // Check for overdue
            Date today = new Date(System.currentTimeMillis());
            String message = "Book returned successfully.";
            if (today.after(dueDate)) {
                long diffInMillis = Math.abs(today.getTime() - dueDate.getTime());
                long diffInDays = TimeUnit.DAYS.convert(diffInMillis, TimeUnit.MILLISECONDS);
                message += "\nNOTE: This book is " + diffInDays + " day(s) overdue.";
                // In a full app, you would calculate and apply a fine here.
            }

            JOptionPane.showMessageDialog(this,
                    message,
                    "Success",
                    JOptionPane.INFORMATION_MESSAGE);

            // Clear fields and refresh table
            returnBookIdField.setText("");
            returnMemberIdField.setText("");
            loadIssuedBooksData();
            // Also refresh BookPanel table if possible...

        } catch (SQLException ex) {
            // --- Rollback Transaction ---
            try {
                conn.rollback();
                JOptionPane.showMessageDialog(this,
                        "Transaction Failed: " + ex.getMessage(),
                        "Return Error",
                        JOptionPane.ERROR_MESSAGE);
                ex.printStackTrace();
            } catch (SQLException rbex) {
                rbex.printStackTrace();
            }
        } finally {
            // --- End Transaction ---
            try {
                conn.setAutoCommit(true);
            } catch (SQLException ex) {
                ex.printStackTrace();
            }
        }
    }
}