/*
 * Copyright 2019 IceRock MAG Inc. Use of this source code is governed by the Apache 2.0 license.
 */

buildscript {
    repositories {
        val localRepo = System.getenv("COMPOSE_NATIVE_LOCAL_REPO")
            ?: System.getenv("LOCAL_M2")
        if (!localRepo.isNullOrBlank()) {
            maven { url = uri(file(localRepo)) }
        }
        mavenCentral()
        google()
        gradlePluginPortal()
    }
    dependencies {
        classpath("dev.icerock.moko:resources-generator")
        classpath(libs.composeJetBrainsPlugin)
        classpath(":resources-build-logic")
    }
}

allprojects {
    plugins.withId("org.gradle.maven-publish") {
        group = "dev.icerock.moko"
        version = moko.versions.resourcesVersion.get()
    }
}

// required for nexus plugin
group = "dev.icerock.moko"
version = moko.versions.resourcesVersion.get()

apply(plugin = "nexus-publication-convention")
