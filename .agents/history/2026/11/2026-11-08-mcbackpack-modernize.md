---
name: 2026-11-08 MCBackpack Modernization
description: Task record for bringing MCBackpack up to the MCAgents baseline with MCAgents tools and account keys, released as 1.3.0
tags:
  - agents/history
  - area/backpack
date: 2026-11-08
related:
  - "[[gradle-build]]"
  - "[[release-workflows]]"
---

# 2026-11-08 MCBackpack Modernization

**Status:** done

## Goal

MCBackpack builds, ships and integrates the same way as the rest of the plugin family,
so it can be released from a `release/{version}` branch and used by MCAgents and
MCIdentity without either being required.

## Objective

* The build applies `io.github.mcengine.build-logic` 0.1.0 and compiles against
  Minecraft 26.3 (Spigot, Paper, Folia), Java 25, like `MCPaimon/mcagents`.
* `.github/workflows/publish.yml` and `release.yml` call `MCEngine/actions`.
* A `tools` module registers read-only MCAgents tools by reflection when MCAgents is
  installed (`softdepend`).
* Every backpack records the account that owns it as `account_type` + `account_uuid`,
  the key `MCClauneck/mceconomy` uses: `identity` + the active identity when MCIdentity
  is bound, `player` + the player UUID otherwise. Existing tables gain the columns in
  place; existing rows are claimed by the next account that opens them.
* The release ships as 1.3.0, with Publish and Release green.

## Detail

* Access to a backpack does not change: the owner is recorded, never enforced, so an
  item handed to another player still opens for them.
* The `IMCBackpackDB` and `IMCBackpackProvider` additions are default methods, so a
  third-party backend written against 1.2.0 still compiles.
* MCIdentity and MCAgents stay out of the build: both are bound through their own
  class loaders.

## Tasks

| # | Title | Scope | Branch |
|---|---|---|---|
| 1 | Task record | This file, `.agents/plans/` ignored | `plan/mcbackpack-modernize` |
| 2 | Shared build | Convention plugin, Minecraft 26.3, JUnit | `build/gradle-plugin` |
| 3 | Workflows | Publish and Release callers of MCEngine/actions | `ci/release-workflows` |
| 4 | Account keys | `account_type`/`account_uuid` on every backend, MCIdentity or player | `feat/account-owner` |
| 5 | MCAgents tools | `tools` module, reflective bridge, softdepend | `feat/mcagents-tools` |
| 6 | Release | Version 1.3.0 and its changelog | `release/1.3.0` |

Task 4 comes before task 5 because the tools list the caller's own backpacks by
account.

## Progress

### Task 1 — plan/mcbackpack-modernize

Record written; `.agents/plans/` added to `.gitignore`.

### Task 2 — build/gradle-plugin

The root `build.gradle` is now the `io.github.mcengine.build-logic` 0.1.0 plugin block,
resolved through `settings.gradle` `pluginManagement` from
`maven.pkg.github.com/MCEngine/gradle-plugin`; `pomUrl` and `developerUrl` keep the
1.2.0 POM values. Shadow is applied without a version. Spigot, Paper and Folia APIs move
from 26.1.2 to 26.3. POM names become `mcbackpack-{module}`, matching the artifactIds.
The engine jar still builds with the same 80 entries.

### Task 3 — ci/release-workflows

`.github/workflows/publish.yml` and `release.yml` added, the same thin callers of
`MCEngine/actions/.github/workflows/{publish,release}.yml@master` that MCAgents uses.
Publish runs only when a `release/{version}` PR merges; Release follows it and attaches
`MCBackpack-{version}.jar`. Documented in `wiki/environment.md` §2.

### Task 4 — feat/account-owner

`api.model.Account(type, uuid)` and default `create(..., Account)`, `claim`,
`listByAccount` on `IMCBackpackDB` and `IMCBackpackProvider`; `BackpackData#getOwner()`.
SQLite, MySQL and PostgreSQL share `common.db.sql.BackpackAccountColumns`, which adds
`account_type VARCHAR(50)`, `account_uuid VARCHAR(36)` and `idx_mcbackpacks_account` in
place through JDBC metadata. MongoDB stores the same two fields; Central sends them and
calls `PUT /v1/backpacks/{uuid}/owner` and `GET /v1/accounts/{type}/{uuid}/backpacks`
(404 reads as nothing). `common.account.PlayerAccounts` resolves `identity` when
MCIdentity is bound, `player` otherwise or on any failure; `bukkit.integration.AccountBinding`
picks it on enable. Creation records the owner; opening an unowned backpack claims it.
SQLite migration and resolver tests pass. Task 5 uses `getAccounts()` and `listByAccount`.

### Task 5 — feat/mcagents-tools

New pure-Java `tools` module (published as `mcbackpack-tools`) with
`mcbackpack_list_my_backpacks` and `mcbackpack_get_held_backpack`, read-only and
caller-own-data, filed under the `mcbackpack` category. `MCAgentsToolAdapter`,
`PluginTool`, `ToolCaller` follow the MCStory/MCAgents convention (reflective `AITool`
proxy). `bukkit.agents.MCAgentsBridge` registers them on enable; `BukkitBackpackToolPort`
decodes items on the player's thread and hides locked contents. `softdepend` is now
`[MCIdentity, MCAgents]` in all four `plugin.yml` files. Documented in `wiki/tools.md`.

### Task 6 — release/1.3.0

`project-version` 1.2.0 → 1.3.0 (minor: new owner columns, tools and API default
methods, nothing removed); `wiki/logs/1/3/0/CHANGELOG.md` written; API guide
coordinates moved to 1.3.0. Ships when this branch's PR merges into `master`.
