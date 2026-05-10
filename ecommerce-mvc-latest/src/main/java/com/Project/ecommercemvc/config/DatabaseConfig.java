package com.omar.ecommercemvc.config;

import jakarta.servlet.ServletContext;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class DatabaseConfig {

    private static String URL = "jdbc:mysql://localhost:3306/ecommerce-mvc";
    private static String USERNAME = "root";
    private static String PASSWORD = "12345";

    private DatabaseConfig() {
    }

    public static void init(ServletContext ctx) {
        URL = (String) ctx.getAttribute("dbUrl");
        USERNAME = (String) ctx.getAttribute("dbUsername");
        PASSWORD = (String) ctx.getAttribute("dbPassword");
    }

    public static Connection getConnection() {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            return DriverManager.getConnection(URL, USERNAME, PASSWORD);
        } catch (ClassNotFoundException | SQLException e) {
            throw new RuntimeException("Failed to get database connection", e);
        }
    }
}
