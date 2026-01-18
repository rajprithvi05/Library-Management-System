import javax.swing.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

/**
 * The main application window after a successful login.
 * Uses a JTabbedPane to organize different management panels.
 */
public class MainFrame extends JFrame {

    public MainFrame() {
        setTitle("Library Management Dashboard");
        setSize(1000, 700);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null); // Center the window

        JTabbedPane tabbedPane = new JTabbedPane();

        // Add tabs
        tabbedPane.addTab("Issue / Return", new IssueReturnPanel());
        tabbedPane.addTab("Book Management", new BookPanel());
        tabbedPane.addTab("Member Management", new MemberPanel());
        tabbedPane.addTab("Staff Management", new StaffPanel());
        // You could also add an Admin Management panel here

        add(tabbedPane);

        // Add a window listener to close the database connection on exit
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                DatabaseConnection.closeConnection();
                System.out.println("Application closing.");
                super.windowClosing(e);
            }
        });
    }
}