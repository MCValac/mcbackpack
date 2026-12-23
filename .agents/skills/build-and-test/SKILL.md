---
name: build-and-test
description: Build mcbackpack, run its unit tests and produce the universal jar. Use to verify any change before committing.
metadata:
  tags: agents/skill area/build
  related: "gradle-build github-credentials"
  updated: "2026-12-22"
---

# Build and Test

Outcome: every module compiled, all unit tests run, and `MCBackpack-{version}.jar` built.

## When to Use

- Before committing any code or resource change.

## Prerequisites

- `GITHUB_ACTOR` and `GITHUB_TOKEN` exported, for the MCLibs libraries: [[github-credentials|GitHub Credentials]].
- A JDK able to run Gradle; the Java 25 toolchain is resolved through the Foojay plugin in `settings.gradle`.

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

## Related

- [[gradle-build|Gradle Build]]
