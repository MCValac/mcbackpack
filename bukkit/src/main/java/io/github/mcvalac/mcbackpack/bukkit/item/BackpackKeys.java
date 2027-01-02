package io.github.mcvalac.mcbackpack.bukkit.item;

import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.block.Container;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.BlockStateMeta;
import org.bukkit.inventory.meta.BundleMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

import java.util.Arrays;
import java.util.function.Predicate;
import java.util.stream.Stream;

/**
 * The persistent data keys MCBackpack writes on its items. Items players already own carry
 * them, so a name never changes.
 *
 * @param uuid                The backpack an item opens.
 * @param size                The slots of a backpack, also set before it is initialized.
 * @param texture             The Base64 texture of a backpack.
 * @param modelData           The custom model data string of a backpack.
 * @param textureApplicator   The texture an applicator puts on a backpack.
 * @param modelDataApplicator The model data an applicator puts on a backpack.
 */
public record BackpackKeys(NamespacedKey uuid, NamespacedKey size, NamespacedKey texture, NamespacedKey modelData,
                           NamespacedKey textureApplicator, NamespacedKey modelDataApplicator) {

    /** How deep containers inside containers are searched. */
    private static final int MAX_NESTING = 5;

    /**
     * Builds the keys.
     *
     * @param plugin The MCBackpack plugin, whose name is their namespace.
     */
    public BackpackKeys(Plugin plugin) {
        this(new NamespacedKey(plugin, "backpack_uuid"),
                new NamespacedKey(plugin, "backpack_size"),
                new NamespacedKey(plugin, "backpack_texture"),
                new NamespacedKey(plugin, "backpack_model_data"),
                new NamespacedKey(plugin, "backpack_texture_applicator"),
                new NamespacedKey(plugin, "backpack_model_data_applicator"));
    }

    /**
     * Reads a text key of an item.
     *
     * @param item The item; may be null.
     * @param key  One of these keys.
     * @return The value, or null when the item does not carry the key.
     */
    public static String text(ItemStack item, NamespacedKey key) {
        ItemMeta meta = item == null ? null : item.getItemMeta();
        return meta == null ? null : meta.getPersistentDataContainer().get(key, PersistentDataType.STRING);
    }

    /**
     * Reads the size of a backpack, initialized or not.
     *
     * @param item The item; may be null.
     * @return The number of slots, or null when the item is no backpack.
     */
    public Integer sizeOf(ItemStack item) {
        ItemMeta meta = item == null || item.getType() != Material.PLAYER_HEAD ? null : item.getItemMeta();
        return meta == null ? null : meta.getPersistentDataContainer().get(size, PersistentDataType.INTEGER);
    }

    /**
     * Checks if a player holds a backpack in one of their hands.
     *
     * @param player   The player.
     * @param backpack The backpack's identifier.
     * @return True when the main or the off hand holds it.
     */
    public boolean isHeldBy(Player player, String backpack) {
        PlayerInventory inventory = player.getInventory();
        return backpack.equals(text(inventory.getItemInMainHand(), uuid))
                || backpack.equals(text(inventory.getItemInOffHand(), uuid));
    }

    /**
     * Checks if an item is a backpack or carries one, in a bundle, a shulker box or another container.
     *
     * @param item The item; may be null.
     * @return True when a backpack would go where the item goes.
     */
    public boolean containsBackpack(ItemStack item) {
        return contains(item, each -> sizeOf(each) != null, MAX_NESTING);
    }

    /**
     * Checks if an item is or carries a backpack somebody used, whose copies would all open the same contents.
     *
     * @param item The item; may be null.
     * @return True when the item must not be copied.
     */
    public boolean containsUsedBackpack(ItemStack item) {
        return contains(item, each -> text(each, uuid) != null, MAX_NESTING);
    }

    private static boolean contains(ItemStack item, Predicate<ItemStack> wanted, int levels) {
        if (wanted.test(item)) {
            return true;
        }
        if (item == null || levels == 0 || !item.hasItemMeta()) {
            return false;
        }
        ItemMeta meta = item.getItemMeta();
        Stream<ItemStack> inside = meta instanceof BundleMeta bundle ? bundle.getItems().stream()
                : meta instanceof BlockStateMeta block && block.hasBlockState()
                        && block.getBlockState() instanceof Container box ? Arrays.stream(box.getInventory().getContents())
                : Stream.empty();
        return inside.anyMatch(inner -> contains(inner, wanted, levels - 1));
    }
}
