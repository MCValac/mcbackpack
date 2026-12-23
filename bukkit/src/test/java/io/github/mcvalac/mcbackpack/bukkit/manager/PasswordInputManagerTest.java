package io.github.mcvalac.mcbackpack.bukkit.manager;

import io.github.mcvalac.mcbackpack.api.model.BackpackData;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PasswordInputManagerTest {

    /** Players open backpacks on region threads while chat reads the prompts on its own. */
    @Test
    void noPromptIsLostWhenManyThreadsAddOne() {
        PasswordInputManager passwords = new PasswordInputManager();
        BackpackData data = new BackpackData("a", "", "hash", 27, null);
        List<UUID> players = new ArrayList<>();
        IntStream.range(0, 20_000).forEach(i -> players.add(UUID.randomUUID()));

        players.parallelStream().forEach(player -> passwords.addPending(player, data));

        assertTrue(players.stream().allMatch(passwords::isPending));
    }

    @Test
    void aPromptEndsOnce() {
        PasswordInputManager passwords = new PasswordInputManager();
        UUID player = UUID.randomUUID();
        passwords.addPending(player, new BackpackData("a", "", "hash", 27, null));

        assertTrue(passwords.removePending(player));
        assertFalse(passwords.removePending(player));
        assertFalse(passwords.isPending(player));
    }
}
