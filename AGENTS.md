# RWAMP Development Guide

This document describes the development practices, patterns, and conventions used in the RWAMP project.

## Project Overview

**RWAMP** is a WAMP v2 extension project built on top of **lego-flow's WAMP implementation**.
It re-uses lego-flow's core WAMP components (messages, session, broker, dealer, router,
serialization, auth, WebSocket transport) and adds production-grade features found in
xLib's WAMP implementation (session kill, testaments, virtual sessions, reflection API,
call timeout, statistics, REST bridge, etc.).

### Key Architectural Principle

**lego-flow's WAMP is the foundation.** RWAMP depends on `ssg:lego-flow-wamp` and extends
it. No WAMP-specific structures should be re-created — they are re-used from lego-flow.
xLib serves only as a reference for feature design.

### Dependency Management

RWAMP depends on lego-flow's WAMP module via **GitHub Packages** or **local Maven**:

```
ssg:lego-flow-wamp:0.2.0-SNAPSHOT
```

RWAMP version is **0.2.0-SNAPSHOT** (lego-flow stays at 0.2.0-SNAPSHOT).

For local development, install lego-flow to Maven local:
```bash
cd /path/to/lego-flow && mvn install -DskipTests
```

### Pre-Approved Build Commands

**Gradle (primary):**
```bash
./gradlew compileJava
./gradlew test
./gradlew test -PenableCoverage=true jacocoCoverageGate jacocoAggregateReport --no-daemon
```

(Test tasks are never restored from the build cache — `outputs.cacheIf { false }` —
so the coverage run above always runs the suite live with the agent; no
`clean`/`--rerun-tasks` needed.)

**Maven (secondary):**
```bash
mvn compile -DskipTests
mvn test
```

### Structural Rules

1. **All packages under `ssg.rwamp`** — no conflict with lego-flow's `ssg.legoflow.wamp`
2. **Decorator/wrapper patterns** — extend lego-flow components without subclassing
3. **Each feature in its own module** — clean separation, independent compilation
4. **lego-flow WAMP is a dependency, not a sibling module** — always reference as `ssg:lego-flow-wamp`
5. **Published artifact names must be unique** on GitHub Packages
6. **Follow lego-flow's design patterns**: sealed interfaces, records, virtual threads, AssertJ assertions
7. **InMemoryTransport is local** — lego-flow's InMemoryTransport is in test sources and not
   available as a transitive dependency; create a local copy in each module's test sources
8. **WampMessage.Error is a 4-arg record**: `(requestType, requestId, details, error)` — no args field

---

## Development Practices

### 1. Requirements Documentation

**Primary Rule:** All requirements, design decisions, and their evolution MUST be tracked in
the requirements documents (append-only, commit-based).

**Ownership rule:**
- A change to a module MUST update THAT module's `doc/REQUIREMENTS.md`. A commit touching
  several modules adds an entry to EACH affected module's `doc/REQUIREMENTS.md`, scoped to
  that module's own changes. (All 13 RWAMP modules are leaves — there are no aggregators.)
- The top `doc/REQUIREMENTS.md` entry for a commit keeps only the summary plus REFERENCES to
  the module entries (module path + one line each) — and carries detailed information only
  when the change is GLOBAL (build system, CI pipeline, cross-module behavior, new modules).
- Entry format: `## Commit: <summary> (<date>)` with a `### Changes` bullet list (newer
  entries; older entries keep their original structure).

**Current-state docs hold no history.** README / AGENTS / doc/ARCHITECTURE / doc/COMPLIANCE
describe the CURRENT state only — no dates, no "as of", no branch references, no "moved from
X", no run-by-run narrative. History lives in git history and in the REQUIREMENTS.md docs.

### 2. Architecture Documentation

**ARCHITECTURE.md** (`doc/ARCHITECTURE.md`) documents the **current** set of architectural decisions.

- **Mandatory update** on every commit with architectural changes
- Unlike REQUIREMENTS.md (append-only, historical), ARCHITECTURE.md is **edited in place** to reflect the latest state
- Sections: module purpose, key abstractions, design patterns, data flow, extension points, thread safety model

### 3. Compliance Documentation

**COMPLIANCE.md** documents WAMP specification compliance. The root `doc/COMPLIANCE.md` pins
the WAMP v2 specification (version + canonical URL) and holds the project-level compliance
summary; per-module `doc/COMPLIANCE.md` files exist where a module implements spec sections
directly.

- Lists WAMP spec sections implemented
- Notes known deviations

### 4. Git Commit Practices

#### Commit Message Format:
```
<Title: Brief summary (max 72 chars)>

<Detailed description of changes>

- Bullet points for key changes
- Implementation highlights
- Test additions

Co-Authored-By: AI assistant
```

#### Commit Workflow:
1. Stage changes: `git add <files>`
2. Commit with detailed message using heredoc for proper formatting
3. Always include `Co-Authored-By: AI assistant`
4. **Update doc/REQUIREMENTS.md** with commit documentation
5. **Update doc/ARCHITECTURE.md** if architectural changes were made
6. **Update README.md**: reflect any API changes, new features, updated module structure, version badges, test counts
7. **NEVER run `git push` automatically.** Inform the user and wait for explicit instruction.

> **MANDATORY DOCUMENTATION RULE**: Steps 4–6 are required on every commit with code changes.
> Documentation-first development: requirements are documented before implementation.

---

## Documentation & Graphics Guidelines

### Mermaid Graphics (REQUIRED)
Always use Mermaid diagrams instead of ASCII graphics. ASCII diagrams are deprecated and should be replaced with Mermaid equivalents in all documentation files (README.md, doc/*.md, AGENTS.md).

Use Mermaid `graph TD` or `graph LR` for architecture diagrams. Use Mermaid sequence diagrams for protocol flows. Mermaid is supported natively by GitHub, GitLab, VS Code, and all major markdown renderers.

### Documentation Update Checklist
Before committing changes that affect code structure:
1. Update README.md: module descriptions, build instructions, `Tests` badge if the count changed
2. Update doc/ARCHITECTURE.md: source structure + design notes if files changed
3. Update doc/REQUIREMENTS.md: commit entry (see the ownership rule above)
4. Update per-module docs: README, ARCHITECTURE, REQUIREMENTS, COMPLIANCE where the spec applies

### Standard Module Structure
Every leaf module MUST have all files. New modules without these are **non-compliant**.
The complete rule set (tiers, ownership, formatting, new-module checklist, verification
discipline) is [doc/DOCUMENTATION_PRINCIPLES.md](doc/DOCUMENTATION_PRINCIPLES.md).
```
<module>/
  README.md                 — overview, usage, API table; dependency badges (Tests shield = home of the test count)
  AGENTS.md                 — module conventions: purpose, key types table, module invariants (references root AGENTS.md)
  CLAUDE.md                 — symlink: CLAUDE.md -> AGENTS.md
  pom.xml                   — Maven POM
  build.gradle.kts          — Gradle build
  doc/
    ARCHITECTURE.md         — module purpose, source structure, key abstractions, design notes
    COMPLIANCE.md           — WAMP spec compliance (where the module implements spec sections)
    REQUIREMENTS.md         — append-only, commit-based history
```

#### Documentation Scoping (what each doc may hold)

- **AGENTS.md / CLAUDE.md** — strategic + important tactical only: module purpose, key
  interfaces, package breakdown, module-specific conventions/invariants, test *patterns*,
  1–2 line tactical implications of recent fixes (with a pointer to ARCHITECTURE.md).
  **Never**: test counts (total or per-suite), CI run IDs / per-run narratives, dates,
  "as of", branch references, iteration stories.
- **README.md** — current overall info that MAY depend on commit: overview, features,
  quick-start, badges. The `Tests` shield is the home of the test count.
- **doc/ARCHITECTURE.md** — design decisions + distilled rationale (mechanism + invariant).
  No run-by-run narrative, no dates.
- **doc/REQUIREMENTS.md** — append-only history: per-commit entries, the "why" record.

#### Documentation Format Rules

- **README.md**: shields (Java, Version, Tests, License); Mermaid or text — no ASCII art
- **doc/ARCHITECTURE.md**: Mermaid diagrams (graph TD, LR, sequenceDiagram) — no ASCII art
- **doc/COMPLIANCE.md**: spec sections → status → test ref
- **doc/REQUIREMENTS.md**: commit-based entries (append-only, historical)
- **AGENTS.md**: references root AGENTS.md; carries no volatile per-commit info

---

## Test Strategy

- **Feature tests** — one test class per feature, using local `InMemoryTransport`
- **Integration tests** — end-to-end flows using WebSocket transport from lego-flow
- **No duplicate tests for re-used components** — lego-flow tests cover the core
- **AssertJ assertions** — follow lego-flow's testing style
- **InMemoryTransport** — create a local copy in each module's test sources (lego-flow's
  is in test scope and unavailable as a transitive dependency)
- **Separate transport pairs** — when testing router interactions, use separate InMemoryTransport
  pairs for different sessions to avoid message cross-contamination
- **JaCoCo coverage** — see Coverage Policy (opt-in real gate, 80 % floors)

---

## Module Structure

Each RWAMP feature module:
- Has its own `pom.xml` and is configured via root `build.gradle.kts`
- Depends on `ssg:lego-flow-wamp`
- Uses `ssg.rwamp.<category>.<name>` package
- Has dedicated tests with local `InMemoryTransport`
- Has the full standard module structure (see Standard Module Structure above)

See [doc/plan/PLAN.md](doc/plan/PLAN.md) for the complete module dependency graph.

---

## Build System Consistency

**CRITICAL**: Two independent build systems (Maven and Gradle) must stay in sync.

### Key Points
1. **Maven root POM declares all 13 modules** in `<modules>`; inter-module deps are
   version-less `ssg` declarations with versions centralized in the root
   `dependencyManagement` block (a version-less dep with no entry fails the whole reactor).
2. **Gradle uses settings.gradle.kts** — all 13 modules are explicitly included;
   inter-module deps are `project(...)` references configured in the root `build.gradle.kts`
   subprojects block.
3. **Dependency groupId is `ssg`** — RWAMP inter-module deps are `ssg:rwamp-*`;
   the upstream WAMP module is the EXTERNAL `ssg:lego-flow-wamp` (GitHub Packages or local Maven).
4. **Every module present in one reactor MUST be present in the other.**
5. Coverage tooling currently lives in `buildSrc` (JaCoCo tasks, see Test Strategy).
6. **`rwamp-interop-tests` is NOT part of the normal build** — a plain
   `./gradlew test` / `mvn test` never compiles or runs it (Gradle:
   `compileTestJava`/`test` disabled unless `-PskipInteropTests=false`;
   Maven: surefire `skipTests` defaults to `true`). It is test-only:
   excluded from publishing (`nonLibraryModules`) and the coverage gate
   (`coverageOutOfScope`). Its Gradle dependency list mirrors
   `rwamp-interop-tests/pom.xml` — update BOTH when adding a dependency.
   Group strategy, services, and the CI job: [doc/ci-groups.md](doc/ci-groups.md);
   the protocol×reference×roles matrix: [doc/COMPATIBILITY.md](doc/COMPATIBILITY.md).

### Pre-Approved Build Commands
```bash
mvn clean install -DskipTests
./gradlew test
```

### Verification Checklist
- [ ] `mvn compile -DskipTests` succeeds
- [ ] `./gradlew compileJava` succeeds
- [ ] No module references a non-`ssg` groupId for inter-module deps
- [ ] All modules with tests declare JUnit + AssertJ test dependencies
- [ ] Both reactors list the same 13-module set

---

## New Module Template

When adding a new feature module (e.g., `rwamp-feature-<name>`):

1. Create directory: `rwamp-feature-<name>/src/main/java/ssg/rwamp/feature/<name>/`
2. Create directory: `rwamp-feature-<name>/src/test/java/ssg/rwamp/feature/<name>/`
3. Create directory: `rwamp-feature-<name>/doc/`
4. Add `pom.xml` (following `rwamp-feature-session/pom.xml` pattern) — version-less `ssg` inter-module deps
5. Add to `settings.gradle.kts` include list AND the root Maven `<modules>` — both reactors must list the module
6. Copy `InMemoryTransport.java` from an existing module's test sources
7. Create `README.md` with badges (Java/Version/Tests/License), usage, API table, cross-refs
8. Create `AGENTS.md` (purpose, key types table, invariants) + `CLAUDE.md` symlink + `doc/ARCHITECTURE.md` + `doc/REQUIREMENTS.md` (seeded); `doc/COMPLIANCE.md` where the WAMP spec applies
9. Implement feature classes and tests
10. Verify: `mvn clean test` AND `./gradlew clean test` (both reactors — `clean`
    gives the fresh state; Test tasks never restore from the build cache, so the
    suite runs live without `--rerun-tasks`)

---

## Dependency on lego-flow

### Maven (pom.xml)

Root POM declares `lego-flow.version` property and `dependencyManagement`.
Each module POM depends on `ssg:lego-flow-wamp` without version (inherited from parent).
GitHub Packages repo in root POM for dependency resolution.

```xml
<properties>
    <lego-flow.version>0.2.0-SNAPSHOT</lego-flow.version>
</properties>

<dependencyManagement>
    <dependencies>
        <dependency>
            <groupId>ssg</groupId>
            <artifactId>lego-flow-wamp</artifactId>
            <version>${lego-flow.version}</version>
        </dependency>
    </dependencies>
</dependencyManagement>

<repositories>
    <repository>
        <id>github-lego-flow</id>
        <url>https://maven.pkg.github.com/000ssg/lego-flow</url>
    </repository>
    <repository>
        <id>central</id>
        <url>https://repo1.maven.org/maven2/</url>
    </repository>
</repositories>
```

### Gradle (build.gradle.kts)

Root `build.gradle.kts` with subprojects configuration. **Critical:** use
`content { includeGroup("ssg") }` on the GitHub Packages repo to prevent
resolution failures for non-lego artifacts (Gradle tries all repos for every artifact).

```kotlin
subprojects {
    repositories {
        mavenLocal()
        mavenCentral()
        maven {
            name = "lego-flow-Packages"
            url = uri("https://maven.pkg.github.com/000ssg/lego-flow")
            content {
                includeGroup("ssg")
            }
            credentials {
                username = project.findProperty("gpr.user") as String?
                        ?: System.getenv("GITHUB_ACTOR")
                password = project.findProperty("gpr.key") as String?
                        ?: System.getenv("GITHUB_TOKEN")
            }
        }
    }

    dependencies {
        "implementation"("ssg:lego-flow-wamp:$legoFlowVersion")
    }
}
```

**Key:** `junitPlatformVersion = "1.11.4"` (not `5.11.4`) — junit-platform uses
separate versioning from junit-jupiter.

### Final Verification Protocol (MUST run before reporting "verified")

**Before any commit with code changes, run BOTH build systems:**

1. **Maven:** `mvn clean test`
2. **Gradle:** `./gradlew clean test`

(`clean` gives the fresh state; Test tasks never restore from the build cache,
so the suite runs live without `--rerun-tasks`.)

**NEVER report "verified" without explicitly running BOTH clean test commands.**
Both reactors must list the same module set and run the same test set.

---

## Branch Strategy

| Branch | Purpose |
|--------|---------|
| `master` | Clean main branch |
| feature branches | Development happens on branches (e.g. `unify_0_2_0`) and lands in `master` via owner-authorized merge |

---

## CI Behavior

- **Build once, test per platform**: the `build` job (ubuntu) is the ONLY
  Maven Central client for the run — ONE dependency download + ONE full
  compile per pipeline run, priming the shared OS-agnostic warm cache
  (`modules-2`, `build-cache-1`, wrapper). It also resolves the two
  configurations `classes`/`testClasses` do not touch: the JaCoCo agent
  jar (`primeJacocoAgent`) and every module's test runtime classpath
  (`resolveTestRuntime`). The per-platform test jobs are TEST ONLY —
  compile outputs restore FROM-CACHE from the build job, and Test tasks
  never enter the build cache (`outputs.cacheIf { false }` in
  `build.gradle.kts`), so every job runs the suite live (no
  `clean`/`--rerun-tasks`)
- **ubuntu is the always-on platform**; the `run-macos` label on a PR
  enables the macOS test run (disabled by default)
- The `run-windows` label on a PR enables the Windows test run (disabled by
  default)
- The coverage gate is a REAL gate (per-module LINE floors + aggregate
  floor, root `build.gradle.kts` `jacocoCoverageGate`; ledger:
  [doc/plans/coverage/WIP_COVERAGE.md](doc/plans/coverage/WIP_COVERAGE.md))
  and is **disabled by default on PRs** — it runs automatically on push to
  `master`/`productize`, or on PR with the `run-coverage` label. It runs
  the suite with the JaCoCo agent attached (`-PenableCoverage=true`) and
  hard-fails when exec data is missing
- Checkout line endings are pinned LF by `.gitattributes` — a CRLF checkout
  changes the warm-cache key (hashFiles) AND every build-cache input hash,
  defeating the whole warm cache on Windows
- `rwamp-interop-tests` runs ONLY in the dedicated `interoperability-tests`
  job, enabled by the `run-interop` PR label — a normal CI build never
  compiles or runs it (groups, services, and the tag conventions:
  [doc/ci-groups.md](doc/ci-groups.md); the reference matrix:
  [doc/COMPATIBILITY.md](doc/COMPATIBILITY.md))
- Node.js 24 is forced via `FORCE_JAVASCRIPT_ACTIONS_TO_NODE24: true`
- The external `ssg:lego-flow-wamp` (0.2.0-SNAPSHOT) is not resolvable from
  GitHub Packages — every test-running job installs it to the local Maven
  from the lego-flow source repository first

---

## Versioning

| Project | Version |
|---------|---------|
| lego-flow | 0.2.0-SNAPSHOT (upstream, not changed by RWAMP) |
| RWAMP | 0.2.0-SNAPSHOT |

