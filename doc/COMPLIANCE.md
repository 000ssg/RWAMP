# RWAMP — WAMP Compliance

## Specification Pin

RWAMP implements features of **WAMP version 2** (Web Application Messaging
Protocol v2), Advanced Profile.

| Item | Value |
|------|-------|
| Specification | WAMP v2, latest revision |
| Canonical document | [wamp_latest_ietf.html](https://wamp-proto.org/wamp_latest_ietf.html) |
| Spec index / source | [wamp-proto.org/spec.html](https://wamp-proto.org/spec.html) (source: [wamp-proto/wamp-proto](https://github.com/wamp-proto/wamp-proto)) |
| Transport | WebSocket (inherited from lego-flow); `InMemoryTransport` in test/demo sources |

The spec is inherited — RWAMP itself does not re-implement the protocol.
lego-flow's `ssg:lego-flow-wamp` provides messages, session, broker, dealer,
router, realm, auth, serialization, and WebSocket transport; RWAMP adds
features on top via meta procedures, transport decoration, and interceptors
(see [doc/ARCHITECTURE.md](ARCHITECTURE.md)).

## Per-Module Compliance

| Module | Compliance doc | WAMP surface |
|--------|----------------|--------------|
| rwamp-feature-session | [rwamp-feature-session/doc/COMPLIANCE.md](../rwamp-feature-session/doc/COMPLIANCE.md) | Session kill / killall / interrupt meta procedures |
| rwamp-feature-statistics | [rwamp-feature-statistics/doc/COMPLIANCE.md](../rwamp-feature-statistics/doc/COMPLIANCE.md) | `wamp.statistics.get` meta procedure + transport counters |
| rwamp-feature-testament | [rwamp-feature-testament/doc/COMPLIANCE.md](../rwamp-feature-testament/doc/COMPLIANCE.md) | Testament procedures, published on session leave |
| rwamp-feature-virtual | [rwamp-feature-virtual/doc/COMPLIANCE.md](../rwamp-feature-virtual/doc/COMPLIANCE.md) | Virtual session register/unregister |
| rwamp-feature-reflection | [rwamp-feature-reflection/doc/COMPLIANCE.md](../rwamp-feature-reflection/doc/COMPLIANCE.md) | Introspection meta procedures |
| rwamp-rest | [rwamp-rest/doc/COMPLIANCE.md](../rwamp-rest/doc/COMPLIANCE.md) | HTTP→WAMP bridging via virtual sessions |
| rwamp-feature-rerouting | [rwamp-feature-rerouting/doc/COMPLIANCE.md](../rwamp-feature-rerouting/doc/COMPLIANCE.md) | Cross-realm CALL forwarding |
| rwamp-feature-registration | [rwamp-feature-registration/doc/COMPLIANCE.md](../rwamp-feature-registration/doc/COMPLIANCE.md) | Pattern-based registration + revocation |
| rwamp-api-web-services | [rwamp-api-web-services/doc/COMPLIANCE.md](../rwamp-api-web-services/doc/COMPLIANCE.md) | Annotation-driven API discovery (weak dependency) |
| rwamp-api-publishers | [rwamp-api-publishers/doc/COMPLIANCE.md](../rwamp-api-publishers/doc/COMPLIANCE.md) | API model exposed as WAMP procedures |

Modules with no WAMP-spec surface (no `doc/COMPLIANCE.md`): `rwamp-api-providers`
(pure Java API model), `rwamp-demos` (usage examples, out of coverage scope).
