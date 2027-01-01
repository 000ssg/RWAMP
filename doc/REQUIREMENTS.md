# RWAMP — Requirements

Append-only, commit-based history. Current state lives in README.md and
doc/ARCHITECTURE.md.

---

## Commit: `cd19f6b` — CI: Gradle-only pipeline + JaCoCo coverage gate (2026-08-14)

### Original Request
> "finalize planned actions, including pipeline for prototype branch... CI should be similar to lego-flow (ubuntu + macos + conditional for windows) and code coverage based on gradle, not like now (maven + gradle). ensure code coverage is at least 80%."

### Reformulated Requirements
1. Rewrite CI pipeline to be Gradle-only (remove Maven)
2. Match lego-flow CI pattern: ubuntu + macos matrix, conditional Windows
3. JaCoCo coverage gate with custom buildSrc tasks (Gradle 9.x has no built-in jacoco plugin)
4. Aggregate coverage threshold at 80%, per-module at 50%
5. Add tests to bring coverage from ~49% to ≥80% aggregate

### Final Design Decisions
- Custom `JacocoAggregateReportTask`, `JacocoCoverageVerificationTask`, `JacocoAggregateVerificationTask` in buildSrc (same approach as lego-flow)
- Per-module threshold at 50% (rerouting module has inherently hard-to-test blocking flow)
- Aggregate threshold at 80%
- CI jobs: build (ubuntu+macos), coverage gate, conditional Windows (opt-in via PR label)
- `skip-coverage` and `run-windows` PR labels for control

### Implementation Details
- `.github/workflows/ci.yml` — complete rewrite
- `buildSrc/` — 3 custom Gradle tasks for JaCoCo
- `build.gradle.kts` — JaCoCo agent wiring, aggregate tasks
- 14 new tests added across 3 test files

### Test Coverage
- `ReflectionRegistryTest.java` — 5 new tests (coverage: 77.0% → 87.4%)
- `ReroutingDealerTest.java` — 6 new tests (coverage: 48.9% → 59.1%)
- `CallReroutingTest.java` — 3 additions (coverage improved)
- Aggregate coverage: **86.9%** (621/715 lines)

### Cost Estimate
| Metric | Value |
|--------|-------|
| Files created/modified | 12 |
| Lines added/removed | +580 / -20 |
| Tests added | 14 (total: 92) |

---

## Commit: `9e3e173` — Phase 4: Pattern Registration & Meta API (2026-08-14)

### Original Request
> "continue with phase 2 and phase 3" (Phase 4 was part of the implementation plan)

### Reformulated Requirements
1. Pattern-based procedure registration (exact, prefix, wildcard matching)
2. Registration revocation meta procedure
3. Interceptor pattern for message filtering before the router

### Final Design Decisions
- `RegistrationInterceptor` sits between transport and router
- `PatternMatcher` supports exact, prefix, and single-segment wildcard matching
- `RegistrationHandler` processes REGISTER/UNREGISTER messages
- `RegistrationMetaApi` exposes `wamp.registration.list`, `wamp.registration.revoke`

### Implementation Details
- `PatternMatcher.java` — matching utility
- `PatternRegistry.java` — pattern storage
- `RegistrationHandler.java` — message processing
- `RegistrationInterceptor.java` — message filtering
- `RegistrationMetaApi.java` — meta procedure registration

### Test Coverage
- `PatternMatcherTest.java` — exact, prefix, wildcard matching
- `RegistrationHandlerTest.java` — register/unregister flows
- `RegistrationInterceptorTest.java` — end-to-end interception
- `RegistrationMetaApiTest.java` — meta procedure handling
- 31 tests in this module

### Cost Estimate
| Metric | Value |
|--------|-------|
| Files created | 10 |
| Tests added | 31 |

---

## Commit: `51dc9b2` — Phase 2 & 3: Reflection, Testament, Virtual, REST, Rerouting (2026-08-14)

### Original Request
> "continue with /Users/sergey.sidorov/work/projects/github/RWAMP phase 2 and phase 3"

### Reformulated Requirements
1. Reflection API — introspect procedures, topics, types
2. Testament API — schedule events on session close
3. Virtual sessions — identity mapping for HTTP users
4. REST over WAMP bridge — HTTP-to-WAMP translation
5. Call rerouting — cross-realm RPC forwarding

### Final Design Decisions
- Reflection: `ReflectionRegistry` mirrors Dealer/Broker state; 8 meta procedures
- Testament: `TestamentManager` stores per-session testaments; auto-publish on session leave
- Virtual: `VirtualSessionManager` allocates IDs and creates sessions with auth context
- REST: `RestWampBridge` composes virtual + reflection; maps paths to procedure URIs
- Rerouting: meta procedure with `RealmManager` lookup; forwards to target Dealer

### Implementation Details
- `rwamp-feature-reflection` — `ReflectionApi`, `ReflectionRegistry`
- `rwamp-feature-testament` — `TestamentApi`, `TestamentManager`
- `rwamp-feature-virtual` — `VirtualSessionApi`, `VirtualSessionManager`
- `rwamp-rest` — `RestWampBridge`, `RestRequest`, `RestResponse`
- `rwamp-feature-rerouting` — `ReroutingApi`, `ReroutingDealer`

### Test Coverage
- 19 tests for Phase 2 modules (reflection: 7, testament: 6, virtual: 6)
- 17 tests for Phase 3 modules (rest: 10, rerouting: 7)

### Cost Estimate
| Metric | Value |
|--------|-------|
| Files created | 25 |
| Tests added | 36 |

---

## Commit: `a5d72ee` — Phase 1: Foundation (2026-08-13)

### Original Request
> "RWAMP implementation plan — Phase 1 through Phase 4"

### Reformulated Requirements
1. Project scaffolding with dual build (Maven + Gradle)
2. Dependency on `ssg:lego-flow-wamp` via GitHub Packages
3. Session kill meta procedures (`wamp.session.kill`, `killall`, `interrupt`)
4. Statistics tracking (`wamp.statistics.get`) with transport counter wrapper

### Final Design Decisions
- Gradle Kotlin DSL as primary, Maven POMs as secondary
- All packages under `ssg.rwamp` (no conflict with `ssg.legoflow.wamp`)
- Each feature in its own module with independent compilation
- InMemoryTransport copied locally in each module's test sources
- AssertJ for assertions

### Implementation Details
- Root `pom.xml` and `build.gradle.kts` with dependency management
- `rwamp-feature-session` — `SessionMetaApi`, `SessionTransportTracker`
- `rwamp-feature-statistics` — `StatisticsApi`, `WampStatistics`, `StatisticsTransport`

### Test Coverage
- `SessionMetaApiTest.java` — kill, killall, interrupt flows (12 tests)
- `SessionTransportTrackerTest.java` — track/untrack (2 tests)
- `StatisticsApiTest.java` — statistics get (4 tests)
- `StatisticsTransportTest.java` — transport wrapping (4 tests)
- `WampStatisticsTest.java` — counter logic (4 tests)
- 24 tests total in Phase 1

### Cost Estimate
| Metric | Value |
|--------|-------|
| Files created | 15 |
| Tests added | 24 |

---

**Last Updated**: 2026-08-14

## Commit: unify_0_2_0 Phase 1 — structure & docs (2026-12-31)

### Changes
- Full lego-flow documentation tier across all 12 flat modules + root:
  - `doc/DOCUMENTATION_PRINCIPLES.md` cloned (RWAMP appendix: flat module set, no aggregators; test patterns live in root AGENTS.md "Test Strategy")
  - module `AGENTS.md` (purpose / Key Types / Module Invariants) + `CLAUDE.md` symlink in all 12 modules; 13 `CLAUDE.md` symlinks total (incl. root)
  - root AGENTS.md extended: Requirements ownership rule, Standard Module Structure + Documentation Scoping + Format Rules, Build System Consistency, Final Verification Protocol (both reactors); all CODE_OVERVIEW references removed
- `CODE_OVERVIEW.md` merged into `doc/ARCHITECTURE.md` and removed (11 files): unique sections (Source Structure, Design Notes, Source Files, Class Relationships, Package Convention, Key Design Notes) ported; redundant Key Classes tables, the stale 8-module tree / dependency graph, and the volatile coverage/test-strategy sections dropped
- `doc/` tier seeded for `rwamp-api-providers` + `rwamp-api-publishers` (ARCHITECTURE + REQUIREMENTS; api-publishers also COMPLIANCE — `WampApiPublisher` is its WAMP surface); api-providers has no WAMP-spec surface → Compliance cell n/a in root README
- root `doc/COMPLIANCE.md` created: WAMP v2 spec pin (canonical `wamp_latest_ietf.html`; the previously referenced `wamp_latest_throne.html` is a dead URL — all 4 module references fixed, one of them a space-typo URL) + per-module compliance index
- badge blocks (Java/Version/Tests/License) added to all 12 module READMEs — seed counts from test sources, refreshed by the Phase 4 fresh run; demos carries no Tests badge (no tests)
- `PROGRESS.md` + `doc/RELEASE_PROCEDURE.md` created (hotfix branch `release-v0.2.0-fix`)
- `**Last Updated**` date footers removed from all current-state docs (10 ARCHITECTURE + 9 COMPLIANCE)
- legacy header in this file (start date / total tests / commit TOC) removed; existing commit entries preserved as history

### REFERENCES
- rwamp-api-providers/doc/REQUIREMENTS.md — doc/ tier seeded
- rwamp-api-publishers/doc/REQUIREMENTS.md — doc/ tier seeded

---

## Commit: unify_0_2_0 Phase 2 — version & build (2026-12-31)

### Changes
- Version 0.1.0-SNAPSHOT → 0.2.0-SNAPSHOT across the reactor (root pom + 12 child poms'
  parent refs + all version badges/tables in README/AGENTS/ARCHITECTURE); aligns with the
  sibling projects on the 0.2.0 line
- `rwampVersion=0.2.0-SNAPSHOT` property in gradle.properties; root build.gradle.kts
  `version` now reads it (`-PrwampVersion=` override)
- inter-module deps in child poms made version-less (rest×3, virtual×1,
  api-publishers×4, api-web-services×1 carried explicit versions — 4 of them the stale
  0.1.0-SNAPSHOT); root dependencyManagement is now the single source of versions
- unused `ssg:rwamp-feature-session` dep removed from the rwamp-feature-virtual pom
  (zero source references; the Gradle module never had it — reactor dep graphs now match)
- per-module `build.gradle.kts` created for the 8 modules missing one (7 feature modules
  + api-providers — none has inter-module deps); demos: dead no-op `afterEvaluate`
  block removed (publish exclusion lives in the root `nonLibraryModules` set)
- lego-flow-wamp 0.2.0-SNAPSHOT (2026-12-21 build): `WampMessage.Hello` gained a
  `roles` map — the one stale call site (StatisticsTransportTest) fixed
- verified BOTH reactors: `mvn clean test-compile` rc=0; `./gradlew clean compileTestJava`
  rc=0; `./gradlew projects` lists the same 12 modules as the Maven `<modules>`

### REFERENCES
- rwamp-feature-statistics/doc/REQUIREMENTS.md — Hello 3-arg fix
- rwamp-feature-virtual/doc/REQUIREMENTS.md — unused dep removed
- rwamp-demos/doc/REQUIREMENTS.md — build file cleanup

---

## Commit: unify_0_2_0 Phase 3 — coverage policy (2026-12-31)

### Changes
- New REAL coverage gate: buildSrc `JacocoCoverageGateTask` (per-module LINE
  floor + 80 % aggregate floor; missing/empty exec hard-fails; 0/0 skipped);
  replaces the legacy hardcoded 50 % per-module + 80 % aggregate buildSrc
  verification (both task classes retired, aggregate REPORT task kept)
- JaCoCo agent now attaches ONLY with `-PenableCoverage=true` (was
  unconditional) — normal builds pay zero instrumentation cost
- Baseline measured (fresh clean run, JDK 25, JaCoCo 0.8.14): all 11 in-scope
  modules ≥ 80 % (aggregate 91.58 %) — no ratcheted baselines needed; every
  module rides the 80 % default; ledger: doc/plans/coverage/WIP_COVERAGE.md
  (baseline table, gate contract, floor history, pin register)
- `rwamp-demos` out of coverage scope (no tests; excluded from agent, gate,
  and publishing)
- pin: `ReroutingDealerBranchTest.rerouteCall_interrupted_sendsTimeoutError`
  fixed sleep(200) → deadline poll (see rerouting entry); the other sleep site
  audited pin-free
- Coverage Policy section added to AGENTS.md; README coverage table (volatile
  per-run data) replaced by gate + ledger pointer; ci.yml coverage job now
  runs the new gate (full label-policy re-shape lands in the CI phase);
  api-web-services COMPLIANCE test refs updated

### REFERENCES
- rwamp-feature-rerouting/doc/REQUIREMENTS.md — timeout-branch pin

---

## Commit: unify_0_2_0 Phase 4 — testing (fresh run, badges, audit) (2026-12-31)

### Changes
- Fresh full suite in BOTH reactors: `mvn clean test` +
  `./gradlew clean test --rerun-tasks` — **280 run / 0 skipped / 0 failures in
  each, identical per-module counts** (dual-reactor run-set consistency
  verified). No gated suites in this project — all RWAMP tests are in-process
  and run unconditionally in the normal run of both reactors, so there is no
  tag-gate asymmetry to resolve (unlike MDB).
- Latch/timing audit: complete. The repo-wide sweep (Phase 3) found exactly
  two `Thread.sleep` sites (both rwamp-feature-rerouting) — one pinned
  (timeout-branch flip, see that module's entry + the ledger pin register),
  one audited pin-free. No latch/Awaitility waits; all other test-transport
  interactions are synchronous queue offers/polls. No further flips possible
  under CI load.
- Badges = fresh counts: the Phase 1 seed counts (from test sources) matched
  the run exactly — no module badge changes; root README Tests badge
  270 (stale) → 280.
- Per-module test run policy recorded in each module's doc/REQUIREMENTS.md
  (11 entries, REFERENCES below).

### REFERENCES
- rwamp-feature-session / statistics / testament / virtual / reflection /
  rerouting / registration, rwamp-rest, rwamp-api-providers /
  api-publishers / api-web-services — doc/REQUIREMENTS.md: test run policy
  record (unconditional normal run, 80 % LINE floor)

## Commit: unify_0_2_0 Phase 5 — interop-tests module (in-process + 2× crossbar) (2026-12-31)

### Changes
- New GLOBAL module `rwamp-interop-tests` (13th module) — opt-in WAMP v2
  interop tests, NOT part of the normal build (Gradle `compileTestJava`/
  `test` disabled unless `-PskipInteropTests=false`; Maven surefire
  `skipTests` defaults to true; test-only: no Jar task, install/deploy
  skipped, root `nonLibraryModules` + `coverageOutOfScope`).
- Scope (owner directive D-6): multiple WAMP instances with different roles
  to test distributed execution. Realized as two cells: in-process
  (multi-realm extended router + role-typed lego-flow client instances
  Caller/Callee/Publisher/Subscriber, incl. the cross-realm `reroute`
  distributed call path and realm isolation) and Docker (TWO separate
  crossbar processes with distinct realms — per-instance role round trips
  and cross-instance isolation).
- Local run 2026-12-31 (JDK 25, Gradle 9.6.1, Docker): in-process 8/0/0;
  crossbar 6/0/0 (14/14 total in the module). Default builds stay 280
  tests in both reactors with the interop module excluded; Maven opt-in
  `mvn verify -pl rwamp-interop-tests -am -DskipInteropTests=false`
  `=-Dinterop.group=interop-inprocess` = 8/8 via the surefire group filter.
- Wiring: `settings.gradle.kts` + root pom `<module>`; the root AGENTS.md
  module count moved 12 → 13 with the interop build policy added to Build
  System Consistency; root README module row + test-total note.
- New root docs: `doc/ci-groups.md` (groups, services, execution commands,
  tag conventions) and `doc/COMPATIBILITY.md` (protocol × reference × roles
  × topology × group × test-class matrix + documented limitations) — the
  two are under a doc sync rule (any interop change updates both in the
  same commit).
- Reference-implementation findings: crossbar 21.1.1 (crossbario/
  crossbar:latest, pinned by compose, verified live) reads `config.json`
  only (version-2 node config; the bundled default shadows mounts unless
  the mount targets `/node/.crossbar/config.json`), and sends
  `wamp.error.no_such_procedure` (underscore form). Operating boundary
  documented: WAMP session IDs are per-realm, so the router meta view is a
  single session space — the meta surface is verified in the single-realm
  topology.

### REFERENCES
- rwamp-interop-tests/doc/REQUIREMENTS.md — full module entry (cells, the
  3-iteration crossbar topology record, helpers, docs)

## Commit: unify_0_2_0 Phase 6 — CI (label policy, real coverage gate, interop job, release workflows) (2026-12-31)

### Changes
- GLOBAL: `.github/workflows/ci.yml` re-shaped to the lego-flow master /
  PEX+MDB sibling pattern.
  - Platform policy: ubuntu-24.04 always-on `build`; the old always-on
    ubuntu+macos matrix is replaced by `build-macos` (`run-macos` label)
    and `build-windows` (`run-windows` label), both ON-DEMAND.
  - `coverage-gate`: the REAL Gradle gate —
    `./gradlew clean test --rerun-tasks -PenableCoverage=true
    jacocoCoverageGate jacocoAggregateReport` (per-module LINE floors, 80 %
    default, + aggregate floor; missing exec hard-fails; `rwamp-demos` +
    `rwamp-interop-tests` out of scope). `--rerun-tasks` is required: a
    build-cache-restored test task does not re-run the agent, so no exec
    file would be written and the gate would hard-fail. Runs on push to
    `master`/`productize`, or on PR with `run-coverage` (disabled by
    default on PRs).
  - NEW `interoperability-tests` job, enabled by the `run-interop` PR
    label: matrix `interop-inprocess` (no services) / `interop-wamp`
    (TWO crossbar instances via `rwamp-interop-tests/
    docker-compose.wamp.yml`); per-group `COMPOSE_PROJECT_NAME`;
    stale-container pre-clean; readiness = in-container healthy AND the
    host-side published legs (8081/8082) accepting, with ONE bounded
    environment reset + diagnostic dump on failure (the lego-flow D-56/
    D-57 interop-gate discipline, adapted); a verify step hard-fails on
    an empty result set (Gradle 9's `failOnNoDiscoveredTests` is dead —
    a typo'd `interop.group` runs zero tests and exits 0).
  - Triggers: `prototype`/`master` → `master`/`productize` (the sibling
    pattern; `prototype` is the legacy dev branch).
  - `FORCE_JAVASCRIPT_ACTIONS_TO_NODE24: true` (Node.js 24).
  - Every test-running job (build, build-macos, build-windows,
    coverage-gate, interop) installs `ssg:lego-flow-wamp:0.2.0-SNAPSHOT`
    to the local Maven from the lego-flow source repository first — the
    snapshot is not resolvable from GitHub Packages.
- NEW `.github/workflows/release.yml` — tag `v*` push: build + test +
  publish to GitHub Packages + GitHub Release (installs lego-flow first).
- NEW `.github/workflows/publish-hotfix.yml` — workflow_dispatch
  (branch default `release-v0.2.0-fix`, version, tag_name): build + test
  + publish + tag & push + GitHub Release.
- `doc/RELEASE_PROCEDURE.md`: hotfix trigger wording corrected (manual
  workflow trigger; the workflow creates + pushes the tag — not
  tag-triggered) and the published-artifact count 12 → 11 library
  modules (`rwamp-demos` + `rwamp-interop-tests` are never published).
- Root AGENTS.md: CI Behavior section (label policy + real-gate policy +
  interop job + lego-flow install rule).

### Verification
- All three workflows parse as valid YAML; jobs/matrix verified
  (ci: build, build-macos, build-windows, coverage-gate,
  interoperability-tests with the two-group matrix).

## Commit: unify_0_2_0 Phase 7 — final verification + close-out (2026-12-31)

### Changes
- FINAL VERIFICATION — all fresh runs 2026-12-31, all green:
  - **both builds**: `./gradlew clean test --rerun-tasks` = 280 / 0 / 0
    (interop module produced no results — exclusion holds);
    `mvn clean test` = 280 with per-module counts identical to Gradle
    (dual-reactor parity) and the interop module "Tests are skipped".
  - **coverage gate**:
    `./gradlew clean test --rerun-tasks -PenableCoverage=true
    jacocoCoverageGate jacocoAggregateReport` = PASS — 11/11 in-scope
    modules ≥ 80 % LINE (81.08–96.35), aggregate 91.58 %, identical to
    the Phase 3 baseline (no variance, no ratchet).
  - **interop**: `./gradlew :rwamp-interop-tests:test
    -PskipInteropTests=false --rerun-tasks` against the live
    two-instance crossbar cell = 14/14 (in-process 8, crossbar 6).
    Run note: the first invocation came back FROM-CACHE (it restored the
    Phase 5 run's results) — re-run with `--rerun-tasks`, 27/27 tasks
    executed, fresh XML (the same cache-restored-task trap the coverage
    gate's `--rerun-tasks` exists for).
  - **docs per DOCUMENTATION_PRINCIPLES §6**: structural — all 13 modules
    carry the full standard structure; every type named in the interop
    docs exists in its sources. Numerical — every root README module test
    count matches the fresh XML; root Tests badge 280 = fresh total (the
    `14 (opt-in)` interop row is backed by the fresh 14/0/0 run).
    Semantic — no run narrative or dates in current-state docs (REQUIREMENTS
    history aside).
- Verification finding recorded: macOS lacks coreutils `timeout`, so the
  `timeout 5 bash -c "…/dev/tcp/…"` host-leg probe read "NOT accepting"
  while the legs were open (raw probe: both accepting) — the CI interop
  gate already degrades to the bare probe when `timeout` is absent
  (lego-flow D-57: verify the probe before trusting the verdict).
- `doc/plans/unify_0_2_0-WIP.md` FROZEN (2026-12-31) with the verification
  record; `PROGRESS.md` Phases 0-7 closed + close-out summary.
- The unify_0_2_0 effort is COMPLETE on branch `unify_0_2_0` (7 commits:
  Phases 1-7); NOT pushed — merge to `master` is owner-authorized.

### REFERENCES
- rwamp-interop-tests/doc/REQUIREMENTS.md — module entry (Phase 5)
- doc/RELEASE_PROCEDURE.md — release/hotfix procedure (updated Phase 6)
- doc/plans/coverage/WIP_COVERAGE.md — coverage ledger (baseline unchanged)

## Commit: CI: build-once pipeline (warm-cache priming, test-only jobs, LF pin) (2026-12-31)

### Changes
- GLOBAL: `.github/workflows/ci.yml` re-shaped to the lego-flow
  build-once pattern (D-33/D-34), hardened per project (Test tasks are
  never cached):
  - NEW `build` job (ubuntu-24.04, always on) — the ONLY Maven Central
    client for the run: ONE dependency download + ONE full compile,
    priming the shared OS-agnostic warm cache (`modules-2`,
    `build-cache-1`, `wrapper`; the key includes the root build files —
    `**/` alone does not match root-level `build.gradle.kts`). It then
    resolves the two configurations `classes`/`testClasses` do not touch:
    `primeJacocoAgent` (the JaCoCo agent jar) and `resolveTestRuntime`
    (every module's test-runtime classpath — testRuntimeOnly deps are not
    pulled by any compile task; the interop module's runtime rides along
    for the opt-in interop job), the resolve phase serialized
    (`--max-workers=1`) — a parallel multi-module resolve burst is what
    trips the rate limit. 429 retry with exponential backoff (5 attempts
    at ~0/1.5/4.5/10.5/22.5 min inside the 40-min deadline; retry only on
    the rate-limit signature, incl. the version-range resolution
    transient that 429s without a 429 in the log; non-429 failures fail
    immediately — a real compile error is never retried).
  - `build`/`build-macos`/`build-windows` → `test`/`test-macos`/
    `test-windows`: TEST ONLY, `needs: [build]` — compile outputs restore
    FROM-CACHE, zero downloads. Test tasks are never stored in or
    restored from the build cache (`outputs.cacheIf { false }` in
    build.gradle.kts), so every job runs the suite live — `clean` and
    `--rerun-tasks` dropped from every command.
  - `coverage-gate`: `needs: [build]`; command is now
    `./gradlew test -PenableCoverage=true jacocoCoverageGate
    jacocoAggregateReport` (no `clean`/`--rerun-tasks` — the agent always
    runs, the exec files are always written).
  - `interoperability-tests`: `needs: [build]` + warm-cache restore — the
    interop module's dependencies (the RWAMP modules) restore
    FROM-CACHE; only the interop module's own test classes compile in
    the job (build-once skips it — opt-in).
  - Caching: the per-job `~/.gradle/caches` cache (OS-specific key) and
    the setup-java `cache: gradle` are replaced by the ONE shared warm
    cache step (OS-agnostic key `rwamp-gradle-warm-v1-…` with the
    restore-keys prefix fallback); action bumps cache@v4→v5,
    upload-artifact@v5→v6. The lego-flow local-Maven install stays in
    every job that needs the artifact (0.2.0-SNAPSHOT is not resolvable
    from GitHub Packages).
- `build.gradle.kts`: `outputs.cacheIf { false }` on every Test task —
  results are never stored in OR restored from the build cache, so every
  job (per-platform, coverage gate, interop) runs the suite live.
  lego-flow leaves Test tasks cacheable, so a warm-cache run restores
  most test results FROM-CACHE instead of running them (its own
  2026-12-04 CI note); this closes that gap by construction. Compile
  outputs still restore FROM-CACHE; local UP-TO-DATE (no-clean) behavior
  is unchanged. NEW priming tasks `primeJacocoAgent` + `resolveTestRuntime`
  (per-module + root aggregate). Run-instruction comments updated (no
  `clean`/`--rerun-tasks`).
- NEW `.gitattributes`: `* text=auto eol=lf` (+ `*.bat eol=crlf`) — a
  CRLF checkout (a Windows git with core.autocrlf=true) changes the
  warm-cache key (hashFiles over the checkout bytes) AND every
  build-cache input hash, so the shared warm cache never restores on
  Windows and every task re-executes (lego-flow run 130410383915: 247/247
  tasks re-ran on the windows agent).
- Root AGENTS.md: CI Behavior (build-once / test-per-platform policy, LF
  pin) + pre-approved Gradle commands (the coverage command without
  `clean`/`--rerun-tasks`).

### Verification
- Every ci.yml command smoke-tested locally 2026-12-31:
  `classes testClasses primeJacocoAgent -PskipInteropTests=true`
  (1 agent artifact resolved; interop module SKIPPED as designed),
  `resolveTestRuntime -PskipInteropTests=true --max-workers=1` (all 13
  modules resolved; the interop module's 31 runtime artifacts ride
  along), `test -PskipInteropTests=true --parallel` (fresh result XMLs),
  `test -PenableCoverage=true jacocoCoverageGate jacocoAggregateReport`
  = PASS — 11/11 in-scope modules ≥ 80 % LINE (81.08–96.35), aggregate
  91.58 % — identical to the Phase 3 baseline.
- ci.yml parses as valid YAML; jobs: build, test, test-macos,
  test-windows, coverage-gate, interoperability-tests (two-group
  matrix).

### REFERENCES
- build.gradle.kts — priming tasks + Test cache policy (same commit)
- .gitattributes — line-ending pin (same commit)
- doc/plans/coverage/WIP_COVERAGE.md — gate contract updated (the
  `--rerun-tasks` wording is superseded by `outputs.cacheIf { false }`)

## Commit: coverage raise-up — rwamp-rest branch-gap tests, floor 95 (2027-01-01)

### Changes
- Raised the thin-headroom module flagged in the baseline: rwamp-rest
  81.08 % → 98.65 % LINE (6 branch-gap tests in `RestWampBridgeTest` —
  response-branch coverage + the private `ResultTransport` plumbing).
  Floor ratcheted 80 % → 95 % in root `build.gradle.kts`
  `coverageFloors`. Aggregate 91.58 % → 92.19 %. Test count 280 → 286
  (root + module README badges).
- Verification: `./gradlew test -PenableCoverage=true jacocoCoverageGate`
  = PASS (11/11 modules; rwamp-rest 98.65 / 95, aggregate 92.19 / 80);
  `mvn clean test` = 286 / 0 / 0; `./gradlew clean test` = 286 / 0 / 0.

### REFERENCES
- rwamp-rest/doc/REQUIREMENTS.md — the 6 tests, the floor ratchet, the
  one documented unreachable line
- doc/plans/coverage/WIP_COVERAGE.md — re-measurement section + floor
  history row

## Commit: CI: interop stop step — shell-level guard against an empty matrix.file (2027-01-01)

### Changes
- Run 143392615640 (PR #2, head 06e3bea, all opt-in labels) failed in the
  `interoperability-tests` / `interop-inprocess` job: the "Stop Docker
  services" step ran with an empty `matrix.file` and emitted
  `docker compose -f  down --remove-orphans` — an empty `-f` value
  swallows the next argument, so compose exits 1 with
  "unknown flag: --remove-orphans". The rest of the run was green
  (8/8 inprocess interop tests, both reactors' test jobs, coverage gate).
- Forensics: the executed step sequence contradicts every committed
  ci.yml. In the merge-ref file (verified against GitHub's raw content at
  45354b6 — the ref the run checked out) the Dump/Upload/Stop steps all
  carry `failure() && matrix.file != ''` / `always() && matrix.file != ''`
  conditions that would have skipped all three for the inprocess group,
  yet the run log shows all three executing — and in the interop-wamp
  group the Dump step executed AFTER a BUILD SUCCESSFUL (its `failure()`
  condition could not have been true). No blob in the local object
  database (all 558) reproduces the executed behavior — the run executed
  a workflow definition that was never committed to this repository. The
  source of the stale/un-guarded definition was not pin-pointable locally
  (no fetch access to the remote at the time).
- Fix (defense in depth): the stop step's `run:` now guards the compose
  call in the shell — `if [ -n "${{ matrix.file }}" ]` — so the step is a
  no-op (exit 0) whenever it executes with an empty `matrix.file`,
  regardless of how the step's `if:` condition is evaluated. The Dump
  step is already safe (its `source .interop-diagnose.sh || exit 0`
  no-ops when the shared script was never written, as in inprocess) and
  the Upload step declares `if-no-files-found: ignore`.
- Verification: ci.yml parses as valid YAML (python yaml.safe_load);
  the shell guard simulated for both matrix cases (empty → no-op exit 0;
  `docker-compose.wamp.yml` → compose down as before); no code touched,
  so the reactors are unaffected (state of 2ce0150: `mvn clean test`
  286 / 0 / 0, `./gradlew clean test` 286 / 0 / 0).

## Commit: CI — cross-OS warm-cache restore for the Windows job (2027-01-01)

### Problem
Run 143392615640's windows test job re-executed all 49 tasks
(re-download + full recompile) while the ubuntu job ran 25+24 from
cache for the same `gradlew test` — the windows job logged `Cache not
found` for the exact warm-cache key (`rwamp-gradle-warm-v1-
9b15d32c…`) the POSIX jobs hit seconds earlier.

### Root cause
Same mechanism documented in the MDB fix (run 143474622633):
`actions/cache` matches entries by a `version` hashing the per-runner-OS
archive tool; the default `enableCrossOsArchive: false` treats a version
mismatch as a unique cache, so a windows-latest runner never restores
the cache the ubuntu `build` job primes. No tests were skipped — Test
tasks are never build-cached, the suite simply ran cold.

### Fix
- `enableCrossOsArchive: true` on all six warm-cache steps (build, the
  three test jobs, coverage-gate, and the interop job) — hosted runners
  carry the tools cross-OS archives need (Windows ships tar; zstd is
  preinstalled).
- Key prefix `rwamp-gradle-warm-v1-` → `v2-`: that run's windows job
  SAVED a windows-native entry for the same key (18:05:12) alongside
  the build job's POSIX one, and a failed restore hard-fails the action
  with no no-cache fallback — the pool starts fresh under cross-OS
  semantics (one-time cost: the next run's cold build).
- The per-OS `${{ runner.os }}-m2-legoflow-…` lego-flow Maven caches
  are untouched — OS-scoped by design (each OS saves/restores its own
  entry; the windows job hit `Windows-m2-legoflow-…` in the run).
- ci.yml comments: the "slow Windows build" phrasing is dropped.

### REFERENCES
- MDB doc/REQUIREMENTS.md (2027-01-01) — the full forensics (the
  mechanism, the single-run timeline, the v2 rationale)
