---
name: 2026-12-04 Update Agent Docs
description: Rebuilt AGENTS.md and .agents/ to follow the agent docs rules, moving the old index, rule and memory files into the new layout.
tags:
  - agents/history
  - area/agent-docs
date: 2026-12-04
related:
  - "[Maintain Agent Docs](../../../skills/maintain-agent-docs/SKILL.md)"
---

# 2026-12-04 Update Agent Docs

## Summary

The agent docs moved from `index/`, `rule/`, `credentials/`, `gradle/`, `wiki/context/` and `memory/` into domain folders plus `skills/`, `state/`, `history/` and `decisions/`. No code, version or build file changed.

## Changes

- `AGENTS.md`: rewritten as the entry index with relative links.
- `.agents/architecture/module-layout.md`, `.agents/bukkit/host-bridges.md`, `.agents/build/github-credentials.md`, `.agents/build/gradle-properties.md`, `.agents/conventions/code-style.md`, `.agents/platforms/*/*-concurrency.md`: moved and renamed from `architecture/`, `credentials/`, `gradle/`, `rule/` and `platforms/`.
- `.agents/wiki/wiki-sync-rules.md`: moved from `wiki/context/repository-map.md`; layout went to `AGENTS.md`.
- `.agents/build/gradle-build.md`, `.agents/ci/release-workflows.md`, `.agents/platforms/plugin-descriptors.md`: created.
- `.agents/skills/`: three skills updated to the skill template; `build-and-test.md`, `cut-a-release.md`, `maintain-agent-docs.md` created.
- `.agents/state/`, `.agents/decisions/`: created (three state files, index, records 0001 to 0004).
- `.agents/history/`: four task records moved from `memory/tasks/`; index created.
- Removed: `.agents/index/` (four files), `.agents/README.md`.
- `.gitignore`: stale comment fixed; `!.agents/**/build/` added so the `build/` docs folder is tracked.

## Verification

- `./gradlew build`: not run.

## Agent Docs Updated

- [Maintain Agent Docs](../../../skills/maintain-agent-docs/SKILL.md): created.
- [[project-status]]: created.
