# rwamp-api-providers — Architecture

## Module Purpose

API description providers: turn Java classes into the normalized API model
(`ApiDefinition` → `ApiGroup` → `ApiOperation`). Multiple provider styles
coexist behind one SPI so callers can pick the discovery mechanism that fits
(a bean, a manual spec, or annotations) without changing the downstream
publisher.

## Key Abstractions

### ApiProvider (SPI)

The strategy interface every provider implements. Publishers depend only on
this SPI — never on a concrete provider.

### Providers

- **`GetterSetterApiProvider`** — derives the model from JavaBean
  getters/setters.
- **`ManualApiProvider`** — the model is built by explicit declaration via a
  fluent builder (`ManualApiProvider.Builder` → group → operation
  configurators).
- **`AnnotationBasedApiProvider`** — scans `@ApiService` / `@Operation` /
  `@ApiParam` annotations and builds the model from them.
- **`CombinedApiProvider`** — merges the models produced by several providers.

### Model

The normalized model types (`model/`): `ApiDefinition`, `ApiGroup`,
`ApiOperation`, `ApiParameter` (+ `ApiParameterKind`), `ApiDataType`,
`ApiError`. These are the contract between providers (producers) and
publishers (consumers) in `rwamp-api-publishers`.

### Annotations

`annotations/` holds the marker/value annotations the annotation-based
provider understands: `@ApiService`, `@Operation`, `@ApiParam`, `@ApiProperty`,
`@ApiAccess`, `@ApiIgnore`, `@HttpMethod`, `@In`.

## Design Notes

- Strategy pattern: providers are interchangeable behind `ApiProvider`; the
  module's only stable contract is the SPI + model types.
- `ReflectionApiBuilder` is a helper for constructing model objects
  reflectively (used where metadata comes from reflection results).
- Providers are stateless or immutable — a provider instance can be reused
  across calls; the produced model is the data, the provider is the policy.

## Thread Safety

Providers hold no shared mutable state; instances are safe to share across
threads.

## Source Structure

```
rwamp-api-providers/src/main/java/ssg/rwamp/api/provider/
├── ApiProvider.java              — provider SPI
├── GetterSetterApiProvider.java  — bean getter/setter discovery
├── ManualApiProvider.java        — programmatic builder
├── AnnotationBasedApiProvider.java — annotation scanning
├── CombinedApiProvider.java      — merges multiple providers
├── builder/ReflectionApiBuilder.java
├── annotations/                  — @ApiService, @Operation, @ApiParam, ...
└── model/                        — ApiDefinition, ApiGroup, ApiOperation, ...

rwamp-api-providers/src/test/java/ssg/rwamp/api/provider/
├── GetterSetterApiProviderTest.java
├── ManualApiProviderTest.java
├── AnnotationBasedApiProviderTest.java
├── CombinedApiProviderTest.java
├── ReflectionApiBuilderTest.java
├── ApiDefinitionTest.java / ApiDataTypeTest.java
└── SampleService.java / SampleBean.java / UserEntity.java — fixtures
```
