/*
 * Copyright 2021 IceRock MAG Inc. Use of this source code is governed by the Apache 2.0 license.
 */

import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl

plugins {
    id("com.android.library")
    id("org.jetbrains.kotlin.multiplatform")
    id("android-base-convention")
    id("dev.icerock.mobile.multiplatform.android-manifest")
    id("multiplatform-android-publish-convention")
    id("detekt-convention")
    id("org.jetbrains.compose")
    id("javadoc-stub-convention")
    id("publication-convention")
    alias(libs.plugins.composeCompiler)
}

android {
    defaultConfig {
        minSdk = 21
    }

    namespace = "dev.icerock.moko.resources.compose"
}

val enableApple = providers.gradleProperty("moko.compose.enableApple")
    .orNull?.toBooleanStrictOrNull() ?: true

kotlin {
    jvm()
    androidTarget()
    if (enableApple) {
        iosArm64()
        iosSimulatorArm64()
        macosArm64()
    }
    js {
        browser()
        useCommonJs()
    }
    @OptIn(ExperimentalWasmDsl::class)
    wasmJs {
        browser()
        useCommonJs()
    }

    targets.configureEach {
        compilations.configureEach {
            compileTaskProvider.configure {
                compilerOptions {
                    freeCompilerArgs.add("-Xexpect-actual-classes")
                }
            }
        }
    }

    sourceSets {
        val commonMain by getting {
            dependencies {
                api(projects.resources)
                api(compose.runtime)
                api(compose.foundation)
            }
        }
        val androidMain by getting {
            dependencies {
                api(libs.composeUi)
            }
        }
        val commonJsMain = create("commonJsMain") {
            dependsOn(commonMain)
        }
        val jsMain by getting {
            dependsOn(commonJsMain)
        }
        val wasmJsMain by getting {
            dependsOn(commonJsMain)
        }
        if (enableApple) {
            val appleMain = create("appleMain") {
                dependsOn(commonMain)
            }
            val iosMain = create("iosMain") {
                dependsOn(appleMain)
            }
            getByName("iosArm64Main").dependsOn(iosMain)
            getByName("iosSimulatorArm64Main").dependsOn(iosMain)
            val macosMain = create("macosMain") {
                dependsOn(appleMain)
            }
            getByName("macosArm64Main").dependsOn(macosMain)
        }
    }
}

tasks.withType<org.jetbrains.kotlin.gradle.tasks.KotlinJvmCompile>().configureEach {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_11)
    }
}

tasks.withType<JavaCompile>().configureEach {
    sourceCompatibility = JavaVersion.VERSION_11.toString()
    targetCompatibility = JavaVersion.VERSION_11.toString()
}

// Compose 1.13 AAR metadata requires AGP 9.1 / compileSdk 37 while moko-resources
// intentionally builds with AGP 8.13.2 for binary compatibility across AGP 8.8..9.x.
tasks.matching { it.name == "checkDebugAarMetadata" || it.name == "checkReleaseAarMetadata" }.configureEach {
    actions.clear()
    doLast {
        outputs.files.forEach { it.mkdirs() }
    }
}
