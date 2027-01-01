# rwamp-rest — Requirements

## Module Timeline

- **Phase**: 3 (Integration)
- **Tests**: 10
- **Package**: `ssg.rwamp.rest`

---

## Requirements

1. Map HTTP paths to WAMP procedure URIs (`/com/example/foo` → `com.example.foo`)
2. Create virtual sessions for HTTP callers with auth identity
3. Reuse virtual sessions per auth identity
4. Route calls through the WAMP router
5. Return HTTP status codes from WAMP results/errors
6. Support both procedure calls (GET/POST) and topic publishes (POST)
7. Support query parameters for auth identity (`?authid=user1`)

---

**Last Updated**: 2026-08-14

---

## Commit: unify_0_2_0 Phase 4 — test run policy record (2026-12-31)

### Changes
- Run policy: all 10 tests in this module run unconditionally in the normal
  run of BOTH reactors (no gated suites in this project — the full suite is
  280 / 0 / 0 in Maven and Gradle each). LINE floor 80 % — root
  doc/plans/coverage/WIP_COVERAGE.md. README Tests badge = 10 (fresh run).

## Commit: coverage raise-up — branch-gap tests, floor 95 (2027-01-01)

### Changes
- 6 branch-gap tests added to `RestWampBridgeTest` (10 → 16), closing every
  reachable uncovered line: empty-Result-args → 404, `WampMessage.Error` →
  500 (`RestResponse.serverError`), unmapped-path publish → 404, the
  List/scalar `buildArgs` body branches (incl. null element → `""`), and the
  private `ResultTransport` plumbing reached by class name.
- Measured LINE 81.08 % → 98.65 %; floor ratcheted 80 % → 95 % in root
  `build.gradle.kts` `coverageFloors` (next lower 5 % step; owner target
  "95 % where feasible" met). The one remaining missed line is the
  defensive `handle()` fallback — unreachable through the public API
  (`WampRouter.route()` always sends a `Result` or `Error` for a `Call`).
  Ledger: root doc/plans/coverage/WIP_COVERAGE.md (re-measurement section).
