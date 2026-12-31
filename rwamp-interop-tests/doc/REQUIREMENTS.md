# rwamp-interop-tests — Requirements

Append-only, commit-based history. Current state lives in README.md and
doc/ARCHITECTURE.md.

---

## Commit: unify_0_2_0 Phase 5 — module created (2026-12-31)

### Changes
- Module created: opt-in WAMP v2 interop tests — in-process cell
  (`@Tag("interop-inprocess")`, 8 tests: lego-flow role instances against
  the RWAMP extended router, two realms — baseline session establishment
  / RPC / pub/sub, the cross-realm `reroute` distributed call path, realm
  isolation, `wamp.session.count`, `wamp.statistics.get`, `wamp.session.kill`
  with GOODBYE + untrack + `wamp.session.on_leave`) and the two-instance
  crossbar cell (`@Tag("interop-wamp")`, 6 tests: per-instance session
  establishment, pub/sub, RPC, and cross-instance isolation of the
  registration and event spaces).
- Scope (owner directive, D-6): multiple WAMP instances with different
  roles — distributed execution. In-process: multi-realm topology with
  role-typed client instances; Docker: two separate crossbar processes
  with distinct realms.
- Local run 2026-12-31 (JDK 25, Gradle 9.6.1, Docker): in-process 8/0/0;
  crossbar 6/0/0 (two crossbar instances, per-realm configs).
- The crossbar topology took three iterations to verify live: (1) the
  image ships no default crossbar.yml and a bare `crossbar start` has no
  transports; (2) `crossbar start` reads `config.json`, not `crossbar.yml`
  — the bundled default `config.json` (realm "realm1") shadowed the mounted
  per-realm configs, so BOTH instances booted realm1; (3) the top-level
  realms/transports YAML shape boots a node with no workers on this image
  ("No workers configured") — the version-2 node config (controller +
  workers) is the schema the image's own `config.json` uses. Final form:
  per-realm `config/crossbar-{1,2}.json` mounted onto
  `/node/.crossbar/config.json`.
- Reference-implementation findings pinned: the pinned crossbar
  (crossbario/crossbar:latest = 21.1.1) sends `wamp.error.no_such_procedure`
  (underscore form) for unknown procedures — the isolation test asserts the
  ERROR-not-RESULT contract against that live value.
- Wiring: `settings.gradle.kts` include + root pom `<module>`; root
  `nonLibraryModules` + `coverageOutOfScope` (the gate must not hard-fail
  on the module's disabled test tasks); Gradle `compileTestJava`/`test`
  disabled unless `-PskipInteropTests=false` (pom surefire `skipTests`
  defaults to true — mirror). No Jar task, Maven install/deploy skipped.
- Local helpers: `InMemoryTransport` (copy + `poll` for pump shutdown),
  `WampWebSocketClient` (adapted copy of lego-flow's interop client),
  `WampEndpoint` harness (per-session pump + dispatch vthreads).
- Docs: README (build policy, services, quick start), AGENTS.md,
  doc/ARCHITECTURE.md, root doc/ci-groups.md + doc/COMPATIBILITY.md
  (doc sync rule), root README module row.
