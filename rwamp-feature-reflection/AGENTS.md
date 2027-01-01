# rwamp-feature-reflection — Module Notes

> **Project-wide conventions**: See [root AGENTS.md](../AGENTS.md) for
> requirements documentation, architecture practices, git commit rules,
> coding conventions, testing discipline, and the verification protocol.
>
> This file covers module-specific details not covered in the root guide.

## Module Purpose

Runtime introspection of the router — lists and describes registered
procedures, topics, and user-defined types; backs dynamic client discovery
and the REST bridge.


## Key Types

| Type | Role |
|------|------|
| `ReflectionRegistry` | Mirrors the Dealer's procedure registry and Broker's topic subscriptions; holds type/error definitions from `wamp.reflect.define` |
| `ReflectionApi` | Registers the `wamp.reflect.*` meta procedures |


## Module Invariants

- The registry MIRRORS the dealer/broker registries — it must be updated at
  the same points the real registries are (register/unregister/subscribe),
  otherwise discovery results go stale.

