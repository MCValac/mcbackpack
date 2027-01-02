---
name: Host Bridges
description: How MCBackpack reaches MCLibs, MCAgents and MCIdentityProfessions, and why MCMultiverse and MCRealm are soft dependencies.
tags:
  - agents/domain
  - area/bukkit
related:
  - "[[module-layout]]"
  - "[[plugin-descriptors]]"
source-paths:
  - bukkit/src/main/java/io/github/mcvalac/mcbackpack/bukkit/integration/
  - bukkit/src/main/java/io/github/mcvalac/mcbackpack/bukkit/agents/
updated: 2027-01-01
---

# Host Bridges

`plugin.yml` lists `MCLibs` under `depend`, and `MCIdentityProfessions`, `MCAgents`, `MCMultiverse`
and `MCRealm` under `softdepend`. Only MCLibs is required, and only MCLibs appears in a
build file; see [[0005-shared-code-from-mclibs]].

## MCIdentityProfessions

- Lives in `bukkit.integration`. `MCIdentityHook` checks presence, `MCIdentitySupport`
  is the entry point, and the package-private `MCIdentityBridge` does the binding.
- The bridge resolves MCIdentityProfessions classes through the MCIdentityProfessions plugin's own
  classloader, takes `MCIdentityProfessionsProvider` from Bukkit's services manager, and calls only
  `Optional<String> getActiveProfession(UUID)`. It needs MCIdentityProfessions 0.1.0 or newer.
- Every call returns empty when MCIdentityProfessions is absent, so MCBackpack runs unchanged.
- Nothing in this repository calls it. It is documented in `wiki/api.md` for add-ons, so
  keep it.
- Backpacks are always owned by the player account, `Account.player(uuid)`.

## MCAgents

- `MCBackpackLifecycle` registers the category and the tools of the `tools` module through the
  MCLibs `AgentServices`, which finds the `AgentService` a running MCAgents registered.
- `bukkit.agents.BukkitBackpackToolPort` is the server port those tools read through.
- Without MCAgents nothing is registered and the rest of the plugin runs normally.

## Items by name

- `BackpackItems` offers new backpacks as `mcbackpack:backpack_9` to `mcbackpack:backpack_54` through `PluginItemLookup` of MCLibs. Another plugin, such as MCPass, stores that item as a reward.
- A used backpack (one with `backpack_uuid`) is unique: its copies would open the same contents.

## MCMultiverse and MCRealm

- Listed under `softdepend` only so they enable first when installed.
- They share the `accounts` table that backpack owners are registered in. MCLibs
  holds its schema, so whichever plugin creates it first is correct.
