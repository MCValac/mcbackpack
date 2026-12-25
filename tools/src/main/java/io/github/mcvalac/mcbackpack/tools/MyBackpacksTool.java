package io.github.mcvalac.mcbackpack.tools;

import io.github.mcengine.mclibs.api.agent.AgentTool;
import io.github.mcengine.mclibs.api.agent.ToolCaller;
import io.github.mcengine.mclibs.common.agent.ToolArguments;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * Lists the backpacks the calling player's account owns. Read-only, for players, and limited
 * to the caller's own data: no argument names another player.
 */
public final class MyBackpacksTool implements AgentTool {

    /** The name the AI calls this tool by. */
    public static final String NAME = "mcbackpack_list_my_backpacks";

    /** The most backpacks one call lists. */
    static final int MAX_LIMIT = 20;

    private final BackpackToolPort port;

    /**
     * Creates the tool.
     *
     * @param port The server port.
     */
    public MyBackpacksTool(BackpackToolPort port) {
        this.port = port;
    }

    @Override
    public String getName() {
        return NAME;
    }

    @Override
    public String getDescription() {
        return "List the backpacks the calling player owns, "
                + "oldest first, with each one's size and, if they carry it and it is not password-locked, what it holds. "
                + "Only ever reads the caller's own backpacks.";
    }

    @Override
    public String getParametersJsonSchema() {
        return "{\"type\":\"object\",\"properties\":{\"limit\":{\"type\":\"integer\",\"minimum\":1,\"maximum\":"
                + MAX_LIMIT + ",\"description\":\"How many backpacks to list, at most " + MAX_LIMIT
                + ". Defaults to 10.\"}},\"additionalProperties\":false}";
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
        int limit = ToolArguments.integer(arguments, "limit", 10, 1, MAX_LIMIT);
        return BackpackTools.onlinePlayer(port, caller)
                .thenCompose(player -> player.isEmpty()
                        ? CompletableFuture.completedFuture(BackpackTools.NOT_A_PLAYER)
                        : port.ownedBackpacks(player.get(), limit).thenApply(MyBackpacksTool::format))
                .exceptionally(ex -> "Error: Your backpacks could not be read right now.");
    }

    /**
     * Formats the listing for the AI.
     *
     * @param backpacks The backpacks.
     * @return The answer text.
     */
    static String format(List<BackpackSummary> backpacks) {
        if (backpacks == null || backpacks.isEmpty()) {
            return "You own no backpacks yet. A backpack is recorded as yours when you first use it.";
        }
        StringBuilder out = new StringBuilder("Your backpacks (" + backpacks.size() + "):");
        for (BackpackSummary backpack : backpacks) {
            out.append("\n- ").append(BackpackTools.describe(backpack));
        }
        return out.toString();
    }
}
