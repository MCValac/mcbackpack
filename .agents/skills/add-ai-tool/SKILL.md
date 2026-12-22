---
name: add-ai-tool
description: Add a read-only MCAgents AI tool to the tools module with its port method and permission node. Use when a new MCAgents tool is added.
metadata:
  tags: agents/skill area/tools
  related: "host-bridges module-layout plugin-descriptors"
  updated: "2026-12-22"
---

# Add an AI Tool

How the tools reach MCAgents is in [[host-bridges|Host Bridges]].

## When to Use

- A new MCAgents tool is added to `tools`.

## Steps

1. **Write the tool.** Create `tools/src/main/java/io/github/mcvalac/mcbackpack/tools/{Name}Tool.java`
   implementing the MCLibs `AgentTool`, modelled on `HeldBackpackTool`. Name it `mcbackpack_...`,
   return `BackpackTools.CATEGORIES`, read arguments through the MCLibs `ToolArguments`, and gate the
   read on `BackpackTools.onlinePlayer`, answering `BackpackTools.NOT_A_PLAYER` otherwise.
   Never take a player or account argument.
2. **Need other data?** Add the read to `BackpackToolPort`, implement it in
   `bukkit/agents/BukkitBackpackToolPort`, and add it to the test `FakePort`.
3. **Register it.** Add the tool to `BackpackTools.all`, which
   `MCBackpackPlugin` registers with MCAgents.
4. **Permission node.** Return `BackpackTools.PERMISSION_PREFIX` plus the tool name from `getPermission`.
   Declare it under `permissions:` and as a child of `mcbackpack.tool.*` in
   `platforms/engine/src/main/resources/plugin.yml`.
5. **Test.** Add cases to `BackpackToolsTest`, including the not-a-player refusal, and
   the node to `ToolPermissionTest`.
6. **Docs.** Add the tool to the tool and permission tables in `wiki/tools.md`, and to
   the `tools` row in [[module-layout|Module Layout and Boundaries]].

## Verification

- Run the build from [Build and Test](../build-and-test/SKILL.md) and confirm it passes.
