---
name: Module Layout and Boundaries
description: The eight mcbackpack Gradle modules, what each holds and may depend on, and which ones publish.
tags:
  - agents/domain
  - area/architecture
related:
  - "[[host-bridges]]"
  - "[[gradle-build]]"
  - "[[plugin-descriptors]]"
source-paths:
  - api/
  - common/
  - tools/
  - bukkit/
  - platforms/
updated: 2026-12-04
---

# Module Layout and Boundaries

All modules share the group `io.github.mcvalac`, the base package
`io.github.mcvalac.mcbackpack` and the single `project-version`. Sibling modules are
wired with `project(':name')` references, never with published coordinates.

## Modules

| Module | Path | Publishes | Holds |
|---|---|---|---|
| api | `api/` | yes | Interfaces and data models only: `IMCBackpackProvider`, `api.db.IMCBackpackDB`, `api.model.BackpackData`, `api.model.Account`. |
| common | `common/` | yes | `MCBackpackProvider`, `common.account.PlayerAccounts`, the backends in `common.db.*` (SQLite, MySQL, PostgreSQL, MongoDB, shared SQL helpers in `common.db.sql`) and the central REST client in `common.central`. |
| tools | `tools/` | yes | Pure Java MCAgents AI tools (`MyBackpacksTool`, `HeldBackpackTool`) and `MCAgentsToolAdapter`, which presents them to MCAgents by reflection. |
| bukkit | `bukkit/` | yes | Shared Bukkit implementation on the plain Spigot API: `AbstractMCBackpackPlugin`, commands, listeners, managers, the tab completer, utilities, the `bukkit.scheduler` abstraction, `bukkit.integration` (MCIdentity, account binding) and `bukkit.agents` (MCAgents). |
| spigotmc | `platforms/spigotmc/` | no | Entry point extending `AbstractMCBackpackPlugin`. Thin jar `MCBackpackSpigotMC`. |
| papermc | `platforms/papermc/` | no | Entry point extending `AbstractMCBackpackPlugin`. Thin jar `MCBackpackPaperMC`. |
| foliamc | `platforms/foliamc/` | no | Entry point and `FoliaPlatformScheduler`. Thin jar `MCBackpackFoliaMC`. |
| engine | `platforms/engine/` | no | `MCBackpackEnginePlugin` detects SpigotMC, PaperMC or Folia at enable time and installs the matching scheduler. Shades the shared modules once and bundles the thin platform jars into `MCBackpack`, the only distributed jar. Compiles against the Folia API. |

## Boundaries

- `api` and `common` stay pure Java and expose async work as `CompletableFuture`.
- `api` holds only interfaces and data models.
- `common` holds storage and account keys. No platform type.
- `bukkit` compiles against `spigot-api` only and never names a Paper or Folia API.
- Platform modules only supply an entry point and their `PlatformScheduler`. The
  shared modules are `compileOnly` there, so each thin jar keeps only its own classes.
- Bukkit code schedules through `bukkit.scheduler.Schedulers`, never through a
  platform scheduler directly.
- Other plugins are bound at runtime, never declared in a `build.gradle`. See
  [[host-bridges|Host Bridges]].

## Build and publishing

- The root build applies the MCEngine convention plugin
  `io.github.mcengine.build-logic`, resolved from GitHub Packages in
  `settings.gradle`. That is the only authenticated repository; see
  [[github-credentials|GitHub Credentials]].
- The convention plugin publishes `api`, `common` and `bukkit` to the
  `MCValac/mcbackpack` GitHub Packages repository; `tools` is added through
  `publishedModules` in the root `build.gradle`.
- Platform modules are never published.
