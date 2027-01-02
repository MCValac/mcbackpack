---
name: Held Backpack Tools
description: Release 4.12.0, the AI changes and deletes the backpack an operator holds.
tags:
  - agents/history
date: 2027-01-02
---

# Held Backpack Tools

- `IMCBackpackDB.delete` deletes a backpack for the holder of its lock, in every backend. The central server needs MCEngine/server-axum 1.16.0 for it.
- `BackpackRemoval` locks, checks and deletes; `MCBackpackProvider.delete` is its API.
- `HeldBackpackChangeTool` holds the two AI tools. A backpack with items or a password goes only with `with_items`.
