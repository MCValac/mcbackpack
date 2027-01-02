package io.github.mcvalac.mcbackpack.bukkit.item;

import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BundleMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** New backpacks have names for other plugins, and a used one cannot be copied. */
class BackpackItemsTest {

    private static final NamespacedKey UUID = new NamespacedKey("mcbackpack", "backpack_uuid");
    private static final NamespacedKey SIZE = new NamespacedKey("mcbackpack", "backpack_size");

    private final BackpackItems items = new BackpackItems(mock(Plugin.class),
            new BackpackKeys(UUID, SIZE, null, null, null, null));

    @Test
    void everySizeHasAName() {
        assertEquals(Set.of("backpack_9", "backpack_18", "backpack_27", "backpack_36", "backpack_45", "backpack_54"),
                items.names().keySet());
    }

    @Test
    void onlyAUsedBackpackIsUnique() {
        ItemStack used = backpack("one");
        assertTrue(items.isUnique(used));
        assertFalse(items.isUnique(backpack(null)));
        assertFalse(items.isUnique(mock(ItemStack.class)));

        ItemStack bundle = mock(ItemStack.class);
        BundleMeta meta = mock(BundleMeta.class);
        when(meta.getPersistentDataContainer()).thenReturn(mock(PersistentDataContainer.class));
        when(meta.getItems()).thenReturn(List.of(used));
        when(bundle.hasItemMeta()).thenReturn(true);
        when(bundle.getItemMeta()).thenReturn(meta);
        assertTrue(items.isUnique(bundle));
    }

    private static ItemStack backpack(String uuid) {
        PersistentDataContainer data = mock(PersistentDataContainer.class);
        when(data.get(UUID, PersistentDataType.STRING)).thenReturn(uuid);
        when(data.get(SIZE, PersistentDataType.INTEGER)).thenReturn(27);
        ItemMeta meta = mock(ItemMeta.class);
        when(meta.getPersistentDataContainer()).thenReturn(data);
        ItemStack item = mock(ItemStack.class);
        when(item.getType()).thenReturn(Material.PLAYER_HEAD);
        when(item.getItemMeta()).thenReturn(meta);
        return item;
    }
}
