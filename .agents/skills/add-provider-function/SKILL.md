---
name: add-provider-function
description: Add one function to MCBackpackProvider with its storage, callers, tests, docs and published skill. Use when other plugins or MCBackpack need a new backpack operation.
metadata:
  tags: agents/skill area/api
  related: "module-layout backpack-sessions"
  updated: "2026-12-24"
---

# Add a Provider Function

`common/src/main/java/io/github/mcvalac/mcbackpack/common/MCBackpackProvider.java` is the one API file. A function there has at most one guard and one delegation, then returns. `ProviderIsAnApiFileTest` fails on loops, streams, locks, threads or a static instance.

## When to Use

- Another plugin, a command, a listener or an AI tool needs a backpack operation the provider lacks.

## Steps

1. Put the work in the class that owns it. Storage goes into `api/src/main/java/io/github/mcvalac/mcbackpack/api/db/IMCBackpackDB.java` and every backend: `common/.../db/sql/AbstractSqlBackpackDB` (SQLite, MySQL, PostgreSQL), `db/mongodb/MCBackpackMongoDB` and `central/MCBackpackCentral`. Add it to `common/.../db/TrackedBackpackDB` too; a change goes through its `track`, so closing waits for it. Server work goes into `bukkit`.
2. Add the function to the provider, delegating. Example:

   ```java
   public CompletableFuture<Void> setTexture(String uuid, String texture) {
       return database.setTexture(uuid, texture);
   }
   ```

3. Give it a Javadoc: what it does, parameters, what the future holds, when it fails, which thread.
4. Call it from commands, listeners and tools through the provider, not the database.
5. Test the class that does the work under `common/src/test/java`, such as `SQLiteBackpackTest`.
6. Docs: change the `skills/mcbackpack-*/SKILL.md` that shows the job, or add one, in the same commit. Update `wiki/api.md`. A change (not a read) must fail its future when it was not stored.

## Verification

- Export `GITHUB_ACTOR` and a `GITHUB_TOKEN` with `read:packages`, run `./gradlew build` and confirm `BUILD SUCCESSFUL`.
