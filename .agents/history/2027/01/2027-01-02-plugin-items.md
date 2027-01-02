---
name: Backpacks for Other Plugins by Name
description: Release 4.14.0, other plugins can name a new backpack, such as `mcbackpack:backpack_27`.
tags:
  - agents/history
date: 2027-01-02
---

# Backpacks for Other Plugins by Name

- `BackpackItems` registers with `PluginItemLookup` of MCLibs 0.21.0. MCPass used a plain `player_head` for a backpack because nothing told it how to make one.
- A used backpack is unique, also inside a bundle or a shulker box, so no plugin hands out copies that open the same contents.
