# RWAMP — Coverage Ledger

Append-only. Baselines, floor history, and the pin register. Floors live in
the root `build.gradle.kts` (`coverageFloors` + `coverageAggregateFloor`).

Owner target: ≥ 80 % LINE per module (95 % where feasible); modules below the
target without a documented substantiation are not acceptable — the
raise-up work ratchets both coverage and floors toward the target.

## Baseline (measured 2026-12-31, JDK 25, JaCoCo 0.8.14, fresh clean run)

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
| rwamp-rest | 81.08 | 80 (default — thin 1.08 pt headroom; raise-up priority) |
| **aggregate (11 in-scope modules)** | **91.58** | **80** |

All 11 in-scope modules measure ≥ 80 % — no ratcheted baselines were needed;
every module rides the 80 % default.

## Re-measurement (raise-up, 2027-01-01)

rwamp-rest was the only flagged module (81.08 %, thin 1.08 pt headroom —
"raise-up priority" in the baseline table). 6 branch-gap tests added to
`RestWampBridgeTest`: the empty-Result-args → 404 branch, the
`WampMessage.Error` → 500 branch (incl. `RestResponse.serverError`), the
unmapped-path publish → 404 branch, the List/scalar `buildArgs` body
branches (incl. null element → `""`), and the private `ResultTransport`
plumbing (`receive`/`close`/`isOpen`/`captured` — reached by name, the class
is bridge-internal). Measured 81.08 % → 98.65 %; floor ratcheted to 95 %
(next lower 5 % step; the owner target "95 % where feasible" is met). The
single remaining missed line is the defensive fallback in `handle()`
(response neither `Result` nor `Error` — unreachable through the public
API: `WampRouter.route()` always sends one of the two for a `Call`).
Aggregate re-measured over the full in-scope set on the next gate run.

## Gate contract

- The JaCoCo agent attaches ONLY with `-PenableCoverage=true` — normal builds
  pay zero instrumentation cost.
- Test tasks are never restored from the build cache (`outputs.cacheIf
  { false }` in root build.gradle.kts) — the agent always runs and the
  exec files are always written, so the gate command needs no
  `clean`/`--rerun-tasks` (supersedes the `--rerun-tasks` contract of the
  pre-build-once CI shape).
- `jacocoCoverageGate` (buildSrc `JacocoCoverageGateTask`): per-module LINE
  floor (last LINE counter across all classes incl. inner classes — standard
  JaCoCo counter) + 80 % aggregate floor. Missing or empty exec data
  HARD-FAILS (tests ran without the agent = broken wiring, not a coverage
  result). 0/0-line modules are skipped with a log line.
- Out of scope: `rwamp-demos` (usage examples, no tests — the module is
  excluded from the agent, the gate, and publishing).
- CI: the `coverage-gate` job runs `./gradlew test -PenableCoverage=true
  jacocoCoverageGate jacocoAggregateReport` on push to `master`/`productize`
  or on PR with the `run-coverage` label (build-once shape: the job
  `needs: [build]`, compiles restore FROM-CACHE, the suite runs live).

## Floor history

| Date | Change | Reason |
|------|--------|--------|
| 2026-12-31 | Baseline: all 11 modules ≥ 80 % (aggregate 91.58 %); no ratcheted floors; aggregate floor 80 % | First real gate (unify_0_2_0 Phase 3); retires the legacy hardcoded 50 % per-module / 80 % aggregate buildSrc verification |
| 2027-01-01 | rwamp-rest 81.08 % → 98.65 %; floor 80 % (default) → 95 %; aggregate re-measured | Raise-up of the thin-headroom module (6 branch-gap tests; see re-measurement section) |

## Pin register

Tests whose timing-sensitive branches could flip the coverage (or the test
itself) under CI load. The fix is pinning the branch, never lowering the floor.

- `ReroutingDealerBranchTest.rerouteCall_interrupted_sendsTimeoutError` — the
  original fixed `Thread.sleep(200)` was only a LOWER bound: it had to outlast
  the 100 ms call timeout, and under CI load it could end before the timeout
  fired — the `interrupt()` would then take a different error path and the
  `contains("timeout")` branch would flip. Now polls the response queue to a
  5 s deadline (budget ≫ 100 ms timeout + CI scheduling headroom), then the
  hard assert on the timeout error.
- `ReroutingDealerRerouteTest.QueueTransport_receive_interrupted` — audited,
  NO pin needed: an interrupt delivered before the thread starts still makes
  `LinkedBlockingQueue.take()` throw (flag is retained), so the same branch
  runs regardless of interleaving.

## Audit record (2026-12-31)

`Thread.sleep` sweep across all test sources found exactly 2 sites (both in
rwamp-feature-rerouting, above). No latch/awaitility waits; all other
test-transport interactions are synchronous queue offers/polls.
