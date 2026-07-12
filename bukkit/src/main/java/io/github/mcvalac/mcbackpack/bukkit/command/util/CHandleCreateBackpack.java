package io.github.mcvalac.mcbackpack.bukkit.command.util;

import io.github.mcvalac.mcbackpack.bukkit.command.IBackpackCommandHandle;
import io.github.mcvalac.mcbackpack.bukkit.util.SkullTextures;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.inventory.meta.components.CustomModelDataComponent;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

import java.util.Base64;
import java.util.List;

/**
 * Command handler for creating a new "Backpack Creation" item.
 * <p>
 * This command gives the player a special player head containing NBT data (size, texture)
 * but no UUID yet. The UUID is assigned when the player first uses the item.
 * </p>
 */
public class CHandleCreateBackpack implements IBackpackCommandHandle {

    /** The main plugin instance. */
    private final Plugin plugin;

    /** NamespacedKey used to store the backpack size in the item's persistent data. */
    private final NamespacedKey sizeKey;

    /** NamespacedKey used to store the Base64 texture string in the item's persistent data. */
    private final NamespacedKey textureKey;
    private final NamespacedKey modelDataKey;

    /**
     * Constructs a new creation handler.
     * @param plugin The main plugin instance.
     */
    public CHandleCreateBackpack(Plugin plugin) {
        this.plugin = plugin;
        this.sizeKey = new NamespacedKey(plugin, "backpack_size");
        this.textureKey = new NamespacedKey(plugin, "backpack_texture");
        this.modelDataKey = new NamespacedKey(plugin, "backpack_model_data");
    }

    /**
     * Executes the create command logic.
     * Validates input size, parses texture (if present), creates the skull item, and gives it to the player.
     * @param sender The source of the command (must be a Player).
     * @param args   Command arguments: [size] [texture].
     */
    @Override
    public void invoke(CommandSender sender, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(ChatColor.RED + "Only players can use this command.");
            return;
        }

        Player player = (Player) sender;
        int size = 27; // Default size

        // Fetch default texture from config
        String texture = plugin.getConfig().getString("backpack.default");
        if (texture == null) {
            // Fallback default if config is missing
            texture = "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvOTE2NWVlMTNhNjA2ZTFiNDQ2OTVhZjQ2YzM5YjUyY2U2NjY1N2E0YzRhNjIzZDBiMjgyYTdiOGNlMDUwOTQwNCJ9fX0=";
        }

        // Parse Size
        if (args.length > 0) {
            try {
                size = Integer.parseInt(args[0]);
                if (size % 9 != 0 || size < 9 || size > 54) {
                    player.sendMessage(ChatColor.RED + "Size must be a multiple of 9 between 9 and 54.");
                    return;
                }
            } catch (NumberFormatException e) {
                player.sendMessage(ChatColor.RED + "Invalid number format.");
                return;
            }
        }

        // Parse Texture (Optional override)
        if (args.length > 1) {
            texture = args[1];
        }

        String modelData = null;
        if (args.length > 2) {
            modelData = args[2];
        }

        // Create the Creation Item
        ItemStack backpackItem = new ItemStack(Material.PLAYER_HEAD);
        SkullMeta meta = (SkullMeta) backpackItem.getItemMeta();

        if (meta != null) {
            // 1. Apply Texture (Visual)
            try {
                String decoded = new String(Base64.getDecoder().decode(texture));
                if (decoded.contains("http")) {
                    SkullTextures.apply(meta, texture);
                }
            } catch (IllegalArgumentException ignored) { }

            // 2. Set Name: "Backpack Creation {size}"
            meta.setDisplayName(ChatColor.AQUA + "Backpack Creation " + size);

            // 3. Store Data in NBT for Listener
            meta.getPersistentDataContainer().set(sizeKey, PersistentDataType.INTEGER, size);
            meta.getPersistentDataContainer().set(textureKey, PersistentDataType.STRING, texture);

            if (modelData != null && !modelData.isBlank()) {
                meta.getPersistentDataContainer().set(modelDataKey, PersistentDataType.STRING, modelData);

                CustomModelDataComponent customModelData = meta.getCustomModelDataComponent();
                customModelData.setStrings(List.of(modelData));
                meta.setCustomModelDataComponent(customModelData);
            }

            backpackItem.setItemMeta(meta);
        }

        player.getInventory().addItem(backpackItem);

        player.sendMessage(ChatColor.GREEN + "Backpack creation item received.");
    }

    /**
     * Retrieves the help string for the create command.
     * @return The usage syntax "[size] [texture] - Get a new backpack item".
     */
    @Override
    public String getHelp() {
        return "[size] [texture] - Get a new backpack item";
    }

    /**
     * Retrieves the permission node required to create a backpack.
     * @return The permission string "mcbackpack.create".
     */
    @Override
    public String getPermission() { return "mcbackpack.create"; }
}
