package io.github.mcvalac.mcbackpack.common.account;

import io.github.mcvalac.mcbackpack.api.model.Account;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlayerAccountsTest {

    @Test
    void playersAreTheirOwnAccounts() {
        UUID player = UUID.randomUUID();
        assertEquals(Account.player(player), PlayerAccounts.players().of(player).join());
        assertEquals(Account.PLAYER, PlayerAccounts.players().type());
    }

    @Test
    void accountTypesAreChecked() {
        assertTrue(Account.isValidType("clan_2"));
        assertFalse(Account.isValidType("Player"));
        assertFalse(Account.isValidType("2fa"));
        assertFalse(Account.isValidType("a".repeat(51)));
        assertThrows(IllegalArgumentException.class, () -> new Account("bad-type", "x"));
        assertNull(Account.ofNullable(null, "x"));
        assertNull(Account.ofNullable("player", null));
        assertEquals(new Account("player", "x"), Account.ofNullable("player", "x"));
    }
}
