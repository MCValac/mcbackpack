package io.github.mcvalac.mcbackpack.bukkit.listener.util;

import io.github.mcengine.mclibs.bukkit.scheduler.PlatformScheduler;
import io.github.mcvalac.mcbackpack.api.db.IMCBackpackDB;
import io.github.mcvalac.mcbackpack.bukkit.item.BackpackKeys;
import io.github.mcvalac.mcbackpack.common.MCBackpackProvider;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class LHandleCreateBackpackTest {

    private final NamespacedKey uuid = new NamespacedKey("mcbackpack", "backpack_uuid");
    private final NamespacedKey size = new NamespacedKey("mcbackpack", "backpack_size");
    private final NamespacedKey texture = new NamespacedKey("mcbackpack", "backpack_texture");
    private final BackpackKeys keys = new BackpackKeys(uuid, size, texture, null, null, null);

    private final IMCBackpackDB db = mock(IMCBackpackDB.class);
    private final PlatformScheduler scheduler = mock(PlatformScheduler.class);
    private final PersistentDataContainer data = mock(PersistentDataContainer.class);
    private final ItemStack item = mock(ItemStack.class);
    private final PlayerInventory inventory = mock(PlayerInventory.class);
    private final Player player = mock(Player.class);
    private final PlayerInteractEvent event = mock(PlayerInteractEvent.class);

    @BeforeEach
    void aPlayerUsesACreationItem() {
        when(data.get(eq(size), any())).thenReturn(27);
        ItemMeta meta = mock(ItemMeta.class);
        when(meta.getPersistentDataContainer()).thenReturn(data);
        when(item.getType()).thenReturn(Material.PLAYER_HEAD);
        when(item.getItemMeta()).thenReturn(meta);
        when(item.getAmount()).thenReturn(1);
        when(item.clone()).thenReturn(item);
        when(inventory.getItem(EquipmentSlot.HAND)).thenReturn(item);
        when(player.getInventory()).thenReturn(inventory);
        when(player.getUniqueId()).thenReturn(UUID.randomUUID());
        when(event.getAction()).thenReturn(Action.RIGHT_CLICK_AIR);
        when(event.getItem()).thenReturn(item);
        when(event.getHand()).thenReturn(EquipmentSlot.HAND);
        when(event.getPlayer()).thenReturn(player);
    }

    private void use() {
        new LHandleCreateBackpack(new MCBackpackProvider(db), keys, scheduler).onInteract(event);
    }

    @Test
    void aBackpackThatWasNotStoredUsesNothingUp() {
        when(db.create(any(), any(), anyInt(), any()))
                .thenReturn(CompletableFuture.failedFuture(new IllegalStateException("down")));
        use();
        verify(player).sendMessage(contains("Could not create the backpack"));
        verify(scheduler, never()).runForEntity(any(), any());
        verify(inventory, never()).setItem(any(EquipmentSlot.class), any());
        verify(item, never()).setAmount(anyInt());
    }

    @Test
    void aFinishedBackpackNeverGetsANewIdentifier() {
        when(db.create(any(), any(), anyInt(), any())).thenReturn(CompletableFuture.completedFuture(null));
        doAnswer(call -> {
            // The first of two quick clicks finished in the meantime.
            when(data.get(eq(uuid), any())).thenReturn("first");
            call.<Runnable>getArgument(1).run();
            return null;
        }).when(scheduler).runForEntity(any(), any());
        use();
        verify(inventory, never()).setItem(any(EquipmentSlot.class), any());
    }
}
