package io.github.mcvalac.mcbackpack.bukkit.listener.util;

import io.github.mcvalac.mcbackpack.bukkit.password.PasswordPrompts;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.UUID;

/**
 * Takes the chat message of a player asked for a backpack password, and hides it from chat.
 */
public class HandleChatInput implements Listener {

    private final PasswordPrompts prompts;

    /**
     * Creates the listener.
     *
     * @param prompts The players asked for a password.
     */
    public HandleChatInput(PasswordPrompts prompts) {
        this.prompts = prompts;
    }

    /**
     * Hands on what was typed. Runs first, so no other plugin sees it.
     *
     * @param event The chat message.
     */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onChat(AsyncPlayerChatEvent event) {
        Player player = event.getPlayer();
        UUID uuid = player.getUniqueId();
        PasswordPrompts.Prompt prompt = prompts.get(uuid);
        if (prompt == null) {
            return;
        }
        event.setCancelled(true);

        if (prompts.hasEnded(prompt)) {
            prompts.end(uuid);
            player.sendMessage(ChatColor.YELLOW + "The time to type a backpack password is over. "
                    + "Your message was not sent.");
        } else if (event.getMessage().equalsIgnoreCase("cancel")) {
            prompts.end(uuid);
            player.sendMessage(ChatColor.YELLOW + "Cancelled.");
        } else if (prompt.answered().compareAndSet(false, true)) {
            prompt.typed().accept(event.getMessage());
        } else {
            player.sendMessage(ChatColor.YELLOW + "Please wait, the password is being checked.");
        }
    }

    /**
     * Drops the question of a player who leaves, so their first message after coming back is
     * chat again.
     *
     * @param event The quit.
     */
    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        prompts.end(event.getPlayer().getUniqueId());
    }
}
