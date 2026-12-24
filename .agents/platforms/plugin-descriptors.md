---
name: Plugin Descriptors
description: The plugin.yml and config.yml files of the universal jar.
tags:
  - agents/domain
  - area/platforms
related:
  - "[[host-bridges]]"
  - "[[module-layout]]"
source-paths:
  - platforms/engine/src/main/resources/
updated: 2026-12-24
---

# Plugin Descriptors

`platforms/engine/src/main/resources/` holds the one `plugin.yml` and the one `config.yml`.

## plugin.yml

- `version: ${version}` is expanded from `project-version`.
- `main` is `io.github.mcvalac.mcbackpack.bukkit.MCBackpackPlugin`.
- `depend: [MCLibs]` and `softdepend: [MCIdentity, MCAgents, MCMultiverse, MCRealm]`; see [[host-bridges]].
- Command `bp` with alias `backpack`.
- Permissions: `mcbackpack.create`, `mcbackpack.texture`, `mcbackpack.get` (default `op`), and one node per AI tool, `mcbackpack.tool.{tool_name}`, as children of `mcbackpack.tool.*`.
- `libraries:` lists the runtime-downloaded drivers (`HikariCP`, `gson`, `sqlite-jdbc`, `postgresql`, `mongodb-driver-sync`).

## config.yml

- `enable` (default `false`), `database.type` (default `sqlite`) with `database.sqlite`, `mysql`, `postgresql` and `mongodb` blocks, and `central_server` (`url`, `token`, `timeout_seconds`). The token is the `MCCENTRAL_SERVER_API_KEY` of `MCEngine/server-axum` 1.0.0 or newer.

## Rules and Invariants

- A literal `$` in `plugin.yml` is written `\$`, because the build expands the file.
