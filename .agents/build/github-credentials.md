---
name: GitHub Credentials
description: The two environment variables mcbackpack uses to read MCLibs from and publish to GitHub Packages.
tags:
  - agents/domain
  - area/build
related:
  - "[[gradle-build]]"
source-paths:
  - build.gradle
updated: 2026-12-22
---

# GitHub Credentials

GitHub Packages access uses exactly two environment variables, which GitHub Actions
provides:

| Variable | Used as |
|---|---|
| `GITHUB_ACTOR` | Username. |
| `GITHUB_TOKEN` | Password or token. A build needs the `read:packages` scope, publishing `write:packages`. |

- A build resolves the MCLibs libraries (`io.github.mcengine:plugin-libs-*`) from the
  `MCEngine/plugin-libs` package repository, named in `packageRepositories` in the root
  `build.gradle`.
- Publishing uploads the library modules to the `MCValac/mcbackpack` package repository.

Locally, export both variables yourself.
