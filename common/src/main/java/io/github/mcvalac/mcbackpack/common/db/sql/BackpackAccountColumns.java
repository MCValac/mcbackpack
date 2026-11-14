package io.github.mcvalac.mcbackpack.common.db.sql;

import io.github.mcvalac.mcbackpack.api.model.Account;
import io.github.mcvalac.mcbackpack.api.model.BackpackData;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import javax.sql.DataSource;

/**
 * The {@code account_type} and {@code account_uuid} columns of {@code mcbackpacks}: the
 * account a backpack belongs to, registered in the shared {@code accounts} table.
 * <p>
 * Both columns are nullable, since a backpack created without an owner is claimed later
 * by {@link #claim(DataSource, SharedAccounts.Dialect, String, Account)}, and they carry
 * a composite foreign key to {@code accounts}. Every write that sets an owner first
 * inserts the owner into {@code accounts} if it is missing, in the same connection.
 * </p>
 */
public final class BackpackAccountColumns {

    /** The backpack table. */
    public static final String TABLE = "mcbackpacks";

    /** The account type column. */
    public static final String TYPE_COLUMN = "account_type";

    /** The account identifier column. */
    public static final String UUID_COLUMN = "account_uuid";

    /** The index over both owner columns. */
    public static final String INDEX = "idx_mcbackpacks_account";

    private static final String CLAIM_SQL = "UPDATE " + TABLE + " SET " + TYPE_COLUMN + " = ?, " + UUID_COLUMN
            + " = ? WHERE backpack_uuid = ? AND " + TYPE_COLUMN + " IS NULL";

    private static final String LIST_SQL = "SELECT * FROM " + TABLE + " WHERE " + TYPE_COLUMN + " = ? AND "
            + UUID_COLUMN + " = ? ORDER BY created_at, backpack_uuid LIMIT ?";

    private static final String INDEX_SQL = "CREATE INDEX IF NOT EXISTS " + INDEX + " ON " + TABLE
            + " (" + TYPE_COLUMN + ", " + UUID_COLUMN + ")";

    private BackpackAccountColumns() {
    }

    /**
     * Creates the shared {@code accounts} table and {@code mcbackpacks} when they are
     * missing. Safe to run on every start.
     *
     * @param dataSource      The backend's pool.
     * @param dialect         The backend's dialect.
     * @param backpackColumns The dialect's column definitions of {@code mcbackpacks}
     *                        without the owner columns, comma separated.
     * @throws SQLException When a table cannot be created.
     */
    public static void createTables(DataSource dataSource, SharedAccounts.Dialect dialect, String backpackColumns)
            throws SQLException {
        try (Connection c = dataSource.getConnection(); Statement stmt = c.createStatement()) {
            SharedAccounts.create(c, dialect);
            stmt.execute("CREATE TABLE IF NOT EXISTS " + TABLE + " (" + backpackColumns + ", "
                    + dialect.ownerColumns() + ", " + SharedAccounts.FOREIGN_KEY + ")");
            // InnoDB indexes foreign key columns itself and has no CREATE INDEX IF NOT EXISTS.
            if (dialect != SharedAccounts.Dialect.MYSQL) {
                stmt.execute(INDEX_SQL);
            }
        }
    }

    /**
     * Inserts a backpack owned by an account, registering the account first.
     *
     * @param dataSource The backend's pool.
     * @param dialect    The backend's dialect.
     * @param insertSql  The dialect's insert that ignores an existing backpack; its
     *                   parameters are the backpack UUID, texture, size, account type and
     *                   account UUID.
     * @param uuid       The backpack.
     * @param texture    The texture value.
     * @param size       The inventory size.
     * @param owner      The owning account.
     * @throws SQLException When an insert fails.
     */
    public static void createOwned(DataSource dataSource, SharedAccounts.Dialect dialect, String insertSql,
                                   String uuid, String texture, int size, Account owner) throws SQLException {
        try (Connection c = dataSource.getConnection()) {
            SharedAccounts.ensure(c, dialect, owner);
            try (PreparedStatement ps = c.prepareStatement(insertSql)) {
                ps.setString(1, uuid);
                ps.setString(2, texture);
                ps.setInt(3, size);
                ps.setString(4, owner.type());
                ps.setString(5, owner.uuid());
                ps.executeUpdate();
            }
        }
    }

    /**
     * Records an owner on a backpack that has none, registering the account first.
     *
     * @param dataSource   The backend's pool.
     * @param dialect      The backend's dialect.
     * @param backpackUuid The backpack.
     * @param owner        The account to record.
     * @return True when a row was updated.
     * @throws SQLException When the update fails.
     */
    public static boolean claim(DataSource dataSource, SharedAccounts.Dialect dialect, String backpackUuid,
                                Account owner) throws SQLException {
        try (Connection c = dataSource.getConnection()) {
            SharedAccounts.ensure(c, dialect, owner);
            try (PreparedStatement ps = c.prepareStatement(CLAIM_SQL)) {
                ps.setString(1, owner.type());
                ps.setString(2, owner.uuid());
                ps.setString(3, backpackUuid);
                return ps.executeUpdate() > 0;
            }
        }
    }

    /**
     * Lists an account's backpacks, oldest first.
     *
     * @param dataSource The backend's pool.
     * @param owner      The account.
     * @param limit      The most rows to return; at least one.
     * @return The backpacks.
     * @throws SQLException When the query fails.
     */
    public static List<BackpackData> list(DataSource dataSource, Account owner, int limit) throws SQLException {
        List<BackpackData> found = new ArrayList<>();
        try (Connection c = dataSource.getConnection(); PreparedStatement ps = c.prepareStatement(LIST_SQL)) {
            ps.setString(1, owner.type());
            ps.setString(2, owner.uuid());
            ps.setInt(3, Math.max(1, limit));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    found.add(read(rs));
                }
            }
        }
        return found;
    }

    /**
     * Reads a full {@code mcbackpacks} row, owner included.
     *
     * @param rs A result set positioned on a row selected with {@code SELECT *}.
     * @return The backpack.
     * @throws SQLException When a column cannot be read.
     */
    public static BackpackData read(ResultSet rs) throws SQLException {
        return new BackpackData(
                rs.getString("backpack_uuid"),
                rs.getString("texture_value"),
                rs.getString("pwd_hash"),
                rs.getInt("size"),
                rs.getString("content"),
                Account.ofNullable(rs.getString(TYPE_COLUMN), rs.getString(UUID_COLUMN)));
    }
}
