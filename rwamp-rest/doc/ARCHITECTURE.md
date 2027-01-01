# rwamp-rest — Architecture

## Module Purpose

Bridge HTTP REST requests to WAMP calls. Translates HTTP method + path to WAMP procedure URIs, manages virtual sessions for HTTP callers, and returns HTTP responses from WAMP results.

## Key Abstractions

### RestWampBridge

The central bridge component. Maintains:
- Reference to the WAMP router (for routing calls)
- `VirtualSessionManager` (for identity mapping)
- `ReflectionRegistry` (for procedure discovery)
- `authIdToSession` map (session reuse per auth identity)

```mermaid
sequenceDiagram
    participant Http
    participant Bridge
    participant VSM as VirtualSessionManager
    participant Router
    participant Dealer
    
    Http->>Bridge: handle(REST GET /com/example/greet)
    Bridge->>Bridge: resolveProcedure("com.example.greet")
    Bridge->>VSM: getOrCreateVirtualSession(authId)
    VSM-->>Bridge: sessionId
    Bridge->>Router: route(Call, resultTransport, sessionId)
    Router->>Dealer: handle call
    Dealer-->>Bridge: Result (via resultTransport)
    Bridge-->>Http: RestResponse(200, resultArgs)
```

### RestRequest / RestResponse

Records modeling HTTP requests and responses:
- `RestRequest`: method, path, pathParams, queryParams, body
- `RestResponse`: statusCode, body

## Thread Safety

- `authIdToSession` is a `ConcurrentHashMap`
- `computeIfAbsent` for session creation ensures thread-safe session reuse

## Extension Points Used

| Extension | From RWAMP | Purpose |
|-----------|-----------|---------|
| `VirtualSessionManager` | rwamp-feature-virtual | Identity mapping for HTTP callers |
| `ReflectionRegistry` | rwamp-feature-reflection | Procedure discovery |
| `WampRouter.route()` | lego-flow | Execute WAMP calls |

## Source Structure

```
rwamp-rest/src/main/java/ssg/rwamp/rest/
├── RestRequest.java        — record: method, path, params, body
├── RestResponse.java       — record: statusCode, body; factory methods
└── RestWampBridge.java     — HTTP-to-WAMP bridge

rwamp-rest/src/test/java/ssg/rwamp/rest/
├── InMemoryTransport.java  — local copy
└── RestWampBridgeTest.java — end-to-end REST→WAMP flows
```

## Design Notes

- `resolveProcedure()` strips leading slash, replaces `/` with `.`
- `getOrCreateVirtualSession()` uses `computeIfAbsent` for thread-safe reuse
- `ResultTransport` (inner class) captures the first message sent to it
- `RestResponse.ok()`, `.notFound()`, `.serverError()` — factory methods
- `publish()` method supports topic publishing in addition to procedure calls
