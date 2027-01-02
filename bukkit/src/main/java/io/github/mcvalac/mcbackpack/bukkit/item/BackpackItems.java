package io.github.mcvalac.mcbackpack.bukkit.item;

import io.github.mcengine.mclibs.bukkit.item.PluginItems;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;

import java.util.Map;
import java.util.TreeMap;

/**
 * Offers new backpacks to other plugins by name, such as {@code mcbackpack:backpack_27}. Everyone who gets one has a
 * backpack of their own, because it is registered when it is first used.
 *
 * @param plugin The plugin, for the look of a backpack.
 * @param keys   The item keys.
 */
public record BackpackItems(Plugin plugin, BackpackKeys keys) implements PluginItems {

    private static final String PREFIX = "backpack_";

    @Override
    public Map<String, String> names() {
        Map<String, String> names = new TreeMap<>();
        for (int size = 9; size <= 54; size += 9) {
            names.put(PREFIX + size, "a new backpack with " + size + " slots");
        }
        return names;
    }

    @Override
    public ItemStack create(String name) {
        return CreationItems.create(keys, Integer.parseInt(name.substring(PREFIX.length())),
                CreationItems.defaultTexture(plugin), "");
    }

    @Override
    public boolean isUnique(ItemStack item) {
        return keys.containsUsedBackpack(item);
    }
}
