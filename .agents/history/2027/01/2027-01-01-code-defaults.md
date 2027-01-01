---
name: Default Settings in Code
description: The default settings moved from settings.yml into DefaultSettings and MCLibs 0.15.0 became required, version 4.10.0.
tags:
  - agents/history
date: 2027-01-01
---

# Default Settings in Code

- `settings.yml` is gone; `DefaultSettings.YAML` in `bukkit` holds every default and its comment, and `PluginSettings.load` takes it.
- The AI key and models come from the settings of MCLibs; MCLibs 0.15.0 is required. Version 4.10.0.
