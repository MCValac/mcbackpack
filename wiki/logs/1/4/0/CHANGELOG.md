# Changelog — 1.4.0

**Released:** 2026-11-12

A minor release. Every MCBackpack AI tool names a permission node, so MCAgents 6.9.0 and
later only offer a player the tools they may use and no tokens go on the rest.

## Added

- `PluginTool#getPermission()`, answered to MCAgents through the tool adapter (#18).
- `mcbackpack.tool.mcbackpack_list_my_backpacks` (`default: true`) for `mcbackpack_list_my_backpacks` (#18).
- `mcbackpack.tool.mcbackpack_get_held_backpack` (`default: true`) for `mcbackpack_get_held_backpack` (#18).

## Upgrading

Drop in the new jar. Players keep the tools they have today; deny a node to hide one.
Older MCAgents versions ignore the nodes.
