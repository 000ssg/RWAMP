# PROGRESS — unify_0_2_0

Live status of the unify_0_2_0 effort. FROZEN after Phase 7; history lives
in `doc/REQUIREMENTS.md`.

## Phase status

- [x] Phase 0: branch `unify_0_2_0` + plan + WIP
- [x] Phase 1: structure & docs
- [x] Phase 2: version 0.2.0-SNAPSHOT + build consistency
- [x] Phase 3: coverage policy (retire buildSrc 50 % floor, per-module floors)
- [x] Phase 4: testing (badges = fresh counts, run-set consistency, timing pins)
- [x] Phase 5: interop (opt-in `rwamp-interop-tests` module, doc/ci-groups.md, doc/COMPATIBILITY.md)
- [x] Phase 6: CI (ci.yml re-shape + new release.yml + publish-hotfix.yml)
- [x] Phase 7: final verification + docs sync

## Key facts (verified)

- 13 flat modules (no aggregators); groupId `ssg`; packages under `ssg.rwamp`
  — the 13th is `rwamp-interop-tests` (opt-in test-only, not in the normal
  build, out of scope for publishing + the coverage gate).
- Upstream dependency: `ssg:lego-flow-wamp:0.2.0-SNAPSHOT` (GitHub Packages or
  local Maven) — RWAMP never re-creates WAMP structures.
- Dual build: Maven + Gradle (Kotlin DSL), both reactors list the same 13
  modules; `junitPlatformVersion = "1.11.4"` (separate from junit-jupiter).
- Coverage tooling: `buildSrc` JaCoCo tasks (50 % per-module floor + aggregate
  verification) — re-shaped in Phase 3 to the lego-flow gate pattern.
- CI: `ci.yml` (label policy: `run-macos` / `run-windows` / `run-coverage` /
  `run-interop`; real coverage gate; interop job with the two-group matrix)
  + `release.yml` (tag `v*`) + `publish-hotfix.yml` (workflow_dispatch,
  default branch `release-v0.2.0-fix`).

## Close-out (unify_0_2_0 complete)

- 13 modules, full lego-flow standard structure; dual Maven+Gradle
  reactors, identical 280-test run set (interop module opt-in, 14 tests,
  excluded from the normal run in both reactors).
- Coverage: all 11 in-scope modules ≥ 80 % LINE (aggregate 91.58 %), real
  opt-in gate; ledger `doc/plans/coverage/WIP_COVERAGE.md`.
- Interop (D-6 multi-instance directive): in-process multi-realm cell +
  two separate crossbar processes — 14/14 green; groups + reference
  matrix: `doc/ci-groups.md` / `doc/COMPATIBILITY.md`.
- Working branch `unify_0_2_0` — NOT pushed; merge to `master` is
  owner-authorized. `doc/plans/unify_0_2_0-WIP.md` is FROZEN (2026-12-31);
  history lives in `doc/REQUIREMENTS.md` and git.
