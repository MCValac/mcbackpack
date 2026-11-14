package io.github.mcvalac.mcbackpack.common.db.sqlite;

import io.github.mcvalac.mcbackpack.api.model.Account;
import io.github.mcvalac.mcbackpack.api.model.BackpackData;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SQLiteAccountMigrationTest {

    private static final String LEGACY_TABLE = "CREATE TABLE mcbackpacks ("
            + "backpack_uuid CHAR(36) NOT NULL PRIMARY KEY, texture_value TEXT NOT NULL, "
            + "pwd_hash VARCHAR(255) DEFAULT NULL, size INT DEFAULT 27, content LONGTEXT, "
            + "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP)";

    @TempDir
    Path folder;

    @Test
    void legacyRowsKeepTheirDataAndAreClaimedOnce() throws Exception {
        String legacy = UUID.randomUUID().toString();
        try (Connection c = DriverManager.getConnection("jdbc:sqlite:" + folder.resolve("mcbackpack.db"));
             Statement stmt = c.createStatement()) {
            stmt.execute(LEGACY_TABLE);
            stmt.execute("INSERT INTO mcbackpacks (backpack_uuid, texture_value, size, content) VALUES ('"
                    + legacy + "', 'tex', 54, 'payload')");
        }

        MCBackpackSQLite db = new MCBackpackSQLite(folder.toString());
        try {
            BackpackData before = db.open(legacy).join();
            assertEquals(54, before.getSize());
            assertEquals("payload", before.getContent());
            assertTrue(before.getOwner().isEmpty());

            Account first = Account.player(UUID.randomUUID());
            Account second = new Account("clan", UUID.randomUUID().toString());
            assertTrue(db.claim(legacy, first).join());
            assertFalse(db.claim(legacy, second).join());
            assertEquals(first, db.open(legacy).join().getOwner().orElseThrow());
        } finally {
            db.close();
        }

        // A second start finds the columns and the index already there.
        MCBackpackSQLite again = new MCBackpackSQLite(folder.toString());
        again.close();
        try (Connection c = DriverManager.getConnection("jdbc:sqlite:" + folder.resolve("mcbackpack.db"));
             Statement stmt = c.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM pragma_index_list('mcbackpacks') "
                     + "WHERE name = 'idx_mcbackpacks_account'")) {
            assertTrue(rs.next());
            assertEquals(1, rs.getInt(1));
        }
    }

    @Test
    void createdBackpacksAreListedByTheirAccount() {
        MCBackpackSQLite db = new MCBackpackSQLite(folder.toString());
        try {
            Account owner = new Account("clan", UUID.randomUUID().toString());
            Account other = Account.player(UUID.randomUUID());
            String a = UUID.randomUUID().toString();
            String b = UUID.randomUUID().toString();
            db.create(a, "tex", 9, owner).join();
            db.create(b, "tex", 27, owner).join();
            db.create(UUID.randomUUID().toString(), "tex", 27, other).join();

            List<BackpackData> listed = db.listByAccount(owner, 10).join();
            assertEquals(2, listed.size());
            assertTrue(listed.stream().allMatch(d -> d.getOwner().orElseThrow().equals(owner)));
            assertEquals(1, db.listByAccount(owner, 1).join().size());
            assertTrue(db.listByAccount(Account.player(UUID.randomUUID()), 10).join().isEmpty());
        } finally {
            db.close();
        }
    }
}
