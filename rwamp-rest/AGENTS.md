# rwamp-rest — Module Notes

> **Project-wide conventions**: See [root AGENTS.md](../AGENTS.md) for
> requirements documentation, architecture practices, git commit rules,
> coding conventions, testing discipline, and the verification protocol.
>
> This file covers module-specific details not covered in the root guide.

## Module Purpose

HTTP REST → WAMP bridge: translates HTTP method + path into WAMP procedure
URIs, manages virtual sessions for HTTP callers, and maps WAMP results back
to HTTP responses.


## Key Types

| Type | Role |
|------|------|
| `RestWampBridge` | Central bridge: resolves procedure URIs, reuses one virtual session per auth identity (`authIdToSession`), routes the call, maps the WAMP result to an HTTP response |


## Module Invariants

- One virtual session PER auth identity is reused across requests — do not
  create a new session per HTTP request (session explosion).
- Depends on `rwamp-feature-virtual` (session identity) and
  `rwamp-feature-reflection` (procedure discovery); the bridge does not
  re-implement either.

