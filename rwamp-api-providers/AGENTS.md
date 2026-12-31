# rwamp-api-providers — Module Notes

> **Project-wide conventions**: See [root AGENTS.md](../AGENTS.md) for
> requirements documentation, architecture practices, git commit rules,
> coding conventions, testing discipline, and the verification protocol.
>
> This file covers module-specific details not covered in the root guide.

## Module Purpose

API description providers — turn Java classes into a normalized API model.
Multiple provider styles: getter/setter introspection, manual definition,
annotation-based discovery, and a combiner.


## Key Types

| Type | Role |
|------|------|
| `ApiProvider` | Provider SPI — exposes the API model for a target |
| `GetterSetterApiProvider` | Derives the model from bean getters/setters |
| `ManualApiProvider` | Model built by explicit declaration |
| `AnnotationBasedApiProvider` | Model from `@ApiService` / `@Operation` / `@ApiParam` annotations |
| `CombinedApiProvider` | Merges multiple providers' models |
| `annotations/*` | `@ApiService`, `@Operation`, `@ApiParam`, `@ApiProperty`, `@ApiAccess`, `@ApiIgnore`, `@HttpMethod`, `@In` |
| `model/*` | `ApiParameter`, `ApiDataType`, and the normalized model types |


## Module Invariants

- Providers are interchangeable behind `ApiProvider` — publishers must
  depend on the SPI, never on a concrete provider.

