package io.github.mcvalac.mcbackpack.bukkit.listener.util;

import io.github.mcvalac.mcbackpack.bukkit.item.BackpackKeys;
import io.github.mcvalac.mcbackpack.bukkit.session.BackpackHolder;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.HumanEntity;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryView;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.BundleMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class HandleInventoryRestrictTest {

    private final NamespacedKey size = new NamespacedKey("mcbackpack", "backpack_size");
    private final BackpackKeys keys = new BackpackKeys(null, size, null, null, null, null);

    @Test
    void theOffhandKeyCannotPutABackpackInABackpack() {
        PersistentDataContainer data = mock(PersistentDataContainer.class);
        when(data.get(eq(size), any())).thenReturn(27);
        ItemMeta meta = mock(ItemMeta.class);
        when(meta.getPersistentDataContainer()).thenReturn(data);
        ItemStack backpack = mock(ItemStack.class);
        when(backpack.getType()).thenReturn(Material.PLAYER_HEAD);
        when(backpack.getItemMeta()).thenReturn(meta);

        Inventory top = mock(Inventory.class);
        when(top.getHolder()).thenReturn(mock(BackpackHolder.class));
        InventoryView view = mock(InventoryView.class);
        when(view.getTopInventory()).thenReturn(top);
        PlayerInventory own = mock(PlayerInventory.class);
        when(own.getItemInOffHand()).thenReturn(backpack);
        HumanEntity player = mock(HumanEntity.class);
        when(player.getInventory()).thenReturn(own);

        InventoryClickEvent event = mock(InventoryClickEvent.class);
        when(event.getView()).thenReturn(view);
        when(event.getClickedInventory()).thenReturn(top);
        when(event.getClick()).thenReturn(ClickType.SWAP_OFFHAND);
        when(event.getWhoClicked()).thenReturn(player);

        new HandleInventoryRestrict(keys).onClick(event);

        verify(event).setCancelled(true);
    }

    @Test
    void aBackpackInABundleIsABackpackToo() {
        PersistentDataContainer data = mock(PersistentDataContainer.class);
        when(data.get(eq(size), any())).thenReturn(27);
        ItemMeta meta = mock(ItemMeta.class);
        when(meta.getPersistentDataContainer()).thenReturn(data);
        ItemStack backpack = mock(ItemStack.class);
        when(backpack.getType()).thenReturn(Material.PLAYER_HEAD);
        when(backpack.getItemMeta()).thenReturn(meta);
        BundleMeta inside = mock(BundleMeta.class);
        when(inside.getItems()).thenReturn(List.of(mock(ItemStack.class), backpack));
        ItemStack bundle = mock(ItemStack.class);
        when(bundle.hasItemMeta()).thenReturn(true);
        when(bundle.getItemMeta()).thenReturn(inside);

        assertTrue(keys.containsBackpack(bundle));
        assertFalse(keys.containsBackpack(mock(ItemStack.class)));
        assertFalse(keys.containsBackpack(null));
    }
}
