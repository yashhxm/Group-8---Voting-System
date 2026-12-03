package ds.voting;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * @author Zhea May Dagangon
 */
public class DBConnection {
    private static final String SERVER_URL = "jdbc:mysql://localhost:3306/?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true";
    private static final String URL = "jdbc:mysql://localhost:3306/voting_db?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true";
    private static final String USER = "root";
    private static final String PASSWORD = "";

    public static Connection getConnection() throws SQLException {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            throw new SQLException("MySQL JDBC driver not found. Add mysql-connector-j to the project libraries.");
        }
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }

    public static String initializeDatabase() {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            try (Connection conn = DriverManager.getConnection(SERVER_URL, USER, PASSWORD);
                 Statement st = conn.createStatement()) {
                st.executeUpdate("CREATE DATABASE IF NOT EXISTS voting_db");
            }

            try (Connection conn = getConnection(); Statement st = conn.createStatement()) {
                st.executeUpdate("CREATE TABLE IF NOT EXISTS admins ("
                        + "username VARCHAR(50) PRIMARY KEY, "
                        + "password VARCHAR(100) NOT NULL)");

                st.executeUpdate("CREATE TABLE IF NOT EXISTS voters ("
                        + "voter_id INT PRIMARY KEY, "
                        + "name VARCHAR(100) NOT NULL, "
                        + "password VARCHAR(100) NOT NULL, "
                        + "registered BOOLEAN NOT NULL DEFAULT FALSE)");

                st.executeUpdate("CREATE TABLE IF NOT EXISTS candidates ("
                        + "candidate_id INT PRIMARY KEY, "
                        + "name VARCHAR(100) NOT NULL, "
                        + "party VARCHAR(100) NOT NULL)");

                // voter_id is UNIQUE so the database itself refuses a second vote from the same voter.
                st.executeUpdate("CREATE TABLE IF NOT EXISTS votes ("
                        + "vote_id INT AUTO_INCREMENT PRIMARY KEY, "
                        + "voter_id INT NOT NULL UNIQUE, "
                        + "candidate_id INT NOT NULL, "
                        + "vote_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP)");

                // One row (setting_id = 1) is created by the Admin from the GUI. Nothing is pre-loaded.
                st.executeUpdate("CREATE TABLE IF NOT EXISTS election_settings ("
                        + "setting_id INT PRIMARY KEY, "
                        + "title VARCHAR(150) NOT NULL, "
                        + "status VARCHAR(20) NOT NULL)");

                // The only predefined data: one Admin account.
                st.executeUpdate("INSERT IGNORE INTO admins (username, password) VALUES ('admin', 'admin123')");
            }
            return null;
        } catch (ClassNotFoundException e) {
            return "MySQL JDBC driver not found. Add mysql-connector-j to the project libraries.";
        } catch (SQLException e) {
            return "Database setup failed: " + e.getMessage();
        }
    }
}
