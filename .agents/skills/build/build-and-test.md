---
name: Build and Test
description: Build mcbackpack, run its unit tests and produce the universal jar. Use to verify any change before committing.
tags:
  - agents/skill
  - area/build
related:
  - "[[gradle-build]]"
  - "[[github-credentials]]"
updated: 2026-12-04
---

# Build and Test

Outcome: every module compiled, all unit tests run, and `MCBackpack-{version}.jar` built.

## When to Use

- Before committing any code or resource change.

## Prerequisites

- A JDK able to run Gradle; the Java 25 toolchain is resolved through the Foojay plugin in `settings.gradle`.
- `GITHUB_ACTOR` and `GITHUB_TOKEN` set, so `settings.gradle` can resolve the MCEngine convention plugin ([[github-credentials]]).

## Steps

1. Build everything, run all tests and build the engine jar:
   ```bash
   ./gradlew build
   ```
2. Run only the unit tests:
   ```bash
   ./gradlew test
   ```

## Verification

- `./gradlew build` ends with `BUILD SUCCESSFUL`.
- The universal jar is in `platforms/engine/build/libs/`.

## Troubleshooting

> [!failure] The build cannot resolve `io.github.mcengine.build-logic`
> `GITHUB_ACTOR` or `GITHUB_TOKEN` is missing; the plugin is served from GitHub Packages (`settings.gradle`).

## Related

- [[gradle-build|Gradle Build]]
