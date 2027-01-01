# rwamp-api-publishers — Architecture

## Module Purpose

Publishers: render the normalized API model from `rwamp-api-providers`
(`ApiDefinition` → `ApiGroup` → `ApiOperation`) into target formats —
OpenAPI documents, JSDoc, WAMP procedure documentation, and REST.

## Key Abstractions

### ApiPublisher (SPI)

The strategy interface every publisher implements — renders one model to one
target.

### Publishers

- **`openapi/OpenApiPublisher`** — OpenAPI 3.1.x document generation (JSON and
  YAML); `OpenApiSpecGenerator` builds the spec structure.
- **`jsdoc/JsDocPublisher`** — JSDoc-style output.
- **`wamp/WampApiPublisher`** — exposes the API as WAMP procedures on a router
  (procedural documentation over the WAMP protocol).
- **`rest/RestPublisher`** — REST-style output.
- **`UnifiedApiPublisher`** — facade fanning one publish call out to several
  publishers; returns a per-target result.

## Design Notes

- Publishers consume ONLY the normalized model — no publisher re-introspects
  Java classes directly (module invariant, see AGENTS.md).
- Strategy pattern mirrors `rwamp-api-providers`: adding a new target format
  means a new `ApiPublisher` implementation, no changes to consumers.
- `UnifiedApiPublisher` is the single entry point for "publish everywhere"
  flows; individual publishers remain directly usable.

## Thread Safety

Publishers hold no shared mutable state; a `UnifiedApiPublisher` instance
fans out sequentially across its publishers.

## Source Structure

```
rwamp-api-publishers/src/main/java/ssg/rwamp/api/publisher/
├── ApiPublisher.java             — publisher SPI
├── UnifiedApiPublisher.java      — fan-out facade
├── openapi/
│   ├── OpenApiPublisher.java     — OpenAPI 3.1.x JSON/YAML
│   └── OpenApiSpecGenerator.java — spec structure builder
├── jsdoc/JsDocPublisher.java
├── wamp/WampApiPublisher.java    — WAMP procedure registration output
└── rest/RestPublisher.java

rwamp-api-publishers/src/test/java/ssg/rwamp/api/publisher/
├── OpenApiPublisherTest.java
├── JsDocPublisherTest.java
├── WampApiPublisherTest.java
├── RestPublisherTest.java
├── UnifiedApiPublisherTest.java
└── SampleService.java — fixture
```
