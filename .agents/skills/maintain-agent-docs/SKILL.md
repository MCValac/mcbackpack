---
name: maintain-agent-docs
description: How the agent docs of mcbackpack are organized and how to keep them current after every task in this repository.
metadata:
  tags: agents/skill area/agent-docs
  related: "project-status open-work history-index"
  updated: "2026-12-24"
---

# Maintain Agent Docs

Keep `AGENTS.md` and `.agents/**` accurate after every change to mcbackpack.

## When to Use

- At the start and end of every task that reads or changes this repository.

## Conventions

- `AGENTS.md` and everything under `.agents/` are written for AI agents. Human-facing documentation lives in `README.md` and `wiki/`. Do not copy it into `.agents/`.
- These docs cover only mcbackpack. Integrations with other repositories are documented at the contract level only (names, versions, config keys, code paths), with no links into those repositories.
- Folder map:

| Folder | Content |
|--------|---------|
| `.agents/architecture/` | Module layout and boundaries. |
| `.agents/bukkit/` | Host bridges to MCIdentityProfessions and MCAgents. |
| `.agents/build/` | Gradle build, properties and GitHub credentials. |
| `.agents/ci/` | GitHub Actions workflows. |
| `.agents/conventions/` | Code style. |
| `.agents/platforms/` | Plugin descriptor and per-platform concurrency. |
| `.agents/wiki/` | Rules for syncing `wiki/` and `README.md`. |
| `.agents/skills/{skill-name}/SKILL.md` | Procedures for changing this repository, one folder per skill. |
| `skills/{skill-id}/SKILL.md` | Published procedures for developers of other plugins. Public contract only. |
| `.agents/state/` | `project-status.md`, `open-work.md`, `known-issues.md`. |
| `.agents/history/` | `history-index.md` and `{YYYY}/{MM}/{YYYY-MM-DD}-{slug}.md`. |
| `.agents/decisions/` | `decisions-index.md` and `{NNNN}-{slug}.md`. |

- File names are lowercase kebab-case and unique across all of `.agents/`.
- Inside `.agents/`, link with wikilinks by file name, for example `[[project-status]]` or `[[project-status|Project Status]]`. In `AGENTS.md`, use relative Markdown links.
- Every file starts on line 1 with frontmatter: `name`, then `description`, then optional `tags`, `aliases`, `related` (quoted wikilinks), `updated`, `date`, `status`, `source-paths`. Give exactly one type tag: `agents/entry`, `agents/overview`, `agents/domain`, `agents/skill`, `agents/state`, `agents/history` or `agents/decision`.

## Steps

1. Read `AGENTS.md`, then [[project-status]], [[open-work]] and [[known-issues]], then the docs whose `source-paths` cover the files you will change.
2. While working, fix every doc a change makes inaccurate. Each skill works with only its own file. When a provider function changes, the `skills/` file that shows it changes in the same commit. Update `AGENTS.md` when a directory, module or `.agents/` file is added, moved or removed.
3. Record unfinished work in [[open-work]] and remove finished items. Record new bugs in [[known-issues]] and remove fixed ones.
4. Record significant technical choices as a new `{NNNN}-{slug}.md` in `.agents/decisions/` and add it to [[decisions-index]].
5. Write a history entry `.agents/history/{YYYY}/{MM}/{YYYY-MM-DD}-{slug}.md` and add it at the top of [[history-index]]. Never rewrite old entries.
6. Update [[project-status]]: snapshot, capabilities, build and test health, versions, and the Last Change link.
7. Set `updated` to the date from `date +%F` on every file you changed or re-verified.
8. Check that file names are unique, every wikilink resolves, and every file begins with `---`.
   ```bash
   find .agents -name '*.md' -exec basename {} \; | sort | uniq -d
   for f in AGENTS.md $(find .agents skills -name '*.md' -not -path '.agents/plans/*'); do head -n1 "$f" | grep -qx -- '---' || echo "$f"; done
   ```

## Related

- [[project-status|Project Status]]
- [[history-index|History Index]]
