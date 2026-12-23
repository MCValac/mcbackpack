package io.github.mcvalac.mcbackpack.bukkit.listener.util;

import io.github.mcvalac.mcbackpack.bukkit.item.BackpackKeys;
import io.github.mcvalac.mcbackpack.bukkit.item.ItemEdits;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

/**
 * Applies model data when a player clicks a backpack with a model data applicator.
 */
public class LHandleChangeModelData implements Listener {

    private final BackpackKeys keys;

    /**
     * Creates the listener.
     *
     * @param keys The item keys.
     */
    public LHandleChangeModelData(BackpackKeys keys) {
        this.keys = keys;
    }

    /**
     * Applies the model data and uses up one applicator.
     *
     * @param event The click.
     */
    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        String modelData = BackpackKeys.text(event.getCursor(), keys.modelDataApplicator());
        ItemStack backpack = event.getCurrentItem();
        if (modelData == null || BackpackKeys.text(backpack, keys.uuid()) == null) {
            return;
        }
        event.setCancelled(true);

        Player player = (Player) event.getWhoClicked();
        if (modelData.isBlank()) {
            player.sendMessage(ChatColor.RED + "Invalid model data.");
            return;
        }

        ItemMeta meta = backpack.getItemMeta();
        ItemEdits.setModelData(meta, keys, modelData);
        backpack.setItemMeta(meta);
        ItemEdits.takeOneFromCursor(event);

        player.sendMessage(ChatColor.GREEN + "Model data applied.");
        player.updateInventory();
    }
}
