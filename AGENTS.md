---
name: Agent Entry File
description: Entry point for AI agents working in mcbackpack. Summarizes the repository and links to detailed docs, skills, current state, and history.
tags:
  - agents/entry
updated: 2026-12-24
---

# Agent Entry File

> [!info] Audience
> This file and everything under `.agents/` are written for AI agents working in this repository. Human-facing documentation lives in `README.md` and `wiki/`.

`mcbackpack` builds MCBackpack, persistent and password-protectable backpack storage for SpigotMC, PaperMC and FoliaMC, shipped as one universal jar. Backpacks are owned by the player account and stored in SQLite, MySQL, PostgreSQL, MongoDB or a central server. The `api`, `common`, `bukkit` and `tools` modules are also published for other plugins.

## Tech Stack

- Java 25 toolchain from the `io.github.mcengine.build-logic` 0.6.0 convention plugin (`build.gradle`).
- Gradle wrapper, Shadow for the server jar, JUnit tests in every module but `api`.
- Minecraft API 26.4 (`spigot-api`) and MCLibs 0.21.0 (`mclibs-*`, `compileOnly`, from GitHub Packages).

## Repository Map

| Path | Purpose |
|------|---------|
| `api/` | Interfaces and data models only. |
| `common/` | `MCBackpackProvider` (the one API file), storage backends, password hashing, central REST backend. |
| `tools/` | Pure-Java MCAgents AI tools. |
| `bukkit/` | The plugin on every server: entry point, commands, listeners. Holds `plugin.yml` and `DefaultSettings`, and builds the server jar. |
| `skills/` | Published skills for developers of other plugins. |
| `wiki/`, `README.md` | Human documentation. |
| `.github/workflows/` | Publish and release workflows. |

## Key Boundaries

- `MCBackpackProvider` is the one API: it only delegates, and other plugins take it from the services manager: [Decision 0006](.agents/decisions/0006-one-api-file.md).
- `MCBackpackPlugin` holds only what the server calls and hands it to `MCBackpackLifecycle`. Put API in `MCBackpackProvider`, never in the plugin class.
- `api` and `common` never import a platform type: [Module Layout and Boundaries](.agents/architecture/module-layout.md).
- Shared code comes from MCLibs and is never copied or shaded; MCAgents and MCIdentityProfessions never appear in a `build.gradle`: [Host Bridges](.agents/bukkit/host-bridges.md).
- A backpack is locked in the storage while it is open, and only the holder of the lock writes its contents: [Backpack Sessions](.agents/bukkit/backpack-sessions.md).
- Player and inventory work goes through the MCLibs scheduler, so Folia stays safe: [Platform Scheduling](.agents/platforms/platform-scheduling.md).
- Every change is written to the log of MCLibs: `BackpackLogEntries` says what a call of `IMCBackpackDB` changed. Give a new storage function that changes something a case there, with a test, and never log a secret, chat text, a place or an item.

## External Integrations

- MCLibs (`MCEngine/mclibs`) is required; MCIdentityProfessions (worn profession) and MCAgents (AI tools) are optional: [Host Bridges](.agents/bukkit/host-bridges.md).
- The central server (`MCEngine/server-axum`, newer than 1.0.0), under `/api/mcbackpack`: [Decision 0007](.agents/decisions/0007-central-routes-under-api-mcbackpack.md).
- MCEngine `build-logic` plugin and shared workflows: [Gradle Build](.agents/build/gradle-build.md), [Release Workflows](.agents/ci/release-workflows.md).

## Documentation

### Architecture and Integrations

- [Module Layout and Boundaries](.agents/architecture/module-layout.md): the four modules and what each may depend on
- [Backpack Sessions](.agents/bukkit/backpack-sessions.md): how items are kept safe from open to stored, and the password prompts
- [Host Bridges](.agents/bukkit/host-bridges.md): MCLibs, MCIdentityProfessions and MCAgents

### Build, CI, Conventions

- [Gradle Build](.agents/build/gradle-build.md): toolchain, dependencies, tests
- [Gradle Properties](.agents/build/gradle-properties.md): identity keys and the version carrier
- [GitHub Credentials](.agents/build/github-credentials.md): variables for GitHub Packages
- [Release Workflows](.agents/ci/release-workflows.md): Publish and Release, version locations
- [Code Style](.agents/conventions/code-style.md): import and comment rules

### Platforms and Wiki

- [Plugin Descriptors](.agents/platforms/plugin-descriptors.md): `plugin.yml` and `DefaultSettings`
- [Platform Scheduling](.agents/platforms/platform-scheduling.md): threads on Spigot, Paper and Folia
- [Wiki Sync Rules](.agents/wiki/wiki-sync-rules.md): which wiki page a change must update

## Skills

For changing this repository:

- [Add a Provider Function](.agents/skills/add-provider-function/SKILL.md): new function of the API
- [Build and Test](.agents/skills/build-and-test/SKILL.md): before committing code or resources
- [Cut a Release](.agents/skills/cut-a-release/SKILL.md): publish a new version
- [Add a Backpack Subcommand](.agents/skills/add-subcommand/SKILL.md): new command branch
- [Add a Database Backend](.agents/skills/add-database-backend/SKILL.md): new storage backend
- [Add an AI Tool](.agents/skills/add-ai-tool/SKILL.md): new MCAgents tool
- [Maintain Agent Docs](.agents/skills/maintain-agent-docs/SKILL.md): keep these docs current

For developers of other plugins (published):

- [Give a Player a New Backpack](skills/mcbackpack-create-backpack/SKILL.md)
- [List the Backpacks of an Account](skills/mcbackpack-list-backpacks/SKILL.md)
- [Read the Contents of a Backpack](skills/mcbackpack-read-backpack/SKILL.md)
- [Fill a Backpack with Items](skills/mcbackpack-fill-backpack/SKILL.md)
- [Manage a Backpack Password](skills/mcbackpack-manage-password/SKILL.md)
- [Change the Texture of a Backpack](skills/mcbackpack-change-texture/SKILL.md)
- [Claim a Backpack without an Owner](skills/mcbackpack-claim-backpack/SKILL.md)

## State and History

- [Project Status](.agents/state/project-status.md): current state of the repository
- [Open Work](.agents/state/open-work.md): in-progress and planned work
- [Known Issues](.agents/state/known-issues.md): known bugs and limitations
- [History Index](.agents/history/history-index.md): chronological record of changes
- [Decisions Index](.agents/decisions/decisions-index.md): significant technical decisions

## Working Rules

- Before starting a task, read Project Status and Open Work.
- After changing the repository, update the affected `.agents/` files and add a history entry, as described in [Maintain Agent Docs](.agents/skills/maintain-agent-docs/SKILL.md).
