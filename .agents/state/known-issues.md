---
name: Known Issues
description: Known bugs, limitations, and technical debt currently present in the mcbackpack repository.
tags:
  - agents/state
updated: 2026-12-04
---

# Known Issues

## No Tests Outside common and tools ^no-bukkit-tests

- **Where:** `api/`, `bukkit/`, `platforms/`
- **Symptom:** only `common` and `tools` have unit tests; commands, listeners, schedulers and the platform entry points have none, and no live server run is recorded.
- **Workaround:** none.
- **Evidence:** [[gradle-build#Tests]].
