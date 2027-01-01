# rwamp-feature-rerouting — Requirements

## Module Timeline

- **Phase**: 3 (Integration)
- **Tests**: 7
- **Package**: `ssg.rwamp.feature.rerouting`

---

## Requirements

1. Implement `wamp.reroute.call` meta procedure
2. Extract `reroute` option from CALL (realm name + procedure URI)
3. Look up target realm via RealmManager
4. Validate procedure registration in target realm
5. Forward call to target Dealer
6. Return appropriate errors for missing realm or procedure

---

**Last Updated**: 2026-08-14

---

## Commit: unify_0_2_0 Phase 3 — timeout-branch pin (2026-12-31)

### Changes
- `ReroutingDealerBranchTest.rerouteCall_interrupted_sendsTimeoutError`: the
  fixed `Thread.sleep(200)` was only a LOWER bound (it had to outlast the
  100 ms call timeout) — under CI load it could end before the timeout fired,
  the `interrupt()` would take a different error path, and the
  `contains("timeout")` branch would flip. Replaced with a deadline poll of
  the response queue (5 s budget ≫ timeout + CI scheduling headroom) before
  the interrupt + hard assert.
- Local test helper `InMemoryTransport` gained a package-private `peek()`
  mirroring `poll()` (needed by the poll loop).
- `ReroutingDealerRerouteTest.QueueTransport_receive_interrupted` audited —
  no pin needed (a pre-start interrupt still makes `take()` throw; same
  branch either way). Full audit record: root
  doc/plans/coverage/WIP_COVERAGE.md pin register.

---

## Commit: unify_0_2_0 Phase 4 — test run policy record (2026-12-31)

### Changes
- Run policy: all 30 tests in this module run unconditionally in the normal
  run of BOTH reactors (no gated suites in this project — the full suite is
  280 / 0 / 0 in Maven and Gradle each). LINE floor 80 % — root
  doc/plans/coverage/WIP_COVERAGE.md. README Tests badge = 30 (fresh run).
