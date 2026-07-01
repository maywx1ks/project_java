package com.enterprise.tools;


// Narzędzie techniczne do inicjalizacji i szybkiego sprawdzenia tabel H2.
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;

import com.enterprise.storage.JdbcArchiveStorage;

public class DatabaseInitializer {
    public static void main(String[] args) throws Exception {
        JdbcArchiveStorage storage = JdbcArchiveStorage.createDefault();
        storage.initialize();
        System.out.println("Database initialized: " + storage.getUrl());
        try (Connection connection = DriverManager.getConnection(storage.getUrl(), "sa", "");
             Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery(
                     "SELECT TABLE_NAME FROM INFORMATION_SCHEMA.TABLES WHERE TABLE_SCHEMA = 'PUBLIC' ORDER BY TABLE_NAME")) {
            while (resultSet.next()) {
                System.out.println("Table: " + resultSet.getString(1));
            }
        }
    }
}

