# unify_0_2_0 — Working State

**Single source of truth** for the effort planned in [unify_0_2_0-PLAN.md](unify_0_2_0-PLAN.md).
Decisions and measurements land here first; module docs and
`doc/REQUIREMENTS.md` are updated in the same commit as each phase.

Status legend: ⬜ open · 🟦 in progress · ✅ done · ⛔ blocked

## Decisions log

| # | Date | Decision | Evidence |
|---|------|----------|----------|
| D-1 | 2026-12-30 | Version bump 0.1.0-SNAPSHOT → 0.2.0-SNAPSHOT (unify_0_2_0 target; all sibling projects are 0.2.0-SNAPSHOT). `lego-flow-wamp` stays pinned at 0.2.0-SNAPSHOT. | pom.xml @ b940711; sibling pom versions |
| D-2 | 2026-12-30 | Interop: NEW opt-in `interop-tests` module — in-process RWAMP↔lego-flow-wamp cell (both directions, WAMP v2 baseline) + crossbar Docker cell (baseline only; RWAMP-only features are not crossbar-interopable). | owner directive; lego-flow `interop-wamp` precedent |
| D-3 | 2026-12-30 | Coverage: retire hardcoded 50 % module floor (buildSrc `minCoverage=0.50`); adopt per-module `coverageFloors` (80 % default, ratcheted baselines) + aggregate 80 %, opt-in `-PenableCoverage=true`. | PLAN.md §1.4; lego-flow D-40 pattern |
| D-4 | 2026-12-30 | Release pipeline: add `release.yml` (v* tag) + `publish-hotfix.yml` (workflow_dispatch) — both missing today. | .github/workflows/ has only ci.yml |
| D-5 | 2026-12-30 | Spec pinning: WAMP v2 spec version recorded in root `doc/COMPLIANCE.md` (single home); module COMPLIANCE docs point to it. | lego-flow COMPLIANCE matrix pattern |

## Baseline (measured)

| Metric | Value | Source |
|--------|-------|--------|
| Modules | 12 (features: session/statistics/testament/reflection/virtual/rerouting/registration; rest; api-providers/api-publishers/api-web-services; demos) | settings.gradle.kts, pom.xml @ b940711 |
| Version | 0.1.0-SNAPSHOT (pom) — to 0.2.0-SNAPSHOT | pom.xml |
| Deps | `ssg:lego-flow-wamp:0.2.0-SNAPSHOT` via GitHub Packages or local Maven | pom.xml:34, AGENTS.md |
| Coverage floors | 50 % module / 80 % aggregate (hardcoded, buildSrc) | buildSrc/src/main/java/JacocoCoverageVerificationTask.java:21 |
| CI | ci.yml only (build matrix + run-windows + coverage-gate always-on) | .github/workflows/ |
| Test counts | no badge home (no Tests shield in README) | README.md |

## Phase checklists

### Phase 1 — Structure & docs (closed 2026-12-31)
- [x] clone `doc/DOCUMENTATION_PRINCIPLES.md`
- [x] `CLAUDE.md` symlink: root + 12 modules (13 total)
- [x] per-module `AGENTS.md` (12, MDB format: purpose / Key Types / Module Invariants)
- [x] root AGENTS.md extended (Requirements ownership rule, Standard Module Structure + Documentation Scoping + Format Rules, Build System Consistency, Final Verification Protocol; CODE_OVERVIEW refs removed)
- [x] `CODE_OVERVIEW.md` merged into `doc/ARCHITECTURE.md` + removed (11 files; unique sections ported, stale/volatile dropped)
- [x] `doc/` for rwamp-api-providers (ARCHITECTURE + REQUIREMENTS; no WAMP surface → no COMPLIANCE), rwamp-api-publishers (+ COMPLIANCE — WampApiPublisher)
- [x] `PROGRESS.md`, `doc/RELEASE_PROCEDURE.md` (adapted from MDB; hotfix branch `release-v0.2.0-fix`)
- [x] badge block in all 12 module READMEs (seed counts from test sources; count fixed in Phase 4); root README per-module table de-CODE_OVERVIEW'd
- [x] root `doc/COMPLIANCE.md` spec pin — WAMP v2 latest revision, canonical `https://wamp-proto.org/wamp_latest_ietf.html` (verified live; the previously referenced `wamp_latest_throne.html` is a 404 — all 4 module refs fixed, incl. a space-typo URL); per-module compliance index
- [x] date footers stripped from 10 ARCHITECTURE + 9 COMPLIANCE current-state docs
- [x] commit + REQUIREMENTS entry

### Phase 2 — Version & build (closed 2026-12-31)
- [x] pom version → 0.2.0-SNAPSHOT (root + 12 parent refs; all badges/tables)
- [x] `rwampVersion=0.2.0-SNAPSHOT` in gradle.properties; root build reads it
- [x] reactor consistency (12 modules, both reactors) — `./gradlew projects` ↔ pom `<modules>`; inter-module deps made version-less in 4 child poms (root depMgmt = single source); unused virtual→session dep removed (dep graphs matched); per-module build.gradle.kts created for the 8 modules missing one; demos no-op afterEvaluate removed
- [x] lego-flow-wamp 0.2.0-SNAPSHOT resolution verified — mavenLocal; the 2026-12-21 build's `WampMessage.Hello(realm, details, roles)` broke one call site (StatisticsTransportTest) — fixed
- [x] commit + REQUIREMENTS entry (root + statistics + virtual + demos)

### Phase 3 — Coverage policy (closed 2026-12-31)
- [x] `coverageFloors` + `jacocoCoverageGate` (80 % default, ratcheted baselines, demos out of scope) — new buildSrc `JacocoCoverageGateTask`; missing/empty exec hard-fails; 0/0 skipped
- [x] 50 % buildSrc floor retired (both legacy verification task classes deleted; aggregate-report task kept)
- [x] baseline measured (fresh run) → table below + ledger doc/plans/coverage/WIP_COVERAGE.md
- [x] JaCoCo agent opt-in (`-PenableCoverage=true`); AGENTS.md Coverage Policy section; README volatile table → ledger pointer; ci.yml coverage job runs the new gate
- [x] pin tests: 2 `Thread.sleep` sites found repo-wide (both rerouting) — 1 pinned (timeout-branch flip risk), 1 audited pin-free
- [x] commit + REQUIREMENTS entry (root + rerouting)

Baseline table (measured 2026-12-31, JDK 25, JaCoCo 0.8.14 — full ledger: doc/plans/coverage/WIP_COVERAGE.md):

| module | line % | floor |
|--------|--------|-------|
| rwamp-api-providers | 96.35 | 80 (default) |
| rwamp-api-publishers | 91.18 | 80 (default) |
| rwamp-api-web-services | 87.88 | 80 (default) |
| rwamp-feature-reflection | 86.36 | 80 (default) |
| rwamp-feature-registration | 92.89 | 80 (default) |
| rwamp-feature-rerouting | 95.51 | 80 (default) |
| rwamp-feature-session | 89.19 | 80 (default) |
| rwamp-feature-statistics | 95.45 | 80 (default) |
| rwamp-feature-testament | 93.55 | 80 (default) |
| rwamp-feature-virtual | 93.33 | 80 (default) |
| rwamp-rest | 81.08 | 80 (default — thin headroom; raise-up priority) |
| **aggregate (11 in-scope modules)** | **91.58** | **80** |

All 11 modules ≥ 80 % — no ratcheted baselines needed.

### Phase 4 — Testing (closed 2026-12-31)
- [x] fresh full suite: Maven `mvn clean test` + Gradle `./gradlew clean test --rerun-tasks` — **280 run / 0 skipped / 0 failures in each, identical per-module counts** (no gated suites in this project — all tests in-process, run unconditionally in both reactors)
- [x] latch/timing audit — complete: exactly 2 `Thread.sleep` sites repo-wide (both rerouting, Phase 3): 1 pinned, 1 audited pin-free; no latch/Awaitility waits; full record in the ledger pin register
- [x] badges = fresh counts — seed counts matched the run exactly (no module badge changes); root README Tests badge 270 (stale) → 280
- [x] per-module test run policy in each module's doc/REQUIREMENTS.md (11 entries)
- [x] commit + REQUIREMENTS entry (root + 11 modules)

### Phase 5 — Interop
- [ ] `interop-tests/` module (opt-in, not in normal build; pom + Gradle mirror)
- [ ] in-process cell: RWAMP router ↔ lego-flow WAMP (both directions)
- [ ] crossbar cell: `docker-compose.wamp.yml` + baseline assertions
- [ ] `doc/ci-groups.md` + `doc/COMPATIBILITY.md` (doc sync rule)
- [ ] local run, results in WIP.md
- [ ] commit + REQUIREMENTS entry

### Phase 6 — CI
- [ ] ci.yml re-shape (label policy; real coverage-gate job; interop job on `run-interop`)
- [ ] `release.yml` + `publish-hotfix.yml` added
- [ ] commit + REQUIREMENTS entry

### Phase 7 — Final verification
- [ ] checklist (both builds green, gate passes, interop green, docs verified per DOCUMENTATION_PRINCIPLES §6)
- [ ] PROGRESS.md closed-out summary
- [ ] WIP.md frozen
