/*
 * Copyright 2025 IceRock MAG Inc. Use of this source code is governed by the Apache 2.0 license.
 */

package dev.icerock.gradle.generator

import org.gradle.testkit.runner.GradleRunner
import org.gradle.testkit.runner.TaskOutcome
import java.io.File
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DesktopNativePluginFunctionalTest {

    @Test
    fun generatesMingwX64AndLinuxX64ResourcesWithKotlin2320() {
        runGenerationScenario(kotlinVersion = "2.3.20")
    }

    @Test
    fun generatesMingwX64AndLinuxX64ResourcesWithKotlin2420() {
        runGenerationScenario(kotlinVersion = "2.4.20")
    }

    @Test
    fun generatesMingwX64AndLinuxX64ResourcesWithKotlin250() {
        runGenerationScenario(kotlinVersion = "2.5.0")
    }

    @Test
    fun generatesMingwX64AndLinuxX64ResourcesWithKotlin250OnGradle994() {
        runGenerationScenario(kotlinVersion = "2.5.0", gradleVersion = "9.9.4")
    }

    private fun runGenerationScenario(kotlinVersion: String, gradleVersion: String? = null) {
        val label = if (gradleVersion != null) "$kotlinVersion-gradle-$gradleVersion" else kotlinVersion
        val projectDir = Files.createTempDirectory("moko-desktop-native-testkit-$label").toFile()
        val testPluginRepo = File(
            System.getProperty("moko.testPluginRepo")
                ?: error("moko.testPluginRepo system property not set")
        ).toURI().toString()
        val pluginVersion = System.getProperty("moko.pluginVersion")
            ?: error("moko.pluginVersion system property not set")

        try {
            File(projectDir, "settings.gradle.kts").writeText(
                """
                pluginManagement {
                    repositories {
                        maven("$testPluginRepo")
                        mavenCentral()
                        google()
                        gradlePluginPortal()
                    }
                }
                dependencyResolutionManagement {
                    repositories {
                        mavenCentral()
                        google()
                    }
                }
                rootProject.name = "testkit-desktop-native"
                """.trimIndent()
            )

            File(projectDir, "gradle.properties").writeText(
                """
                org.gradle.jvmargs=-Xmx1g
                kotlin.mpp.stability.nowarn=true
                """.trimIndent()
            )

            File(projectDir, "build.gradle.kts").writeText(
                """
                plugins {
                    kotlin("multiplatform") version "$kotlinVersion"
                    id("dev.icerock.mobile.multiplatform-resources") version "$pluginVersion"
                }

                kotlin {
                    mingwX64()
                    linuxX64()
                    linuxArm64()
                }

                multiplatformResources {
                    resourcesPackage.set("com.example.desktopnative")
                }
                """.trimIndent()
            )

            val baseDir = File(projectDir, "src/commonMain/moko-resources/base").apply { mkdirs() }
            File(baseDir, "strings.xml").writeText(
                """
                <?xml version="1.0" encoding="UTF-8" ?>
                <resources>
                    <string name="app_title">BeatON</string>
                    <string name="hello_user">Hello, %1${'$'}s!</string>
                </resources>
                """.trimIndent()
            )
            File(baseDir, "plurals.xml").writeText(
                """
                <?xml version="1.0" encoding="UTF-8" ?>
                <resources>
                    <plurals name="tracks_count">
                        <item quantity="one">%d track</item>
                        <item quantity="other">%d tracks</item>
                    </plurals>
                </resources>
                """.trimIndent()
            )

            val ruDir = File(projectDir, "src/commonMain/moko-resources/ru").apply { mkdirs() }
            File(ruDir, "strings.xml").writeText(
                """
                <?xml version="1.0" encoding="UTF-8" ?>
                <resources>
                    <string name="hello_user">Привет, %1${'$'}s!</string>
                </resources>
                """.trimIndent()
            )
            File(ruDir, "plurals.xml").writeText(
                """
                <?xml version="1.0" encoding="UTF-8" ?>
                <resources>
                    <plurals name="tracks_count">
                        <item quantity="one">%d трек</item>
                        <item quantity="few">%d трека</item>
                        <item quantity="many">%d треков</item>
                    </plurals>
                </resources>
                """.trimIndent()
            )

            val arDir = File(projectDir, "src/commonMain/moko-resources/ar").apply { mkdirs() }
            File(arDir, "plurals.xml").writeText(
                """
                <?xml version="1.0" encoding="UTF-8" ?>
                <resources>
                    <plurals name="tracks_count">
                        <item quantity="zero">لا مقاطع</item>
                        <item quantity="one">مقطع واحد</item>
                        <item quantity="two">مقطعان</item>
                        <item quantity="few">%d مقاطع</item>
                        <item quantity="many">%d مقطعاً</item>
                        <item quantity="other">%d مقطع</item>
                    </plurals>
                </resources>
                """.trimIndent()
            )

            val filesDir = File(projectDir, "src/commonMain/moko-resources/files").apply { mkdirs() }
            File(filesDir, "readme.txt").writeText("Hello from file resource")

            val assetsDir = File(projectDir, "src/commonMain/moko-resources/assets/meta").apply { mkdirs() }
            File(assetsDir, "info.json").writeText("{\"platform\":\"desktop-native\"}")

            val runner = GradleRunner.create()
                .withProjectDir(projectDir)
                .withArguments(
                    "generateMRcommonMain",
                    "generateMRmingwX64Main",
                    "generateMRlinuxX64Main",
                    "generateMRlinuxArm64Main",
                    "--stacktrace"
                )
            if (gradleVersion != null) {
                runner.withGradleVersion(gradleVersion)
            }
            val result = runner.build()

            assertEquals(TaskOutcome.SUCCESS, result.task(":generateMRcommonMain")?.outcome)
            assertEquals(TaskOutcome.SUCCESS, result.task(":generateMRmingwX64Main")?.outcome)
            assertEquals(TaskOutcome.SUCCESS, result.task(":generateMRlinuxX64Main")?.outcome)
            assertEquals(TaskOutcome.SUCCESS, result.task(":generateMRlinuxArm64Main")?.outcome)

            val genRoot = File(projectDir, "build/generated/moko-resources")
            for (target in listOf("mingwX64Main", "linuxX64Main", "linuxArm64Main")) {
                val srcDir = File(genRoot, "$target/src/com/example/desktopnative")
                val mrKt = File(srcDir, "MR.kt")
                val stringsKt = File(srcDir, "CommonMainStrings0.$target.kt")
                val pluralsKt = File(srcDir, "CommonMainPlurals0.$target.kt")
                val filesKt = File(srcDir, "CommonMainFiles0.$target.kt")
                val assetsKt = File(srcDir, "CommonMainAssets0.$target.kt")

                assertTrue(mrKt.exists(), "Missing $mrKt")
                assertTrue(stringsKt.exists(), "Missing $stringsKt")
                assertTrue(pluralsKt.exists(), "Missing $pluralsKt")
                assertTrue(filesKt.exists(), "Missing $filesKt")
                assertTrue(assetsKt.exists(), "Missing $assetsKt")

                val stringsText = stringsKt.readText()
                assertTrue(stringsText.contains("Привет, %1\${'$'}s!"), stringsText)
                assertTrue(stringsText.contains("BeatON"), stringsText)

                val pluralsText = pluralsKt.readText()
                assertTrue(pluralsText.contains("%d трека"), pluralsText)
                assertTrue(pluralsText.contains("لا مقاطع"), pluralsText)

                // Verify file and asset resources were copied, and no external localization files exist
                val resDir = File(genRoot, "$target/res")
                assertEquals("Hello from file resource", File(resDir, "files/readme.txt").readText())
                assertEquals("{\"platform\":\"desktop-native\"}", File(resDir, "assets/meta/info.json").readText())
                assertTrue(!File(resDir, "localization").exists(), "Strings/plurals must be embedded, not external files")
            }
        } finally {
            projectDir.deleteRecursively()
        }
    }
}
