# rwamp-feature-rerouting — Architecture

## Module Purpose

Enable cross-realm RPC forwarding — detect reroute options in CALL messages and forward the call to the target realm's Dealer.

## Key Abstractions

### ReroutingApi

Registers `wamp.reroute.call` meta procedure. The handler extracts the `reroute` option from CALL messages, looks up the target realm via `RealmManager`, and forwards to the target Dealer.

```mermaid
sequenceDiagram
    participant Caller
    participant Router
    participant RerouteHandler
    participant RealmManager
    participant TargetDealer
    
    Caller->>Router: CALL wamp.reroute.call(args, reroute={realm, procedure})
    Router->>RerouteHandler: meta handler
    RerouteHandler->>RealmManager: getRealm(targetRealm)
    RealmManager-->>RerouteHandler: Realm
    RerouteHandler->>TargetDealer: handle call
    TargetDealer-->>Caller: Result
```

### ReroutingDealer

Contains the forwarding logic that resolves the target realm and dispatches the call.

## Thread Safety

- `RealmManager` is assumed thread-safe (from lego-flow)
- Handler is stateless — no shared mutable state

## Extension Points Used

| Extension | From lego-flow | Purpose |
|-----------|---------------|---------|
| `WampRouter.registerMetaProcedure()` | WampRouter | Register reroute procedure |
| `RealmManager.getRealm()` | RealmManager | Look up target realm |
| `Realm.getDealer()` | Realm | Access target Dealer |

## Source Structure

```
rwamp-feature-rerouting/src/main/java/ssg/rwamp/feature/rerouting/
├── ReroutingApi.java    — register/unregister reroute meta procedure
└── ReroutingDealer.java — forwarding logic with RealmManager lookup

rwamp-feature-rerouting/src/test/java/ssg/rwamp/feature/rerouting/
├── InMemoryTransport.java       — local copy
├── CallReroutingTest.java       — end-to-end cross-realm calls
└── ReroutingDealerTest.java     — Dealer forwarding logic
```

## Design Notes

- `extractRerouteOption()` reads the `reroute` key from CALL options
- Returns `{error: "..."}` map for error cases (missing realm, missing procedure)
- `ReroutingDealer` uses `RealmManager` to resolve realms at call time
