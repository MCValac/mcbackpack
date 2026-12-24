---
name: add-ai-tool
description: Add a read-only MCAgents AI tool to the tools module with its port method and permission node. Use when a new MCAgents tool is added.
metadata:
  tags: agents/skill area/tools
  related: "host-bridges module-layout"
  updated: "2026-12-24"
---

# Add an AI Tool

The `tools` module is pure Java. `MCBackpackLifecycle` registers `BackpackTools.all` with MCAgents through the MCLibs `AgentServices`. Tools only read, and only the caller's own backpacks.

## When to Use

- A new MCAgents tool is added to `tools`.

## Steps

1. Create `tools/src/main/java/io/github/mcvalac/mcbackpack/tools/{Name}Tool.java` implementing the MCLibs `AgentTool`, modelled on `HeldBackpackTool`. Name it `mcbackpack_...`, return `BackpackTools.CATEGORIES`, read arguments through the MCLibs `ToolArguments`, and gate the read on `BackpackTools.onlinePlayer`, answering `BackpackTools.NOT_A_PLAYER` otherwise. Never take a player or account argument.
2. Need other data? Add the read to `BackpackToolPort`, implement it in `bukkit/.../bukkit/agents/BukkitBackpackToolPort` (storage through `MCBackpackProvider`, player and item work on the player's scheduler), and add it to the test `FakePort`.
3. Add the tool to `BackpackTools.all`.
4. Return `BackpackTools.PERMISSION_PREFIX` plus the tool name from `getPermission`. Declare the node under `permissions:` and as a child of `mcbackpack.tool.*` in `platforms/engine/src/main/resources/plugin.yml`.
5. Add cases to `BackpackToolsTest`, including the not-a-player refusal, and the node to `ToolPermissionTest`.
6. Add the tool to the tool and permission tables in `wiki/tools.md`, and to the `tools` row in `.agents/architecture/module-layout.md`.

## Verification

- Export `GITHUB_ACTOR` and a `GITHUB_TOKEN` with `read:packages`, run `./gradlew build` and confirm `BUILD SUCCESSFUL`.
