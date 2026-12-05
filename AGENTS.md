---
name: Agent Entry File
description: Entry point for AI agents working in mcbackpack. Summarizes the repository and links to detailed docs, skills, current state, and history.
tags:
  - agents/entry
updated: 2026-12-04
---

# Agent Entry File

> [!info] Audience
> This file and everything under `.agents/` are written for AI agents working in this repository. Human-facing documentation lives in `README.md` and `wiki/`.

`mcbackpack` builds MCBackpack, persistent and password-protectable backpack storage for SpigotMC, PaperMC and FoliaMC, shipped as one universal jar. Backpacks are owned by the player account and stored in SQLite, MySQL, PostgreSQL, MongoDB or a central server. The `api`, `common`, `bukkit` and `tools` modules are also published for other plugins.

## Tech Stack

- Java 25 toolchain from the `io.github.mcengine.build-logic` convention plugin (`build.gradle`, `settings.gradle`).
- Gradle wrapper, Shadow for the engine jar, JUnit `6.1.0` tests in `common` and `tools`.
- Minecraft API 26.3: `spigot-api` for `bukkit`, `folia-api` for `platforms/engine`.

## Repository Map

| Path | Purpose |
|------|---------|
| `api/` | Interfaces and data models only. |
| `common/` | Provider, storage backends, account keys, central REST client. |
| `tools/` | Pure-Java MCAgents AI tools. |
| `bukkit/` | Shared Bukkit implementation and the scheduler abstraction. |
| `platforms/{spigotmc,papermc,foliamc}/` | Thin entry points. |
| `platforms/engine/` | Universal entry point and the only distributed jar. |
| `wiki/`, `README.md` | Human documentation. |
| `.github/workflows/` | Publish and release workflows. |

## Key Boundaries

- `api` and `common` never import a platform type: [Module Layout and Boundaries](.agents/architecture/module-layout.md).
- MCIdentity and MCAgents are bound at runtime, never in a `build.gradle`: [Host Bridges](.agents/bukkit/host-bridges.md).
- Player and inventory work goes through `Schedulers`, so Folia stays safe: [FoliaMC Concurrency](.agents/platforms/foliamc/foliamc-concurrency.md).
- The four platform descriptors stay in step: [Plugin Descriptors](.agents/platforms/plugin-descriptors.md).

## External Integrations

- MCIdentity (worn profession) and MCAgents (AI tools) are optional: [Host Bridges](.agents/bukkit/host-bridges.md).
- MCEngine `build-logic` plugin and shared workflows: [Gradle Build](.agents/build/gradle-build.md), [Release Workflows](.agents/ci/release-workflows.md).

## Documentation

### Architecture and Integrations

- [Module Layout and Boundaries](.agents/architecture/module-layout.md): the eight modules and what each may depend on
- [Host Bridges](.agents/bukkit/host-bridges.md): MCIdentity and MCAgents bindings

### Build, CI, Conventions

- [Gradle Build](.agents/build/gradle-build.md): toolchain, dependencies, tests
- [Gradle Properties](.agents/build/gradle-properties.md): identity keys and the version carrier
- [GitHub Credentials](.agents/build/github-credentials.md): variables for GitHub Packages
- [Release Workflows](.agents/ci/release-workflows.md): Publish and Release, version locations
- [Code Style](.agents/conventions/code-style.md): import and comment rules

### Platforms and Wiki

- [Plugin Descriptors](.agents/platforms/plugin-descriptors.md): `plugin.yml` and `config.yml` parity
- [PaperMC Concurrency](.agents/platforms/papermc/papermc-concurrency.md): scheduler on Spigot and Paper
- [FoliaMC Concurrency](.agents/platforms/foliamc/foliamc-concurrency.md): scheduler on Folia
- [Wiki Sync Rules](.agents/wiki/wiki-sync-rules.md): which wiki page a change must update

## Skills

- [Build and Test](.agents/skills/build/build-and-test.md): before committing code or resources
- [Cut a Release](.agents/skills/release/cut-a-release.md): publish a new version
- [Add a Backpack Subcommand](.agents/skills/commands/add-subcommand.md): new command branch
- [Add a Database Backend](.agents/skills/storage/add-database-backend.md): new storage backend
- [Add an AI Tool](.agents/skills/tools/add-ai-tool.md): new MCAgents tool
- [Maintain Agent Docs](.agents/skills/agent-docs/maintain-agent-docs.md): keep these docs current

## State and History

- [Project Status](.agents/state/project-status.md): current state of the repository
- [Open Work](.agents/state/open-work.md): in-progress and planned work
- [Known Issues](.agents/state/known-issues.md): known bugs and limitations
- [History Index](.agents/history/history-index.md): chronological record of changes
- [Decisions Index](.agents/decisions/decisions-index.md): significant technical decisions

## Working Rules

- Before starting a task, read Project Status and Open Work.
- After changing the repository, update the affected `.agents/` files and add a history entry, as described in [Maintain Agent Docs](.agents/skills/agent-docs/maintain-agent-docs.md).
