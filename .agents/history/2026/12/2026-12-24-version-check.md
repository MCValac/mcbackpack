---
name: Plugin Class and Version Check
description: Left only start and stop in the plugin class, with the API in the provider.
tags:
  - agents/history
date: 2026-12-24
---

# Plugin Class and Version Check

## Plugin Class

- `MCBackpackPlugin` holds only the calls of the server. `MCBackpackLifecycle` starts and stops the parts, as the plugin class did before.
- Compiles against MCLibs 0.5.0, which a server now needs.
