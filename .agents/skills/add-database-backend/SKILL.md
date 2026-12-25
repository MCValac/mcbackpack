---
name: add-database-backend
description: Add an IMCBackpackDB storage backend with its database.type case, driver, config block and docs. Use when a new database.type is needed.
metadata:
  tags: agents/skill area/storage
  related: "module-layout plugin-descriptors"
  updated: "2026-12-24"
---

# Add a Database Backend

`common` is pure Java. Every backend implements `api/.../db/IMCBackpackDB`; the plugin wraps it in `TrackedBackpackDB` and hands it to `MCBackpackProvider`, so neither changes.

## When to Use

- A new `database.type` backend is needed.

## Steps

1. Create `common/src/main/java/io/github/mcvalac/mcbackpack/common/db/{name}/MCBackpack{Name}.java` implementing every abstract method. No call blocks a game thread. `lock`, `renew`, `unlock` and `save` follow [[0009-lock-an-open-backpack]]: one atomic statement each, with the clock of the database. A change (`create`, `setPwd`, `lock`, `renew`, `unlock`, `save`, `setTexture`) fails its future when it was not stored, also when no such backpack exists; a read answers null, false or an empty list. For SQL, extend `AbstractSqlBackpackDB` with the connection settings, as `MCBackpackMySQL` does, and add a `SqlDialect` constant for a new dialect. The shared `accounts` table comes from MCLibs `SharedAccounts`: if it does not know the dialect, add it there, not here.
2. Add a `case`, with any aliases, to the `switch` in `bukkit/.../BackpackDatabases.open`, reading `database.{type}.*` with defaults. The `default` branch is SQLite and stays so.
3. A driver that MCLibs does not list yet goes into the `plugin.yml` of MCLibs (`MCEngine/plugin-libs`) first, and MCLibs is released. Then declare it `compileOnly` in `common/build.gradle`, at the version MCLibs lists. Never add a `libraries` block here and never shade a driver.
4. Add the `database.{type}` section to `bukkit/src/main/resources/config.yml`.
5. Add tests under `common/src/test/java` in the style of `SQLiteBackpackTest`, and pin a new dialect's statements in `SqlDialectTest`.
6. Add a section and the full default block to `wiki/configuration.md`, and update "Data layer and backends" in `wiki/system.md`.

## Verification

- Export `GITHUB_ACTOR` and a `GITHUB_TOKEN` with `read:packages`, run `./gradlew build` and confirm `BUILD SUCCESSFUL`.
