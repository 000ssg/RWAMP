# rwamp-feature-reflection — Architecture

## Module Purpose

Provide runtime introspection of the WAMP router — listing and describing procedures, topics, and type definitions. Enables dynamic client discovery and tooling integration.

## Key Abstractions

### ReflectionRegistry

Mirrors the Dealer's procedure registry and the Broker's topic subscriptions. Maintains:
- Procedure URIs with details (callee count, options)
- Topic URIs with subscription details (subscriber count, options)
- Type/error definitions (user-defined via `wamp.reflect.define`)

```mermaid
classDiagram
    class ReflectionRegistry {
        +getProcedures() Set<String>
        +getProcedureDetails() Map<String, Map>
        +getTopics() Set<String>
        +getPrefixTopics() Set<String>
        +getWildcardTopics() Set<String>
        +getTopicDetails() Map<String, Map>
        +getDefinitions() Map<String, Map>
        +define(name, metadata)
    }
```

### ReflectionApi

Static utility that creates handlers for 8 introspection procedures. Each handler delegates to the `ReflectionRegistry`.

## Thread Safety

- `ReflectionRegistry` uses `ConcurrentHashMap` for definitions
- Collections are returned as unmodifiable copies

## Extension Points Used

| Extension | From lego-flow | Purpose |
|-----------|---------------|---------|
| `WampRouter.getDealer()` | WampRouter | Access Dealer for procedure introspection |
| `WampRouter.getBroker()` | WampRouter | Access Broker for topic introspection |
| `WampRouter.registerMetaProcedure()` | WampRouter | Register introspection procedures |

## Source Structure

```
rwamp-feature-reflection/src/main/java/ssg/rwamp/feature/reflection/
├── ReflectionApi.java     — register/unregister 8 introspection procedures
└── ReflectionRegistry.java — procedure/topic/type tracking

rwamp-feature-reflection/src/test/java/ssg/rwamp/feature/reflection/
├── InMemoryTransport.java      — local copy
├── ReflectionApiTest.java      — end-to-end procedure/topic queries
└── ReflectionRegistryTest.java — registry state management
```

## Design Notes

- `createRegistry(router)` factory method extracts Dealer and Broker from router
- Procedure and topic details return `Map<String, Object>` for protocol compatibility
- Topic list returns 3 lists: exact, prefix, wildcard topics
- `defineHandler` stores type/error metadata in `ConcurrentHashMap`
