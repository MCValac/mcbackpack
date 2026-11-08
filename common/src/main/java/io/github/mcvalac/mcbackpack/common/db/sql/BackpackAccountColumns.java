package io.github.mcvalac.mcbackpack.common.db.sql;

import io.github.mcvalac.mcbackpack.api.model.Account;
import io.github.mcvalac.mcbackpack.api.model.BackpackData;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import javax.sql.DataSource;

/**
 * The {@code account_type} and {@code account_uuid} columns of {@code mcbackpacks}: the
 * account a backpack belongs to, the same key MCEconomy uses.
 * <p>
 * {@link #migrate(DataSource)} adds the columns and their index to a table created by an
 * earlier MCBackpack, in place: existing rows keep every value and get a {@code NULL}
 * owner, which {@link #claim(DataSource, String, Account)} fills the next time an account
 * opens the backpack. Column and index presence is read through {@link DatabaseMetaData},
 * so one code path serves SQLite, MySQL and PostgreSQL, none of which agree on
 * {@code ADD COLUMN IF NOT EXISTS}.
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

    private BackpackAccountColumns() {
    }

    /**
     * Adds the owner columns and their index when they are missing. Safe to run on every
     * start.
     *
     * @param dataSource The backend's pool.
     * @throws SQLException When the table cannot be read or altered.
     */
    public static void migrate(DataSource dataSource) throws SQLException {
        try (Connection c = dataSource.getConnection()) {
            DatabaseMetaData meta = c.getMetaData();
            String catalog = c.getCatalog();
            String table = tableName(meta, catalog);
            try (Statement stmt = c.createStatement()) {
                if (!hasColumn(meta, catalog, table, TYPE_COLUMN)) {
                    stmt.execute("ALTER TABLE " + TABLE + " ADD COLUMN " + TYPE_COLUMN + " VARCHAR("
                            + Account.MAX_TYPE_LENGTH + ") DEFAULT NULL");
                }
                if (!hasColumn(meta, catalog, table, UUID_COLUMN)) {
                    stmt.execute("ALTER TABLE " + TABLE + " ADD COLUMN " + UUID_COLUMN + " VARCHAR("
                            + Account.MAX_UUID_LENGTH + ") DEFAULT NULL");
                }
                if (!hasIndex(meta, catalog, table)) {
                    stmt.execute("CREATE INDEX " + INDEX + " ON " + TABLE + " (" + TYPE_COLUMN + ", " + UUID_COLUMN + ")");
                }
            }
        }
    }

    /**
     * Records an owner on a backpack that has none.
     *
     * @param dataSource   The backend's pool.
     * @param backpackUuid The backpack.
     * @param owner        The account to record.
     * @return True when a row was updated.
     * @throws SQLException When the update fails.
     */
    public static boolean claim(DataSource dataSource, String backpackUuid, Account owner) throws SQLException {
        try (Connection c = dataSource.getConnection(); PreparedStatement ps = c.prepareStatement(CLAIM_SQL)) {
            ps.setString(1, owner.type());
            ps.setString(2, owner.uuid());
            ps.setString(3, backpackUuid);
            return ps.executeUpdate() > 0;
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

    /**
     * Finds the table's name as the database stores it: PostgreSQL folds unquoted names to
     * lower case, and some drivers report upper case.
     */
    private static String tableName(DatabaseMetaData meta, String catalog) throws SQLException {
        for (String candidate : new String[] {TABLE, TABLE.toUpperCase(Locale.ROOT)}) {
            try (ResultSet rs = meta.getTables(catalog, null, candidate, null)) {
                if (rs.next()) {
                    return rs.getString("TABLE_NAME");
                }
            }
        }
        return TABLE;
    }

    private static boolean hasColumn(DatabaseMetaData meta, String catalog, String table, String column)
            throws SQLException {
        try (ResultSet rs = meta.getColumns(catalog, null, table, null)) {
            while (rs.next()) {
                if (column.equalsIgnoreCase(rs.getString("COLUMN_NAME"))) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean hasIndex(DatabaseMetaData meta, String catalog, String table) throws SQLException {
        try (ResultSet rs = meta.getIndexInfo(catalog, null, table, false, true)) {
            while (rs.next()) {
                if (INDEX.equalsIgnoreCase(rs.getString("INDEX_NAME"))) {
                    return true;
                }
            }
        }
        return false;
    }
}
