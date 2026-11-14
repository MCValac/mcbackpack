# MCAgents AI Tools

[← Back to README](../README.md)

When [MCAgents](https://github.com/MCPaimon/mcagents) is installed, MCBackpack registers two
AI tools with it, so a player's agent can answer questions such as "which backpacks do I
own?" or "what is in the backpack I'm holding?". MCAgents is a **soft dependency**: without
it MCBackpack runs unchanged and registers nothing.

**Contents**

1. [The tools](#1-the-tools)
2. [Who may call them](#2-who-may-call-them)
3. [How they are bound](#3-how-they-are-bound)
4. [Known limits](#4-known-limits)

---

## 1. The tools

Both tools are filed under the MCAgents category `mcbackpack` and are read-only.

| Tool | Arguments | Answers with |
|---|---|---|
| `mcbackpack_list_my_backpacks` | `limit` (1–20, default 10) | The backpacks the caller's account owns, oldest first: size, used slots and an item line per item type. |
| `mcbackpack_get_held_backpack` | none | The same description of the backpack in the caller's main hand. |

The caller's account is the one their backpacks are recorded under (see
[System Architecture §4.1](system.md#41-owner-accounts)): always the player account
(`player` + the player UUID), whatever profession they wear. A backpack locked with a password is listed
with its size only; its contents stay hidden.

---

## 2. Who may call them

Only an online, in-game player. The server, the console and any caller MCAgents cannot name
get `Error: This tool is only available to an in-game player.` No argument names another
player, so a tool can only ever read the caller's own backpacks, and no permission node is
needed.

---

## 3. How they are bound

MCBackpack never compiles against MCAgents. The `tools` module holds the tool definitions
and `MCAgentsToolAdapter`, which builds a `java.lang.reflect.Proxy` of
`io.github.mcpaimon.mcagents.tools.AITool` from the MCAgents plugin's class loader. On enable,
`bukkit.agents.MCAgentsBridge` calls MCAgents' `registerCategory` (when the installed version
has it) and `registerTool` for each tool. `softdepend: [MCIdentity, MCAgents, MCMultiverse, MCRealm]` in `plugin.yml`
makes MCAgents enable first. Item stacks are read and decoded on the player's own thread, so
the tools are safe on Folia.

The module is published as `io.github.mcvalac:mcbackpack-tools`.

---

## 4. Known limits

- MCAgents has no way to unregister a tool. After reloading MCBackpack alone, the old tools
  answer with an error until MCAgents restarts as well.
- On the central backend, listing needs the central server's
  `GET /v1/accounts/{type}/{uuid}/backpacks` route; a server without it lists nothing.

## Permissions

Every tool has a permission node. MCAgents 6.9.0 and later only offer a player the
tools they are OP for or hold the node of, so nobody spends tokens on a tool they cannot
use, and they check the node again when the tool runs. The server caller is never
restricted. Older MCAgents versions ignore the nodes.

| Tool | Node | Default |
|---|---|---|
| `mcbackpack_list_my_backpacks` | `mcbackpack.tool.mcbackpack_list_my_backpacks` | `true` |
| `mcbackpack_get_held_backpack` | `mcbackpack.tool.mcbackpack_get_held_backpack` | `true` |

`mcbackpack.tool.*` grants every tool with a `true` default; deny one node to hide that tool from a player.
