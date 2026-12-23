---
name: 0001 Adopt the MCEngine Convention Plugin
description: The build applies the shared io.github.mcengine.build-logic plugin and the release workflows call MCEngine/actions.
tags:
  - agents/decision
date: 2026-11-08
status: accepted
related:
  - "[[gradle-build]]"
  - "[[release-workflows]]"
---

# 0001 Adopt the MCEngine Convention Plugin

## Context

Build logic (toolchain, publishing, Shadow) and release workflows were maintained in this repository by hand.

## Decision

The root `build.gradle` applies `io.github.mcengine.build-logic` (`0.3.0` since 2026-12-22, from the Gradle Plugin Portal) and sets only what differs (`pluginName`, and `tools` in `publishedModules`). `.github/workflows/publish.yml` and `release.yml` are thin callers of `MCEngine/actions`.

## Consequences

- Toolchain, repositories and publishing change only by bumping the plugin version.
- Publishing needs `GITHUB_ACTOR` and `GITHUB_TOKEN`, see [[github-credentials]].

## Evidence

- `build.gradle`, `settings.gradle`, `.github/workflows/`
- [[2026-11-08-mcbackpack-modernize]] (tasks 2 and 3)
