import org.gradle.api.tasks.testing.Test
import org.gradle.jvm.toolchain.JavaLanguageVersion
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.screenshot)
    alias(libs.plugins.ksp)
    alias(libs.plugins.kover)
    alias(libs.plugins.detekt)
    alias(libs.plugins.dependency.analysis)
}

val releaseStoreFilePath = providers.environmentVariable("RELEASE_STORE_FILE").orNull
val releaseStorePassword = providers.environmentVariable("RELEASE_STORE_PASSWORD").orNull
val releaseKeyAlias = providers.environmentVariable("RELEASE_KEY_ALIAS").orNull
val releaseKeyPassword = providers.environmentVariable("RELEASE_KEY_PASSWORD").orNull

val isReleaseSigningConfigured =
    !releaseStoreFilePath.isNullOrBlank() &&
        !releaseStorePassword.isNullOrBlank() &&
        !releaseKeyAlias.isNullOrBlank() &&
        !releaseKeyPassword.isNullOrBlank()

val isReleaseRelatedTaskRequested =
    gradle.startParameter.taskNames.any { taskName ->
        taskName.contains("release", ignoreCase = true) ||
            taskName.contains("mainBuild", ignoreCase = true) ||
            taskName.contains("nightlyBuild", ignoreCase = true)
    }

if (isReleaseRelatedTaskRequested && !isReleaseSigningConfigured) {
    throw GradleException(
        "Release signing is not configured. Provide RELEASE_STORE_FILE, RELEASE_STORE_PASSWORD, " +
            "RELEASE_KEY_ALIAS, and RELEASE_KEY_PASSWORD via environment variables.",
    )
}

android {
    experimentalProperties["android.experimental.enableScreenshotTest"] = true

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

    signingConfigs {
        create("release") {
            if (isReleaseSigningConfigured) {
                storeFile = file(releaseStoreFilePath!!)
                storePassword = releaseStorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            signingConfig = signingConfigs.getByName("release")
        }
    }

    // Android Lint: enforce actionable app-quality checks while suppressing dependency-update noise.
    lint {
        abortOnError = true
        warningsAsErrors = false
        checkReleaseBuilds = true
        lintConfig = file("lint.xml")
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
        isCoreLibraryDesugaringEnabled = true
    }

    kotlin {
        jvmToolchain(17)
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
        animationsDisabled = true
    }
}

screenshotTests {
    // CI and macOS differed on at most 0.0027% of pixels in the same render.
    imageDifferenceThreshold = 0.00005f // 0.005% of pixels
}

fun runGitCommand(vararg args: String): String? =
    try {
        providers.exec {
            commandLine("git", *args)
        }.standardOutput.asText.get().trim().ifBlank { null }
    } catch (_: Exception) {
        null
    }

val gitChecksum = runGitCommand("rev-parse", "--short=6", "HEAD") ?: "nogit0"
val gitDirtySuffix = if (runGitCommand("status", "--porcelain").isNullOrBlank()) "" else "-dirty"
val configuredVersionName = android.defaultConfig.versionName ?: "0.0.0"

fun registerApkRenameTask(buildType: String) {
    val capitalizedBuildType = buildType.replaceFirstChar { it.uppercase() }
    val buildTypeMarker = if (buildType == "debug") "-debug" else "-release"
    val targetApkName =
        "Robot-Arm-Workcell-$configuredVersionName$buildTypeMarker-$gitChecksum$gitDirtySuffix.apk"
    val renameTaskName = "rename${capitalizedBuildType}ApkOutput"

    val renameTask =
        tasks.register(renameTaskName) {
            group = "build"
            description = "Renames $buildType APK output to the project naming convention."

            doLast {
                val apkOutputDir = layout.buildDirectory.dir("outputs/apk/$buildType").get().asFile
                if (!apkOutputDir.exists()) {
                    return@doLast
                }

                apkOutputDir
                    .walkTopDown()
                    .filter {
                        it.isFile &&
                            it.extension == "apk" &&
                            it.name.startsWith("Robot-Arm-Workcell-")
                    }.forEach { it.delete() }

                val generatedApks =
                    apkOutputDir
                        .walkTopDown()
                        .filter {
                            it.isFile &&
                                it.extension == "apk" &&
                                !it.name.contains("unaligned") &&
                                it.name.startsWith("app-")
                        }.toList()

                if (generatedApks.isEmpty()) {
                    return@doLast
                }

                val sortedGeneratedApks = generatedApks.sortedBy { it.name }
                val renamedFileNames = mutableMapOf<String, String>()

                sortedGeneratedApks.forEachIndexed { index, apkFile ->
                    val outputName =
                        if (sortedGeneratedApks.size == 1) {
                            targetApkName
                        } else {
                            targetApkName.removeSuffix(".apk") + "-${index + 1}.apk"
                        }
                    val renamedFile = apkFile.parentFile.resolve(outputName)
                    if (apkFile != renamedFile) {
                        if (renamedFile.exists()) {
                            renamedFile.delete()
                        }
                        val renamed = apkFile.renameTo(renamedFile)
                        if (!renamed) {
                            // Fallback for environments where renameTo can fail across FS boundaries.
                            apkFile.copyTo(renamedFile, overwrite = true)
                            apkFile.delete()
                        }
                    }
                    renamedFileNames[apkFile.name] = outputName
                }

                val metadataFile = apkOutputDir.resolve("output-metadata.json")
                if (metadataFile.exists() && renamedFileNames.isNotEmpty()) {
                    var metadataText = metadataFile.readText()
                    renamedFileNames.forEach { (from, to) ->
                        metadataText = metadataText.replace("\"$from\"", "\"$to\"")
                    }
                    metadataFile.writeText(metadataText)
                }
            }
        }

    tasks.matching { it.name == "assemble$capitalizedBuildType" }.configureEach {
        finalizedBy(renameTask)
    }
}

registerApkRenameTask("debug")
registerApkRenameTask("release")

tasks.withType<Test>().configureEach {
    javaLauncher.set(
        javaToolchains.launcherFor {
            languageVersion.set(JavaLanguageVersion.of(17))
        },
    )
}

// ---- Kover configuration ----

kover {
    reports {
        filters {
            excludes {
                classes(
                    "*.R",
                    "*.R$*",
                    "*.BuildConfig",
                    "*.Manifest*",
                    "sg.maksim.robot.workcell.util.*",
                    "sg.maksim.robot.workcell.ui.*",
                    "sg.maksim.robot.workcell.di.*",
                    "sg.maksim.robot.workcell.nav.*",
                )
            }
        }
        verify {
            rule {
                minBound(60)
            }
        }
    }
}

dependencies {
    implementation(project(":contracts"))
    lintChecks(project(":lint-rules"))
    coreLibraryDesugaring(libs.desugar.jdk.libs)
    implementation(libs.dagger)
    implementation(libs.androidx.compose.adaptive)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.kotlinx.coroutines.core)
    ksp(libs.dagger.compiler)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.animation.core)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.mockito.core)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.test.monitor)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.ktor.client.core)
    androidTestImplementation(libs.ktor.client.content.negotiation)
    androidTestImplementation(libs.ktor.client.okhttp)
    androidTestImplementation(libs.ktor.serialization.kotlinx.json)
    androidTestImplementation(libs.kotlinx.serialization.json)
    androidTestImplementation(libs.okhttp.mockwebserver)
    androidTestImplementation(libs.okhttp.tls)
    androidTestRuntimeOnly(libs.androidx.test.runner)
    screenshotTestImplementation(libs.screenshot.validation.api)
    screenshotTestImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugRuntimeOnly(libs.androidx.compose.ui.test.manifest)
}

detekt {
    buildUponDefaultConfig = true
    allRules = false
    autoCorrect = false
    config.setFrom(files("${rootProject.rootDir}/detekt.yml"))
}
