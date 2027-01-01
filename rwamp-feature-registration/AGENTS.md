# rwamp-feature-registration — Module Notes

> **Project-wide conventions**: See [root AGENTS.md](../AGENTS.md) for
> requirements documentation, architecture practices, git commit rules,
> coding conventions, testing discipline, and the verification protocol.
>
> This file covers module-specific details not covered in the root guide.

## Module Purpose

Pattern-based procedure registration with exact / prefix / wildcard
matching — flexible dispatch without registering every URI explicitly.


## Key Types

| Type | Role |
|------|------|
| `RegistrationInterceptor` | Message filter between transport and router: captures REGISTER with a match type into the `PatternRegistry`, dispatches matching CALLs directly to the callee, passes everything else through |
| `PatternRegistry` | Pattern → registration store with exact/prefix/wildcard matching |


## Module Invariants

- The interceptor is a PASS-THROUGH for non-matching messages — any message
  type it cannot classify MUST reach the router unmodified.
- Pattern matching precedence: exact > prefix > wildcard (verify in tests).

