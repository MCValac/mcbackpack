package io.github.mcvalac.mcbackpack.bukkit.item;

import io.github.mcengine.mclibs.bukkit.item.SkullTextures;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

/**
 * The "Backpack Creation" head, which becomes a backpack when its holder first uses it.
 */
public final class CreationItems {

    /** The look of a backpack when {@code backpack.default} is not in the settings. */
    private static final String DEFAULT_TEXTURE = "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvOTE2NWVlMTNhNjA2ZTFiNDQ2OTVhZjQ2YzM5YjUyY2U2NjY1N2E0YzRhNjIzZDBiMjgyYTdiOGNlMDUwOTQwNCJ9fX0=";

    private CreationItems() {
    }

    /**
     * @param plugin The plugin, for its configuration.
     * @return The texture of a backpack nobody chose one for.
     */
    public static String defaultTexture(Plugin plugin) {
        return plugin.getConfig().getString("backpack.default", DEFAULT_TEXTURE);
    }

    /**
     * Builds the head.
     * @param keys      The item keys.
     * @param size      The number of slots.
     * @param texture   The head texture.
     * @param modelData The model data string, blank for none.
     * @return The item.
     */
    public static ItemStack create(BackpackKeys keys, int size, String texture, String modelData) {
        ItemStack item = new ItemStack(Material.PLAYER_HEAD);
        SkullMeta meta = (SkullMeta) item.getItemMeta();
        SkullTextures.apply(meta, texture);
        meta.setDisplayName(ChatColor.AQUA + "Backpack Creation " + size);
        meta.getPersistentDataContainer().set(keys.size(), PersistentDataType.INTEGER, size);
        meta.getPersistentDataContainer().set(keys.texture(), PersistentDataType.STRING, texture);
        if (!modelData.isBlank()) {
            ItemEdits.setModelData(meta, keys, modelData);
        }
        item.setItemMeta(meta);
        return item;
    }

    /**
     * @param size A number of slots.
     * @return Whether a backpack can have it: a multiple of 9 between 9 and 54.
     */
    public static boolean isSize(int size) {
        return size % 9 == 0 && size >= 9 && size <= 54;
    }
}
