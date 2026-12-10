/*
 * Copyright 2025 IceRock MAG Inc. Use of this source code is governed by the Apache 2.0 license.
 */

package dev.icerock.moko.resources.desc

import dev.icerock.moko.graphics.Color
import dev.icerock.moko.resources.AssetResource
import dev.icerock.moko.resources.ColorResource
import dev.icerock.moko.resources.FileResource
import dev.icerock.moko.resources.PluralsResource
import dev.icerock.moko.resources.StringResource
import dev.icerock.moko.resources.format
import dev.icerock.moko.resources.internal.getExecutableDirectory
import dev.icerock.moko.resources.internal.pathSeparator
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class NativeDesktopStringDescTest {

    private val greetingRes = StringResource(
        key = "greeting",
        localizedStrings = mapOf(
            "base" to "Hello, %1\$s!",
            "ru" to "Привет, %1\$s!",
            "ar" to "مرحباً، %1\$s!",
            "pt-BR" to "Olá, %1\$s!",
            "id" to "Halo, %1\$s!"
        )
    )

    private val fallbackOnlyRes = StringResource(
        key = "fallback_only",
        localizedStrings = mapOf(
            "base" to "Default text"
        )
    )

    private val tracksPluralRes = PluralsResource(
        key = "tracks",
        localizedPlurals = mapOf(
            "base" to mapOf(
                "one" to "%d track",
                "other" to "%d tracks"
            ),
            "ru" to mapOf(
                "one" to "%d трек",
                "few" to "%d трека",
                "many" to "%d треков"
            ),
            "ar" to mapOf(
                "zero" to "لا توجد مقاطع",
                "one" to "مقطع واحد",
                "two" to "مقطعان",
                "few" to "%d مقاطع",
                "many" to "%d مقطعاً",
                "other" to "%d مقطع"
            )
        )
    )

    @AfterTest
    fun resetLocale() {
        StringDesc.localeType = StringDesc.LocaleType.System
    }

    @Test
    fun customLocaleResolutionAndFallback() {
        StringDesc.localeType = StringDesc.LocaleType.Custom("en-US")
        assertEquals("Hello, Alice!", greetingRes.format("Alice").localized())

        StringDesc.localeType = StringDesc.LocaleType.Custom("ru-RU")
        assertEquals("Привет, Алиса!", greetingRes.format("Алиса").localized())
        assertEquals("Default text", fallbackOnlyRes.desc().localized())

        StringDesc.localeType = StringDesc.LocaleType.Custom("ar-SA")
        assertEquals("مرحباً، سارة!", greetingRes.format("سارة").localized())

        StringDesc.localeType = StringDesc.LocaleType.Custom("pt_BR")
        assertEquals("Olá, João!", greetingRes.format("João").localized())

        // Legacy Indonesian code 'in' resolves to 'id'
        StringDesc.localeType = StringDesc.LocaleType.Custom("in-ID")
        assertEquals("Halo, Budi!", greetingRes.format("Budi").localized())
    }

    @Test
    fun englishRussianArabicPluralsThroughStringDesc() {
        StringDesc.localeType = StringDesc.LocaleType.Custom("en")
        assertEquals("0 tracks", tracksPluralRes.format(0, 0).localized())
        assertEquals("1 track", tracksPluralRes.format(1, 1).localized())
        assertEquals("2 tracks", tracksPluralRes.format(2, 2).localized())

        StringDesc.localeType = StringDesc.LocaleType.Custom("ru")
        assertEquals("0 треков", tracksPluralRes.format(0, 0).localized())
        assertEquals("1 трек", tracksPluralRes.format(1, 1).localized())
        assertEquals("2 трека", tracksPluralRes.format(2, 2).localized())
        assertEquals("5 треков", tracksPluralRes.format(5, 5).localized())
        assertEquals("11 треков", tracksPluralRes.format(11, 11).localized())
        assertEquals("21 трек", tracksPluralRes.format(21, 21).localized())
        assertEquals("22 трека", tracksPluralRes.format(22, 22).localized())
        assertEquals("25 треков", tracksPluralRes.format(25, 25).localized())

        StringDesc.localeType = StringDesc.LocaleType.Custom("ar")
        assertEquals("لا توجد مقاطع", tracksPluralRes.desc(0).localized())
        assertEquals("مقطع واحد", tracksPluralRes.desc(1).localized())
        assertEquals("مقطعان", tracksPluralRes.desc(2).localized())
        assertEquals("5 مقاطع", tracksPluralRes.format(5, 5).localized())
        assertEquals("11 مقطعاً", tracksPluralRes.format(11, 11).localized())
        assertEquals("100 مقطع", tracksPluralRes.format(100, 100).localized())
    }

    @Test
    fun nestedStringDescFormattingAndComposition() {
        StringDesc.localeType = StringDesc.LocaleType.Custom("ru")
        val nested = greetingRes.format(fallbackOnlyRes.desc())
        assertEquals("Привет, Default text!", nested.localized())

        val composed = "A".desc() + " - ".desc() + tracksPluralRes.format(3, 3)
        assertEquals("A - 3 трека", composed.localized())

        val joined = listOf("One".desc(), "Two".desc(), "Three".desc()).joinToStringDesc(", ")
        assertEquals("One, Two, Three", joined.localized())
    }

    @Test
    fun systemLocaleAndExecutablePathResolutionWork() {
        StringDesc.localeType = StringDesc.LocaleType.System
        val systemLocale = StringDesc.localeType.currentLocaleTag
        assertTrue(systemLocale.isNotBlank(), "System locale tag must not be blank")

        val exeDir = getExecutableDirectory()
        assertNotNull(exeDir, "Executable directory must be resolvable on native desktop")
        assertTrue(exeDir.isNotBlank(), "Executable directory must not be blank")

        val sep = pathSeparator
        val fileRes = FileResource("files/config.json")
        assertTrue(
            fileRes.resolvedPath.startsWith(exeDir),
            "Expected ${fileRes.resolvedPath} to start with $exeDir"
        )
        assertTrue(
            fileRes.resolvedPath.endsWith("${sep}moko-resources${sep}files${sep}config.json"),
            "Unexpected file resolvedPath: ${fileRes.resolvedPath}"
        )

        val assetRes = AssetResource("nested/data.txt", "assets/nested/data.txt")
        assertEquals("nested/data.txt", assetRes.originalPath)
        assertTrue(
            assetRes.resolvedPath.endsWith("${sep}moko-resources${sep}assets${sep}nested${sep}data.txt"),
            "Unexpected asset resolvedPath: ${assetRes.resolvedPath}"
        )
    }

    @Test
    fun colorResourceLightAndDark() {
        val light = Color(0xFFFFFFFF)
        val dark = Color(0x000000FF)
        val colorRes = ColorResource(lightColor = light, darkColor = dark)
        assertEquals(light, colorRes.getColor(isDark = false))
        assertEquals(dark, colorRes.getColor(isDark = true))
    }
}
