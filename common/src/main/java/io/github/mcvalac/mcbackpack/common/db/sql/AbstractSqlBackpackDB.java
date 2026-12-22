package io.github.mcvalac.mcbackpack.common.db.sql;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import io.github.mcvalac.mcbackpack.api.db.IMCBackpackDB;
import io.github.mcengine.mclibs.api.account.Account;
import io.github.mcvalac.mcbackpack.api.model.BackpackData;
import io.github.mcvalac.mcbackpack.common.db.StoredAccount;
import io.github.mcvalac.mcbackpack.common.security.PasswordHasher;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

/**
 * Stores backpacks in {@code mcbackpacks} over JDBC. SQLite, MySQL and PostgreSQL only add
 * how they connect; what differs in their SQL is in {@link SqlDialect}.
 * <p>
 * An owner is added to the shared {@code accounts} table before the first backpack that
 * references it, in the same connection.
 * </p>
 */
public abstract class AbstractSqlBackpackDB implements IMCBackpackDB {

    private final HikariDataSource dataSource;
    private final SqlDialect dialect;

    /**
     * Connects and creates the tables that are missing.
     *
     * @param config  The connection pool.
     * @param dialect The database's dialect.
     * @throws RuntimeException When the database cannot be reached or a table cannot be created.
     */
    protected AbstractSqlBackpackDB(HikariConfig config, SqlDialect dialect) {
        this.dataSource = new HikariDataSource(config);
        this.dialect = dialect;
        try (Connection c = dataSource.getConnection(); Statement stmt = c.createStatement()) {
            dialect.accounts().createTable(c);
            for (String sql : dialect.schemaSql()) {
                stmt.execute(sql);
            }
        } catch (SQLException e) {
            dataSource.close();
            throw new IllegalStateException("Could not create the backpack tables", e);
        }
    }

    /**
     * The pool of a database server, as opposed to a local file.
     *
     * @param jdbcUrl  The server's URL.
     * @param user     The database username.
     * @param password The database password.
     * @return The settings.
     */
    protected static HikariConfig serverPool(String jdbcUrl, String user, String password) {
        HikariConfig config = new HikariConfig();
        config.setJdbcUrl(jdbcUrl);
        config.setUsername(user);
        config.setPassword(password);
        config.setMaximumPoolSize(10);
        config.setMinimumIdle(2);
        config.setConnectionTimeout(30000);
        config.setLeakDetectionThreshold(10000);
        return config;
    }

    @Override
    public CompletableFuture<Void> create(String uuid, String texture, int size, Account owner) {
        return write(c -> {
            if (owner != null) {
                dialect.accounts().ensure(c, owner);
            }
            try (PreparedStatement ps = c.prepareStatement(dialect.insertSql())) {
                ps.setString(1, uuid);
                ps.setString(2, texture);
                ps.setInt(3, size);
                ps.setString(4, owner == null ? null : owner.type());
                ps.setString(5, owner == null ? null : owner.uuid().toString());
                ps.executeUpdate();
            }
        });
    }

    @Override
    public CompletableFuture<Boolean> claim(String uuid, Account owner) {
        if (owner == null) {
            return CompletableFuture.completedFuture(false);
        }
        return read(false, c -> {
            dialect.accounts().ensure(c, owner);
            try (PreparedStatement ps = c.prepareStatement("UPDATE mcbackpacks SET account_type = ?, account_uuid = ? "
                    + "WHERE backpack_uuid = ? AND account_type IS NULL")) {
                ps.setString(1, owner.type());
                ps.setString(2, owner.uuid().toString());
                ps.setString(3, uuid);
                return ps.executeUpdate() > 0;
            }
        });
    }

    @Override
    public CompletableFuture<List<BackpackData>> listByAccount(Account owner, int limit) {
        if (owner == null) {
            return CompletableFuture.completedFuture(List.of());
        }
        return read(List.of(), c -> {
            try (PreparedStatement ps = c.prepareStatement("SELECT * FROM mcbackpacks WHERE account_type = ? "
                    + "AND account_uuid = ? ORDER BY created_at, backpack_uuid LIMIT ?")) {
                ps.setString(1, owner.type());
                ps.setString(2, owner.uuid().toString());
                ps.setInt(3, Math.max(1, limit));
                List<BackpackData> found = new ArrayList<>();
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        found.add(row(rs));
                    }
                }
                return found;
            }
        });
    }

    @Override
    public CompletableFuture<BackpackData> open(String uuid) {
        return read(null, c -> find(c, uuid));
    }

    @Override
    public CompletableFuture<Void> setPwd(String uuid, String password) {
        return CompletableFuture.supplyAsync(() -> PasswordHasher.hash(password))
                .thenCompose(hash -> change(uuid, "pwd_hash", hash));
    }

    @Override
    public CompletableFuture<Boolean> checkPwd(String uuid, String input) {
        return read(false, c -> {
            BackpackData data = find(c, uuid);
            return data != null && (data.getPwdHash() == null || PasswordHasher.verify(input, data.getPwdHash()));
        });
    }

    @Override
    public CompletableFuture<Boolean> deletePwd(String uuid, String input) {
        return read(false, c -> {
            BackpackData data = find(c, uuid);
            if (data == null || (data.getPwdHash() != null && input != null
                    && !PasswordHasher.verify(input, data.getPwdHash()))) {
                return false;
            }
            update(c, uuid, "pwd_hash", null);
            return true;
        });
    }

    @Override
    public CompletableFuture<Void> save(String uuid, String contentBase64) {
        return change(uuid, "content", contentBase64);
    }

    @Override
    public CompletableFuture<Void> setTexture(String uuid, String texture) {
        return change(uuid, "texture_value", texture);
    }

    @Override
    public void close() {
        dataSource.close();
    }

    private static BackpackData find(Connection c, String uuid) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT * FROM mcbackpacks WHERE backpack_uuid = ?")) {
            ps.setString(1, uuid);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? row(rs) : null;
            }
        }
    }

    /** Changes one column of a backpack; fails when there is no such backpack. */
    private CompletableFuture<Void> change(String uuid, String column, String value) {
        return write(c -> {
            if (update(c, uuid, column, value) == 0) {
                throw new SQLException("No backpack " + uuid);
            }
        });
    }

    private int update(Connection c, String uuid, String column, String value) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(dialect.updateSql(column))) {
            ps.setString(1, value);
            ps.setString(2, uuid);
            return ps.executeUpdate();
        }
    }

    private static BackpackData row(ResultSet rs) throws SQLException {
        return new BackpackData(
                rs.getString("backpack_uuid"),
                rs.getString("texture_value"),
                rs.getString("pwd_hash"),
                rs.getInt("size"),
                rs.getString("content"),
                StoredAccount.read(rs.getString("account_type"), rs.getString("account_uuid")));
    }

    /** Runs a change off the calling thread; the future fails when the change does. */
    private CompletableFuture<Void> write(SqlWrite action) {
        return CompletableFuture.runAsync(() -> {
            try (Connection c = dataSource.getConnection()) {
                action.run(c);
            } catch (SQLException e) {
                throw new CompletionException(e);
            }
        });
    }

    /** Runs a query off the calling thread; a failure is logged and answers the fallback. */
    private <T> CompletableFuture<T> read(T fallback, SqlRead<T> query) {
        return CompletableFuture.supplyAsync(() -> {
            try (Connection c = dataSource.getConnection()) {
                return query.run(c);
            } catch (SQLException e) {
                e.printStackTrace();
                return fallback;
            }
        });
    }

    @FunctionalInterface
    private interface SqlRead<T> {
        T run(Connection connection) throws SQLException;
    }

    @FunctionalInterface
    private interface SqlWrite {
        void run(Connection connection) throws SQLException;
    }
}
