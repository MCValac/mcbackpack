---
name: Host Bridges
description: How the bukkit module binds to MCIdentity and MCAgents at runtime and why MCMultiverse and MCRealm are soft dependencies.
tags:
  - agents/domain
  - area/bukkit
related:
  - "[[module-layout]]"
  - "[[plugin-descriptors]]"
source-paths:
  - bukkit/src/main/java/io/github/mcvalac/mcbackpack/bukkit/integration/
  - bukkit/src/main/java/io/github/mcvalac/mcbackpack/bukkit/agents/
updated: 2026-12-04
---

# Host Bridges

`plugin.yml` lists `MCIdentity`, `MCAgents`, `MCMultiverse` and `MCRealm` under
`softdepend`. None of them is required, and none appears in any `build.gradle`.

## MCIdentity

- Lives in `bukkit.integration`. `MCIdentityHook` checks presence, `MCIdentitySupport`
  is the entry point, and the package-private `MCIdentityBridge` does the binding.
- The bridge resolves MCIdentity classes through the MCIdentity plugin's own
  classloader and reads only the profession a player is wearing.
- Every call returns empty when MCIdentity is absent, so MCBackpack runs unchanged.
- Backpacks are always owned by the player account, keyed through `AccountBinding`.

## MCAgents

- Lives in `bukkit.agents`. `MCAgentsBridge` registers the tools from the `tools`
  module through `MCAgentsToolAdapter`, and `BukkitBackpackToolPort` is the server
  port those tools read through.
- Without MCAgents nothing is registered and the rest of the plugin runs normally.

## MCMultiverse and MCRealm

- Listed under `softdepend` only so they enable first when installed.
- They share the `accounts` table that backpack owners are registered in. Its schema
  (`schema/accounts/{dialect}.sql`) is byte-identical in every plugin, so whichever
  plugin creates it first is correct.
