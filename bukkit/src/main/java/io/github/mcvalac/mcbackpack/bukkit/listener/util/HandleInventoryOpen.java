package io.github.mcvalac.mcbackpack.bukkit.listener.util;

import io.github.mcvalac.mcbackpack.bukkit.item.BackpackKeys;
import io.github.mcvalac.mcbackpack.bukkit.manager.BackpackCooldownManager;
import io.github.mcvalac.mcbackpack.bukkit.manager.CentralServerMonitor;
import io.github.mcvalac.mcbackpack.bukkit.manager.PasswordInputManager;
import io.github.mcvalac.mcbackpack.bukkit.session.BackpackOpener;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;

/**
 * Opens a backpack when a player right-clicks with it, or asks for its password first.
 */
public class HandleInventoryOpen implements Listener {

    private final BackpackKeys keys;
    private final BackpackOpener opener;
    private final PasswordInputManager passwordManager;
    private final BackpackCooldownManager cooldownManager;
    private final CentralServerMonitor centralMonitor;

    /**
     * Creates the listener.
     *
     * @param keys            The item keys.
     * @param opener          Opens the backpack.
     * @param passwordManager The players asked for a password.
     * @param cooldownManager The reopen cooldown.
     * @param centralMonitor  Watches the central server; null for a local database.
     */
    public HandleInventoryOpen(BackpackKeys keys, BackpackOpener opener,
                               PasswordInputManager passwordManager, BackpackCooldownManager cooldownManager,
                               CentralServerMonitor centralMonitor) {
        this.keys = keys;
        this.opener = opener;
        this.passwordManager = passwordManager;
        this.cooldownManager = cooldownManager;
        this.centralMonitor = centralMonitor;
    }

    /**
     * Opens the backpack.
     *
     * @param event The interaction.
     */
    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        ItemStack item = event.getItem();
        if (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK
                || item == null || item.getType() != Material.PLAYER_HEAD) {
            return;
        }
        String uuid = BackpackKeys.text(item, keys.uuid());
        if (uuid == null) {
            return;
        }
        event.setCancelled(true);

        Player player = event.getPlayer();
        if (centralMonitor != null && !centralMonitor.isAvailable()) {
            player.sendMessage(ChatColor.RED + "Cannot open backpack: the central server is unavailable. Please try again shortly.");
            return;
        }
        long waitMillis = cooldownManager.getRemainingMillis(player.getUniqueId());
        if (waitMillis > 0) {
            player.sendMessage(ChatColor.YELLOW + "Please wait before opening your backpack again ("
                    + (long) Math.ceil(waitMillis / 1000.0) + "s)");
            return;
        }
        if (passwordManager.isPending(player.getUniqueId())) {
            player.sendMessage(ChatColor.YELLOW + "Please enter your backpack password in chat");
            return;
        }

        player.sendMessage(ChatColor.GRAY + "Opening backpack...");
        opener.open(player, uuid, false);
    }
}
