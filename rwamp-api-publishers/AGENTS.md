# rwamp-api-publishers — Module Notes

> **Project-wide conventions**: See [root AGENTS.md](../AGENTS.md) for
> requirements documentation, architecture practices, git commit rules,
> coding conventions, testing discipline, and the verification protocol.
>
> This file covers module-specific details not covered in the root guide.

## Module Purpose

Publishers — render the normalized API model into target formats: OpenAPI
spec, JSDoc, WAMP procedure documentation, and REST.


## Key Types

| Type | Role |
|------|------|
| `ApiPublisher` | Publisher SPI — renders a model to one target |
| `UnifiedApiPublisher` | Fan-out to multiple publishers |
| `openapi/*` | `OpenApiPublisher` + `OpenApiSpecGenerator` (OpenAPI document generation) |
| `jsdoc/JsDocPublisher` | JSDoc output |
| `wamp/WampApiPublisher` | WAMP procedure documentation output |
| `rest/RestPublisher` | REST output |


## Module Invariants

- Publishers consume the normalized model from `rwamp-api-providers` —
  no publisher may re-introspect Java classes directly.

