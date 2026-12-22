package io.github.mcvalac.mcbackpack.tools;

import io.github.mcengine.mclibs.api.agent.AgentTool;
import io.github.mcengine.mclibs.api.agent.ToolCaller;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

/**
 * Describes the backpack in the calling player's main hand. Read-only, for players, and
 * limited to the item the caller is holding; a password-locked backpack's contents stay
 * hidden.
 */
public final class HeldBackpackTool implements AgentTool {

    /** The name the AI calls this tool by. */
    public static final String NAME = "mcbackpack_get_held_backpack";

    private final BackpackToolPort port;

    /**
     * Creates the tool.
     *
     * @param port The server port.
     */
    public HeldBackpackTool(BackpackToolPort port) {
        this.port = port;
    }

    @Override
    public String getName() {
        return NAME;
    }

    @Override
    public String getDescription() {
        return "Describe the backpack the calling player is holding in their main hand: its size and, unless it "
                + "is password-locked, what it holds. Takes no arguments.";
    }

    @Override
    public String getParametersJsonSchema() {
        return "{\"type\":\"object\",\"properties\":{},\"additionalProperties\":false}";
    }

    @Override
    public List<String> getCategories() {
        return BackpackTools.CATEGORIES;
    }

    @Override
    public String getPermission() {
        return BackpackTools.PERMISSION_PREFIX + NAME;
    }

    @Override
    public CompletableFuture<String> execute(Map<String, Object> arguments, ToolCaller caller) {
        return BackpackTools.onlinePlayer(port, caller)
                .thenCompose(player -> player.isEmpty()
                        ? CompletableFuture.completedFuture(BackpackTools.NOT_A_PLAYER)
                        : port.heldBackpack(player.get()).thenApply(HeldBackpackTool::format))
                .exceptionally(ex -> "Error: The backpack in your hand could not be read right now.");
    }

    /**
     * Formats the answer for the AI.
     *
     * @param held The held backpack.
     * @return The answer text.
     */
    static String format(Optional<BackpackSummary> held) {
        if (held == null || held.isEmpty()) {
            return "You are not holding a backpack in your main hand.";
        }
        return "The backpack in your hand: " + BackpackTools.describe(held.get());
    }
}
