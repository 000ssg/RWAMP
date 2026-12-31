# RWAMP Interop Compatibility

Which WAMP surface is verified against which reference implementation, in
which roles, in which CI group. **Mandatory on interop changes** (new
group, reference, role, or test class) — kept in sync with
[ci-groups.md](ci-groups.md) (doc sync rule).

Specification baseline: WAMP v2 (latest revision) — the spec pin lives in
[COMPLIANCE.md](COMPLIANCE.md).

## Matrix

| Surface | Reference | Roles exercised | Topology | Group | Test class |
|---------|-----------|-----------------|----------|-------|------------|
| WAMP v2 baseline (session establishment, RPC, pub/sub) | lego-flow WAMP core (in-process) | caller, callee, publisher, subscriber | 2 realms, 1 extended router | `interop-inprocess` | `InProcessWampInteropTest` |
| WAMP v2 baseline (session establishment, RPC, pub/sub) | crossbar (crossbario/crossbar:latest = 21.1.1, pinned by compose) | caller, callee, publisher, subscriber (per instance) | **2 separate router processes**, distinct realms | `interop-wamp` | `CrossbarWampInteropTest` |
| Cross-realm distributed RPC (`reroute` option → cross-realm forwarding) | lego-flow WAMP core (in-process) | caller (realm1) ↔ callee (realm2) | 2 realms, 1 extended router + `ReroutingDealer` | `interop-inprocess` | `InProcessWampInteropTest.crossRealmReroute_*` |
| Realm isolation (call without `reroute` fails `no_such_procedure`) | lego-flow WAMP core (in-process) | caller (realm1) → callee registered on realm2 | 2 realms | `interop-inprocess` | `InProcessWampInteropTest.realmIsolation_*` |
| Instance isolation (registration + event space do not cross instances) | crossbar ×2 | callee (instance 1) ↔ caller (instance 2); publisher (instance 2) ↔ subscriber (instance 1) | 2 router processes | `interop-wamp` | `CrossbarWampInteropTest.distributedIsolation_*` |
| RWAMP meta procedures (`wamp.session.kill`, `wamp.statistics.get`, `wamp.session.count`) | lego-flow WAMP core (in-process) | meta caller → extended router | 1 realm (the router meta view is a single session space — see limitations) | `interop-inprocess` | `InProcessWampInteropTest.metaProcedure_*`, `sessionKill_*` |

## Documented limitations

- **RWAMP-only meta procedures are not crossbar-interopable.** Crossbar
  implements WAMP v2 only; `wamp.session.kill*`, `wamp.statistics.get`,
  `wamp.session.interrupt`, and the `reroute` option are RWAMP router-side
  extensions. They are verified in the in-process cell (RWAMP client
  conventions → RWAMP extended router); the crossbar cell stays at the
  WAMP v2 baseline.
- **WAMP v2 has no inter-router fabric.** Cross-instance procedure
  forwarding is not a WAMP v2 feature — the RWAMP `reroute` option
  (in-process, cross-realm) is the distributed-execution path this project
  provides, and it is verified in the in-process cell. The two crossbar
  instances prove the distributed TOPOLOGY (independent routers, isolated
  registration/event spaces), not cross-instance calls.
- **The router meta session view is a single session space.** Session IDs
  are per-realm (each `Realm` keeps its own counter); the shared router's
  meta view (`wamp.session.count`/`list`/`get`, kill targeting) collides
  across realms. The meta surface is therefore verified in the
  single-realm topology — the canonical deployment shape of the extended
  router — while the multi-realm tests cover baseline, reroute, and
  isolation. Upstream `WampRouter` design property, not an RWAMP
  deviation.
- **Reference error-URI spelling.** The pinned crossbar (21.1.1) sends
  `wamp.error.no_such_procedure` (underscore form); the spec text uses the
  camelCase `wamp.error.noSuchProcedure`. The isolation test asserts the
  ERROR-not-RESULT contract against the pinned reference's live value.

## Reference versions

| Reference | Version | Where pinned |
|-----------|---------|--------------|
| crossbar | `crossbario/crossbar:latest` = 21.1.1 (verified live 2026-12-31) | `rwamp-interop-tests/docker-compose.wamp.yml` |
| lego-flow WAMP | 0.2.0-SNAPSHOT (external `ssg:lego-flow-wamp`) | root pom `dependencyManagement` |
