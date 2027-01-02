# rwamp-interop-tests

![Java 25](https://img.shields.io/badge/Java-25-blue?logo=openjdk)
![Version 0.3.0-SNAPSHOT](https://img.shields.io/badge/version-0.3.0-SNAPSHOT-orange)
![License MIT](https://img.shields.io/badge/license-MIT-green)

WAMP v2 interoperability tests for the RWAMP extension. No `Tests` badge:
this module is opt-in (see Build policy) and its count is not part of the
normal-build suite.

## What it verifies

Two cells, multiple WAMP instances with different roles (see
[doc/COMPATIBILITY.md](../doc/COMPATIBILITY.md) for the full matrix):

| Cell | Group tag | Topology | What it proves |
|------|-----------|----------|----------------|
| In-process | `interop-inprocess` | lego-flow role instances (Caller/Callee/Publisher/Subscriber) against the RWAMP extended router, two realms | Plain WAMP v2 traffic works unchanged on the extended router (baseline); the RWAMP meta-procedure surface (`wamp.session.kill`, `wamp.statistics.get`) answers over the same CALL/RESULT wire contract; the RWAMP cross-realm `reroute` option drives a real distributed call path across realm boundaries; realm isolation holds for calls without the option |
| Crossbar | `interop-wamp` | **two separate crossbar processes**, each hosting a distinct realm (`realm1` :8081, `realm2` :8082), per-instance role pairs | WAMP v2 baseline against a real reference router; per-instance pub/sub + RPC round trips; the instances are independent routers (a registration on instance 1 is not callable from instance 2; events do not cross instances) — the distributed topology is real, not shared state |

## Build policy

`rwamp-interop-tests` is **not part of the normal build**. A plain
`./gradlew test` / `mvn test` never compiles or runs it (Gradle:
`compileTestJava` + `test` disabled; Maven: surefire `skipTests` — default
`skipInteropTests=true`). It runs only with explicit opt-in:

```bash
# Gradle
./gradlew :rwamp-interop-tests:test -PskipInteropTests=false
./gradlew :rwamp-interop-tests:test -PskipInteropTests=false -Pinterop.group=interop-inprocess
./gradlew :rwamp-interop-tests:test -PskipInteropTests=false -Pinterop.group=interop-wamp

# Maven
mvn verify -pl rwamp-interop-tests -am -DskipInteropTests=false
mvn verify -pl rwamp-interop-tests -am -DskipInteropTests=false -Dinterop.group=interop-inprocess
```

The Gradle dependency list in `build.gradle.kts` is a **mirror of
`pom.xml`** — adding a dependency requires updating **both** files.
On CI the cell runs in the dedicated interop job only (label-gated —
see [doc/ci-groups.md](../doc/ci-groups.md)).

## Services

The `interop-wamp` group needs Docker with the **two-instance** crossbar
topology:

```bash
cd rwamp-interop-tests
docker compose -f docker-compose.wamp.yml up -d    # wamp-router-1 :8081, wamp-router-2 :8082
docker compose -f docker-compose.wamp.yml ps       # wait for healthy
docker compose -f docker-compose.wamp.yml down
```

Each instance mounts its own realm config onto
`/node/.crossbar/config.json` (the image's `crossbar start` reads
`config.json`, not `crossbar.yml` — see the compose file comment). The
in-process cell needs no services.

## Custom configuration

Reference addresses are system properties (Maven) / `-P` properties
(Gradle), both reactors:

| Property | Default | Meaning |
|----------|---------|---------|
| `interop.wamp.host` | `localhost` | crossbar host |
| `interop.wamp.port` | `8081` | instance 1 (realm1) |
| `interop.wamp2.port` | `8082` | instance 2 (realm2) |

## Documentation

- [Architecture](doc/ARCHITECTURE.md) — the endpoint harness, the client helper, the two cells
- [CI groups](../doc/ci-groups.md) — group strategy, services, CI jobs
- [Interop Compatibility](../doc/COMPATIBILITY.md) — protocol × reference × roles × groups matrix, documented limitations
- [Requirements](doc/REQUIREMENTS.md) — append-only history
