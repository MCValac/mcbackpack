package io.github.mcvalac.mcbackpack.tools;

import io.github.mcengine.mclibs.api.agent.AgentTool;
import io.github.mcengine.mclibs.api.agent.ToolCaller;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * The MCBackpack tool set: its MCAgents category, the tools, and the caller check every
 * tool shares.
 */
public final class BackpackTools {

    /** The MCAgents category every MCBackpack tool is filed under. */
    public static final String CATEGORY_ID = "mcbackpack";

    /** What the category holds, as shown to the AI. */
    public static final String CATEGORY_DESCRIPTION =
            "The calling player's own MCBackpack backpacks: which ones they own and what the one in their hand holds. Operators give, change and delete them.";

    /** The start of every tool's permission node; the tool name follows. */
    static final String PERMISSION_PREFIX = "mcbackpack.tool.";

    /** The answer given to any caller that is not an online player. */
    static final String NOT_A_PLAYER = "Error: This tool is only available to an in-game player.";

    /** The categories every tool is listed under. */
    static final List<String> CATEGORIES = List.of(CATEGORY_ID);

    private BackpackTools() {
    }

    /**
     * Builds every tool, for registration with MCAgents.
     *
     * @param port The server port.
     * @return The tools.
     */
    public static List<AgentTool> all(BackpackToolPort port) {
        return List.of(new MyBackpacksTool(port), new HeldBackpackTool(port), new GiveBackpackTool(port),
                HeldBackpackChangeTool.edit(port), HeldBackpackChangeTool.delete(port));
    }

    /**
     * Resolves the caller to an online player.
     *
     * @param port   The server port.
     * @param caller The caller.
     * @return A future holding the player's UUID, or empty when the caller is not an online
     *         player.
     */
    static CompletableFuture<Optional<UUID>> onlinePlayer(BackpackToolPort port, ToolCaller caller) {
        if (caller == null || caller.playerUuid().isEmpty()) {
            return CompletableFuture.completedFuture(Optional.empty());
        }
        UUID uuid = caller.playerUuid().get();
        return port.isOnlinePlayer(uuid)
                .thenApply(online -> Boolean.TRUE.equals(online) ? Optional.of(uuid) : Optional.<UUID>empty());
    }

    /**
     * Describes one backpack for the AI.
     *
     * @param summary The backpack.
     * @return One line, plus an item line per item type when it is unlocked.
     */
    public static String describe(BackpackSummary summary) {
        StringBuilder out = new StringBuilder(summary.uuid()).append(": ").append(summary.size()).append(" slots");
        if (summary.locked()) {
            return out.append(", locked with a password (contents hidden)").toString();
        }
        if (summary.usedSlots() == BackpackSummary.HIDDEN) {
            return out.append(", not in your inventory (contents hidden)").toString();
        }
        out.append(", ").append(summary.usedSlots()).append(" used");
        for (String item : summary.items()) {
            out.append("\n    ").append(item);
        }
        return out.toString();
    }
}
