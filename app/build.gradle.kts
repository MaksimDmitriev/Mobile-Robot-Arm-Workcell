import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.kover)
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
                    "sg.maksim.robot.workcell.domain.*Mode",
                    "sg.maksim.robot.workcell.domain.*Position",
                    "sg.maksim.robot.workcell.domain.*Preset",
                    "sg.maksim.robot.workcell.domain.*Repository",
                    "sg.maksim.robot.workcell.domain.*Settings",
                    "sg.maksim.robot.workcell.domain.*State",
                    "sg.maksim.robot.workcell.data.*Preferences",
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
