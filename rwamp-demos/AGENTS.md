# rwamp-demos — Module Notes

> **Project-wide conventions**: See [root AGENTS.md](../AGENTS.md) for
> requirements documentation, architecture practices, git commit rules,
> coding conventions, testing discipline, and the verification protocol.
>
> This file covers module-specific details not covered in the root guide.

## Module Purpose

Executable usage examples for every RWAMP feature — self-contained classes
showing message flow, trade-offs, and resource implications (simple,
composite, and scenario demos incl. DistributedRouting and
TestamentLifecycle).


## Key Types

| Type | Role |
|------|------|
| `DemoRunner` | Entry point — runs all demos or a single one |
| `simple/*` | Basic RPC, pub/sub, session management |
| `composite/*` | Multi-client/multi-topic/multi-realm scenarios |


## Module Invariants

- Demos are out of scope for the coverage floor (demo apps, not
  production code) — they must stay runnable end-to-end instead of being
  unit-tested.

