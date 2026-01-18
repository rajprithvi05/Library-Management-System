import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/**
 * Main entry point for the Library Management System.
 * Sets the Look and Feel and launches the LoginFrame.
 */
public class Main {

    public static void main(String[] args) {
        // Run the application on the Event Dispatch Thread (EDT)
        SwingUtilities.invokeLater(() -> {
            try {
                // Set a modern Look and Feel (Nimbus)
                for (UIManager.LookAndFeelInfo info : UIManager.getInstalledLookAndFeels()) {
                    if ("Nimbus".equals(info.getName())) {
                        UIManager.setLookAndFeel(info.getClassName());
                        break;
                    }
                }
            } catch (Exception e) {
                // If Nimbus is not available, fall back to the default
                e.printStackTrace();
            }

            // Create and show the login frame
            LoginFrame loginFrame = new LoginFrame();
            loginFrame.setVisible(true);
        });
    }
}