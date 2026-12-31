# CI Parallel Test Groups

## Build policy

`rwamp-interop-tests` is **NOT part of the normal build**. A plain
`./gradlew test` / `mvn test` never compiles or runs it. It is opt-in only:

```bash
./gradlew :rwamp-interop-tests:test -PskipInteropTests=false [flags]   # Gradle
mvn verify -pl rwamp-interop-tests -am -DskipInteropTests=false [flags] # Maven
```

On CI, interop tests run **only in the dedicated `interoperability-tests`
job** (`.github/workflows/ci.yml`), enabled by the `run-interop` PR label.
Locally either cell can be run any time its services are available (the
in-process cell needs none).

## Groups

Each group is a JUnit `@Tag`. Gradle maps `-Pinterop.group=<group>` onto a
JUnit tag filter; Maven maps `-Dinterop.group=<group>` onto the surefire
`<groups>` filter.

| Group | CI job | Reference services | Tests |
|-------|--------|--------------------|-------|
| `interop-inprocess` | `interoperability-tests` (active) | none (in-process) | lego-flow role instances against the RWAMP extended router — two realms, incl. the cross-realm `reroute` distributed path |
| `interop-wamp` | `interoperability-tests` (active) | two crossbar instances (`docker-compose.wamp.yml`: `wamp-router-1` :8081 realm1, `wamp-router-2` :8082 realm2) | per-instance session establishment / pub/sub / RPC + cross-instance isolation |

## Execution commands

```bash
# All interop tests (both groups) — needs Docker for interop-wamp
./gradlew :rwamp-interop-tests:test -PskipInteropTests=false

# A single group
./gradlew :rwamp-interop-tests:test -PskipInteropTests=false -Pinterop.group=interop-inprocess
./gradlew :rwamp-interop-tests:test -PskipInteropTests=false -Pinterop.group=interop-wamp
```

## Service isolation

Isolation is at the **compose-file level**: `interop-tests`' `interop-wamp`
group has a dedicated file containing exactly its two services, so `up -d`
can never start anything else, and two groups on the same host never share
containers. Both instances bind container port 8080 and publish to distinct
host ports (8081 / 8082) — 8080 is nginx's on a shared CI host.

| Group | Compose file | Containers |
|-------|--------------|------------|
| `interop-wamp` | `rwamp-interop-tests/docker-compose.wamp.yml` | `wamp-router-1` (8081), `wamp-router-2` (8082) |
| `interop-inprocess` | (none) | — |

Each crossbar instance mounts its own per-realm config onto
`/node/.crossbar/config.json` — see the compose file comment for why the
stock image's bundled `config.json` must be shadowed (a bare `crossbar
start` otherwise serves the bundled realm1 on BOTH instances).

## Tag conventions

- **Group tags are exact** — `-Pinterop.group=<g>` maps to JUnit
  `includeTags("<g>")`. A typo'd or empty group runs zero tests; verify a
  group run produced result XMLs (Gradle 9's `failOnNoDiscoveredTests`
  does not guard against this).
- The Maven side keeps the `failIfNoTests` property guard
  (`interop.failIfNoTests`, default `false` — the in-process group always
  has tests, so the guard is there for a future group split, not for the
  current two).
- **Local-only** classes with no CI group deliberately carry no group tag
  and run only in unfiltered local full-suite runs — the current module
  has none (both classes are CI groups).

## Reference compatibility

Which protocol is verified against which pinned reference, in which roles,
in which group — and the documented limitations (RWAMP-only meta
procedures are not crossbar-interopable; WAMP v2 has no inter-router
fabric) — is [COMPATIBILITY.md](COMPATIBILITY.md). **Keep the two in
sync: any change to a group, reference, role, or test class updates both
documents in the same commit.**
