package io.github.mcvalac.mcbackpack.common.db.sqlite;

import io.github.mcvalac.mcbackpack.api.db.BackpackLockedException;
import io.github.mcvalac.mcbackpack.api.model.BackpackData;
import io.github.mcvalac.mcbackpack.common.MCBackpackProvider;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletionException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A backpack's whole life on SQLite, and the stored layout servers already have. */
class SQLiteBackpackTest {

    private final String uuid = UUID.randomUUID().toString();

    @TempDir
    Path folder;

    private MCBackpackSQLite db;

    @BeforeEach
    void open() {
        db = new MCBackpackSQLite(folder.toString());
    }

    @AfterEach
    void close() {
        db.close();
    }

    @Test
    void aCreatedBackpackIsReadBack() {
        assertNull(db.open(uuid).join());

        db.create(uuid, "tex", 54).join();
        BackpackData data = db.open(uuid).join();

        assertEquals(uuid, data.getUuid());
        assertEquals("tex", data.getTexture());
        assertEquals(54, data.getSize());
        assertNull(data.getContent());
        assertFalse(data.isLocked());
        assertTrue(data.getOwner().isEmpty());
    }

    @Test
    void creatingTwiceKeepsTheFirst() {
        db.create(uuid, "tex", 54).join();
        db.create(uuid, "other", 9).join();
        assertEquals(54, db.open(uuid).join().getSize());
    }

    @Test
    void contentAndTextureAreReplaced() {
        db.create(uuid, "tex", 27).join();
        save("first");
        save("second");
        db.setTexture(uuid, "new").join();

        BackpackData data = db.open(uuid).join();
        assertEquals("second", data.getContent());
        assertEquals("new", data.getTexture());
    }

    private void save(String contents) {
        db.lock(uuid, "a").join();
        assertTrue(db.save(uuid, contents, "a").join());
    }

    private void sql(String statement) throws Exception {
        try (Connection c = DriverManager.getConnection("jdbc:sqlite:" + folder.resolve("mcbackpack.db"));
             Statement stmt = c.createStatement()) {
            stmt.execute(statement);
        }
    }

    @Test
    void onlyTheHolderOfTheLockWrites() throws Exception {
        assertNull(db.lock(uuid, "a").join(), "no such backpack");
        db.create(uuid, "tex", 27).join();

        assertEquals(uuid, db.lock(uuid, "a").join().getUuid());
        assertEquals(uuid, db.lock(uuid, "a").join().getUuid(), "its own lock");
        assertInstanceOf(BackpackLockedException.class,
                assertThrows(CompletionException.class, () -> db.lock(uuid, "b").join()).getCause());
        assertFalse(db.save(uuid, "stolen", "b").join());
        assertFalse(db.renew(uuid, "b").join());
        db.unlock(uuid, "b").join();
        assertTrue(db.renew(uuid, "a").join());
        assertTrue(db.save(uuid, "mine", "a").join());

        assertFalse(db.save(uuid, "late", "a").join(), "the save gave the lock back");
        assertFalse(db.renew(uuid, "a").join(), "a renewal takes no lock");
        assertEquals("mine", db.lock(uuid, "b").join().getContent());

        sql("UPDATE mcbackpacks SET lock_time = lock_time - 121");
        assertEquals("mine", db.lock(uuid, "a").join().getContent(), "a stale lock is taken over");
        assertFalse(db.save(uuid, "old", "b").join());
        db.unlock(uuid, "a").join();
        assertEquals(uuid, db.lock(uuid, "b").join().getUuid());
    }

    @Test
    void aBackpackInUseOrNotAllowedIsNotDeleted() {
        db.create(uuid, "tex", 27).join();
        save("items");
        MCBackpackProvider provider = new MCBackpackProvider(db);
        assertFalse(provider.delete(uuid, data -> data.getContent() == null).join());
        db.lock(uuid, "a").join();
        assertThrows(CompletionException.class, () -> provider.delete(uuid, data -> true).join(), "in use");
        db.unlock(uuid, "a").join();

        assertTrue(provider.delete(uuid, data -> data.getContent().equals("items")).join());
        assertNull(db.open(uuid).join());
        assertThrows(CompletionException.class, () -> provider.delete(uuid, data -> true).join(), "no such backpack");
    }

    @Test
    void anEditHappensUnderTheLock() {
        db.create(uuid, "tex", 27).join();
        MCBackpackProvider provider = new MCBackpackProvider(db);
        provider.edit(uuid, stored -> {
            assertNull(stored);
            assertThrows(CompletionException.class, () -> provider.edit(uuid, again -> "b").join(), "in use");
            return "a";
        }).join();
        assertEquals("a", db.open(uuid).join().getContent());

        assertThrows(CompletionException.class, () -> provider.edit(uuid, stored -> {
            throw new IllegalStateException("no");
        }).join());
        provider.edit(uuid, stored -> stored + "b").join();
        assertEquals("ab", db.open(uuid).join().getContent());
        assertThrows(CompletionException.class, () -> provider.edit("unknown", stored -> "a").join());
    }

    @Test
    void aPasswordIsSetCheckedChangedAndDeleted() {
        assertFalse(db.checkPwd(uuid, "a").join(), "no such backpack");
        assertFalse(db.deletePwd(uuid, "a").join(), "no such backpack");

        db.create(uuid, "tex", 27).join();
        assertTrue(db.checkPwd(uuid, "anything").join(), "no password yet");

        db.setPwd(uuid, "secret").join();
        assertTrue(db.open(uuid).join().isLocked());
        assertTrue(db.checkPwd(uuid, "secret").join());
        assertFalse(db.checkPwd(uuid, "Secret").join());

        db.changePwd(uuid, "other").join();
        assertFalse(db.checkPwd(uuid, "secret").join());
        assertFalse(db.deletePwd(uuid, "secret").join());
        assertTrue(db.deletePwd(uuid, "other").join());
        assertFalse(db.open(uuid).join().isLocked());

        db.setPwd(uuid, "secret").join();
        assertTrue(db.deletePwd(uuid, null).join(), "null forces the removal");
        assertFalse(db.open(uuid).join().isLocked());
    }

    @Test
    void aChangeThatWasNotStoredFails() {
        assertThrows(CompletionException.class, () -> db.setPwd(uuid, "secret").join(), "no such backpack");
        assertThrows(CompletionException.class, () -> db.setTexture(uuid, "tex").join(), "no such backpack");

        db.close();
        assertThrows(CompletionException.class, () -> db.create(uuid, "tex", 27).join(), "no connection");
        assertThrows(CompletionException.class, () -> db.lock(uuid, "a").join(), "no connection");
        assertThrows(CompletionException.class, () -> db.save(uuid, "abc", "a").join(), "no connection");
        assertNull(db.open(uuid).join());
    }

    @Test
    void aDatabaseWhoseTablesDoNotFitDoesNotStart() throws Exception {
        try (Connection c = DriverManager.getConnection("jdbc:sqlite:" + folder.resolve("other.db"));
             Statement stmt = c.createStatement()) {
            stmt.execute("CREATE TABLE mcbackpacks (backpack_uuid TEXT)");
        }
        assertThrows(IllegalStateException.class, () -> new MCBackpackSQLite(folder.toString(), "other.db"));
    }

    @Test
    void theStoredLayoutNeverChanges() throws Exception {
        List<String> layout = new ArrayList<>();
        try (Connection c = DriverManager.getConnection("jdbc:sqlite:" + folder.resolve("mcbackpack.db"));
             Statement stmt = c.createStatement();
             ResultSet rs = stmt.executeQuery(
                     "SELECT sql FROM sqlite_master WHERE tbl_name = 'mcbackpacks' AND sql IS NOT NULL ORDER BY type")) {
            while (rs.next()) {
                layout.add(rs.getString(1));
            }
        }
        assertEquals(List.of(
                "CREATE INDEX idx_mcbackpacks_account ON mcbackpacks (account_type, account_uuid)",
                "CREATE TABLE mcbackpacks (backpack_uuid CHAR(36) NOT NULL PRIMARY KEY,texture_value TEXT NOT NULL,"
                        + "pwd_hash VARCHAR(255) DEFAULT NULL,size INT DEFAULT 27,content LONGTEXT,"
                        + "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, "
                        + "lock_holder VARCHAR(36) DEFAULT NULL, lock_time BIGINT DEFAULT NULL, "
                        + "account_type TEXT DEFAULT NULL, account_uuid TEXT DEFAULT NULL, "
                        + "FOREIGN KEY (account_type, account_uuid) REFERENCES accounts (account_type, account_uuid))",
                "CREATE TRIGGER mcbackpacks_update_ts AFTER UPDATE ON mcbackpacks BEGIN   UPDATE mcbackpacks SET "
                        + "updated_at = CURRENT_TIMESTAMP WHERE backpack_uuid = NEW.backpack_uuid; END"), layout);
    }
}
