# rwamp-feature-rerouting — Module Notes

> **Project-wide conventions**: See [root AGENTS.md](../AGENTS.md) for
> requirements documentation, architecture practices, git commit rules,
> coding conventions, testing discipline, and the verification protocol.
>
> This file covers module-specific details not covered in the root guide.

## Module Purpose

Cross-realm RPC forwarding: detects reroute options in CALL messages and
forwards the call to the target realm's Dealer.


## Key Types

| Type | Role |
|------|------|
| `ReroutingApi` | Registers `wamp.reroute.call`; extracts the `reroute` option, resolves the target realm via `RealmManager`, forwards to the target Dealer |


## Module Invariants

- The CALL is forwarded to the TARGET realm's dealer — the caller's own
  realm must not process it; the result path returns across realms.

