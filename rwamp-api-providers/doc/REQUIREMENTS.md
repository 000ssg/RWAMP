# rwamp-api-providers — Requirements

Append-only, commit-based history. Current state lives in README.md and
doc/ARCHITECTURE.md.

---

## Commit: unify_0_2_0 Phase 1 — doc/ tier seeded (2026-12-31)

### Changes
- `doc/ARCHITECTURE.md` + `doc/REQUIREMENTS.md` created — the standard module
  structure requires the doc tier in every leaf module
  (doc/DOCUMENTATION_PRINCIPLES.md). This module previously had README.md +
  AGENTS.md only.
- Scope record: this module has no WAMP-spec surface — it produces the
  normalized API model consumed by `rwamp-api-publishers` — so it has no
  `doc/COMPLIANCE.md` (root README marks its Compliance cell n/a).

---

## Commit: unify_0_2_0 Phase 4 — test run policy record (2026-12-31)

### Changes
- Run policy: all 51 tests in this module run unconditionally in the normal
  run of BOTH reactors (no gated suites in this project — the full suite is
  280 / 0 / 0 in Maven and Gradle each). LINE floor 80 % — root
  doc/plans/coverage/WIP_COVERAGE.md. README Tests badge = 51 (fresh run).
