---
name: Gradle Properties
description: The project identity keys and the single version carrier declared in gradle.properties
---

# Gradle Properties

`gradle.properties` declares the project identity that the MCEngine convention plugin
(`io.github.mcengine.build-logic`) reads for every module. Keep all of these keys:

```properties
project-group=io.github.mcvalac
git-org-name=MCValac
git-repository=mcbackpack
git-repository-id=
project-version=
```

## Version carrier

- `project-version` is the only version in the build. Every module uses it. There is
  no `project-iteration` counter any more.
- It changes only when a release is prepared, and only with the owner's approval.
- Release notes for a version live in `wiki/logs/{Major}/{Minor}/{Patch}/CHANGELOG.md`.
  The Release workflow attaches that file as the GitHub release notes.
