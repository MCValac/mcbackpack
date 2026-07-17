# Environment Variables

[← Back to README](../README.md)

MCBackpack is a Minecraft plugin, so its **runtime** behaviour is configured through
`config.yml` rather than environment variables — see [Configuration](configuration.md) for
every runtime option. This document covers the **build and publishing** environment: the
variables and Gradle properties used to resolve the published artifacts, consume the
MCIdentity soft dependency, and publish to GitHub Packages.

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

The build resolves GitHub credentials from these two variables. Both consuming private
packages (the MCIdentity soft dependency) and publishing to GitHub Packages read the same
pair:

```bash
GITHUB_ACTOR=your_github_username
GITHUB_TOKEN=your_github_token
```

| Variable | Required | Purpose |
|---|---|---|
| `GITHUB_ACTOR` | yes (for dependency resolution and publishing) | GitHub username used as the GitHub Packages Maven registry credential. |
| `GITHUB_TOKEN` | yes (for dependency resolution and publishing) | Personal Access Token (classic). Needs `read:packages` to resolve dependencies and `write:packages` to publish. |

---

## 2. CI environment (GitHub Actions)

`GITHUB_ACTOR` and `GITHUB_TOKEN` are provided automatically inside GitHub Actions, so no
manual configuration is needed there. A publishing workflow can rely on the injected token:

```yaml
# .github/workflows (illustrative)
env:
  GITHUB_ACTOR: ${{ github.actor }}
  GITHUB_TOKEN: ${{ secrets.GITHUB_TOKEN }}
```

---

## 3. Local builds

When building or publishing locally, export the two variables yourself before running the
Gradle wrapper:

```bash
export GITHUB_ACTOR=your_github_username
export GITHUB_TOKEN=your_github_token

./gradlew build
```

The `build.gradle` credential block falls back to these environment variables when the
matching Gradle properties are not set:

```groovy
username = project.findProperty("gpr.user") ?: System.getenv("GITHUB_ACTOR")
password = project.findProperty("gpr.key")  ?: System.getenv("GITHUB_TOKEN")
```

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
