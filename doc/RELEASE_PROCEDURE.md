# RWAMP — Release Procedure

This document describes the step-by-step process for releasing a new version
of RWAMP to GitHub Packages and creating a GitHub Release.

---

## Pre-Release Checklist

### 0. Verify Tree Is Clean
- [ ] `git status --short` shows no uncommitted or untracked content
- [ ] No tracked junk — the scan must return nothing:
  ```bash
  git ls-files | grep -E '\.DS_Store|Thumbs\.db|\.log$|\.class$|/target/|node_modules|\.sw[px]$|\.agent-work/|\.hermes/|\.agentbridge/'
  ```
  If anything is found: remove it in a dedicated commit (`git rm -r <path>`) that lands BEFORE the release commit, and add the pattern to `.gitignore`. Agent workspace content and OS metadata (`.DS_Store`) must never be tracked.


### 1. Verify Code State
- [ ] Gradle tests pass: `./gradlew clean test --rerun-tasks`
- [ ] Maven build succeeds: `mvn clean install -DskipTests`
- [ ] Root `pom.xml` version reflects the target release version
- [ ] `gradle.properties` version property matches the target release version
- [ ] Child module `pom.xml` files inherit the version from the parent

### 2. Prepare Version
- [ ] Update root `pom.xml` `<version>` to the release version
- [ ] Update `gradle.properties` to the same version
- [ ] Verify all child `pom.xml` files use `${project.version}`
- [ ] Update `README.md` version badge to match
- [ ] Update `README.md` test counts if changed

### 3. Verify Release Workflow
- [ ] `.github/workflows/release.yml` has `permissions: contents: write` and `packages: write`
- [ ] Workflow uses the `PACKAGE_PAT` secret for publishing
- [ ] The `lego-flow-wamp` dependency resolves (GitHub Packages or local Maven — see AGENTS.md)

### 4. Pre-Release Build
```bash
./gradlew clean build --parallel --no-daemon

# Verify publish works locally
./gradlew publishToMavenLocal --parallel --no-daemon
```

---

## Release Steps

### Step 1: Tag and Push
```bash
git tag -a v0.2.0 -m "Release v0.2.0"
git push origin v0.2.0
```

### Step 2: Monitor GitHub Actions
- Watch the "Build & Publish" workflow at `https://github.com/000ssg/RWAMP/actions`
- Verify: Checkout → JDK 25 → Build & test → Publish → Create Release

### Step 3: Verify Published Artifacts
```bash
mvn dependency:get -Dartifact=ssg:rwamp-feature-session:0.2.0 \
  -DremoteRepositories=https://maven.pkg.github.com/000ssg/RWAMP
```

### Step 4: Bump to Next Development Version
```bash
# Update pom.xml: 0.2.0 → 0.3.0-SNAPSHOT
# Update gradle.properties: 0.2.0 → 0.3.0-SNAPSHOT
# Update README.md badge
git add pom.xml gradle.properties README.md
git commit -m "Bump version to 0.3.0-SNAPSHOT post-release"
git push origin master
```

---

## Hotfix Releases

Hotfixes are cut from the `release-v0.2.0-fix` branch and published via
`.github/workflows/publish-hotfix.yml` (manually triggered: Actions →
Publish Hotfix → Run workflow — the workflow builds, tests, publishes,
and creates + pushes the tag, e.g. `v0.2.1`). The hotfix branch is
created from the release tag, not from `master`.

## Known Issues & Findings

### Published Artifact Names Must Be Unique on GitHub Packages
The 11 library modules publish under groupId `ssg` with artifact names
`rwamp-*` (13 modules total; `rwamp-demos` and `rwamp-interop-tests` are
test-only and never published) — the prefix must stay unique against the
other `000ssg` packages.

### lego-flow-wamp Is a Published Dependency, Not a Sibling
RWAMP releases depend on `ssg:lego-flow-wamp:0.2.0-SNAPSHOT` being resolvable
from GitHub Packages (or `mavenLocal()` during local development). A release
cut while lego-flow's snapshot is unavailable will fail dependency resolution
in downstream consumers — coordinate with lego-flow releases.
