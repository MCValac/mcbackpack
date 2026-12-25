package io.github.mcvalac.mcbackpack.bukkit.password;

import io.github.mcengine.mclibs.bukkit.scheduler.PlatformScheduler;
import io.github.mcvalac.mcbackpack.api.db.IMCBackpackDB;
import io.github.mcvalac.mcbackpack.bukkit.item.BackpackKeys;
import io.github.mcvalac.mcbackpack.bukkit.item.HeldItems;
import io.github.mcvalac.mcbackpack.common.MCBackpackProvider;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PasswordDialogTest {

    private final IMCBackpackDB db = mock(IMCBackpackDB.class);
    private final PasswordPrompts prompts = new PasswordPrompts();
    private final PlatformScheduler scheduler = mock(PlatformScheduler.class);
    private final BackpackKeys keys = HeldItems.KEYS;
    private final PasswordDialog dialog = new PasswordDialog(new MCBackpackProvider(db), prompts,
            new PasswordGuesses(), keys, scheduler);
    private final Player player = mock(Player.class);
    private final UUID id = UUID.randomUUID();
    private final List<String> right = new ArrayList<>();

    @BeforeEach
    void playerHoldsTheBackpack() {
        when(player.getUniqueId()).thenReturn(id);
        HeldItems.hold(player, "a");
        doAnswer(call -> {
            call.<Runnable>getArgument(1).run();
            return null;
        }).when(scheduler).runForEntity(any(), any());
        when(db.checkPwd(any(), any())).thenReturn(CompletableFuture.completedFuture(false));
    }

    private void type(String text) {
        prompts.get(id).typed().accept(text);
    }

    @Test
    void aWrongPasswordIsAskedAgainUntilTheLimit() {
        dialog.askCurrent(player, "a", right::add);
        for (int i = 0; i < 6; i++) {
            assertTrue(prompts.isWaiting(id));
            type("guess");
        }
        assertFalse(prompts.isWaiting(id));
        verify(db, times(5)).checkPwd("a", "guess");
        assertEquals(List.of(), right);
    }

    @Test
    void theRightPasswordIsHandedOn() {
        when(db.checkPwd("a", "secret")).thenReturn(CompletableFuture.completedFuture(true));
        dialog.askCurrent(player, "a", right::add);
        type("secret");
        assertEquals(List.of("secret"), right);
        assertFalse(prompts.isWaiting(id));
    }

    /** Somebody who sold the backpack may still have a prompt open. */
    @Test
    void aPlayerWithoutTheBackpackGetsNothing() {
        dialog.askCurrent(player, "a", right::add);
        HeldItems.hold(player, "b");
        type("secret");
        verify(db, never()).checkPwd(any(), any());
        assertFalse(prompts.isWaiting(id));
    }
}
