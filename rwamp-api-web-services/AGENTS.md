# rwamp-api-web-services — Module Notes

> **Project-wide conventions**: See [root AGENTS.md](../AGENTS.md) for
> requirements documentation, architecture practices, git commit rules,
> coding conventions, testing discipline, and the verification protocol.
>
> This file covers module-specific details not covered in the root guide.

## Module Purpose

Discovers API operations from web-service annotations (JAX-RS, Jakarta EE,
or any annotation set) via dynamic class loading. Weak-dependency pattern:
no compile-time dependency on the target annotation library.


## Key Types

| Type | Role |
|------|------|
| `AnnotationScanner` | Facade over `ClassLoader.loadClass()` for dynamic annotation inspection; annotation names held as plain strings |


## Module Invariants

- Weak dependency is a contract: missing annotation classes must make the
  provider report non-operable, never throw `ClassNotFoundException` at the
  caller.

