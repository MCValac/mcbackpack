package io.github.mcvalac.mcbackpack.common.db.sql;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Pins the SHA-256 of every shared {@code accounts} statement. MCMultiverse, MCRealm and
 * every other plugin that shares the table carry the same statement, so a change here
 * alone fails the build. Change the shared table in every plugin in the same round.
 */
class SharedAccountsTest {

    @ParameterizedTest
    @CsvSource({
            "SQLITE,     2ec386587f97449964726254eb6a87ab6600b5902960e07571fe85110fff7c1c",
            "MYSQL,      53f036befa991a4aad1f89bfb4f6d1d83cdcbea2f912d5de22b3a0f56d244f8b",
            "POSTGRESQL, 6c83151993d0e21479d525ac8e418994c03f143dc4cbad949a29fabc8a375939",
    })
    void sharedStatementMatchesTheOtherPlugins(SharedAccounts.Dialect dialect, String expected)
            throws NoSuchAlgorithmException {
        byte[] bytes = SharedAccounts.bytes(dialect);
        String actual = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        assertEquals(expected, actual, dialect.resource() + " drifted from the shared accounts statement");
    }

    @Test
    void ownerColumnsUseTheSharedTypes() {
        assertEquals("account_type TEXT DEFAULT NULL, account_uuid TEXT DEFAULT NULL",
                SharedAccounts.Dialect.SQLITE.ownerColumns());
        assertEquals("account_type VARCHAR(50) DEFAULT NULL, account_uuid VARCHAR(36) DEFAULT NULL",
                SharedAccounts.Dialect.MYSQL.ownerColumns());
        assertEquals("account_type VARCHAR(50) DEFAULT NULL, account_uuid UUID DEFAULT NULL",
                SharedAccounts.Dialect.POSTGRESQL.ownerColumns());
    }
}
