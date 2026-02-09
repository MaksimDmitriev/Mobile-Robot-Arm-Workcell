import org.gradle.testing.jacoco.plugins.JacocoTaskExtension
import org.gradle.testing.jacoco.tasks.JacocoCoverageVerification
import org.gradle.testing.jacoco.tasks.JacocoReport
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    id("jacoco")
    alias(libs.plugins.dependency.analysis)
}

android {
    namespace = "sg.maksim.robot.workcell"
    compileSdk {
        version = release(36)
    }

    defaultConfig {
        applicationId = "sg.maksim.robot.workcell"
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            signingConfig = signingConfigs.getByName("debug")
        }
        debug {
            // Enable test coverage for debug builds (useful for instrumentation coverage too)
            enableUnitTestCoverage = true
        }
    }

    // Android Lint: fail the build on serious issues (can tighten later)
    lint {
        abortOnError = true
        warningsAsErrors = false
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlin {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_17)
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    testOptions {
        unitTests.isIncludeAndroidResources = true
    }
}

// ---- JaCoCo configuration ----

jacoco {
    toolVersion = "0.8.11"
}

tasks.withType<Test>().configureEach {
    extensions.configure(JacocoTaskExtension::class) {
        isIncludeNoLocationClasses = true
        excludes = listOf("jdk.internal.*")
    }
}

val jacocoExcludes =
    listOf(
        "**/R.class",
        "**/R$*.class",
        "**/BuildConfig.*",
        "**/Manifest*.*",
        "**/*Test*.*",
        // Exclude UI layer (Compose screens, theme, etc.) from coverage
        "**/sg/maksim/robot/workcell/ui/**",
        // Exclude DI wiring and navigation layer from coverage
        "**/sg/maksim/robot/workcell/di/**",
        "**/sg/maksim/robot/workcell/nav/**",
    )

// With recent Android Gradle Plugin versions, compiled app bytecode is packaged into jars in
// `build/intermediates/*_app_classes_jar/.../classes.jar` rather than exposed as .class directories.
val debugCompileClassesJar =
    layout.buildDirectory.file(
        "intermediates/compile_app_classes_jar/debug/bundleDebugClassesToCompileJar/classes.jar",
    )
val debugRuntimeClassesJar =
    layout.buildDirectory.file(
        "intermediates/runtime_app_classes_jar/debug/bundleDebugClassesToRuntimeJar/classes.jar",
    )

val jacocoClassDirectories =
    files(
            zipTree(debugCompileClassesJar.get().asFile),
            zipTree(debugRuntimeClassesJar.get().asFile),
        )
        .asFileTree
        .matching { exclude(jacocoExcludes) }

val jacocoSourceDirectories = files("src/main/java", "src/main/kotlin")

tasks.register<JacocoReport>("jacocoTestReportDebug") {
    dependsOn("testDebugUnitTest")

    reports {
        xml.required.set(true)
        html.required.set(true)
        csv.required.set(false)
    }

    classDirectories.setFrom(jacocoClassDirectories)
    sourceDirectories.setFrom(jacocoSourceDirectories)
    executionData.setFrom(
        fileTree(layout.buildDirectory.asFile) {
            include(
                "jacoco/testDebugUnitTest.exec",
                "outputs/unit_test_code_coverage/debugUnitTest/testDebugUnitTest.exec",
            )
        },
    )
}

tasks.register<JacocoCoverageVerification>("jacocoTestCoverageVerificationDebug") {
    dependsOn("testDebugUnitTest")

    classDirectories.setFrom(jacocoClassDirectories)
    sourceDirectories.setFrom(jacocoSourceDirectories)
    executionData.setFrom(
        fileTree(layout.buildDirectory.asFile) {
            include(
                "jacoco/testDebugUnitTest.exec",
                "outputs/unit_test_code_coverage/debugUnitTest/testDebugUnitTest.exec",
            )
        },
    )

    violationRules {
        rule {
            element = "BUNDLE"
            limit {
                // Minimum line coverage in percent (adjust as desired)
                counter = "LINE"
                value = "COVEREDRATIO"
                minimum = "0.60".toBigDecimal()
            }
        }
    }
}

dependencies {
    implementation(libs.dagger)
    implementation(libs.androidx.compose.adaptive)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    ksp(libs.dagger.compiler)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)

    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugRuntimeOnly(libs.androidx.compose.ui.test.manifest)
}
