---
name: Agent Entry File
description: Summary of the mcbackpack repository and the map to its detailed agent files
---

# MCBackpack

`mcbackpack` builds **MCBackpack**, persistent and password-protectable backpack
storage for SpigotMC, PaperMC and FoliaMC, shipped as one universal jar. Backpacks are
owned by the player account and stored in SQLite, MySQL, PostgreSQL, MongoDB or a
central server. It also publishes libraries other plugins build on.

## Modules

- `api`, `common`: pure Java contracts, the backpack provider and the storage backends.
- `tools`: pure Java MCAgents AI tools.
- `bukkit`: the shared Bukkit implementation and the scheduler abstraction.
- `platforms/spigotmc`, `platforms/papermc`, `platforms/foliamc`: thin entry points.
- `platforms/engine`: the universal entry point and the only distributed jar.

## Key boundaries

- `api` and `common` never import a platform type.
- MCIdentity and MCAgents are optional and bound at runtime, never at build time.
- Player and inventory work goes through `Schedulers`, so Folia stays safe.

Branching, commits, pull requests and the plan workflow follow the owner's shared
conventions and are not restated in this repository.

## Where to read next

| Topic | File |
|---|---|
| Index of every agent file | [.agents/index/root-index.md](.agents/index/root-index.md) |
| Layout, commands, tests | [.agents/wiki/context/repository-map.md](.agents/wiki/context/repository-map.md) |
| Modules and boundaries | [.agents/architecture/structure.md](.agents/architecture/structure.md) |
| MCIdentity and MCAgents bindings | [.agents/architecture/integrations.md](.agents/architecture/integrations.md) |
| Platform threading | [.agents/index/knowledge-index.md](.agents/index/knowledge-index.md) |
| Build identity and version | [.agents/gradle/properties.md](.agents/gradle/properties.md) |
| GitHub Packages credentials | [.agents/credentials/github.md](.agents/credentials/github.md) |
| Code style | [.agents/rule/style.md](.agents/rule/style.md) |
| Repeatable tasks (backend, AI tool, subcommand) | [.agents/index/skills-index.md](.agents/index/skills-index.md) |
| Past task records | [.agents/index/memory-index.md](.agents/index/memory-index.md) |
