package io.github.mcvalac.mcbackpack.common.db.sql;

import io.github.mcengine.mclibs.common.sql.SharedAccounts;
import io.github.mcvalac.mcbackpack.api.db.IMCBackpackDB;

import java.util.ArrayList;
import java.util.List;

/**
 * What differs between the SQL databases that hold {@code mcbackpacks}: the column types,
 * the insert that ignores an existing backpack, who keeps
 * {@code updated_at} current, and the clock in seconds that the age of a lock is measured with.
 */
public enum SqlDialect {

    /** SQLite, where a trigger keeps {@code updated_at} current. */
    SQLITE(SharedAccounts.SQLITE,
            "backpack_uuid CHAR(36) NOT NULL PRIMARY KEY,texture_value TEXT NOT NULL,"
                    + "pwd_hash VARCHAR(255) DEFAULT NULL,size INT DEFAULT 27,content LONGTEXT,"
                    + "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP",
            "INSERT OR IGNORE INTO ", "", "", "CAST(strftime('%s', 'now') AS INTEGER)"),

    /** MySQL and MariaDB, which keep {@code updated_at} current themselves. */
    MYSQL(SharedAccounts.MYSQL,
            "backpack_uuid CHAR(36) NOT NULL PRIMARY KEY, texture_value TEXT NOT NULL, "
                    + "pwd_hash VARCHAR(255) DEFAULT NULL, size INT DEFAULT 27, content LONGTEXT, "
                    + "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, "
                    + "updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP",
            "INSERT IGNORE INTO ", "", "", "UNIX_TIMESTAMP()"),

    /** PostgreSQL, where every update sets {@code updated_at}. */
    POSTGRESQL(SharedAccounts.POSTGRESQL,
            "backpack_uuid VARCHAR(36) NOT NULL PRIMARY KEY, texture_value TEXT NOT NULL, "
                    + "pwd_hash VARCHAR(255) DEFAULT NULL, size INT DEFAULT 27, content TEXT, "
                    + "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP",
            "INSERT INTO ", " ON CONFLICT (backpack_uuid) DO NOTHING", ", updated_at = CURRENT_TIMESTAMP",
            "CAST(EXTRACT(EPOCH FROM clock_timestamp()) AS BIGINT)");

    private final SharedAccounts accounts;
    private final String columns;
    private final String insertSql;
    private final String touch;
    private final String now;

    SqlDialect(SharedAccounts accounts, String columns, String insertStart, String insertEnd, String touch,
               String now) {
        this.accounts = accounts;
        this.columns = columns;
        this.insertSql = insertStart + "mcbackpacks (backpack_uuid, texture_value, size, account_type, account_uuid) "
                + "VALUES (?, ?, ?, ?, ?)" + insertEnd;
        this.touch = touch;
        this.now = now;
    }

    /** {@return the shared {@code accounts} table in this dialect} */
    SharedAccounts accounts() {
        return accounts;
    }

    /**
     * The statements that create {@code mcbackpacks}, safe to run on every start. The owner
     * columns are nullable, since a backpack created without an owner is claimed later.
     *
     * @return The statements, in order; the {@code accounts} table must exist.
     */
    List<String> schemaSql() {
        List<String> statements = new ArrayList<>();
        statements.add("CREATE TABLE IF NOT EXISTS mcbackpacks (" + columns
                + ", lock_holder VARCHAR(36) DEFAULT NULL, lock_time BIGINT DEFAULT NULL, account_type " + accounts.typeColumn()
                + " DEFAULT NULL, account_uuid " + accounts.uuidColumn() + " DEFAULT NULL, "
                + SharedAccounts.FOREIGN_KEY + ")");
        // InnoDB indexes foreign key columns itself and has no CREATE INDEX IF NOT EXISTS.
        if (this != MYSQL) {
            statements.add("CREATE INDEX IF NOT EXISTS idx_mcbackpacks_account ON mcbackpacks "
                    + "(account_type, account_uuid)");
        }
        if (this == SQLITE) {
            statements.add("CREATE TRIGGER IF NOT EXISTS mcbackpacks_update_ts AFTER UPDATE ON mcbackpacks BEGIN "
                    + "  UPDATE mcbackpacks SET updated_at = CURRENT_TIMESTAMP WHERE backpack_uuid = NEW.backpack_uuid; "
                    + "END;");
        }
        return statements;
    }

    /**
     * The insert of a backpack, which leaves an existing one as it is.
     *
     * @return A statement whose parameters are the backpack UUID, texture, size, account type
     *         and account UUID.
     */
    String insertSql() {
        return insertSql;
    }

    /**
     * The update of one column of one backpack.
     *
     * @param column The column, a constant of the caller and never outside input.
     * @return A statement whose parameters are the new value and the backpack UUID.
     */
    String updateSql(String column) {
        return "UPDATE mcbackpacks SET " + column + " = ?" + touch + " WHERE backpack_uuid = ?";
    }

    /**
     * Takes a lock that is free, stale or the holder's own.
     *
     * @return A statement whose parameters are the holder, the backpack UUID and the holder.
     */
    String lockSql() {
        return "UPDATE mcbackpacks SET lock_holder = ?, lock_time = " + now + " WHERE backpack_uuid = ? "
                + "AND (lock_holder IS NULL OR lock_holder = ? OR lock_time < " + now + " - "
                + IMCBackpackDB.LOCK_STALE_SECONDS + ")";
    }

    /**
     * Keeps a lock from becoming stale.
     *
     * @return A statement whose parameters are the backpack UUID and the holder.
     */
    String renewSql() {
        return "UPDATE mcbackpacks SET lock_time = " + now + " WHERE backpack_uuid = ? AND lock_holder = ?";
    }

    /**
     * Gives a lock back.
     *
     * @return A statement whose parameters are the backpack UUID and the holder.
     */
    String unlockSql() {
        return "UPDATE mcbackpacks SET lock_holder = NULL, lock_time = NULL WHERE backpack_uuid = ? AND lock_holder = ?";
    }

    /**
     * Writes the contents and gives the lock back.
     *
     * @return A statement whose parameters are the contents, the backpack UUID and the holder.
     */
    String saveSql() {
        return "UPDATE mcbackpacks SET content = ?, lock_holder = NULL, lock_time = NULL" + touch
                + " WHERE backpack_uuid = ? AND lock_holder = ?";
    }
}
