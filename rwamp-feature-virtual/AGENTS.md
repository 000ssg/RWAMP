# rwamp-feature-virtual — Module Notes

> **Project-wide conventions**: See [root AGENTS.md](../AGENTS.md) for
> requirements documentation, architecture practices, git commit rules,
> coding conventions, testing discipline, and the verification protocol.
>
> This file covers module-specific details not covered in the root guide.

## Module Purpose

Virtual WAMP sessions representing remote identities (e.g. HTTP users)
inside the WAMP session model; visible to session meta procedures and
testament publishing.


## Key Types

| Type | Role |
|------|------|
| `VirtualSessionManager` | Lifecycle: atomic session-ID allocation (`AtomicLong`), creates `WampSession` with the given auth context, stores for lookup |
| `VirtualSessionApi` | Registers `virtual_session.register` / `virtual_session.unregister`; register calls `router.sessionJoined()` so meta procedures see the session |


## Module Invariants

- A virtual session that is not passed through `router.sessionJoined()`
  is invisible to session meta procedures — the register handler must do it.
- Session-ID allocation is the only shared mutable counter in the module;
  keep it `AtomicLong`.

