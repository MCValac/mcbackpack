package io.github.mcvalac.mcbackpack.common.db.sql;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Pins the SQL of the servers no test connects to. SQLite runs in {@code SQLiteBackpackTest}. */
class SqlDialectTest {

    private static final String FOREIGN_KEY =
            "FOREIGN KEY (account_type, account_uuid) REFERENCES accounts (account_type, account_uuid))";

    @Test
    void mySqlKeepsItsTableAndStatements() {
        assertEquals(List.of("CREATE TABLE IF NOT EXISTS mcbackpacks (backpack_uuid CHAR(36) NOT NULL PRIMARY KEY, "
                        + "texture_value TEXT NOT NULL, pwd_hash VARCHAR(255) DEFAULT NULL, size INT DEFAULT 27, "
                        + "content LONGTEXT, created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, "
                        + "updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP, "
                        + "lock_holder VARCHAR(36) DEFAULT NULL, lock_time BIGINT DEFAULT NULL, "
                        + "account_type VARCHAR(50) DEFAULT NULL, account_uuid VARCHAR(36) DEFAULT NULL, " + FOREIGN_KEY),
                SqlDialect.MYSQL.schemaSql());
        assertEquals("INSERT IGNORE INTO mcbackpacks (backpack_uuid, texture_value, size, account_type, account_uuid) "
                + "VALUES (?, ?, ?, ?, ?)", SqlDialect.MYSQL.insertSql());
        assertEquals("UPDATE mcbackpacks SET pwd_hash = ? WHERE backpack_uuid = ?",
                SqlDialect.MYSQL.updateSql("pwd_hash"));
        assertEquals("UPDATE mcbackpacks SET lock_holder = ?, lock_time = UNIX_TIMESTAMP() WHERE backpack_uuid = ? "
                + "AND (lock_holder IS NULL OR lock_holder = ? OR lock_time < UNIX_TIMESTAMP() - 120)",
                SqlDialect.MYSQL.lockSql());
    }

    @Test
    void postgreSqlKeepsItsTableAndStatements() {
        assertEquals(List.of("CREATE TABLE IF NOT EXISTS mcbackpacks (backpack_uuid VARCHAR(36) NOT NULL PRIMARY KEY, "
                        + "texture_value TEXT NOT NULL, pwd_hash VARCHAR(255) DEFAULT NULL, size INT DEFAULT 27, "
                        + "content TEXT, created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, "
                        + "updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, "
                        + "lock_holder VARCHAR(36) DEFAULT NULL, lock_time BIGINT DEFAULT NULL, "
                        + "account_type VARCHAR(50) DEFAULT NULL, account_uuid UUID DEFAULT NULL, " + FOREIGN_KEY,
                "CREATE INDEX IF NOT EXISTS idx_mcbackpacks_account ON mcbackpacks (account_type, account_uuid)"),
                SqlDialect.POSTGRESQL.schemaSql());
        assertEquals("INSERT INTO mcbackpacks (backpack_uuid, texture_value, size, account_type, account_uuid) "
                + "VALUES (?, ?, ?, ?, ?) ON CONFLICT (backpack_uuid) DO NOTHING", SqlDialect.POSTGRESQL.insertSql());
        assertEquals("UPDATE mcbackpacks SET content = ?, lock_holder = NULL, lock_time = NULL, "
                + "updated_at = CURRENT_TIMESTAMP WHERE backpack_uuid = ? AND lock_holder = ?",
                SqlDialect.POSTGRESQL.saveSql());
        assertEquals("UPDATE mcbackpacks SET lock_time = CAST(EXTRACT(EPOCH FROM clock_timestamp()) AS BIGINT) "
                + "WHERE backpack_uuid = ? AND lock_holder = ?", SqlDialect.POSTGRESQL.renewSql());
    }
}
