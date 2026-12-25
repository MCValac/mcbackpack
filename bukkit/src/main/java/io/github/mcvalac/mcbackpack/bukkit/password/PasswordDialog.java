package io.github.mcvalac.mcbackpack.bukkit.password;

import io.github.mcengine.mclibs.bukkit.scheduler.PlatformScheduler;
import io.github.mcvalac.mcbackpack.bukkit.item.BackpackKeys;
import io.github.mcvalac.mcbackpack.common.MCBackpackProvider;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;

import java.time.Duration;
import java.util.function.Consumer;

/**
 * Asks a player for the password of a backpack in their hands. The storage checks it, since a
 * central server never sends the hash.
 */
public final class PasswordDialog {

    private final MCBackpackProvider provider;
    private final PasswordPrompts prompts;
    private final PasswordGuesses guesses;
    private final BackpackKeys keys;
    private final PlatformScheduler scheduler;

    /**
     * Creates the dialog.
     *
     * @param provider  Checks passwords.
     * @param prompts   The open questions.
     * @param guesses   Limits wrong passwords.
     * @param keys      The item keys.
     * @param scheduler The server's scheduler.
     */
    public PasswordDialog(MCBackpackProvider provider, PasswordPrompts prompts, PasswordGuesses guesses,
                          BackpackKeys keys, PlatformScheduler scheduler) {
        this.provider = provider;
        this.prompts = prompts;
        this.guesses = guesses;
        this.keys = keys;
        this.scheduler = scheduler;
    }

    /**
     * Asks for a text about a held backpack.
     *
     * @param player   The player.
     * @param uuid     The backpack.
     * @param question What to type.
     * @param typed    Gets the text on the player's thread, while the player still holds the backpack.
     */
    public void ask(Player player, String uuid, String question, Consumer<String> typed) {
        player.sendMessage(ChatColor.YELLOW + question + ", or type 'cancel' to abort");
        prompts.open(player.getUniqueId(), text -> scheduler.runForEntity(player, () -> {
            prompts.end(player.getUniqueId());
            if (keys.isHeldBy(player, uuid)) {
                typed.accept(text);
            } else {
                player.sendMessage(ChatColor.RED + "You must hold the backpack in your hand.");
            }
        }));
    }

    /**
     * Asks for the password of a held backpack until it is right.
     *
     * @param player The player.
     * @param uuid   The backpack.
     * @param right  Gets the right password on the player's thread.
     */
    public void askCurrent(Player player, String uuid, Consumer<String> right) {
        ask(player, uuid, "Type the password of this backpack in chat", text -> check(player, uuid, text, right));
    }

    private void check(Player player, String uuid, String text, Consumer<String> right) {
        Duration wait = guesses.take(player.getUniqueId(), uuid);
        if (!wait.isZero()) {
            player.sendMessage(ChatColor.RED + "Too many wrong passwords. Try again in " + (wait.toSeconds() + 1)
                    + " seconds.");
            return;
        }
        // What the player types while the password is checked must not reach the chat either.
        prompts.open(player.getUniqueId(), ignored -> { });
        provider.checkPwd(uuid, text).thenAccept(valid -> scheduler.runForEntity(player, () -> {
            prompts.end(player.getUniqueId());
            if (valid) {
                guesses.right(player.getUniqueId(), uuid);
                right.accept(text);
            } else {
                player.sendMessage(ChatColor.RED + "Incorrect password.");
                askCurrent(player, uuid, right);
            }
        }));
    }
}
