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
  - common/build.gradle
updated: 2026-12-22
---

# Gradle Build

The root `build.gradle` applies the `io.github.mcengine.build-logic` convention plugin (version `0.3.0`, from the Gradle Plugin Portal). It supplies group and version from `gradle.properties`, the repositories, the Java 25 toolchain, UTF-8, the server APIs, JUnit, the `plugin.yml` expansion, the jar names, GitHub Packages publishing and Shadow.

## Structure

| Path | Role |
|---|---|
| `build.gradle` | Applies the convention plugin. `mcengineBuild` sets `pluginName` to `MCBackpack` and adds `tools` to `publishedModules`. |
| `settings.gradle` | Applies the Foojay toolchain resolver `1.0.0`, sets `rootProject.name = 'mcbackpack'` and lists the five modules. |
| `gradle.properties` | Project identity and `project-version`; configuration cache, parallel and caching on. See [[gradle-properties]]. |
| `gradle/wrapper/` | The committed Gradle wrapper. Always use `./gradlew`. |
| `common/build.gradle` | The only module build file: the drivers `common` compiles against. The other modules need nothing beyond the convention plugin, which compiles `bukkit` against `spigot-api` and `platforms/engine` against `folia-api`. |

## Tests

- JUnit Jupiter tests live in `common/src/test/java` (`PlayerAccountsTest`, `SharedAccountsTest`, `SQLiteSharedAccountsTest`) and `tools/src/test/java` (`BackpackToolsTest`, `MCAgentsToolAdapterTest`, `ToolPermissionTest`).
- `api`, `bukkit` and `platforms/engine` have no tests.

## Rules and Invariants

- Database drivers (`sqlite-jdbc`, `postgresql`, `mongodb-driver-sync`), `HikariCP` and `gson` are never on the runtime class path; they are listed under `libraries:` in `plugin.yml`. Never shade them. See [[plugin-descriptors]].
- Never change `project-version` without the owner's approval; see [[release-workflows#^version-carriers]].
- A setting every MCEngine plugin needs belongs in the convention plugin, not in a build file here.
- Plugins other than the MCEngine convention plugin are never declared in a `build.gradle`; see [[host-bridges]].

## Related

- [Build and Test](../skills/build-and-test/SKILL.md): the commands.
