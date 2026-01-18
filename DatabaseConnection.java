import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Utility class for managing the database connection.
 *
 * !! IMPORTANT !!
 * 1. Make sure you have the MySQL JDBC driver (.jar file) in your project's classpath.
 * 2. Update the DB_URL, DB_USER, and DB_PASS variables to match your
 * local MySQL setup.
 */
public class DatabaseConnection {

    // Update these details to match your local database
    private static final String DB_URL = "jdbc:mysql://localhost:3306/library_db";
    private static final String DB_USER = "root";
    private static final String DB_PASS = "Hello@sql25"; // <--- !! CHANGE THIS !!

    private static Connection connection = null;

    /**
     * Establishes and returns a database connection.
     *
     * @return A Connection object or null if connection fails.
     */
    public static Connection getConnection() {
        if (connection != null) {
            return connection;
        }

        try {
            // Load the MySQL JDBC driver
            // This step is often not needed with modern JDBC drivers
            // Class.forName("com.mysql.cj.jdbc.Driver");

            // Establish the connection
            connection = DriverManager.getConnection(DB_URL, DB_USER, DB_PASS);
            System.out.println("Database connection successful!");
            return connection;

        } catch (SQLException e) {
            // Use JOptionPane for better error visibility in a Swing app
            javax.swing.JOptionPane.showMessageDialog(null,
                    "Database Connection Error: \n" + e.getMessage(),
                    "Database Error",
                    javax.swing.JOptionPane.ERROR_MESSAGE);
            e.printStackTrace();
            return null;
        }
    }

    /**
     * Closes the database connection.
     */
    public static void closeConnection() {
        if (connection != null) {
            try {
                connection.close();
                System.out.println("Database connection closed.");
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
    }
}