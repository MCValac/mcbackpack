---
name: Module Layout and Boundaries
description: The five mcbackpack Gradle modules, what each holds and may depend on, and which ones publish.
tags:
  - agents/domain
  - area/architecture
related:
  - "[[host-bridges]]"
  - "[[gradle-build]]"
  - "[[plugin-descriptors]]"
  - "[[platform-scheduling]]"
source-paths:
  - api/
  - common/
  - tools/
  - bukkit/
  - platforms/
updated: 2026-12-24
---

# Module Layout and Boundaries

All modules share the group `io.github.mcvalac`, the base package
`io.github.mcvalac.mcbackpack` and the single `project-version`. Sibling modules are
wired with `project(':name')` references, never with published coordinates.

## Modules

| Module | Path | Publishes | Holds |
|---|---|---|---|
| api | `api/` | yes | Interfaces and data models only: `api.db.IMCBackpackDB`, `api.model.BackpackData`. |
| common | `common/` | yes | `MCBackpackProvider` (the one API file, [[0006-one-api-file]]), `common.db.TrackedBackpackDB`, the backends in `common.db.*` (`sql.AbstractSqlBackpackDB` with one `SqlDialect` per database behind SQLite, MySQL and PostgreSQL; MongoDB), `common.security.PasswordHasher` and the central REST backend in `common.central`. |
| tools | `tools/` | yes | Pure Java AI tools (`MyBackpacksTool`, `HeldBackpackTool`) on the MCLibs `AgentTool` contract, and `BackpackToolPort`, what they read from the server. |
| bukkit | `bukkit/` | yes | The plugin on every server, on the plain Spigot API: `MCBackpackLifecycle`, `BackpackDatabases`, commands, listeners, managers, the tab completer, `bukkit.session` (open backpacks, see [[backpack-sessions]]), `bukkit.item` (item keys and edits), `bukkit.util`, `bukkit.integration` (MCIdentity) and `bukkit.agents` (the tools' server port). |
| engine | `platforms/engine/` | no | `plugin.yml` and `config.yml`, no Java but `PluginDescriptorTest`. Shades the other modules into `MCBackpack-{version}.jar`, the only distributed jar. |

## Boundaries

- `api` and `common` stay pure Java and expose async work as `CompletableFuture`.
- `api` holds only interfaces and data models.
- `common` holds storage. No platform type.
- `bukkit` compiles against `spigot-api` only and never names a Paper or Folia API.
- Code schedules through the MCLibs `PlatformScheduler`; see [[platform-scheduling|Platform Scheduling]].
- Code other MCEngine family plugins also need comes from MCLibs, `compileOnly` and never
  shaded; see [[0005-shared-code-from-mclibs]]. No other plugin is declared in a
  `build.gradle`; see [[host-bridges|Host Bridges]].

## Build and publishing

- The root build applies the MCEngine convention plugin `io.github.mcengine.build-logic`; see
  [[gradle-build|Gradle Build]].
- The convention plugin publishes `api`, `common` and `bukkit` to the
  `MCValac/mcbackpack` GitHub Packages repository; `tools` is added through
  `publishedModules` in the root `build.gradle`.
- `platforms/engine` is never published.
