package io.github.mcvalac.mcbackpack.common.db.mysql;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import io.github.mcvalac.mcbackpack.api.db.IMCBackpackDB;
import io.github.mcvalac.mcbackpack.api.model.Account;
import io.github.mcvalac.mcbackpack.api.model.BackpackData;
import io.github.mcvalac.mcbackpack.common.db.sql.BackpackAccountColumns;
import io.github.mcvalac.mcbackpack.common.db.sql.SharedAccounts;
import io.github.mcvalac.mcbackpack.common.security.PasswordHasher;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * MySQL implementation of the {@link IMCBackpackDB} interface.
 * <p>
 * This class uses HikariCP for connection pooling and performs asynchronous database operations.
 * It handles the creation, retrieval, and management of backpack data in a MySQL database.
 * </p>
 */
public class MCBackpackMySQL implements IMCBackpackDB {

    /** Inserts a backpack together with the account that owns it. */
    private static final String CREATE_OWNED_SQL =
            "INSERT IGNORE INTO mcbackpacks (backpack_uuid, texture_value, size, account_type, account_uuid) VALUES (?, ?, ?, ?, ?)";

    /** The connection pool data source. */
    private final HikariDataSource dataSource;

    /**
     * Initializes the MySQL database connection using the provided credentials.
     *
     * @param host     The database host address (e.g., "localhost").
     * @param port     The database port (e.g., "3306").
     * @param database The database name.
     * @param user     The database username.
     * @param password The database password.
     * @param useSsl   Whether to use SSL for the connection.
     */
    public MCBackpackMySQL(String host, String port, String database, String user, String password, boolean useSsl) {
        HikariConfig config = new HikariConfig();
        config.setJdbcUrl("jdbc:mysql://" + host + ":" + port + "/" + database + "?useSSL=" + useSsl);
        config.setUsername(user);
        config.setPassword(password);
        
        config.setMaximumPoolSize(10);
        config.setMinimumIdle(2);
        config.setConnectionTimeout(30000); 
        config.setLeakDetectionThreshold(10000);
        
        config.addDataSourceProperty("cachePrepStmts", "true");
        config.addDataSourceProperty("prepStmtCacheSize", "250");
        config.addDataSourceProperty("prepStmtCacheSqlLimit", "2048");

        this.dataSource = new HikariDataSource(config);

        try {
            createTable();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    /**
     * Creates the necessary tables in the database if they do not already exist.
     *
     * @throws SQLException If a database access error occurs.
     */
    private void createTable() throws SQLException {
        String columns = "backpack_uuid CHAR(36) NOT NULL PRIMARY KEY, " +
                "texture_value TEXT NOT NULL, " +
                "pwd_hash VARCHAR(255) DEFAULT NULL, " +
                "size INT DEFAULT 27, " +
                "content LONGTEXT, " +
                "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, " +
                "updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP";
        BackpackAccountColumns.createTables(dataSource, SharedAccounts.Dialect.MYSQL, columns);
    }

    @Override
    public CompletableFuture<Void> create(String uuid, String texture, int size) {
        return CompletableFuture.runAsync(() -> {
            String insertSql = "INSERT IGNORE INTO mcbackpacks (backpack_uuid, texture_value, size) VALUES (?, ?, ?)";
            try (Connection conn = dataSource.getConnection();
                 PreparedStatement ps = conn.prepareStatement(insertSql)) {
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
                BackpackAccountColumns.createOwned(dataSource, SharedAccounts.Dialect.MYSQL, CREATE_OWNED_SQL,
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
                return BackpackAccountColumns.claim(dataSource, SharedAccounts.Dialect.MYSQL, uuid, owner);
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
            try (Connection conn = dataSource.getConnection()) {
                try (PreparedStatement ps = conn.prepareStatement("SELECT * FROM mcbackpacks WHERE backpack_uuid = ?")) {
                    ps.setString(1, uuid);
                    ResultSet rs = ps.executeQuery();
                    if (rs.next()) {
                        return BackpackAccountColumns.read(rs);
                    }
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
        // MySQL implementation does not currently use player tracking, redirect to base
        return open(uuid);
    }

    @Override
    public CompletableFuture<Void> setPwd(String uuid, String rawPassword) {
        return CompletableFuture.runAsync(() -> {
            String saltedHash = PasswordHasher.hash(rawPassword);
            
            try (Connection conn = dataSource.getConnection();
                 PreparedStatement ps = conn.prepareStatement("UPDATE mcbackpacks SET pwd_hash = ? WHERE backpack_uuid = ?")) {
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
            try (Connection conn = dataSource.getConnection();
                 PreparedStatement ps = conn.prepareStatement("SELECT pwd_hash FROM mcbackpacks WHERE backpack_uuid = ?")) {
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
            try (Connection conn = dataSource.getConnection()) {
                try (PreparedStatement check = conn.prepareStatement("SELECT pwd_hash FROM mcbackpacks WHERE backpack_uuid = ?")) {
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
                try (PreparedStatement ps = conn.prepareStatement("UPDATE mcbackpacks SET pwd_hash = NULL WHERE backpack_uuid = ?")) {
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
            try (Connection conn = dataSource.getConnection();
                 PreparedStatement ps = conn.prepareStatement("UPDATE mcbackpacks SET content = ? WHERE backpack_uuid = ?")) {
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
        // MySQL implementation does not currently use player tracking, redirect to base
        return save(uuid, contentBase64);
    }

    @Override
    public CompletableFuture<Void> setTexture(String uuid, String texture) {
        return CompletableFuture.runAsync(() -> {
            try (Connection conn = dataSource.getConnection();
                 PreparedStatement ps = conn.prepareStatement("UPDATE mcbackpacks SET texture_value = ? WHERE backpack_uuid = ?")) {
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
