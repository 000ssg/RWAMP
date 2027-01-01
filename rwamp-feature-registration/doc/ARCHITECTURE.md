# rwamp-feature-registration — Architecture

## Module Purpose

Provide pattern-based procedure registration with exact, prefix, and wildcard matching. Enables flexible procedure dispatch without registering every procedure URI explicitly.

## Key Abstractions

### RegistrationInterceptor

Message filter placed between the transport and the router. Intercepts:
- **REGISTER** with pattern match type → stored in `PatternRegistry`
- **UNREGISTER** for a pattern registration → removed from registry
- **CALL** matching a pattern → dispatched directly to callee
- All other messages → pass through to the router

```mermaid
sequenceDiagram
    participant Client
    participant Transport
    participant Interceptor
    participant PatternRegistry
    participant Router
    
    Client->>Transport: REGISTER with match=prefix
    Transport->>Interceptor: intercept()
    Interceptor->>PatternRegistry: store pattern
    Interceptor-->>Transport: REGISTER result
    
    Client->>Transport: CALL "com.example.foo"
    Transport->>Interceptor: intercept()
    Interceptor->>PatternRegistry: find match
    Interceptor->>Client: Invocation (direct)
```

### PatternMatcher

Utility class for matching procedure URIs against patterns. Supports three modes:
- **exact** — strict equality
- **prefix** — `startsWith`
- **wildcard** — split by `.`, `*` matches one segment

### RegistrationHandler

Processes REGISTER and UNREGISTER messages. Creates registration entries with callee transport references.

### RegistrationMetaApi

Registers `wamp.registration.list` and `wamp.registration.revoke` meta procedures.

## Thread Safety

- `PatternRegistry` uses `ConcurrentHashMap` internally
- `invocations` map in `RegistrationInterceptor` uses `ConcurrentHashMap`
- `routeYield()` and `routeCalleeError()` atomically remove tracked invocations

## Extension Points Used

| Extension | From lego-flow | Purpose |
|-----------|---------------|---------|
| `WampRouter.registerMetaProcedure()` | WampRouter | Register revocation procedure |

## Source Structure

```
rwamp-feature-registration/src/main/java/ssg/rwamp/feature/registration/
├── PatternMatcher.java          — exact/prefix/wildcard matching utility
├── PatternRegistry.java         — pattern storage with transport refs
├── RegistrationHandler.java     — process REGISTER/UNREGISTER messages
├── RegistrationInterceptor.java — message filter before router
└── RegistrationMetaApi.java     — list and revoke meta procedures

rwamp-feature-registration/src/test/java/ssg/rwamp/feature/registration/
├── InMemoryTransport.java       — local copy
├── PatternMatcherTest.java      — matching logic tests
├── RegistrationHandlerTest.java — register/unregister message handling
├── RegistrationInterceptorTest.java — end-to-end interception
└── RegistrationMetaApiTest.java — meta procedure handling
```

## Design Notes

- `wildcardMatch()` splits by `.`, requires equal segment count, `*` matches any segment
- `RegistrationInterceptor` tracks invocations via `ConcurrentHashMap<invocationId, callerInfo>`
- `routeYield()` and `routeCalleeError()` handle the return path from callee
- `InvocationInfo` record holds caller transport and original call request ID
