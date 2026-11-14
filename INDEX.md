# MCBackpack Repository Index

This is the central index of the MCBackpack repository. Always read this file first to locate the context of a new session.

## About This Repository

MCBackpack is a modular backpack framework for Minecraft servers (PaperMC, SpigotMC, and FoliaMC). This repository is the consolidated home of the MCBackpack plugin: persistent, password-protectable backpack storage backed by multiple database engines (SQLite, MySQL, PostgreSQL, MongoDB, remote API), a shared `bukkit` module providing the built-in backpack experience, and published library modules so other plugins can build features on top of the backpack provider.

## Project Structure

- `api/`: Core interfaces and data models (`IMCBackpackProvider`, `IMCBackpackDB`, `BackpackData`). Pure Java, interfaces and data models only.
- `tools/`: The MCAgents AI tools and the reflective adapter that registers them. Pure Java.
- `common/`: Platform-independent logic, including the database implementations (SQLite, MySQL, PostgreSQL, MongoDB under `common.db.*`, and the Central REST client under `common.central`) and the core `MCBackpackProvider`. Pure Java.
- `bukkit/`: Shared, platform-independent Bukkit implementation — commands, listeners, managers, tab completer, utilities, the `AbstractMCBackpackPlugin` bootstrap, the scheduler abstraction, and the optional MCIdentity profession helper. Compiles against the plain Spigot API.
- `platforms/papermc/`: PaperMC entrypoint (extends `AbstractMCBackpackPlugin`) producing a thin jar bundled into the engine.
- `platforms/spigotmc/`: SpigotMC entrypoint (extends `AbstractMCBackpackPlugin`) producing a thin jar bundled into the engine.
- `platforms/foliamc/`: FoliaMC entrypoint (extends `AbstractMCBackpackPlugin`, region-aware scheduler) producing a thin jar bundled into the engine.
- `platforms/engine/`: Universal "central loader" (extends `AbstractMCBackpackPlugin`) that detects SpigotMC, PaperMC, or Folia at enable time and installs the matching scheduler. Shades `api`/`common`/`bukkit` once and bundles the thin platform jars to build the single universal plugin jar — the only distributed artifact.

Only `api`, `common`, `tools`, and `bukkit` are published to GitHub Packages; the platform modules build thin jars that the `engine` module bundles into the single universal plugin jar distributed to server owners.

## File Index

- `README.md`: Project overview, features, architecture, configuration, and requirements.
- `AGENTS.md`: Primary instruction set and entry point for AI agents working in this repository.
- `INDEX.md`: This file — the central index of repository documentation.
- `LICENSE`: Usage and distribution terms.
- `wiki/api.md`: Developer API guide — dependency import, provider usage, Bukkit integration, and the MCIdentity profession guide.
- `wiki/configuration.md`: `config.yml` reference — the `enable` flag, every storage backend, and the central server settings.
- `wiki/environment.md`: Build and publishing environment — GitHub Packages credentials and `gradle.properties`.
- `wiki/requirements.md`: Build, runtime, dependency, and functional requirements.
- `wiki/tools.md`: MCAgents AI tools — what each tool answers, who may call it, and how it is bound by reflection.
- `wiki/system.md`: System architecture — module map, data layer, provider lifecycle, and threading model.
- `.agents/README.md`: Routing hub for the specialized AI agent instructions listed below.
- `.agents/architecture/structure.md`: MCBackpack project structure, submodule rules, and publishing.
- `.agents/credentials/github.md`: Credentials and security environment variables.
- `.agents/git/commits.md`: Conventional commits specification.
- `.agents/git/workflow.md`: Git branching and PR workflow.
- `.agents/gradle/properties.md`: gradle.properties standard variables.
- `.agents/gradle/versioning.md`: Semantic versioning specification and CI/CD workflow.
- `.agents/platforms/foliamc/concurrency.md`: FoliaMC specific concurrency and region rules.
- `.agents/platforms/papermc/concurrency.md`: PaperMC specific concurrency, async tasks, and thread-safety rules.
- `.agents/rule/core.md`: Core directives and local state management.
- `.agents/rule/style.md`: General code style guidelines.

## Related Repositories

- [`MCOriax/mcidentity`](https://github.com/MCOriax/mcidentity): Identity/profession plugin that MCBackpack soft-depends on to read the profession a player is wearing.
- [`MCValac/mcvalac.github.io`](https://github.com/MCValac/mcvalac.github.io): Project website and documentation pages.
