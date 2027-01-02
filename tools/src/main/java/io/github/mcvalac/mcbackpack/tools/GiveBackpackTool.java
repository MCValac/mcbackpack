package io.github.mcvalac.mcbackpack.tools;

import io.github.mcengine.mclibs.api.agent.AgentTool;
import io.github.mcengine.mclibs.api.agent.ToolCaller;
import io.github.mcengine.mclibs.common.agent.ToolArguments;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/** Gives a player a backpack. It is an operator's tool, and also a reward another plugin can store. */
record GiveBackpackTool(BackpackToolPort port) implements AgentTool {

    static final String NAME = "mcbackpack_give_backpack";

    @Override
    public String getName() {
        return NAME;
    }

    @Override
    public String getDescription() {
        return "Give an online player a new backpack.";
    }

    @Override
    public String getParametersJsonSchema() {
        return "{\"type\":\"object\",\"properties\":{"
                + "\"player\":{\"type\":\"string\",\"description\":\"The name of an online player\"},"
                + "\"size\":{\"type\":\"integer\",\"description\":\"Slots, a multiple of 9 from 9 to 54, 27 when left out\"}},"
                + "\"required\":[\"player\"],\"additionalProperties\":false}";
    }

    @Override
    public List<String> getCategories() {
        return List.of(BackpackTools.CATEGORY_ID, REWARD_CATEGORY);
    }

    @Override
    public String getPermission() {
        return BackpackTools.PERMISSION_PREFIX + NAME;
    }

    @Override
    public boolean needsConfirmation() {
        return true;
    }

    @Override
    public CompletableFuture<String> execute(Map<String, Object> arguments, ToolCaller caller) {
        return port.give(ToolArguments.text(arguments, "player"),
                        ToolArguments.integer(arguments, "size", 27, 0, Integer.MAX_VALUE))
                .exceptionally(error -> "Error: The backpack could not be given.");
    }
}
