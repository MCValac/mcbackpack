# Environment Variables

[← Back to README](../README.md)

MCBackpack is a Minecraft plugin, so its **runtime** behaviour is configured through
`config.yml` rather than environment variables — see [Configuration](configuration.md) for
every runtime option. This document covers the **build and publishing** environment: the
variables and Gradle properties used to publish to GitHub Packages.

> **Building MCBackpack needs a GitHub token.** The root `build.gradle` applies the shared
> [`io.github.mcengine.build-logic`](https://github.com/MCEngine/gradle-plugin) convention
> plugin, which `settings.gradle` resolves from GitHub Packages, and GitHub Packages asks
> for credentials even for a public package. Every other compile dependency resolves from
> public repositories, and the MCIdentity and MCAgents soft dependencies are bound
> reflectively at runtime rather than compiled against.

Never hard code credentials in `build.gradle`. Read them from the environment or from your
`~/.gradle/gradle.properties` (outside the project), and never commit real secrets.

**Contents**

1. [Build and publishing variables](#1-build-and-publishing-variables)
2. [CI environment (GitHub Actions)](#2-ci-environment-github-actions)
3. [Local builds](#3-local-builds)
4. [gradle.properties](#4-gradleproperties)
5. [Consuming the published packages](#5-consuming-the-published-packages)

---

## 1. Build and publishing variables

Publishing resolves GitHub credentials from these two variables:

```bash
GITHUB_ACTOR=your_github_username
GITHUB_TOKEN=your_github_token
```

| Variable | Required | Purpose |
|---|---|---|
| `GITHUB_ACTOR` | yes | GitHub username used as the GitHub Packages Maven registry credential. |
| `GITHUB_TOKEN` | yes | Personal Access Token (classic). `read:packages` resolves the convention plugin; publishing also needs `write:packages`. |

---

## 2. CI environment (GitHub Actions)

`GITHUB_ACTOR` and `GITHUB_TOKEN` are provided automatically inside GitHub Actions, so no
manual configuration is needed there. The Publish and Release workflows are thin callers of
the shared [`MCEngine/actions`](https://github.com/MCEngine/actions) workflows, which pass
the injected token to Gradle.

| Workflow | Runs when | What it does |
|---|---|---|
| `publish.yml` | A pull request from `release/{version}` merges into `master`, or by hand on `master` | Checks `{version}` is the merged `project-version`, builds, tests, publishes `mcbackpack-api`, `mcbackpack-common` and `mcbackpack-bukkit`, then tags `v{version}`. |
| `release.yml` | A Publish run finishes successfully, or by hand with a tag | Builds `MCBackpack-{version}.jar` from `platforms/engine` and attaches it to the GitHub release for `v{version}`, with `wiki/logs/{Major}/{Minor}/{Patch}/CHANGELOG.md` as the notes. |

An ordinary merge into `master` publishes nothing: a version ships only by merging its
`release/{version}` pull request.

---

## 3. Local builds

When building or publishing locally, export the two variables yourself before running the
Gradle wrapper:

```bash
export GITHUB_ACTOR=your_github_username
export GITHUB_TOKEN=your_github_token

./gradlew build
```

Both the plugin repository in `settings.gradle` and the publishing repository the convention
plugin adds read these two environment variables.

---

## 4. gradle.properties

The root `gradle.properties` always defines these four project coordinates:

```properties
git-org-name=your_github_organization
git-repository=your_repository_name
project-group=io.github.mcvalac
project-version=0.0.0
```

Consumer credentials for GitHub Packages belong in your user level
`~/.gradle/gradle.properties`, kept outside the project so they are never committed:

```properties
gpr.user=your_github_username
gpr.key=your_github_token
```

---

## 5. Consuming the published packages

Other plugins resolve MCBackpack's `api`, `common`, and `bukkit` artifacts from the GitHub
Packages registry for `MCValac/mcbackpack`, which always requires authentication even for
public packages. The full consumer setup — repository block, credentials, and `compileOnly`
dependency declarations — is documented in [Developer API Usage](api.md#1-dependency-import).
