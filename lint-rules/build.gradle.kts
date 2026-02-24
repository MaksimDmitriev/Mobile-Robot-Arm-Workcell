import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    `java-library`
    alias(libs.plugins.kotlin.jvm)
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    jvmToolchain(17)
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    compileOnly(libs.android.tools.lint.api)
    compileOnly(libs.android.tools.lint.checks)
}

tasks.jar {
    manifest {
        attributes["Lint-Registry-v2"] = "sg.maksim.robot.workcell.lint.WorkcellIssueRegistry"
    }
}
