# rwamp-feature-statistics — Requirements

## Module Timeline

- **Phase**: 1 (Foundation)
- **Tests**: 12
- **Package**: `ssg.rwamp.feature.statistics`

---

## Requirements

1. Implement `wamp.statistics.get` meta procedure returning per-realm counters
2. Provide `StatisticsTransport` decorator for counting messages per type
3. Support optional realm filter in statistics query
4. Snapshot must be thread-safe

---

## Commit: unify_0_2_0 Phase 2 — Hello 3-arg fix (2026-12-31)

### Changes
- `StatisticsTransportTest.delegatesToInnerTransport`: `new WampMessage.Hello("realm1",
  Map.of())` → `("realm1", Map.of(), Map.of())` — lego-flow-wamp 0.2.0-SNAPSHOT added a
  `roles` map to the `Hello` record; this was the only stale call site in the repo
- stale `Last Updated` footer removed (dates live in commit headers)

---

## Commit: unify_0_2_0 Phase 4 — test run policy record (2026-12-31)

### Changes
- Run policy: all 12 tests in this module run unconditionally in the normal
  run of BOTH reactors (no gated suites in this project — the full suite is
  280 / 0 / 0 in Maven and Gradle each). LINE floor 80 % — root
  doc/plans/coverage/WIP_COVERAGE.md. README Tests badge = 12 (fresh run).
