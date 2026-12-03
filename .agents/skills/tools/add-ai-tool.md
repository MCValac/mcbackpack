---
name: Add an AI Tool
description: Add a read-only MCAgents AI tool to the tools module with its port method and permission node.
---

# Add an AI Tool

How the tools reach MCAgents is in [Plugin Integrations](../../architecture/integrations.md).

## Steps

1. **Write the tool.** Create `tools/src/main/java/io/github/mcvalac/mcbackpack/tools/{Name}Tool.java`
   implementing `PluginTool`, modelled on `HeldBackpackTool`. Name it `mcbackpack_...`,
   return `BackpackTools.CATEGORIES`, read arguments through `Arguments`, and gate the
   read on `BackpackTools.onlinePlayer`, answering `BackpackTools.NOT_A_PLAYER` otherwise.
   Never take a player or account argument.
2. **Need other data?** Add the read to `BackpackToolPort`, implement it in
   `bukkit/agents/BukkitBackpackToolPort`, and add it to the test `FakePort`.
3. **Register it.** Add the tool to `BackpackTools.all`, which
   `AbstractMCBackpackPlugin` hands to `MCAgentsBridge.register`.
4. **Permission node.** The node is `PluginTool.PERMISSION_PREFIX` plus the tool name.
   Declare it under `permissions:` and as a child of `mcbackpack.tool.*` in all four
   `plugin.yml` files.
5. **Test.** Add cases to `BackpackToolsTest`, including the not-a-player refusal.
6. **Docs.** Add the tool to the tool and permission tables in `wiki/tools.md`, and to
   the `tools` row in [Module Structure and Boundaries](../../architecture/structure.md).
