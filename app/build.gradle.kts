import org.gradle.testing.jacoco.plugins.JacocoTaskExtension
import org.gradle.testing.jacoco.tasks.JacocoCoverageVerification
import org.gradle.testing.jacoco.tasks.JacocoReport
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import com.android.build.api.artifact.MultipleArtifact
import com.android.build.api.variant.AndroidComponentsExtension

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    id("jacoco")
    alias(libs.plugins.dependency.analysis)
}

fun String.cap(): String = replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
val androidComponents = extensions.getByType(AndroidComponentsExtension::class.java)

androidComponents.onVariants(androidComponents.selector().all()) { variant ->
    // Only do this for debug (adjust as you like)
    if (variant.buildType != "debug") return@onVariants

    val variantNameCap = variant.name.cap()

    // ✅ Artifact-based class inputs
    val allClassesDirs = variant.artifacts.getAll<Directory>(MultipleArtifact.ALL_CLASSES_DIRS)
    val allClassesJars = variant.artifacts.getAll<RegularFile>(MultipleArtifact.ALL_CLASSES_JARS)

    // ✅ Execution data without deprecated buildDir
    val execData = layout.buildDirectory.asFileTree.matching {
        include(
            "jacoco/test${variantNameCap}UnitTest.exec",
            "outputs/unit_test_code_coverage/${variant.name}UnitTest/test${variantNameCap}UnitTest.exec",
        )
    }

    // ✅ Sources
    val srcDirs = files("src/main/java", "src/main/kotlin")

    // ---- Report task ----
    tasks.register("jacoco${variantNameCap}UnitTestReport", JacocoReport::class.java) {
        dependsOn("test${variantNameCap}UnitTest")

        reports {
            xml.required.set(true)
            html.required.set(true)
            csv.required.set(false)
        }

        sourceDirectories.setFrom(srcDirs)
        executionData.setFrom(execData)

        // JacocoReport wants a FileCollection
        classDirectories.setFrom(
            files(
                allClassesDirs.map { it.map { d -> d.asFile } },
                allClassesJars.map { it.map { f -> f.asFile } },
            )
        )

        // Optional: if you still want exclusions, do them here using fileTree
        // (Example keeps it simple; add your patterns if needed.)
    }

    // ---- Verification task ----
    tasks.register("jacoco${variantNameCap}UnitTestCoverageVerification", JacocoCoverageVerification::class.java) {
        dependsOn("test${variantNameCap}UnitTest")

        sourceDirectories.setFrom(srcDirs)
        executionData.setFrom(execData)

        classDirectories.setFrom(
            files(
                allClassesDirs.map { it.map { d -> d.asFile } },
                allClassesJars.map { it.map { f -> f.asFile } },
            )
        )

        violationRules {
            rule {
                element = "BUNDLE"
                limit {
                    counter = "LINE"
                    value = "COVEREDRATIO"
                    minimum = "0.60".toBigDecimal()
                }
            }
        }
    }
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
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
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

// Common excludes (Android/Compose generated stuff, tests, etc.)
val jacocoExcludes = listOf(
    "**/R.class",
    "**/R\$*.class",
    "**/BuildConfig.*",
    "**/Manifest*.*",
    "**/*Test*.*",
    "**/*Test\$*.*",
    "**/*\$Companion.*",
    "**/*\$Lambda\$*.*",
    "**/*\$inlined\$*.*"
)

val jacocoSourceDirectories = files("src/main/java", "src/main/kotlin")

// Keep your executionData includes (these are fine)
fun JacocoReport.configureCommonJacocoInputs() {
    sourceDirectories.setFrom(jacocoSourceDirectories)
    executionData.setFrom(
        fileTree(layout.buildDirectory) {
            include(
                "jacoco/testDebugUnitTest.exec",
                "outputs/unit_test_code_coverage/debugUnitTest/testDebugUnitTest.exec",
            )
        }
    )
}

fun JacocoCoverageVerification.configureCommonJacocoInputs() {
    sourceDirectories.setFrom(jacocoSourceDirectories)
    executionData.setFrom(
        fileTree(layout.buildDirectory) {
            include(
                "jacoco/testDebugUnitTest.exec",
                "outputs/unit_test_code_coverage/debugUnitTest/testDebugUnitTest.exec",
            )
        }
    )
}

tasks.register<JacocoReport>("jacocoTestReportDebug") {
    dependsOn("testDebugUnitTest")

    reports {
        xml.required.set(true)
        html.required.set(true)
        csv.required.set(false)
    }

    // We'll set classDirectories via androidComponents (artifact-based)
    configureCommonJacocoInputs()
}

tasks.register<JacocoCoverageVerification>("jacocoTestCoverageVerificationDebug") {
    dependsOn("testDebugUnitTest")

    // We'll set classDirectories via androidComponents (artifact-based)
    configureCommonJacocoInputs()

    violationRules {
        rule {
            element = "BUNDLE"
            limit {
                counter = "LINE"
                value = "COVEREDRATIO"
                minimum = "0.60".toBigDecimal()
            }
        }
    }
}

dependencies {
    implementation(libs.dagger)
    ksp(libs.dagger.compiler)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material3.window.size.clazz)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.compose.material.icons.extended)

    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
