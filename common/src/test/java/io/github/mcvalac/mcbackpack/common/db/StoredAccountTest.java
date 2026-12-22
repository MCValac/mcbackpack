package io.github.mcvalac.mcbackpack.common.db;

import io.github.mcengine.mclibs.api.account.Account;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class StoredAccountTest {

    @Test
    void aMissingOrMalformedOwnerIsNoOwner() {
        UUID player = UUID.randomUUID();
        assertEquals(Account.player(player), StoredAccount.read("player", player.toString()));
        assertNull(StoredAccount.read(null, player.toString()));
        assertNull(StoredAccount.read("player", null));
        assertNull(StoredAccount.read("Bad-Type", player.toString()));
        assertNull(StoredAccount.read("player", "not a uuid"));
    }
}
