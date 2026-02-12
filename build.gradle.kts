// Top-level build file where you can add configuration options common to all sub-projects/modules.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.compose) apply false

    // Code quality / build health plugins
    alias(libs.plugins.dependency.analysis)
    alias(libs.plugins.spotless)
    alias(libs.plugins.detekt)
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

// ---- Detekt (static analysis) ----

detekt {
    buildUponDefaultConfig = true
    allRules = false
    autoCorrect = false
    source.setFrom(
        files(
            "app/src/main/java",
            "app/src/main/kotlin",
            "app/src/test/java",
            "app/src/androidTest/java",
        ),
    )
    config.setFrom(files("$rootDir/detekt.yml"))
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

tasks.register("regularBuild") {
    group = "verification"
    description = "Regular build: assemble debug, debug unit tests, static analysis, code coverage and debug dependencies."
    dependsOn(
        "clean",
        ":app:assemble",
        ":app:testDebugUnitTest",
        ":app:lint",
        "spotlessCheck",
        "detekt",
        ":app:koverVerifyDebug",
        "buildHealth",
    )
}

tasks.register("mainBuild") {
    group = "verification"
    description = "Main build: fast lane + lint, formatting, static analysis, dependency analysis, and coverage verification."
    dependsOn(
        "regularBuild",
        ":app:koverXmlReportDebug",
        ":app:koverHtmlReportDebug",
        ":app:testReleaseUnitTest",
    )
}
