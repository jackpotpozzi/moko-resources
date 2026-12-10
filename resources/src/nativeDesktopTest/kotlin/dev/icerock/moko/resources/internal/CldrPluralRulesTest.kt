/*
 * Copyright 2025 IceRock MAG Inc. Use of this source code is governed by the Apache 2.0 license.
 */

package dev.icerock.moko.resources.internal

import kotlin.test.Test
import kotlin.test.assertEquals

class CldrPluralRulesTest {

    @Test
    fun englishGermanTurkishRules() {
        for (locale in listOf("en", "en-US", "de", "de-DE", "tr", "tr-TR")) {
            assertEquals(PluralCategory.OTHER, CldrPluralRules.select(locale, 0), "$locale: 0")
            assertEquals(PluralCategory.ONE, CldrPluralRules.select(locale, 1), "$locale: 1")
            assertEquals(PluralCategory.ONE, CldrPluralRules.select(locale, -1), "$locale: -1")
            assertEquals(PluralCategory.OTHER, CldrPluralRules.select(locale, 2), "$locale: 2")
            assertEquals(PluralCategory.OTHER, CldrPluralRules.select(locale, 21), "$locale: 21")
        }
    }

    @Test
    fun frenchAndPortugueseRules() {
        for (locale in listOf("fr", "fr-FR", "pt", "pt-BR")) {
            assertEquals(PluralCategory.ONE, CldrPluralRules.select(locale, 0), "$locale: 0")
            assertEquals(PluralCategory.ONE, CldrPluralRules.select(locale, 1), "$locale: 1")
            assertEquals(PluralCategory.OTHER, CldrPluralRules.select(locale, 2), "$locale: 2")
            assertEquals(PluralCategory.MANY, CldrPluralRules.select(locale, 1_000_000), "$locale: 1M")
        }
        // European Portuguese uses n == 1 for ONE
        assertEquals(PluralCategory.OTHER, CldrPluralRules.select("pt-PT", 0))
        assertEquals(PluralCategory.ONE, CldrPluralRules.select("pt-PT", 1))
        assertEquals(PluralCategory.OTHER, CldrPluralRules.select("pt-PT", 2))
    }

    @Test
    fun spanishAndItalianRules() {
        for (locale in listOf("es", "es-ES", "it", "it-IT")) {
            assertEquals(PluralCategory.OTHER, CldrPluralRules.select(locale, 0), "$locale: 0")
            assertEquals(PluralCategory.ONE, CldrPluralRules.select(locale, 1), "$locale: 1")
            assertEquals(PluralCategory.OTHER, CldrPluralRules.select(locale, 2), "$locale: 2")
            assertEquals(PluralCategory.MANY, CldrPluralRules.select(locale, 2_000_000), "$locale: 2M")
        }
    }

    @Test
    fun indonesianJapaneseKoreanRules() {
        for (locale in listOf("id", "in", "ja", "ja-JP", "ko", "ko-KR")) {
            for (n in listOf(0, 1, 2, 3, 5, 11, 100)) {
                assertEquals(PluralCategory.OTHER, CldrPluralRules.select(locale, n), "$locale: $n")
            }
        }
    }

    @Test
    fun russianAndUkrainianEastSlavicRules() {
        val expected = mapOf(
            0 to PluralCategory.MANY,
            1 to PluralCategory.ONE,
            2 to PluralCategory.FEW,
            3 to PluralCategory.FEW,
            4 to PluralCategory.FEW,
            5 to PluralCategory.MANY,
            10 to PluralCategory.MANY,
            11 to PluralCategory.MANY,
            12 to PluralCategory.MANY,
            13 to PluralCategory.MANY,
            14 to PluralCategory.MANY,
            20 to PluralCategory.MANY,
            21 to PluralCategory.ONE,
            22 to PluralCategory.FEW,
            24 to PluralCategory.FEW,
            25 to PluralCategory.MANY,
            100 to PluralCategory.MANY,
            101 to PluralCategory.ONE,
            102 to PluralCategory.FEW,
            111 to PluralCategory.MANY,
            112 to PluralCategory.MANY,
            121 to PluralCategory.ONE,
            -21 to PluralCategory.ONE,
            -22 to PluralCategory.FEW,
        )
        for (locale in listOf("ru", "ru-RU", "ru_RU", "uk", "uk-UA")) {
            for ((n, category) in expected) {
                assertEquals(category, CldrPluralRules.select(locale, n), "$locale: $n")
            }
        }
    }

    @Test
    fun croatianSouthSlavicRules() {
        assertEquals(PluralCategory.OTHER, CldrPluralRules.select("hr", 0))
        assertEquals(PluralCategory.ONE, CldrPluralRules.select("hr", 1))
        assertEquals(PluralCategory.FEW, CldrPluralRules.select("hr", 2))
        assertEquals(PluralCategory.FEW, CldrPluralRules.select("hr", 4))
        assertEquals(PluralCategory.OTHER, CldrPluralRules.select("hr", 5))
        assertEquals(PluralCategory.OTHER, CldrPluralRules.select("hr", 11))
        assertEquals(PluralCategory.OTHER, CldrPluralRules.select("hr", 12))
        assertEquals(PluralCategory.ONE, CldrPluralRules.select("hr-HR", 21))
        assertEquals(PluralCategory.FEW, CldrPluralRules.select("hr-HR", 22))
        assertEquals(PluralCategory.OTHER, CldrPluralRules.select("hr-HR", 25))
    }

    @Test
    fun arabicSixCategoryRules() {
        val expected = mapOf(
            0 to PluralCategory.ZERO,
            1 to PluralCategory.ONE,
            2 to PluralCategory.TWO,
            3 to PluralCategory.FEW,
            10 to PluralCategory.FEW,
            11 to PluralCategory.MANY,
            25 to PluralCategory.MANY,
            99 to PluralCategory.MANY,
            100 to PluralCategory.OTHER,
            101 to PluralCategory.OTHER,
            102 to PluralCategory.OTHER,
            103 to PluralCategory.FEW,
            110 to PluralCategory.FEW,
            111 to PluralCategory.MANY,
            199 to PluralCategory.MANY,
            200 to PluralCategory.OTHER,
            1000 to PluralCategory.OTHER,
        )
        for (locale in listOf("ar", "ar-SA", "ar_EG")) {
            for ((n, category) in expected) {
                assertEquals(category, CldrPluralRules.select(locale, n), "$locale: $n")
            }
        }
    }

    @Test
    fun intMinValueDoesNotOverflow() {
        // abs(Int.MIN_VALUE.toLong()) = 2147483648 -> ends in 8 -> ru MANY, ar MANY (48 in 11..99)
        assertEquals(PluralCategory.MANY, CldrPluralRules.select("ru", Int.MIN_VALUE))
        assertEquals(PluralCategory.MANY, CldrPluralRules.select("ar", Int.MIN_VALUE))
        assertEquals(PluralCategory.OTHER, CldrPluralRules.select("en", Int.MIN_VALUE))
    }
}
