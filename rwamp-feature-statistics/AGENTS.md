# rwamp-feature-statistics — Module Notes

> **Project-wide conventions**: See [root AGENTS.md](../AGENTS.md) for
> requirements documentation, architecture practices, git commit rules,
> coding conventions, testing discipline, and the verification protocol.
>
> This file covers module-specific details not covered in the root guide.

## Module Purpose

Router observability: per-realm message counting and a statistics query
procedure.


## Key Types

| Type | Role |
|------|------|
| `WampStatistics` | Per-realm counter store (`ConcurrentHashMap<String, ProcessorStatistics>`); `snapshot()` combines realms |
| `StatisticsTransport` | `WampTransport` decorator — counts outbound on `send()`, inbound on `receive()`, then forwards |


## Module Invariants

- The statistics path is a TRANSPORT decorator: it must stay transparent —
  never alter, drop, or reorder messages while counting.
- Counters are per-realm; the query procedure returns the combined snapshot.

