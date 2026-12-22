package io.github.mcvalac.mcbackpack.bukkit.session;

import io.github.mcengine.mclibs.api.account.Account;
import io.github.mcengine.mclibs.bukkit.scheduler.PlatformScheduler;
import io.github.mcvalac.mcbackpack.api.model.BackpackData;
import io.github.mcvalac.mcbackpack.bukkit.manager.PasswordInputManager;
import io.github.mcvalac.mcbackpack.bukkit.util.InventorySerialization;
import io.github.mcvalac.mcbackpack.common.MCBackpackProvider;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.io.IOException;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Loads a backpack and shows it to a player, or asks for its password first.
 */
public final class BackpackOpener {

    private final MCBackpackProvider provider;
    private final BackpackSessions sessions;
    private final PasswordInputManager passwords;
    private final PlatformScheduler scheduler;
    private final Logger logger;

    /**
     * Creates the opener.
     *
     * @param provider  Where backpacks are stored.
     * @param sessions  The backpacks in use.
     * @param passwords The players asked for a password.
     * @param scheduler The server's scheduler.
     * @param logger    Hears about contents that cannot be read.
     */
    public BackpackOpener(MCBackpackProvider provider, BackpackSessions sessions, PasswordInputManager passwords,
                          PlatformScheduler scheduler, Logger logger) {
        this.provider = provider;
        this.sessions = sessions;
        this.passwords = passwords;
        this.scheduler = scheduler;
        this.logger = logger;
    }

    /**
     * Opens a backpack. It is always read again here: contents loaded before a password
     * prompt may have changed since.
     *
     * @param player   The player.
     * @param uuid     The backpack.
     * @param unlocked Whether the player already gave the right password.
     */
    public void open(Player player, String uuid, boolean unlocked) {
        if (!sessions.reserve(uuid)) {
            player.sendMessage(ChatColor.YELLOW + "This backpack is still in use. Please try again in a moment.");
            return;
        }
        provider.open(uuid).exceptionally(error -> null).thenAccept(data -> {
            // A backpack created without an owner belongs to the account that opens it first.
            if (data != null && data.getOwner().isEmpty()) {
                provider.claim(uuid, Account.player(player.getUniqueId()));
            }
            scheduler.runForEntity(player, () -> {
                if (!show(player, uuid, data, unlocked)) {
                    sessions.release(uuid);
                }
            }, () -> sessions.release(uuid));
        });
    }

    /** Shows a loaded backpack; answers false when it stays closed. */
    private boolean show(Player player, String uuid, BackpackData data, boolean unlocked) {
        if (data == null) {
            player.sendMessage(ChatColor.RED + "Could not load backpack data");
            return false;
        }
        if (data.isLocked() && !unlocked && !player.isOp()) {
            player.sendMessage(ChatColor.RED + "This backpack is locked");
            player.sendMessage(ChatColor.YELLOW + "Type your password in chat, or type 'cancel' to abort");
            passwords.addPending(player.getUniqueId(), uuid);
            return false;
        }
        try {
            ItemStack[] kept = sessions.unsaved(uuid);
            Inventory inventory = BackpackHolder.render(uuid, data.getSize(),
                    kept != null ? kept : InventorySerialization.fromBase64(data.getContent()));
            sessions.show(uuid, inventory);
            // Null when another plugin cancelled it.
            return player.openInventory(inventory) != null;
        } catch (IOException | RuntimeException e) {
            logger.log(Level.SEVERE, "Backpack " + uuid + " could not be opened.", e);
            player.sendMessage(ChatColor.RED + "Failed to read backpack contents");
            return false;
        }
    }
}
