# rwamp-feature-session — Module Notes

> **Project-wide conventions**: See [root AGENTS.md](../AGENTS.md) for
> requirements documentation, architecture practices, git commit rules,
> coding conventions, testing discipline, and the verification protocol.
>
> This file covers module-specific details not covered in the root guide.

## Module Purpose

Session meta procedures (WAMP Advanced Profile): `session.kill`, `session.killall`,
`session.interrupt`. Lets any client request lifecycle management of other sessions.


## Key Types

| Type | Role |
|------|------|
| `SessionTransportTracker` | Thread-safe sessionId → `WampTransport` map; the router does not track this, so the app must call `track()` on join and `untrack()` on close |
| `SessionMetaApi` | Registers the meta-procedure handlers (kill/killall/interrupt), each capturing the tracker |


## Module Invariants

- Kill/interrupt act on the tracked transport — sessions that were never
  `track()`ed are not reachable (documented limitation, not a bug).
- The tracker is the single source of truth for "who is alive"; do not keep
  a second session→transport map in application code.

