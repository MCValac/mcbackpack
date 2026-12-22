package io.github.mcvalac.mcbackpack.bukkit.session;

import io.github.mcvalac.mcbackpack.api.db.IMCBackpackDB;
import io.github.mcvalac.mcbackpack.bukkit.util.InventorySerialization;
import io.github.mcvalac.mcbackpack.common.MCBackpackProvider;
import org.bukkit.entity.HumanEntity;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Every path on which the items of a backpack could be lost or copied. */
class BackpackSessionsTest {

    private static final String ID = "6f1c0d3e-2a4b-4c5d-8e9f-001122334455";
    private static final CompletableFuture<Void> DOWN = CompletableFuture.failedFuture(new IllegalStateException("down"));

    @TempDir
    Path folder;

    private final IMCBackpackDB db = mock(IMCBackpackDB.class);
    private final BackpackSessions sessions =
            new BackpackSessions(new MCBackpackProvider(db), Logger.getLogger("BackpackSessionsTest"));

    /** Slots without items: a real item needs a server. The length tells contents apart. */
    private static Inventory inventory(int slots) {
        Inventory inventory = mock(Inventory.class);
        when(inventory.getContents()).thenReturn(new ItemStack[slots]);
        return inventory;
    }

    private Inventory opened(int slots) {
        assertTrue(sessions.reserve(ID));
        Inventory inventory = inventory(slots);
        sessions.show(ID, inventory);
        return inventory;
    }

    @Test
    void aBackpackOpensAgainOnlyOnceItIsStored() {
        CompletableFuture<Void> saving = new CompletableFuture<>();
        when(db.save(eq(ID), any())).thenReturn(saving);
        Inventory inventory = opened(9);
        assertFalse(sessions.reserve(ID), "a second viewer");

        CompletableFuture<Boolean> stored = sessions.close(ID, inventory);
        assertFalse(sessions.reserve(ID), "still being stored");

        saving.complete(null);
        assertTrue(stored.join());
        assertTrue(sessions.reserve(ID));
        assertNull(sessions.unsaved(ID));
    }

    @Test
    void contentsThatCouldNotBeStoredAreKeptUntilTheyAre() {
        when(db.save(eq(ID), any())).thenReturn(DOWN);
        Inventory inventory = opened(18);

        assertFalse(sessions.close(ID, inventory).join());
        assertSame(inventory.getContents(), sessions.unsaved(ID));

        when(db.save(eq(ID), any())).thenReturn(CompletableFuture.completedFuture(null));
        assertTrue(sessions.close(ID, opened(18)).join());
        assertNull(sessions.unsaved(ID));
    }

    @Test
    void anInventoryIsStoredOnce() {
        when(db.save(eq(ID), any())).thenReturn(CompletableFuture.completedFuture(null));
        Inventory inventory = opened(9);
        sessions.close(ID, inventory).join();
        sessions.close(ID, inventory).join();
        verify(db, times(1)).save(eq(ID), any());
    }

    @Test
    void aStoppingServerClosesAndStoresOpenBackpacks() throws Exception {
        when(db.save(eq(ID), any())).thenReturn(CompletableFuture.completedFuture(null));
        Inventory inventory = opened(9);
        HumanEntity here = mock(HumanEntity.class);
        HumanEntity elsewhere = mock(HumanEntity.class);
        when(inventory.getViewers()).thenReturn(List.of(here, elsewhere));

        sessions.shutdown(viewer -> viewer == here, folder, Duration.ofSeconds(5));

        verify(here).closeInventory();
        verify(elsewhere, never()).closeInventory();
        verify(db).save(ID, InventorySerialization.toBase64(new ItemStack[9]));
        try (var files = Files.list(folder)) {
            assertEquals(0, files.count());
        }
    }

    @Test
    void whatAStoppingServerCannotStoreGoesToAFile() throws Exception {
        when(db.save(eq(ID), any())).thenReturn(DOWN);
        sessions.close(ID, opened(9)).join();
        when(db.save(eq("../open"), any())).thenReturn(new CompletableFuture<>());
        sessions.show("../open", inventory(27));

        sessions.shutdown(viewer -> true, folder, Duration.ofMillis(50));

        assertEquals(9, InventorySerialization.fromBase64(Files.readString(folder.resolve(ID + ".txt"))).length);
        assertEquals(27, InventorySerialization.fromBase64(Files.readString(folder.resolve("___open.txt"))).length);
    }
}
