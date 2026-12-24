---
name: build-and-test
description: Build mcbackpack, run its unit tests and produce the universal jar. Use to verify any change before committing.
metadata:
  tags: agents/skill area/build
  related: "gradle-build github-credentials"
  updated: "2026-12-24"
---

# Build and Test

## When to Use

- Before committing any code or resource change.

## Prerequisites

- `GITHUB_ACTOR` and `GITHUB_TOKEN` (scope `read:packages`) exported: the build reads the MCLibs libraries from GitHub Packages.
- A JDK able to run Gradle; the Java 25 toolchain is resolved through the Foojay plugin in `settings.gradle`.

## Steps

1. `./gradlew build` builds everything, runs all tests and builds the engine jar.
2. `./gradlew test` runs only the tests.

## Verification

- `BUILD SUCCESSFUL`, and `MCBackpack-{version}.jar` is in `platforms/engine/build/libs/`.
