package io.github.mcvalac.mcbackpack.bukkit.listener.util;

import io.github.mcvalac.mcbackpack.bukkit.manager.BackpackCooldownManager;
import io.github.mcvalac.mcbackpack.bukkit.session.BackpackHolder;
import io.github.mcvalac.mcbackpack.bukkit.session.BackpackSessions;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryCloseEvent;

/**
 * Saves a backpack when a player closes it.
 */
public class HandleInventoryClose implements Listener {

    private final BackpackSessions sessions;
    private final BackpackCooldownManager cooldownManager;

    /**
     * Creates the listener.
     *
     * @param sessions        The backpacks in use.
     * @param cooldownManager Starts the reopen cooldown.
     */
    public HandleInventoryClose(BackpackSessions sessions, BackpackCooldownManager cooldownManager) {
        this.sessions = sessions;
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
        Player player = (Player) event.getPlayer();
        if (event.getInventory().getViewers().stream().anyMatch(viewer -> !viewer.equals(player))) {
            // Another plugin shows it to someone else too. The last one to close it stores it.
            return;
        }
        player.sendMessage(ChatColor.GRAY + "Closing backpack...");
        sessions.close(holder.uuid(), event.getInventory(), player).thenAccept(stored -> {
            if (stored) {
                cooldownManager.markClosed(player.getUniqueId());
            } else {
                player.sendMessage(ChatColor.RED + "Could not save backpack contents. Your items are kept, and the "
                        + "backpack stays closed while the server tries again. Tell an admin if it keeps failing.");
            }
        });
        // Otherwise a crash before the next autosave gives the player back what is in the backpack now.
        player.saveData();
    }
}
