package io.github.mcvalac.mcbackpack.common.db.sql;

import io.github.mcvalac.mcbackpack.api.model.Account;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Locale;

/**
 * The {@code accounts} table MCBackpack shares with MCMultiverse, MCRealm and every other
 * plugin keyed by {@code account_type} + {@code account_uuid}.
 * <p>
 * The {@code CREATE TABLE} statement of each dialect lives in
 * {@code schema/accounts/{dialect}.sql}, byte-identical to the copy in every other plugin
 * that shares the table; a unit test pins its SHA-256. Whichever plugin starts first
 * creates the table, and the others find it there.
 * </p>
 */
public final class SharedAccounts {

    /** The shared table. */
    public static final String TABLE = "accounts";

    /** The composite foreign key every account-keyed table declares. */
    public static final String FOREIGN_KEY = "FOREIGN KEY (account_type, account_uuid) "
            + "REFERENCES " + TABLE + " (account_type, account_uuid)";

    /**
     * The SQL dialects MCBackpack runs on, with what differs between them for the shared
     * table: its statement, how an account is inserted if missing, and the owner column
     * types that match the shared table's.
     */
    public enum Dialect {

        /** SQLite: every column is {@code TEXT}. */
        SQLITE("INSERT OR IGNORE INTO " + TABLE + " (account_type, account_uuid) VALUES (?, ?)",
                "TEXT", "TEXT"),

        /** MySQL: {@code VARCHAR(50)} and {@code VARCHAR(36)}. */
        MYSQL("INSERT IGNORE INTO " + TABLE + " (account_type, account_uuid) VALUES (?, ?)",
                "VARCHAR(50)", "VARCHAR(36)"),

        /** PostgreSQL: {@code VARCHAR(50)} and {@code UUID}. */
        POSTGRESQL("INSERT INTO " + TABLE + " (account_type, account_uuid) VALUES (?, ?) "
                + "ON CONFLICT (account_type, account_uuid) DO NOTHING",
                "VARCHAR(50)", "UUID");

        private final String insertIfMissing;
        private final String typeColumn;
        private final String uuidColumn;

        Dialect(String insertIfMissing, String typeColumn, String uuidColumn) {
            this.insertIfMissing = insertIfMissing;
            this.typeColumn = typeColumn;
            this.uuidColumn = uuidColumn;
        }

        /**
         * The resource holding this dialect's shared statement.
         *
         * @return The class path resource name.
         */
        public String resource() {
            return "schema/accounts/" + name().toLowerCase(Locale.ROOT) + ".sql";
        }

        /**
         * The owner column definitions of an account-keyed table, nullable, in the
         * shared table's types.
         *
         * @return {@code account_type ..., account_uuid ...}
         */
        public String ownerColumns() {
            return "account_type " + typeColumn + " DEFAULT NULL, account_uuid " + uuidColumn + " DEFAULT NULL";
        }
    }

    private SharedAccounts() {
    }

    /**
     * Reads the shared statement of a dialect exactly as stored.
     *
     * @param dialect The dialect.
     * @return The raw bytes of {@code schema/accounts/{dialect}.sql}.
     */
    public static byte[] bytes(Dialect dialect) {
        try (InputStream in = SharedAccounts.class.getClassLoader().getResourceAsStream(dialect.resource())) {
            if (in == null) {
                throw new IllegalStateException("Missing resource " + dialect.resource());
            }
            return in.readAllBytes();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /**
     * Creates the shared table when it is missing.
     *
     * @param connection An open connection.
     * @param dialect    The connection's dialect.
     * @throws SQLException When the statement fails.
     */
    public static void create(Connection connection, Dialect dialect) throws SQLException {
        try (Statement stmt = connection.createStatement()) {
            stmt.execute(new String(bytes(dialect), StandardCharsets.UTF_8).trim());
        }
    }

    /**
     * Inserts an account when it is not registered yet. Runs before the first write that
     * references the account, so the foreign key always finds it.
     *
     * @param connection An open connection.
     * @param dialect    The connection's dialect.
     * @param account    The account.
     * @throws SQLException When the insert fails.
     */
    public static void ensure(Connection connection, Dialect dialect, Account account) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(dialect.insertIfMissing)) {
            ps.setString(1, account.type());
            ps.setString(2, account.uuid());
            ps.executeUpdate();
        }
    }
}
