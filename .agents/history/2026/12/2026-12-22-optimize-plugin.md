---
name: 2026-12-22 Optimize Plugin
description: Task record for building MCBackpack with build-logic 0.3.0 from one platform module, taking shared code from MCLibs, merging the SQL backends and closing every path that lost or copied items; closes with release 3.0.0.
tags:
  - agents/history
  - area/build
date: 2026-12-22
---

# Optimize Plugin

**Status:** done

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

### Task 2: refactor/single-responsibility

- Tests came first: a full backpack round trip and the stored layout on SQLite, and a pinned stored password hash, both passing on the old code.
- MCBackpack depends on MCLibs ([[0005-shared-code-from-mclibs]]). Its copies of the agent contract and adapter, the schedulers, the head textures, the account key, the shared `accounts` schema and the central HTTP client are gone.
- SQLite, MySQL and PostgreSQL share `AbstractSqlBackpackDB`; `SqlDialect` holds what differs, and `SqlDialectTest` pins the statements of the two servers no test connects to.
- `PasswordHasher` replaces four copies of the hashing. The older SHA-256 `salt$hex` format is not read any more, and the unused `playerUuid` overloads are gone.
- One `MCBackpackPlugin` in `bukkit` replaces the abstract class and the engine class. Commands share `PlayerCommand` and `HeldBackpackCommand`, listeners share `BackpackKeys` and `ItemEdits`, and `BackpackHolder` builds the one inventory two listeners built.
- Table layouts, item keys, commands, permission nodes and config keys are unchanged. A central server without a URL or token now stops the plugin at startup.

### Task 3: fix/password-input

- `PasswordInputManager` kept its prompts in a `HashMap` written from region threads and read from the chat thread; it is a `ConcurrentHashMap` now, and a test with many threads failed before.
- Two right answers in a row open the backpack once, and a player who leaves loses the prompt, so their first message after coming back is not taken for a password.

### Task 4: fix/item-loss

- The backends swallowed every failure, so a failed save looked stored. Changes fail their future now, also when no such backpack exists, and a database whose tables cannot be created stops the plugin.
- `BackpackSessions` keeps the contents of a closed backpack until they are stored, refuses a second open meanwhile, and at shutdown stores open backpacks or writes them to `unsaved/`. A stopping server used to lose what players had changed in a backpack still open, and a reopen during a slow save showed the old contents. See [[backpack-sessions]].
- The right password reads the backpack again instead of showing what it held when the player was asked.
- A creation item is used up only after its backpack is stored, a finished backpack never gets a second identifier, and it works from the off hand.
- The off-hand key cannot put a backpack into a backpack, and `/bp create` with a full inventory drops the item instead of losing it.
- Closing the provider waits for the changes still running.
- The tests for the backends, the provider and the off-hand key failed on the code before.

### Task 5: release/3.0.0

- `project-version` is 3.0.0, with the release notes in `wiki/logs/3/0/0/CHANGELOG.md`.
- `./gradlew build` passes with 50 tests. Nothing was run on a live server, MySQL, PostgreSQL or MongoDB.
