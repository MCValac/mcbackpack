---
name: cut-a-release
description: Prepare an mcbackpack release branch so the Publish and Release workflows ship it. Use only when the owner has approved a new version.
metadata:
  tags: agents/skill area/ci
  related: "release-workflows build-and-test"
  updated: "2026-12-24"
---

# Cut a Release

Outcome: a merged `release/{version}` pull request makes Publish tag `v{version}` and Release attach `MCBackpack-{version}.jar`.

## When to Use

- The owner has approved a version number. Never pick or change one on your own.

## Steps

1. Branch `release/{version}` from `master` (`{version}` is `Major.Minor.Patch`, no `v`).
2. Set `project-version={version}` in `gradle.properties`.
3. Add `wiki/logs/{Major}/{Minor}/{Patch}/CHANGELOG.md` in the shape of the latest one.
4. Run `./gradlew build` with `GITHUB_ACTOR` and `GITHUB_TOKEN` set.
5. Open the pull request into `master`. Merging it runs `.github/workflows/publish.yml`, then `release.yml`.

## Verification

- Publish is green and the tag `v{version}` exists.
- Release is green and the GitHub release carries the jar.

## Troubleshooting

> [!failure] Publish stops without tagging
> The branch's `{version}` differs from `project-version`, or the tag exists. Fix the version, or rerun Publish with `workflow_dispatch` on `master` after a failed run.
