# rwamp-feature-virtual — Requirements

## Module Timeline

- **Phase**: 2 (Discovery)
- **Tests**: 6
- **Package**: `ssg.rwamp.feature.virtual`

---

## Requirements

1. Implement `virtual_session.register(authInfo)` — allocate session with auth context
2. Implement `virtual_session.unregister(sessionId)` — remove virtual session
3. Virtual sessions must be visible to session meta procedures (list, kill)
4. Virtual sessions must work with testament publishing
5. Auth context includes authid, authrole, authmethod

---

## Commit: unify_0_2_0 Phase 2 — unused session dep removed (2026-12-31)

### Changes
- pom.xml: `ssg:rwamp-feature-session` dependency removed — zero source references
  (main + test) and the Gradle module never had it; Maven/Gradle dep graphs now match
- stale `Last Updated` footer removed (dates live in commit headers)

---

## Commit: unify_0_2_0 Phase 4 — test run policy record (2026-12-31)

### Changes
- Run policy: all 6 tests in this module run unconditionally in the normal
  run of BOTH reactors (no gated suites in this project — the full suite is
  280 / 0 / 0 in Maven and Gradle each). LINE floor 80 % — root
  doc/plans/coverage/WIP_COVERAGE.md. README Tests badge = 6 (fresh run).
