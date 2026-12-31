// rwamp-interop-tests — WAMP v2 interoperability (in-process + two crossbar instances)
//
// BUILD POLICY: this module is NOT part of the normal build. A plain
// `./gradlew test` never compiles or runs it. Opt-in only:
//     ./gradlew :rwamp-interop-tests:test -PskipInteropTests=false [-Pinterop.group=interop-wamp]
// The dependency list below is a MIRROR of rwamp-interop-tests/pom.xml —
// adding an interop test against a new module requires updating BOTH files.

val interopEnabled = findProperty("skipInteropTests") == "false"
val interopGroup = findProperty("interop.group")?.toString()

dependencies {
    // Mirror of pom.xml — RWAMP modules under test (test scope)
    "testImplementation"(project(":rwamp-feature-session"))
    "testImplementation"(project(":rwamp-feature-statistics"))
    "testImplementation"(project(":rwamp-feature-testament"))
    "testImplementation"(project(":rwamp-feature-reflection"))
    "testImplementation"(project(":rwamp-feature-virtual"))
    "testImplementation"(project(":rwamp-feature-rerouting"))
    "testImplementation"(project(":rwamp-feature-registration"))
    "testImplementation"(project(":rwamp-rest"))
    "testImplementation"(project(":rwamp-api-providers"))
    "testImplementation"(project(":rwamp-api-publishers"))
    "testImplementation"(project(":rwamp-api-web-services"))
    // lego-flow-wamp + junit + assertj + slf4j come from the root subprojects block
}

tasks.named("compileTestJava") { enabled = interopEnabled }

tasks.withType<Test> {
    enabled = interopEnabled
    if (interopGroup != null) {
        useJUnitPlatform { includeTags(interopGroup) }
    }
    // Reference service addresses (mirror the Maven systemPropertyVariables)
    systemProperty("interop.group", interopGroup ?: "")
    systemProperty("interop.wamp.host", findProperty("interop.wamp.host") ?: "localhost")
    systemProperty("interop.wamp.port", findProperty("interop.wamp.port") ?: "8081")
    systemProperty("interop.wamp2.port", findProperty("interop.wamp2.port") ?: "8082")
}

// Test-only module — no artifact (mirrors the Maven install/deploy skip)
tasks.withType<Jar> { enabled = false }
