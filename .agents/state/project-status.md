---
name: Project Status
description: Current state of the mcbackpack repository, including implemented capabilities, build and test health, and versions, as last verified.
tags:
  - agents/state
updated: 2027-01-01
---

# Project Status

> [!abstract] Snapshot
> mcbackpack builds MCBackpack `4.12.0`, player-owned backpacks with one universal jar for SpigotMC, PaperMC and Folia. It needs the MCLibs plugin.

## Implemented Capabilities

- Seven published skills under `skills/`: complete.
- One API file, `MCBackpackProvider`, registered with Bukkit's services manager: complete, see [[0006-one-api-file]].
- Backpacks owned by the player account, keyed by `(account_type, account_uuid)`: complete, see [[0002-own-backpacks-by-player-account]].
- Storage backends `sqlite`, `mysql`, `postgresql`, `mongodb` and `central`: complete, see [[plugin-descriptors#Settings]]. `central` needs a `MCEngine/server-axum` with the lock routes, newer than 1.0.0, see [[0007-central-routes-under-api-mcbackpack]].
- Shared `accounts` table with a foreign key from `mcbackpacks`: complete, see [[0004-reference-shared-accounts-table]].
- Read-only MCAgents tools with one permission node each: complete, see [[host-bridges#MCAgents]].
- Worn-profession lookup through MCIdentityProfessions: complete, see [[host-bridges#MCIdentityProfessions]].
- Backpacks locked in the storage while open, with contents kept until they are stored, in the local database of MCLibs: complete, see [[backpack-sessions]].
- Passwords typed in chat, with a limit for wrong ones: complete, see [[backpack-sessions#Passwords]].
- Universal jar for SpigotMC, PaperMC and FoliaMC: complete, see [[module-layout]].
- `/bp version check` and one check after every server start, through `PluginVersions` of MCLibs.
- `/bp ask` and `/bp chat`, and settings in the database of MCLibs: complete, see [[0010-settings-from-mclibs]]
- `/bp log`, and every change in the event and audit log of MCLibs: complete, see [[2026-12-28-event-and-audit-log]]

## Build and Test Health

| Check | Command | Last Result | Verified |
|---|---|---|---|
| Build and unit tests | `./gradlew build` | not run with Gradle on Java 25 since the 4.9.0 change | 2027-01-01 |

## Versions and Environment

- `project-version=4.12.0` in `gradle.properties`.
- Convention plugin `io.github.mcengine.build-logic` `0.6.0` in `build.gradle`; Java 25 toolchain from it.
- Minecraft API 26.4, chosen by the convention plugin, and MCLibs `0.15.0` (`compileOnly`, `depend`), see [[0005-shared-code-from-mclibs]].
- HikariCP and the database drivers come from MCLibs `0.15.0`, and Gson from the server.

## Last Change

- [[2027-01-02-held-backpack-tools|Held Backpack Tools]]
- [[2027-01-01-professions-add-on|Worn Profession from MCIdentityProfessions]]
