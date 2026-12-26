package io.github.mcvalac.mcbackpack.bukkit.session;

import io.github.mcengine.mclibs.bukkit.item.StoredItems;
import io.github.mcengine.mclibs.bukkit.scheduler.PlatformScheduler;
import io.github.mcengine.mclibs.common.settings.LocalStore;
import io.github.mcvalac.mcbackpack.api.db.IMCBackpackDB;
import io.github.mcvalac.mcbackpack.api.model.BackpackData;
import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Every path on which the items of a backpack could be lost or copied. */
class BackpackSessionsTest {

    private static final String ID = "6f1c0d3e-2a4b-4c5d-8e9f-001122334455";
    private static final String NINE = StoredItems.encode(new ItemStack[9]);
    private static final CompletableFuture<Boolean> DOWN =
            CompletableFuture.failedFuture(new IllegalStateException("down"));
    private static final CompletableFuture<Boolean> YES = CompletableFuture.completedFuture(true);
    private static final CompletableFuture<Boolean> NO = CompletableFuture.completedFuture(false);

    private final MemoryStore local = new MemoryStore();
    private final IMCBackpackDB db = mock(IMCBackpackDB.class);
    private final PlatformScheduler scheduler = mock(PlatformScheduler.class);
    private final Player player = mock(Player.class);
    private BackpackSessions sessions;

    @BeforeEach
    void start() {
        when(db.renew(any(), any())).thenReturn(YES);
        when(db.unlock(any(), any())).thenReturn(CompletableFuture.completedFuture(null));
        doAnswer(call -> {
            call.<Runnable>getArgument(1).run();
            return null;
        }).when(scheduler).runForEntity(any(), any());
        sessions = newRun();
    }

    private BackpackSessions newRun() {
        Logger logger = Logger.getLogger("BackpackSessionsTest");
        return new BackpackSessions(db, scheduler, new UnsavedBackpacks(new LocalStore(local, "MCBackpack"), logger), logger);
    }

    /** Nine slots without items: a real item needs a server. */
    private Inventory opened(String uuid) {
        assertTrue(sessions.reserve(uuid));
        Inventory inventory = mock(Inventory.class);
        when(inventory.getContents()).thenReturn(new ItemStack[9]);
        sessions.show(uuid, inventory, player);
        return inventory;
    }

    private void storedNow(String contents) {
        when(db.open(ID)).thenReturn(CompletableFuture.completedFuture(new BackpackData(ID, "", null, 9, contents)));
    }

    private List<String> kept() {
        return List.copyOf(local.texts.keySet());
    }

    @Test
    void aBackpackOpensAgainOnlyOnceItIsStored() {
        CompletableFuture<Boolean> saving = new CompletableFuture<>();
        when(db.save(eq(ID), any(), any())).thenReturn(saving);
        Inventory inventory = opened(ID);
        assertFalse(sessions.reserve(ID), "a second viewer");

        CompletableFuture<Boolean> stored = sessions.close(ID, inventory, player);
        sessions.close(ID, inventory, player).join();
        sessions.refresh();
        assertFalse(sessions.reserve(ID), "still being stored");

        saving.complete(true);
        assertTrue(stored.join());
        verify(db, times(1)).save(eq(ID), eq(NINE), any());
        assertTrue(sessions.reserve(ID));
    }

    @Test
    void contentsThatCouldNotBeStoredKeepTheBackpackClosedAndAreTriedAgain() {
        when(db.save(eq(ID), any(), any())).thenReturn(DOWN);
        assertFalse(sessions.close(ID, opened(ID), player).join());
        assertFalse(sessions.reserve(ID));
        assertEquals(List.of("backpack-" + ID), kept(), "a crash loses nothing");

        sessions.refresh();
        assertFalse(sessions.reserve(ID));

        when(db.save(eq(ID), any(), any())).thenReturn(YES);
        sessions.refresh();
        assertEquals(List.of(), kept());
        assertTrue(sessions.reserve(ID));
    }

    @Test
    void aSaveWhoseAnswerWasLostIsNoConflict() {
        when(db.save(eq(ID), any(), any())).thenReturn(NO);
        storedNow(NINE);
        assertTrue(sessions.close(ID, opened(ID), player).join());
        assertEquals(List.of(), kept());
    }

    @Test
    void contentsAnotherServerReplacedAreNeverWritten() {
        when(db.save(eq(ID), any(), any())).thenReturn(NO);
        storedNow("newer");
        assertFalse(sessions.close(ID, opened(ID), player).join());
        assertEquals(1, kept().size());
        assertTrue(kept().getFirst().startsWith("replaced-" + ID));
        assertTrue(sessions.reserve(ID));
        assertTrue(newRun().reserve(ID), "replaced contents are not stored later");
    }

    @Test
    void locksAreRenewedAndALostOneClosesTheBackpack() {
        opened(ID);
        sessions.refresh();
        verify(player, never()).closeInventory();
        when(db.renew(eq(ID), any())).thenReturn(NO);
        sessions.refresh();
        verify(player).closeInventory();
    }

    @Test
    void aReleaseGivesTheLockBackFirst() {
        CompletableFuture<Void> unlocking = new CompletableFuture<>();
        when(db.unlock(eq(ID), any())).thenReturn(unlocking);
        assertTrue(sessions.reserve(ID));
        sessions.release(ID);
        assertFalse(sessions.reserve(ID));
        unlocking.complete(null);
        assertTrue(sessions.reserve(ID));
    }

    @Test
    void aStoppingServerClosesAndStoresOpenBackpacks() {
        when(db.save(eq(ID), any(), any())).thenReturn(YES);
        Inventory inventory = opened(ID);
        HumanEntity elsewhere = mock(HumanEntity.class);
        when(inventory.getViewers()).thenReturn(List.of(player, elsewhere));
        when(scheduler.owns(player)).thenReturn(true);
        assertTrue(sessions.reserve("loading"));

        sessions.shutdown(Duration.ofSeconds(5));

        verify(player).closeInventory();
        verify(elsewhere, never()).closeInventory();
        verify(db).save(eq(ID), eq(NINE), any());
        verify(db).unlock(eq("loading"), any());
        assertEquals(List.of(), kept());
    }

    @Test
    void theNextStartStoresWhatAStoppingServerCouldNot() {
        when(db.save(eq(ID), any(), any())).thenReturn(DOWN);
        when(db.save(eq("../open"), any(), any())).thenReturn(new CompletableFuture<>());
        sessions.close(ID, opened(ID), player).join();
        opened("../open");
        sessions.shutdown(Duration.ofMillis(50));
        assertEquals(2, kept().size());

        sessions = newRun();
        assertFalse(sessions.reserve(ID), "closed until its contents are stored");
        clearInvocations(db);
        when(db.save(any(), any(), any())).thenReturn(YES);
        sessions.refresh();
        verify(db).save(eq(ID), eq(NINE), any());
        verify(db).save(eq("../open"), eq(NINE), any());
        assertEquals(List.of(), kept());
        assertTrue(sessions.reserve(ID));
    }

    @Test
    void withoutTheLocalDatabaseTheContentsStayInMemoryAndAreTriedAgain() {
        local.down = true;
        when(db.save(eq(ID), any(), any())).thenReturn(DOWN);
        assertFalse(sessions.close(ID, opened(ID), player).join());
        assertFalse(sessions.reserve(ID));

        when(db.save(eq(ID), any(), any())).thenReturn(YES);
        sessions.refresh();
        assertTrue(sessions.reserve(ID));
    }
}
