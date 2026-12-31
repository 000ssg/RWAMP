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
