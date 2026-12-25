package io.github.mcvalac.mcbackpack.bukkit.session;

import io.github.mcengine.mclibs.api.account.Account;
import io.github.mcengine.mclibs.bukkit.item.StoredItems;
import io.github.mcengine.mclibs.bukkit.scheduler.PlatformScheduler;
import io.github.mcvalac.mcbackpack.api.db.BackpackLockedException;
import io.github.mcvalac.mcbackpack.api.db.IMCBackpackDB;
import io.github.mcvalac.mcbackpack.api.model.BackpackData;
import io.github.mcvalac.mcbackpack.bukkit.item.BackpackKeys;
import io.github.mcvalac.mcbackpack.bukkit.password.PasswordDialog;
import io.github.mcvalac.mcbackpack.common.MCBackpackProvider;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;

import java.util.concurrent.CompletionException;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Loads a backpack and shows it to a player, or asks for its password first.
 */
public final class BackpackOpener {

    private final MCBackpackProvider provider;
    private final BackpackSessions sessions;
    private final PasswordDialog passwords;
    private final BackpackKeys keys;
    private final PlatformScheduler scheduler;
    private final Logger logger;

    /**
     * Creates the opener.
     *
     * @param provider  Records an owner.
     * @param sessions  The backpacks in use.
     * @param passwords Asks for passwords.
     * @param keys      The item keys.
     * @param scheduler The server's scheduler.
     * @param logger    Hears about contents that cannot be read.
     */
    public BackpackOpener(MCBackpackProvider provider, BackpackSessions sessions, PasswordDialog passwords,
                          BackpackKeys keys, PlatformScheduler scheduler, Logger logger) {
        this.provider = provider;
        this.sessions = sessions;
        this.passwords = passwords;
        this.keys = keys;
        this.scheduler = scheduler;
        this.logger = logger;
    }

    /**
     * Opens a backpack the player holds. It is always read again here: contents loaded before a
     * password prompt may have changed since.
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
        sessions.lock(uuid).whenComplete((data, error) -> scheduler.runForEntity(player, () -> {
            boolean isShown = error == null ? show(player, uuid, data, unlocked) : explain(player, uuid, error);
            if (!isShown) {
                sessions.release(uuid);
            } else if (data.getOwner().isEmpty()) {
                // A backpack created without an owner belongs to the account that opens it first.
                provider.claim(uuid, Account.player(player.getUniqueId()));
            }
        }, () -> sessions.release(uuid)));
    }

    /** Shows a loaded backpack; answers false when it stays closed. */
    private boolean show(Player player, String uuid, BackpackData data, boolean unlocked) {
        if (data == null) {
            player.sendMessage(ChatColor.RED + "Could not load backpack data");
            return false;
        }
        if (!keys.isHeldBy(player, uuid)) {
            player.sendMessage(ChatColor.RED + "You must hold the backpack in your hand.");
            return false;
        }
        if (data.isLocked() && !unlocked && !player.isOp()) {
            player.sendMessage(ChatColor.RED + "This backpack is locked");
            passwords.askCurrent(player, uuid, password -> open(player, uuid, true));
            return false;
        }
        try {
            Inventory inventory = BackpackHolder.render(uuid, data.getSize(),
                    StoredItems.decode(data.getContent(), data.getSize()));
            sessions.show(uuid, inventory, player);
            // Null when another plugin cancelled it.
            return player.openInventory(inventory) != null;
        } catch (RuntimeException e) {
            logger.log(Level.SEVERE, "Backpack " + uuid + " could not be opened.", e);
            player.sendMessage(ChatColor.RED + "Failed to read backpack contents");
            return false;
        }
    }

    /** Tells why a backpack could not be locked; answers false, since it stays closed. */
    private boolean explain(Player player, String uuid, Throwable error) {
        Throwable cause = error instanceof CompletionException && error.getCause() != null ? error.getCause() : error;
        if (cause instanceof BackpackLockedException) {
            player.sendMessage(ChatColor.YELLOW + "This backpack is in use on another server. If that server stopped, "
                    + "try again in " + IMCBackpackDB.LOCK_STALE_SECONDS + " seconds.");
        } else {
            logger.log(Level.SEVERE, "Backpack " + uuid + " could not be loaded.", cause);
            player.sendMessage(ChatColor.RED + "Could not load backpack data");
        }
        return false;
    }
}
