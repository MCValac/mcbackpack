---
name: Known Issues
description: Known bugs, limitations, and technical debt currently present in the mcbackpack repository.
tags:
  - agents/state
updated: 2026-12-22
---

# Known Issues

## No Live Server Test ^no-live-test

- **Where:** `bukkit/`, and the MySQL, PostgreSQL and MongoDB backends in `common/`
- **Symptom:** commands, listeners and the entry point run in no test, only their parts that need no server; the three database servers are never connected to. No live server run is recorded.
- **Workaround:** none.
- **Evidence:** [[gradle-build#Tests]].
