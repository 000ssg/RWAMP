# rwamp-feature-session

![Java 25](https://img.shields.io/badge/Java-25-blue?logo=openjdk)
![Version 0.2.0-SNAPSHOT](https://img.shields.io/badge/version-0.2.0-SNAPSHOT-orange)
![Tests 12](https://img.shields.io/badge/tests-12-brightgreen)
![License MIT](https://img.shields.io/badge/license-MIT-green)

Session kill meta procedures for WAMP routers.

## Overview

Implements WAMP Advanced Profile session meta procedures:

| Procedure | Description |
|-----------|-------------|
| `wamp.session.kill` | Kill a single session by ID |
| `wamp.session.killall` | Kill sessions matching authid/authrole |
| `wamp.session.interrupt` | Interrupt pending calls for a session |

## Usage

```java
var tracker = new SessionTransportTracker();
SessionMetaApi.register(router, tracker);

// Track session transport when created
tracker.track(sessionId, transport);
```

## API

| Class | Purpose |
|-------|---------|
| `SessionMetaApi` | Register/unregister kill procedures on WampRouter |
| `SessionTransportTracker` | ConcurrentHashMap-backed session→transport map |

## Cross-references

- [Architecture](doc/ARCHITECTURE.md) | [Requirements](doc/REQUIREMENTS.md) | [Compliance](doc/COMPLIANCE.md)
- [Root Architecture](../doc/ARCHITECTURE.md) | [Root README](../README.md)
