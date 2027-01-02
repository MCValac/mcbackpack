package io.github.mcvalac.mcbackpack.tools;

import io.github.mcengine.mclibs.api.agent.AgentTool;
import io.github.mcengine.mclibs.api.agent.ToolCaller;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BackpackToolsTest {

    private final FakePort port = new FakePort();
    private final UUID player = UUID.randomUUID();
    private final ToolCaller caller = ToolCaller.player(player);

    /** The tools that read the caller's own backpacks; the give tool takes a player and changes something. */
    private List<AgentTool> ownTools() {
        return BackpackTools.all(port).stream().filter(tool -> !tool.needsConfirmation()).toList();
    }

    @Test
    void givingIsAConfirmedReward() {
        AgentTool give = BackpackTools.all(port).stream().filter(AgentTool::needsConfirmation).findFirst().orElseThrow();

        assertTrue(give.getCategories().contains(AgentTool.REWARD_CATEGORY));
        assertEquals("steve 27", give.execute(Map.of("player", "steve"), ToolCaller.SERVER).join());
    }

    @Test
    void changingTheHeldBackpackIsConfirmedAndForPlayers() {
        port.online.add(player);
        AgentTool edit = HeldBackpackChangeTool.edit(port);
        AgentTool delete = HeldBackpackChangeTool.delete(port);
        assertTrue(edit.needsConfirmation() && delete.needsConfirmation());
        assertEquals("edit  Loot", edit.execute(Map.of("name", "Loot"), caller).join());
        assertEquals("Error: Give a texture or a name.", edit.execute(Map.of(), caller).join());
        assertEquals("delete false", delete.execute(Map.of(), caller).join());
        assertEquals("delete true", delete.execute(Map.of("with_items", true), caller).join());
        assertEquals(BackpackTools.NOT_A_PLAYER, delete.execute(Map.of(), ToolCaller.SERVER).join());
    }

    @Test
    void everyToolRefusesCallersThatAreNotOnlinePlayers() {
        for (AgentTool tool : ownTools()) {
            assertEquals(BackpackTools.NOT_A_PLAYER, tool.execute(Map.of(), new ToolCaller(null, null)).join());
            assertEquals(BackpackTools.NOT_A_PLAYER,
                    tool.execute(Map.of(), ToolCaller.SERVER).join());
            assertEquals(BackpackTools.NOT_A_PLAYER, tool.execute(Map.of(), caller).join());
            assertEquals(List.of(BackpackTools.CATEGORY_ID), tool.getCategories());
            assertTrue(tool.getName().startsWith("mcbackpack_"));
        }
    }

    @Test
    void listingShowsUnlockedContentsAndHidesLockedOnes() {
        port.online.add(player);
        port.owned.add(new BackpackSummary("a", 27, false, 2, List.of("12 x diamond", "1 x bow")));
        port.owned.add(BackpackSummary.locked("b", 54));
        port.owned.add(BackpackSummary.notCarried("c", 9, false));

        String answer = new MyBackpacksTool(port).execute(Map.of("limit", 99), caller).join();

        assertEquals(MyBackpacksTool.MAX_LIMIT, port.lastLimit);
        assertTrue(answer.startsWith("Your backpacks (3):"));
        assertTrue(answer.contains("a: 27 slots, 2 used"));
        assertTrue(answer.contains("12 x diamond"));
        assertTrue(answer.contains("b: 54 slots, locked with a password (contents hidden)"));
        assertTrue(answer.contains("c: 9 slots, not in your inventory (contents hidden)"));
    }

    @Test
    void anEmptyListingSaysSo() {
        port.online.add(player);
        String answer = new MyBackpacksTool(port).execute(Map.of(), caller).join();
        assertEquals(10, port.lastLimit);
        assertTrue(answer.startsWith("You own no backpacks yet."));
    }

    @Test
    void theHeldBackpackIsDescribed() {
        port.online.add(player);
        HeldBackpackTool tool = new HeldBackpackTool(port);
        assertEquals("You are not holding a backpack in your main hand.", tool.execute(Map.of(), caller).join());

        port.held = Optional.of(new BackpackSummary("c", 9, false, 0, List.of()));
        assertEquals("The backpack in your hand: c: 9 slots, 0 used", tool.execute(Map.of(), caller).join());
    }

    @Test
    void aFailingServerAnswersWithAnError() {
        port.online.add(player);
        port.failing = true;
        for (AgentTool tool : ownTools()) {
            String answer = tool.execute(Map.of(), caller).join();
            assertTrue(answer.startsWith("Error:"), answer);
            assertFalse(answer.contains("down"));
        }
    }
}
