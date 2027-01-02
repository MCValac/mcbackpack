---
name: Plugin Descriptors
description: The plugin.yml of the universal jar and the default settings.
tags:
  - agents/domain
  - area/platforms
related:
  - "[[host-bridges]]"
  - "[[module-layout]]"
source-paths:
  - bukkit/src/main/resources/
  - bukkit/src/main/java/io/github/mcvalac/mcbackpack/bukkit/DefaultSettings.java
updated: 2027-01-01
---

# Plugin Descriptors

`bukkit/src/main/resources/` holds the one `plugin.yml`.

## plugin.yml

- `version: ${version}` is expanded from `project-version`.
- `main` is `io.github.mcvalac.mcbackpack.bukkit.MCBackpackPlugin`.
- `depend: [MCLibs]` and `softdepend: [MCIdentityProfessions, MCAgents, MCMultiverse, MCRealm]`; see [[host-bridges]].
- Command `bp` with alias `backpack`. Its `permission:` lists every command node, because any one of them is enough, and its `usage` names no subcommand, because the server prints it to everyone.
- Permissions: `mcbackpack.create`, `mcbackpack.texture`, `mcbackpack.get`, `mcbackpack.give` (default `op`), `mcbackpack.setpwd`, `mcbackpack.changepwd`, `mcbackpack.deletepwd` (default `true`), and one node per AI tool, `mcbackpack.tool.{tool_name}`, as children of `mcbackpack.tool.*`; an operator tool (`mcbackpack_give_backpack`) defaults to `op` and is not a child.
- There is no `libraries:` block: MCLibs provides HikariCP and the database drivers, and the server Gson.

## Settings

`DefaultSettings.YAML` in `bukkit` holds the default of every setting.

- `database.type` (default `sqlite`) with `database.sqlite`, `mysql`, `postgresql` and `mongodb` blocks (`ssl` in `mysql` and `postgresql`: `false` encrypts when the server can, `true` also checks the certificate), and `central_server` (`url`, `token`, `timeout_seconds`). The token is an issued `mcc_` key of `MCEngine/server-axum`, or its master key `MCCENTRAL_SERVER_API_KEY`. MCLibs refuses an `http` address of another machine.

## Rules and Invariants

- A literal `$` in `plugin.yml` is written `\$`, because the build expands the file.
