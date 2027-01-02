package io.github.mcvalac.mcbackpack.tools;

import io.github.mcengine.mclibs.api.agent.AgentTool;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Locks the permission nodes servers have already granted. */
class ToolPermissionTest {

    @Test
    void theNodesNeverChange() {
        assertEquals(List.of("mcbackpack.tool.mcbackpack_list_my_backpacks", "mcbackpack.tool.mcbackpack_get_held_backpack",
                        "mcbackpack.tool.mcbackpack_give_backpack", "mcbackpack.tool.mcbackpack_edit_held_backpack",
                        "mcbackpack.tool.mcbackpack_delete_held_backpack"),
                BackpackTools.all(new FakePort()).stream().map(AgentTool::getPermission).toList());
    }
}
