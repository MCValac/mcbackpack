---
name: Wiki Sync Rules
description: Which wiki/ page or README.md section a user-facing mcbackpack change must update in the same pull request.
tags:
  - agents/domain
  - area/wiki
related:
  - "[Cut a Release](../skills/cut-a-release/SKILL.md)"
source-paths:
  - wiki/
  - README.md
updated: 2026-12-26
---

# Wiki Sync Rules

`README.md` and `wiki/` are human-facing docs. Update them alongside code. Never copy their content into `.agents/`.

## Pages

| Page | Topic | Update when |
|---|---|---|
| `wiki/api.md` | Developer API: dependency import, provider usage, Bukkit integration, MCIdentityProfessions profession guide | `api` or `MCBackpackProvider` changes |
| `wiki/configuration.md` | The settings: every storage backend, the central server | a setting in `DefaultSettings` or a backend changes |
| `wiki/environment.md` | Build and publishing environment: GitHub Packages credentials and `gradle.properties` | an environment variable or Gradle property changes |
| `wiki/requirements.md` | Build, runtime, dependency and functional requirements | requirements or the `/bp` subcommand list change |
| `wiki/tools.md` | MCAgents AI tools, who may call them and how they are bound | a tool or permission node changes |
| `wiki/system.md` | Module map, data layer, provider lifecycle and threading model | modules, backends or threading change |
| `wiki/logs/{Major}/{Minor}/{Patch}/CHANGELOG.md` | Release notes per version | a release is cut, see [Cut a Release](../skills/cut-a-release/SKILL.md) |

^wiki-pages

## Rules

- Keep `README.md` as the overview, with the `/bp` subcommand list and the configuration summary; detail goes in `wiki/`.
- The Release workflow attaches the version's `CHANGELOG.md` as the GitHub release notes ([[release-workflows]]).
