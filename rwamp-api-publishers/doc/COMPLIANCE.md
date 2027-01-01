# rwamp-api-publishers — WAMP Compliance

## WAMP Specification Reference

[WAMP v2 (latest revision, Advanced Profile)](https://wamp-proto.org/wamp_latest_ietf.html)
— spec pin owned by the [root doc/COMPLIANCE.md](../../doc/COMPLIANCE.md).

## WAMP Surface in This Module

Only `wamp/WampApiPublisher` touches the WAMP protocol: it exposes the API
model as WAMP procedures registered on a router (registration + call
semantics per the WAMP Advanced Profile).

| Spec Area | Status |
|-----------|--------|
| Procedure registration (REGISTER/REGISTERED) | ✅ Used by `WampApiPublisher` |
| Procedure call (CALL/RESULT) | ✅ Documented API procedures are callable |
| WAMP-defined procedures (`wamp.*`) | n/a — none implemented; the procedures exposed are application-level, not WAMP meta procedures |

### Known Deviations

None against WAMP spec semantics — the module registers ordinary application
procedures; it does not define or override any `wamp.*` meta procedure.
