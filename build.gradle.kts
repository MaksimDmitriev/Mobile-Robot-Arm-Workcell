// Top-level build file where you can add configuration options common to all sub-projects/modules.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.multiplatform) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.android.kotlin.multiplatform.library) apply false
    alias(libs.plugins.kotlin.compose) apply false

    // Code quality / build health plugins
    alias(libs.plugins.dependency.analysis)
    alias(libs.plugins.spotless)
    alias(libs.plugins.detekt) apply false
    alias(libs.plugins.gradle.doctor)
}

// ---- Spotless (formatting) ----

spotless {
    kotlin {
        target("**/*.kt")
        ktlint() // use default ktlint; can pin version here if desired
    }
    kotlinGradle {
        target("**/*.kts")
        ktlint()
    }
}

// ---- Gradle Doctor (build health) ----

doctor {
    // Keep Doctor enabled, but don't fail builds just because GC is not ParallelGC
    warnWhenNotUsingParallelGC.set(false)
}

// ---- Dependency Analysis ----

dependencyAnalysis {
    // keep defaults for now
}

// ---- Composite tasks (regular build and main branch build) ----

val regularBuildCheckTasks =
    linkedSetOf(
        ":app:assembleDebug",
        ":app:testDebugUnitTest",
        ":shared:jvmTest",
        ":app:lintDebug",
        "spotlessCheck",
        ":app:detekt",
        ":contracts:detekt",
        ":shared:detekt",
        ":app:koverVerifyDebug",
        "buildHealth",
    )

val cleanBeforeRegularBuild =
    tasks.register("cleanBeforeRegularBuild") {
        description = "Clean all the project modules before running a build"
        dependsOn(allprojects.map { project -> project.tasks.matching { it.name == "clean" } })
    }

tasks.register("regularBuild") {
    group = "verification"
    description = "Regular build: clean module outputs first, then run verification checks."
    dependsOn(
        cleanBeforeRegularBuild,
        regularBuildCheckTasks,
    )
}

allprojects {
    tasks.configureEach {
        // Wait for cleanup before running checks or any of their prerequisites.
        if (!name.startsWith("clean")) {
            mustRunAfter(cleanBeforeRegularBuild)
        }
    }
}

tasks.register("mainBuild") {
    group = "verification"
    description = "Main build: fast lane + lint, formatting, static analysis, dependency analysis, and coverage verification."
    dependsOn(
        "regularBuild",
        ":app:koverXmlReportDebug",
        ":app:koverHtmlReportDebug",
        ":app:assembleRelease",
    )
}

tasks.register("nightlyBuild") {
    group = "verification"
    description = "Nightly build: main lane plus deeper checks intended for scheduled CI."
    dependsOn(
        "mainBuild",
        ":app:lint",
    )
}
