---
name: Repository Map
description: Layout, root files, wiki pages, build commands, tests and related repositories of mcbackpack
---

# Repository Map

`mcbackpack` builds **MCBackpack**, persistent and password-protectable backpack
storage for SpigotMC, PaperMC and FoliaMC, shipped as one universal jar. It also
publishes library modules so other plugins can build on the backpack provider. It is
a Gradle multi-project build of eight modules under the base package
`io.github.mcvalac.mcbackpack`, group `io.github.mcvalac`. The modules and their
boundaries are described in [Module Structure and Boundaries](../../architecture/structure.md).

## Layout

| Path | Purpose |
|---|---|
| `api/`, `common/`, `tools/`, `bukkit/` | Library modules. |
| `platforms/spigotmc/`, `platforms/papermc/`, `platforms/foliamc/`, `platforms/engine/` | Plugin entry points. |
| `settings.gradle` | Module includes, and the GitHub Packages repository for the MCEngine convention plugin. |
| `build.gradle` | Applies `io.github.mcengine.build-logic` and sets only what differs from its defaults. |
| `gradle.properties` | Project identity and `project-version`. See [Gradle Properties](../../gradle/properties.md). |
| `README.md` | Project overview, features, configuration and requirements. |
| `wiki/` | Human documentation, one page per topic. |
| `.github/workflows/` | `publish.yml` and `release.yml`. |

## Wiki pages

| Page | Topic |
|---|---|
| `wiki/api.md` | Developer API: dependency import, provider usage, Bukkit integration, the MCIdentity profession guide. |
| `wiki/configuration.md` | `config.yml`: the `enable` flag, every storage backend, the central server. |
| `wiki/environment.md` | Build and publishing environment: GitHub Packages credentials and `gradle.properties`. |
| `wiki/requirements.md` | Build, runtime, dependency and functional requirements. |
| `wiki/tools.md` | The MCAgents AI tools, who may call them and how they are bound. |
| `wiki/system.md` | Module map, data layer, provider lifecycle and threading model. |
| `wiki/logs/{Major}/{Minor}/{Patch}/CHANGELOG.md` | Release notes per version. |

## Commands

| Command | Effect |
|---|---|
| `./gradlew build` | Builds every module and the universal `MCBackpack` jar in `platforms/engine/build/libs/`. |
| `./gradlew test` | Runs the JUnit tests in `common` and `tools`. |

## Tests

- `common`: `PlayerAccountsTest`, `SharedAccountsTest` and `SQLiteSharedAccountsTest`
  cover account keys and the shared `accounts` table.
- `tools`: `BackpackToolsTest`, `MCAgentsToolAdapterTest` and `ToolPermissionTest`
  cover the AI tools, their reflective adapter and their permission nodes.

## Related repositories

- `MCOriax/mcidentity`: the profession plugin MCBackpack soft-depends on to read the
  profession a player is wearing.
- `MCValac/mcvalac.github.io`: the project website.
