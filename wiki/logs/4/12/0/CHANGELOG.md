# Changelog: 4.12.0

**Released:** 2027-01-02

## Added

- The AI can change the texture or the name of the backpack you hold, and delete it: `mcbackpack_edit_held_backpack` and `mcbackpack_delete_held_backpack`. They are for operators and ask for a confirmation.
- A backpack that holds items or has a password is deleted only when you say that the items may be destroyed.
- `MCBackpackProvider.delete` for other plugins.
- The audit log says which backpack was deleted.

With `database.type: central`, deleting needs server-axum 1.16.0.

## Upgrading

Stop the server, replace the jar and start it.
