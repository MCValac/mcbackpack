---
name: add-database-backend
description: Add an IMCBackpackDB storage backend with its database.type case, driver, config block and docs. Use when a new database.type is needed.
metadata:
  tags: agents/skill area/storage
  related: "module-layout host-bridges plugin-descriptors"
  updated: "2026-12-22"
---

# Add a Database Backend

Module rules for `common` are in [[module-layout|Module Layout and Boundaries]];
the shared `accounts` table is described under MCMultiverse and MCRealm in
[[host-bridges|Host Bridges]].

## When to Use

- A new `database.type` backend must implement `IMCBackpackDB`.

## Steps

1. **Implement the contract.** Create
   `common/src/main/java/io/github/mcvalac/mcbackpack/common/db/{name}/MCBackpack{Name}.java`
   implementing every abstract method of `api/db/IMCBackpackDB`, each returning a
   `CompletableFuture` that never blocks the server thread. For SQL, extend
   `AbstractSqlBackpackDB` with the connection settings, as `MCBackpackMySQL` does, and add
   a `SqlDialect` constant for a new dialect. MCLibs' `SharedAccounts` must know that
   dialect too; if it does not, ask for it there instead of copying the table here.
2. **Register the type.** Add a `case`, with any aliases, to the `switch` in
   `BackpackDatabases.open`, reading `database.{type}.*` with
   defaults. The `default` branch is SQLite and must stay so.
3. **Declare the driver.** Add it as `compileOnly` in `common/build.gradle` and
   under `libraries:` in `platforms/engine/src/main/resources/plugin.yml`. Never shade it.
4. **Add the config block.** Add the `database.{type}` section to
   `platforms/engine/src/main/resources/config.yml`.
5. **Test.** Add coverage under `common/src/test/java`, in the style of
   `SQLiteBackpackTest`, and pin a new dialect's statements in `SqlDialectTest`.
6. **Docs.** Add a section and the full default block to `wiki/configuration.md`, and
   update "Data layer and backends" in `wiki/system.md`.

## Verification

- Run the build from [Build and Test](../build-and-test/SKILL.md) and confirm it passes.
