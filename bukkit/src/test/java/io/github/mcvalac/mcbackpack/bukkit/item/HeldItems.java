package io.github.mcvalac.mcbackpack.bukkit.item;

import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** Puts a mocked backpack into the hand of a mocked player. */
public final class HeldItems {

    private static final NamespacedKey UUID = new NamespacedKey("mcbackpack", "backpack_uuid");

    public static final BackpackKeys KEYS = new BackpackKeys(UUID, null, null, null, null, null);

    private HeldItems() {
    }

    public static void hold(Player player, String backpack) {
        PersistentDataContainer data = mock(PersistentDataContainer.class);
        when(data.get(eq(UUID), any())).thenReturn(backpack);
        ItemMeta meta = mock(ItemMeta.class);
        when(meta.getPersistentDataContainer()).thenReturn(data);
        ItemStack item = mock(ItemStack.class);
        when(item.getItemMeta()).thenReturn(meta);
        PlayerInventory inventory = mock(PlayerInventory.class);
        when(inventory.getItemInMainHand()).thenReturn(item);
        when(player.getInventory()).thenReturn(inventory);
    }
}
