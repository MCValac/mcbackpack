package io.github.mcvalac.mcbackpack.bukkit.command;

import io.github.mcvalac.mcbackpack.bukkit.command.util.CHandleGiveBackpack;
import io.github.mcvalac.mcbackpack.bukkit.tabcompleter.MCBackpackTabCompleter;
import org.bukkit.command.Command;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Checks that a player hears only about what they may use. */
class HelpVisibilityTest {

    private final Player player = mock(Player.class);
    private final MCBackpackCommandManager manager = new MCBackpackCommandManager(null, null, null, null, new CHandleGiveBackpack(null, null, null));

    @Test
    void helpNamesOnlyWhatThePlayerMayUse() {
        when(player.hasPermission("mcbackpack.setpwd")).thenReturn(true);

        String help = answerTo("help");

        assertTrue(help.contains("/bp setpwd"), help);
        for (String hidden : List.of("changepwd", "deletepwd", "create", "texture", "version")) {
            assertFalse(help.contains(hidden), help);
        }
    }

    @Test
    void aPasswordSubcommandWithoutItsNodeIsRefused() {
        assertFalse(answerTo("deletepwd").contains("hold a backpack"));
    }

    @Test
    void tabNamesNoArgumentOfARefusedSubcommand() {
        when(player.hasPermission("mcbackpack.get")).thenReturn(true);

        assertEquals(List.of(), new MCBackpackTabCompleter(manager)
                .onTabComplete(player, mock(Command.class), "bp", new String[]{"create", ""}));
    }

    private String answerTo(String... args) {
        manager.dispatch(player, args);
        ArgumentCaptor<String> sent = ArgumentCaptor.forClass(String.class);
        verify(player, atLeastOnce()).sendMessage(sent.capture());
        return String.join("\n", sent.getAllValues());
    }
}
