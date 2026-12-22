package io.github.mcvalac.mcbackpack.bukkit.util;

import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;

import java.util.concurrent.CompletableFuture;

/**
 * Tells a player how a stored change ended.
 */
public final class Replies {

    private Replies() {
    }

    /**
     * Sends one of two messages once a change ends.
     *
     * @param player  Who asked for the change.
     * @param change  The change.
     * @param stored  Sent in green when it was stored.
     * @param failed  Sent in red when it was not.
     */
    public static void send(CommandSender player, CompletableFuture<Void> change, String stored, String failed) {
        change.whenComplete((result, error) -> player.sendMessage(error == null
                ? ChatColor.GREEN + stored
                : ChatColor.RED + failed));
    }
}
