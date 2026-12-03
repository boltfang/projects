package com.bankapp.Config;

import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Utility class for opening JDBC database connections from classpath configuration properties.
 */
public class ConnectionUtil {

    /**
     * Loads database connection settings from application.properties on the classpath
     * and opens a new SQL Connection via DriverManager.
     *
     * @return an open SQL Connection configured with db.url, db.user, and db.password
     * @throws SQLException if a database access error occurs or the URL is invalid
     * @throws RuntimeException if application.properties is missing or cannot be read
     */
    public static Connection getConnection() throws SQLException {
        Properties props = new Properties();

        try (InputStream input = ConnectionUtil.class.getClassLoader().getResourceAsStream("application.properties")) {
            if (input == null) {
                throw new RuntimeException("Unable to find application.properties");
            }
            props.load(input);
        } catch (IOException e) {
            throw new RuntimeException("Failed to load application.properties", e);
        }

        String url = props.getProperty("db.url");
        String user = props.getProperty("db.user");
        String password = props.getProperty("db.password");

        return DriverManager.getConnection(url, user, password);
    }
}