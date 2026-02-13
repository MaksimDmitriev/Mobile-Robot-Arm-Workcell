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

val regularBuildCheckTasks =
    linkedSetOf(
        ":app:assembleDebug",
        ":app:testDebugUnitTest",
        ":app:lintDebug",
        "spotlessCheck",
        "detekt",
        ":app:koverVerifyDebug",
        "buildHealth",
    )

tasks.register("regularBuild") {
    group = "verification"
    description = "Regular build: clean module outputs first, then run verification checks."
    dependsOn(
        ":app:clean",
        ":contracts:clean",
        regularBuildCheckTasks,
    )
}

gradle.projectsEvaluated {
    regularBuildCheckTasks.forEach { taskNameOrPath ->
        val path =
            if (taskNameOrPath.startsWith(":")) {
                taskNameOrPath
            } else {
                ":$taskNameOrPath"
            }
        tasks.findByPath(path)?.mustRunAfter(":app:clean", ":contracts:clean")
    }
}

tasks.register("mainBuild") {
    group = "verification"
    description = "Main build: fast lane + lint, formatting, static analysis, dependency analysis, and coverage verification."
    dependsOn(
        "regularBuild",
        ":app:koverXmlReportDebug",
        ":app:koverHtmlReportDebug",
        ":app:testReleaseUnitTest",
        ":app:assembleRelease",
    )
}

tasks.register("nightlyBuild") {
    group = "verification"
    description = "Nightly build: main lane plus deeper checks intended for scheduled CI."
    dependsOn(
        "mainBuild",
        ":app:lint",
        ":app:connectedDebugAndroidTest",
    )
}
