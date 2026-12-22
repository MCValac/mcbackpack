package io.github.mcvalac.mcbackpack.common.db.sqlite;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import io.github.mcvalac.mcbackpack.api.db.IMCBackpackDB;
import io.github.mcvalac.mcbackpack.api.model.Account;
import io.github.mcvalac.mcbackpack.api.model.BackpackData;
import io.github.mcvalac.mcbackpack.common.db.sql.BackpackAccountColumns;
import io.github.mcvalac.mcbackpack.common.db.sql.SharedAccounts;
import io.github.mcvalac.mcbackpack.common.security.PasswordHasher;

import java.io.File;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * SQLite implementation of the {@link IMCBackpackDB} interface using HikariCP.
 * <p>
 * This class manages a local SQLite file database for storing backpack data. It configures
 * HikariCP with a strict single-connection pool and WAL mode to prevent database locking
 * while maintaining asynchronous operation compatibility.
 * </p>
 */
public class MCBackpackSQLite implements IMCBackpackDB {

    /** Inserts a backpack together with the account that owns it. */
    private static final String CREATE_OWNED_SQL =
            "INSERT OR IGNORE INTO mcbackpacks (backpack_uuid, texture_value, size, account_type, account_uuid) VALUES (?, ?, ?, ?, ?)";

    /** The connection pool data source. */
    private final HikariDataSource dataSource;

    /** Default database file name used when none is supplied. */
    private static final String DEFAULT_FILE_NAME = "mcbackpack.db";

    /**
     * Initializes the SQLite database using the default {@code mcbackpack.db} file name.
     *
     * @param dataFolderPath The directory path where the database file should be stored.
     */
    public MCBackpackSQLite(String dataFolderPath) {
        this(dataFolderPath, DEFAULT_FILE_NAME);
    }

    /**
     * Initializes the SQLite database connection and HikariCP pool.
     * Creates the database file in the specified folder if it doesn't exist.
     *
     * @param dataFolderPath The directory path where the database file should be stored.
     * @param fileName       The database file name inside {@code dataFolderPath}; falls back to
     *                       {@code mcbackpack.db} when null or blank.
     */
    public MCBackpackSQLite(String dataFolderPath, String fileName) {
        File folder = new File(dataFolderPath);
        if (!folder.exists()) {
            folder.mkdirs();
        }
        String resolvedName = (fileName == null || fileName.isBlank()) ? DEFAULT_FILE_NAME : fileName.trim();
        File dataFile = new File(folder, resolvedName);

        HikariConfig config = new HikariConfig();
        config.setJdbcUrl("jdbc:sqlite:" + dataFile.getAbsolutePath());
        config.setDriverClassName("org.sqlite.JDBC");
        
        // CRITICAL: SQLite only supports one concurrent writer. 
        // A pool size > 1 will cause "[SQLITE_BUSY] database is locked" errors.
        config.setMaximumPoolSize(1);
        config.setConnectionTestQuery("SELECT 1");
        // SQLite checks foreign keys only on connections that ask for it.
        config.setConnectionInitSql("PRAGMA foreign_keys = ON");

        // Optimizations for SQLite performance
        config.addDataSourceProperty("date_string_format", "yyyy-MM-dd HH:mm:ss");
        config.addDataSourceProperty("journal_mode", "WAL"); // Write-Ahead Logging
        config.addDataSourceProperty("synchronous", "NORMAL");

        this.dataSource = new HikariDataSource(config);

        try {
            createTable();
            createUpdateTrigger();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    /**
     * Creates the shared {@code accounts} table and {@code mcbackpacks} if they do not already exist.
     *
     * @throws SQLException If a database access error occurs.
     */
    private void createTable() throws SQLException {
        String columns = "backpack_uuid CHAR(36) NOT NULL PRIMARY KEY," +
                "texture_value TEXT NOT NULL," +
                "pwd_hash VARCHAR(255) DEFAULT NULL," +
                "size INT DEFAULT 27," +
                "content LONGTEXT," +
                "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP," +
                "updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP";
        BackpackAccountColumns.createTables(dataSource, SharedAccounts.Dialect.SQLITE, columns);
    }

    /**
     * Creates a trigger to automatically update the updated_at timestamp,
     * as SQLite does not natively support 'ON UPDATE CURRENT_TIMESTAMP'.
     *
     * @throws SQLException If a database access error occurs.
     */
    private void createUpdateTrigger() throws SQLException {
        String trigger = "CREATE TRIGGER IF NOT EXISTS mcbackpacks_update_ts " +
                "AFTER UPDATE ON mcbackpacks " +
                "BEGIN " +
                "  UPDATE mcbackpacks SET updated_at = CURRENT_TIMESTAMP WHERE backpack_uuid = NEW.backpack_uuid; " +
                "END;";
        try (Connection c = dataSource.getConnection(); Statement stmt = c.createStatement()) {
            stmt.execute(trigger);
        }
    }

    @Override
    public CompletableFuture<Void> create(String uuid, String texture, int size) {
        return CompletableFuture.runAsync(() -> {
            try (Connection c = dataSource.getConnection();
                 PreparedStatement ps = c.prepareStatement("INSERT INTO mcbackpacks (backpack_uuid, texture_value, size) VALUES (?, ?, ?)")) {
                ps.setString(1, uuid);
                ps.setString(2, texture);
                ps.setInt(3, size);
                ps.executeUpdate();
            } catch (SQLException e) {
                e.printStackTrace();
            }
        });
    }

    @Override
    public CompletableFuture<Void> create(String uuid, String texture, int size, Account owner) {
        if (owner == null) {
            return create(uuid, texture, size);
        }
        return CompletableFuture.runAsync(() -> {
            try {
                BackpackAccountColumns.createOwned(dataSource, SharedAccounts.Dialect.SQLITE, CREATE_OWNED_SQL,
                        uuid, texture, size, owner);
            } catch (SQLException e) {
                e.printStackTrace();
            }
        });
    }

    @Override
    public CompletableFuture<Boolean> claim(String uuid, Account owner) {
        if (owner == null) {
            return CompletableFuture.completedFuture(false);
        }
        return CompletableFuture.supplyAsync(() -> {
            try {
                return BackpackAccountColumns.claim(dataSource, SharedAccounts.Dialect.SQLITE, uuid, owner);
            } catch (SQLException e) {
                e.printStackTrace();
                return false;
            }
        });
    }

    @Override
    public CompletableFuture<List<BackpackData>> listByAccount(Account owner, int limit) {
        if (owner == null) {
            return CompletableFuture.completedFuture(List.of());
        }
        return CompletableFuture.supplyAsync(() -> {
            try {
                return BackpackAccountColumns.list(dataSource, owner, limit);
            } catch (SQLException e) {
                e.printStackTrace();
                return List.of();
            }
        });
    }

    @Override
    public CompletableFuture<BackpackData> open(String uuid) {
        return CompletableFuture.supplyAsync(() -> {
            try (Connection c = dataSource.getConnection();
                 PreparedStatement ps = c.prepareStatement("SELECT * FROM mcbackpacks WHERE backpack_uuid = ?")) {
                ps.setString(1, uuid);
                ResultSet rs = ps.executeQuery();
                if (rs.next()) {
                    return BackpackAccountColumns.read(rs);
                }
                return null;
            } catch (SQLException e) {
                e.printStackTrace();
                return null;
            }
        });
    }

    @Override
    public CompletableFuture<BackpackData> open(String uuid, String playerUuid) {
        // SQLite implementation does not currently use player tracking, redirect to base
        return open(uuid);
    }

    @Override
    public CompletableFuture<Void> setPwd(String uuid, String rawPassword) {
        return CompletableFuture.runAsync(() -> {
            String saltedHash = PasswordHasher.hash(rawPassword);
            try (Connection c = dataSource.getConnection();
                 PreparedStatement ps = c.prepareStatement("UPDATE mcbackpacks SET pwd_hash = ? WHERE backpack_uuid = ?")) {
                ps.setString(1, saltedHash);
                ps.setString(2, uuid);
                ps.executeUpdate();
            } catch (SQLException e) {
                e.printStackTrace();
            }
        });
    }

    @Override
    public CompletableFuture<Boolean> checkPwd(String uuid, String inputRaw) {
        return CompletableFuture.supplyAsync(() -> {
            try (Connection c = dataSource.getConnection();
                 PreparedStatement ps = c.prepareStatement("SELECT pwd_hash FROM mcbackpacks WHERE backpack_uuid = ?")) {
                ps.setString(1, uuid);
                ResultSet rs = ps.executeQuery();
                if (rs.next()) {
                    String storedHash = rs.getString("pwd_hash");
                    if (storedHash == null) return true;
                    return PasswordHasher.verify(inputRaw, storedHash);
                }
            } catch (SQLException e) {
                e.printStackTrace();
            }
            return false;
        });
    }

    @Override
    public CompletableFuture<Void> changePwd(String uuid, String newRaw) {
        return setPwd(uuid, newRaw);
    }

    @Override
    public CompletableFuture<Boolean> deletePwd(String uuid, String inputRaw) {
        return CompletableFuture.supplyAsync(() -> {
            try (Connection c = dataSource.getConnection()) {
                try (PreparedStatement check = c.prepareStatement("SELECT pwd_hash FROM mcbackpacks WHERE backpack_uuid = ?")) {
                    check.setString(1, uuid);
                    ResultSet rs = check.executeQuery();
                    if (rs.next()) {
                        String storedHash = rs.getString("pwd_hash");
                        if (storedHash != null && inputRaw != null && !PasswordHasher.verify(inputRaw, storedHash)) {
                            return false;
                        }
                    } else {
                        return false;
                    }
                }
                try (PreparedStatement ps = c.prepareStatement("UPDATE mcbackpacks SET pwd_hash = NULL WHERE backpack_uuid = ?")) {
                    ps.setString(1, uuid);
                    ps.executeUpdate();
                    return true;
                }
            } catch (SQLException e) {
                e.printStackTrace();
                return false;
            }
        });
    }

    @Override
    public CompletableFuture<Void> save(String uuid, String contentBase64) {
        return CompletableFuture.runAsync(() -> {
            try (Connection c = dataSource.getConnection();
                 PreparedStatement ps = c.prepareStatement("UPDATE mcbackpacks SET content = ? WHERE backpack_uuid = ?")) {
                ps.setString(1, contentBase64);
                ps.setString(2, uuid);
                ps.executeUpdate();
            } catch (SQLException e) {
                e.printStackTrace();
            }
        });
    }

    @Override
    public CompletableFuture<Void> save(String uuid, String contentBase64, String playerUuid) {
        // SQLite implementation does not currently use player tracking, redirect to base
        return save(uuid, contentBase64);
    }

    @Override
    public CompletableFuture<Void> setTexture(String uuid, String texture) {
        return CompletableFuture.runAsync(() -> {
            try (Connection c = dataSource.getConnection();
                 PreparedStatement ps = c.prepareStatement("UPDATE mcbackpacks SET texture_value = ? WHERE backpack_uuid = ?")) {
                ps.setString(1, texture);
                ps.setString(2, uuid);
                ps.executeUpdate();
            } catch (SQLException e) {
                e.printStackTrace();
            }
        });
    }

    @Override
    public void close() {
        if (dataSource != null && !dataSource.isClosed()) {
            dataSource.close();
        }
    }
}
