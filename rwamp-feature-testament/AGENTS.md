# rwamp-feature-testament — Module Notes

> **Project-wide conventions**: See [root AGENTS.md](../AGENTS.md) for
> requirements documentation, architecture practices, git commit rules,
> coding conventions, testing discipline, and the verification protocol.
>
> This file covers module-specific details not covered in the root guide.

## Module Purpose

WAMP Advanced Profile testaments — schedule events for automatic
publication when sessions close (analog of MQTT Last Will and Testament).


## Key Types

| Type | Role |
|------|------|
| `TestamentManager` | Per-session testament store; scopes `SCOPE_DESTROYED` (abnormal close) and `SCOPE_CLOSED` (any close); `publishAll(sessionId, broker)` |
| `TestamentApi` | Registers the testament meta procedures |


## Module Invariants

- Scope semantics: DESTROYED fires only on abnormal close; CLOSED fires on
  any close. Mixing the scopes changes when publications land — keep them
  distinct in tests.
- Testaments for a session are flushed in the session-close path; there is
  no manual flush API for application code.

