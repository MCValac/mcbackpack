package io.github.mcvalac.mcbackpack.common.db.sqlite;

import io.github.mcvalac.mcbackpack.api.model.Account;
import io.github.mcvalac.mcbackpack.api.model.BackpackData;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SQLiteSharedAccountsTest {

    @TempDir
    Path folder;

    private Connection connect() throws SQLException {
        return DriverManager.getConnection("jdbc:sqlite:" + folder.resolve("mcbackpack.db"));
    }

    private int accountRows(Account account) throws SQLException {
        try (Connection c = connect();
             PreparedStatement ps = c.prepareStatement(
                     "SELECT COUNT(*) FROM accounts WHERE account_type = ? AND account_uuid = ?")) {
            ps.setString(1, account.type());
            ps.setString(2, account.uuid());
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    @Test
    void createdBackpacksAreListedByTheirAccount() {
        MCBackpackSQLite db = new MCBackpackSQLite(folder.toString());
        try {
            Account owner = new Account("clan", UUID.randomUUID().toString());
            Account other = Account.player(UUID.randomUUID());
            db.create(UUID.randomUUID().toString(), "tex", 9, owner).join();
            db.create(UUID.randomUUID().toString(), "tex", 27, owner).join();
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

    @Test
    void ownersAreRegisteredOnceInTheSharedTable() throws Exception {
        Account owner = Account.player(UUID.randomUUID());
        MCBackpackSQLite db = new MCBackpackSQLite(folder.toString());
        try {
            db.create(UUID.randomUUID().toString(), "tex", 9, owner).join();
            db.create(UUID.randomUUID().toString(), "tex", 9, owner).join();
        } finally {
            db.close();
        }
        assertEquals(1, accountRows(owner));
    }

    @Test
    void claimingRegistersTheOwnerOnce() throws Exception {
        String unowned = UUID.randomUUID().toString();
        Account first = Account.player(UUID.randomUUID());
        Account second = new Account("clan", UUID.randomUUID().toString());
        MCBackpackSQLite db = new MCBackpackSQLite(folder.toString());
        try {
            db.create(unowned, "tex", 54).join();
            assertTrue(db.open(unowned).join().getOwner().isEmpty());

            assertTrue(db.claim(unowned, first).join());
            assertFalse(db.claim(unowned, second).join());
            assertEquals(first, db.open(unowned).join().getOwner().orElseThrow());
        } finally {
            db.close();
        }
        assertEquals(1, accountRows(first));
    }

    @Test
    void backpacksCannotReferenceAnUnregisteredAccount() throws Exception {
        new MCBackpackSQLite(folder.toString()).close();
        String insert = "INSERT INTO mcbackpacks (backpack_uuid, texture_value, account_type, account_uuid) "
                + "VALUES ('" + UUID.randomUUID() + "', 'tex', 'player', '" + UUID.randomUUID() + "')";
        try (Connection c = connect(); Statement stmt = c.createStatement()) {
            stmt.execute("PRAGMA foreign_keys = ON");
            assertThrows(SQLException.class, () -> stmt.executeUpdate(insert));
        }
    }
}
