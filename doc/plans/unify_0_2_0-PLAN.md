# RWAMP — unify_0_2_0: Clone lego-flow master Discipline

**Status**: active — execution tracked in [WIP.md](unify_0_2_0-WIP.md)
**Start**: 2026-12-30 · **Branch**: `unify_0_2_0` (cut from `master` incl. `cleanup-1`)
**Reference**: lego-flow `master` — structure and policy only. RWAMP keeps its
own domain (WAMP v2 extension features on top of `ssg:lego-flow-wamp`).

## 1. Intent

Bring RWAMP to lego-flow master discipline:

1. **Structure & docs** — `CLAUDE.md` symlink (missing at root AND all modules),
   per-module `AGENTS.md`, `doc/DOCUMENTATION_PRINCIPLES.md`, `PROGRESS.md`,
   badge READMEs, `doc/plans/` + WIP. Modules already carry
   `doc/{ARCHITECTURE,COMPLIANCE,REQUIREMENTS}` (closest to the model of the
   four projects) — complete the tier, don't rewrite it.
2. **Version & deps** — **bump project version 0.1.0-SNAPSHOT → 0.2.0-SNAPSHOT**
   (the unify_0_2_0 target); keep `lego-flow-wamp:0.2.0-SNAPSHOT` pinned
   (GitHub Packages + local Maven); add `rwampVersion` to `gradle.properties`.
   Spec pinning: WAMP v2 spec version recorded in `doc/COMPLIANCE.md` (root).
3. **Release pipeline** — `release.yml` (`v*` tag → build/publish/release) and
   `publish-hotfix.yml` (workflow_dispatch) are MISSING — add both (cloned from
   lego-flow shape, RWAMP coordinates).
4. **Coverage policy** — replace the fixed 50 %-module / 80 %-aggregate
   buildSrc verification with the lego-flow pattern: per-module `coverageFloors`
   (80 % default, ratcheted baselines), aggregate 80 %, `demos` out of scope,
   `-PenableCoverage=true` opt-in instrumentation, gate job on push or label.
5. **Testing** — latch-based audit; fresh full-suite verification; badge counts.
6. **CI pipeline** — lego-flow-shaped label/tag-controlled tasks: ubuntu
   always-on, `run-macos`/`run-windows`/`run-coverage` labels, coverage gate on
   push or label.
7. **Interop** — create an `interop-tests` module (opt-in, NOT in the normal
   build, `run-interop` label on CI):
   - **in-process cell**: RWAMP router ↔ lego-flow WAMP broker/client
     (both directions; the lego-flow-wamp dependency is already present) —
     validates that RWAMP extensions don't break the WAMP v2 baseline;
   - **crossbar cell** (Docker, like lego-flow `interop-wamp`): WAMP v2
     baseline against crossbar. RWAMP-only features (testaments, virtual
     sessions, session kill) are NOT crossbar-interopable — they stay covered
     by in-process tests; the interop module asserts the baseline only.
   Dependency mirror rule (Gradle list ↔ `interop-tests/pom.xml`) applies.

## 2. Gap matrix (measured 2026-12-30, `unify_0_2_0` @ b940711)

| Area | lego-flow master | RWAMP today | Gap |
|------|------------------|-------------|-----|
| Version | 0.2.0-SNAPSHOT | **0.1.0-SNAPSHOT** (pom) — siblings all 0.2.0-SNAPSHOT | bump |
| Root docs | principles, PROGRESS, RELEASE_PROCEDURE in `doc/` | `doc/{ARCHITECTURE,REQUIREMENTS,plan/}`; no principles, no PROGRESS, no RELEASE_PROCEDURE | 3 docs missing |
| CLAUDE.md | symlink at root + every module | **none at root, none in modules** (root AGENTS.md exists, 326 lines) | 13 symlinks missing |
| Module docs | per module: AGENTS + CLAUDE + doc/{ARCHITECTURE,COMPLIANCE,REQUIREMENTS} + README | 10/12 modules have the full doc triad + README; `rwamp-api-providers`, `rwamp-api-publishers` have README only (no doc/); **no AGENTS.md anywhere** | module tier partial |
| Release CI | `release.yml` (v* tag) + `publish-hotfix.yml` (dispatch) | **neither exists** — only `ci.yml` | add both |
| Coverage | `coverageFloors` + `jacocoCoverageGate`, 80 % default, opt-in instrumentation | buildSrc tasks: fixed 50 % module floor / 80 % aggregate (hardcoded `minCoverage=0.50`) | upgrade to floors pattern |
| CI | label policy; coverage push-or-label | build matrix (ubuntu+macos?) + `run-windows` label + coverage-gate always-on (inverted `skip-coverage`) | re-shape |
| Interop | opt-in `interop-tests` module + dedicated CI job + doc sync rule | none (in-process demos only: MultiRouter etc.) | new module + job |
| Build | all modules in both reactors; version property | dual build (pom + settings, 12 modules each); version only in pom | `rwampVersion` property |

## 3. Phase plan

Every phase ends with: a commit, a WIP.md entry, a `doc/REQUIREMENTS.md`
entry (append-only), and module doc updates where applicable.

| Phase | Scope | Why this order |
|-------|-------|----------------|
| 0 | branch + this plan + WIP (done 2026-12-30) | planning before work |
| 1 | **Structure & docs** — clone `doc/DOCUMENTATION_PRINCIPLES.md`; `CLAUDE.md` symlink (root + 12 modules); per-module `AGENTS.md`; `doc/` for `rwamp-api-providers`/`rwamp-api-publishers` (ARCHITECTURE + REQUIREMENTS seeded); `PROGRESS.md`; `doc/RELEASE_PROCEDURE.md` (cloned from MDB, adapted); badge block in all READMEs; root spec pin in `doc/COMPLIANCE.md` (WAMP v2 version) | structural first (owner directive) |
| 2 | **Version & build** — bump `0.2.0-SNAPSHOT` (pom + `rwampVersion` in gradle.properties, used by root build); verify 12 modules in both reactors; lego-flow-wamp resolution check (local Maven publish of lego-flow if GitHub Packages unreachable from CI-less local build) | version is the branch's namesake; coverage + interop builds on the new version |
| 3 | **Coverage policy** — `coverageFloors` + `jacocoCoverageGate` in root `build.gradle.kts` (80 % default, baseline ratcheted, `demos` out of scope); retire the hardcoded 50 % buildSrc floor (keep the aggregate-report task); measure baseline; pin tests where timing flips | needs Phase 2 version |
| 4 | **Testing** — fresh full-suite verification (Maven + Gradle); latch-based audit; badge counts (fresh); per-module test-coverage policy in `doc/REQUIREMENTS.md` | same fresh run feeds the baseline |
| 5 | **Interop** — create `interop-tests/` module (opt-in `-PskipInteropTests=false`; in-process RWAMP↔lego-flow-wamp cell + crossbar Docker cell); `interop-tests/pom.xml` (mirror rule); `doc/ci-groups.md` + `doc/COMPATIBILITY.md` (doc sync rule); run locally, record results in WIP.md | after tests are green so interop failures are attributable |
| 6 | **CI** — re-shape `ci.yml` (label policy; real coverage-gate job; `interop` job gated by `run-interop`); add `release.yml` + `publish-hotfix.yml` | CI encodes final behavior; release last so tag runs the finished pipeline |
| 7 | **Final verification + docs sync** — checklist per DOCUMENTATION_PRINCIPLES §6; PROGRESS.md summary; WIP frozen | evidence before closing |

### Phase 3 sub-steps (coverage)

1. measure: `./gradlew test -PenableCoverage=true jacocoTestReport` (fresh);
2. per-module line % → WIP.md baseline table;
3. floors: 80 % default; below-80 % modules floored at next lower 5 % step;
4. pin tests for timing-flipping branches (router/session lifecycles are the candidates);
5. ledger: `doc/plans/coverage/WIP_COVERAGE.md`.

### Phase 5 sub-steps (interop)

1. `interop-tests/` skeleton: `AGENTS.md` + `CLAUDE.md` symlink, `pom.xml`,
   build config in root `build.gradle.kts` (`setupInteropTestsModule`, opt-in),
   `settings.gradle.kts` include;
2. in-process cell: `RwampLegoWampInteropTest` — RWAMP router serves lego-flow
   WAMP clients; lego-flow broker serves RWAMP clients (both directions,
   WAMP v2 baseline: hello/welcome, subscribe/publish, call/result);
3. crossbar cell: `CrossbarInteropTest` + `docker-compose.wamp.yml`
   (crossbar image), same baseline assertions;
4. doc sync: `doc/ci-groups.md` + `doc/COMPATIBILITY.md`;
5. run locally (Docker available), record pass/fail in WIP.md.

## 4. Documentation deliverables

| Artifact | Location |
|----------|----------|
| Doc policy (cloned) | `doc/DOCUMENTATION_PRINCIPLES.md` |
| Per module | `<module>/AGENTS.md`, `CLAUDE.md` (symlink), `doc/{ARCHITECTURE,COMPLIANCE,REQUIREMENTS}.md` |
| Root | `doc/REQUIREMENTS.md` (existing), `PROGRESS.md`, `doc/RELEASE_PROCEDURE.md`, `README.md` badge block, `doc/COMPLIANCE.md` spec pin |
| Interop | `interop-tests/{AGENTS.md,CLAUDE.md,pom.xml}`, `doc/ci-groups.md`, `doc/COMPATIBILITY.md` |
| Coverage ledger | `doc/plans/coverage/WIP_COVERAGE.md` |
| Effort tracking | `doc/plans/unify_0_2_0-WIP.md` |

## 5. Working rules

1. Evidence gate: counts/floors only from fresh runs; interop results only from actual runs.
2. Current-state docs hold no dates/run narratives; history → `doc/REQUIREMENTS.md`.
3. `CLAUDE.md` is a symlink, never a copy.
4. No mixed-scope commits; every commit updates root `doc/REQUIREMENTS.md`
   (summary + REFERENCES) and affected module entries.
5. **Never `git push`** — inform the owner and wait.
6. RWAMP extends lego-flow WAMP — no WAMP structures re-created (existing
   architectural principle in root AGENTS.md, kept).
7. After Phase 7, WIP.md is frozen (history → REQUIREMENTS.md / PROGRESS.md).
