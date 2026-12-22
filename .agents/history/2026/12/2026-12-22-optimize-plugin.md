---
name: 2026-12-22 Optimize Plugin
description: Task record for building MCBackpack with build-logic 0.3.0 from one platform module, taking shared code from MCLibs, merging the SQL backends and closing every path that lost or copied items; closes with release 3.0.0.
tags:
  - agents/history
  - area/build
date: 2026-12-22
---

# Optimize Plugin

**Status:** in progress

## Goal

Less code to maintain with the same behaviour: the build comes from the convention plugin, one platform module is left, and code other MCEngine family plugins also carry comes from the MCLibs plugin. A backpack never loses or copies items without telling anyone.

## Tasks

| # | Title | Branch | Scope |
|---|---|---|---|
| 1 | Build with the convention plugin only | `build/convention-plugin` | Gradle files, `platforms/` |
| 2 | Use MCLibs for shared code and merge duplicates | `refactor/single-responsibility` | every module, `plugin.yml` |
| 3 | Keep the password prompt safe across threads | `fix/password-input` | `bukkit` |
| 4 | Never lose or copy the items of a backpack | `fix/item-loss` | `common`, `bukkit` |
| 5 | Release 3.0.0 | `release/3.0.0` | version, changelog, human docs |

## Progress

### Task 1: build/convention-plugin

- `io.github.mcengine.build-logic` 0.3.0 comes from the Gradle Plugin Portal and supplies what `api`, `tools`, `bukkit` and `platforms/engine` configured before; those build files are gone. A plain build needs no GitHub login.
- `platforms/spigotmc`, `platforms/papermc` and `platforms/foliamc` are gone. Only the engine jar was ever shipped, and its `plugin.yml` and `config.yml` are unchanged. `FoliaPlatformScheduler` moved to `platforms/engine`.
- The unused version catalog and the POM's website and developer links are gone; the POM names the repository.
- `./gradlew build` passes with the same 19 tests, and the engine jar holds the same resources and classes as before apart from the removed entry points.
