import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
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
        animationsDisabled = true
    }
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

android.applicationVariants.configureEach {
    val resolvedVersionName = versionName ?: "0.0.0"
    val buildTypeMarker = if (buildType.name == "debug") "-debug" else "-release"
    val apkName =
        "Robot-Arm-Workcell-$resolvedVersionName$buildTypeMarker-$gitChecksum$gitDirtySuffix.apk"

    outputs.configureEach {
        (this as com.android.build.gradle.internal.api.BaseVariantOutputImpl).outputFileName = apkName
    }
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
                    "sg.maksim.robot.workcell.AppLog*",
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
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    screenshotTestImplementation(libs.screenshot.validation.api)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugRuntimeOnly(libs.androidx.compose.ui.test.manifest)
}

detekt {
    buildUponDefaultConfig = true
    allRules = false
    autoCorrect = false
    config.setFrom(files("${rootProject.rootDir}/detekt.yml"))
}
