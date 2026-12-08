package config;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Opens the single JDBC connection to the employeeData database.
 * Settings come from db.properties (url, user, password) so no password is hard-coded.
 */
public final class DBConnection {
    private static final String CONFIG_FILE = "db.properties";
    private static Connection connection;

    private DBConnection() {
    }

    public static synchronized Connection get() throws SQLException {
        if (connection == null || connection.isClosed()) {
            Properties p = loadProperties();
            connection = DriverManager.getConnection(
                    p.getProperty("url", "jdbc:mysql://localhost:3306/employeeData"),
                    p.getProperty("user", "root"),
                    p.getProperty("password", ""));
        }
        return connection;
    }

    public static synchronized void close() {
        if (connection != null) {
            try {
                connection.close();
            } catch (SQLException ignored) {
                // closing anyway
            }
            connection = null;
        }
    }

    private static Properties loadProperties() throws SQLException {
        Properties p = new Properties();
        try (InputStream in = new FileInputStream(CONFIG_FILE)) {
            p.load(in);
        } catch (IOException e) {
            throw new SQLException("Could not read " + CONFIG_FILE
                    + ". Copy db.properties.example to db.properties and enter your MySQL login.");
        }
        return p;
    }
}
