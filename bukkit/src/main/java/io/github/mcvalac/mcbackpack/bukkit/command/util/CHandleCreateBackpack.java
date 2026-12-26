package io.github.mcvalac.mcbackpack.bukkit.command.util;

import io.github.mcengine.mclibs.bukkit.item.SkullTextures;
import io.github.mcvalac.mcbackpack.bukkit.command.PlayerCommand;
import io.github.mcvalac.mcbackpack.bukkit.item.BackpackKeys;
import io.github.mcvalac.mcbackpack.bukkit.item.ItemEdits;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

/**
 * {@code /bp create}: gives a "Backpack Creation" head that holds a size and a texture. It
 * becomes a backpack with its own identifier when the player first uses it.
 */
public class CHandleCreateBackpack extends PlayerCommand {

    /** The look of a backpack when {@code backpack.default} is not in the settings. */
    private static final String DEFAULT_TEXTURE = "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvOTE2NWVlMTNhNjA2ZTFiNDQ2OTVhZjQ2YzM5YjUyY2U2NjY1N2E0YzRhNjIzZDBiMjgyYTdiOGNlMDUwOTQwNCJ9fX0=";

    private final Plugin plugin;
    private final BackpackKeys keys;

    /**
     * Creates the subcommand.
     *
     * @param plugin The plugin, for its configuration.
     * @param keys   The item keys.
     */
    public CHandleCreateBackpack(Plugin plugin, BackpackKeys keys) {
        this.plugin = plugin;
        this.keys = keys;
    }

    @Override
    protected void run(Player player, String[] args) {
        int size = 27;
        if (args.length > 0) {
            try {
                size = Integer.parseInt(args[0]);
            } catch (NumberFormatException e) {
                player.sendMessage(ChatColor.RED + "Invalid number format.");
                return;
            }
            if (size % 9 != 0 || size < 9 || size > 54) {
                player.sendMessage(ChatColor.RED + "Size must be a multiple of 9 between 9 and 54.");
                return;
            }
        }
        String texture = args.length > 1 ? args[1] : plugin.getConfig().getString("backpack.default", DEFAULT_TEXTURE);

        ItemStack item = new ItemStack(Material.PLAYER_HEAD);
        SkullMeta meta = (SkullMeta) item.getItemMeta();
        SkullTextures.apply(meta, texture);
        meta.setDisplayName(ChatColor.AQUA + "Backpack Creation " + size);
        meta.getPersistentDataContainer().set(keys.size(), PersistentDataType.INTEGER, size);
        meta.getPersistentDataContainer().set(keys.texture(), PersistentDataType.STRING, texture);
        if (args.length > 2 && !args[2].isBlank()) {
            ItemEdits.setModelData(meta, keys, args[2]);
        }
        item.setItemMeta(meta);

        ItemEdits.giveOrDrop(player, item);
        player.sendMessage(ChatColor.GREEN + "Backpack creation item received.");
    }

    @Override
    public String getHelp() {
        return "[size] [texture] - Get a new backpack item";
    }

    @Override
    public String getPermission() {
        return "mcbackpack.create";
    }
}
