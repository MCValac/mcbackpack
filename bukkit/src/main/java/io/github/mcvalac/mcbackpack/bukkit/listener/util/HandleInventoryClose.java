package io.github.mcvalac.mcbackpack.bukkit.listener.util;

import io.github.mcvalac.mcbackpack.bukkit.manager.BackpackCooldownManager;
import io.github.mcvalac.mcbackpack.bukkit.util.BackpackHolder;
import io.github.mcvalac.mcbackpack.bukkit.util.InventorySerialization;
import io.github.mcvalac.mcbackpack.common.MCBackpackProvider;
import org.bukkit.ChatColor;
import org.bukkit.entity.HumanEntity;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryCloseEvent;

import java.io.IOException;

/**
 * Saves a backpack when a player closes it.
 */
public class HandleInventoryClose implements Listener {

    private final MCBackpackProvider provider;
    private final BackpackCooldownManager cooldownManager;

    /**
     * Creates the listener.
     *
     * @param provider        Where backpacks are stored.
     * @param cooldownManager Starts the reopen cooldown.
     */
    public HandleInventoryClose(MCBackpackProvider provider, BackpackCooldownManager cooldownManager) {
        this.provider = provider;
        this.cooldownManager = cooldownManager;
    }

    /**
     * Saves the contents.
     *
     * @param event The close.
     */
    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        if (!(event.getInventory().getHolder() instanceof BackpackHolder holder)) {
            return;
        }
        HumanEntity player = event.getPlayer();
        player.sendMessage(ChatColor.GRAY + "Closing backpack...");
        try {
            provider.save(holder.getUuid(), InventorySerialization.toBase64(event.getInventory().getContents()))
                    .thenRun(() -> cooldownManager.markClosed(player.getUniqueId()));
        } catch (IOException e) {
            e.printStackTrace();
            player.sendMessage(ChatColor.RED + "Could not save backpack contents");
        }
    }
}
