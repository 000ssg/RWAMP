# rwamp-feature-session — Requirements

## Module Timeline

- **Phase**: 1 (Foundation)
- **Tests**: 14
- **Package**: `ssg.rwamp.feature.session`

---

## Requirements

1. Implement `wamp.session.kill(sessionId, reason)` — send GOODBYE to target session
2. Implement `wamp.session.killall(authid?, authrole?)` — kill matching sessions
3. Implement `wamp.session.interrupt(sessionId, mode)` — request pending call cancellation
4. Track session-to-transport mappings externally (not in the router)
5. Follow lego-flow's test patterns: `InMemoryTransport`, AssertJ

---

**Last Updated**: 2026-08-14

---

## Commit: unify_0_2_0 Phase 4 — test run policy record (2026-12-31)

### Changes
- Run policy: all 12 tests in this module run unconditionally in the normal
  run of BOTH reactors (no gated suites in this project — the full suite is
  280 / 0 / 0 in Maven and Gradle each). LINE floor 80 % — root
  doc/plans/coverage/WIP_COVERAGE.md. README Tests badge = 12 (fresh run).
