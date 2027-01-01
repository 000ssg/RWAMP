# rwamp-interop-tests — Module Notes

> **Project-wide conventions**: See [root AGENTS.md](../AGENTS.md) for
> requirements documentation, architecture practices, git commit rules,
> coding conventions, testing discipline, and the verification protocol.
>
> This file covers module-specific details not covered in the root guide.

## Module Purpose

Opt-in WAMP v2 interoperability tests — two cells: in-process (lego-flow
role instances against the RWAMP extended router, multi-realm incl. the
cross-realm reroute path) and two crossbar instances (per-instance role
round trips + cross-instance isolation). The policy home is
[README.md](README.md) (Build policy); the matrix home is
[doc/COMPATIBILITY.md](../doc/COMPATIBILITY.md).

## Key Types

| Type | Role |
|------|------|
| `InProcessWampInteropTest` | `@Tag("interop-inprocess")` — 8 tests, no services needed |
| `CrossbarWampInteropTest` | `@Tag("interop-wamp")` — 6 tests, needs the two-instance compose topology |
| `WampEndpoint` | in-process harness — one client endpoint: realm session + pump/dispatch vthreads, mirrors the production per-session dispatch loop |
| `WampWebSocketClient` | local copy of lego-flow's interop WAMP client (single-handler-slot dispatch, 30 s budgets, attach-before-send) |
| `InMemoryTransport` | local copy + `poll(timeout, unit)` for pump-loop shutdown |
| `docker-compose.wamp.yml` + `config/crossbar-{1,2}.json` | the two crossbar instances (per-realm configs mounted onto `/node/.crossbar/config.json`) |

## Module Invariants

- **Not part of the normal build** — `compileTestJava`/`test` disabled
  unless `-PskipInteropTests=false` (Gradle); surefire `skipTests` defaults
  to true (Maven). A plain `./gradlew test` / `mvn test` must never
  compile or run this module.
- **Dependency mirror rule** — the Gradle `testImplementation` list in
  `build.gradle.kts` must stay in sync with `pom.xml`; adding a dependency
  requires updating BOTH files.
- **Out of scope for the coverage gate and publishing** — test-only module
  (root `nonLibraryModules` + `coverageOutOfScope`; Maven install/deploy
  skipped, no Jar task).
- **Helpers are local copies** — `InMemoryTransport` and
  `WampWebSocketClient` live in this module's test sources (the RWAMP
  InMemoryTransport invariant), not shared from other modules.
- **Budgets ride the 30 s load-tolerance scale** (positive-path latches);
  class `@Timeout` backstops outlast the worst-case sum of latch budgets
  inside a test (D-38 discipline). The 5 s quiet window in the isolation
  test is a fail-fast negative budget.
- **Attach listeners before sending the request** whose ack they must
  catch (the single-handler-slot stale-handler race).
- **The crossbar reference is pinned by the compose file** — config schema
  verified against the live image; the image's bundled `config.json`
  shadows `crossbar.yml` (see the compose comment). Do not "simplify" the
  config to the top-level realms/transports shape — that node boots with
  no workers on this image.
