/*
 * Copyright 2025 IceRock MAG Inc. Use of this source code is governed by the Apache 2.0 license.
 */

package dev.icerock.gradle.generator

import com.squareup.kotlinpoet.KModifier
import dev.icerock.gradle.generator.resources.asset.AssetResourceGenerator
import dev.icerock.gradle.generator.resources.asset.DesktopNativeAssetResourceGenerator
import dev.icerock.gradle.generator.resources.color.ColorResourceGenerator
import dev.icerock.gradle.generator.resources.color.DesktopNativeColorResourceGenerator
import dev.icerock.gradle.generator.resources.file.DesktopNativeFileResourceGenerator
import dev.icerock.gradle.generator.resources.file.FileResourceGenerator
import dev.icerock.gradle.generator.resources.font.DesktopNativeFontResourceGenerator
import dev.icerock.gradle.generator.resources.font.FontResourceGenerator
import dev.icerock.gradle.generator.resources.plural.DesktopNativePluralResourceGenerator
import dev.icerock.gradle.generator.resources.plural.PluralResourceGenerator
import dev.icerock.gradle.generator.resources.string.DesktopNativeStringResourceGenerator
import dev.icerock.gradle.generator.resources.string.StringResourceGenerator
import dev.icerock.gradle.metadata.container.ResourceType
import dev.icerock.gradle.metadata.resource.AssetMetadata
import dev.icerock.gradle.metadata.resource.ColorMetadata
import dev.icerock.gradle.metadata.resource.FileMetadata
import dev.icerock.gradle.metadata.resource.FontMetadata
import dev.icerock.gradle.metadata.resource.PluralMetadata
import dev.icerock.gradle.metadata.resource.PluralMetadata.PluralItem
import dev.icerock.gradle.metadata.resource.PluralMetadata.PluralItem.Quantity
import dev.icerock.gradle.metadata.resource.StringMetadata
import dev.icerock.gradle.utils.createByPlatform
import org.jetbrains.kotlin.gradle.plugin.KotlinPlatformType
import org.jetbrains.kotlin.konan.target.KonanTarget
import java.io.File
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class DesktopNativeGeneratorTest {

    @Test
    fun createByPlatformRoutesMingwAndLinuxToDesktopNative() {
        for (target in listOf(KonanTarget.MINGW_X64, KonanTarget.LINUX_X64, KonanTarget.LINUX_ARM64)) {
            val selected = createByPlatform(
                kotlinPlatformType = KotlinPlatformType.native,
                konanTarget = { target },
                createCommon = { "common" },
                createAndroid = { "android" },
                createApple = { "apple" },
                createDesktopNative = { "desktopNative" },
                createJvm = { "jvm" },
                createJs = { "js" },
                createWasm = { "wasm" },
            )
            assertEquals("desktopNative", selected, "Target $target should route to desktopNative")
        }
    }

    @Test
    fun generatesEmbeddedStringsWithoutExternalFiles() {
        val stringGen = DesktopNativeStringResourceGenerator()
        val typeGen = ResourceTypeGenerator(
            propertiesGenerationStrategy = FlatPropertiesGenerationStrategy(),
            resourceClass = Constants.stringResourceName,
            resourceType = ResourceType.STRINGS,
            metadataClass = StringMetadata::class,
            visibilityModifier = KModifier.PUBLIC,
            generator = StringResourceGenerator(strictLineBreaks = false),
            platformResourceGenerator = stringGen,
            filter = {},
            resourcesPackageName = "com.example.res"
        )

        val metadata = listOf(
            StringMetadata(
                key = "welcome_user",
                values = listOf(
                    StringMetadata.LocaleItem(locale = "ru", value = "Привет, %1\$s! 100%% &amp; \"ok\""),
                    StringMetadata.LocaleItem(locale = "base", value = "Hello, %1\$s!\nLine 2"),
                    StringMetadata.LocaleItem(locale = "ar", value = "مرحباً %1\$s"),
                    StringMetadata.LocaleItem(locale = "pt-BR", value = "Olá %1\$s"),
                )
            )
        )

        val result = assertNotNull(
            typeGen.generateObject(
                parentObjectName = "MR",
                resources = metadata,
                sourceSetName = "mingwX64Main"
            )
        )

        val generatedCode = result.fileSpecs.single().toString()
        assertTrue(generatedCode.contains("StringResource("), generatedCode)
        assertTrue(generatedCode.contains("key = \"welcome_user\""), generatedCode)
        assertTrue(generatedCode.contains("\"ar\" to \"مرحباً %1\${'$'}s\""), generatedCode)
        assertTrue(generatedCode.contains("\"base\" to"), generatedCode)
        assertTrue(generatedCode.contains("\"pt-BR\" to \"Olá %1\${'$'}s\""), generatedCode)
        assertTrue(generatedCode.contains("\"ru\" to \"Привет, %1\${'$'}s! 100%% & \\\"ok\\\"\""), generatedCode)
    }

    @Test
    fun generatesEmbeddedPluralsWithoutExternalFiles() {
        val pluralGen = DesktopNativePluralResourceGenerator()
        val typeGen = ResourceTypeGenerator(
            propertiesGenerationStrategy = FlatPropertiesGenerationStrategy(),
            resourceClass = Constants.pluralsResourceName,
            resourceType = ResourceType.PLURALS,
            metadataClass = PluralMetadata::class,
            visibilityModifier = KModifier.PUBLIC,
            generator = PluralResourceGenerator(strictLineBreaks = false),
            platformResourceGenerator = pluralGen,
            filter = {},
            resourcesPackageName = "com.example.res"
        )

        val metadata = listOf(
            PluralMetadata(
                key = "songs",
                values = listOf(
                    PluralMetadata.LocaleItem(
                        locale = "base",
                        values = listOf(
                            PluralItem(Quantity.ONE, "%d song"),
                            PluralItem(Quantity.OTHER, "%d songs"),
                        )
                    ),
                    PluralMetadata.LocaleItem(
                        locale = "ru",
                        values = listOf(
                            PluralItem(Quantity.ONE, "%d песня"),
                            PluralItem(Quantity.FEW, "%d песни"),
                            PluralItem(Quantity.MANY, "%d песен"),
                        )
                    ),
                    PluralMetadata.LocaleItem(
                        locale = "ar",
                        values = listOf(
                            PluralItem(Quantity.ZERO, "لا أغاني"),
                            PluralItem(Quantity.ONE, "أغنية واحدة"),
                            PluralItem(Quantity.TWO, "أغنيتان"),
                            PluralItem(Quantity.FEW, "%d أغاني"),
                            PluralItem(Quantity.MANY, "%d أغنية"),
                            PluralItem(Quantity.OTHER, "%d أغنية"),
                        )
                    ),
                )
            )
        )

        val result = assertNotNull(
            typeGen.generateObject(
                parentObjectName = "MR",
                resources = metadata,
                sourceSetName = "linuxX64Main"
            )
        )

        val generatedCode = result.fileSpecs.single().toString()
        assertTrue(generatedCode.contains("PluralsResource("), generatedCode)
        assertTrue(generatedCode.contains("key = \"songs\""), generatedCode)
        assertTrue(generatedCode.contains("\"zero\" to \"لا أغاني\""), generatedCode)
        assertTrue(generatedCode.contains("\"few\" to \"%d песни\""), generatedCode)
        assertTrue(generatedCode.contains("\"many\" to \"%d песен\""), generatedCode)
    }

    @Test
    fun generatesColorsAndCopiesFileAssetFontResources() {
        val tempRoot = Files.createTempDirectory("moko-desktop-native-gen-test").toFile()
        try {
            val outDir = File(tempRoot, "out").apply { mkdirs() }
            val filesRoot = File(tempRoot, "src/files").apply { mkdirs() }
            val assetsRoot = File(tempRoot, "src/assets").apply { mkdirs() }
            val fontsRoot = File(tempRoot, "src/fonts").apply { mkdirs() }

            val sampleFile = File(filesRoot, "nested/config.txt").apply {
                parentFile.mkdirs()
                writeText("hello file")
            }
            val sampleAsset = File(assetsRoot, "sub/data.json").apply {
                parentFile.mkdirs()
                writeText("{\"ok\":true}")
            }
            val sampleFont = File(fontsRoot, "test.ttf").apply {
                writeBytes(byteArrayOf(1, 2, 3, 4))
            }

            // Color
            val colorGen = DesktopNativeColorResourceGenerator()
            val colorInit = colorGen.generateInitializer(
                ColorMetadata(
                    key = "accent",
                    value = ColorMetadata.ColorItem.Single(
                        color = ColorMetadata.Color(red = 0x11, green = 0x22, blue = 0x33, alpha = 0xFF)
                    )
                )
            ).toString()
            assertTrue(colorInit.contains("ColorResource(lightColor = Color(0x112233ff)"), colorInit)

            // File
            val fileGen = DesktopNativeFileResourceGenerator(outDir)
            val fileMeta = FileMetadata(key = "config_txt", relativePath = filesRoot, filePath = sampleFile)
            assertEquals("FileResource(filePath = \"files/nested/config.txt\")", fileGen.generateInitializer(fileMeta).toString())
            fileGen.generateResourceFiles(listOf(fileMeta))
            assertEquals("hello file", File(outDir, "files/nested/config.txt").readText())

            // Asset
            val assetGen = DesktopNativeAssetResourceGenerator(outDir)
            val assetMeta = AssetMetadata(key = "data_json", relativePath = assetsRoot, filePath = sampleAsset)
            assertEquals(
                "AssetResource(originalPath = \"sub/data.json\", filePath = \"assets/sub/data.json\")",
                assetGen.generateInitializer(assetMeta).toString()
            )
            assetGen.generateResourceFiles(listOf(assetMeta))
            assertEquals("{\"ok\":true}", File(outDir, "assets/sub/data.json").readText())

            // Font
            val fontGen = DesktopNativeFontResourceGenerator(outDir)
            val fontMeta = FontMetadata(key = "test", filePath = sampleFont)
            assertEquals("FontResource(filePath = \"fonts/test.ttf\")", fontGen.generateInitializer(fontMeta).toString())
            fontGen.generateResourceFiles(listOf(fontMeta))
            assertTrue(File(outDir, "fonts/test.ttf").exists())

            // Verify ResourceTypeGenerator wiring compiles cleanly for all types
            assertNotNull(
                ResourceTypeGenerator(
                    propertiesGenerationStrategy = FlatPropertiesGenerationStrategy(),
                    resourceClass = Constants.colorResourceName,
                    resourceType = ResourceType.COLORS,
                    metadataClass = ColorMetadata::class,
                    visibilityModifier = KModifier.PUBLIC,
                    generator = ColorResourceGenerator(),
                    platformResourceGenerator = colorGen,
                    filter = {},
                    resourcesPackageName = "com.example.res"
                )
            )
            assertNotNull(FileResourceGenerator(setOf(filesRoot)))
            assertNotNull(AssetResourceGenerator(setOf(assetsRoot)))
            assertNotNull(FontResourceGenerator())
        } finally {
            tempRoot.deleteRecursively()
        }
    }
}
