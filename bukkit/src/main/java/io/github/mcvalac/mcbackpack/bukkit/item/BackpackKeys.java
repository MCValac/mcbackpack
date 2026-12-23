package io.github.mcvalac.mcbackpack.bukkit.item;

import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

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
}
