---
name: Known Issues
description: Known bugs, limitations, and technical debt currently present in the mcbackpack repository.
tags:
  - agents/state
updated: 2026-12-22
---

# Known Issues

## No Tests Outside common and tools ^no-bukkit-tests

- **Where:** `api/`, `bukkit/`, `platforms/`
- **Symptom:** only `common` and `tools` have unit tests; commands, listeners, schedulers and the entry point have none, and no live server run is recorded.
- **Workaround:** none.
- **Evidence:** [[gradle-build#Tests]].
