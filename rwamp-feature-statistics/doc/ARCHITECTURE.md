# rwamp-feature-statistics — Architecture

## Module Purpose

Provide observability for WAMP routers through message counting and a statistics query procedure.

## Key Abstractions

### WampStatistics

Per-realm counter storage using `ConcurrentHashMap<String, ProcessorStatistics>`. Each realm has its own counter set. The `snapshot()` method returns a combined view.

### StatisticsTransport

Decorator wrapping any `WampTransport`. On each `send()`, it records the message type in the appropriate realm's statistics. On `receive()`, it also counts inbound messages.

```mermaid
sequenceDiagram
    participant App
    participant StatsTransport
    participant WampStatistics
    participant RealTransport
    
    App->>StatsTransport: send(WampMessage)
    StatsTransport->>WampStatistics: record(type, 1)
    StatsTransport->>RealTransport: forward send()
```

## Thread Safety

- `WampStatistics` uses `ConcurrentHashMap` internally
- `StatisticsTransport` is thread-safe via atomic counters in `WampStatistics`

## Extension Points Used

| Extension | From lego-flow | Purpose |
|-----------|---------------|---------|
| `WampRouter.registerMetaProcedure()` | WampRouter | Register statistics query |

## Source Structure

```
rwamp-feature-statistics/src/main/java/ssg/rwamp/feature/statistics/
├── StatisticsApi.java         — register/unregister statistics meta procedure
├── StatisticsTransport.java   — WampTransport decorator with counting
└── WampStatistics.java        — per-realm counter storage

rwamp-feature-statistics/src/test/java/ssg/rwamp/feature/statistics/
├── InMemoryTransport.java     — local copy
├── StatisticsApiTest.java     — query flows
├── StatisticsTransportTest.java — decorator counting
└── WampStatisticsTest.java    — counter logic
```

## Design Notes

- `WampStatistics.group(realm)` returns a per-realm counter view
- `snapshot()` returns a `Map<String, Object>` with realm→counters hierarchy
- `StatisticsTransport` delegates all transport operations to the wrapped instance after recording
