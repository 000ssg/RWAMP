# rwamp-feature-testament — Architecture

## Module Purpose

Implement WAMP Advanced Profile testament feature — schedule events for automatic publication when sessions close (analogous to MQTT Last Will and Testament).

## Key Abstractions

### TestamentManager

Stores testaments (topic, args, kwargs, scope, publish options) per session. Supports two scopes:
- `SCOPE_DESTROYED` — publish when session is destroyed (abnormal close)
- `SCOPE_CLOSED` — publish on any session close

```mermaid
classDiagram
    class TestamentManager {
        +add(sessionId, topic, args, kwargs, scope, pubOptions)
        +flush(sessionId, scope)
        +publishAll(sessionId, broker)
        +SCOPE_DESTROYED String
        +SCOPE_CLOSED String
    }
```

### TestamentApi

Hooks into `WampRouter.addSessionLeaveConsumer()` to auto-publish testaments when sessions leave. Also registers `add_testament` and `flush_testament` meta procedures.

## Data Flow

```mermaid
sequenceDiagram
    participant Client
    participant Router
    participant TestamentApi
    participant Manager
    participant Broker
    
    Client->>Router: CALL add_testament(topic, args)
    Router->>TestamentApi: meta handler
    TestamentApi->>Manager: add(sessionId, topic, args, ...)
    
    Note over Client,Manager: Session closes...
    
    Router->>TestamentApi: session leave consumer
    TestamentApi->>Manager: publishAll(sessionId, broker)
    Manager->>Broker: publish each testament
    Manager-->>Client: EVENT (via broker)
```

## Thread Safety

- `TestamentManager` uses `ConcurrentHashMap` for per-session testament storage
- `publishAll()` iterates and removes atomically

## Extension Points Used

| Extension | From lego-flow | Purpose |
|-----------|---------------|---------|
| `WampRouter.registerMetaProcedure()` | WampRouter | Register add/flush procedures |
| `WampRouter.addSessionLeaveConsumer()` | WampRouter | Auto-publish on session close |
| `WampRouter.getBroker()` | WampRouter | Get broker for publishing |

## Source Structure

```
rwamp-feature-testament/src/main/java/ssg/rwamp/feature/testament/
├── TestamentApi.java       — register/unregister procedures, session leave hook
└── TestamentManager.java   — per-session testament storage + publish

rwamp-feature-testament/src/test/java/ssg/rwamp/feature/testament/
├── InMemoryTransport.java  — local copy
└── TestamentApiTest.java   — add, flush, auto-publish on close
```

## Design Notes

- `TestamentManager.publishAll()` receives the `Broker` from the session leave callback
- Testament records store topic, args, kwargs, scope, and publish options
- `SCOPE_DESTROYED` constant: `"destroyed"`, `SCOPE_CLOSED` constant: `"closed"`
