---
name: Project Status
description: Current state of the mcbackpack repository, including implemented capabilities, build and test health, and versions, as last verified.
tags:
  - agents/state
updated: 2026-12-04
---

# Project Status

> [!abstract] Snapshot
> mcbackpack is at `project-version=2.1.0` on `master`. Player-owned backpacks, five storage backends, the shared `accounts` table and read-only MCAgents tools are implemented. No open feature branch is recorded.

## Implemented Capabilities

- Backpacks owned by the player account, keyed by `(account_type, account_uuid)`: complete, see [[0002-own-backpacks-by-player-account]].
- Storage backends `sqlite`, `mysql`, `postgresql`, `mongodb` and `central`: complete, see [[plugin-descriptors#config.yml]].
- Shared `accounts` table with a foreign key from `mcbackpacks`: complete, see [[0004-reference-shared-accounts-table]].
- Read-only MCAgents tools with one permission node each: complete, see [[host-bridges#MCAgents]].
- Worn-profession lookup through MCIdentity: complete, see [[host-bridges#MCIdentity]].
- Universal jar for SpigotMC, PaperMC and FoliaMC: complete, see [[module-layout]].

## Build and Test Health

| Check | Command | Last Result | Verified |
|---|---|---|---|
| Build and unit tests | `./gradlew build` | not run (the Java 25 toolchain could not be downloaded in this environment) | 2026-12-04 |

## Versions and Environment

- `project-version=2.1.0` in `gradle.properties`.
- Convention plugin `io.github.mcengine.build-logic` `0.1.0` in `build.gradle`; Java 25 toolchain from it.
- Minecraft API 26.3: `spigot-api 26.3-R0.1-SNAPSHOT` in `bukkit/build.gradle`, `folia-api 26.3.build.5-alpha` in `platforms/engine/build.gradle`.
- Runtime libraries in `plugin.yml`: `HikariCP 7.0.2`, `gson 2.14.0`, `sqlite-jdbc 3.53.0.0`, `postgresql 42.7.11`, `mongodb-driver-sync 5.7.0`; tests use JUnit `6.1.0`.

## Last Change

- [[2026-12-04-update-agent-docs|2026-12-04 Update Agent Docs]]
