# MCBackpack Repository Index

This is the central index of the MCBackpack repository. Always read this file first to locate the context of a new session.

## About This Repository

MCBackpack is a modular backpack framework for Minecraft servers (PaperMC, SpigotMC, and FoliaMC). This repository is the consolidated home of the MCBackpack plugin: persistent, password-protectable backpack storage backed by multiple database engines (SQLite, MySQL, remote API), plus a flexible extension system so other plugins can build features on top of the backpack provider.

## Project Structure

- `api/`: Core interfaces and data models (`IMCBackpackProvider`, `IMCBackpackDB`, `BackpackData`). Pure Java, interfaces and data models only.
- `common/`: Platform-independent logic, including the database implementations (SQLite, MySQL, API) and the core `MCBackpackProvider`. Pure Java.
- `platforms/papermc/`: PaperMC plugin entrypoint producing a shaded plugin jar.
- `platforms/spigotmc/`: SpigotMC plugin entrypoint producing a shaded plugin jar.
- `platforms/foliamc/`: FoliaMC plugin entrypoint producing a shaded plugin jar.

## File Index

- `README.md`: Project overview, features, architecture, and configuration guide.
- `AGENTS.md`: Primary instruction set and entry point for AI agents working in this repository.
- `INDEX.md`: This file — the central index of repository documentation.
- `LICENSE`: Usage and distribution terms.
- `.agents/README.md`: Routing hub for the specialized AI agent instructions listed below.
- `.agents/architecture/structure.md`: MCBackpack project structure and submodule rules.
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

- [`MCValac/extension-core`](https://github.com/MCValac/extension-core): The Core extension that provides the out-of-the-box backpack experience (`/bp` command, listeners, password protection) on top of the MCBackpack provider API.
- [`MCValac/mcvalac.github.io`](https://github.com/MCValac/mcvalac.github.io): Project website and documentation pages.
