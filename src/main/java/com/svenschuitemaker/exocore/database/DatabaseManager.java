package com.svenschuitemaker.exocore.database;

import org.bukkit.plugin.java.JavaPlugin;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

public final class DatabaseManager {

    private final JavaPlugin plugin;
    private String jdbcUrl;
    private String username;
    private String password;

    public DatabaseManager(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    public void connect() throws SQLException {
        String host = plugin.getConfig().getString("database.host", "127.0.0.1");
        int port = plugin.getConfig().getInt("database.port", 3306);
        String database = plugin.getConfig().getString("database.name", "exocore");
        username = plugin.getConfig().getString("database.username", "exocore");
        password = plugin.getConfig().getString("database.password", "");
        boolean useSsl = plugin.getConfig().getBoolean("database.use-ssl", false);

        jdbcUrl = "jdbc:mysql://" + host + ":" + port + "/" + database
                + "?useSSL=" + useSsl
                + "&allowPublicKeyRetrieval=true"
                + "&serverTimezone=UTC"
                + "&characterEncoding=UTF-8"
                + "&rewriteBatchedStatements=true";

        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException exception) {
            throw new SQLException("MySQL driver is missing from ExoCore.jar", exception);
        }

        try (Connection connection = getConnection()) {
            if (!connection.isValid(5)) {
                throw new SQLException("MySQL connection validation failed.");
            }
        }
    }

    public Connection getConnection() throws SQLException {
        if (jdbcUrl == null) {
            throw new SQLException("DatabaseManager has not been connected yet.");
        }
        return DriverManager.getConnection(jdbcUrl, username, password);
    }

    public void createTables() throws SQLException {
        try (Connection connection = getConnection(); Statement statement = connection.createStatement()) {
            statement.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS exocore_profiles (
                        uuid CHAR(36) PRIMARY KEY,
                        last_name VARCHAR(16) NOT NULL,
                        mining_level INT NOT NULL DEFAULT 1,
                        mining_experience BIGINT NOT NULL DEFAULT 0,
                        credits BIGINT NOT NULL DEFAULT 0,
                        updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
                    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4
                    """);

            statement.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS exocore_ships (
                        uuid CHAR(36) PRIMARY KEY,
                        ship_index INT NOT NULL UNIQUE AUTO_INCREMENT,
                        center_x INT NOT NULL,
                        center_y INT NOT NULL,
                        center_z INT NOT NULL,
                        created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
                    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4
                    """);
        }
    }

    public void close() {
        jdbcUrl = null;
        username = null;
        password = null;
    }
}
