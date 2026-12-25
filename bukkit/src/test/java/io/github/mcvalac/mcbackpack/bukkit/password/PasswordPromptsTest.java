package io.github.mcvalac.mcbackpack.bukkit.password;

import io.github.mcvalac.mcbackpack.bukkit.listener.util.HandleChatInput;
import org.bukkit.entity.Player;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class PasswordPromptsTest {

    private long now;
    private final PasswordPrompts prompts = new PasswordPrompts(() -> now);
    private final HandleChatInput chat = new HandleChatInput(prompts);
    private final UUID id = UUID.randomUUID();
    private final Player player = mock(Player.class);
    private final List<String> typed = new ArrayList<>();

    /** Sends a chat message and answers whether it stayed out of chat. */
    private boolean hidden(String message) {
        when(player.getUniqueId()).thenReturn(id);
        AsyncPlayerChatEvent event = new AsyncPlayerChatEvent(false, player, message, Set.of());
        chat.onChat(event);
        return event.isCancelled();
    }

    /** Players open backpacks on region threads while chat reads the prompts on its own. */
    @Test
    void noPromptIsLostWhenManyThreadsAddOne() {
        List<UUID> players = new ArrayList<>();
        IntStream.range(0, 20_000).forEach(i -> players.add(UUID.randomUUID()));
        players.parallelStream().forEach(one -> prompts.open(one, text -> { }));
        assertTrue(players.stream().allMatch(prompts::isWaiting));
    }

    @Test
    void oneMessageAnswersAndNoneReachesTheChatMeanwhile() {
        assertFalse(hidden("hello"));
        prompts.open(id, typed::add);
        assertTrue(hidden("secret"));
        assertTrue(hidden("again"), "the password is still being checked");
        assertEquals(List.of("secret"), typed);
        prompts.end(id);
        assertFalse(hidden("hello"));
    }

    @Test
    void aPromptCanBeCancelledAndEndsAfterItsTime() {
        prompts.open(id, typed::add);
        assertTrue(hidden("Cancel"));
        assertFalse(prompts.isWaiting(id));

        prompts.open(id, typed::add);
        now += PasswordPrompts.LIFETIME.plus(Duration.ofSeconds(1)).toNanos();
        assertFalse(prompts.isWaiting(id));
        assertTrue(hidden("secret"), "a late password stays out of chat");
        assertEquals(List.of(), typed);
        assertFalse(hidden("hello"));
    }
}
