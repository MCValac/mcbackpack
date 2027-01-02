# MCAgents AI Tools

[← Back to README](../README.md)

When [MCAgents](https://github.com/MCPaimon/mcagents) is installed, MCBackpack registers five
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

The tools are filed under the MCAgents category `mcbackpack`. Three only read. The others change something, after a person confirms. Giving a backpack is also in the category `reward`, so other plugins can give it as a reward.

| Tool | Arguments | Answers with |
|---|---|---|
| `mcbackpack_list_my_backpacks` | `limit` (1–20, default 10) | The backpacks the caller's account owns, oldest first: size, used slots and an item line per item type. |
| `mcbackpack_get_held_backpack` | none | The same description of the backpack in the caller's main hand. |
| `mcbackpack_get_player_backpacks` | `player`, a name or a UUID, also offline | Up to 20 backpacks the player owns, oldest first: size, whether a password protects it, and without one what it holds. |
| `mcbackpack_give_backpack` | `player`, `size` (default 27) | Gives an online player a new backpack, as `/bp give` does. |
| `mcbackpack_edit_held_backpack` | `texture`, `name` | Changes the texture or the name of the backpack in the caller's main hand. |
| `mcbackpack_delete_held_backpack` | `with_items` (default false) | Deletes the backpack in the caller's main hand for good. One that holds items or has a password is refused unless `with_items` is true, which destroys the items too. |

The caller's account is the one their backpacks are recorded under (see
[System Architecture §4.1](system.md#41-owner-accounts)): always the player account
(`player` + the player UUID), whatever profession they wear. A backpack locked with a password is listed
with its size only; its contents stay hidden. The list also hides the contents of a backpack the player
does not carry, because the recorded owner stays the same when a backpack is sold.

---

## 2. Who may call them

The two reading tools answer only an online, in-game player. The server, the console and any caller MCAgents cannot name
get `Error: This tool is only available to an in-game player.` They take no player, so they only read the caller's own
backpacks. The other tools are for operators.

---

## 3. How they are bound

The tools implement `AgentTool` from [MCLibs](https://github.com/MCEngine/mclibs). On
enable MCBackpack looks up the `AgentService` MCAgents registered and hands it the tools;
an MCAgents version without that service gets none. The inventory of a player is read on the
player's own thread, and stored contents off the game threads, so the tools are safe on Folia.

The module is published as `io.github.mcvalac:mcbackpack-tools`.

---

## 4. Known limits

- MCAgents has no way to unregister a tool. After reloading MCBackpack alone, the old tools
  answer with an error until MCAgents restarts as well.
- The central backend needs `MCEngine/server-axum` newer than 1.0.0. While the server cannot be
  read, the tools find no backpacks.

## Permissions

Every tool has a permission node. MCAgents only offers a player the
tools they are OP for or hold the node of, so nobody spends tokens on a tool they cannot
use, and checks the node again when the tool runs. The server caller is never
restricted.

| Tool | Node | Default |
|---|---|---|
| `mcbackpack_list_my_backpacks` | `mcbackpack.tool.mcbackpack_list_my_backpacks` | `true` |
| `mcbackpack_get_held_backpack` | `mcbackpack.tool.mcbackpack_get_held_backpack` | `true` |
| `mcbackpack_get_player_backpacks` | `mcbackpack.tool.mcbackpack_get_player_backpacks` | `op` |
| `mcbackpack_give_backpack` | `mcbackpack.tool.mcbackpack_give_backpack` | `op` |
| `mcbackpack_edit_held_backpack` | `mcbackpack.tool.mcbackpack_edit_held_backpack` | `op` |
| `mcbackpack_delete_held_backpack` | `mcbackpack.tool.mcbackpack_delete_held_backpack` | `op` |

`mcbackpack.tool.*` grants every tool with a `true` default; deny one node to hide that tool from a player.

## Ask the AI

| Command | Permission | What it does |
| --- | --- | --- |
| `/bp ask <text>` | `mcbackpack.ask` | Asks the AI one question or gives it one task. |
| `/bp chat [text]` | `mcbackpack.chat` | Starts a conversation. Write in the chat, and type `exit` to end it. |

These need MCAgents and MCAgentsChat. The AI gets only the tools of this plugin that you may use yourself, so an answer
costs few tokens. It asks before it changes something, as your `/agents mode` says. Wait for an answer before you send
the next message. Everyone has both permissions.
Changing settings also needs `mcbackpack.settings`, and reading or changing text files in the folder of MCBackpack needs
`mcbackpack.files`. Operators have both.
## Event and audit log

MCBackpack writes what happens to the log of MCLibs. `/bp log events` shows it, and `/bp log audit` shows who changed what.
Both need `mcbackpack.log`, which operators have. Whoever has it can also ask the AI, with `/bp ask`.

| Entry | Log | What it says |
| --- | --- | --- |
| `backpack.created` | event | A backpack was made: its id, size and owner. |
| `backpack.given` | audit | A player was given a new backpack: the size. |
| `backpack.claimed` | event | A player took over a backpack without an owner. |
| `backpack.opened` | event | A backpack was opened, or was open on another server. |
| `backpack.stored` | event | The items were stored. Which items is never written. |
| `backpack.texture_changed` | audit | A backpack got another texture. |
| `backpack.deleted` | audit | A backpack was deleted with what it held. |
| `backpack.password_set` | audit | A backpack got a password. The password is never written. |
| `backpack.password_tried` | audit | Someone typed a password, and whether it was right. |
| `backpack.password_removed` | audit | The password was removed. |

Every use of a command, every menu a player opens, every use of an AI tool, each changed setting, failed and slow
database calls, warnings, the start and the stop are written too. The log never holds chat, passwords, tokens, keys,
addresses, coordinates or items. [The log of every plugin](https://github.com/MCEngine/mclibs/blob/master/wiki/guides/logs.md)
explains the filters and how long entries are kept.
