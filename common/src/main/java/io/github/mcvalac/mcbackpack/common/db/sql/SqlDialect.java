package io.github.mcvalac.mcbackpack.common.db.sql;

import io.github.mcengine.mclibs.common.sql.SharedAccounts;

import java.util.ArrayList;
import java.util.List;

/**
 * What differs between the SQL databases that hold {@code mcbackpacks}: the column types,
 * the insert that ignores an existing backpack, and who keeps {@code updated_at} current.
 */
public enum SqlDialect {

    /** SQLite, where a trigger keeps {@code updated_at} current. */
    SQLITE(SharedAccounts.SQLITE,
            "backpack_uuid CHAR(36) NOT NULL PRIMARY KEY,texture_value TEXT NOT NULL,"
                    + "pwd_hash VARCHAR(255) DEFAULT NULL,size INT DEFAULT 27,content LONGTEXT,"
                    + "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP",
            "INSERT OR IGNORE INTO ", "", ""),

    /** MySQL and MariaDB, which keep {@code updated_at} current themselves. */
    MYSQL(SharedAccounts.MYSQL,
            "backpack_uuid CHAR(36) NOT NULL PRIMARY KEY, texture_value TEXT NOT NULL, "
                    + "pwd_hash VARCHAR(255) DEFAULT NULL, size INT DEFAULT 27, content LONGTEXT, "
                    + "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, "
                    + "updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP",
            "INSERT IGNORE INTO ", "", ""),

    /** PostgreSQL, where every update sets {@code updated_at}. */
    POSTGRESQL(SharedAccounts.POSTGRESQL,
            "backpack_uuid VARCHAR(36) NOT NULL PRIMARY KEY, texture_value TEXT NOT NULL, "
                    + "pwd_hash VARCHAR(255) DEFAULT NULL, size INT DEFAULT 27, content TEXT, "
                    + "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP",
            "INSERT INTO ", " ON CONFLICT (backpack_uuid) DO NOTHING", ", updated_at = CURRENT_TIMESTAMP");

    private final SharedAccounts accounts;
    private final String columns;
    private final String insertSql;
    private final String touch;

    SqlDialect(SharedAccounts accounts, String columns, String insertStart, String insertEnd, String touch) {
        this.accounts = accounts;
        this.columns = columns;
        this.insertSql = insertStart + "mcbackpacks (backpack_uuid, texture_value, size, account_type, account_uuid) "
                + "VALUES (?, ?, ?, ?, ?)" + insertEnd;
        this.touch = touch;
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
        statements.add("CREATE TABLE IF NOT EXISTS mcbackpacks (" + columns + ", " + "account_type " + accounts.typeColumn()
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
}
