---
name: GitHub Credentials
description: The two environment variables mcbackpack uses to authenticate with GitHub Packages.
tags:
  - agents/domain
  - area/build
related:
  - "[[gradle-build]]"
  - "[[host-bridges]]"
source-paths:
  - settings.gradle
updated: 2026-12-04
---

# GitHub Credentials

GitHub Packages access uses exactly two environment variables, which GitHub Actions
provides:

| Variable | Used as |
|---|---|
| `GITHUB_ACTOR` | Username. |
| `GITHUB_TOKEN` | Password or token. Publishing needs the `write:packages` scope. |

They are read in two places:

- `settings.gradle`, to resolve the MCEngine convention plugin from
  `https://maven.pkg.github.com/MCEngine/gradle-plugin`.
- The convention plugin's publishing setup, to publish the library modules to the
  `MCValac/mcbackpack` package repository.

Do not add another authenticated repository for a plugin dependency. Plugins are
bound at runtime instead; see [[host-bridges|Host Bridges]].
To build or publish locally, export both variables yourself.
