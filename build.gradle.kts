import org.gradle.api.plugins.JavaPluginExtension
import org.gradle.api.tasks.testing.Test
import org.gradle.api.publish.PublishingExtension
import org.gradle.api.publish.maven.MavenPublication

group = "ssg"
version = findProperty("rwampVersion")?.toString() ?: "0.3.0-SNAPSHOT"

val javaRelease = "25"
val junitVersion = "5.11.4"
val junitPlatformVersion = "1.11.4"
val assertjVersion = "3.27.3"
val slf4jVersion = "2.0.16"
val legoFlowVersion = "0.3.0-SNAPSHOT"
val jacocoAgentVersion = "0.8.14"

// Modules excluded from JaCoCo coverage and Maven publishing (demos, interop tests)
val nonLibraryModules = setOf("rwamp-demos", "rwamp-interop-tests")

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

subprojects {
    apply(plugin = "java-library")

    group = "ssg"
    version = rootProject.version

    configure<JavaPluginExtension> {
        toolchain {
            languageVersion.set(JavaLanguageVersion.of(javaRelease.toInt()))
        }
    }

    tasks.withType<JavaCompile> {
        options.encoding = "UTF-8"
        options.release.set(javaRelease.toInt())
    }

    tasks.withType<Test> {
        useJUnitPlatform()
        maxParallelForks = 1
        dependsOn(tasks.named("jar"))
        jvmArgs("-XX:+UseG1GC")
        // CI build-once design (lego-flow D-33/D-34, hardened): a Test
        // task's results are never stored in OR restored from the build
        // cache — every job (per-platform, coverage gate, interop) runs
        // the suite live. lego-flow leaves Test tasks cacheable, so a
        // warm-cache run restores most results FROM-CACHE instead of
        // running them (its own 2026-12-04 CI note: "a normal
        // cache-warm run restores most test results FROM-CACHE"); this
        // closes that gap by construction. Compile outputs still
        // restore FROM-CACHE from the build-once job. Local UP-TO-DATE
        // (no-clean) behavior is unchanged.
        outputs.cacheIf { false }
    }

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
        "implementation"("org.slf4j:slf4j-api:$slf4jVersion")
        "testImplementation"("org.slf4j:slf4j-simple:$slf4jVersion")
        "testImplementation"("org.junit.jupiter:junit-jupiter:$junitVersion")
        "testImplementation"("org.assertj:assertj-core:$assertjVersion")
        "testRuntimeOnly"("org.junit.platform:junit-platform-launcher:$junitPlatformVersion")
    }
}

// ── JaCoCo Agent Configuration ─────────────────────────────────────
// Gradle 9.x removed the built-in jacoco plugin.
// Adds -javaagent to test tasks ONLY with -PenableCoverage=true —
// normal builds pay zero instrumentation cost.

val enableCoverage = findProperty("enableCoverage")?.toString() == "true"

val jacocoAgent = configurations.create("jacocoAgent") {
    isTransitive = false
}
dependencies.add(jacocoAgent.name, "org.jacoco:org.jacoco.agent:$jacocoAgentVersion:runtime")

if (enableCoverage) {
    subprojects.filter { !nonLibraryModules.contains(it.name) }.forEach { subproject ->
        if (subproject.plugins.hasPlugin("java-library") || subproject.plugins.hasPlugin("java")) {
            subproject.tasks.withType<Test> {
                val agentJar = jacocoAgent.files.firstOrNull()
                if (agentJar != null) {
                    val destFile = subproject.layout.buildDirectory.get().asFile
                        .resolve("jacoco/test.exec")
                    jvmArgs("-javaagent:${agentJar.absolutePath}=includes=ssg.rwamp.**,output=file,destfile=${destFile}")
                }
            }
        }
    }
}

// ── JaCoCo Aggregate Report ──────────────────────────────────────
// Produces HTML + XML reports from all subprojects' .exec files.
// Run: ./gradlew test -PenableCoverage=true jacocoAggregateReport --no-daemon

tasks.register("jacocoAggregateReport", JacocoAggregateReportTask::class) {
    val execDirPaths = subprojects
        .filter { !nonLibraryModules.contains(it.name) && (it.plugins.hasPlugin("java-library") || it.plugins.hasPlugin("java")) }
        .map { it.layout.buildDirectory.get().asFile.resolve("jacoco").absolutePath }
    
    setExecDirPaths(execDirPaths.toList())
    outputDir = layout.buildDirectory.dir("jacoco/aggregate").get().asFile
    
    outputs.upToDateWhen { false }
    
    subprojects.filter { !nonLibraryModules.contains(it.name) }.forEach { subproject ->
        if (subproject.plugins.hasPlugin("java-library") || subproject.plugins.hasPlugin("java")) {
            dependsOn(subproject.tasks.named("test"))
        }
    }
}

// ── Coverage Gate ────────────────────────────────────────────────────
// Per-module LINE floors (80 % default, ratcheted baselines in
// coverageFloors) + aggregate floor. A REAL gate: missing exec data
// hard-fails; out-of-scope modules (demos) are excluded.
// Run: ./gradlew test -PenableCoverage=true jacocoCoverageGate
// (Test tasks are never restored from the build cache — outputs.cacheIf
// { false } above — so the agent always runs and the exec files are
// always written; no clean/--rerun-tasks needed)

val coverageFloors = mapOf<String, Double>(
    // raise-up ratchet (next lower 5 % step) — ledger:
    // doc/plans/coverage/WIP_COVERAGE.md
    "rwamp-rest" to 0.95   // raise-up 2027-01-01: 98.7 % after the response-branch + transport-plumbing tests
)
val coverageAggregateFloor = 0.80
// rwamp-interop-tests is out of scope: its test tasks are disabled unless
// -PskipInteropTests=false — an always-on gate would see no exec data
// (the missing-exec hard-fail exists for a reason) and hard-fail on every
// coverage run
val coverageOutOfScope = setOf("rwamp-demos", "rwamp-interop-tests")

tasks.register("jacocoCoverageGate", JacocoCoverageGateTask::class) {
    val inScope = subprojects
        .filter { !coverageOutOfScope.contains(it.name) }
        .filter { it.plugins.hasPlugin("java-library") || it.plugins.hasPlugin("java") }
    setModules(inScope.map { sp ->
        JacocoCoverageGateTask.ModuleEntry(
            sp.name,
            sp.layout.buildDirectory.get().asFile.resolve("jacoco/test.exec"),
            sp.layout.buildDirectory.get().asFile.resolve("classes/java/main"),
            coverageFloors[sp.name] ?: 0.80,
        )
    })
    setAggregateFloor(coverageAggregateFloor)
    inScope.forEach { sp ->
        dependsOn(sp.tasks.named("test"))
    }
}

// ── CI Warm-Cache Priming (lego-flow build-once pattern) ─────────────
// The CI build-once job compiles every module and downloads every
// artifact BEFORE the per-platform jobs run, so those jobs restore
// everything FROM-CACHE and pay zero Maven Central download cost (the
// 429-throttling surface). Two configurations are resolved here that
// `classes`/`testClasses` do not touch (lego-flow D-34: the first
// test-running job re-downloaded them and tripped the rate limit):
//   • the JaCoCo agent jar (wired into the test JVMs via -javaagent
//     at configuration time for coverage runs)
//   • every module's testRuntimeClasspath (testRuntimeOnly deps —
//     junit-platform-launcher, slf4j-simple — are not pulled by any
//     compile task; the interop module's runtime rides along for the
//     opt-in interop job)

tasks.register("primeJacocoAgent") {
    group = "build"
    description = "Resolve (download) the JaCoCo agent jar — CI warm-cache priming"
    val cfg = configurations.named("jacocoAgent")
    inputs.files(cfg)
    doLast {
        logger.lifecycle("primeJacocoAgent: ${cfg.get().files.size} artifact(s)")
    }
}

subprojects {
    tasks.register("resolveTestRuntime") {
        group = "build"
        description = "Resolve (download) this module's test runtime classpath — CI warm-cache priming"
        val cfg = configurations.named("testRuntimeClasspath")
        inputs.files(cfg)
        doLast {
            logger.lifecycle("resolveTestRuntime: ${project.path} -> ${cfg.get().files.size} artifact(s)")
        }
    }
}

tasks.register("resolveTestRuntime") {
    group = "build"
    description = "Resolve every module's test runtime classpath — CI warm-cache priming"
    dependsOn(subprojects.map { it.tasks.named("resolveTestRuntime") })
}

// ── Maven Publish ──
subprojects.filter { !nonLibraryModules.contains(it.name) }.forEach { subproject ->
    subproject.plugins.apply("maven-publish")
    
    subproject.configure<PublishingExtension> {
        publications.create("maven", MavenPublication::class.java) {
            from(subproject.components.getByName("java"))
            
            groupId = subproject.group.toString()
            artifactId = subproject.name
            version = subproject.version.toString()
            
            pom {
                name.set(subproject.name)
                description.set("RWAMP ${subproject.name} module")
                url.set("https://github.com/000ssg/RWAMP")
                
                licenses {
                    license {
                        name.set("MIT")
                        url.set("https://opensource.org/licenses/MIT")
                    }
                }
                developers {
                    developer {
                        id.set("000ssg")
                        name.set("Sergey Sidorov")
                    }
                }
                scm {
                    connection.set("scm:git:git@github.com:000ssg/RWAMP.git")
                    developerConnection.set("scm:git:git@github.com:000ssg/RWAMP.git")
                    url.set("https://github.com/000ssg/RWAMP")
                }
            }
        }
        
        repositories {
            maven {
                name = "GitHubPackages"
                url = uri("https://maven.pkg.github.com/000ssg/RWAMP")
                credentials {
                    username = project.findProperty("gpr.user") as String?
                            ?: System.getenv("GITHUB_ACTOR") ?: "000ssg"
                    // A missing/empty repository secret expands to an EMPTY
                    // string, and `?:` treats "" as present — so a stale or
                    // absent PACKAGE_PAT would silently kill the GITHUB_TOKEN
                    // fallback (the v0.3.0-SNAPSHOT release 401ed this way). Skip
                    // blank values; GITHUB_TOKEN publishes with the
                    // workflow's `permissions: packages: write`.
                    password = listOfNotNull(
                        project.findProperty("gpr.key") as String?,
                        System.getenv("PACKAGE_PAT"),
                        System.getenv("GITHUB_TOKEN")
                    ).firstOrNull { it.isNotBlank() }
                }
            }
        }
    }
}
