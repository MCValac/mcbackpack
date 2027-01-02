package io.github.mcvalac.mcbackpack.tools;

import io.github.mcengine.mclibs.api.agent.AgentTool;
import io.github.mcengine.mclibs.api.agent.ToolCaller;
import io.github.mcengine.mclibs.common.agent.ToolArguments;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Changes or deletes the backpack an operator holds. It always waits for a confirmation.
 *
 * @param name        the tool name
 * @param description what it does, for the AI
 * @param schema      its arguments
 * @param change      the change
 * @param port        the server
 */
record HeldBackpackChangeTool(String name, String description, String schema, Change change, BackpackToolPort port)
        implements AgentTool {

    static HeldBackpackChangeTool edit(BackpackToolPort port) {
        return new HeldBackpackChangeTool("mcbackpack_edit_held_backpack",
                "Change the texture or the name of the backpack the caller holds in their main hand. What is left out stays.",
                "{\"type\":\"object\",\"properties\":{\"texture\":{\"type\":\"string\",\"description\":"
                        + "\"Base64 head texture of textures.minecraft.net. Never make one up.\"},"
                        + "\"name\":{\"type\":\"string\",\"description\":\"The new name of the item. & starts a color code.\"}},"
                        + "\"additionalProperties\":false}",
                (player, arguments) -> {
                    String texture = ToolArguments.text(arguments, "texture");
                    String name = ToolArguments.text(arguments, "name");
                    return texture.isEmpty() && name.isEmpty()
                            ? CompletableFuture.completedFuture("Error: Give a texture or a name.")
                            : port.editHeld(player, texture, name);
                }, port);
    }

    static HeldBackpackChangeTool delete(BackpackToolPort port) {
        return new HeldBackpackChangeTool("mcbackpack_delete_held_backpack",
                "Delete the backpack the caller holds in their main hand, for good. One that holds items or has a password "
                        + "is refused unless with_items is true, which destroys the items too. Ask the caller before you set it.",
                "{\"type\":\"object\",\"properties\":{\"with_items\":{\"type\":\"boolean\"}},\"additionalProperties\":false}",
                (player, arguments) -> port.deleteHeld(player,
                        Boolean.parseBoolean(ToolArguments.text(arguments, "with_items"))), port);
    }

    @Override
    public String getName() {
        return name;
    }

    @Override
    public String getDescription() {
        return description;
    }

    @Override
    public String getParametersJsonSchema() {
        return schema;
    }

    @Override
    public List<String> getCategories() {
        return BackpackTools.CATEGORIES;
    }

    @Override
    public String getPermission() {
        return BackpackTools.PERMISSION_PREFIX + name;
    }

    @Override
    public boolean needsConfirmation() {
        return true;
    }

    @Override
    public CompletableFuture<String> execute(Map<String, Object> arguments, ToolCaller caller) {
        return BackpackTools.onlinePlayer(port, caller)
                .thenCompose(player -> player.isEmpty()
                        ? CompletableFuture.completedFuture(BackpackTools.NOT_A_PLAYER)
                        : change.run(player.get(), arguments))
                .exceptionally(error -> "Error: The backpack could not be changed. Nobody may have it open.");
    }

    /** One change of the held backpack. */
    interface Change {
        CompletableFuture<String> run(UUID player, Map<String, Object> arguments);
    }
}
