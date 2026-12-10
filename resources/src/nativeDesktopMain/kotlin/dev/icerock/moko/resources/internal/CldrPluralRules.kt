/*
 * Copyright 2025 IceRock MAG Inc. Use of this source code is governed by the Apache 2.0 license.
 */

package dev.icerock.moko.resources.internal

import kotlin.math.abs

internal enum class PluralCategory(val keyword: String) {
    ZERO("zero"),
    ONE("one"),
    TWO("two"),
    FEW("few"),
    MANY("many"),
    OTHER("other"),
}

/**
 * Unicode CLDR cardinal plural rules for integer quantities (v = 0).
 * Covers all 14 BeatON locales (en, de, es, fr, it, pt, id, ja, ko, tr, ru, uk, hr, ar)
 * plus common European and world languages.
 */
internal object CldrPluralRules {
    private const val MILLION = 1_000_000L

    fun select(localeTag: String, quantity: Int): PluralCategory {
        val n: Long = abs(quantity.toLong())
        val lang: String = LocaleResolver.extractLanguage(localeTag)
        val region: String? = LocaleResolver.extractRegion(localeTag)

        return when (lang) {
            // Arabic: zero, one, two, few, many, other
            "ar" -> selectArabic(n)

            // East Slavic: Russian, Ukrainian, Belarusian (one, few, many)
            "ru", "uk", "be" -> selectEastSlavic(n)

            // South Slavic (BCMS): Croatian, Serbian, Bosnian (one, few, other)
            "hr", "sr", "bs", "sh" -> selectCroatian(n)

            // Polish (one, few, many)
            "pl" -> selectPolish(n)

            // West Slavic: Czech, Slovak (one, few, other)
            "cs", "sk" -> when (n) {
                1L -> PluralCategory.ONE
                in 2L..4L -> PluralCategory.FEW
                else -> PluralCategory.OTHER
            }

            // Slovenian (one, two, few, other)
            "sl" -> when (n % 100L) {
                1L -> PluralCategory.ONE
                2L -> PluralCategory.TWO
                3L, 4L -> PluralCategory.FEW
                else -> PluralCategory.OTHER
            }

            // Romance with 0..1 -> one and 1_000_000 -> many: French, Portuguese (non-PT)
            "fr" -> when {
                n == 0L || n == 1L -> PluralCategory.ONE
                n != 0L && n % MILLION == 0L -> PluralCategory.MANY
                else -> PluralCategory.OTHER
            }

            "pt" -> when {
                region == "PT" && n == 1L -> PluralCategory.ONE
                region != "PT" && (n == 0L || n == 1L) -> PluralCategory.ONE
                n != 0L && n % MILLION == 0L -> PluralCategory.MANY
                else -> PluralCategory.OTHER
            }

            // Romance with 1 -> one and 1_000_000 -> many: Spanish, Italian, Catalan
            "es", "it", "ca" -> when {
                n == 1L -> PluralCategory.ONE
                n != 0L && n % MILLION == 0L -> PluralCategory.MANY
                else -> PluralCategory.OTHER
            }

            // No plural forms (other only): Indonesian, Japanese, Korean, Chinese, Vietnamese, Thai, Malay, etc.
            "id", "ja", "ko", "zh", "vi", "th", "ms", "my", "km", "lo", "bo", "dz", "jv", "su" ->
                PluralCategory.OTHER

            // Romanian (one, few, other)
            "ro", "mo" -> when {
                n == 1L -> PluralCategory.ONE
                n == 0L || (n % 100L in 1L..19L) -> PluralCategory.FEW
                else -> PluralCategory.OTHER
            }

            // Lithuanian (one, few, other)
            "lt" -> {
                val mod10 = n % 10L
                val mod100 = n % 100L
                when {
                    mod10 == 1L && mod100 !in 11L..19L -> PluralCategory.ONE
                    mod10 in 2L..9L && mod100 !in 11L..19L -> PluralCategory.FEW
                    else -> PluralCategory.OTHER
                }
            }

            // Latvian (zero, one, other)
            "lv" -> {
                val mod10 = n % 10L
                val mod100 = n % 100L
                when {
                    mod10 == 0L || mod100 in 11L..19L -> PluralCategory.ZERO
                    mod10 == 1L && mod100 != 11L -> PluralCategory.ONE
                    else -> PluralCategory.OTHER
                }
            }

            // Hebrew (one, two, other)
            "he" -> when (n) {
                1L -> PluralCategory.ONE
                2L -> PluralCategory.TWO
                else -> PluralCategory.OTHER
            }

            // 0..1 -> one, else other (Hindi, Persian, Bengali, etc.)
            "hi", "fa", "bn", "gu", "kn", "mr", "pa", "zu", "am" -> when {
                n == 0L || n == 1L -> PluralCategory.ONE
                else -> PluralCategory.OTHER
            }

            // Standard Germanic/Turkic/etc.: en, de, tr, nl, sv, da, nb, nn, no, fi, et, el, bg, hu, etc.
            else -> if (n == 1L) PluralCategory.ONE else PluralCategory.OTHER
        }
    }

    private fun selectArabic(n: Long): PluralCategory {
        val mod100 = n % 100L
        return when {
            n == 0L -> PluralCategory.ZERO
            n == 1L -> PluralCategory.ONE
            n == 2L -> PluralCategory.TWO
            mod100 in 3L..10L -> PluralCategory.FEW
            mod100 in 11L..99L -> PluralCategory.MANY
            else -> PluralCategory.OTHER
        }
    }

    private fun selectEastSlavic(n: Long): PluralCategory {
        val mod10 = n % 10L
        val mod100 = n % 100L
        return when {
            mod10 == 1L && mod100 != 11L -> PluralCategory.ONE
            mod10 in 2L..4L && mod100 !in 12L..14L -> PluralCategory.FEW
            else -> PluralCategory.MANY
        }
    }

    private fun selectCroatian(n: Long): PluralCategory {
        val mod10 = n % 10L
        val mod100 = n % 100L
        return when {
            mod10 == 1L && mod100 != 11L -> PluralCategory.ONE
            mod10 in 2L..4L && mod100 !in 12L..14L -> PluralCategory.FEW
            else -> PluralCategory.OTHER
        }
    }

    private fun selectPolish(n: Long): PluralCategory {
        val mod10 = n % 10L
        val mod100 = n % 100L
        return when {
            n == 1L -> PluralCategory.ONE
            mod10 in 2L..4L && mod100 !in 12L..14L -> PluralCategory.FEW
            else -> PluralCategory.MANY
        }
    }
}
