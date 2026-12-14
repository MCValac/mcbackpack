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
updated: 2026-12-04
---

# Gradle Build

The root `build.gradle` applies the `io.github.mcengine.build-logic` convention plugin (version `0.1.0`), which supplies group and version from `gradle.properties`, Maven Central, the Java 25 toolchain, UTF-8, GitHub Packages publishing and Shadow.

## Structure

| Path | Role |
|---|---|
| `build.gradle` | Applies the convention plugin. `mcengineBuild` adds `tools` to `publishedModules` and sets `pomUrl` and `developerUrl`. |
| `settings.gradle` | Resolves the convention plugin from `https://maven.pkg.github.com/MCEngine/gradle-plugin` with `GITHUB_ACTOR` and `GITHUB_TOKEN`; applies the Foojay toolchain resolver `1.0.0`; sets `rootProject.name = 'mcbackpack'`. |
| `gradle.properties` | Project identity and `project-version`; configuration cache, parallel and caching on. See [[gradle-properties]]. |
| `gradle/wrapper/` | The committed Gradle wrapper. Always use `./gradlew`. |
| `{module}/build.gradle` | Per-module dependencies. `bukkit` compiles against `spigot-api 26.3-R0.1-SNAPSHOT`; `platforms/engine` compiles against `folia-api 26.3.build.5-alpha`. |

## Tests

- JUnit Jupiter `6.1.0` tests live in `common/src/test/java` (`PlayerAccountsTest`, `SharedAccountsTest`, `SQLiteSharedAccountsTest`) and `tools/src/test/java` (`BackpackToolsTest`, `MCAgentsToolAdapterTest`, `ToolPermissionTest`).
- `api`, `bukkit` and the platform modules have no tests.

## Rules and Invariants

- Database drivers (`sqlite-jdbc`, `postgresql`, `mongodb-driver-sync`), `HikariCP` and `gson` are `compileOnly` and listed under `libraries:` in every `plugin.yml`. Never shade them. See [[plugin-descriptors]].
- Never change `project-version` without the owner's approval; see [[release-workflows#^version-carriers]].
- Plugins other than the MCEngine convention plugin are never declared in a `build.gradle`; see [[host-bridges]].

> [!warning] Package credentials
> Configuring the build needs `GITHUB_ACTOR` and `GITHUB_TOKEN` in the environment. See [[github-credentials]].

## Related

- [Build and Test](../skills/build-and-test/SKILL.md): the commands.
