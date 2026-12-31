# rwamp-api-publishers — Requirements

Append-only, commit-based history. Current state lives in README.md and
doc/ARCHITECTURE.md.

---

## Commit: unify_0_2_0 Phase 1 — doc/ tier seeded (2026-12-31)

### Changes
- `doc/ARCHITECTURE.md`, `doc/REQUIREMENTS.md`, `doc/COMPLIANCE.md` created —
  the standard module structure requires the doc tier in every leaf module
  (doc/DOCUMENTATION_PRINCIPLES.md). This module previously had README.md +
  AGENTS.md only.
- `doc/COMPLIANCE.md` exists because `WampApiPublisher` exposes the API
  model over WAMP registration/call semantics — see the WAMP v2 spec pin in
  the root doc/COMPLIANCE.md.
