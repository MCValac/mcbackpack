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
  - build.gradle
updated: 2026-12-22
---

# GitHub Credentials

GitHub Packages access uses exactly two environment variables, which GitHub Actions
provides:

| Variable | Used as |
|---|---|
| `GITHUB_ACTOR` | Username. |
| `GITHUB_TOKEN` | Password or token. Publishing needs the `write:packages` scope. |

Only publishing reads them: the convention plugin publishes the library modules to the
`MCValac/mcbackpack` package repository. A plain build needs no credentials, because the
convention plugin comes from the Gradle Plugin Portal.

Do not add another authenticated repository for a plugin dependency. Plugins are
bound at runtime instead; see [[host-bridges|Host Bridges]].
To publish locally, export both variables yourself.
