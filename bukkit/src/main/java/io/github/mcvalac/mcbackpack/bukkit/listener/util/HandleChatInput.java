package io.github.mcvalac.mcbackpack.bukkit.listener.util;

import io.github.mcengine.mclibs.bukkit.scheduler.PlatformScheduler;
import io.github.mcvalac.mcbackpack.api.model.BackpackData;
import io.github.mcvalac.mcbackpack.bukkit.manager.PasswordInputManager;
import io.github.mcvalac.mcbackpack.bukkit.util.BackpackHolder;
import io.github.mcvalac.mcbackpack.common.MCBackpackProvider;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.io.IOException;

/**
 * Takes the chat message of a player asked for a backpack password, hides it from chat, and
 * opens the backpack when the password is right. The database checks it, since a central
 * server never sends the hash.
 */
public class HandleChatInput implements Listener {

    private final MCBackpackProvider provider;
    private final PasswordInputManager passwordManager;
    private final PlatformScheduler scheduler;

    /**
     * Creates the listener.
     *
     * @param provider        Where backpacks are stored.
     * @param passwordManager The players asked for a password.
     * @param scheduler       The server's scheduler.
     */
    public HandleChatInput(MCBackpackProvider provider, PasswordInputManager passwordManager,
                           PlatformScheduler scheduler) {
        this.provider = provider;
        this.passwordManager = passwordManager;
        this.scheduler = scheduler;
    }

    /**
     * Checks the password. Runs first, so no other plugin sees it.
     *
     * @param event The chat message.
     */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onChat(AsyncPlayerChatEvent event) {
        Player player = event.getPlayer();
        BackpackData data = passwordManager.getPending(player.getUniqueId());
        if (data == null) {
            return;
        }
        event.setCancelled(true);

        if (event.getMessage().equalsIgnoreCase("cancel")) {
            passwordManager.removePending(player.getUniqueId());
            player.sendMessage(ChatColor.YELLOW + "Backpack opening cancelled");
            return;
        }
        provider.checkPwd(data.getUuid(), event.getMessage())
                .thenAccept(valid -> scheduler.runForEntity(player, () -> answer(player, data, valid)));
    }

    /**
     * Drops the prompt of a player who leaves, so their first message after coming back is
     * chat again.
     *
     * @param event The quit.
     */
    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        passwordManager.removePending(event.getPlayer().getUniqueId());
    }

    private void answer(Player player, BackpackData data, boolean valid) {
        if (!valid) {
            // The player stays pending so they can try again.
            player.sendMessage(ChatColor.RED + "Incorrect password " + ChatColor.RED + "Please try again");
            return;
        }
        if (!passwordManager.removePending(player.getUniqueId())) {
            return;
        }
        player.sendMessage(ChatColor.GREEN + "Password correct");
        try {
            player.openInventory(BackpackHolder.render(data));
        } catch (IOException e) {
            e.printStackTrace();
            player.sendMessage(ChatColor.RED + "Could not open backpack");
        }
    }
}
