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

## Gate contract

- The JaCoCo agent attaches ONLY with `-PenableCoverage=true` — normal builds
  pay zero instrumentation cost.
- The gate command always carries `--rerun-tasks`: a cache-restored test task
  does not re-run the JaCoCo agent, so no exec file would be written and the gate
  would (correctly) hard-fail.
- `jacocoCoverageGate` (buildSrc `JacocoCoverageGateTask`): per-module LINE
  floor (last LINE counter across all classes incl. inner classes — standard
  JaCoCo counter) + 80 % aggregate floor. Missing or empty exec data
  HARD-FAILS (tests ran without the agent = broken wiring, not a coverage
  result). 0/0-line modules are skipped with a log line.
- Out of scope: `rwamp-demos` (usage examples, no tests — the module is
  excluded from the agent, the gate, and publishing).
- CI: the `coverage-gate` job runs `./gradlew clean test --rerun-tasks
  -PenableCoverage=true jacocoCoverageGate jacocoAggregateReport` (label policy finalized in the CI
  re-shape phase).

## Floor history

| Date | Change | Reason |
|------|--------|--------|
| 2026-12-31 | Baseline: all 11 modules ≥ 80 % (aggregate 91.58 %); no ratcheted floors; aggregate floor 80 % | First real gate (unify_0_2_0 Phase 3); retires the legacy hardcoded 50 % per-module / 80 % aggregate buildSrc verification |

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
