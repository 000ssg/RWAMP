# unify_0_2_0 — Working State

> **FROZEN 2026-12-31** — all phases closed. This document is now
> history; further change belongs in `doc/REQUIREMENTS.md` and git.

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
| D-6 | 2026-12-31 | Interop scope widened (owner directive): multiple WAMP instances with different roles — in-process: multi-realm router + role-typed client instances (Caller/Callee/Publisher/Subscriber), incl. the RWAMP cross-realm `wamp.reroute.call` distributed path + realm isolation; Docker: TWO crossbar instances (separate processes, distinct realms) + per-instance role round trips + cross-instance isolation assertions | owner message 2026-12-31; WAMP v2 has no inter-router fabric — cross-instance forwarding is RWAMP's reroute feature (in-process), documented limitation in doc/COMPATIBILITY.md |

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

### Phase 5 — Interop (closed 2026-12-31)
- [x] `rwamp-interop-tests/` module (named for the RWAMP module convention; opt-in, not in normal build; pom + Gradle mirror rule)
- [x] in-process cell: RWAMP extended router ↔ lego-flow WAMP role instances (both directions) — D-6 widened scope: multi-realm topology, role-typed client instances (Caller/Callee/Publisher/Subscriber), cross-realm `reroute` distributed call path, realm isolation, meta procs (`wamp.session.count`, `wamp.statistics.get`, `wamp.session.kill`)
- [x] crossbar cell: `docker-compose.wamp.yml` + baseline assertions — D-6: TWO crossbar instances (separate processes, distinct realms), per-instance pub/sub + RPC round trips, cross-instance isolation (registration + event space, 5 s quiet window)
- [x] `doc/ci-groups.md` + `doc/COMPATIBILITY.md` (doc sync rule)
- [x] local run, results in WIP.md — in-process **8/0/0**; crossbar **6/0/0** (14/14 module total); default builds stay **280 tests, interop module SKIPPED** in both reactors; Maven opt-in (`-DskipInteropTests=false -Dinterop.group=interop-inprocess`) = 8/8 via surefire group filter
- [x] commit + REQUIREMENTS entry (root — GLOBAL, new module + REFERENCES; module doc/REQUIREMENTS.md full entry)

Findings (pinned in doc/COMPATIBILITY.md + the module's doc/REQUIREMENTS.md):
- WAMP session IDs are PER-REALM — the shared `WampRouter` meta view is a
  single session space; meta surface verified in the single-realm topology
  (upstream design property, not an RWAMP deviation)
- crossbar 21.1.1 (pinned by compose, verified live): reads `config.json`
  only (version-2 node config; the bundled default `config.json` shadows
  mounts unless the mount targets `/node/.crossbar/config.json`); the
  top-level realms/transports YAML shape boots "No workers configured"
- the pinned crossbar sends `wamp.error.no_such_procedure` (underscore
  form; spec text is camelCase) — the isolation test asserts the
  ERROR-not-RESULT contract against the live value

### Phase 6 — CI (closed 2026-12-31)
- [x] ci.yml re-shape (mirrors lego-flow master / the PEX+MDB sibling pattern): ubuntu-24.04 always-on `build`; `build-macos` (`run-macos`) + `build-windows` (`run-windows`) ON-DEMAND — the old always-on ubuntu+macos matrix is replaced by the label policy; `coverage-gate` = the REAL Gradle gate (`-PenableCoverage=true jacocoCoverageGate jacocoAggregateReport`, `--rerun-tasks` — a cache-restored test task would not re-run the agent) on push to `master`/`productize` or PR with `run-coverage`; NEW `interoperability-tests` job on `run-interop` — matrix `interop-inprocess` (no services) / `interop-wamp` (2× crossbar via `docker-compose.wamp.yml`), per-group `COMPOSE_PROJECT_NAME`, stale-container pre-clean, in-container healthy + host-leg (8081/8082) gate with ONE bounded reset + diagnostic dump (lego-flow D-56/D-57 discipline), result-XML verification (Gradle 9's failOnNoDiscoveredTests is dead — a typo'd group runs zero tests and exits 0); triggers `prototype` → `master`/`productize` (sibling pattern; `prototype` is the legacy dev branch); `FORCE_JAVASCRIPT_ACTIONS_TO_NODE24`; every test-running job installs lego-flow-wamp to local Maven first (0.2.0-SNAPSHOT not resolvable from GitHub Packages)
- [x] `release.yml` + `publish-hotfix.yml` added (both install lego-flow-wamp first; hotfix default branch `release-v0.2.0-fix`)
- [x] commit + REQUIREMENTS entry (root GLOBAL — CI pipeline; RELEASE_PROCEDURE.md hotfix trigger wording + 11-published count fixed; root AGENTS.md CI Behavior section)

### Phase 7 — Final verification (closed 2026-12-31)
- [x] checklist — all green, fresh runs 2026-12-31:
  - **both builds**: `./gradlew clean test --rerun-tasks` = 280 run / 0 skipped / 0 failures, interop module produced no results (exclusion holds); `mvn clean test` = 280, per-module counts identical to Gradle (dual-reactor parity re-verified), interop "Tests are skipped"
  - **coverage gate**: `./gradlew clean test --rerun-tasks -PenableCoverage=true jacocoCoverageGate jacocoAggregateReport` = PASS — all 11 in-scope modules ≥ 80 % (range 81.08–96.35), aggregate 91.58 % — identical to the Phase 3 baseline (no variance, no ratchet needed)
  - **interop**: `./gradlew :rwamp-interop-tests:test -PskipInteropTests=false --rerun-tasks` against the live two-instance crossbar cell = 14/14 (in-process 8 + crossbar 6); the first invocation was FROM-CACHE (restored the Phase 5 run) — re-run with `--rerun-tasks`, 27/27 tasks executed, fresh XML (the same cache-restored-task trap the coverage gate's `--rerun-tasks` exists for)
  - **docs per DOCUMENTATION_PRINCIPLES §6**: structural — all 13 modules carry the full standard structure (README/AGENTS/CLAUDE-symlink/pom/build.gradle.kts/doc/ARCHITECTURE+REQUIREMENTS), every type named in the interop docs exists in its sources; numerical — every root README module test count matches the fresh XML, root Tests badge 280 = fresh total (the `14 (opt-in)` interop row is backed by the fresh 14/0/0 interop run); semantic — no run narrative or dates in current-state docs (REQUIREMENTS history aside); one probe false positive recorded: macOS lacks coreutils `timeout`, so the `timeout 5 bash -c …/dev/tcp` host-leg probe read "NOT accepting" while the legs were open (raw probe: both accepting) — the CI gate already degrades to the bare probe when `timeout` is absent (D-57)
- [x] PROGRESS.md closed-out summary
- [x] WIP.md frozen — **FROZEN 2026-12-31**; history lives in `doc/REQUIREMENTS.md` and git

Verification notes:
- Local host-leg probe: see the docs check above (D-57 probe verification)
- The interop module's fresh run required a live Docker cell (compose up →
  healthy + host legs → run → down); the cell was torn down after the run
