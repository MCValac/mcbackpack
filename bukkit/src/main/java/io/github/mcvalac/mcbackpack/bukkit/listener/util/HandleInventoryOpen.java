package io.github.mcvalac.mcbackpack.bukkit.listener.util;

import io.github.mcengine.mclibs.api.account.Account;
import io.github.mcengine.mclibs.bukkit.scheduler.PlatformScheduler;
import io.github.mcvalac.mcbackpack.api.model.BackpackData;
import io.github.mcvalac.mcbackpack.bukkit.item.BackpackKeys;
import io.github.mcvalac.mcbackpack.bukkit.manager.BackpackCooldownManager;
import io.github.mcvalac.mcbackpack.bukkit.manager.CentralServerMonitor;
import io.github.mcvalac.mcbackpack.bukkit.manager.PasswordInputManager;
import io.github.mcvalac.mcbackpack.bukkit.util.BackpackHolder;
import io.github.mcvalac.mcbackpack.common.MCBackpackProvider;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;

import java.io.IOException;

/**
 * Opens a backpack when a player right-clicks with it, or asks for its password first.
 */
public class HandleInventoryOpen implements Listener {

    private final MCBackpackProvider provider;
    private final BackpackKeys keys;
    private final PlatformScheduler scheduler;
    private final PasswordInputManager passwordManager;
    private final BackpackCooldownManager cooldownManager;
    private final CentralServerMonitor centralMonitor;

    /**
     * Creates the listener.
     *
     * @param provider        Where backpacks are stored.
     * @param keys            The item keys.
     * @param scheduler       The server's scheduler.
     * @param passwordManager The players asked for a password.
     * @param cooldownManager The reopen cooldown.
     * @param centralMonitor  Watches the central server; null for a local database.
     */
    public HandleInventoryOpen(MCBackpackProvider provider, BackpackKeys keys, PlatformScheduler scheduler,
                               PasswordInputManager passwordManager, BackpackCooldownManager cooldownManager,
                               CentralServerMonitor centralMonitor) {
        this.provider = provider;
        this.keys = keys;
        this.scheduler = scheduler;
        this.passwordManager = passwordManager;
        this.cooldownManager = cooldownManager;
        this.centralMonitor = centralMonitor;
    }

    /**
     * Loads the backpack and shows it on the player's thread.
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
        provider.open(uuid).thenAccept(data -> {
            // A backpack created without an owner belongs to the account that opens it first.
            if (data != null && data.getOwner().isEmpty()) {
                provider.claim(uuid, Account.player(player.getUniqueId()));
            }
            scheduler.runForEntity(player, () -> show(player, data));
        });
    }

    private void show(Player player, BackpackData data) {
        if (data == null) {
            player.sendMessage(ChatColor.RED + "Could not load backpack data");
            return;
        }
        if (data.isLocked() && !player.isOp()) {
            player.sendMessage(ChatColor.RED + "This backpack is locked");
            player.sendMessage(ChatColor.YELLOW + "Type your password in chat, or type 'cancel' to abort");
            passwordManager.addPending(player.getUniqueId(), data);
            return;
        }
        try {
            player.openInventory(BackpackHolder.render(data));
        } catch (IOException e) {
            e.printStackTrace();
            player.sendMessage(ChatColor.RED + "Failed to read backpack contents");
        }
    }
}
