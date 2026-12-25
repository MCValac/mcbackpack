---
name: Gradle Build
description: How the mcbackpack Gradle build is configured, which toolchain and dependencies it uses, where tests live, and when a change counts as verified.
tags:
  - agents/domain
  - area/build
related:
  - "[Build and Test](../skills/build-and-test/SKILL.md)"
  - "[[gradle-properties]]"
  - "[[github-credentials]]"
source-paths:
  - build.gradle
  - settings.gradle
  - gradle.properties
  - gradle/
  - "*/build.gradle"
updated: 2026-12-24
---

# Gradle Build

The root `build.gradle` applies the `io.github.mcengine.build-logic` convention plugin (version `0.3.0`, from the Gradle Plugin Portal). It supplies group and version from `gradle.properties`, the repositories, the Java 25 toolchain, UTF-8, the server APIs, JUnit, the `plugin.yml` expansion, the jar names, GitHub Packages publishing and Shadow.

## Structure

| Path | Role |
|---|---|
| `build.gradle` | Applies the convention plugin. `mcengineBuild` sets `pluginName` to `MCBackpack` names the MCLibs package repository in `packageRepositories`, and adds `tools` to `publishedModules`. |
| `settings.gradle` | Applies the Foojay toolchain resolver `1.0.0`, sets `rootProject.name = 'mcbackpack'` and lists the four modules. |
| `gradle.properties` | Project identity and `project-version`; configuration cache, parallel and caching on. See [[gradle-properties]]. |
| `gradle/wrapper/` | The committed Gradle wrapper. Always use `./gradlew`. |
| `{module}/build.gradle` | The MCLibs library each of `api`, `common`, `tools` and `bukkit` compiles against, and the drivers of `common`. The convention plugin adds `spigot-api` to `bukkit` and the sibling modules. |

## Tests

- `common/src/test/java`: `SQLiteBackpackTest` and `SQLiteSharedAccountsTest` run on a real SQLite file, `SqlDialectTest` pins the MySQL and PostgreSQL statements, `MCBackpackCentralTest` runs against a local HTTP stub, `PasswordHasherTest` pins a stored hash, `StoredAccountTest`, and `MCBackpackProviderTest`, which closes with changes still running.
- `tools/src/test/java`: `BackpackToolsTest`, and `ToolPermissionTest`, which locks the permission nodes.
- `bukkit/src/test/java`: `BackpackSessionsTest`, `BackpackOpenerTest`, `LHandleCreateBackpackTest`, `ContentsLimitTest`, `HandleInventoryRestrictTest`, `PasswordDialogTest`, `PasswordPromptsTest` and `PasswordGuessesTest`, with Mockito in place of a server.
- `bukkit/src/test/java`: `PluginDescriptorTest` checks `plugin.yml` against the code.
- MySQL, PostgreSQL and MongoDB are never connected to by a test.

## Rules and Invariants

- Database drivers (`sqlite-jdbc`, `postgresql`, `mongodb-driver-sync`), `HikariCP` and `gson` are never on the runtime class path; MCLibs provides them, and the server `gson`. Never shade them. See [[plugin-descriptors]].
- Never change `project-version` without the owner's approval; see [[release-workflows#^version-carriers]].
- A setting every MCEngine plugin needs belongs in the convention plugin, not in a build file here.
- MCLibs is the only server plugin a `build.gradle` names, always `compileOnly`; see [[0005-shared-code-from-mclibs]].

## Related

- [Build and Test](../skills/build-and-test/SKILL.md): the commands.
