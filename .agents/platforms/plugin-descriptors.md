---
name: Plugin Descriptors
description: The plugin.yml and config.yml files of the four platform modules and what must stay in step across them.
tags:
  - agents/domain
  - area/platforms
related:
  - "[[host-bridges]]"
  - "[[papermc-concurrency]]"
  - "[[foliamc-concurrency]]"
source-paths:
  - platforms/engine/src/main/resources/
  - platforms/spigotmc/src/main/resources/
  - platforms/papermc/src/main/resources/
  - platforms/foliamc/src/main/resources/
updated: 2026-12-04
---

# Plugin Descriptors

Each of `platforms/engine`, `platforms/spigotmc`, `platforms/papermc` and `platforms/foliamc` holds its own `plugin.yml` and `config.yml` under `src/main/resources/`. Only the engine jar is distributed.

## plugin.yml

- `version: ${version}` is expanded from `project-version`.
- `softdepend: [MCIdentity, MCAgents, MCMultiverse, MCRealm]`; see [[host-bridges]].
- Command `bp` with alias `backpack`.
- Permissions: `mcbackpack.create`, `mcbackpack.texture`, `mcbackpack.get` (default `op`), and one node per AI tool, `mcbackpack.tool.{tool_name}`, as children of `mcbackpack.tool.*`.
- `libraries:` lists the runtime-downloaded drivers (`HikariCP`, `gson`, `sqlite-jdbc`, `postgresql`, `mongodb-driver-sync`).

## config.yml

- `enable` (default `false`), `database.type` (default `sqlite`) with `database.sqlite`, `mysql`, `postgresql` and `mongodb` blocks, and `central_server` (`url`, `token`).

## Rules and Invariants

- A new permission node, command, driver or config block goes into all four descriptors. ^descriptor-sync
- The `plugin.yml` files are not identical (each names its own entry point); keep the permissions, `softdepend` and `libraries:` blocks aligned.
