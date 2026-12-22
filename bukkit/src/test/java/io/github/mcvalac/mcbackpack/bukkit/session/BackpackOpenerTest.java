package io.github.mcvalac.mcbackpack.bukkit.session;

import io.github.mcengine.mclibs.api.account.Account;
import io.github.mcengine.mclibs.bukkit.scheduler.PlatformScheduler;
import io.github.mcvalac.mcbackpack.api.db.IMCBackpackDB;
import io.github.mcvalac.mcbackpack.api.model.BackpackData;
import io.github.mcvalac.mcbackpack.bukkit.manager.PasswordInputManager;
import io.github.mcvalac.mcbackpack.bukkit.util.InventorySerialization;
import io.github.mcvalac.mcbackpack.common.MCBackpackProvider;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryView;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class BackpackOpenerTest {

    private static final String ID = "6f1c0d3e-2a4b-4c5d-8e9f-001122334455";

    private final IMCBackpackDB db = mock(IMCBackpackDB.class);
    private final MCBackpackProvider provider = new MCBackpackProvider(db);
    private final Logger logger = Logger.getLogger("BackpackOpenerTest");
    private final BackpackSessions sessions = new BackpackSessions(provider, logger);
    private final PasswordInputManager passwords = new PasswordInputManager();
    private final PlatformScheduler scheduler = mock(PlatformScheduler.class);
    private final BackpackOpener opener = new BackpackOpener(provider, sessions, passwords, scheduler, logger);
    private final Inventory inventory = mock(Inventory.class);
    private final Player player = mock(Player.class);
    private final UUID playerUuid = UUID.randomUUID();

    @BeforeEach
    void playerIsOnline() {
        when(player.getUniqueId()).thenReturn(playerUuid);
        doAnswer(call -> {
            call.<Runnable>getArgument(1).run();
            return null;
        }).when(scheduler).runForEntity(any(), any(), any());
    }

    private void stored(String hash, ItemStack[] items) throws Exception {
        when(db.open(ID)).thenReturn(CompletableFuture.completedFuture(new BackpackData(ID, "tex", hash, 27,
                InventorySerialization.toBase64(items), Account.player(playerUuid))));
    }

    private void open(boolean unlocked) {
        try (MockedStatic<Bukkit> bukkit = mockStatic(Bukkit.class)) {
            bukkit.when(() -> Bukkit.createInventory(any(), anyInt(), anyString())).thenReturn(inventory);
            opener.open(player, ID, unlocked);
        }
    }

    @Test
    void anOpenBackpackStaysReserved() throws Exception {
        stored(null, new ItemStack[27]);
        when(player.openInventory(inventory)).thenReturn(mock(InventoryView.class));
        open(false);
        verify(inventory).setContents(new ItemStack[27]);
        assertFalse(sessions.reserve(ID));
    }

    @Test
    void aBackpackThatStaysClosedIsReleased() throws Exception {
        when(db.open(ID)).thenReturn(CompletableFuture.completedFuture(null));
        open(false);
        assertTrue(sessions.reserve(ID), "nothing loaded");
        sessions.release(ID);

        stored(null, new ItemStack[27]);
        open(false);
        assertTrue(sessions.reserve(ID), "another plugin cancelled it");
        sessions.release(ID);

        doAnswer(call -> {
            call.<Runnable>getArgument(2).run();
            return null;
        }).when(scheduler).runForEntity(any(), any(), any());
        open(false);
        assertTrue(sessions.reserve(ID), "the player left");
    }

    @Test
    void theRightPasswordShowsTheContentsAsTheyAreNow() throws Exception {
        stored("hash", new ItemStack[27]);
        open(false);
        assertEquals(ID, passwords.getPending(playerUuid));
        verify(player, never()).openInventory(inventory);

        stored("hash", new ItemStack[9]);
        open(true);
        verify(inventory).setContents(new ItemStack[9]);
    }

    @Test
    void keptContentsWinOverStoredOnes() throws Exception {
        when(db.save(any(), any())).thenReturn(CompletableFuture.failedFuture(new IllegalStateException("down")));
        ItemStack[] kept = new ItemStack[18];
        Inventory closed = mock(Inventory.class);
        when(closed.getContents()).thenReturn(kept);
        sessions.show(ID, closed);
        sessions.close(ID, closed).join();

        stored(null, new ItemStack[27]);
        open(false);
        verify(inventory).setContents(kept);
    }
}
